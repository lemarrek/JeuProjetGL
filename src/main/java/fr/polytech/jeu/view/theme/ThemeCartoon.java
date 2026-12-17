package fr.polytech.jeu.view.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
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
import fr.polytech.jeu.view.Scene;

/**
 * Niveau 6 : HD façon dessin animé. Aplats saturés, ombre franche et gros
 * contours, ciel d'aube, montagnes et collines sur trois plans.
 */
public class ThemeCartoon extends ThemeVectoriel {

    private static final Color CONTOUR = new Color(29, 21, 48);

    public ThemeCartoon(BanqueImages images) {
        super(images);
    }

    @Override
    public Ere ere() {
        return Ere.CARTOON;
    }

    @Override
    public boolean cameraAnticipe() {
        return true;
    }

    @Override
    protected Color couleur(Teinte t) {
        return switch (t) {
            case HERBE -> new Color(98, 212, 82);
            case HERBE_SOMBRE -> new Color(52, 150, 62);
            case TERRE -> new Color(176, 108, 62);
            case TERRE_SOMBRE -> new Color(130, 76, 44);
            case ROCHE -> new Color(150, 158, 176);
            case ROCHE_SOMBRE -> new Color(98, 104, 124);
            case TRONC -> new Color(146, 90, 50);
            case FEUILLE -> new Color(64, 182, 82);
            case FEUILLE_CLAIRE -> new Color(150, 232, 120);
            case NUAGE -> new Color(255, 255, 255);
            case NUAGE_OMBRE -> new Color(196, 206, 240);
            case PICS -> new Color(214, 222, 236);
            case PEAU -> new Color(255, 210, 166);
            case CHEVEUX -> new Color(140, 82, 38);
            case TSHIRT -> new Color(72, 176, 84);
            case PANTALON -> new Color(50, 62, 150);
            case CHAUSSURES -> new Color(140, 86, 46);
            case YEUX -> new Color(29, 21, 48);
            case JOUES -> new Color(255, 120, 120);
            case ROBE -> new Color(130, 76, 214);
            case BARBE -> new Color(255, 255, 255);
            case BATON -> new Color(150, 98, 52);
            case CRISTAL -> new Color(90, 230, 255);
            case OR -> new Color(255, 206, 64);
            case PORTAIL -> new Color(150, 60, 200);
            case PORTAIL_CLAIR -> new Color(255, 190, 90);
            case FRAGMENT -> new Color(90, 210, 255);
            case CAUCHEMAR -> new Color(88, 44, 130);
            case YEUX_CAUCHEMAR -> new Color(255, 76, 90);
            case POMME -> new Color(238, 60, 70);
            case LANTERNE -> new Color(255, 214, 90);
            case CONTOUR -> CONTOUR;
        };
    }

    @Override
    protected void remplir(Graphics2D g, Shape forme, Color c) {
        g.setColor(c);
        g.fill(forme);
        Rectangle2D b = forme.getBounds2D();
        Area ombre = new Area(forme);
        ombre.intersect(new Area(new Rectangle2D.Double(b.getX() - 1, b.getY() + b.getHeight() * 0.62,
            b.getWidth() + 2, b.getHeight())));
        g.setColor(new Color(0, 0, 0, 45));
        g.fill(ombre);
    }

    @Override
    protected void contour(Graphics2D g, Shape forme) {
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(CONTOUR);
        g.draw(forme);
    }

    @Override
    public void dessinerFond(Graphics2D g, Scene s) {
        plan(g, "ciel", 0, s, p -> {
            p.setPaint(new GradientPaint(0, 0, new Color(98, 84, 220), 0, Ecran.HAUTEUR, new Color(255, 170, 150)));
            p.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
            lueur(p, 610, 160, 130, new Color(255, 230, 150), 0.45f);
            Shape soleil = new Ellipse2D.Double(550, 100, 120, 120);
            p.setColor(new Color(255, 216, 108));
            p.fill(soleil);
            p.setStroke(new BasicStroke(3f));
            p.setColor(new Color(240, 150, 80));
            p.draw(soleil);
        });
        plan(g, "fond_loin", 0.15, s, 230, Ecran.HAUTEUR, p -> {
            Path2D.Double montagnes = new Path2D.Double();
            montagnes.moveTo(0, Ecran.HAUTEUR);
            for (int i = 0; i <= 8; i++) {
                double x = i * 100;
                montagnes.lineTo(x, 400 - (i % 2 == 0 ? 20 : 0));
                if (i < 8) {
                    montagnes.lineTo(x + 50, 250 + bruit(i % 8, 3) * 60);
                }
            }
            montagnes.lineTo(Ecran.LARGEUR, Ecran.HAUTEUR);
            montagnes.closePath();
            p.setColor(new Color(124, 104, 214));
            p.fill(montagnes);
            p.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            p.setColor(new Color(64, 46, 130));
            p.draw(montagnes);
        });
        plan(g, "fond_milieu", 0.3, s, 100, 300, p -> {
            for (int i = 0; i < 4; i++) {
                double x = i * 200 + 40 + bruit(i, 9) * 60;
                double y = 120 + bruit(i, 10) * 120;
                Area nuage = new Area(new RoundRectangle2D.Double(x, y + 18, 110, 34, 34, 34));
                nuage.add(new Area(new Ellipse2D.Double(x + 18, y, 46, 46)));
                nuage.add(new Area(new Ellipse2D.Double(x + 52, y + 6, 40, 40)));
                p.setColor(new Color(255, 255, 255, 235));
                p.fill(nuage);
                p.setStroke(new BasicStroke(2.5f));
                p.setColor(new Color(150, 120, 200));
                p.draw(nuage);
            }
        });
        plan(g, "fond_proche", 0.5, s, 450, Ecran.HAUTEUR, p -> {
            Shape collines = crete(500, new double[] {26, 12}, new int[] {3, 8}, 0.7);
            p.setColor(new Color(92, 190, 112));
            p.fill(collines);
            p.setStroke(new BasicStroke(3f));
            p.setColor(new Color(36, 100, 64));
            p.draw(collines);
        });
    }

    @Override
    public Color couleurTexte() {
        return CONTOUR;
    }

    @Override
    public Color couleurDiscrete() {
        return new Color(110, 100, 130);
    }

    @Override
    public Color couleurAccent() {
        return new Color(200, 60, 130);
    }

    @Override
    public void dessinerPanneau(Graphics2D g, double x, double y, double l, double h) {
        Shape panneau = new RoundRectangle2D.Double(x, y, l, h, 16, 16);
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new RoundRectangle2D.Double(x + 3, y + 4, l, h, 16, 16));
        g.setColor(new Color(255, 252, 240));
        g.fill(panneau);
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(CONTOUR);
        g.draw(panneau);
    }

    @Override
    protected void dessinerTitreCode(Graphics2D g, String texte, double cx, double cy, double temps) {
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, 80);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), texte);
        double x = cx - fm.stringWidth(texte) / 2.0;
        double y = cy + fm.getAscent() / 2.0 - 10;
        AffineTransform t = AffineTransform.getTranslateInstance(x, y);
        t.rotate(Math.sin(temps * 1.5) * 0.02, fm.stringWidth(texte) / 2.0, -fm.getAscent() / 2.0);
        Shape lettres = t.createTransformedShape(gv.getOutline());
        g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(CONTOUR);
        g.draw(lettres);
        g.setPaint(new GradientPaint(0, (float) (y - fm.getAscent()), new Color(255, 236, 120),
            0, (float) y, new Color(255, 140, 70)));
        g.fill(lettres);
    }
}
