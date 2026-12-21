---
issue: 204
status: to-close
wiki: [[features/0018-reader-network]], [[features/0028-network-tab-and-groups]], [[features/0106-painted-empty-screens]]
note: Chercher et inviter sous la liste de mes ami·es, comme sous mes groupes.
created: 2026-12-21
---

## Context / Decisions

- **Segment Ami·es** (`FriendsSegmentView`) : une section en bas, sous la section « Ami·es », comme « Rejoindre un groupe / Créer un groupe » sous Groupes.
  - « Chercher un·e ami·e » → pousse « Ajouter des ami·es lecteur·ices ».
  - « Inviter un·e ami·e » → feuille de partage du lien d'invitation de #194.
  - Même style que la section de Groupes : `action300`, `foregroundTinted`, sans en-tête.
- La ligne « Ajouter des ami·es lecteur·ices » à la fin de la section « Ami·es » disparaît : la nouvelle section la remplace.
- Sans ami·e, l'état vide peint (#193) reste tel quel, sans la nouvelle section : il porte déjà les deux actions.
- Les libellés viennent de #203, qui crée les chaînes. Bloqué par #194 (le lien) et #203 (les chaînes).
- **Hors périmètre** : Android.

## Acceptance criteria

- [ ] Avec au moins un·e ami·e : sous la section « Ami·es », une section « Chercher un·e ami·e », « Inviter un·e ami·e ».
- [ ] La section « Ami·es » ne finit plus par « Ajouter des ami·es lecteur·ices ».
- [ ] « Chercher un·e ami·e » → écran « Ajouter des ami·es lecteur·ices ».
- [ ] « Inviter un·e ami·e » → feuille de partage avec `link.exlibris.lunabee.ovh/invite/<moi>`.
- [ ] Sans ami·e : l'état vide peint, sans la nouvelle section.

## Implementation

stacked on: wa/206-add-counts-to-network-headers (landed), wa/203-change-reseau-add-menus — rebased onto its final state at close

- `FriendsSegmentView` : avec au moins un·e ami·e, une section après « Ami·es » : « Chercher un·e ami·e » (`NavigationLink` vers `.addFriends`, id `e2e.profile.addFriends` gardé) et « Inviter un·e ami·e » (`DeepLinkShareLink.invite(from:)` de #203, id `e2e.friends.inviteFriend`, masqué sans `myUser`). Style de la section de Groupes, partagé par `View.networkActionStyle()` (`Features/Network/View+networkActionStyle.swift`) ; les deux `link(_:)` privés retirés.
- La ligne « Ajouter des ami·es lecteur·ices » en fin de section « Ami·es » est retirée. La clé reste (titre de `ReaderSearchView`).
- Synchro en cours et état vide peint : inchangés, sans la nouvelle section.
- Build : `** BUILD SUCCEEDED **` (iPhone 17, SwiftLint propre).

## Review

### Round 1 — validation (2026-12-21)

Rebased onto #203 at close (#194, #202, #206 landed in `sprint/reseau`).

- 🟡 [elegance] the action-row look (`action300`, `foregroundTinted`) written in three places → fixed: `View.networkActionStyle()`, used by Ami·es and Groupes; both private `link(_:)` helpers removed.
- 🟡 [elegance] the invite share built by hand again → fixed: `DeepLinkShareLink.invite(from:)`, added by #203.

### Round 2 — autofix delta

clean · style ✓ · elegance ✓ · structure ✓ · correctness ✓

## Verification

- manual validation — not run by agent (l'implementer n'avait pas d'outil de simulateur)
