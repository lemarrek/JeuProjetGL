package fr.polytech.jeu.view.theme;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.function.Consumer;

import fr.polytech.jeu.model.Couche;

/**
 * Outils de pixel art : petits sprites dessinés en code (en attendant les
 * skins), contour, agrandissement Scale2x et relief « 16-bit ».
 */
public final class PixelArt {

    /** Taille native d'une case en 8-bit. */
    public static final int TAILLE = 20;

    private static final Color CONTOUR = new Color(18, 12, 30);

    private PixelArt() {
    }

    /** Dessine une image sans antialiasing (pixels nets). */
    public static BufferedImage peindre(int largeur, int hauteur, Consumer<Graphics2D> peintre) {
        BufferedImage img = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        peintre.accept(g);
        g.dispose();
        return img;
    }

    /** Image à partir d'un dessin en caractères ('.' = transparent). */
    public static BufferedImage motif(String[] lignes, Map<Character, Color> palette) {
        int largeur = 0;
        for (String l : lignes) {
            largeur = Math.max(largeur, l.length());
        }
        BufferedImage img = new BufferedImage(largeur, lignes.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < lignes.length; y++) {
            for (int x = 0; x < lignes[y].length(); x++) {
                Color c = palette.get(lignes[y].charAt(x));
                if (c != null) {
                    img.setRGB(x, y, c.getRGB());
                }
            }
        }
        return img;
    }

    private static boolean opaque(BufferedImage img, int x, int y) {
        return x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight() && (img.getRGB(x, y) >>> 24) >= 128;
    }

    /** Ajoute un contour d'un pixel autour des pixels opaques. */
    public static BufferedImage contour(BufferedImage source, Color couleur) {
        BufferedImage img = copie(source);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                if (!opaque(source, x, y) && (opaque(source, x - 1, y) || opaque(source, x + 1, y)
                        || opaque(source, x, y - 1) || opaque(source, x, y + 1))) {
                    img.setRGB(x, y, couleur.getRGB());
                }
            }
        }
        return img;
    }

    /** Agrandissement ×2 « Scale2x » : double la résolution en arrondissant les diagonales. */
    public static BufferedImage scale2x(BufferedImage src) {
        int l = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = new BufferedImage(l * 2, h * 2, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < l; x++) {
                int p = src.getRGB(x, y);
                int a = y > 0 ? src.getRGB(x, y - 1) : p;
                int b = x < l - 1 ? src.getRGB(x + 1, y) : p;
                int c = x > 0 ? src.getRGB(x - 1, y) : p;
                int d = y < h - 1 ? src.getRGB(x, y + 1) : p;
                int e1 = p, e2 = p, e3 = p, e4 = p;
                if (c == a && c != d && a != b) {
                    e1 = a;
                }
                if (a == b && a != c && b != d) {
                    e2 = b;
                }
                if (d == c && d != b && c != a) {
                    e3 = c;
                }
                if (b == d && b != a && d != c) {
                    e4 = d;
                }
                dst.setRGB(2 * x, 2 * y, e1);
                dst.setRGB(2 * x + 1, 2 * y, e2);
                dst.setRGB(2 * x, 2 * y + 1, e3);
                dst.setRGB(2 * x + 1, 2 * y + 1, e4);
            }
        }
        return dst;
    }

    /** Relief : éclaire les bords en haut à gauche, assombrit ceux en bas à droite. */
    public static BufferedImage relief(BufferedImage src) {
        BufferedImage dst = copie(src);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                if (!opaque(src, x, y)) {
                    continue;
                }
                Color c = new Color(src.getRGB(x, y), true);
                if (!opaque(src, x - 1, y) || !opaque(src, x, y - 1)) {
                    dst.setRGB(x, y, melanger(c, Color.WHITE, 0.28f).getRGB());
                } else if (!opaque(src, x + 1, y) || !opaque(src, x, y + 1)) {
                    dst.setRGB(x, y, melanger(c, Color.BLACK, 0.30f).getRGB());
                }
            }
        }
        return dst;
    }

    /** Teinte les pixels opaques vers une couleur. */
    public static BufferedImage teinter(BufferedImage src, Color couleur, float force) {
        BufferedImage dst = copie(src);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                if ((argb >>> 24) == 0) {
                    continue;
                }
                Color c = melanger(new Color(argb, true), couleur, force);
                dst.setRGB(x, y, (argb & 0xFF000000) | (c.getRGB() & 0x00FFFFFF));
            }
        }
        return dst;
    }

    public static BufferedImage miroir(BufferedImage src) {
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                dst.setRGB(src.getWidth() - 1 - x, y, src.getRGB(x, y));
            }
        }
        return dst;
    }

    public static BufferedImage copie(BufferedImage src) {
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dst;
    }

    public static Color melanger(Color a, Color b, float t) {
        return new Color(
            Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
            Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
            a.getAlpha());
    }

    // ------------------------------------------------------------------
    // Sprites 20×20 dessinés en code (ère 8-bit), en attendant les skins
    // ------------------------------------------------------------------

    public static BufferedImage fragment() {
        return contour(peindre(TAILLE, TAILLE, g -> {
            g.setColor(new Color(110, 215, 255));
            g.fillPolygon(new int[] {10, 15, 10, 5}, new int[] {2, 10, 18, 10}, 4);
            g.setColor(new Color(45, 130, 225));
            g.fillPolygon(new int[] {10, 15, 10}, new int[] {2, 10, 18}, 3);
            g.setColor(new Color(235, 250, 255));
            g.fillRect(8, 6, 1, 4);
            g.fillRect(7, 9, 1, 2);
        }), new Color(15, 40, 90));
    }

    public static BufferedImage pics() {
        return contour(peindre(TAILLE, TAILLE, g -> {
            for (int i = 0; i < 3; i++) {
                int x0 = 1 + i * 6;
                g.setColor(new Color(165, 170, 190));
                g.fillPolygon(new int[] {x0, x0 + 3, x0 + 6}, new int[] {19, 7, 19}, 3);
                g.setColor(new Color(235, 238, 248));
                g.drawLine(x0 + 3, 9, x0 + 2, 15);
            }
        }), CONTOUR);
    }

    public static BufferedImage pomme() {
        return contour(peindre(TAILLE, TAILLE, g -> {
            g.setColor(new Color(212, 36, 50));
            g.fillOval(3, 7, 8, 11);
            g.fillOval(9, 7, 8, 11);
            g.fillRect(6, 9, 8, 8);
            g.setColor(new Color(150, 18, 34));
            g.fillRect(13, 12, 3, 4);
            g.fillRect(9, 16, 5, 1);
            g.setColor(new Color(255, 160, 165));
            g.fillRect(5, 9, 2, 3);
            g.setColor(new Color(110, 70, 30));
            g.fillRect(10, 4, 1, 4);
            g.setColor(new Color(80, 180, 60));
            g.fillRect(11, 4, 3, 2);
            g.fillRect(13, 3, 2, 1);
        }), CONTOUR);
    }

    public static BufferedImage checkpoint(boolean actif) {
        return contour(peindre(TAILLE, TAILLE, g -> {
            g.setColor(new Color(110, 70, 40));
            g.fillRect(9, 9, 2, 11);
            g.setColor(new Color(60, 58, 72));
            g.fillRect(6, 2, 8, 8);
            g.fillRect(8, 1, 4, 1);
            g.setColor(actif ? new Color(255, 205, 80) : new Color(85, 88, 110));
            g.fillRect(7, 3, 6, 6);
            if (actif) {
                g.setColor(new Color(255, 248, 210));
                g.fillRect(8, 4, 2, 2);
            }
        }), CONTOUR);
    }

    public static BufferedImage cauchemar(int image) {
        return contour(peindre(TAILLE, TAILLE, g -> {
            g.setColor(new Color(78, 38, 118));
            g.fillOval(3, 2, 14, 14);
            g.fillRect(3, 9, 14, 6);
            int decalage = image % 2 == 0 ? 0 : 2;
            for (int i = 0; i < 3; i++) {
                g.fillRect(3 + i * 5 + decalage, 15, 3, 3);
            }
            g.setColor(new Color(122, 72, 172));
            g.fillRect(6, 4, 4, 3);
            g.setColor(new Color(255, 60, 72));
            g.fillRect(6, 9, 3, 3);
            g.fillRect(11, 9, 3, 3);
            g.setColor(Color.WHITE);
            g.fillRect(7, 9, 1, 1);
            g.fillRect(12, 9, 1, 1);
        }), CONTOUR);
    }

    public static BufferedImage blocCouche(Couche couche, boolean actif) {
        Color base = couleurCouche(couche);
        return peindre(TAILLE, TAILLE, g -> {
            if (actif) {
                g.setColor(base.darker());
                g.fillRect(0, 0, TAILLE, TAILLE);
                g.setColor(base);
                g.fillRect(1, 1, 18, 18);
                g.setColor(melanger(base, Color.WHITE, 0.4f));
                g.fillRect(1, 1, 18, 2);
                g.fillRect(1, 1, 2, 18);
                g.setColor(base.darker().darker());
                if (couche == Couche.A) {
                    g.fillRect(7, 7, 6, 6);
                } else {
                    g.fillOval(6, 6, 8, 8);
                }
            } else {
                g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 120));
                for (int i = 0; i < TAILLE; i += 4) {
                    g.fillRect(i, 0, 2, 1);
                    g.fillRect(i, TAILLE - 1, 2, 1);
                    g.fillRect(0, i, 1, 2);
                    g.fillRect(TAILLE - 1, i, 1, 2);
                }
            }
        });
    }

    public static Color couleurCouche(Couche couche) {
        return couche == Couche.A ? new Color(60, 185, 205) : new Color(225, 100, 172);
    }

    public static BufferedImage nuageMobile(BufferedImage nuage) {
        BufferedImage img = teinter(nuage, new Color(150, 200, 255), 0.35f);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(70, 110, 170));
        g.fillRect(0, img.getHeight() - 2, img.getWidth(), 2);
        g.dispose();
        return img;
    }

    public static BufferedImage coeur(boolean plein) {
        Color c = plein ? new Color(232, 52, 72) : new Color(70, 62, 82);
        return motif(new String[] {
            ".##.##.",
            "#w#####",
            "#######",
            ".#####.",
            "..###..",
            "...#..."},
            Map.of('#', c, 'w', plein ? new Color(255, 190, 200) : c));
    }

    public static BufferedImage cadenas() {
        return motif(new String[] {
            ".###.",
            "#...#",
            "#...#",
            "#####",
            "##.##",
            "##.##",
            "#####"},
            Map.of('#', new Color(255, 214, 90)));
    }
}
