# 1ception : review et roadmap

> Objectif : au moins 7 niveaux de plus en plus riches, façon Evoland. Chaque niveau fait « évoluer » le jeu
> (graphismes, fluidité, mécaniques), et un écran d'accueil permet de jouer, de reprendre à un niveau et donne
> un avant-goût de ces évolutions. Les skins sont détaillés dans [ASSETS.md](ASSETS.md), et le fonctionnement
> général dans le [README](../README.md).

---

## Où on en est (17/12/2026)

| Phase | Contenu | État |
|---|---|---|
| 0 | Bugs, README, tests JUnit, tuiles de l'ère 3 en 20×20 natif | ✅ fait |
| 1 | Socle : niveaux déclarés, un thème par ère, banque d'images, machine d'états, boucle à 60 images/s | ✅ fait |
| 2 | Accueil, choix du niveau, sauvegarde, pause et recommencer | ✅ fait |
| 3 | Moteur de transitions et les 7 effets | ✅ fait |
| 4 | Mécaniques et cartes des niveaux 4 à 7 | ✅ fait (cartes 1 à 3 gardées telles quelles) |
| 5 | Intégration des skins, animations, parallaxe, particules | 🟡 moteur prêt, avec des dessins de secours en code ; reste à produire les images ([ASSETS.md](ASSETS.md)) |
| 6 | Teaser, écran de fin, crédits, son, finitions | ✅ teaser, fin, crédits et son faits ; restent les réglages après essais |

**Ajouté ensuite :**
- **Son** : bruitages et musiques synthétisés en code, qui évoluent avec les ères. Un fil audio dédié avec une table de mixage logicielle : aucun blocage du jeu. `M` coupe le son.
- **Pommes et dangers dès le niveau 2** (pas au niveau 1) : des pics, 3 pommes par niveau, et une lanterne aux niveaux 3 et 4 pour ne pas tout recommencer après une chute.
- **Réserve de pommes** : on ramasse les pommes (9 au maximum) et on les mange avec `G` pour regagner un cœur. La réserve suit le joueur d'un niveau à l'autre et est sauvegardée ; elle revient à son état de début de niveau si le niveau recommence.
- **Niveau 7 plus fluide** :
  - la bascule de couche ne fige plus l'écran ;
  - les deux couches partagent la même caméra et les mêmes déplacements ;
  - un Tab appuyé trop tôt est retenu quelques tics ;
  - si le sol disparaît, on a un court instant pour sauter ;
  - une lanterne a été ajoutée avant le pont.
- **Rendu HD optimisé** : 7 ms par image en 1920×1080, contre 20 ms avant.

**Vérifications faites :**
- 50 tests JUnit passent, dont la synthèse et le mixage du son. Pour chaque niveau, un solveur cherche un chemin jusqu'à la porte sans dégât, puis le rejoue comme au clavier.
- Un parcours complet a été simulé sans écran : accueil, choix du niveau, pause, les 7 niveaux joués au clavier avec leurs transitions, fin, retour au menu.

**Pas encore fait :** une partie jouée à la main dans la vraie fenêtre (le ressenti du clavier et de la vitesse reste à juger).

**Ce qui reste à faire :**
1. Jouer les 7 niveaux à la main et ajuster la difficulté (longueur des sauts, vitesse des ennemis).
2. Produire les skins des ères 4 à 7, et compléter l'ère 3 (marche, saut). Voir [ASSETS.md](ASSETS.md).
3. Écouter et régler le volume des sons ; remplacer, si vous le souhaitez, certains sons par des fichiers WAV (voir [ASSETS.md](ASSETS.md)).
4. Bonus Evoland : des coffres qui débloquent chaque nouveauté dans le niveau, avec un bandeau.
5. Corriger, si vous le souhaitez, les droits de `~/.m2`. Sur la machine de mpsabon, certains dossiers appartiennent à un autre utilisateur (uid 1001), ce qui empêche Maven de télécharger les dépendances des tests. Correctif : `sudo chown -R "$USER": ~/.m2`.

---

## 1. Bugs et dette technique relevés lors de la review (tous corrigés)

| # | Problème | Correctif |
|---|---|---|
| 1 | La bulle du Guide débordait de l'écran | Le texte est découpé en lignes (`Theme.couperLignes`) |
| 2 | Le changement de niveau se faisait en plein déplacement (`descendre()` dans `essayerDeplacer`) | La porte fait passer le jeu en état TRANSITION ; le contrôleur charge le niveau suivant après la transition |
| 3 | Crash si une carte n'avait pas de porte | `ChargeurNiveau` exige exactement un `J` et un `P` |
| 4 | La règle du saut était dans le contrôleur (`profondeur >= 1`) | Capacités (`Capacite`) déclarées par niveau dans `Campagne` |
| 5 | La grille s'affichait dans la console à chaque touche | Supprimé |
| 6 | Les tuiles de l'ère 3 faisaient 1640×1640 avec un quadrillage dessiné dedans | Converties sans perte en 20×20 natif (`assets/e3_8bit/`), avec une tuile de surface et une tuile d'intérieur |
| 7 | La vitesse dépendait de la répétition clavier de l'OS, et le focus pouvait être perdu | Touches enfoncées mémorisées et un seul `KeyEventDispatcher` ; au plus un pas par tic |
| 8 | Code mort : points de vie, porte, `Direction.HAUT` | Les PV servent au niveau 5 et la porte peut être scellée ; `HAUT` est supprimé |
| 9 | READMEs vides, aucun test | README écrit, 39 tests JUnit |

---

## 2. Le socle technique

| Brique | Rôle | Pattern |
|---|---|---|
| `DefinitionNiveau`, `Campagne` | carte, ère, capacités de départ, astuce, répliques du Guide | — |
| `Ere` + `Theme` (`view/theme`) | une classe de rendu par ère | Stratégie |
| `BanqueImages` | charge `assets/<ère>/…` une fois, découpe les planches, garde en cache ; si un fichier manque, dessin de secours en code | — |
| `EtatPartie` | MENU → EN_JEU ⇄ PAUSE → TRANSITION → EN_JEU … → FIN | État |
| `Transition` (`view/transition`) | `dessiner(g, avant, apres, t)` avec `t` de 0 à 1 | Stratégie |
| Boucle de rendu | environ 60 images/s (`Vue`), séparée du tic logique de 120 ms (`Controleur`) | — |
| `Sauvegarde` | `~/.1ception/sauvegarde.properties` | — |
| Vue en `CardLayout` | `PanneauAccueil`, `PanneauJeu`, `PanneauFin` | — |

```mermaid
stateDiagram-v2
    [*] --> MENU
    MENU --> EN_JEU : Jouer / Continuer / Choisir un niveau
    EN_JEU --> PAUSE : Échap
    PAUSE --> EN_JEU : Reprendre ou Recommencer
    PAUSE --> MENU : Menu principal
    EN_JEU --> TRANSITION : porte franchie
    TRANSITION --> EN_JEU : niveau suivant chargé
    TRANSITION --> FIN : c'était le dernier niveau
    FIN --> MENU
```

**Du pixelisé au net.** Dans les ères 1 à 3, le monde est calculé dans une petite image (200×150 au niveau 2, 400×300 aux niveaux 1 et 3) puis agrandi sans lissage. À partir du niveau 4, il est dessiné en pleine résolution, avec antialiasing en HD. Les fonds et les tuiles sont gardés en cache à la taille exacte de l'écran, ce qui donne 4 à 6 ms par image en HD, y compris en plein écran.

**Le fluide.** Le modèle reste sur une grille, ce qui le garde simple et testable. C'est la vue qui fait glisser l'affichage entre les cases : à vitesse constante au niveau 4, avec amorti ensuite. La caméra est amortie à partir du niveau 5 et anticipe la direction du regard à partir du niveau 6. Des particules, des secousses et des étirements du personnage s'ajoutent en HD.

---

## 3. Les 7 niveaux

Règle de design : **une seule nouveauté par niveau**, d'abord montrée sans danger, puis mise à l'épreuve, puis combinée avec les précédentes.

| Niv. | Ère | Nouveauté | Carte |
|---|---|---|---|
| 1 | Terminal | marcher | `map1.txt` (d'origine) |
| 2 | Formes | sauter, par-dessus des pics ; 3 PV et pommes qui soignent | `map2.txt` (décor d'origine, le même que le 1 en plus évolué, avec des pics et des pommes) |
| 3 | 8-bit | le Guide transmet la marche des rêves ; première lanterne avant la montée finale | `map3.txt` (décor d'origine, avec des pics, des pommes et une lanterne) |
| 4 | 16-bit | 3 fragments ouvrent la porte : un sur les rochers, un dans les nuages, un au fond du ravin derrière des pics | `map4.txt`, 110×15 |
| 5 | 32-bit pré-rendu | descente verticale, plusieurs lanternes | `map5.txt`, 90×24 |
| 6 | HD cartoon | cauchemars à écraser, nuages mobiles au-dessus des pics | `map6.txt`, 110×16 |
| 7 | Rêve lucide | le Guide apprend à basculer de couche : la couche A est en HD, la couche B dans un souvenir 8-bit ; bascules en plein saut | `map7.txt`, 120×16 |

Les cartes 1 et 2 ont été gardées : retrouver le même décor dans une ère plus évoluée est un vrai effet Evoland.

Chaque niveau a une astuce affichée au début. Le Guide revient aux niveaux 4 à 7 pour expliquer la nouveauté.

---

## 4. Transitions

**La grossièreté de la transition suit l'ère.** Dans l'espace, on passe des gros blocs aux pixels puis au continu ; dans le temps, de 8 à 12 images/s sans easing au début à 60 images/s avec easing à la fin.

| Passage | Effet | Durée |
|---|---|---|
| menu → niveau | coupure sèche | 0 |
| 1 → 2 | écran noir et titre du niveau qui clignote (8 images/s) | 1,2 s |
| 2 → 3 | rideau de blocs en diagonale (12 images/s) | 1 s |
| 3 → 4 | mosaïque : pixellisation puis dé-pixellisation (20 images/s) | 1,1 s |
| 4 → 5 | iris qui se referme sur le joueur puis s'ouvre ailleurs | 1,2 s |
| 5 → 6 | fondu enchaîné avec zoom | 1,1 s |
| 6 → 7 | plongée dans la porte : zoom, flou, flash blanc | 1,8 s |
| 7 → fin | fondu au blanc, puis réveil et crédits | 2,2 s |
| bascule de couche (niv. 7) | changement immédiat, avec un anneau de lumière qui part du joueur et un léger éclat de couleur ; rien ne se fige | 0,24 s |

---

## 5. Écran d'accueil

- **Menu** : `Continuer : niveau N` (si une sauvegarde existe), `Nouvelle partie`, `Choisir un niveau`, `Quitter`. Clavier ou souris.
- **Choisir un niveau** : 7 cartes. Les niveaux débloqués montrent une miniature de leur carte dans leur ère, calculée à l'exécution. Les autres sont verrouillés (cadenas, « ??? »).
- **Teaser** : en fond, un petit décor (arbres, nuages, porte, le héros qui marche) passe par les ères 1 à 4 avec un balayage lumineux, puis un éclair du rêve lucide, puis retour au terminal. Le logo change de style avec l'ère ; un `logo.png` par ère le remplace si le fichier existe.
- **En jeu** : `Échap` ouvre la pause (reprendre, recommencer, menu), `R` recommence le niveau, `F11` passe en plein écran.
