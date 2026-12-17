package fr.polytech.jeu.view;

import java.awt.Point;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;

/**
 * L'écran « logique » du jeu : 800×600, soit 20×15 cases de 40 px. Tout est
 * dessiné dans ce repère, puis mis à l'échelle de la fenêtre (avec des bandes
 * noires si les proportions diffèrent).
 */
public final class Ecran {
    public static final int LARGEUR = 800;
    public static final int HAUTEUR = 600;
    public static final int TAILLE_CASE = 40;

    private Ecran() {
    }

    public static double echelle(int largeur, int hauteur) {
        if (largeur <= 0 || hauteur <= 0) {
            return 1;
        }
        return Math.min(largeur / (double) LARGEUR, hauteur / (double) HAUTEUR);
    }

    /** Passage du repère logique au repère d'un panneau de la taille donnée. */
    public static AffineTransform transformation(int largeur, int hauteur) {
        double s = echelle(largeur, hauteur);
        AffineTransform t = new AffineTransform();
        t.translate(Math.floor((largeur - LARGEUR * s) / 2), Math.floor((hauteur - HAUTEUR * s) / 2));
        t.scale(s, s);
        return t;
    }

    /** Position logique d'un point du panneau (pour la souris). */
    public static Point2D versLogique(Point p, int largeur, int hauteur) {
        try {
            return transformation(largeur, hauteur).inverseTransform(p, null);
        } catch (NoninvertibleTransformException e) {
            return new Point2D.Double(p.x, p.y);
        }
    }
}
