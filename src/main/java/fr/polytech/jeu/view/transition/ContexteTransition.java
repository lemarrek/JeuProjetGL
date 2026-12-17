package fr.polytech.jeu.view.transition;

import java.awt.geom.Point2D;

/**
 * Taille de l'image et points d'intérêt (en pixels du panneau) : le joueur
 * avant et après, et la porte franchie. Le titre est celui du nouveau niveau.
 */
public record ContexteTransition(int largeur, int hauteur, Point2D joueurAvant, Point2D joueurApres,
                                 Point2D porte, String titre) {
}
