---
issue: 221
status: to-close
wiki: [[features/0097-hidden-link-opening]], [[features/0027-first-sync-progress]]
note: Installer l'app ne doit pas faire perdre le livre.
created: 2026-12-30
---

## Context / Decisions

- **Bloqué par** #214, #219.
- **Maquettes** : Figma, page « Partage d'un livre » (`1369:944`, fichier `S7IvC6GvlcUFe5IgbtvQq6`) : `P1` (`1371:1231`), `P2` (`1371:1255`).
- Au premier lancement, l'app importe la session (#214), lit l'App Group et attend la première synchronisation. Elle ouvre ensuite la Fiche livre, avec la carte « Partagé par ».
- **Écran d'attente** : la couverture, « Bienvenue, <nom> », « On prépare ton inventaire, puis on ouvre ton livre. », la progression.
  - Synchronisation en échec ou trop longue : le livre s'ouvre quand même. L'écran ne bloque jamais.
- L'ouverture passe par le lien en attente de `TabRouter`, pas par un second chemin.
- L'App Group est vidé une fois le livre ouvert : le lancement suivant est normal.
- App Clip utilisé sans créer de compte : l'app s'ouvre sur l'accueil, et le livre s'ouvre après la connexion.
- Données absentes (app installée depuis l'App Store sans App Clip, ou données effacées par iOS) : lancement normal.
- **Hors périmètre** : l'emprunt en attente.

## Acceptance criteria

- [ ] Ajout dans l'App Clip, installation, « Ouvrir » → l'app est connectée, sur la Fiche livre du même livre, qui est dans l'inventaire.
- [ ] Même résultat sur un iPhone qui a déjà eu l'app avec un autre compte.
- [ ] Second lancement → Inventaire, pas la Fiche livre.
- [ ] App Clip lu sans compte, puis installation → accueil, connexion, puis le livre.
- [ ] Premier lancement en mode avion → pas d'écran figé.
- [ ] Installation sans App Clip → accueil, comme aujourd'hui.

## Implementation

stacked on: wa/219-add-app-clip-inventory-action @ 47f716fd

- `AppClipArrivalModel` : le livre laissé par l'App Clip, de son arrivée à son ouverture. Il attend dans `TabRouter`, comme tout lien.
- `AppClipArrivalPhase` : attente (10 s au plus), ouverture (3 s au plus), terminé. Chaque phase a une limite.
- `SyncStatusStore.hasMyInventorySyncEnded` : mon inventaire a fini de se lire, réussi ou non.
- L'App Group est vidé quand le livre est demandé, jamais avant. Hors ligne, il reste pour le lancement suivant.
- Un vrai lien reçu pendant l'attente remplace le livre de l'App Clip.
- L'accueil du premier lancement attend le lancement suivant : il couvrirait le livre.
- **Base locale** : l'App Group de #214 déplaçait le magasin SwiftData. `ModelConfiguration.appStore` le garde dans le conteneur de l'app, sinon une mise à jour repartait d'une base vide.
- À 10 s, le livre peut s'ouvrir avant la fin de la synchronisation. `BookAdditionRule` ne propose alors pas « Ajouter à l'inventaire ».
- App déchargée par iOS, et non supprimée : les données de l'ancien compte sont encore là quand la session de l'App Clip arrive. Non traité.
- Build ✅. Tests ✅ : `ReCIT_iOSTests` complet, 1468 passés.

## Review

Round `validation`, 2026-12-31, sur tout le diff : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Tout est corrigé, en trois relectures. La toute dernière correction (un identifiant lu plus tôt) n'a pas été relue.

- 🟠 Une base déjà synchronisée peut ignorer mon exemplaire, et un toucher créait un double. Tout ajout demande maintenant à inventaire.io d'abord. Sans réponse, rien n'est créé.
- 🟠 Hors ligne, le bouton s'affichait sur mes livres. Il attend que mon compte soit lu.
- 🟠 La vérification passe de la vue à `InventoryModel.addBook`, avec une requête partagée avec l'App Clip (`APIServicing+Items`).
- 🟡 À l'arrivée depuis l'App Clip, le livre attend la synchronisation de cette session, même si l'app avait déjà été synchronisée avant.
- 🟡 Une synchronisation lancée avant une déconnexion ne compte plus pour le compte suivant.
- 🟡 Un second ajout du même livre, pendant le premier, est ignoré. inventaire.io dit que je l'ai → le bouton s'en va.
- 🟡 `BookAdditionRule` passe dans `Model/Books/`, `canOpenLinks:` remplace `isMyUserKnown:`, aperçu avec la couverture.
- 🟡 Identifiants lus avant la requête : une déconnexion pendant un ajout pouvait faire planter l'app.
- Hors tâche : le Scanner ajoute toujours sans demander à inventaire.io.
- Build ✅ des deux cibles. Tests ✅ : `ReCIT_iOSTests` complet, 1494 passés, en français.
- ⏭ Rien de cette passe n'a été vu à l'écran.

## Verification

Vu sur simulateur avec des réponses simulées, jamais contre inventaire.io :

- ✅ Livre et session de l'App Clip → l'attente, puis la Fiche livre avec « Partagé par ». Inventaire n'apparaît pas entre les deux.
- ✅ Second lancement → Inventaire.
- ✅ Sans session, puis session ouverte → l'attente, puis le livre.
- ✅ Hors ligne → les onglets. Le lancement suivant ouvre le livre.
- ✅ Synchronisation en échec → le livre aussitôt. Trop longue → à 10 s.
- ✅ Rien laissé, ou un lien illisible → lancement normal.
- ✅ Base écrite par la 1.12.0, puis cette version installée par-dessus → la ligne est toujours là.
- ⏭ La vraie chaîne App Clip, installation, « Ouvrir » : non vue.
- ⏭ Un iPhone qui a eu un autre compte : non vu.

## Feedback

### 2026-12-30, sur iPhone

- Le livre ajouté dans l'App Clip s'ouvre avec « Ajouter à l'inventaire », un toucher crée un second exemplaire. → corrigé
- L'inventaire du compte se lisait en plus de 10 secondes : l'app ne savait pas encore que le livre y était.
- `BookAdditionRule` : l'ajout n'est proposé qu'une fois mon inventaire lu. Même règle pour le bouton et le menu « … ».
- Synchronisation en échec : l'ajout revient, et `add` demande d'abord à inventaire.io si j'ai déjà le livre.
- Une fiche déjà ouverte voit arriver mon exemplaire à la fin de la synchronisation. Elle ne le voyait pas.
- Vu sur simulateur avec des réponses simulées. Build ✅. Tests ✅ : 1482 passés.
- ⏭ Le menu « … », et le toucher après un échec : tests seulement.
