package fr.polytech.jeu.model;

/**
 * Morceau de nuage qui se déplace horizontalement. Les nuages mobiles côte à
 * côte sur la carte forment un seul groupe qui bouge d'un bloc. On peut
 * toujours se tenir dessus (pas besoin de la marche des rêves), et ils
 * emportent le joueur avec eux.
 */
public class NuageMobile extends Element {

    public NuageMobile(int x, int y) {
        super(x, y);
    }

    @Override
    public boolean estBloquant() {
        return false;
    }

    @Override
    public String toString() {
        return "=";
    }
}
