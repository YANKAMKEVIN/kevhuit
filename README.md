# Huit du maquis (kevhuit)

Le « 8 américain » des cours et des grins d'Afrique de l'Ouest, en solo contre quatre voisins ou à deux
sur le même téléphone. On pose une carte de la même couleur ou de la même valeur que celle du dessus,
sinon on pioche ; le premier qui vide sa main gagne. Les règles qui pimentent la table (le 8 qui change
la couleur, le 2 qui fait piocher, le valet qui saute, l'as qui inverse, l'annonce « Dernière ! »)
s'activent une à une, au fil de la campagne ou à la carte dans la partie libre.

« Huit du maquis » est un nom de travail : le nom public reste à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevhuit/releases/latest/download/kevhuit.apk)

## Le parti pris

- aucune publicité, aucun achat, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- le premier défi se gagne en un geste : poser la carte que montre la main fantôme ;
- l'indice est gratuit et dit le coup **et** pourquoi ; un coup refusé dit ce qui était attendu ;
- un échec explique la règle qui a manqué et la donne se rejoue d'un toucher ;
- chaque donne est reproductible : sa graine est affichée, on peut la rejouer à l'identique ;
- la couleur n'est jamais seule : chaque famille a son symbole (cauri, tambour, feuille, soleil) et la
  palette est vérifiée pour les trois daltonismes.

Contenu :

- une campagne de 60 défis en 6 étapes de 10 (La cour, Le marché, Le grin du soir, Le maquis, La fête
  du quartier, Le grand tournoi) ; chaque étape introduit une règle, annoncée à l'avance, avec un
  tutoriel d'un seul geste ; des défis sans fin ensuite ;
- quatre adversaires de force croissante : Awa (hasard pondéré), Moussa (pressé), Tantie Fanta (garde
  ses 8, attaque qui va gagner) et le doyen Kofi (compte les cartes) ;
- le défi du jour (le même pour tous, toujours gagnable, toutes les règles) et sa série ;
- un coffre toutes les 10 victoires, qui ouvre un nouveau dos de cartes en pagne (7 en tout) ;
- la partie libre (2 à 4 joueurs, règles et taille de main au choix) et la partie à deux sur le même
  écran, avec un écran de passage qui cache la main de l'autre.

Margo, le margouillat des murs de la cour, est la mascotte : il réagit aux victoires et aux échecs.

## L'habillage : dos de cartes en wax

L'interface est faite de ce qui est sur la table : un tapis de pagne wax et un jeu de cartes.

- **Matière** : le wax, imprimé en code (anneaux de puits, graines, pois) dans un carreau dessiné une
  fois puis répété (`ui/wax/`). Wax clair et doré pour le tapis de tous les écrans, bordé en haut de sa
  lisière violette ; wax violet, or et vert pour les dos de cartes.
- **Lettrage** : Shrikhand (SIL OFL, embarquée avec sa licence dans `composeResources/files/licences/`)
  pour le nom du jeu, les titres, les boutons et les chiffres ; Nunito pour le texte.
- **Boutons** : l'action est un paquet de cartes dos en l'air, le mot en crème dans un cartouche ; le
  secondaire, une carte face visible (un 8 et son symbole aux coins) ; les boutons à icône et les outils
  de la partie, des cartes dos en l'air avec un médaillon. Les fenêtres sont des faces de cartes et les
  consignes en partie un galon de pagne cranté dont la couleur (et l'icône) dit le ton.
- **Verbe** : « Donner » (les cartes) lance le défi suivant.
- **Mouvement** : à l'accueil, l'éventail de cartes derrière le nom du jeu s'ouvre et se referme de
  quelques degrés (rotation de calques seulement, coupé quand les animations le sont). La partie ne
  porte aucun décor animé.

Palette : `#6A2C91` violet, `#F4B41A` or, `#12805C` vert, `#FFF6E0` crème.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : cartes, règles activables, donne à graine, adversaires, conseiller, campagne, défi du jour, sauvegarde, scène animée |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Une donne est entièrement déterminée par sa configuration (places, règles, taille de main, graine) :
elle se rejoue coup pour coup, ce qui sert à la reprise après fermeture et aux tests. Les 60 défis et
le défi du jour sont vérifiés gagnables dans les tests (joués par le conseiller).

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, donne, IA, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, habillage, parcours, captures (build/reports/captures/)
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes (Margo et son 8), variante de fin d'année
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

Polices Shrikhand et Nunito (SIL Open Font License). Sons, musique, icône, cartes, dos et illustrations créés
pour le jeu, par synthèse et dessin en code.
