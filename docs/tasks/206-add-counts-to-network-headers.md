---
issue: 206
status: todo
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
