# A link opened without the app lands on a download page

Shipped on 2026-12-13, server side only (issue #178, PR #179). A `link.exlibris.lunabee.ovh` link opened where
Ex-libris is not installed (a phone without the app, a desktop, a link typed in Safari) used to `302` to the same page
on inventaire.io. It now shows a page of its own: the object the link names, a block to download Ex-libris from the App
Store or Google Play, and « Continuer sur inventaire.io → » under it. Deployed and checked with `curl`; the phone tests
of the PR were left to Olivier. Mock-ups: Figma page `Social Preview`, section `Lien sans l'app · page de
téléchargement` (`1245:9`, see [figma-library](../design-system/figma-library.md)). Glossary: « Page de
téléchargement ».

## What it does

- **Who sees it.** Anyone who reaches the server on one of the seven app paths (`/entity`, `/items`, `/lists`,
  `/lists/<id>/element/<id>`, `/shelves`, `/users`, `/groups`). The installed app still opens the link before any
  request. Every other path (`/about`, `/`) keeps the `302` to inventaire.io. `/invite` joined them in
  [0108](0108-personal-invite-link.md), with its own page.
- **One page for people and robots.** The same HTML answers both; its `og:` tags are byte-identical to the preview
  page of [0099](0099-link-previews.md), so shares in iMessage, WhatsApp and the rest look as before.
- **The object first**, read exactly as the previews read it:
  - a book (`/entity` of a work or an edition, `/items`, a list's element): its cover (480 × 720), title, and the line
    the preview's description carries;
  - a list, an étagère, a reader, a group, an author: a small caps line saying what it is (« Une liste de Léa ·
    8 œuvres », « Une étagère de … · N livres », « Lecteur·ice », « Un groupe · N membres », « Auteur·ice »), the name,
    then the description when there is one;
  - private, missing, malformed, or inventaire.io down: the brand alone, nothing about the object.
- **Download block, always the same.** « Vos livres, et ceux qui circulent », « Rangez votre bibliothèque, partagez
  vos listes, prêtez et donnez vos livres à vos ami·es. », then the official French badges, App Store first
  (`apps.apple.com/app/id6795534325`, Google Play `studio.lunabee.exlibris.android`).
- **Below it.** « Continuer sur inventaire.io → » links the same path on inventaire.io, then a small note:
  « Ex-libris s'appuie sur inventaire.io, une base de livres libre et ouverte. Votre compte inventaire.io fonctionne
  dans l'app. »
- **iOS Smart App Banner.** `apple-itunes-app` with `app-argument` = the link: Safari offers to open or get the app.
- **Layout.** Phone: one column. From 900 px wide, a book sits in two columns, the object on the left. Night green
  ground with the blurred wall of covers, cream text, Alegreya titles, Open Sans text. Everything is served by the
  service itself: no third-party font, script or tracker. French only.

## Technical surface

- **Service** — `scripts/deeplinks/preview/`, the one of [0099](0099-link-previews.md):
  - `tags.py`: `Preview` carries page-only fields `heading`, `kicker`, `detail` (`compare=False`), filled by every
    builder. `heading=None` means no object, so the generic layout.
  - `cover.py`: one download makes both the 1200 × 630 OG image and the plain 480 × 720 cover (`CoverImage.PREVIEW`,
    `CoverImage.BOOK`, folder `book/`), served at `/og/book/<key>.jpg`. A cover cached before this change gets its plain
    copy on the next page that names it. `MAX_COVERS` counts books, two files each (about 1 GB); pruning removes both.
  - `page.py` writes the page, every value escaped. `site.py` serves the stylesheet, fonts and badges from `assets/`
    under `/og/`, with their types.
- **nginx** — the seven app paths go to the service for everyone. The user-agent `map`, the `418` named location and
  `recursive_error_pages` are gone. Rate limit, cache (1 h, key = path without query) and the fallback stay: the
  service down, or a `429`/`5xx`, still gives the `302` to the same path on inventaire.io, query kept.
- **Deploy** — `scripts/deeplinks/deploy.sh` ends with one iPhone Safari request on a book (status, both store links,
  the banner), `/about` expecting `302`, and the stylesheet; the robot checks are unchanged.
- **Tests** — 91 cases in the `python:3.13-slim` container: the page per kind of link, the generic fallback, escaping.

## Pitfalls

- **The page cache is shared with the previews.** A change of copy or layout shows after up to an hour, unless
  `/var/cache/nginx/exlibris-preview` is emptied on the VPS.
- **The badges are the stores' own files.** Apple's SVG and Google's PNG, unretouched; Google's transparent margins are
  cropped by CSS, not in the file. Replace them from the stores' badge pages, never redraw them.
