---
issue: 235
status: todo
wiki: [[account-and-profile]], [[features/0011-ex-libris-pre-login-onboarding]], [[features/0113-app-clip]], [[adr/0008-session-login-signup-keychain]]
note: Les écrans de connexion ne sont pas au niveau du reste de l'app.
created: 2027-01-01
---

## Context / Decisions

Codé et testé sur iPhone avant la création de la tâche. Les décisions viennent des essais d'Olivier.

- **Maquettes** : Figma, page « Accueil & compte », section « Connexion · mur fixe » (`1403:1510`). Essai retenu : `S2`, les champs séparés.
- **Un seul écran** : l'accueil et le formulaire sont sur le même mur de couvertures. Le mur ne change pas de place, tout bouge devant lui.
- **Deux portes** : « Rejoindre Ex-libris » en premier, « Se connecter » dessous. Chacune ouvre le formulaire sur son onglet.
- **Deux onglets** : « Créer un compte » et « Se connecter ». Le nom et le mot de passe tapés restent quand on change d'onglet.
- **« Continuer »** est épinglé en bas, pour les deux onglets.
- **Les éléments qui restent à l'écran gardent leurs distances** pendant une animation.
- **Le clavier reste en place** d'un champ à l'autre. Un `TextField` SwiftUI le fait tomber, d'où un `UITextField`.
- **« Voir »** affiche le mot de passe, « Masquer » le cache.
- **App Clip** : même écran, avec l'accueil. La barre du haut montre la couverture du livre et la raison du compte. La feuille se ferme avec la croix, pas par un swipe.
- **Mot de passe oublié** : une feuille dans l'app, la page d'inventaire.io depuis l'App Clip.
- Les anciens écrans sont supprimés.
- **Hors périmètre** : Android, la feuille « Mot de passe oublié ».

## Acceptance criteria

- [ ] App déconnectée → le mur de couvertures, « Rejoindre Ex-libris » et « Se connecter ».
- [ ] « Rejoindre Ex-libris » → formulaire sur « Créer un compte ». « Se connecter » → formulaire sur « Se connecter ».
- [ ] Clavier levé → il ne reste que le nom de l'app en haut, les champs et « Continuer » sont visibles.
- [ ] Touche « suivant » → le champ suivant est actif, le clavier ne bouge pas.
- [ ] Changer d'onglet → le nom et le mot de passe tapés restent.
- [ ] « Voir » puis « Masquer », puis effacer une lettre → le mot de passe n'est pas vidé.
- [ ] Mauvais mot de passe → un message sous les champs. Nom déjà pris → un message sous le nom.
- [ ] Retour clavier levé → l'accueil, sans saut ni blocage.
- [ ] App Clip → « Ajouter à mon inventaire » → même écran, avec le livre et « Pour ajouter « X » à ton inventaire. ».
- [ ] App Clip → un swipe vers le bas ne ferme pas la feuille, la croix la ferme.

## Implementation

## Review

## Verification

## Feedback
