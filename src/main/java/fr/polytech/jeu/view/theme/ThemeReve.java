package fr.polytech.jeu.view.theme;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.view.Ecran;
import fr.polytech.jeu.view.Particules;
import fr.polytech.jeu.view.Scene;

/**
 * Niveau 7 : le rêve lucide. Couleurs pastel d'un lever de soleil, lumière
 * douce, rayons, îles flottantes, poussières lumineuses et vignettage.
 */
public class ThemeReve extends ThemeVectoriel {

    private static final Color VIOLET = new Color(92, 52, 124);

    public ThemeReve(BanqueImages images) {
        super(images);
    }

    @Override
    public Ere ere() {
        return Ere.REVE;
    }

    @Override
    public boolean cameraAnticipe() {
        return true;
    }

    @Override
    protected Color couleur(Teinte t) {
        return switch (t) {
            case HERBE -> new Color(150, 228, 150);
            case HERBE_SOMBRE -> new Color(98, 180, 130);
            case TERRE -> new Color(214, 156, 132);
            case TERRE_SOMBRE -> new Color(184, 122, 112);
            case ROCHE -> new Color(186, 178, 222);
            case ROCHE_SOMBRE -> new Color(140, 128, 186);
            case TRONC -> new Color(186, 128, 104);
            case FEUILLE -> new Color(136, 214, 170);
            case FEUILLE_CLAIRE -> new Color(220, 255, 220);
            case NUAGE -> new Color(255, 248, 252);
            case NUAGE_OMBRE -> new Color(226, 200, 236);
            case PICS -> new Color(236, 214, 246);
            case PEAU -> new Color(255, 218, 186);
            case CHEVEUX -> new Color(150, 92, 60);
            case TSHIRT -> new Color(110, 200, 140);
            case PANTALON -> new Color(84, 96, 176);
            case CHAUSSURES -> new Color(170, 110, 80);
            case YEUX -> new Color(60, 36, 80);
            case JOUES -> new Color(255, 140, 160);
            case ROBE -> new Color(160, 110, 230);
            case BARBE -> new Color(255, 255, 255);
            case BATON -> new Color(170, 120, 90);
            case CRISTAL -> new Color(130, 240, 255);
            case OR -> new Color(255, 214, 120);
            case PORTAIL -> new Color(255, 150, 200);
            case PORTAIL_CLAIR -> new Color(255, 250, 210);
            case FRAGMENT -> new Color(140, 226, 255);
            case CAUCHEMAR -> new Color(96, 60, 140);
            case YEUX_CAUCHEMAR -> new Color(255, 110, 140);
            case POMME -> new Color(255, 116, 140);
            case LANTERNE -> new Color(255, 230, 150);
            case CONTOUR -> new Color(140, 96, 170);
        };
    }

    @Override
    protected void remplir(Graphics2D g, Shape forme, Color c) {
        Rectangle2D b = forme.getBounds2D();
        g.setPaint(new GradientPaint(0, (float) b.getMinY(), clair(c, 0.35f), 0, (float) b.getMaxY(), c));
        g.fill(forme);
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(new Color(255, 255, 255, 110));
        g.draw(forme);
    }

    @Override
    public void dessinerFond(Graphics2D g, Scene s) {
        // ciel, soleil, rayons et vignettage : calculés une seule fois (rien de coûteux à chaque image)
        plan(g, "ciel", 0, s, p -> {
            p.setPaint(new GradientPaint(0, 0, new Color(250, 186, 220), 0, Ecran.HAUTEUR, new Color(255, 234, 180)));
            p.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
            lueur(p, 400, 470, 360, new Color(255, 246, 210), 0.9f);
            lueur(p, 400, 470, 90, new Color(255, 255, 240), 1f);
            Composite avant = p.getComposite();
            p.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.10f));
            p.setColor(Color.WHITE);
            for (int i = 0; i < 7; i++) {
                double a = 0.35 + i * Math.PI * 2 / 7;
                Path2D.Double rayon = new Path2D.Double();
                rayon.moveTo(400, 470);
                rayon.lineTo(400 + Math.cos(a - 0.09) * 1100, 470 + Math.sin(a - 0.09) * 1100);
                rayon.lineTo(400 + Math.cos(a + 0.09) * 1100, 470 + Math.sin(a + 0.09) * 1100);
                rayon.closePath();
                p.fill(rayon);
            }
            p.setComposite(avant);
            p.setPaint(new RadialGradientPaint(400, 300, 520, new float[] {0.55f, 1f},
                new Color[] {new Color(120, 60, 140, 0), new Color(120, 60, 140, 90)}));
            p.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        });
        plan(g, "fond_loin", 0.15, s, 110, 420, p -> {
            for (int i = 0; i < 4; i++) {
                double x = i * 200 + bruit(i, 21) * 80;
                double y = 150 + bruit(i, 22) * 170;
                double l = 90 + bruit(i, 23) * 60;
                Path2D.Double ile = new Path2D.Double();
                ile.moveTo(x, y);
                ile.quadTo(x + l / 2, y - 18, x + l, y);
                ile.quadTo(x + l * 0.7, y + 26, x + l / 2, y + 60);
                ile.quadTo(x + l * 0.3, y + 26, x, y);
                p.setColor(new Color(214, 170, 230, 200));
                p.fill(ile);
                p.setColor(new Color(170, 230, 190, 220));
                p.fill(new RoundRectangle2D.Double(x + 4, y - 8, l - 8, 10, 10, 10));
            }
        });
        plan(g, "fond_milieu", 0.35, s, 420, Ecran.HAUTEUR, p -> {
            for (int i = 0; i < 3; i++) {
                p.setColor(new Color(255, 255, 255, 70 - i * 15));
                p.fill(crete(470 + i * 40, new double[] {14, 6}, new int[] {2 + i, 5}, i));
            }
        });
    }

    @Override
    public void ambiance(Particules p, Scene s, double dt) {
        if (p.hasard() < dt * 5) {
            Color[] couleurs = {new Color(255, 255, 255), new Color(255, 230, 150), new Color(255, 180, 220)};
            p.flotter(s.cameraX + p.hasard() * Ecran.LARGEUR, s.cameraY + 200 + p.hasard() * 420,
                couleurs[(int) (p.hasard() * 3)], 2.5 + p.hasard() * 2.5, 4.5);
        }
    }

    @Override
    protected void lueur(Graphics2D g, double cx, double cy, double rayon, Color c, float intensite) {
        super.lueur(g, cx, cy, rayon * 1.3, c, Math.min(1f, intensite * 1.25f));
    }

    @Override
    public Font police(float taille) {
        return policeFichier(new Font(Font.SANS_SERIF, Font.BOLD, 12)).deriveFont(taille);
    }

    @Override
    public Color couleurTexte() {
        return VIOLET;
    }

    @Override
    public Color couleurDiscrete() {
        return new Color(150, 120, 170);
    }

    @Override
    public Color couleurAccent() {
        return new Color(214, 80, 150);
    }

    @Override
    public void dessinerPanneau(Graphics2D g, double x, double y, double l, double h) {
        Shape panneau = new RoundRectangle2D.Double(x, y, l, h, 18, 18);
        g.setColor(new Color(255, 255, 255, 150));
        g.fill(panneau);
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(new Color(255, 255, 255, 230));
        g.draw(panneau);
    }

    @Override
    protected void dessinerTitreCode(Graphics2D g, String texte, double cx, double cy, double temps) {
        Font f = new Font(Font.SERIF, Font.BOLD | Font.ITALIC, 84);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), texte);
        double x = cx - fm.stringWidth(texte) / 2.0;
        double y = cy + fm.getAscent() / 2.0 - 12 + Math.sin(temps * 1.2) * 3;
        Shape lettres = AffineTransform.getTranslateInstance(x, y).createTransformedShape(gv.getOutline());
        for (int i = 6; i >= 1; i--) {
            g.setStroke(new BasicStroke(i * 3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 170, 220, 22));
            g.draw(lettres);
        }
        g.setPaint(new GradientPaint(0, (float) (y - fm.getAscent()), new Color(255, 255, 255),
            0, (float) y, new Color(255, 200, 120)));
        g.fill(lettres);
        Area brillance = new Area(lettres);
        brillance.intersect(new Area(new Ellipse2D.Double(x - 40 + ((temps * 160) % 700), y - 120, 60, 200)));
        g.setColor(new Color(255, 255, 255, 160));
        g.fill(brillance);
    }
}
