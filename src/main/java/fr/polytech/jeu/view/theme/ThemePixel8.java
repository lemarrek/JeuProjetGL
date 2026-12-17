package fr.polytech.jeu.view.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.view.Ecran;
import fr.polytech.jeu.view.Scene;

/** Niveau 3 : sprites 8-bit de 20×20 affichés ×2, déplacements case par case. */
public class ThemePixel8 extends ThemePixel {

    private static final Color FOND = new Color(24, 22, 40);

    public ThemePixel8(BanqueImages images) {
        super(images);
    }

    @Override
    public Ere ere() {
        return Ere.PIXEL_8;
    }

    @Override
    public int facteurPixel() {
        return 2;
    }

    @Override
    public Color couleurPanneau() {
        return new Color(0, 0, 0, 200);
    }

    @Override
    public void dessinerFond(Graphics2D g, Scene s) {
        g.setColor(FOND);
        g.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        // quelques étoiles fixes, avec un très léger défilement
        g.setColor(new Color(150, 150, 200));
        double decalage = s.cameraX * 0.1;
        for (int i = 0; i < 46; i++) {
            double x = bruit(i, 1) * 1600 - decalage;
            x = ((x % 1600) + 1600) % 1600 - 400;
            double y = bruit(i, 2) * 420;
            int t = bruit(i, 3) > 0.8 ? 4 : 2;
            g.fillRect((int) Math.round(x / 2) * 2, (int) Math.round(y / 2) * 2, t, t);
        }
    }

    @Override
    protected void dessinerTitreCode(Graphics2D g, String texte, double cx, double cy, double temps) {
        dessinerTextePixelise(g, texte, new Font(Font.MONOSPACED, Font.BOLD, 66),
            new Color(255, 214, 90), new Color(80, 30, 20), cx, cy, 3);
    }
}
