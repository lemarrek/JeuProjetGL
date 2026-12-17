package fr.polytech.jeu.view;

import java.awt.geom.Point2D;
import java.util.IdentityHashMap;
import java.util.Map;

import fr.polytech.jeu.model.Couche;
import fr.polytech.jeu.model.Element;
import fr.polytech.jeu.model.Grille;

/**
 * Ce qu'il faut pour dessiner une image du monde : la grille, les positions
 * affichées (interpolées) de ce qui bouge, la caméra et l'horloge des
 * animations. Construite par le panneau de jeu, par le teaser de l'accueil
 * ou pour les miniatures de niveaux.
 */
public final class Scene {
    public Grille grille;
    /** Position affichée du joueur, en cases (peut être entre deux cases). */
    public double joueurX;
    public double joueurY;
    public boolean joueurVisible = true;
    public Pose pose = Pose.REPOS;
    /** Positions affichées des cauchemars et nuages mobiles, en cases. Absente = position logique. */
    public final Map<Element, Point2D.Double> positions = new IdentityHashMap<>();
    public boolean porteOuverte = true;
    public boolean marcheActive;
    public Couche couche = Couche.A;
    /** Coin haut-gauche de la caméra, en pixels du monde. */
    public double cameraX;
    public double cameraY;
    /** Horloge des animations, en secondes. */
    public double temps;
    /** Particules à dessiner par-dessus le monde (null = aucune). */
    public Particules particules;

    public double x(Element e) {
        Point2D.Double p = positions.get(e);
        return p != null ? p.x : e.getX();
    }

    public double y(Element e) {
        Point2D.Double p = positions.get(e);
        return p != null ? p.y : e.getY();
    }

    /** Caméra centrée sur une case, sans montrer l'extérieur de la carte. */
    public static double cameraCentree(double caseCentre, int tailleEcran, int nbCases) {
        double tailleCarte = nbCases * (double) Ecran.TAILLE_CASE;
        if (tailleCarte <= tailleEcran) {
            return -(tailleEcran - tailleCarte) / 2;
        }
        double decalage = caseCentre * Ecran.TAILLE_CASE + Ecran.TAILLE_CASE / 2.0 - tailleEcran / 2.0;
        return Math.max(0, Math.min(decalage, tailleCarte - tailleEcran));
    }
}
