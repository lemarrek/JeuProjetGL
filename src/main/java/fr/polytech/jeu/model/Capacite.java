package fr.polytech.jeu.model;

/** Ce que le joueur sait faire. Chaque niveau en débloque au plus une nouvelle. */
public enum Capacite {
    SAUT("le saut"),
    /** Se tenir debout sur les branches (feuilles) et les nuages. */
    MARCHE_DES_REVES("la marche des rêves"),
    /** Passer d'une couche du rêve à l'autre (niveau 7). */
    BASCULE_COUCHE("la bascule entre les couches du rêve");

    private final String nom;

    Capacite(String nom) {
        this.nom = nom;
    }

    public String getNom() {
        return nom;
    }
}
