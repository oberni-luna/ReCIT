"""The page of a link opened without the app: the object it names and the way to the app or to
inventaire.io for people, Open Graph and Twitter tags for link-preview robots."""

from dataclasses import dataclass
from html import escape

from .tags import INVITATION_PITCH, NO_BREAK_SPACE, SITE_NAME, Invitation, Preview

IMAGE_WIDTH: int = 1200
IMAGE_HEIGHT: int = 630
APP_STORE_ID: str = "6795534325"
APP_CLIP_ID: str = "studio.lunabee.nouveau-recit.Clip"
APP_STORE_URL: str = f"https://apps.apple.com/app/id{APP_STORE_ID}"
GOOGLE_PLAY_URL: str = "https://play.google.com/store/apps/details?id=studio.lunabee.exlibris.android"
THEME_COLOR: str = "#344E41"
ACCOUNT_NOTE: str = "Votre compte inventaire.io fonctionne dans l'app."
INVITATION_ACCOUNT_NOTE: str = "Ton compte inventaire.io fonctionne dans l'app."


@dataclass(frozen=True)
class PageURLs:
    """The absolute URLs a page names."""

    page: str
    image: str
    favicon: str
    apple_touch_icon: str
    inventaire: str
    assets: str
    """Where the page's stylesheet, fonts and badges are, ending in `/`."""
    stylesheet: str
    """The stylesheet, versioned by its content so a deploy reaches browsers that kept the old one."""
    book_cover: str | None = None
    """The book's cover alone, `None` when the page shows none."""
    photo: str | None = None
    """The inviting reader's picture, `None` when the page shows none."""
    app: str | None = None
    """The invitation under the app's own scheme, `exlibris://invite/<username>`; `None` for
    every other link."""


def render(preview: Preview, urls: PageURLs) -> str:
    """The page of `preview`, every value HTML-escaped."""
    title: str = escape(preview.title)
    description: str = escape(preview.description)
    page: str = escape(urls.page)
    app_clip: str = f", app-clip-bundle-id={APP_CLIP_ID}, app-clip-display=card" if preview.opens_app_clip else ""
    return f"""<!doctype html>
<html lang="fr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title}</title>
<meta name="robots" content="noindex">
<meta name="description" content="{description}">
<meta name="theme-color" content="{THEME_COLOR}">
<meta name="apple-itunes-app" content="app-id={APP_STORE_ID}, app-argument={page}{app_clip}">
<meta property="og:site_name" content="{SITE_NAME}">
<meta property="og:type" content="website">
<meta property="og:locale" content="fr_FR">
<meta property="og:title" content="{title}">
<meta property="og:description" content="{description}">
<meta property="og:url" content="{page}">
<meta property="og:image" content="{escape(urls.image)}">
<meta property="og:image:type" content="image/jpeg">
<meta property="og:image:width" content="{IMAGE_WIDTH}">
<meta property="og:image:height" content="{IMAGE_HEIGHT}">
<meta name="twitter:card" content="summary_large_image">
<link rel="icon" type="image/png" href="{escape(urls.favicon)}">
<link rel="apple-touch-icon" href="{escape(urls.apple_touch_icon)}">
<link rel="stylesheet" href="{escape(urls.stylesheet)}">
</head>
<body>
{_landing(preview, urls)}
</body>
</html>
"""


def _landing(preview: Preview, urls: PageURLs) -> str:
    """The brand, then the object or, when there is none, the brand again in large, then the way
    to the app and to inventaire.io; for an invitation, the reader then the two steps to the app."""
    icon: str = escape(urls.apple_touch_icon)
    if isinstance(preview, Invitation) and preview.heading is not None and urls.app is not None:
        return f"""<main class="landing landing--invitation">
<p class="brand"><img src="{icon}" alt="" width="36" height="36">{SITE_NAME}</p>
<div class="content">
{_inviter(preview.heading, urls.photo)}
{_steps(urls, urls.app)}
</div>
</main>"""
    if preview.heading is None:
        return f"""<main class="landing landing--generic">
<div class="content">
<h1 class="brand brand--alone"><img src="{icon}" alt="" width="60" height="60">{SITE_NAME}</h1>
{_download(urls)}
</div>
</main>"""
    modifier: str = " landing--book" if urls.book_cover else ""
    return f"""<main class="landing{modifier}">
<p class="brand"><img src="{icon}" alt="" width="36" height="36">{SITE_NAME}</p>
<div class="content">
{_object(preview, preview.heading, urls.book_cover)}
{_download(urls)}
</div>
</main>"""


def _object(preview: Preview, heading: str, book_cover: str | None) -> str:
    cover: str = (
        f'<img class="cover" src="{escape(book_cover)}" alt="" width="168" height="252">\n'
        if book_cover
        else ""
    )
    kicker: str = f'<p class="kicker">{escape(preview.kicker)}</p>\n' if preview.kicker else ""
    detail: str = f'\n<p class="detail">{escape(preview.detail)}</p>' if preview.detail else ""
    return f"""<section class="object">
{cover}<div class="about">
{kicker}<h1>{escape(heading)}</h1>{detail}
</div>
</section>"""


def _inviter(username: str, photo: str | None) -> str:
    """The inviting reader: their picture when they have one, their name, what they did."""
    picture: str = (
        f'<img class="photo" src="{escape(photo)}" alt="" width="96" height="96">\n'
        if photo
        else ""
    )
    return f"""<section class="object">
{picture}<div class="about">
<h1>{escape(username)}</h1>
<p class="invited">t’a invité·e à utiliser {SITE_NAME}</p>
</div>
</section>"""


def _download(urls: PageURLs) -> str:
    return f"""<section class="download">
<div class="pitch">
<h2>Vos livres, et ceux qui circulent</h2>
<p>Rangez votre bibliothèque, partagez vos listes, prêtez et donnez vos livres à vos ami·es.</p>
</div>
{_badges(urls)}
{_elsewhere(urls, ACCOUNT_NOTE)}
</section>"""


def _steps(urls: PageURLs, app: str) -> str:
    """What to do once invited: get the app, then touch the link again — through the app's scheme,
    since Safari opens the app on no https link of the page's own domain."""
    return f"""<section class="download">
<div class="pitch">
<p>{escape(INVITATION_PITCH)}</p>
</div>
<ol class="steps">
<li><span class="step-number">1</span><div class="step">
<p class="step-label">Télécharge l’app</p>
{_badges(urls)}
</div></li>
<li><span class="step-number">2</span><div class="step">
<p class="step-label">Appuie à nouveau sur <a href="{escape(app)}">ce lien</a></p>
</div></li>
</ol>
{_elsewhere(urls, INVITATION_ACCOUNT_NOTE)}
</section>"""


def _badges(urls: PageURLs) -> str:
    assets: str = escape(urls.assets)
    return f"""<div class="badges">
<a class="badge badge--app-store" href="{escape(APP_STORE_URL)}"><img src="{assets}app-store-badge.svg" \
alt="Télécharger dans l'App Store" width="152" height="48"></a>
<a class="badge badge--google-play" href="{escape(GOOGLE_PLAY_URL)}"><img src="{assets}google-play-badge.png" \
alt="Disponible sur Google Play" width="162" height="63"></a>
</div>"""


def _elsewhere(urls: PageURLs, account_note: str) -> str:
    """The way to inventaire.io, and what Ex-libris owes it; `account_note` in the page's own
    person, tu on the invitation, vous everywhere else."""
    return f"""<hr>
<div class="elsewhere">
<a href="{escape(urls.inventaire)}">Continuer sur inventaire.io{NO_BREAK_SPACE}→</a>
<p class="note">Ex-libris s'appuie sur inventaire.io, une base de livres libre et ouverte. \
{account_note}</p>
</div>"""
