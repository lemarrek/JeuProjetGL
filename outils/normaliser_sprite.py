#!/usr/bin/env python3
"""
Nettoie une image générée par une IA pour en faire un sprite du jeu.

Les IA rendent une grande image « style pixel art » : grille irrégulière, bords
flous, centaines de couleurs, fond uni (ou faux damier). Ce script :
  1. rend le fond transparent (couleur de fond donnée, magenta par défaut) ;
  2. découpe la planche en N images (de gauche à droite) ;
  3. recadre sur le sujet, avec le même cadre pour toutes les images d'une
     animation (pas de tremblement), pieds en bas et centré ;
  4. réduit à la taille native de l'ère (20 px en 8-bit, 40 px en 16-bit,
     80 ou 160 px en HD) ;
  5. en pixel art, limite la palette et rend la transparence franche.

Exemples :
  # héros 8-bit (une image), 8 couleurs
  python3 outils/normaliser_sprite.py ia/heros.png src/main/resources/assets/e3_8bit/joueur_repos.png --taille 20 --couleurs 8

  # cycle de marche 16-bit : planche de 4 images, 16 couleurs
  python3 outils/normaliser_sprite.py ia/marche.png src/main/resources/assets/e4_16bit/joueur_marche.png --taille 40 --images 4 --couleurs 16

  # deux tuiles de sol (surface, intérieur) : pas de recadrage
  python3 outils/normaliser_sprite.py ia/sol.png src/main/resources/assets/e4_16bit/sol.png --taille 40 --images 2 --tuile --couleurs 16

  # sprite HD (rêve lucide) : réduction lissée, couleurs libres
  python3 outils/normaliser_sprite.py ia/heros_hd.png src/main/resources/assets/e7_reve/joueur_repos.png --taille 160 --lisse

Nécessite Pillow (pip install pillow). Pensez à retoucher 5 minutes à la main
(Piskel, LibreSprite ou Aseprite) : contour, yeux, pixels isolés.
"""

import argparse
import sys

from PIL import Image


def couleur_hex(texte):
    texte = texte.lstrip("#")
    if len(texte) != 6:
        raise argparse.ArgumentTypeError("couleur attendue au format RRGGBB, par exemple ff00ff")
    return tuple(int(texte[i:i + 2], 16) for i in (0, 2, 4))


def detourer(image, fond, tolerance):
    """Rend transparents les pixels proches de la couleur de fond."""
    image = image.convert("RGBA")
    pixels = image.load()
    largeur, hauteur = image.size
    for y in range(hauteur):
        for x in range(largeur):
            r, g, b, a = pixels[x, y]
            if abs(r - fond[0]) + abs(g - fond[1]) + abs(b - fond[2]) <= tolerance:
                pixels[x, y] = (0, 0, 0, 0)
    return image


def cadre_commun(images):
    """Plus petit rectangle qui contient le sujet de toutes les images."""
    boites = [img.getbbox() for img in images if img.getbbox()]
    if not boites:
        return None
    return (min(b[0] for b in boites), min(b[1] for b in boites),
            max(b[2] for b in boites), max(b[3] for b in boites))


def mettre_au_carre(image):
    """Place l'image dans un carré : centrée horizontalement, posée en bas."""
    largeur, hauteur = image.size
    cote = max(largeur, hauteur)
    carre = Image.new("RGBA", (cote, cote), (0, 0, 0, 0))
    carre.paste(image, ((cote - largeur) // 2, cote - hauteur))
    return carre


def nettoyer_bords(image, fond):
    """Assombrit les pixels du bord teintés par la couleur de fond (liseré magenta) : ils deviennent un contour."""
    hauts = [c for c in range(3) if fond[c] > 127]
    bas = [c for c in range(3) if fond[c] <= 127]
    if not hauts or not bas:
        return image
    pixels = image.load()
    largeur, hauteur = image.size
    a_assombrir = []
    for y in range(hauteur):
        for x in range(largeur):
            r, g, b, a = pixels[x, y]
            if a < 128:
                continue
            voisins = [(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)]
            au_bord = any(not (0 <= vx < largeur and 0 <= vy < hauteur) or pixels[vx, vy][3] < 128 for vx, vy in voisins)
            couleur = (r, g, b)
            teinte = sum(couleur[c] for c in hauts) / len(hauts) - sum(couleur[c] for c in bas) / len(bas)
            if au_bord and teinte > 30:
                a_assombrir.append((x, y))
    for x, y in a_assombrir:
        r, g, b, a = pixels[x, y]
        pixels[x, y] = (int(r * 0.3), int(g * 0.3), int(b * 0.3), 255)
    return image


def reduire_palette(image, couleurs):
    """Limite le nombre de couleurs et rend la transparence franche (0 ou 255)."""
    alpha = image.getchannel("A").point(lambda a: 255 if a >= 128 else 0)
    rgb = image.convert("RGB").quantize(colors=couleurs, method=Image.Quantize.MEDIANCUT).convert("RGB")
    resultat = rgb.convert("RGBA")
    resultat.putalpha(alpha)
    return resultat


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("entree", help="image générée (PNG, JPG...)")
    p.add_argument("sortie", help="fichier PNG à écrire")
    p.add_argument("--taille", type=int, required=True, help="taille native d'une image : 20, 40, 80 ou 160")
    p.add_argument("--images", type=int, default=1, help="nombre d'images côte à côte dans la planche (défaut 1)")
    p.add_argument("--couleurs", type=int, default=0, help="nombre de couleurs max (pixel art) ; 0 = pas de limite")
    p.add_argument("--fond", type=couleur_hex, default=(255, 0, 255), help="couleur du fond à retirer (défaut ff00ff)")
    p.add_argument("--tolerance", type=int, default=90, help="tolérance du détourage (défaut 90)")
    p.add_argument("--tuile", action="store_true", help="tuile ou fond : pas de détourage ni de recadrage")
    p.add_argument("--lisse", action="store_true", help="ères HD : réduction lissée au lieu du pixel art")
    args = p.parse_args()

    source = Image.open(args.entree).convert("RGBA")
    if not args.tuile:
        source = detourer(source, args.fond, args.tolerance)

    largeur_image = source.width // args.images
    images = [source.crop((i * largeur_image, 0, (i + 1) * largeur_image, source.height)) for i in range(args.images)]

    if not args.tuile:
        cadre = cadre_commun(images)
        if cadre is None:
            sys.exit("Image vide après détourage : vérifiez --fond et --tolerance.")
        images = [mettre_au_carre(img.crop(cadre)) for img in images]

    filtre = Image.LANCZOS if args.lisse else Image.BOX
    resultat = Image.new("RGBA", (args.taille * args.images, args.taille), (0, 0, 0, 0))
    for i, img in enumerate(images):
        petite = img.resize((args.taille, args.taille), filtre)
        if not args.tuile:
            petite = nettoyer_bords(petite, args.fond)
        if not args.lisse and args.couleurs > 0:
            petite = reduire_palette(petite, args.couleurs)
        elif not args.lisse:
            petite.putalpha(petite.getchannel("A").point(lambda a: 255 if a >= 128 else 0))
        resultat.paste(petite, (i * args.taille, 0))

    resultat.save(args.sortie)
    print(f"{args.sortie} : {args.images} image(s) de {args.taille}×{args.taille}")


if __name__ == "__main__":
    main()
