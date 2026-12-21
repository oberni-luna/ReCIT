"""A reader's picture as the page of their invitation shows it: a square JPEG twice the 96 × 96
the page draws it at, downloaded once from inventaire.io and served by the service itself, so that
the page asks no other host for anything."""

import io
import logging
import re
from pathlib import Path

from PIL import Image, ImageOps

from .cover import MAX_COVER_PIXELS, least_recently_used, mark_used, write_jpeg
from .inventaire import Inventaire, Refused, Unreachable

AVATAR_SIZE: tuple[int, int] = (192, 192)
MAX_AVATARS: int = 10_000
"""The picture cache holds at most this many readers, about 150 MB at 15 KB per picture: writing one
more deletes the one least recently used, made again the next time a page names it."""

_INVENTAIRE_PICTURE: re.Pattern[str] = re.compile(r"/img/users/([0-9a-f]{40})")
_KEY: re.Pattern[str] = re.compile(r"[0-9a-f]{40}")

_logger: logging.Logger = logging.getLogger(__name__)


class AvatarUnavailable(Exception):
    """The picture could not be downloaded or read: the page shows none, and is kept a minute."""


class Avatars:
    """Readers' pictures, written once to `directory` under inventaire.io's hash for them and never
    rewritten, for at most `max_avatars` readers."""

    def __init__(self, directory: Path, inventaire: Inventaire, max_avatars: int = MAX_AVATARS) -> None:
        self._directory: Path = directory
        self._inventaire: Inventaire = inventaire
        self._max_avatars: int = max_avatars

    def fetch(self, picture_url: str) -> str | None:
        """The key of the picture `picture_url` names, downloaded now unless it already was.

        Args:
            picture_url: A reader's picture as inventaire.io gives it: `/img/users/<hash>`.

        Returns:
            The key, or `None` for a picture outside inventaire.io's own, or redirected outside the
            hosts the service reads: a miss for good.

        Raises:
            AvatarUnavailable: When the picture cannot be had now.
        """
        match: re.Match[str] | None = _INVENTAIRE_PICTURE.fullmatch(picture_url)
        if match is None:
            _logger.warning("picture %s is not inventaire.io's", picture_url)
            return None
        key: str = match[1]
        if mark_used(self._path(key)):
            return key
        url: str = f"{self._inventaire.base_url}/img/users/{AVATAR_SIZE[0]}x{AVATAR_SIZE[1]}/{key}"
        try:
            picture: Image.Image = Image.open(io.BytesIO(self._inventaire.image(url)))
            if picture.width * picture.height > MAX_COVER_PIXELS:
                raise AvatarUnavailable(f"{url} is {picture.width} × {picture.height}")
            picture.draft("RGB", AVATAR_SIZE)
            square: Image.Image = ImageOps.fit(picture.convert("RGB"), AVATAR_SIZE, Image.Resampling.LANCZOS)
        except Refused as error:
            _logger.warning("picture %s redirects outside the allowed hosts: %s", url, error)
            return None
        except (Unreachable, OSError, Image.DecompressionBombError) as error:
            raise AvatarUnavailable(url) from error
        write_jpeg(square, self._path(key))
        _logger.info("picture %s downloaded from %s", key, url)
        for old in least_recently_used(self._directory, self._max_avatars):
            self._path(old).unlink(missing_ok=True)
        return key

    def file(self, key: str) -> Path | None:
        """The picture saved under `key`, if `key` is one and it was downloaded."""
        if not _KEY.fullmatch(key):
            return None
        path: Path = self._path(key)
        return path if mark_used(path) else None

    def _path(self, key: str) -> Path:
        return self._directory / f"{key}.jpg"
