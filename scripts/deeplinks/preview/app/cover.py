"""A book's images, made once from one download of its cover: the preview image, its cover on the
night green background, a 1200 × 630 JPEG; and the cover alone, 2:3, that its page shows.

The preview's layout is Figma's (`Social Preview`): the cover 340 × 510 at (430, 60), corners of
8, under the « Shadow/Painted Book » shadow — black at 16 %, 1.5 down, 1.5 of blur. The page rounds
and shadows the cover alone itself.
"""

import hashlib
import io
import logging
import os
import re
import tempfile
from enum import Enum
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageOps

from .inventaire import Inventaire, Refused, Unreachable, is_allowed

ORIGIN: tuple[int, int] = (430, 60)
SIZE: tuple[int, int] = (340, 510)
CORNER_RADIUS: int = 8
SHADOW_OPACITY: float = 0.16
SHADOW_OFFSET: float = 1.5
SHADOW_BLUR: float = 1.5
BOOK_SIZE: tuple[int, int] = (480, 720)
"""The cover alone, twice the 240 × 360 the page shows it at, at most."""
JPEG_QUALITY: int = 85
MAX_COVER_PIXELS: int = 40_000_000
"""Past this, a cover is refused before it is decoded; Pillow itself refuses twice as many."""
MAX_COVERS: int = 10_000
"""The cover cache holds at most this many books, about 1 GB at 50 KB per image: writing one more
deletes the one least recently used — written, named by a page or its preview served —, both its
images, which are made again the next time a page names it."""

_SUPERSAMPLING: int = 4
_SHADOW_MARGIN: int = 4
_INVENTAIRE_IMAGE: re.Pattern[str] = re.compile(r"/img/entities/([0-9a-f]{40})")
_KEY: re.Pattern[str] = re.compile(r"[0-9a-f]{40}")

_logger: logging.Logger = logging.getLogger(__name__)

Image.MAX_IMAGE_PIXELS = MAX_COVER_PIXELS


class CoverUnavailable(Exception):
    """The cover could not be downloaded or read: the page falls back to the static image."""


class CoverImage(Enum):
    """The images made of a book's cover, each kept in its own folder of the cache."""

    PREVIEW = "."
    """The 1200 × 630 preview image, at the root of the cache, where it has always been."""
    BOOK = "book"
    """The cover alone, `BOOK_SIZE`, square-cornered."""


class Covers:
    """Book images, written once to `directory` under their cover's key and never rewritten, for
    at most `max_covers` books.

    The key is inventaire.io's own hash for its images, the SHA-1 of the URL for the others
    (Wikimedia): 40 hexadecimal digits either way.
    """

    def __init__(
        self,
        directory: Path,
        background: Path,
        inventaire: Inventaire,
        max_covers: int = MAX_COVERS
    ) -> None:
        self._directory: Path = directory
        self._background: Image.Image = Image.open(background).convert("RGB")
        self._inventaire: Inventaire = inventaire
        self._max_covers: int = max_covers

    def compose(self, cover_url: str) -> str | None:
        """The key of the images made of `cover_url`, made now unless they already are: a book
        whose preview was made before its cover alone was gets it then.

        Args:
            cover_url: An entity's image as inventaire.io gives it: `/img/entities/<hash>`, or an
                absolute URL.

        Returns:
            The key, or `None` when the cover lies, or redirects, outside the hosts the service
            reads: a miss for good, not worth asking again.

        Raises:
            CoverUnavailable: When the cover cannot be had now.
        """
        source: tuple[str, str] | None = self._source(cover_url)
        if source is None:
            _logger.warning("cover %s is not on an allowed host", cover_url)
            return None
        key, url = source
        missing: list[CoverImage] = [kind for kind in CoverImage if not mark_used(self._path(key, kind))]
        if not missing:
            return key
        try:
            cover: Image.Image = Image.open(io.BytesIO(self._inventaire.image(url)))
            if cover.width * cover.height > MAX_COVER_PIXELS:
                raise CoverUnavailable(f"{url} is {cover.width} × {cover.height}")
            cover.draft("RGB", (SIZE[0] * 2, SIZE[1] * 2))
            images: dict[CoverImage, Image.Image] = {kind: self._make(kind, cover) for kind in missing}
        except Refused as error:
            _logger.warning("cover %s redirects outside the allowed hosts: %s", url, error)
            return None
        except (Unreachable, OSError, Image.DecompressionBombError) as error:
            raise CoverUnavailable(url) from error
        for kind, image in images.items():
            write_jpeg(image, self._path(key, kind))
        _logger.info("cover %s composed from %s", key, url)
        self._prune()
        return key

    def file(self, key: str, kind: CoverImage = CoverImage.PREVIEW) -> Path | None:
        """The image of `kind` saved under `key`, if `key` is one and it was made."""
        if not _KEY.fullmatch(key):
            return None
        path: Path = self._path(key, kind)
        return path if mark_used(path) else None

    def _path(self, key: str, kind: CoverImage) -> Path:
        return self._directory / kind.value / f"{key}.jpg"

    def _make(self, kind: CoverImage, cover: Image.Image) -> Image.Image:
        match kind:
            case CoverImage.PREVIEW:
                return compose_image(self._background, cover)
            case CoverImage.BOOK:
                return ImageOps.fit(cover.convert("RGB"), BOOK_SIZE, Image.Resampling.LANCZOS)

    def _source(self, cover_url: str) -> tuple[str, str] | None:
        """The key and the URL to download, `None` for a URL outside the allowed hosts."""
        base_url: str = self._inventaire.base_url
        if match := _INVENTAIRE_IMAGE.fullmatch(cover_url):
            return match[1], f"{base_url}/img/entities/{SIZE[0] * 2}x{SIZE[1] * 2}/{match[1]}"
        absolute: str = f"{base_url}{cover_url}" if cover_url.startswith("/") else cover_url
        if not is_allowed(absolute):
            return None
        return hashlib.sha1(absolute.encode()).hexdigest(), absolute

    def _prune(self) -> None:
        """Deletes the least recently used books past `max_covers`, both images of each. A book's
        use is its preview's: a page naming the book marks both images, and only the page names
        its cover alone. Runs only when a book is written, which happens once per book: listing
        the folder then is cheap."""
        for key in least_recently_used(self._directory, self._max_covers):
            for kind in CoverImage:
                self._path(key, kind).unlink(missing_ok=True)
            _logger.info("cover %s pruned", key)


def compose_image(background: Image.Image, cover: Image.Image) -> Image.Image:
    """`cover`, filled into the slot and cropped to its 2:3, rounded and shadowed on `background`."""
    canvas: Image.Image = background.convert("RGBA")
    mask: Image.Image = _rounded_mask()
    canvas.alpha_composite(_shadow(mask), (ORIGIN[0] - _SHADOW_MARGIN, ORIGIN[1] - _SHADOW_MARGIN))
    filled: Image.Image = ImageOps.fit(cover.convert("RGB"), SIZE, Image.Resampling.LANCZOS).convert("RGBA")
    filled.putalpha(mask)
    canvas.alpha_composite(filled, ORIGIN)
    return canvas.convert("RGB")


def _rounded_mask() -> Image.Image:
    large: Image.Image = Image.new("L", (SIZE[0] * _SUPERSAMPLING, SIZE[1] * _SUPERSAMPLING), 0)
    ImageDraw.Draw(large).rounded_rectangle(
        (0, 0, large.width - 1, large.height - 1),
        radius=CORNER_RADIUS * _SUPERSAMPLING,
        fill=255
    )
    return large.resize(SIZE, Image.Resampling.LANCZOS)


def _shadow(mask: Image.Image) -> Image.Image:
    """Black under the cover's shape, moved down and blurred, `_SHADOW_MARGIN` wider each side."""
    alpha: Image.Image = Image.new("L", (SIZE[0] + 2 * _SHADOW_MARGIN, SIZE[1] + 2 * _SHADOW_MARGIN), 0)
    alpha.paste(mask.point(lambda value: round(value * SHADOW_OPACITY)), (_SHADOW_MARGIN, _SHADOW_MARGIN))
    alpha = alpha.transform(
        alpha.size,
        Image.Transform.AFFINE,
        (1, 0, 0, 0, 1, -SHADOW_OFFSET),
        resample=Image.Resampling.BILINEAR
    ).filter(ImageFilter.GaussianBlur(SHADOW_BLUR / 2))
    shadow: Image.Image = Image.new("RGBA", alpha.size, (0, 0, 0, 0))
    shadow.putalpha(alpha)
    return shadow


def least_recently_used(directory: Path, keep: int) -> list[str]:
    """The keys of the images at the root of `directory` past the `keep` most recently used, the
    least recently used first."""
    written: list[tuple[float, str]] = []
    for path in directory.glob("*.jpg"):
        try:
            written.append((path.stat().st_mtime, path.stem))
        except FileNotFoundError:
            continue
    return [key for _, key in sorted(written)[: max(0, len(written) - keep)]]


def mark_used(path: Path) -> bool:
    """Whether the image at `path` exists, its modification time set to now if so: `_prune` reads
    it as the image's last use."""
    try:
        os.utime(path)
    except FileNotFoundError:
        return False
    return True


def write_jpeg(image: Image.Image, path: Path) -> None:
    """Writes beside `path`, then moves into place: a reader never sees half an image."""
    path.parent.mkdir(parents=True, exist_ok=True)
    descriptor, temporary = tempfile.mkstemp(dir=path.parent, suffix=".jpg.tmp")
    with os.fdopen(descriptor, "wb") as file:
        image.save(file, format="JPEG", quality=JPEG_QUALITY, progressive=True, optimize=True)
    os.replace(temporary, path)
