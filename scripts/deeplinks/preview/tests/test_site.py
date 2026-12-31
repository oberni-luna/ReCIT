import hashlib
import re
import unittest
from pathlib import Path

from app.avatar import AvatarUnavailable
from app.cover import CoverImage, CoverUnavailable
from app.site import PAGE_MAX_AGE, RETRY_MAX_AGE, Response, Site
from tests.support import (
    AUTHOR_URI,
    EDITION_ISBN,
    ELEMENT_ID,
    INES_PICTURE,
    ITEM_ID,
    LIST_ID,
    WORK_URI,
    RecordedInventaire
)

ASSETS: Path = Path(__file__).resolve().parent.parent / "assets"
BASE_URL: str = "https://link.exlibris.lunabee.ovh"
KEY: str = "33f0dc663d17e632aa8d36392bf2342b4e96d9bd"
PICTURE_KEY: str = "7a1c9e0b2d4f6a8c0e2b4d6f8a0c2e4b6d8f0a1c"


class StubCovers:
    def __init__(self, available: bool = True, allowed: bool = True) -> None:
        self.available: bool = available
        self.allowed: bool = allowed
        self.served: list[CoverImage] = []

    def compose(self, cover_url: str) -> str | None:
        if not self.allowed:
            return None
        if not self.available:
            raise CoverUnavailable(cover_url)
        return KEY

    def file(self, key: str, kind: CoverImage = CoverImage.PREVIEW) -> Path | None:
        self.served.append(kind)
        return ASSETS / "ex-libris.jpg" if key == KEY else None


class StubAvatars:
    def __init__(self, available: bool = True) -> None:
        self.available: bool = available
        self.fetched: list[str] = []

    def fetch(self, picture_url: str) -> str | None:
        self.fetched.append(picture_url)
        if not self.available:
            raise AvatarUnavailable(picture_url)
        return PICTURE_KEY

    def file(self, key: str) -> Path | None:
        return ASSETS / "ex-libris.jpg" if key == PICTURE_KEY else None


class SiteTests(unittest.TestCase):
    def site(
        self,
        inventaire: RecordedInventaire | None = None,
        covers: StubCovers | None = None,
        avatars: StubAvatars | None = None
    ) -> Site:
        return Site(
            BASE_URL,
            inventaire or RecordedInventaire(),
            covers or StubCovers(),
            avatars or StubAvatars(),
            ASSETS
        )

    def page(self, path: str, site: Site | None = None) -> tuple[Response, str]:
        response: Response = (site or self.site()).respond(path)
        self.assertEqual(response.status, 200)
        self.assertEqual(response.content_type, "text/html; charset=utf-8")
        return response, response.body.decode()

    def test_a_book_page_shows_its_composed_cover(self) -> None:
        response: Response
        html: str
        response, html = self.page(f"/entity/{EDITION_ISBN}")

        self.assertIn('content="L&#x27;Étranger"', html)
        self.assertIn(f'property="og:image" content="{BASE_URL}/og/cover/{KEY}.jpg"', html)
        self.assertIn(f'property="og:url" content="{BASE_URL}/entity/{EDITION_ISBN}"', html)
        self.assertIn(f'href="https://inventaire.io/entity/{EDITION_ISBN}"', html)
        self.assertEqual(response.max_age, PAGE_MAX_AGE)

    def test_a_book_page_shows_its_cover_alone_its_title_and_byline(self) -> None:
        html: str
        _, html = self.page(f"/entity/{EDITION_ISBN}")

        self.assertIn(f'<img class="cover" src="{BASE_URL}/og/book/{KEY}.jpg"', html)
        self.assertIn("<h1>L&#x27;Étranger</h1>", html)
        self.assertIn('<p class="detail">Albert Camus · Éditions Gallimard</p>', html)
        self.assertIn(
            f'<meta name="apple-itunes-app" content="app-id=6795534325, app-argument={BASE_URL}/entity/{EDITION_ISBN}, '
            'app-clip-bundle-id=studio.lunabee.nouveau-recit.Clip, app-clip-display=card">',
            html
        )
        version: str = hashlib.sha256((ASSETS / "landing.css").read_bytes()).hexdigest()[:12]
        self.assertIn(f'<link rel="stylesheet" href="{BASE_URL}/og/landing.css?v={version}">', html)

    def test_the_app_clip_card_is_for_an_edition_or_a_work_under_its_own_link(self) -> None:
        for path in (f"/entity/{EDITION_ISBN}", f"/entity/{WORK_URI}", f"/entity/{EDITION_ISBN}?from=lea"):
            with self.subTest(path=path):
                self.assertIn("app-clip-bundle-id=studio.lunabee.nouveau-recit.Clip", self.page(path)[1])

        for path in (
            f"/entity/{AUTHOR_URI}",
            "/entity/isbn:9791090648456",
            "/entity/wd:Q1%7Cwd:Q2",
            f"/lists/{LIST_ID}",
            f"/lists/{LIST_ID}/element/{ELEMENT_ID}",
            f"/items/{ITEM_ID}",
            "/users/remi",
            "/invite/remi"
        ):
            with self.subTest(path=path):
                self.assertNotIn("app-clip", self.page(path)[1])

    def test_a_list_page_shows_the_static_image(self) -> None:
        html: str
        _, html = self.page(f"/lists/{LIST_ID}")

        self.assertIn('property="og:title" content="Pour changer le monde"', html)
        self.assertIn(f'property="og:image" content="{BASE_URL}/og/ex-libris.jpg"', html)
        self.assertIn('<p class="kicker">Une liste de remi · 8\u00a0œuvres</p>', html)
        self.assertIn("<h1>Pour changer le monde</h1>", html)
        self.assertNotIn("/og/book/", html)

    def test_a_link_that_does_not_parse_gets_the_generic_page_without_a_read(self) -> None:
        inventaire: RecordedInventaire = RecordedInventaire()

        html: str

        _, html = self.page("/entity/wd:Q1%7Cwd:Q2", self.site(inventaire))

        self.assertIn('property="og:title" content="Ex-libris"', html)
        self.assertIn('property="og:description" content="Vos livres, et ceux qui circulent"', html)
        self.assertIn('href="https://inventaire.io/entity/wd:Q1%7Cwd:Q2"', html)
        self.assertIn('<main class="landing landing--generic">', html)
        self.assertEqual(inventaire.requests, [])

    def test_an_unreachable_inventaire_gets_the_generic_page_for_a_minute(self) -> None:
        with self.assertLogs("app.site", "WARNING"):
            response: Response
            html: str
            response, html = self.page(f"/entity/{EDITION_ISBN}", self.site(RecordedInventaire(reachable=False)))

        self.assertIn('property="og:title" content="Ex-libris"', html)
        self.assertIn('<main class="landing landing--generic">', html)
        self.assertNotIn("Étranger", html)
        self.assertEqual(response.max_age, RETRY_MAX_AGE)

    def test_a_cover_it_cannot_have_falls_back_to_the_static_image(self) -> None:
        with self.assertLogs("app.site", "WARNING"):
            response: Response
            html: str
            response, html = self.page(f"/entity/{EDITION_ISBN}", self.site(covers=StubCovers(available=False)))

        self.assertIn('content="L&#x27;Étranger"', html)
        self.assertIn(f'content="{BASE_URL}/og/ex-libris.jpg"', html)
        self.assertIn("<h1>L&#x27;Étranger</h1>", html)
        self.assertNotIn("/og/book/", html)
        self.assertEqual(response.max_age, RETRY_MAX_AGE)

    def test_a_cover_on_a_refused_host_gets_the_static_image_for_the_hour(self) -> None:
        response: Response
        html: str
        response, html = self.page(f"/entity/{EDITION_ISBN}", self.site(covers=StubCovers(allowed=False)))

        self.assertIn(f'content="{BASE_URL}/og/ex-libris.jpg"', html)
        self.assertEqual(response.max_age, PAGE_MAX_AGE)

    def test_serves_the_images_and_nothing_else_under_og(self) -> None:
        site: Site = self.site()

        self.assertEqual(site.respond("/og/ex-libris.jpg").content_type, "image/jpeg")
        self.assertEqual(site.respond("/og/apple-touch-icon.png").content_type, "image/png")
        self.assertEqual(site.respond(f"/og/cover/{KEY}.jpg").content_type, "image/jpeg")
        self.assertEqual(site.respond("/og/cover/nope.jpg").status, 404)
        self.assertEqual(site.respond(f"/og/book/{KEY}.jpg").content_type, "image/jpeg")
        self.assertEqual(site.respond("/og/book/nope.jpg").status, 404)
        self.assertEqual(site.respond("/og/background.png").status, 404)
        self.assertEqual(site.respond("/og/ex-libris.png").status, 404)
        self.assertEqual(site.respond("/og/../server.py").status, 404)

    def test_serves_a_cover_alone_and_a_preview_from_their_own_folders(self) -> None:
        covers: StubCovers = StubCovers()
        site: Site = self.site(covers=covers)

        site.respond(f"/og/cover/{KEY}.jpg")
        site.respond(f"/og/book/{KEY}.jpg")

        self.assertEqual(covers.served, [CoverImage.PREVIEW, CoverImage.BOOK])

    def test_an_invitation_shows_its_reader_s_picture_served_here_and_the_app_s_link(self) -> None:
        avatars: StubAvatars = StubAvatars()

        response: Response
        html: str
        response, html = self.page("/invite/ines", self.site(avatars=avatars))

        self.assertEqual(avatars.fetched, [INES_PICTURE])
        self.assertIn(f'<img class="photo" src="{BASE_URL}/og/user/{PICTURE_KEY}.jpg"', html)
        self.assertIn('<a href="exlibris://invite/ines">ce lien</a>', html)
        self.assertIn('href="https://inventaire.io/users/ines"', html)
        self.assertIn(f'property="og:url" content="{BASE_URL}/invite/ines"', html)
        self.assertIn(f'property="og:image" content="{BASE_URL}/og/ex-libris.jpg"', html)
        self.assertIn('property="og:title" content="ines t’a invité·e à utiliser Ex-libris"', html)
        self.assertEqual(response.max_age, PAGE_MAX_AGE)

    def test_an_invitation_without_a_picture_asks_for_none(self) -> None:
        avatars: StubAvatars = StubAvatars()

        html: str
        _, html = self.page("/invite/Lea", self.site(avatars=avatars))

        self.assertEqual(avatars.fetched, [])
        self.assertNotIn('class="photo"', html)
        self.assertIn('<a href="exlibris://invite/Lea">ce lien</a>', html)

    def test_a_picture_it_cannot_have_leaves_the_page_without_one_for_a_minute(self) -> None:
        with self.assertLogs("app.site", "WARNING"):
            response: Response
            html: str
            response, html = self.page("/invite/ines", self.site(avatars=StubAvatars(available=False)))

        self.assertNotIn('class="photo"', html)
        self.assertIn("<h1>ines</h1>", html)
        self.assertEqual(response.max_age, RETRY_MAX_AGE)

    def test_an_unknown_or_malformed_invitation_gets_the_generic_page_and_the_reader_s_address(self) -> None:
        for path, inventaire_url in (
            ("/invite/zzqqxxnobody", "https://inventaire.io/users/zzqqxxnobody"),
            ("/invite/a%7Cb", "https://inventaire.io/users/a%7Cb")
        ):
            with self.subTest(path=path):
                html: str
                _, html = self.page(path)
                self.assertIn('<main class="landing landing--generic">', html)
                self.assertNotIn("exlibris://", html)
                self.assertIn(f'href="{inventaire_url}"', html)

    def test_serves_a_reader_s_picture_and_nothing_else_under_og_user(self) -> None:
        site: Site = self.site()

        self.assertEqual(site.respond(f"/og/user/{PICTURE_KEY}.jpg").content_type, "image/jpeg")
        self.assertEqual(site.respond("/og/user/nope.jpg").status, 404)

    def test_serves_the_landing_page_s_stylesheet_fonts_badges_and_background(self) -> None:
        site: Site = self.site()

        for name, content_type in (
            ("landing.css", "text/css; charset=utf-8"),
            ("landing-background.jpg", "image/jpeg"),
            ("app-store-badge.svg", "image/svg+xml"),
            ("google-play-badge.png", "image/png"),
            ("Alegreya-Bold.ttf", "font/ttf"),
            ("OpenSans-Regular.ttf", "font/ttf"),
            ("OpenSans-Semibold.ttf", "font/ttf")
        ):
            with self.subTest(name=name):
                response: Response = site.respond(f"/og/{name}")
                self.assertEqual((response.status, response.content_type), (200, content_type))
                self.assertEqual(response.body, (ASSETS / name).read_bytes())
        self.assertEqual(site.respond("/og/landing.css?v=0123456789ab").body, (ASSETS / "landing.css").read_bytes())
        self.assertEqual(site.respond("/og/OpenSans-Bold.ttf").status, 404)

    def test_the_stylesheet_names_only_files_the_site_serves(self) -> None:
        site: Site = self.site()
        stylesheet: str = site.respond("/og/landing.css").body.decode()

        for name in re.findall(r'url\("([^"]+)"\)', stylesheet):
            with self.subTest(name=name):
                self.assertEqual(site.respond(f"/og/{name}").status, 200)
