# 1ception

Jeu de plateforme en Java (Swing, architecture MVC). Chaque porte franchie fait descendre plus profondément dans un rêve, et le jeu lui-même évolue, façon Evoland. On commence avec les lettres d'un vieux terminal, on passe par le 8-bit et le 16-bit, et on finit dans un rêve lucide en HD.

## Lancer le jeu

Il faut Java 17 ou plus récent et Maven.

```bash
./run.sh                 # compile puis lance le jeu
./run.sh --niveau 5      # démarre directement au niveau 5
./run.sh --muet          # sans le son
mvn test                 # tests JUnit, dont la vérification que chaque niveau peut être terminé
mvn package              # produit target/aventure-1.0-SNAPSHOT.jar
java -jar target/aventure-1.0-SNAPSHOT.jar
```

La progression (niveau le plus avancé atteint et pommes en réserve en y arrivant) est enregistrée dans `~/.1ception/sauvegarde.properties`. Supprimer ce fichier remet tout à zéro.

## Commandes

| Touche | Action |
|---|---|
| ← → ou Q D | se déplacer (maintenir pour avancer) |
| Espace, ↑ ou Z | sauter (à partir du niveau 2) |
| E | parler au Guide |
| G | manger une pomme de la réserve (rend un cœur) |
| A | activer ou désactiver la marche des rêves |
| Tab | changer de couche du rêve (niveau 7) |
| Échap ou P | pause : reprendre, recommencer, menu principal |
| R | recommencer le niveau |
| F11 | agrandir la fenêtre à tout l'écran |
| M | couper ou remettre le son |

## Les niveaux

| # | Niveau | Ère | Nouveauté | Transition d'entrée |
|---|---|---|---|---|
| 1 | Le terminal | lettres ASCII | marcher | coupure sèche |
| 2 | Les formes | aplats de couleur | sauter (par-dessus des pics), pommes qui soignent | écran noir et titre clignotant |
| 3 | Le premier rêve | 8-bit (20×20) | Guide, dialogue, marche des rêves, première lanterne | rideau de gros blocs |
| 4 | Les fragments | 16-bit (40×40) | 3 fragments ouvrent la porte | mosaïque |
| 5 | Les profondeurs | 32-bit « pré-rendu » | descente verticale, lanternes | iris |
| 6 | Les cauchemars | HD cartoon | ennemis, nuages mobiles | fondu enchaîné zoomé |
| 7 | Le rêve lucide | HD peint | bascule entre deux couches (HD / 8-bit) | plongée dans la porte |

Plus on avance, plus le rendu est net et fluide, et le son suit la même évolution :
- niveau 1 : silence et bips ;
- niveaux 2 à 4 : puce 8-bit, puis 16-bit avec écho ;
- niveaux 5 et 6 : synthés doux ;
- niveau 7 : cloches et nappes réverbérées.

C'est toujours la même mélodie, réarrangée à chaque ère. Au niveau 7, changer de couche change aussi l'arrangement, sans perdre le fil de la musique.

À partir du niveau 2, des pics enlèvent un cœur et renvoient à la dernière lanterne allumée, ou au début du niveau s'il n'y en a pas. Au troisième cœur perdu, le niveau recommence. **Les pommes (niveaux 2 à 7)**
- **Ramasser** : passer sur une pomme la met dans la réserve, qui en contient 9 au maximum. Le compteur s'affiche à gauche des cœurs.
- **Manger** : la touche `G` mange une pomme et rend un cœur. Si la vie est déjà pleine ou la réserve vide, rien n'est consommé et un message le dit.
- **Entre les niveaux** : la réserve suit le joueur d'un niveau à l'autre, et « Continuer » la retrouve.
- **En cas d'échec** : si le niveau recommence (mort ou `R`), la réserve revient à ce qu'elle était au début du niveau.

 Aux niveaux 1 à 3, le monde est calculé en basse résolution puis agrandi, et on se déplace case par case. À partir du niveau 4, les personnages glissent d'une case à l'autre. À partir du niveau 5, la caméra est amortie et des particules apparaissent.

## Écrire ou modifier une carte

Les cartes sont dans `src/main/resources/maps/`. Ce sont des fichiers texte rectangulaires, avec exactement un `J` et un `P`.

| Symbole | Élément | Symbole | Élément |
|---|---|---|---|
| `#` | mur / sol | `J` | départ du joueur |
| `R` | rocher | `P` | porte |
| `T` | tronc | `B` | Guide |
| `F` | feuillage (marche des rêves) | `*` | fragment |
| `N` | nuage (marche des rêves) | `C` | lanterne (checkpoint) |
| `^` | pics | `M` | cauchemar |
| `=` | nuage mobile | `a` / `b` | bloc de la couche A / B |
| `o` | pomme (à ramasser) | `.` ou espace | vide |

Pour ajouter un niveau, ajoutez sa définition dans `Campagne.java` : nom, ère, carte, astuce, capacités de départ, et éventuellement les répliques du Guide. Lancez ensuite `mvn test` : le test `NiveauxFaisablesTest` explore automatiquement le niveau et échoue si la porte est inaccessible sans prendre de dégât.

Les cartes 4 à 7 ont été construites avec un petit script (non inclus) ; elles se modifient très bien à la main.

## Architecture

```
fr.polytech.jeu
├── model        règles du jeu, sans aucun affichage
│   ├── Model             état de la partie (machine d'états) et règles, observable
│   ├── Campagne          la liste des niveaux (DefinitionNiveau)
│   ├── Grille, Case, Element…  le monde en cases
│   └── Sauvegarde        progression du joueur
├── view
│   ├── Vue               la fenêtre, les écrans (CardLayout), la boucle de rendu à 60 images/s
│   ├── PanneauAccueil    menu, choix du niveau, teaser des ères
│   ├── PanneauJeu        le jeu : interpolation, caméra, effets, interface, pause, transitions
│   ├── PanneauFin        réveil et crédits
│   ├── RenduMonde        dessine le monde avec un thème
│   ├── son/              bruitages et musiques synthétisés par ère, table de mixage (un fil audio)
│   ├── theme/            un Theme par ère (Terminal, Formes, Pixel8, Pixel16, Prerendu, Cartoon, Reve)
│   └── transition/       une Transition par passage d'ère
└── controller
    └── Controleur        clavier, horloge du jeu (un tic toutes les 120 ms), actions des menus
```

Patrons utilisés :
- **MVC** et **Observateur** : le modèle notifie des `Evenement`.
- **Stratégie** : `Theme` et `Transition`.
- **État** : `EtatPartie` (MENU → EN_JEU ⇄ PAUSE → TRANSITION → … → FIN).

Le modèle reste sur une grille, simple et testable. La fluidité vient de la vue, qui fait glisser l'affichage entre les cases.

## Skins

Les images vont dans `src/main/resources/assets/<ère>/` (`e3_8bit`, `e4_16bit`, `e5_32bit`, `e6_hd`, `e7_reve`). Tout fichier absent est remplacé par un dessin en code : on peut donc livrer les skins au fur et à mesure.

Le cahier des charges complet (tailles, noms de fichiers, prompts pour l'IA) est dans [docs/ASSETS.md](docs/ASSETS.md). Les sons sont tous synthétisés en code. Un fichier `src/main/resources/assets/sons/<ère>/<nom>.wav` remplace le son correspondant (voir le même document). Le script `outils/normaliser_sprite.py` nettoie une image générée par une IA. La feuille de route est dans [docs/ROADMAP.md](docs/ROADMAP.md).
