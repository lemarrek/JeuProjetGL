package fr.polytech.jeu.view.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.model.TypeDecor;
import fr.polytech.jeu.view.Ecran;
import fr.polytech.jeu.view.Scene;

/**
 * Niveau 4 : sprites 16-bit de 40×40 (à défaut, ceux de l'ère 8-bit agrandis
 * en Scale2x avec du relief), ciel en dégradé par bandes, montagnes en
 * parallaxe, et le personnage glisse d'une case à l'autre.
 */
public class ThemePixel16 extends ThemePixel {

    private static final Color CIEL_HAUT = new Color(26, 22, 66);
    private static final Color CIEL_BAS = new Color(92, 58, 120);

    public ThemePixel16(BanqueImages images) {
        super(images);
    }

    @Override
    public Ere ere() {
        return Ere.PIXEL_16;
    }

    @Override
    public Mouvement mouvement() {
        return Mouvement.GLISSE;
    }

    @Override
    protected BufferedImage deriver(BufferedImage sprite8bit) {
        return PixelArt.relief(PixelArt.scale2x(sprite8bit));
    }

    @Override
    public Font police(float taille) {
        return policeFichier(new Font(Font.DIALOG, Font.BOLD, 12)).deriveFont(taille);
    }

    @Override
    public Color couleurAccent() {
        return new Color(255, 214, 120);
    }

    @Override
    public void dessinerPanneau(Graphics2D g, double x, double y, double l, double h) {
        // fenêtre façon RPG 16-bit : fond bleu nuit, double bordure claire
        g.setColor(new Color(20, 24, 70, 225));
        g.fill(new Rectangle2D.Double(x, y, l, h));
        g.setStroke(new BasicStroke(2));
        g.setColor(new Color(230, 230, 255));
        g.draw(new Rectangle2D.Double(x + 1, y + 1, l - 2, h - 2));
        g.setColor(new Color(90, 90, 160));
        g.draw(new Rectangle2D.Double(x + 4, y + 4, l - 8, h - 8));
    }

    @Override
    public void dessinerFond(Graphics2D g, Scene s) {
        // dégradé par bandes, comme avec une palette limitée
        int bandes = 10;
        for (int i = 0; i < bandes; i++) {
            g.setColor(PixelArt.melanger(CIEL_HAUT, CIEL_BAS, i / (float) (bandes - 1)));
            int y0 = i * Ecran.HAUTEUR / bandes;
            g.fillRect(0, y0, Ecran.LARGEUR, Ecran.HAUTEUR / bandes + 1);
        }
        g.setColor(new Color(220, 220, 255));
        for (int i = 0; i < 30; i++) {
            double x = ((bruit(i, 7) * 1600 - s.cameraX * 0.05) % 1600 + 1600) % 1600 - 400;
            g.fillRect((int) x, (int) (bruit(i, 8) * 260), 2, 2);
        }
        BufferedImage montagnes = images.image(ere(), "fond_loin");
        if (montagnes == null) {
            montagnes = images.derivee("e4/montagnes", ThemePixel16::peindreMontagnes);
        }
        double decalage = -((s.cameraX * 0.3) % Ecran.LARGEUR + Ecran.LARGEUR) % Ecran.LARGEUR;
        dessinerImage(g, montagnes, decalage, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        dessinerImage(g, montagnes, decalage + Ecran.LARGEUR, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
    }

    /** Montagnes en pixel art (400×300, affichées ×2), raccordables à gauche et à droite. */
    private static BufferedImage peindreMontagnes() {
        return PixelArt.peindre(400, 300, g -> {
            int[] haut = new int[400];
            for (int x = 0; x < 400; x++) {
                double a = 2 * Math.PI * x / 400;
                haut[x] = (int) (190 - 38 * Math.abs(Math.sin(a * 3)) - 16 * Math.sin(a * 7 + 1) - 8 * Math.sin(a * 13));
            }
            for (int x = 0; x < 400; x++) {
                g.setColor(new Color(58, 44, 104));
                g.fillRect(x, haut[x], 1, 300 - haut[x]);
                g.setColor(new Color(84, 66, 140));
                g.fillRect(x, haut[x], 1, 3);
                if (haut[x] < 162) {
                    g.setColor(new Color(220, 220, 250));
                    g.fillRect(x, haut[x], 1, Math.max(1, (162 - haut[x]) / 3));
                }
            }
            for (int x = 0; x < 400; x++) {
                double a = 2 * Math.PI * x / 400;
                int y = (int) (238 - 14 * Math.sin(a * 4 + 2) - 8 * Math.sin(a * 9));
                g.setColor(new Color(36, 30, 70));
                g.fillRect(x, y, 1, 300 - y);
            }
        });
    }

    @Override
    public void dessinerDecor(Graphics2D g, TypeDecor type, int masque, int x, int y, Scene s) {
        super.dessinerDecor(g, type, masque, x, y, s);
        if (type == TypeDecor.MUR || type == TypeDecor.ROCHER) {
            // relief des bords exposés
            int px = x * C;
            int py = y * C;
            if ((masque & HAUT) == 0) {
                g.setColor(new Color(255, 255, 255, 70));
                g.fillRect(px, py, C, 2);
            }
            if ((masque & BAS) == 0) {
                g.setColor(new Color(0, 0, 0, 110));
                g.fillRect(px, py + C - 3, C, 3);
            }
            if ((masque & GAUCHE) == 0) {
                g.setColor(new Color(255, 255, 255, 45));
                g.fillRect(px, py, 2, C);
            }
            if ((masque & DROITE) == 0) {
                g.setColor(new Color(0, 0, 0, 80));
                g.fillRect(px + C - 2, py, 2, C);
            }
        }
    }

    @Override
    protected void dessinerTitreCode(Graphics2D g, String texte, double cx, double cy, double temps) {
        dessinerTextePixelise(g, texte, new Font(Font.DIALOG, Font.BOLD, 70),
            new Color(255, 226, 120), new Color(60, 20, 90), cx + 3, cy + 3, 2);
        dessinerTextePixelise(g, texte, new Font(Font.DIALOG, Font.BOLD, 70),
            new Color(255, 245, 200), new Color(150, 60, 40), cx, cy, 2);
    }
}
