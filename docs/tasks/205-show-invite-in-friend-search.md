---
issue: 205
status: to-close
wiki: [[features/0018-reader-network]], [[features/0100-email-invitations]]
note: L'invitation reste proposée sur l'écran d'ajout d'ami·es, recherche ou pas.
created: 2026-12-21
---

## Context / Decisions

- **Écran « Ajouter des ami·es lecteur·ices »** (`ReaderSearchView`) : la section « Pas encore sur inventaire.io ? » s'affiche toujours, en dernier.
  - Au repos : après « Demandes en cours », ou après l'explication quand il n'y a pas de demande.
  - Pendant une recherche : après les résultats, ou après « Aucun résultat ».
  - Aujourd'hui elle n'apparaît qu'à partir du premier caractère tapé.
- Le bouton dit « Inviter un·e ami·e » (chaîne de #203) au lieu de « Inviter des ami·es », et partage toujours le lien d'invitation de #194.
- L'en-tête « Pas encore sur inventaire.io ? » ne change pas.
- Bloqué par #194 (le lien) et #203 (la chaîne).
- **Hors périmètre** : Android, l'invitation par e-mail.

## Acceptance criteria

- [ ] Écran ouvert, champ vide, sans demande en cours : l'explication, puis « Pas encore sur inventaire.io ? » avec « Inviter un·e ami·e ».
- [ ] Champ vide, avec des demandes en cours : « Demandes en cours », puis la section d'invitation.
- [ ] Une recherche avec résultats : les résultats, puis la section d'invitation.
- [ ] Une recherche sans résultat : « Aucun résultat », puis la section d'invitation.
- [ ] « Inviter un·e ami·e » → feuille de partage avec `link.exlibris.lunabee.ovh/invite/<moi>`.

## Implementation

stacked on: wa/203-change-reseau-add-menus — rebased onto its final state at close

- `ReaderSearchView` : la section « Pas encore sur inventaire.io ? » ne dépend plus de `isQuerying`, seulement de `myUser`. Elle était déjà la dernière de la `List`, l'ordre ne bouge pas.
- Son bouton lit `network.invite_friend` (« Inviter un·e ami·e ») au lieu de `empty_state.action.invite_friends`, gardée pour l'état vide peint.
- Id `e2e.addFriends.share`, sujet et en-tête inchangés ; le partage passe par `DeepLinkShareLink.invite(from:)` (#203).
- Build : `** BUILD SUCCEEDED **` (iPhone 17, SwiftLint propre).

## Review

### Round 1 — validation (2026-12-21)

Rebased onto #203 at close (#194, #202, #206 landed in `sprint/reseau`); the row now builds its share through #203's `DeepLinkShareLink.invite(from:)` (conflict resolved onto it).

clean · style ✓ · elegance ✓ · structure ✓ · correctness ✓

## Verification

- manual validation — not run by agent (l'implementer n'avait pas d'outil de simulateur)
