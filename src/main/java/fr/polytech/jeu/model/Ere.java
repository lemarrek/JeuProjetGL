package fr.polytech.jeu.model;

/**
 * Les « époques » graphiques que traverse le joueur, de la plus rudimentaire
 * à la plus riche. Le modèle ne fait que les nommer : c'est la vue qui décide
 * comment dessiner chaque ère.
 */
public enum Ere {
    TERMINAL("Terminal"),
    FORMES("Formes"),
    PIXEL_8("8-bit"),
    PIXEL_16("16-bit"),
    PRERENDU("32-bit"),
    CARTOON("HD"),
    REVE("Rêve lucide");

    private final String nom;

    Ere(String nom) {
        this.nom = nom;
    }

    public String getNom() {
        return nom;
    }
}
