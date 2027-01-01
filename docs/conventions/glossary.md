# Glossary

> whackagent convention module. One word per thing, same word everywhere: UI strings, conversation, tasks, reports, PRs, wiki, code. Yours to edit — every skill and both agents read it. Rules below are plugin text, refreshed by `/wa-update`.

## Rules

- **One thing, one term.** Listed → use it. Never a word from `Never`.
- **Also** = words people say for it. Understand them, never write them.
- **Code** = its name in source. New type, file, variable for it → that name. Existing code named otherwise → never rename unasked.
- **Means** = one line, ≤ 12 words. Detail → `→ [[wiki page]]`.
- **Missing term** → propose the row, add on yes. Never coin a second word for a listed thing.
- Short: what users see or the team argues about. Not a dictionary.
- Review: UI string with a `Never` word → `correctness`. New type or variable off `Code`, or a `Never` word in code → `style`.

## Concepts

Product objects and notions, their states, roles, plans. Users see these: one column per UI language, source first.

| fr | en | Also | Never | Code | Means |
|---|---|---|---|---|---|
| Livre | Book | exemplaire, copie | Item | `InventoryItem` | a copy I own, on inventaire.io → [[features/0007-batch-scanner]] |
| Inventaire | Inventory | bibliothèque, collection | — | `InventoryItem` (all of mine) | every copy I own, the first tab |
| Étagère | Shelf | rayon | Shelve | `Shelf` | a named group of my books, drawn as a shelf → [[features/0001-shelf-carousel-and-creation]] |
| Liste | List | sélection | Collection | `EntityList`, `EntityListItem` | works or authors gathered, commented → [[features/0060-list-cover-flow]] |
| Œuvre | Work | titre, livre | — | `Work` | the text, whatever the edition |
| Édition | Edition | version | Livre | `Edition` | one published form of a work, often with an ISBN |
| Auteur·ice | Author | écrivain | Auteur | `Author` | person who wrote a work |
| Lecteur·ice | Reader | membre, utilisateur·ice | — | `User`, `of_user` | any inventaire.io member, friend or not |
| Ami·e | Friend | contact | Follower, Ami | `UserRelation`, `User` | reader linked both ways → [[features/0018-reader-network]] |
| Groupe | Group | — | Communauté | `StoredGroup` | readers sharing their books → [[features/0028-network-tab-and-groups]] |
| Score | Score | popularité | — | `NetworkPopularity` | friends who have the work + network lists citing it → #180 |
| Invitation par e-mail | Email invitation | inviter hors de l'app | — | `EmailInvitation` | inventaire.io email asking an address to befriend me or join a group |
| Échange | Transaction | demande, prêt | Order | `UserTransaction` | give, lend or sell request on a copy → [[features/0071-a-request-names-what-it-asks-for]] |
| Données bibliographiques | Bibliographic data | métadonnées | — | `EditionBibliographicClaims` | an edition's claims on inventaire.io → [[features/0050-every-bibliographic-datum]] |
| Commentaire | Comment | — | — | `InventoryItem.details` | labelled « Ce que j'en pense », seen by whoever sees the book |
| Note privée | Private note | — | — | `InventoryItem.notes` | labelled « Ce que je garde pour moi », seen by me alone |
| Aperçu de lien | Link preview | carte | — | `scripts/deeplinks/preview` | what a messaging app shows for a shared Ex-libris link: image, title, description → #161 |
| Tableau | Painting | œuvre | Illustration | `EmptyStatePainting` | a framed public-domain painting on an empty screen → #193 |
| État vide | Empty state | écran vide | — | `PaintedEmptyStateView`, `EmptyStateView` | what a screen shows with nothing in it → #193 |
| Lien d'invitation | Invite link | lien personnel | — | `DeepLink.invite` | `link.exlibris.lunabee.ovh/invite/<username>`: opens the reader's profile and the Feuille d'invitation, or the download page → #194 |
| App Clip | App Clip | — | Mini-app | — | light version of the iOS app, opened by a book link without installing → #218 |


## Screens

One precise screen. Team names, in the discussion language. UI projects only.

| Name | Also | Code | Means |
|---|---|---|---|
| Accueil | welcome, onboarding | `AuthWallView` | pre-login screen, wall of covers, and its account form in two tabs → [[features/0115-one-account-screen-on-the-wall]] |
| Inventaire | Étagères tab | `ShelvesView` | shelf carousel + « Tous les livres » |
| Listes | — | `EntityListView` | my lists, then « Dans mon réseau » (friends and groups) |
| Liste | list detail | `EntityListDetail` | one list as a cover flow, Livres / Présentation |
| Réseau | Community | `NetworkView` | Activité / Ami·es / Groupes |
| Réglages du groupe | group settings | `GroupSettingsView` | what an admin changes about a group |
| Inviter par e-mail | invite by email | `EmailInvitationSheet` | sheet of addresses and a message, from the two reader searches |
| Feuille d'invitation | invitation sheet | `InvitationSheet` | « X t'a invité·e sur Ex-libris » over X's profile, « Ajouter à mes ami·es » → #194 |
| Recherche | — | `SearchTabView` | unified search: mine, friends, inventaire.io |
| Profil | Settings | `ProfileView` | sheet behind the avatar → [[features/0038-profile-behind-the-avatar]] |
| Fiche livre | book screen | `BookDetailView` | one edition: cover, work, copies, actions |
| Plein écran | full screen cover | `FullScreenCoverView` | one picture alone over the blurred screen, zoomable → [[features/0029-full-screen-cover]] |
| Profil d'un ami | reader profile | `UserDetailView` | Inventaire / Listes / Échanges / Présentation tabs |
| Scanner | batch scanner | `BatchScanCameraView` | camera that stays open, books pile up |
| Ranger mes livres | sort, tri | `SortFlowView` | file books into shelves, by hand → [[features/0010-grid-shelf-sorting]] |
| Modifier l'édition | edit edition | `EditEditionView` | every property of an edition → [[features/0050-every-bibliographic-datum]] |
| Échange | transaction detail | `TransactionDetailView` | one request and its messages |
| Page de téléchargement | landing page, landing | `scripts/deeplinks/preview` | web page of an Ex-libris link opened without the app: the object, store badges, « Continuer sur inventaire.io » → #178 |


## Parts

A named piece of UI, reused or talked about on its own. UI projects only.

| Name | Also | Code | On | Means |
|---|---|---|---|---|
| Ligne livre | book row | `InventoryCell` | Inventaire, Profil d'un ami, Recherche | one copy: cover, title, authors |
| Étiquette papier | paper tag | — | Inventaire, Listes | tilted label naming a shelf or a first step |
| SnackBar | toast | `SnackBarView` | everywhere | background write failed or done |
| Dans les listes | in lists | `BookListsSection` | Fiche livre | the lists, mine and friends', holding the book's work → [[features/0079-the-lists-a-book-is-in]] |
| Où trouver ce livre ? | where to find | `ListWhereToFindSection` | Liste | friends' copies of the work, then Recyclivre and Chez mon libraire |
| Lien extérieur | external link | `ExternalLinkRow` | Liste | site logo, title, subtitle, arrow; opens Safari |
| Activité | home, accueil du réseau | `NetworkActivityView` | Réseau | first segment, Réseau opens on it: what moves among my friends and groups → [[features/0104-reseau-activity-tab]] |
| À la une | featured, Le livre du mois | `ActivityFeaturedSection` | Réseau | the work with the best score over the last 30 days, captioned « Le livre du mois » with the days counted |
| Nouveautés | latest books | `ActivityLatestBooksSection` | Réseau | my friends' copies, the most recently added first |
| Listes récentes | recent lists | `ActivityRecentListsSection` | Réseau | my network's lists, the most recently created first, on white cards |
| Palmarès | podium, classement | `ActivityPodiumSection` | Réseau | works or authors ranked by score, drawn as spines on a plank |
| Partagé par | sender card | — | Fiche livre, App Clip | card naming who sent the book's link, with the friend request → #216 |
| QR code | code | — | Fiche livre | a book's link to scan from the screen, « Montrer le QR code » → #217 |


## Flows

Screens chained for one goal. Steps name **Screens**. UI projects only.

| Name | Also | Steps | Means |
|---|---|---|---|
| Connexion | login, sign-in | Accueil → connexion → Inventaire | first sign-in → [[adr/0008-session-login-signup-keychain]] |
| Ajouter des livres | scan | Scanner → bilan → Ranger mes livres | scan a pile, then file it |
| Nouveau livre | create book | Scanner ou Recherche → œuvre → édition | a book inventaire.io lacks, from a scan or a search → [[features/0047-new-book-work-first]] |
