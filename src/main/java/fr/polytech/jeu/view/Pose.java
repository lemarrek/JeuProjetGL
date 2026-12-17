package fr.polytech.jeu.view;

/**
 * Comment dessiner le joueur à un instant donné.
 * @param phase temps d'animation en secondes
 * @param etirement 1 = normal, plus grand = étiré (saut), plus petit = écrasé (atterrissage)
 */
public record Pose(Etat etat, boolean versGauche, double phase, double etirement) {

    public enum Etat { REPOS, MARCHE, SAUT, CHUTE }

    public static final Pose REPOS = new Pose(Etat.REPOS, false, 0, 1);
}
