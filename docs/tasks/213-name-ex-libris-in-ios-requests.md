---
issue: 213
status: todo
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

- [ ] An API call, signed in or public, carries `User-Agent: Ex-libris/<version> (iOS)`.
- [ ] Sign-in, sign-up, availability checks, password reset and sign-out carry it.
- [ ] Covers and photos are fetched with it.
- [ ] `<version>` is the version shown at the foot of the Profil.
- [ ] Signing in, staying signed in and signing out behave as before.
