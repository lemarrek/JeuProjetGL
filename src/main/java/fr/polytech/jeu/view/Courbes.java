package fr.polytech.jeu.view;

/** Courbes d'accélération (easing) pour les animations, t entre 0 et 1. */
public final class Courbes {
    private Courbes() {
    }

    public static double borner(double t) {
        return Math.max(0, Math.min(1, t));
    }

    public static double entree(double t) {
        t = borner(t);
        return t * t * t;
    }

    public static double sortie(double t) {
        t = borner(t);
        double u = 1 - t;
        return 1 - u * u * u;
    }

    public static double entreeSortie(double t) {
        t = borner(t);
        return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    }

    /** Rapproche {@code valeur} de {@code cible} avec un amorti exponentiel (tau en secondes). */
    public static double amortir(double valeur, double cible, double tau, double dt) {
        return valeur + (cible - valeur) * (1 - Math.exp(-dt / tau));
    }
}
