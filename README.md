# Dominos du quartier (kevdomino)

Les dominos comme on y joue dans les cours d'Afrique de l'Ouest et centrale : double-six, en duel ou à
quatre par équipes, on pose aux deux bouts de la chaîne, on boude quand rien ne va, et qui pose son
dernier domino marque les points restés chez les autres. La partie se joue en 100 points. Les voisins
du quartier (Sékou, Bintou, Tonton Ablaye, Mami Adjoa) ont chacun leur façon de jouer ; les meilleurs
comptent les dominos sortis.

« Dominos du quartier » est un nom de travail : le nom public reste à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevdomino/releases/latest/download/kevdomino.apk)

## Le parti pris

Les jeux de dominos sur téléphone sont souvent bien faits mais plombés par la publicité et le jeu en
ligne. Celui-ci est aussi soigné et plus juste :

- aucune publicité, aucun achat, pas de vies, pas de compte, aucune connexion ;
- l'indice et recommencer sont gratuits et sans limite ; l'indice dit le coup *et* pourquoi ;
- les dominos qui vont se soulèvent, les deux bouts ouverts sont rappelés, et les numéros sur lesquels
  un voisin a boudé s'affichent sous son nom ;
- un échec s'explique (la règle à retenir) et la même partie se rejoue d'un toucher ;
- hasard vérifiable : chaque partie a son numéro (la graine, Mulberry32) et son empreinte ; le même
  numéro redonne exactement les mêmes dominos ;
- la couleur n'est jamais seule : chaque équipe a son symbole (soleil, lune), et la palette est
  vérifiée pour les trois daltonismes.

Contenu : 60 défis en 6 étapes (la cour, sous le manguier, le grin du soir, la vraie partie, la table
à quatre, le grand tournoi) ; sept manches arrangées apprennent les règles par l'action, une à la fois
(le premier défi se gagne en un geste) ; des défis sans fin ensuite, tous vérifiés gagnables ; un
coffre (et une nouvelle nappe de pagne) toutes les 10 victoires ; un défi du jour qui fait grandir une
série ; la partie libre, seul contre les voisins ou à deux sur le même téléphone.

## Identité : la table du maquis

Le menu est un objet du monde du jeu. Cinq choix que ne partage aucun autre jeu du catalogue :

- **matière** : une table peinte vert bouteille (plus claire sous la lampe, grain de peinture, coins dans
  l'ombre), des tuiles en os ivoire à rivet de laiton, une ardoise à cadre de bois écrite à la craie ;
- **lettrage** : Bowlby One sur les tuiles, Gochi Hand (craie) sur l'ardoise et la table, Nunito pour le
  texte courant des cartes d'ivoire ; police du système hors écriture latine ;
- **bouton** : un domino couché (des points, le trait du milieu et son rivet, le libellé) ; le défi du
  jour encore fermé est une tuile retournée au dos rayé rouge, qui dit quand elle se retournera ;
- **verbe** : « Poser » ;
- **mouvement** : à l'ouverture, les tuiles du titre claquent sur la table l'une après l'autre (rien ne
  bouge plus ensuite ; aucune animation dans les parcours automatisés).

Le titre s'épelle en tuiles pour les écritures à lettres isolées (latin, cyrillique, CJK) ; ailleurs il
s'écrit à la craie (`TitleSpelling`, testé). La nappe de pagne du plateau reste celle de la partie.
`./gradlew :composeApp:desktopTest --tests '*CapturesTest*'` enregistre les écrans (accueil en six
langues et à 320 dp, partie, pause, victoire, table, carnet, réglages) dans `composeApp/build/captures`.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, comptage, voisins, campagne, sauvegarde, scène animée, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : la table ne redessine que pendant une animation. La
mise en page de la chaîne (en serpentin, qui se resserre quand elle s'allonge) est elle aussi en Kotlin
pur et testée. Tous les défis sont vérifiés gagnables dans les tests, en jouant comme Mami Adjoa.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, voisins, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Bowlby One (Vernon Adams), Gochi Hand (Huerta Tipográfica) et Nunito, sous SIL Open Font
License 1.1. Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
