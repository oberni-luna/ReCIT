---
issue: 217
status: to-close
wiki: [[features/0096-share-links]]
note: Partager un livre à quelqu'un en face de soi.
created: 2026-12-30
---

## Context / Decisions

- **Bloqué par** #215.
- **Maquettes** : Figma, page « Partage d'un livre » (`1369:944`, fichier `S7IvC6GvlcUFe5IgbtvQq6`) : `S1` (`1371:641`), `S2` (`1371:833`).
- **Menu « … » de la Fiche livre** : « Montrer le QR code » (`qrcode`) sous « Partager », dans la même section. Pas dans le menu d'appui long d'une Ligne livre.
- **Feuille « QR code »** : le titre du livre, le code, « L'appareil photo du téléphone ouvre le livre, même sans Ex-libris. »
- Le code porte exactement le lien de « Partager », `from` et `item` compris. Pas de lien possible → pas d'entrée de menu.
- Code généré sur l'appareil avec CoreImage, sans package.
- Toujours sombre sur clair, même en mode sombre : beaucoup de lecteurs refusent un code inversé.
- VoiceOver annonce le code comme une image, avec le titre du livre.
- **Hors périmètre** : partager l'image du code, un QR code de liste ou de profil, Android.

## Acceptance criteria

- [ ] Fiche livre, « … » → « Montrer le QR code » sous « Partager ».
- [ ] Le code scanné avec un autre iPhone qui a l'app → la bonne Fiche livre, avec « Partagé par » quand #216 est là.
- [ ] Le code scanné sans l'app → la Page de téléchargement, ou l'App Clip quand #218 est en ligne.
- [ ] En mode sombre, le code reste sombre sur fond clair et se scanne.
- [ ] Un livre au titre long tient dans la feuille, aussi en grande taille de texte.

## Implementation

stacked on: wa/215-add-sender-to-book-links @ bb801ed7

- `QRCode` (`Model/Utils/`) : texte → image d'un pixel par module, marge de 4 modules comprise. Pur, sans SwiftUI, CoreImage avec correction M.
- `Features/Book/QRCode/` : `BookQRCodeButton` (ligne du menu), `BookQRCode` (ce que la feuille montre, absent si le lien n'existe pas), `BookQRCodeSheet`, `QRCodeView`.
- « Partager » et « Montrer le QR code » reçoivent le même lien, construit une fois dans `BookActions`.
- Encre et papier : `ShelfPalette.labelInk` et `labelPaper`, identiques en clair et en sombre. Aucun nouveau token.
- La feuille prend la hauteur de son contenu, puis défile. Le code fait 240 pt au plus, chaque module couvre un nombre entier de pixels.
- Le code ignore aussi l'inversion intelligente des couleurs.
- Build ✅. Tests ✅ : `ReCIT_iOSTests` complet, en français.

## Review

Round `validation`, 2026-12-31, sur tout le diff : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Un point corrigé, relecture propre.

- 🟡 `BookQRCodeButton` : le code se dessinait à chaque affichage du menu. Il ne se dessine plus qu'au toucher.
- Build ✅. Tests : `ReCIT_iOSTests` complet, un échec, `RequestPacerTests/runsInOrder()`. Il passe seul : il dépend de la charge du Mac, et aucune ligne de cette tâche n'y touche.

## Verification

Vu sur simulateur, sur la vraie Fiche livre de « Burn » :

- ✅ « Montrer le QR code » sous « Partager », en clair et en sombre.
- ✅ Le code décodé depuis la capture donne le lien de « Partager », avec `from`.
- ✅ Mode sombre : le code reste sombre sur papier blanc et se lit.
- ✅ Titre de plus de 150 caractères : il passe à la ligne. En très grande taille de texte, la feuille défile et le code se lit.
- ⏭ Scan avec un autre iPhone, avec et sans l'app : demande deux téléphones.
- ⏭ iOS 18, paysage, VoiceOver écouté : non vus.

## Feedback
