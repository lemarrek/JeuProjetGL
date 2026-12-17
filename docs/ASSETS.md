# 1ception : cahier des charges des skins

> Ce qu'il faut produire (à l'IA ou à la main) pour que les graphismes évoluent d'un niveau à l'autre.
> Le contexte technique et les niveaux sont décrits dans [ROADMAP.md](ROADMAP.md).

---

## 1. L'essentiel

- **Les niveaux 1 et 2 n'ont besoin d'aucune image** : lettres et formes sont dessinées en code. Les skins commencent à l'ère 3.
- **L'ère 3 est prête.** Le héros, le Guide et la porte (20×20) sont dans `assets/e3_8bit/`, ainsi que les tuiles, reconverties sans perte depuis les anciennes images de 1640×1640. Il ne manque que les animations : marche et saut du héros, 2ᵉ image du Guide et de la porte.
- **On dessine toujours à la taille native, jamais pré-agrandi.** C'est le code qui met à l'échelle : en plus proche voisin pour le pixel art, en bicubique pour la HD.
- Une case fait 40×40 px à l'écran (fenêtre de 800×600, soit 20×15 cases). Chaque élément occupe une case.

| Ère (niveau) | Taille native d'une case | Affichage | Couleurs | Style |
|---|---|---|---|---|
| 3 · 8-bit | 20×20 | ×2, plus proche voisin | environ 8 par sprite (12 au maximum, comme `J.png`) | aplats, contour noir de 1 px, quasiment pas d'ombrage |
| 4 · 16-bit | 40×40 | ×1 | 16 par sprite | ombrage en 2 ou 3 tons, lumière venant d'en haut à gauche, contour foncé |
| 5 · 32-bit pré-rendu | 80×80 | ÷2, bicubique | libre | aspect 3D « pâte à modeler », éclairage doux |
| 6 · HD cartoon | 160×160 | ÷4, bicubique | libre | vectoriel, contours épais, cel shading |
| 7 · Rêve lucide | 160×160 | ÷4, bicubique | libre | peinture numérique, halo lumineux, couleurs d'aube |

Les ères 5 à 7 sont dessinées plus grand que leur affichage en 800×600 : elles resteront nettes en plein écran.

---

## 2. Format et rangement

- **PNG RGBA à fond transparent**, sauf les fonds de décor.
- **Personnages tournés vers la droite** (le code fait le miroir pour la gauche), centrés horizontalement, les **pieds sur la dernière ligne de pixels**. Pour l'ère 3, la vue de face actuelle convient ; à partir de l'ère 4, prévoir une vue de profil ou de trois quarts.
- **Animations** : une planche horizontale, avec des images de même taille collées sans marge. Par exemple, `joueur_marche.png` en 16-bit fait 4 images × 40 px = 160×40.
- **Tuiles** : `sol_interieur` doit se raccorder sur ses 4 côtés ; les autres tuiles au moins à gauche et à droite.
- **Rangement** : `src/main/resources/assets/<ère>/<élément>.png`, avec les dossiers `e3_8bit`, `e4_16bit`, `e5_32bit`, `e6_hd` et `e7_reve`. Si un fichier manque, le jeu dessine un remplaçant en code : en 16-bit, l'image 8-bit agrandie en Scale2x avec du relief ; en HD, un dessin vectoriel. On peut donc livrer au fur et à mesure : chaque fichier ajouté remplace aussitôt le dessin de secours.
- **Animations** : le jeu compte les images d'une planche (largeur ÷ hauteur) ; on peut en mettre plus ou moins que ce que propose le tableau.

---

## 3. Liste des fichiers

### Kit commun, pour chaque ère de 3 à 7

Ce kit sert aux niveaux et au teaser de l'écran d'accueil. Les chiffres donnent le nombre d'images par planche.

| Fichier | Contenu | e3 | e4 | e5 | e6 | e7 |
|---|---|---|---|---|---|---|
| `joueur_repos.png` | héros immobile | 1 (existe déjà) | 2 | 1 + anim. code | 1 + anim. code | 1 + anim. code |
| `joueur_marche.png` | cycle de marche | 2 | 4 | 4 | 4 | 4 |
| `joueur_saut.png` | montée, puis chute | 1 | 2 | 2 | 2 | 2 |
| `porte.png` | portail qui scintille | 2 (1 existe) | 4 | 4 | 4 | 4 |
| `guide.png` | le mage (seulement s'il revient dans les niveaux suivants) | 2 (1 existe) | 2 | 2 | 2 | 2 |
| `sol.png` | 2 tuiles : surface herbeuse, intérieur | à convertir | 2 | 2 | 2 | 2 |
| `rocher.png`, `tronc.png`, `feuillage.png`, `nuage.png` | une tuile chacun | à convertir | 1 | 1 | 1 | 1 |

« Anim. code » : en HD, on anime une seule image par du code (respiration, rebond, étirement à l'atterrissage, légère inclinaison en marchant). C'est plus fluide, et cela évite de devoir obtenir 8 images cohérentes d'une IA.

Pour le feuillage et les nuages, une texture raccordable suffit. À partir de l'ère 4, le code arrondit les coins exposés selon les cases voisines, pour éviter les nuages « en escalier ».

### Éléments propres à certaines ères

| Fichier | Ères | Images |
|---|---|---|
| `fragment.png` | 4 à 7 | 4 (scintillement) |
| `pics.png` | 3 à 7 | 1 tuile, pointes vers le haut |
| `checkpoint.png` | 3 à 7 | 2 : éteint, allumé |
| `coeur.png` | 3 à 7 | 2 : plein, vide (sinon dessiné en code) |
| `pomme.png` | 3 à 7 | 1 ou plus (petite animation) |
| `cauchemar.png` | 6 et 7 | 2 à 4 (déplacement) |
| nuage mobile, blocs des couches A et B | 6 et 7 | rien à produire : le code teinte `nuage.png` et `sol.png` (fichiers facultatifs : `nuage_mobile.png`, `bloc_a.png`, `bloc_b.png`, `bloc_a_fantome.png`, `bloc_b_fantome.png`) |

### Fonds, logos et polices

| Fichier | Ères | Taille native | Remarque |
|---|---|---|---|
| (aucun) | 3 | — | couleur unie dessinée en code |
| `ciel.png` | 5 à 7 | 1600×1200 | facultatif : remplace le ciel dessiné en code |
| `fond_loin.png` | 4 à 7 | 400×300 en ère 4 (affiché ×2), 1600×1200 ensuite (affiché ÷2) | doit se raccorder entre le bord gauche et le bord droit |
| `fond_milieu.png` | 5 à 7 | 1600×1200 | transparent en haut |
| `fond_proche.png` | 6 et 7 | 1600×1200 | transparent en haut |
| `logo.png` (« 1ception ») | 3 à 7 | 200×60 (e3), 400×120 (e4), 800×240 (e5 à e7) | les logos des ères 1 et 2 sont faits en code (ASCII art, blocs) |
| polices TTF | toutes | — | `assets/polices/<dossier de l'ère>.ttf`, par exemple `assets/polices/e3_8bit.ttf` ; licence OFL (Google Fonts), par exemple VT323 (e1), Press Start 2P (e3), Pixelify Sans (e4), Fredoka (e5 à e7) |

**Total : environ 80 fichiers**, dont une dizaine déjà présents ou récupérables pour l'ère 3.

---

## 4. Fiches à recopier dans chaque prompt

Recopier ces descriptions **mot pour mot** à chaque ère. C'est ce qui rend le héros reconnaissable d'une ère à l'autre, et donc ce qui donne l'effet « c'est le même monde qui évolue ». Elles sont tirées des sprites actuels.

- **Héros** : `a young boy with short brown hair, big dark eyes and rosy cheeks, wearing a green t-shirt, dark navy-blue trousers and brown shoes`
- **Guide** : `an old wizard with a long white beard, a purple robe and a pointed purple hat with small yellow stars, holding a wooden staff topped with a glowing cyan crystal`
- **Porte** : `a glowing golden arched dream portal with a white rim and a swirling orange spiral inside`
- **Cauchemar** (nouveau) : `a small floating nightmare creature made of dark purple smoke, with two glowing red eyes and wispy tendrils`
- **Fragment** (nouveau) : `a small floating dream shard, a glowing light-blue crystal with sparkles`
- **Pomme** (nouveau) : `a shiny red apple with a short brown stem and one green leaf`
- **Univers** : un monde de rêve la nuit, avec de l'herbe, des arbres, des nuages, des rochers gris. Le ciel s'éclaircit au fil des ères : nuit, puis aube, puis lever du soleil.

---

## 5. Prompts

Ils sont en anglais, parce que les générateurs d'images le comprennent mieux.
Structure : **[style de l'ère] + [sujet] + [cadrage] + [contraintes]**.

**Style de chaque ère**

| Ère | Style |
|---|---|
| e3 | `8-bit pixel art, NES-era video game style, limited 8-color palette, flat colors, 1-pixel black outline, no anti-aliasing, no gradients` |
| e4 | `16-bit pixel art, SNES-era video game style, 16-color palette, soft 2-3 tone shading, light from the top-left, dark outline, no anti-aliasing` |
| e5 | `pre-rendered 3D game sprite, late-1990s CGI look, smooth clay-like shading, soft studio lighting from the top-left, slightly glossy` |
| e6 | `clean 2D cartoon game art, vector style, bold dark outlines, cel shading, vibrant saturated colors, high resolution` |
| e7 | `hand-painted 2D game art, dreamy ethereal atmosphere, soft glow and rim light, painterly brush texture, pastel dawn colors, high resolution` |

**Cadrage**

- Personnage : `full body, side view facing right, centered, feet touching the bottom edge`
- Planche d'animation : `sprite sheet, 4 frames of a walking cycle in a single row, evenly spaced, the exact same character in every frame`
- Tuile : `single square tile for a side-view platformer, seamless on the left and right edges`
- Fond : `wide side-scrolling background layer, seamless horizontally, no characters, 4:3 aspect ratio`

**Contraintes**, à mettre à chaque fois : `plain solid magenta (#FF00FF) background, no text, no watermark, no cast shadow`. Le magenta est facile à détourer ; si l'outil sait faire un vrai fond transparent, le demander directement.

**Exemples complets**

> **Héros, ère 4, marche :** 16-bit pixel art, SNES-era video game style, 16-color palette, soft 2-3 tone shading, light from the top-left, dark outline, no anti-aliasing. Sprite sheet, 4 frames of a walking cycle in a single row, evenly spaced, the exact same character in every frame: a young boy with short brown hair, big dark eyes and rosy cheeks, wearing a green t-shirt, dark navy-blue trousers and brown shoes. Full body, side view facing right, feet touching the bottom edge. Plain solid magenta (#FF00FF) background, no text, no watermark.

> **Sol, ère 6 :** clean 2D cartoon game art, vector style, bold dark outlines, cel shading, vibrant saturated colors. Two square tiles side by side for a side-view platformer: on the left, dirt ground topped with a strip of grass; on the right, plain dirt that is seamless on all four edges. Plain solid magenta (#FF00FF) background, no text.

> **Fond lointain, ère 7 :** hand-painted 2D game art, dreamy ethereal atmosphere, soft glow, painterly brush texture, pastel dawn colors. Wide side-scrolling background layer of distant floating islands and soft clouds under a sunrise sky, seamless horizontally, no characters, 4:3 aspect ratio, no text.

Astuce : donner l'image de l'ère précédente comme **référence** (image-to-image ou « style reference »), et générer toutes les images d'une même ère dans la même session.

---

## 6. Nettoyer une image générée

Cette étape est indispensable pour les ères pixel. Les IA ne produisent pas du vrai pixel art : elles rendent une grande image « style pixel », avec une grille irrégulière, des bords flous, des centaines de couleurs, et souvent un faux fond transparent (un damier dessiné).

1. **Détourer** : passer le fond magenta en transparent, recadrer sur le sujet, rendre l'image carrée (ou au format de la planche).
2. **Réduire** à la taille native (20×20 ou 40×40 par image) **en plus proche voisin**.
3. **Limiter la palette** : 8 couleurs en ère 3, 16 en ère 4. L'idéal est une palette fixe par ère, par exemple une palette Lospec comme « NES » ou « Endesga 32 ».
4. **Retoucher à la main** pendant 5 minutes dans Piskel ou LibreSprite (gratuits) ou dans Aseprite : contour, yeux, pixels isolés.
5. **Vérifier en jeu** : alignement des pieds et raccord des tuiles (en poser 3×3 côte à côte).

Pour les ères 5 à 7, il suffit de détourer puis de réduire en bonne qualité (Lanczos) à 80 ou 160 px.

Le script `outils/normaliser_sprite.py` automatise les étapes 1 à 3 (il demande Pillow : `pip install pillow`). Il garde aussi le même cadrage pour toutes les images d'une animation, pour que le personnage ne tremble pas.

```bash
# héros 8-bit, 8 couleurs
python3 outils/normaliser_sprite.py ia/heros.png src/main/resources/assets/e3_8bit/joueur_repos.png --taille 20 --couleurs 8
# cycle de marche 16-bit : planche de 4 images
python3 outils/normaliser_sprite.py ia/marche.png src/main/resources/assets/e4_16bit/joueur_marche.png --taille 40 --images 4 --couleurs 16
# deux tuiles de sol, sans recadrage
python3 outils/normaliser_sprite.py ia/sol.png src/main/resources/assets/e4_16bit/sol.png --taille 40 --images 2 --tuile --couleurs 16
# sprite HD : réduction lissée, couleurs libres
python3 outils/normaliser_sprite.py ia/heros_hd.png src/main/resources/assets/e7_reve/joueur_repos.png --taille 160 --lisse
```

---

## 7. Sons (facultatif)

Tous les sons sont synthétisés par le jeu et évoluent avec les ères, comme les graphismes. Pour en remplacer un, déposez un fichier WAV au bon endroit :

- **Bruitages** : `src/main/resources/assets/sons/<dossier de l'ère>/<nom>.wav`, avec les mêmes dossiers que les images (`e1_terminal`, `e2_formes`, `e3_8bit`, `e4_16bit`, `e5_32bit`, `e6_hd`, `e7_reve`). Noms possibles :

  | Jeu | Interface |
  |---|---|
  | `saut`, `atterrissage`, `fragment`, `porte_ouverte`, `porte_scellee`, `degat`, `mort`, `ennemi_ecrase`, `checkpoint`, `pomme` (ramassée), `croque` (mangée) | `dialogue`, `capacite`, `marche`, `couche`, `couche_en_attente`, `couche_refusee`, `refus`, `menu_deplacer`, `menu_valider`, `transition`, `reveil` |

- **Musiques** : `assets/sons/<dossier de l'ère>/musique.wav` (jouée en boucle) et `assets/sons/musique_menu.wav`.
- **Format** : WAV PCM 16 bits, mono ou stéréo, à n'importe quelle fréquence ; le jeu convertit. Les MP3 ne sont pas lus.
- **Niveau 7** : en changeant de couche, la musique passe de `e7_reve/musique.wav` à `e3_8bit/musique.wav` à la même position. Pour que la bascule reste musicale, donnez aux deux le même tempo et la même durée.
- **Prompts** pour un générateur de bruitages, par exemple : `8-bit NES jump sound effect, short, square wave`, ou `soft dreamy chime, picking up a crystal, reverb`.

---

## 8. Priorités si le temps manque

1. ~~Convertir les tuiles de l'ère 3 en 20×20 natif~~ : c'est fait.
2. Faire le kit commun des **ères 4 et 7** : c'est le contraste entre le début et la fin qui se voit le plus.
3. Faire le kit commun des ères 5 et 6.
4. Ajouter les éléments propres à certaines ères (pics, pomme, cœur, lanterne, fragment, cauchemar).
5. Finir par les fonds, les logos et les polices.
