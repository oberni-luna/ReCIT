---
issue: 214
status: to-close
wiki: [[adr/0008-session-login-signup-keychain]]
note: Le point le plus incertain du sprint : à prouver sur un vrai iPhone avant de construire les écrans.
created: 2026-12-30
---

## Context / Decisions

- **But** : prouver que la session ouverte dans l'App Clip passe à l'app installée ensuite. Source : [doc « partage d'un livre par lien et App Clip »](https://claude.ai/artifact/1KvFjXW5DwyBWy1otHhFTD).
- **Cible** `studio.lunabee.nouveau-recit.Clip`, dossier `ReCIT_iOS/Clip/`, iOS 18.0, SwiftLint branché comme sur les trois autres cibles.
  - Son écran est provisoire : une connexion et l'état de la session. #218 le remplace.
  - Elle compile les fichiers partagés de l'app, sans les dupliquer : `AuthService`, `Keychain`, `Env`, `APIService`, `DeepLink`, le design system. Ni SwiftData, ni scanner, ni onglets.
- **Entitlements** : App Group commun aux deux cibles, `appclips:link.exlibris.lunabee.ovh`, l'association App Clip et app parente.
- **Session** : l'App Clip écrit ses cookies dans le Keychain sous une clé à lui, jamais celle de l'app.
  - Raison : l'entrée Keychain de l'app survit à une désinstallation. Une ancienne session masquerait la nouvelle.
- **App** : au lancement, elle importe la session de l'App Clip avant de créer `AuthService`, puis supprime l'entrée. L'import vit dans `AuthService` ou à côté, jamais dans une vue (ADR 0008).
- Une session de l'App Clip remplace celle que le Keychain de l'app garde d'une ancienne installation.
- **App Group** : le livre, l'expéditeur·ice et l'action faite. Aucun secret.
- **Si la preuve échoue** : s'arrêter, noter ce qu'iOS a fait, et revoir #221 avec Olivier. Le reste du sprint tient sans ce passage.
- **ADR 0008** reçoit la règle de la seconde clé.
- **Action d'Olivier** : enregistrer le Bundle ID de l'App Clip et l'App Group, envoyer le build sur TestFlight, tester sur l'iPhone.
- **Hors périmètre** : les écrans, l'ouverture du bon livre, Android.

## Acceptance criteria

- [ ] iPhone sans l'app, build TestFlight : connexion dans l'App Clip, installation de l'app, premier lancement → l'app est connectée au même compte.
- [ ] Même parcours sur un iPhone qui a déjà eu l'app avec un autre compte → l'app s'ouvre sur le compte de l'App Clip.
- [ ] App installée sans jamais ouvrir l'App Clip → écran d'accueil, comme aujourd'hui.
- [ ] Second lancement → toujours connecté·e, et l'entrée Keychain de l'App Clip n'existe plus.
- [ ] App déjà installée et connectée, mise à jour → la session ne change pas.
- [ ] L'App Group ne contient ni cookie ni mot de passe.
- [ ] L'App Clip pèse moins de 15 Mo dans le rapport App Thinning.
- [ ] Tests unitaires de l'import : clé App Clip présente, absente, illisible, et ancienne session de l'app en place.

## Implementation

- `AppClipSessionImport` (`Features/Authentication/Service/`) : lancé par `ReCIT.init` avant `AuthService`. Session lisible, non expirée et qui nomme un compte → copiée sous la clé de l'app, puis l'entrée App Clip est supprimée. Sinon supprimée sans toucher la session de l'app. Écriture refusée → l'entrée attend le prochain lancement.
- `Env.appClipKeychainKey` : la clé de l'App Clip. `UITestHooks` l'efface aussi.
- `AppClipHandoff` (`Model/DeepLink/`) : le lien d'ouverture seul, dans `group.studio.lunabee.nouveau-recit`. L'expéditeur·ice et l'action s'y ajoutent avec #215 et #219. L'app note dans ses logs s'il est présent, #221 s'en servira.
- Cible `ReCIT_Clip` (`ReCIT_iOS/Clip/`) : écran provisoire, connexion puis état de la session. Schéma partagé `ReCIT_Clip`. Embarquée dans l'app, mêmes version et numéro de build : les deux montent ensemble.
- `Resources/AppAssets.xcassets` : les images propres à l'app (tableaux vides, étagère, `images/`) quittent `Assets.xcassets`, partagé avec l'App Clip.
- `AuthService.swift` intact : sa longueur est figée dans la baseline SwiftLint. Le décodage de l'archive de cookies est donc répété en quelques lignes dans l'import.
- Builds ✅ : `ReCIT_iOS` et `ReCIT_Clip` Debug simulateur, `ReCIT_iOS` Release appareil sans signature. Tests ✅ : `ReCIT_iOSTests` complet, 1522 passés, intégration production ignorée.
- Taille de l'App Clip : 11,8 Mo non amincie. L'icône pèse environ 7,9 Mo, les polices 2,2 Mo.
- Non testé : l'écriture refusée par le Keychain.

## Review

Round `validation`, 2026-12-30 : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Deux points mineurs, corrigés, sans seconde passe du relecteur.

- 🟡 ADR 0008 : trois phrases disaient encore que seul `AuthService` touche le Keychain. `AppClipSessionImport` y est nommé comme l'exception.
- 🟡 `Localizable.xcstrings` : espace insécable avant le deux-points dans `app_clip.session.signed_in`.
- Build Debug simulateur ✅ après correction. Seule cette phrase a changé dans l'app depuis le test d'Olivier.

Round `validation`, 2026-12-31, sur tout le diff, correction de la session comprise : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Un point mineur, corrigé, sans seconde passe du relecteur : documentation seule.

- 🟡 ADR 0008 : la preuve du build 28 ne valait que pour une seule ouverture de l'App Clip. La phrase distingue maintenant une ouverture (28) et deux (30).

## Verification

- manual validation — not run by agent. Olivier, 2026-12-30, sur son iPhone avec le build TestFlight 1.14.0 (28) : tout passe.
  - ✅ Mise à jour d'une app connectée → même session.
  - ✅ Connexion dans l'App Clip, puis installation de l'app → app connectée au même compte, et encore après relance.
  - ✅ Ancienne session d'un autre compte dans l'app → le compte de l'App Clip gagne.
  - ✅ App installée sans ouvrir l'App Clip → écran d'accueil.
- ✅ Taille de l'App Clip : 12,7 Mo avant amincissement dans l'archive du build 30, donc moins de 15 Mo une fois aminci. Le rapport App Thinning n'a pas été produit : il faut un profil de développement.
- ✅ Olivier, 2026-12-31, build TestFlight 1.14.0 (30) : App Clip ouvert deux fois, puis app installée depuis TestFlight → app connectée.

## Feedback

### 2026-12-30, sur iPhone, build TestFlight 1.14.0 (29)

- Connecté dans l'App Clip, puis app installée : écran d'accueil. → corrigé, vérifié avec le build 30
- iOS ne transmet à l'app que les entrées du Keychain étiquetées « App Clip ». `SecItemUpdate` efface cette étiquette, et l'App Clip réécrivait son entrée à chaque lancement. Un seul lancement avant l'installation passait, deux non.
- `Keychain.saveOrUpdate` : un App Clip supprime son entrée puis l'ajoute de nouveau. L'app garde `SecItemUpdate`. Une entrée déjà abîmée se répare au lancement suivant de l'App Clip.
- Builds ✅ : `ReCIT_iOS`, `ReCIT_Clip`. Tests ✅ en français : 1526 passés. En anglais, `WorkEditionResolverTests/resolvesTheFrenchEdition()` échoue : il suppose un téléphone en français, sans lien avec ce changement.
- ✅ Prouvé le 2026-12-31 avec le build 1.14.0 (30), App Clip ouvert deux fois avant l'installation.
