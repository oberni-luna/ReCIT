---
issue: 204
status: todo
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
