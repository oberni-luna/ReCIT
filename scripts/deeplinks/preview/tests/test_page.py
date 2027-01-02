import unittest
from dataclasses import replace

from app.page import APP_STORE_URL, GOOGLE_PLAY_URL, PageURLs, render
from app.tags import GENERIC, INVITATION_PITCH, Invitation, Preview

URLS: PageURLs = PageURLs(
    page="https://link.exlibris.lunabee.ovh/entity/wd:Q1",
    image="https://link.exlibris.lunabee.ovh/og/ex-libris.jpg",
    favicon="https://link.exlibris.lunabee.ovh/og/favicon.png",
    apple_touch_icon="https://link.exlibris.lunabee.ovh/og/apple-touch-icon.png",
    inventaire="https://inventaire.io/entity/wd:Q1?a=1&b=2",
    assets="https://link.exlibris.lunabee.ovh/og/",
    stylesheet="https://link.exlibris.lunabee.ovh/og/landing.css?v=0123456789ab"
)
BOOK_URLS: PageURLs = replace(
    URLS,
    book_cover="https://link.exlibris.lunabee.ovh/og/book/33f0dc663d17e632aa8d36392bf2342b4e96d9bd.jpg"
)
BOOK: Preview = Preview(
    "L'Étranger",
    "Albert Camus · Éditions Gallimard, sur Ex-libris",
    heading="L'Étranger",
    detail="Albert Camus · Éditions Gallimard"
)
LIST: Preview = Preview(
    "Pour changer le monde",
    "Une liste de Léa sur Ex-libris · 8 œuvres",
    heading="Pour changer le monde",
    kicker="Une liste de Léa · 8 œuvres",
    detail="Des livres qui donnent envie d'agir"
)


class RenderTests(unittest.TestCase):
    def test_carries_every_tag_a_preview_needs(self) -> None:
        html: str = render(Preview("L'Étranger", "Albert Camus, sur Ex-libris"), URLS)

        for tag in (
            '<meta property="og:title" content="L&#x27;Étranger">',
            '<meta property="og:description" content="Albert Camus, sur Ex-libris">',
            '<meta property="og:site_name" content="Ex-libris">',
            f'<meta property="og:url" content="{URLS.page}">',
            f'<meta property="og:image" content="{URLS.image}">',
            '<meta property="og:image:width" content="1200">',
            '<meta property="og:image:height" content="630">',
            '<meta property="og:image:type" content="image/jpeg">',
            '<meta name="twitter:card" content="summary_large_image">',
            '<meta name="robots" content="noindex">',
            f'<link rel="icon" type="image/png" href="{URLS.favicon}">',
            f'<link rel="apple-touch-icon" href="{URLS.apple_touch_icon}">',
            "<title>L&#x27;Étranger</title>",
            '<a href="https://inventaire.io/entity/wd:Q1?a=1&amp;b=2">'
        ):
            with self.subTest(tag=tag):
                self.assertIn(tag, html)

    def test_escapes_what_inventaire_returns(self) -> None:
        html: str = render(Preview('<script>alert("x")</script>', "a & b"), URLS)

        self.assertNotIn("<script>", html)
        self.assertIn("&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt;", html)
        self.assertIn('content="a &amp; b"', html)

    def test_a_book_shows_its_cover_title_and_byline(self) -> None:
        html: str = render(BOOK, BOOK_URLS)

        self.assertIn('<main class="landing landing--book">', html)
        self.assertIn(f'<img class="cover" src="{BOOK_URLS.book_cover}" alt=""', html)
        self.assertIn("<h1>L&#x27;Étranger</h1>", html)
        self.assertIn('<p class="detail">Albert Camus · Éditions Gallimard</p>', html)
        self.assertNotIn('class="kicker"', html)

    def test_a_list_shows_what_it_is_its_name_and_its_description_without_a_cover(self) -> None:
        html: str = render(LIST, URLS)

        self.assertIn('<main class="landing">', html)
        self.assertIn('<p class="kicker">Une liste de Léa · 8 œuvres</p>', html)
        self.assertIn("<h1>Pour changer le monde</h1>", html)
        self.assertIn('<p class="detail">Des livres qui donnent envie d&#x27;agir</p>', html)
        self.assertNotIn('class="cover"', html)

    def test_an_object_without_kicker_or_detail_shows_its_name_alone(self) -> None:
        html: str = render(Preview("Gallimard sur Ex-libris", "Vos livres", heading="Gallimard"), URLS)

        self.assertIn("<h1>Gallimard</h1>", html)
        self.assertNotIn('class="kicker"', html)
        self.assertNotIn('class="detail"', html)

    def test_the_generic_page_shows_the_brand_and_nothing_of_an_object(self) -> None:
        html: str = render(GENERIC, URLS)

        self.assertIn('<main class="landing landing--generic">', html)
        self.assertIn('<h1 class="brand brand--alone">', html)
        self.assertEqual(html.count("<h1"), 1)
        for absent in ('class="object"', 'class="cover"', 'class="kicker"', 'class="detail"'):
            with self.subTest(absent=absent):
                self.assertNotIn(absent, html)

    def test_every_page_leads_to_both_stores_and_to_inventaire(self) -> None:
        for preview, urls in ((GENERIC, URLS), (BOOK, BOOK_URLS), (LIST, URLS)):
            html: str = render(preview, urls)
            for expected in (
                f'<a class="badge badge--app-store" href="{APP_STORE_URL}">',
                f'<a class="badge badge--google-play" href="{GOOGLE_PLAY_URL}">',
                'alt="Télécharger dans l\'App Store"',
                'alt="Disponible sur Google Play"',
                f'<meta name="apple-itunes-app" content="app-id=6795534325, app-argument={URLS.page}">',
                '<a href="https://inventaire.io/entity/wd:Q1?a=1&amp;b=2">Continuer sur inventaire.io\u00a0→</a>',
                "Ex-libris s'appuie sur inventaire.io, une base de livres libre et ouverte.",
                "Votre compte inventaire.io fonctionne dans l'app.",
                "Vos livres, et ceux qui circulent",
                f'<link rel="stylesheet" href="{URLS.stylesheet}">',
                '<meta name="viewport" content="width=device-width, initial-scale=1">'
            ):
                with self.subTest(heading=preview.heading, expected=expected):
                    self.assertIn(expected, html)

    def test_only_a_book_s_own_page_shows_the_app_clip_card(self) -> None:
        book: str = render(replace(BOOK, opens_app_clip=True), BOOK_URLS)

        self.assertIn(
            f'<meta name="apple-itunes-app" content="app-id=6795534325, app-argument={URLS.page}, '
            'app-clip-bundle-id=studio.lunabee.nouveau-recit.Clip, app-clip-display=card">',
            book
        )
        for preview in (GENERIC, LIST, BOOK):
            with self.subTest(heading=preview.heading):
                self.assertNotIn("app-clip", render(preview, URLS))

    def test_escapes_every_text_and_url_the_page_shows(self) -> None:
        hostile: str = '<script>alert("x")</script>'
        preview: Preview = Preview(hostile, hostile, heading=hostile, kicker=hostile, detail=hostile)
        urls: PageURLs = replace(BOOK_URLS, page=f"https://link.exlibris.lunabee.ovh/users/{hostile}", book_cover=hostile)

        html: str = render(preview, urls)

        self.assertNotIn("<script>", html)
        self.assertNotIn('"x"', html)
        self.assertEqual(html.count("&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt;"), 10)


INVITATION_URLS: PageURLs = replace(
    URLS,
    page="https://link.exlibris.lunabee.ovh/invite/L%C3%A9a",
    inventaire="https://inventaire.io/users/L%C3%A9a",
    photo="https://link.exlibris.lunabee.ovh/og/user/7a1c9e0b2d4f6a8c0e2b4d6f8a0c2e4b6d8f0a1c.jpg",
    app="exlibris://invite/L%C3%A9a"
)
INVITATION: Invitation = Invitation(
    "Léa t’a invité·e à utiliser Ex-libris",
    INVITATION_PITCH,
    heading="Léa",
    photo_url="/img/users/7a1c9e0b2d4f6a8c0e2b4d6f8a0c2e4b6d8f0a1c"
)


class InvitationPageTests(unittest.TestCase):
    def test_shows_the_reader_s_photo_name_and_what_they_did(self) -> None:
        html: str = render(INVITATION, INVITATION_URLS)

        self.assertIn('<main class="landing landing--invitation">', html)
        self.assertIn(f'<img class="photo" src="{INVITATION_URLS.photo}" alt="" width="96" height="96">', html)
        self.assertIn("<h1>Léa</h1>", html)
        self.assertIn('<p class="invited">t’a invité·e à utiliser Ex-libris</p>', html)
        self.assertEqual(html.count("<h1"), 1)

    def test_a_reader_without_a_picture_shows_none(self) -> None:
        html: str = render(INVITATION, replace(INVITATION_URLS, photo=None))

        self.assertNotIn('class="photo"', html)
        self.assertIn("<h1>Léa</h1>", html)

    def test_says_what_ex_libris_is_for_without_a_title_then_two_steps_to_the_app(self) -> None:
        html: str = render(INVITATION, INVITATION_URLS)

        for expected in (
            "<p>Range ta bibliothèque, partage tes listes, prête tes livres à tes ami·es.</p>",
            '<li><span class="step-number">1</span>',
            '<p class="step-label">Télécharge l’app</p>',
            f'<a class="badge badge--app-store" href="{APP_STORE_URL}">',
            f'<a class="badge badge--google-play" href="{GOOGLE_PLAY_URL}">',
            '<li><span class="step-number">2</span>',
            '<p class="step-label">Appuie à nouveau sur <a href="exlibris://invite/L%C3%A9a">ce lien</a></p>',
            '<a href="https://inventaire.io/users/L%C3%A9a">Continuer sur inventaire.io\u00a0→</a>',
            "Ex-libris s'appuie sur inventaire.io, une base de livres libre et ouverte.",
            "Ton compte inventaire.io fonctionne dans l'app.",
            '<meta name="apple-itunes-app" content="app-id=6795534325, app-argument='
            'https://link.exlibris.lunabee.ovh/invite/L%C3%A9a">'
        ):
            with self.subTest(expected=expected):
                self.assertIn(expected, html)
        for absent in ("<h2>", "Vos livres, et ceux qui circulent", "Rangez votre", "Votre compte", 'class="kicker"'):
            with self.subTest(absent=absent):
                self.assertNotIn(absent, html)

    def test_its_tags_carry_the_invitation_and_the_static_image(self) -> None:
        html: str = render(INVITATION, INVITATION_URLS)

        self.assertIn('<meta property="og:title" content="Léa t’a invité·e à utiliser Ex-libris">', html)
        self.assertIn(f'<meta property="og:description" content="{INVITATION_PITCH}">', html)
        self.assertIn(f'<meta property="og:image" content="{URLS.image}">', html)

    def test_escapes_the_reader_and_every_url(self) -> None:
        hostile: str = '<script>alert("x")</script>'
        invitation: Invitation = replace(INVITATION, title=hostile, heading=hostile)
        urls: PageURLs = replace(INVITATION_URLS, photo=hostile, app=f'exlibris://invite/"{hostile}')

        html: str = render(invitation, urls)

        self.assertNotIn("<script>", html)
        self.assertNotIn('href="exlibris://invite/"', html)
        self.assertIn("&lt;script&gt;", html)
