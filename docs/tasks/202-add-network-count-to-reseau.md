---
issue: 202
status: todo
wiki: [[features/0104-reseau-activity-tab]], [[features/0102-group-lists-in-my-network]], [[features/0068-lists-in-my-network]], [[features/0045-running-on-ios-18]]
note: Le nombre de livres et de listes de mon réseau, sous le titre de Réseau.
created: 2026-12-21
---

## Context / Decisions

- **Ce qui s'affiche** : « 1 236 livres • 17 listes », en anglais « 1,236 books • 17 lists ».
  - Nombres groupés selon la langue du téléphone, pluriels par le String Catalog (« 1 livre », « 1 liste »).
  - Même ligne sur les trois segments : Activité, Ami·es, Groupes.
  - Rien n'est affiché tant qu'il n'y a ni livre ni liste.
- **iOS 26 et plus** : `.navigationSubtitle` sur Réseau, à côté de `.navigationTitle("nav.network")` dans `NetworkView`.
- **iOS 18** : la même chaîne en dernière ligne de la `List` de `NetworkList`, après les sections du segment. Centrée, `foregroundSecondary`, sans fond de cellule ni séparateur. Elle défile avec le contenu.
  - Une seule source pour la chaîne : le sous-titre et le pied de liste lisent la même valeur.
- **Livres** = exemplaires physiques (`InventoryItem`, « Livre » du glossaire), les miens compris.
  - Les miens : le compte local, comme `OwnedItemCountText`, une fois mon inventaire synchronisé.
  - Mes ami·es et les membres de mes groupes : `User.itemCount`, le compteur de leur snapshot inventaire.io. Les livres des membres de groupes ne sont pas dans le store, leur compteur si.
  - Chaque lecteur·ice compte une fois, même ami·e et membre de plusieurs groupes. Moi exclu·e de cet ensemble.
  - Groupes = ceux dont je suis membre ou admin (`MyGroups.mine`), pas les invitations ni les demandes envoyées.
- **Listes** = mes listes + celles de « Dans mon réseau » (ami·es et membres de mes groupes).
  - Pas les listes d'inconnu·es ouvertes par un lien (0094), qui ne s'affichent nulle part ailleurs.
- La règle de comptage vit dans un type pur, testé sans SwiftUI.
- **Hors périmètre** : Android.

## Acceptance criteria

- [ ] iOS 26, Réseau ouvert : « N livres • M listes » sous le titre, sur Activité, Ami·es et Groupes.
- [ ] Défilement sur iOS 26 : la ligne reste sous le titre réduit.
- [ ] iOS 18 : rien sous le titre, la même ligne centrée en gris en bas de la liste de chaque segment.
- [ ] N = mes livres + la somme des compteurs de mes ami·es et des membres de mes groupes, chacun·e une fois. Tests unitaires du type de comptage : un·e ami·e aussi membre d'un groupe compte une fois, moi membre d'un groupe ne compte pas deux fois.
- [ ] M = mes listes + les listes de « Dans mon réseau ». Une liste d'inconnu·e ouverte par un lien ne compte pas.
- [ ] 1 livre et 1 liste → « 1 livre • 1 liste ».
- [ ] Ajouter un livre à mon inventaire → N augmente de 1 sans relancer l'app.
- [ ] Aucun livre ni liste → pas de ligne.
