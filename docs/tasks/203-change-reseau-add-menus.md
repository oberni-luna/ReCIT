---
issue: 203
status: todo
wiki: [[features/0104-reseau-activity-tab]], [[features/0028-network-tab-and-groups]], [[features/0018-reader-network]]
note: Le « + » de Réseau propose les actions du segment affiché.
created: 2026-12-21
---

## Context / Decisions

- **Le « + » de Réseau** (`NetworkView.toolbarContent`) devient un menu sur les trois segments :
  - Activité : « Chercher un·e ami·e », « Inviter un·e ami·e », « Rejoindre un groupe », « Créer un groupe ».
  - Ami·es : « Chercher un·e ami·e », « Inviter un·e ami·e ».
  - Groupes : « Rejoindre un groupe », « Créer un groupe ».
- **Ce que fait chaque entrée** :
  - « Chercher un·e ami·e » → pousse « Ajouter des ami·es lecteur·ices » (`NavigationDestination.addFriends`). Le titre de cet écran ne change pas.
  - « Inviter un·e ami·e » → feuille de partage du lien d'invitation personnel de #194 (`DeepLinkShareLink(.invite(username:))`, sujet « Rejoins-moi sur Ex-libris »).
  - « Rejoindre un groupe » → pousse l'écran de recherche de groupes (`NavigationDestination.findGroups`).
  - « Créer un groupe » → la feuille de création, comme aujourd'hui.
- **« Trouver un groupe » devient « Rejoindre un groupe » partout** (EN « Join a group ») : la valeur de `groups.find`, donc le menu, la section du segment Groupes, le titre de l'écran et le bouton de l'état vide.
- Nouvelles chaînes : « Chercher un·e ami·e » / « Find a friend », « Inviter un·e ami·e » / « Invite a friend ».
- Icônes SF Symbols : `magnifyingglass`, `square.and.arrow.up`, `person.3`, `plus`.
- Bloqué par #194 : le lien d'invitation y vit.
- **Hors périmètre** : Android, l'invitation par e-mail.

## Acceptance criteria

- [ ] Activité → « + » → menu avec les quatre entrées, dans l'ordre.
- [ ] Ami·es → « + » → menu « Chercher un·e ami·e », « Inviter un·e ami·e ».
- [ ] Groupes → « + » → menu « Rejoindre un groupe », « Créer un groupe ».
- [ ] « Chercher un·e ami·e » → écran « Ajouter des ami·es lecteur·ices ».
- [ ] « Inviter un·e ami·e » → feuille de partage avec `link.exlibris.lunabee.ovh/invite/<moi>`.
- [ ] « Rejoindre un groupe » → écran de recherche de groupes, titré « Rejoindre un groupe ».
- [ ] « Créer un groupe » → feuille de création ; un groupe créé s'ouvre.
- [ ] Segment Groupes : la section du bas dit « Rejoindre un groupe » et « Créer un groupe ».
