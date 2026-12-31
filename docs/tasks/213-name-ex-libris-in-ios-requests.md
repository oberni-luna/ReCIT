---
issue: 213
status: to-close
wiki: [[architecture]]
note: asked so that inventaire.io's developer can measure the traffic coming from Ex-libris
created: 2026-12-22
---

## Context / Decisions

- Android already sends `User-Agent: Ex-libris/<version> (Android)` on every request. iOS sets nothing, so iOS sends its default, built from the target's name and build number (`ReCIT_iOS/26 CFNetwork/…`).
- iOS sends `User-Agent: Ex-libris/<version> (iOS)`: one filter, `Ex-libris/`, covers both apps.
- The header is set on each request, not on a session: `URLSession.shared` carries the signed-in calls and their cookies, and takes no configuration.
- Images get it too, including those hosted elsewhere (Wikimedia), as on Android.
- Out of scope: a cover previewed from a pasted address and the Gravatar photo. Both go to other servers.

## Acceptance criteria

- [x] An API call, signed in or public, carries `User-Agent: Ex-libris/<version> (iOS)`.
- [x] Sign-in, sign-up, availability checks, password reset and sign-out carry it.
- [x] Covers and photos are fetched with it.
- [x] `<version>` is the version shown at the foot of the Profil.
- [x] Signing in, staying signed in and signing out behave as before.

## Implementation

- `URLSession+UserAgent.swift` (new): `URLSession.userAgent`, `identifiedData(for:)`, `identifiedData(from:)`. The request is copied, the header set, then sent through the session it was called on: cookies, jar and keychain untouched (ADR 0008).
- `APIService.perform` and the five sends of `AuthService` go through it, so do the four image and page loaders (`ImageLoader`, `SpineStripLoader`, `DominantColorExtractor`, `EditionPagesLoader`).
- `AppVersion` is `nonisolated`, to be read outside the main actor.
- Left on `data(from:)`: `CoverURLPreview` and the Gravatar photo in `UserModel+Profile`.
- Written before the task existed, then moved onto this branch.

## Review

### Round 1 — validation (2026-12-22)

- 🟡 [correctness] no test on the authentication calls → fixed, one test over the six calls
- 🟡 [correctness] `CLAUDE.md` named the wrong exceptions → fixed
- 🟡 [style] prose in two file headers → fixed

### Round 2 (2026-12-22)

clean · style ✓ · elegance ✓ · structure ✓ · correctness ✓

## Verification

- Build and SwiftLint green, baseline untouched. Full suite green on iPhone 17: 1514 passed, 4 of them in `UserAgentTests`.
- Not run: the app against inventaire.io, the e2e scenario.
