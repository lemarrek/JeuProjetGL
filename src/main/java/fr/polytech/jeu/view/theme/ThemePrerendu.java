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
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.view.Ecran;
import fr.polytech.jeu.view.Particules;
import fr.polytech.jeu.view.Scene;

/**
 * Niveau 5 : l'époque des sprites « pré-rendus en 3D ». Formes lissées avec
 * un dégradé et un reflet qui leur donnent du volume, nuit étoilée, collines
 * en parallaxe et lucioles.
 */
public class ThemePrerendu extends ThemeVectoriel {

    public ThemePrerendu(BanqueImages images) {
        super(images);
    }

    @Override
    public Ere ere() {
        return Ere.PRERENDU;
    }

    @Override
    protected Color couleur(Teinte t) {
        return switch (t) {
            case HERBE -> new Color(78, 170, 72);
            case HERBE_SOMBRE -> new Color(40, 110, 48);
            case TERRE -> new Color(122, 78, 46);
            case TERRE_SOMBRE -> new Color(88, 54, 32);
            case ROCHE -> new Color(128, 132, 146);
            case ROCHE_SOMBRE -> new Color(84, 88, 102);
            case TRONC -> new Color(110, 70, 42);
            case FEUILLE -> new Color(52, 140, 62);
            case FEUILLE_CLAIRE -> new Color(120, 200, 110);
            case NUAGE -> new Color(226, 232, 246);
            case NUAGE_OMBRE -> new Color(160, 170, 205);
            case PICS -> new Color(190, 196, 212);
            case PEAU -> new Color(255, 206, 160);
            case CHEVEUX -> new Color(120, 72, 34);
            case TSHIRT -> new Color(58, 140, 70);
            case PANTALON -> new Color(40, 44, 110);
            case CHAUSSURES -> new Color(110, 70, 40);
            case YEUX -> new Color(30, 24, 40);
            case JOUES -> new Color(245, 130, 120);
            case ROBE -> new Color(112, 62, 184);
            case BARBE -> new Color(238, 238, 245);
            case BATON -> new Color(120, 80, 40);
            case CRISTAL -> new Color(90, 220, 255);
            case OR -> new Color(240, 196, 70);
            case PORTAIL -> new Color(120, 40, 150);
            case PORTAIL_CLAIR -> new Color(255, 170, 90);
            case FRAGMENT -> new Color(100, 210, 255);
            case CAUCHEMAR -> new Color(70, 34, 104);
            case YEUX_CAUCHEMAR -> new Color(255, 70, 80);
            case POMME -> new Color(210, 38, 52);
            case LANTERNE -> new Color(255, 206, 100);
            case CONTOUR -> new Color(20, 16, 30);
        };
    }

    @Override
    protected void remplir(Graphics2D g, Shape forme, Color c) {
        Rectangle2D b = forme.getBounds2D();
        g.setPaint(new GradientPaint((float) b.getMinX(), (float) b.getMinY(), clair(c, 0.3f),
            (float) b.getMaxX(), (float) b.getMaxY(), sombre(c, 0.35f)));
        g.fill(forme);
        Area reflet = new Area(forme);
        reflet.intersect(new Area(new Ellipse2D.Double(b.getX() + b.getWidth() * 0.12, b.getY() + b.getHeight() * 0.06,
            b.getWidth() * 0.5, b.getHeight() * 0.32)));
        g.setColor(new Color(255, 255, 255, 70));
        g.fill(reflet);
    }

    @Override
    public void dessinerFond(Graphics2D g, Scene s) {
        plan(g, "ciel", 0, s, p -> {
            p.setPaint(new GradientPaint(0, 0, new Color(12, 16, 48), 0, Ecran.HAUTEUR, new Color(62, 42, 108)));
            p.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
            for (int i = 0; i < 90; i++) {
                double t = 1 + bruit(i, 31) * 2;
                p.setColor(new Color(255, 255, 255, 90 + (int) (bruit(i, 32) * 150)));
                p.fill(new Ellipse2D.Double(bruit(i, 33) * Ecran.LARGEUR, bruit(i, 34) * 380, t, t));
            }
            lueur(p, 640, 110, 90, new Color(200, 210, 255), 0.35f);
            p.setPaint(new GradientPaint(610, 80, new Color(250, 250, 255), 670, 140, new Color(170, 180, 220)));
            p.fill(new Ellipse2D.Double(612, 82, 56, 56));
        });
        plan(g, "fond_loin", 0.2, s, 340, Ecran.HAUTEUR, p -> {
            Shape collines = crete(410, new double[] {30, 14}, new int[] {2, 5}, 0.4);
            p.setPaint(new GradientPaint(0, 360, new Color(52, 46, 110), 0, Ecran.HAUTEUR, new Color(22, 20, 56)));
            p.fill(collines);
        });
        plan(g, "fond_milieu", 0.45, s, 430, Ecran.HAUTEUR, p -> {
            Shape collines = crete(480, new double[] {24, 10}, new int[] {3, 7}, 1.3);
            p.setPaint(new GradientPaint(0, 440, new Color(30, 70, 74), 0, Ecran.HAUTEUR, new Color(10, 26, 32)));
            p.fill(collines);
        });
    }

    @Override
    public void ambiance(Particules p, Scene s, double dt) {
        if (p.hasard() < dt * 2.5) {
            p.flotter(s.cameraX + p.hasard() * Ecran.LARGEUR, s.cameraY + 260 + p.hasard() * 340,
                new Color(220, 255, 140), 3, 3.5);
        }
    }

    @Override
    public Color couleurPanneau() {
        return new Color(12, 14, 44, 205);
    }

    @Override
    public Color couleurAccent() {
        return new Color(255, 214, 120);
    }

    @Override
    public void dessinerPanneau(Graphics2D g, double x, double y, double l, double h) {
        Shape panneau = new RoundRectangle2D.Double(x, y, l, h, 14, 14);
        g.setPaint(new GradientPaint((float) x, (float) y, new Color(40, 44, 96, 220),
            (float) x, (float) (y + h), new Color(10, 12, 36, 220)));
        g.fill(panneau);
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(new Color(150, 160, 230, 160));
        g.draw(panneau);
    }

    @Override
    protected void dessinerTitreCode(Graphics2D g, String texte, double cx, double cy, double temps) {
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, 76);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), texte);
        Shape lettres = gv.getOutline();
        double x = cx - fm.stringWidth(texte) / 2.0;
        double y = cy + fm.getAscent() / 2.0 - 10;
        Shape placees = AffineTransform.getTranslateInstance(x, y).createTransformedShape(lettres);
        g.setColor(new Color(0, 0, 0, 140));
        g.fill(AffineTransform.getTranslateInstance(5, 6).createTransformedShape(placees));
        g.setPaint(new GradientPaint(0, (float) (y - fm.getAscent()), new Color(245, 245, 255),
            0, (float) y, new Color(110, 130, 200)));
        g.fill(placees);
        g.setStroke(new BasicStroke(2f));
        g.setColor(new Color(30, 30, 70));
        g.draw(placees);
    }
}
