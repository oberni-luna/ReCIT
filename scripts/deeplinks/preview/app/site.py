"""What the service answers for a path: a link's page, or one of the files its pages name."""

import hashlib
import logging
from dataclasses import dataclass
from pathlib import Path

from . import tags
from .avatar import Avatars, AvatarUnavailable
from .cover import CoverImage, Covers, CoverUnavailable
from .inventaire import Inventaire, Unreachable
from .page import PageURLs, render
from .paths import Invite, Link, inventaire_path, parse
from .previews import read_preview

PAGE_MAX_AGE: int = 60 * 60
RETRY_MAX_AGE: int = 60
ASSET_MAX_AGE: int = 24 * 60 * 60
COVER_MAX_AGE: int = 365 * 24 * 60 * 60

STATIC_IMAGE: str = "ex-libris.jpg"
STYLESHEET: str = "landing.css"
_ASSETS: tuple[str, ...] = (
    STATIC_IMAGE,
    "favicon.png",
    "apple-touch-icon.png",
    STYLESHEET,
    "landing-background.jpg",
    "app-store-badge.svg",
    "google-play-badge.png",
    "Alegreya-Bold.ttf",
    "OpenSans-Regular.ttf",
    "OpenSans-Semibold.ttf"
)
_CONTENT_TYPES: dict[str, str] = {
    ".jpg": "image/jpeg",
    ".png": "image/png",
    ".svg": "image/svg+xml",
    ".css": "text/css; charset=utf-8",
    ".ttf": "font/ttf"
}
_COVER_PREFIXES: dict[CoverImage, str] = {CoverImage.PREVIEW: "/og/cover/", CoverImage.BOOK: "/og/book/"}
_AVATAR_PREFIX: str = "/og/user/"
_ASSET_PREFIX: str = "/og/"

_logger: logging.Logger = logging.getLogger(__name__)


@dataclass(frozen=True)
class Response:
    """What the HTTP handler sends: a status, a body and how long it may be kept, in seconds."""

    status: int
    content_type: str
    body: bytes
    max_age: int


class Site:
    """The pages of `base_url`'s links, read from inventaire.io, and the files they name."""

    def __init__(
        self,
        base_url: str,
        inventaire: Inventaire,
        covers: Covers,
        avatars: Avatars,
        assets: Path
    ) -> None:
        self._base_url: str = base_url
        self._inventaire: Inventaire = inventaire
        self._covers: Covers = covers
        self._avatars: Avatars = avatars
        self._assets: dict[str, bytes] = {name: (assets / name).read_bytes() for name in _ASSETS}
        version: str = hashlib.sha256(self._assets[STYLESHEET]).hexdigest()[:12]
        self._stylesheet: str = f"{base_url}{_ASSET_PREFIX}{STYLESHEET}?v={version}"

    def respond(self, raw_path: str) -> Response:
        """The answer to a GET of `raw_path`, as the client sent it.

        Args:
            raw_path: The request's path and query, percent-encoded.
        """
        path: str = raw_path.partition("?")[0]
        for kind, prefix in _COVER_PREFIXES.items():
            if path.startswith(prefix):
                return self._cover(path.removeprefix(prefix).removesuffix(".jpg"), kind)
        if path.startswith(_AVATAR_PREFIX):
            return self._avatar(path.removeprefix(_AVATAR_PREFIX).removesuffix(".jpg"))
        if path.startswith(_ASSET_PREFIX):
            return self._asset(path.removeprefix(_ASSET_PREFIX))
        return self._page(raw_path)

    def _page(self, raw_path: str) -> Response:
        link: Link | None = parse(raw_path)
        preview: tags.Preview = tags.GENERIC
        max_age: int = PAGE_MAX_AGE
        if link is not None:
            try:
                preview = read_preview(link, self._inventaire) or tags.GENERIC
            except Unreachable as error:
                _logger.warning("%s: inventaire.io unreachable (%s)", raw_path, error)
                max_age = RETRY_MAX_AGE
        key: str | None = None
        if preview.cover_url:
            try:
                key = self._covers.compose(preview.cover_url)
            except CoverUnavailable as error:
                _logger.warning("%s: no cover (%s)", raw_path, error.__cause__ or error)
                max_age = RETRY_MAX_AGE
        photo_key: str | None = None
        if isinstance(preview, tags.Invitation) and preview.photo_url:
            try:
                photo_key = self._avatars.fetch(preview.photo_url)
            except AvatarUnavailable as error:
                _logger.warning("%s: no picture (%s)", raw_path, error.__cause__ or error)
                max_age = RETRY_MAX_AGE
        urls: PageURLs = PageURLs(
            page=f"{self._base_url}{link.path if link else raw_path}",
            image=self._cover_url(CoverImage.PREVIEW, key) if key else f"{self._base_url}/og/{STATIC_IMAGE}",
            favicon=f"{self._base_url}/og/favicon.png",
            apple_touch_icon=f"{self._base_url}/og/apple-touch-icon.png",
            inventaire=f"{self._inventaire.base_url}{inventaire_path(raw_path)}",
            assets=f"{self._base_url}/og/",
            stylesheet=self._stylesheet,
            book_cover=self._cover_url(CoverImage.BOOK, key) if key else None,
            photo=f"{self._base_url}{_AVATAR_PREFIX}{photo_key}.jpg" if photo_key else None,
            app=link.app_url if isinstance(link, Invite) else None
        )
        return Response(200, "text/html; charset=utf-8", render(preview, urls).encode(), max_age)

    def _cover_url(self, kind: CoverImage, key: str) -> str:
        return f"{self._base_url}{_COVER_PREFIXES[kind]}{key}.jpg"

    def _cover(self, key: str, kind: CoverImage) -> Response:
        path: Path | None = self._covers.file(key, kind)
        if path is None:
            return _not_found()
        return Response(200, "image/jpeg", path.read_bytes(), COVER_MAX_AGE)

    def _avatar(self, key: str) -> Response:
        path: Path | None = self._avatars.file(key)
        if path is None:
            return _not_found()
        return Response(200, "image/jpeg", path.read_bytes(), COVER_MAX_AGE)

    def _asset(self, name: str) -> Response:
        body: bytes | None = self._assets.get(name)
        if body is None:
            return _not_found()
        return Response(200, _CONTENT_TYPES[Path(name).suffix], body, ASSET_MAX_AGE)


def _not_found() -> Response:
    return Response(404, "text/plain; charset=utf-8", b"Not found\n", RETRY_MAX_AGE)
