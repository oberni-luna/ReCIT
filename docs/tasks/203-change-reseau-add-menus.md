---
issue: 203
status: to-close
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

## Implementation

stacked on: wa/194-add-personal-invite-link, wa/202-add-network-count-to-reseau — both landed; rebased onto `sprint/reseau` at close

- `NetworkView` : un seul `Menu("action.add", systemImage: "plus")` (`e2e.network.addMenu`) sur les trois segments. Entrées ami·e si `segment.offersFriendActions`, entrées groupe si `segment.offersGroupActions` (`NetworkSegment`, switches exhaustifs). Ids `e2e.network.findFriend`, `.inviteFriend`, `.joinGroup`, `.createGroup` ; `e2e.network.add` retiré (aucun UITest ne l'utilisait).
- « Inviter un·e ami·e » = `DeepLinkShareLink(.invite(username:))`, masqué tant que `myUser` est nil.
- `DeepLinkShareLink.title(_:systemImage:)` : image optionnelle, pour une ligne de menu avec icône. Appelants existants inchangés.
- `DeepLinkShareLink.invite(from:)` : le lien d'invitation et son sujet en un appel, pour le menu et `ReaderSearchView`.
- Catalogue : `groups.find` → « Rejoindre un groupe » / « Join a group » (section Groupes, titre de `FindGroupsView`, état vide, `NetworkActivityView`). Nouvelles clés `network.find_friend`, `network.invite_friend`. `network.add_friend` retirée (plus utilisée).
- Build : `** BUILD SUCCEEDED **` (iPhone 17, SwiftLint propre). Pas de test : aucune logique pure.

## Review

### Round 1 — validation (2026-12-21)

Rebased onto `sprint/reseau` (holding #194, #202, #206); catalogue conflict resolved by key.

- 🟡 [style] `@Environment(UserModel.self) private var userModel: UserModel` carries a type annotation → kept: SwiftLint's `explicit_type_interface` fails the build without it.
- 🟡 [elegance] `segment != .groups` / `!= .friends` negative tests on a three-case enum → fixed: `NetworkSegment.offersFriendActions` / `offersGroupActions`, exhaustive switches.
- 🟡 [style] `network.find_friend` out of the catalogue's local key order → fixed: moved after `network.count %lld %lld`.

### Round 2 — autofix delta

clean · style ✓ · elegance ✓ · structure ✓ · correctness ✓

### Round 3 — invite share factory

The review of #204 found the invite share built by hand in four places: `DeepLinkShareLink.invite(from:)` added here, used by the « + » menu and `ReaderSearchView`.

- 🟡 [elegance] the empty Ami·es state still pairs link and subject by hand (`secondaryShare` takes them apart) → kept; the factory's doc narrowed to the two places it serves.
- 🟡 [style] chained modifiers left at the call's indent after folding it onto one line (`NetworkView`, `ReaderSearchView`) → fixed. Cap reached; build passes.

## Verification

- manual validation — not run by agent (l'implementer n'avait pas d'outil de simulateur)
