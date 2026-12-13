---
issue: 178
status: to-close
wiki: [[0092-entity-deep-links]], [[0099-link-previews]], [[figma-library]]
note: Sur la partie backend des deeplinks, sans l'app on est redirigé vers inventaire.io. Je veux une petite landing page pour télécharger Ex-libris (badges App Store) avec en dessous « Continuer sur inventaire.io ».
created: 2026-12-10
---

## Context / Decisions

> Sur la petite partie backend qu'on a déployé pour les deeplinks, je voudrais faire un changement : aujourd'hui si l'utilisateur n'a pas l'App ça le redirige vers inventaire.io. Maintenant je veux que si l'utilisateur n'a pas l'App sur son device, on arrive sur une petite landing page pour télécharger Ex-Libris (avec les badges App Store) et qu'il y ait en dessous le lien pour « Continuer sur inventaire.io ».

Server only: `scripts/deeplinks/` (nginx site + the `preview/` Python service). No app change.

- **Who sees it.** Anyone who opens one of the seven app paths (`/entity`, `/items`, `/lists`, `/lists/<id>/element/<id>`, `/shelves`, `/users`, `/groups`) and lands on the server: phone without the app, desktop, or a link typed in Safari's address bar. The installed app still opens the link before any request. Every other path keeps today's `302` to inventaire.io.
- **One page for people and robots.** The preview service (#161) answers everyone on the seven paths with the landing HTML, which carries the same `og:` tags as today's preview page. nginx stops sorting by user agent on those paths; the `$exlibris_preview_robot` map goes if nothing else uses it. Rate limit, cache (1 h, key = path as sent, no query) and fallback stay: service failing or `429` → `302` to the same path on inventaire.io.
- **The object first.** Read exactly as the previews read it (`previews.py`, `tags.py`):
  - book (`/entity` of a work or an edition, `/items`, a list's element): cover, title, authors · publisher;
  - list, étagère, reader, group, author: a small caps line saying what it is (« UNE LISTE DE LÉA · 8 ŒUVRES »), the name, one line of description;
  - private, missing, malformed, inventaire.io down: the brand alone, nothing about the object.
- **Download block, always the same.** « Vos livres, et ceux qui circulent », « Rangez votre bibliothèque, partagez vos listes, prêtez et donnez vos livres à vos ami·es. », then both badges, App Store first: official French badge files from Apple and Google, unretouched. App Store `https://apps.apple.com/app/id6795534325`, Google Play `https://play.google.com/store/apps/details?id=studio.lunabee.exlibris.android`.
- **Below it.** « Continuer sur inventaire.io → » links the same path on `https://inventaire.io` (today's redirect, now a link). Under it, small: « Ex-libris s'appuie sur inventaire.io, une base de livres libre et ouverte. Votre compte inventaire.io fonctionne dans l'app. » Copy validated in the grill.
- **iOS Smart App Banner.** `<meta name="apple-itunes-app" content="app-id=6795534325, app-argument=<the link>">`: Safari offers « Ouvrir » when the app is installed.
- **Layout.** Phone: one column, 345 wide, brand on top, object, then the download block pinned low. Desktop: same page, two columns, object on the left. Night green background with the blurred wall of covers, cream text, Alegreya titles, Open Sans text. All assets self-hosted by the service (no third-party fonts or scripts).
- **French only**, like the previews.
- **Out of scope:** analytics, QR code on desktop, English, store detection by user agent.
- **Design.** Figma page `Social Preview` (`1106:15270`), section `Lien sans l'app · page de téléchargement` (`1245:9`): `L1 · Livre · iPhone` (`1245:14`), `L2 · Liste · iPhone` (`1245:55`), `L3 · Privé ou introuvable · iPhone` (`1245:95`), `L4 · Livre · Ordinateur` (`1245:131`), spec panel (`1245:172`). New components on `Screens · Components`, section `Landing · composants` (`1244:868`): `Landing / Background` (`1244:869`) and `Landing / Store Badge` (`1244:887`, mock of the official badges).
- **Deploy.** `scripts/deeplinks/deploy.sh` as today; its closing checks gain one request as a person per kind of link (expect `200` with both store links) and one on a non-app path (expect `302`).

## Acceptance criteria

- `curl -A "Mozilla/5.0 (iPhone…) Safari" https://link.exlibris.lunabee.ovh/entity/isbn:<a book>` → `200`, HTML with the cover URL, the title, the authors, both store links and `https://inventaire.io/entity/isbn:<same>`.
- Same request as a robot (`facebookexternalhit`) → the same page, `og:title` / `og:description` / `og:image` unchanged from #161.
- `/lists/<id>` of a public list → its name and « Une liste de <name> · N œuvres »-style line, no cover.
- A private or unknown object → the generic page: brand, download block, « Continuer sur inventaire.io », no name or detail of the object.
- Preview service stopped → every app path answers `302` to the same path on inventaire.io.
- `/about` (not an app path) → still `302` to `https://inventaire.io/about`.
- The page carries `<meta name="apple-itunes-app" content="app-id=6795534325, app-argument=https://link.exlibris.lunabee.ovh/…">`.
- On an iPhone without Ex-libris: tapping a shared link opens the page as in Figma `L1`; « Télécharger dans l'App Store » opens Ex-libris in the App Store; « Continuer sur inventaire.io » opens the book on inventaire.io.
- On a desktop browser at 1280 wide: two columns as in Figma `L4`.
- On an iPhone with Ex-libris: tapping the link still opens the app (no regression).
- Service tests (`scripts/deeplinks/preview/tests`) cover the landing HTML per kind of link, the generic fallback, and the escaping of names.

## Implementation

- **Service** (`scripts/deeplinks/preview/`):
  - `tags.py`: `Preview` gains page-only fields `heading`, `kicker`, `detail` (`compare=False, kw_only`), filled by every builder. `heading=None` = no object → generic layout. og texts byte-identical.
  - `cover.py`: one download makes both the 1200 × 630 OG image and a 480 × 720 plain cover (`CoverImage.PREVIEW` / `.BOOK`, folder `book/`). A cached book without its plain cover gets it on next compose. `MAX_COVERS` counts books (≤ 2 files each, ~1 GB); prune removes the pair.
  - `page.py`: the landing HTML. Viewport, theme-color `#344E41`, `apple-itunes-app` with `app-argument` = page URL, og/twitter tags unchanged, every value escaped. Constants `APP_STORE_URL`, `GOOGLE_PLAY_URL`.
  - `site.py`: route `/og/book/<key>.jpg`; serves css, ttf, svg with their types.
  - `assets/`: `landing.css` (phone column, two columns ≥ 900 px for a book), Alegreya Bold + Open Sans Regular/Semibold TTF (`font-display: swap`), `landing-background.jpg` (32 KB copy of `background.png`), official badges `app-store-badge.svg` (Apple, FR) and `google-play-badge.png` (Google, FR, its transparent bands cropped by CSS).
- **nginx**: the seven app paths proxy to the service for everyone. Robot `map`, 418 trick, `@preview` and `recursive_error_pages` removed. Rate limit, cache key, 429/5xx → `302` inventaire.io fallback unchanged; other paths still `302`.
- **deploy.sh**: the old redirect check becomes: iPhone Safari request on a book (status, both store URLs, `apple-itunes-app`), `/about` → `302`, `/og/landing.css` → 200 `text/css`.
- **Proof**: 91 unittest cases green in `python:3.13-slim`. `bash -n deploy.sh`. Local Docker nginx + real service image: `nginx -t` ok; person and robot get the same 200 page on a book; `/about` → `302`; service stopped → app paths `302` with query kept. Not deployed.
- **Not in the brief**: kicker words « Lecteur·ice », « Un groupe · N membres », « Auteur·ice »; copy keeps « vous » as validated in the grill.

## Review

### Round validation — 2026-12-13

Scope: cumulative diff `0f3699bf..HEAD` + tree. LENSES: style ✓ · elegance ✓ · structure ✓ · correctness ✓.

- 🟡 `deploy.sh` — nginx page cache never emptied; people now read it → purge after `nginx -t`, before reload. **fixed**
- 🟡 `tags.py` — kicker « Lecteur·ice » not a glossary term → glossary row `Lecteur·ice` added (user yes), dropped from Ami·e's Also. **fixed**
- 🟡 `tags.py` — `compare=False` on page fields hid heading regressions → full equality; og tests compare `(title, description, cover_url)`. **fixed**
- 🟡 `tags.py` — `of_list` / `of_shelf` built the owner phrase twice → `whose` bound once, strings unchanged. **fixed**

Autofix 1 round → clean. 91 tests OK, `bash -n deploy.sh` OK. Code changed since deploy: refactor + deploy-time purge only, no page output change.

## Verification

- Deployed 2026-12-13 with `scripts/deeplinks/deploy.sh` (before the review round): person page 200 with both store links and `apple-itunes-app`, `/about` 302, assets 200 with their types, robot og tags unchanged.
- Phone checks (iPhone with/without the app, badge, « Continuer sur inventaire.io », iMessage share): Olivier's.

## Feedback
