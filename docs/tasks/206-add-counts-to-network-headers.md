---
issue: 206
status: to-close
wiki: [[features/0018-reader-network]], [[features/0028-network-tab-and-groups]]
note: Le nombre d'ami·es et de groupes dans l'en-tête de leur section.
created: 2026-12-21
---

## Context / Decisions

- **Segment Ami·es** (`FriendsSegmentView`) : l'en-tête de la section « Ami·es » devient « Ami·es • 38 ».
- **Segment Groupes** (`GroupsSegmentView`) : l'en-tête « Mes groupes » devient « Mes groupes • 4 ».
- Même format que les onglets « Livres • 8 » et « Inventaire • 540 » : le libellé, ` • `, le nombre groupé selon la langue.
- Le nombre = les lignes de la section : mes ami·es (`relation == .friend`), mes groupes (`MyGroups.mine`).
- Les autres sections (invitations, demandes envoyées) ne changent pas.
- Pendant la première synchronisation, l'en-tête « Ami·es » reste sans nombre au-dessus de `SyncingInlineRow`.
- **Hors périmètre** : Android.

## Acceptance criteria

- [ ] Avec 38 ami·es : l'en-tête de la section dit « Ami·es • 38 ».
- [ ] Avec 4 groupes : l'en-tête dit « Mes groupes • 4 ».
- [ ] Accepter une invitation d'ami·e → le nombre augmente de 1 sur place.
- [ ] Quitter un groupe → le nombre baisse de 1 sur place.
- [ ] Première synchronisation en cours : « Ami·es » sans nombre.

## Implementation

- `FriendsSegmentView` : en-tête `network.friends \(friends.count)` → « Ami·es • 38 ». Pendant la première synchro, `network.friends` seul. `friendsHeader` devient `header(_:)`, comme dans `GroupsSegmentView`.
- `GroupsSegmentView` : en-tête `groups.mine \(groups.mine.count)` → « Mes groupes • 4 ».
- Catalogue : `network.friends %lld`, `network.friends.accessibility %lld`, `groups.mine %lld`, `groups.mine.accessibility %lld` ajoutées ; `groups.mine` retirée (plus utilisée). VoiceOver lit « 38 ami·es », « 4 groupes » (variations de pluriel).
- Les comptes viennent des listes déjà calculées par les vues (`@Query`), donc ils bougent sur place.
- Build : `** BUILD SUCCEEDED **` (iPhone 17, SwiftLint propre). Pas de test unitaire : aucune logique extraite.

## Review

### Round validation — 2026-12-21

- 🟡 `Localizable.xcstrings` `groups.mine.accessibility` — [style] « 4 groupes » sans « Mes », hors du modèle « Listes, %lld » → fixed : « Mes groupes, %lld » / "My groups, %lld".
- 🟡 `Localizable.xcstrings` `network.friends.accessibility` — [style] même modèle → fixed : « Ami·es, %lld » / "Friends, %lld".
- 🟡 `FriendsSegmentView.swift:53` — [elegance] en-tête des invitations écrit à la main → fixed : `header("profile.invitations")`.
- Autofix : 1 round, build ✅. Re-vérification : clean. LENSES style ✓ · elegance ✓ · structure ✓ · correctness ✓.

## Verification

- manual validation — not run by agent (l'implementer n'avait pas d'outil de simulateur)
