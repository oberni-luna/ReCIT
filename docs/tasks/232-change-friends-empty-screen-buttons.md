---
issue: 232
status: to-close
wiki: "[[features/0106-painted-empty-screens]]"
note: Inverser les 2 boutons de l'écran vide des ami·es, pour la 1.14 avec l'App Clip.
created: 2026-12-31
---

## Context / Decisions

- Demande : sur l'écran vide de Réseau › Ami·es, « Inviter des ami·es » passe en bouton primary, « Ajouter des ami·es » en secondary, en dessous.
- Part dans la 1.14 avec l'App Clip, via le sprint « Partage de livre ».
- iOS seulement : les écrans vides avec tableau n'existent pas sur Android.
- L'écran vide d'Activité garde ses boutons.
- Les libellés, les actions et les identifiants d'accessibilité ne changent pas : seuls l'ordre et le style changent.
- Code :
  - `Features/Network/FriendsSegmentView.swift` construit l'écran.
  - `Features/Components/PaintedEmptyState/PaintedEmptyStateView.swift` n'accepte un partage qu'en second bouton (`secondaryShare`). Il faut l'accepter en premier.
  - `secondaryShare` n'a pas d'autre appelant que cet écran et une preview. S'il ne sert plus, il est supprimé.
- Si `myUser` est absent, le lien d'invitation n'existe pas : seul « Ajouter des ami·es » s'affiche, comme second bouton.
- La fiche `0106-painted-empty-screens.md` donne l'ordre des boutons : à mettre à jour à la clôture.

## Acceptance criteria

- [ ] Réseau › Ami·es sans ami·e → « Inviter des ami·es » s'affiche en primary, au-dessus de « Ajouter des ami·es » en secondary.
- [ ] Toucher « Inviter des ami·es » → la feuille de partage s'ouvre avec mon lien d'invitation.
- [ ] Toucher « Ajouter des ami·es » → l'écran « Ajouter des ami·es lecteur·ices » s'ouvre.
- [ ] Les deux boutons sont lisibles en clair et en sombre.
- [ ] Les autres écrans vides (Activité, Groupes, Listes) gardent leurs boutons.

## Implementation

- `PaintedEmptyStateView`: one optional `PaintedEmptyStateSlotButton` per slot. `primaryShare` added, `secondaryShare` removed (no caller left).
- `PaintedEmptyStateSlotButton` (new): an action or a share, enum private. Kept out of `PaintedEmptyStateButton.swift`, which the App Clip target also compiles.
- `FriendsSegmentView`: `primaryShare` (invite), then `secondaryAction` (add friends). Identifiers unchanged.
- Rebased on the sprint after #218 to #221 landed. Build ✅, SwiftLint clean. Tests, simulator in French: 1537 passed, 0 failed, 1 skipped (production-server suite).
- Two tests unrelated to this diff: `WorkEditionResolverTests/resolvesTheFrenchEdition()` fails on an English simulator, `RequestPacerTests/runsInOrder()` failed once in a full run (order of two `async let` not guaranteed), then passed.

## Review

**Round `validation`.** Lenses: style ✓ · elegance ✓ · structure ✓ · correctness ✓

- 🟡 PaintedEmptyStateView.swift:79 — [style] private `@ViewBuilder` func instead of a `View` struct → fixed: `PaintedEmptyStateSlotButton`.
- Second pass clean.

## Verification

User validated on their iPhone, before the review fix (same views rendered). Not run by agent.

## Feedback
