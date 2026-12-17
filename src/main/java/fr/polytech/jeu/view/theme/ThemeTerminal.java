package fr.polytech.jeu.view.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.model.TypeDecor;
import fr.polytech.jeu.view.Ecran;
import fr.polytech.jeu.view.Pose;
import fr.polytech.jeu.view.Scene;

/** Niveau 1 : tout est fait de lettres, comme dans un vieux terminal. */
public class ThemeTerminal extends Theme {

    private static final Color FOND = new Color(6, 10, 8);
    private static final Color VERT = new Color(70, 255, 130);
    private static final Color VERT_SOMBRE = new Color(35, 150, 75);
    private static final Font LETTRE = new Font(Font.MONOSPACED, Font.BOLD, C * 6 / 10);

    public ThemeTerminal(BanqueImages images) {
        super(images);
    }

    @Override
    public Ere ere() {
        return Ere.TERMINAL;
    }

    @Override
    public int facteurPixel() {
        return 2;
    }

    @Override
    public Font police(float taille) {
        return policeFichier(new Font(Font.MONOSPACED, Font.BOLD, 12)).deriveFont(taille);
    }

    @Override
    public Color couleurTexte() {
        return VERT;
    }

    @Override
    public Color couleurAccent() {
        return VERT;
    }

    @Override
    public Color couleurDiscrete() {
        return VERT_SOMBRE;
    }

    @Override
    public Color couleurPanneau() {
        return new Color(0, 0, 0, 215);
    }

    @Override
    public double arrondi() {
        return 0;
    }

    @Override
    public void dessinerFond(Graphics2D g, Scene s) {
        g.setColor(FOND);
        g.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        g.setColor(new Color(20, 40, 28));
        for (int y = 0; y < Ecran.HAUTEUR; y += 4) {
            g.fillRect(0, y, Ecran.LARGEUR, 2);
        }
    }

    private void lettre(Graphics2D g, char c, Color couleur, double px, double py) {
        g.setFont(LETTRE);
        g.setColor(couleur);
        FontMetrics fm = g.getFontMetrics();
        String s = String.valueOf(c);
        double x = px + (C - fm.stringWidth(s)) / 2.0;
        double y = py + (C - fm.getHeight()) / 2.0 + fm.getAscent();
        g.drawString(s, (float) x, (float) y);
    }

    @Override
    public void dessinerDecor(Graphics2D g, TypeDecor type, int masque, int x, int y, Scene s) {
        Color c = switch (type) {
            case MUR -> VERT_SOMBRE;
            case ROCHER -> new Color(150, 150, 150);
            case ARBRE -> new Color(170, 110, 60);
            case FEUILLE -> new Color(60, 230, 60);
            case NUAGE -> new Color(235, 235, 235);
            case PICS -> new Color(255, 70, 70);
            case BLOC_A, BLOC_B -> type.getCouche() == s.couche
                ? PixelArt.couleurCouche(type.getCouche())
                : new Color(70, 70, 80);
        };
        lettre(g, type.getSymbole(), c, x * C, y * C);
    }

    @Override
    public void dessinerLueur(Graphics2D g, int x, int y, Scene s) {
        g.setColor(VERT);
        g.fillRect(x * C + 4, y * C, C - 8, 2);
    }

    @Override
    public void dessinerPorte(Graphics2D g, int x, int y, boolean ouverte, Scene s) {
        lettre(g, 'P', ouverte ? new Color(255, 255, 40) : new Color(120, 120, 40), x * C, y * C);
    }

    @Override
    public void dessinerGuide(Graphics2D g, int x, int y, Scene s) {
        lettre(g, 'B', new Color(180, 120, 255), x * C, y * C);
    }

    @Override
    public void dessinerFragment(Graphics2D g, int x, int y, Scene s) {
        if (((int) (s.temps * 3)) % 4 != 3) {
            lettre(g, '*', new Color(120, 220, 255), x * C, y * C);
        }
    }

    @Override
    public void dessinerCheckpoint(Graphics2D g, int x, int y, boolean actif, Scene s) {
        lettre(g, 'C', actif ? new Color(255, 220, 80) : new Color(120, 120, 120), x * C, y * C);
    }

    @Override
    public void dessinerPomme(Graphics2D g, int x, int y, Scene s) {
        lettre(g, 'o', new Color(255, 80, 80), x * C, y * C);
    }

    @Override
    public void dessinerCauchemar(Graphics2D g, double x, double y, Scene s) {
        lettre(g, 'M', new Color(255, 80, 200), x, y);
    }

    @Override
    public void dessinerNuageMobile(Graphics2D g, double x, double y, Scene s) {
        lettre(g, '=', new Color(200, 220, 255), x, y);
    }

    @Override
    public void dessinerJoueur(Graphics2D g, double x, double y, Pose pose, Scene s) {
        lettre(g, 'J', new Color(255, 95, 95), x, y);
    }

    @Override
    public void dessinerCoeur(Graphics2D g, double x, double y, double t, boolean plein) {
        g.setFont(police(18f));
        dessinerTexte(g, plein ? "♥" : "-", x + 2, y + t - 2, plein ? new Color(255, 90, 90) : VERT_SOMBRE);
    }

    @Override
    public void dessinerIconePomme(Graphics2D g, double x, double y, double t) {
        g.setFont(police(20f));
        dessinerTexte(g, "o", x + 3, y + t - 2, new Color(255, 80, 80));
    }

    @Override
    public void dessinerIconeFragment(Graphics2D g, double x, double y, double t) {
        g.setFont(police(20f));
        dessinerTexte(g, "*", x + 3, y + t, new Color(120, 220, 255));
    }

    @Override
    public void dessinerBulle(Graphics2D g, String texte, double y) {
        super.dessinerBulle(g, "> " + texte, y);
    }

    @Override
    protected void dessinerTitreCode(Graphics2D g, String texte, double cx, double cy, double temps) {
        String curseur = ((int) (temps * 2)) % 2 == 0 ? "_" : " ";
        dessinerTextePixelise(g, "> " + texte + curseur, new Font(Font.MONOSPACED, Font.BOLD, 56), VERT, null, cx, cy, 2);
    }
}
