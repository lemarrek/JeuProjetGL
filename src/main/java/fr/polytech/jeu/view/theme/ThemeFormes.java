package fr.polytech.jeu.view.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.model.TypeDecor;
import fr.polytech.jeu.view.Ecran;
import fr.polytech.jeu.view.Pose;
import fr.polytech.jeu.view.Scene;

/** Niveau 2 : des aplats de couleur, calculés en très basse résolution. */
public class ThemeFormes extends Theme {

    private static final Color FOND = new Color(24, 22, 40);
    private static final int M = 5;

    public ThemeFormes(BanqueImages images) {
        super(images);
    }

    @Override
    public Ere ere() {
        return Ere.FORMES;
    }

    @Override
    public int facteurPixel() {
        return 4;
    }

    @Override
    public Font police(float taille) {
        return policeFichier(new Font(Font.MONOSPACED, Font.BOLD, 12)).deriveFont(taille);
    }

    @Override
    public double arrondi() {
        return 0;
    }

    @Override
    public void dessinerFond(Graphics2D g, Scene s) {
        g.setColor(FOND);
        g.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
    }

    private static void carre(Graphics2D g, Color c, double px, double py) {
        g.setColor(c);
        g.fillRect((int) Math.round(px) + M, (int) Math.round(py) + M, C - 2 * M, C - 2 * M);
    }

    private static void rond(Graphics2D g, Color c, double px, double py) {
        g.setColor(c);
        g.fillOval((int) Math.round(px) + M, (int) Math.round(py) + M, C - 2 * M, C - 2 * M);
    }

    @Override
    public void dessinerDecor(Graphics2D g, TypeDecor type, int masque, int x, int y, Scene s) {
        double px = x * C;
        double py = y * C;
        switch (type) {
            case MUR -> carre(g, new Color(70, 68, 92), px, py);
            case ROCHER -> carre(g, new Color(110, 110, 110), px, py);
            case ARBRE -> carre(g, new Color(137, 81, 41), px, py);
            case FEUILLE -> carre(g, new Color(40, 200, 60), px, py);
            case NUAGE -> carre(g, Color.WHITE, px, py);
            case PICS -> {
                g.setColor(new Color(230, 60, 60));
                g.fillPolygon(new Polygon(new int[] {(int) px + M, (int) px + C / 2, (int) px + C - M},
                    new int[] {(int) py + C - M, (int) py + M, (int) py + C - M}, 3));
            }
            case BLOC_A, BLOC_B -> {
                Color c = PixelArt.couleurCouche(type.getCouche());
                if (type.getCouche() == s.couche) {
                    carre(g, c, px, py);
                } else {
                    g.setColor(c);
                    g.setStroke(new BasicStroke(4));
                    g.drawRect((int) px + M, (int) py + M, C - 2 * M, C - 2 * M);
                }
            }
        }
    }

    @Override
    public void dessinerPorte(Graphics2D g, int x, int y, boolean ouverte, Scene s) {
        carre(g, ouverte ? new Color(255, 255, 20) : new Color(120, 110, 30), x * C, y * C);
    }

    @Override
    public void dessinerGuide(Graphics2D g, int x, int y, Scene s) {
        rond(g, new Color(180, 120, 255), x * C, y * C);
    }

    @Override
    public void dessinerFragment(Graphics2D g, int x, int y, Scene s) {
        int px = x * C;
        int py = y * C;
        g.setColor(new Color(120, 220, 255));
        g.fillPolygon(new int[] {px + C / 2, px + C - 10, px + C / 2, px + 10},
            new int[] {py + 6, py + C / 2, py + C - 6, py + C / 2}, 4);
    }

    @Override
    public void dessinerCheckpoint(Graphics2D g, int x, int y, boolean actif, Scene s) {
        carre(g, actif ? new Color(255, 210, 60) : new Color(90, 90, 100), x * C, y * C);
    }

    @Override
    public void dessinerPomme(Graphics2D g, int x, int y, Scene s) {
        g.setColor(new Color(230, 40, 50));
        g.fillOval(x * C + 8, y * C + 12, C - 16, C - 16);
        g.setColor(new Color(40, 200, 60));
        g.fillRect(x * C + C / 2, y * C + 4, 8, 8);
    }

    @Override
    public void dessinerCauchemar(Graphics2D g, double x, double y, Scene s) {
        rond(g, new Color(230, 60, 200), x, y);
    }

    @Override
    public void dessinerNuageMobile(Graphics2D g, double x, double y, Scene s) {
        carre(g, new Color(190, 210, 255), x, y);
    }

    @Override
    public void dessinerJoueur(Graphics2D g, double x, double y, Pose pose, Scene s) {
        rond(g, new Color(230, 90, 90), x, y);
    }

    @Override
    protected void dessinerTitreCode(Graphics2D g, String texte, double cx, double cy, double temps) {
        dessinerTextePixelise(g, texte.toUpperCase(), new Font(Font.MONOSPACED, Font.BOLD, 72),
            new Color(255, 255, 40), null, cx, cy, 4);
    }
}
