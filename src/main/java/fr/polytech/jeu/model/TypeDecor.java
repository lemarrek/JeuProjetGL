package fr.polytech.jeu.model;

public enum TypeDecor {
    FEUILLE('F', false, true),
    ARBRE('T', false, false),
    NUAGE('N', false, true),
    ROCHER('R', true, false),
    MUR('#', true, false);

    private final char symbole;
    private final boolean bloquant;
    /** Plateforme "de rêve" : on peut se tenir dessus avec la marche des rêves. */
    private final boolean plateforme;

    TypeDecor(char symbole, boolean bloquant, boolean plateforme) {
        this.symbole = symbole;
        this.bloquant = bloquant;
        this.plateforme = plateforme;
    }

    public boolean estPlateforme() {
        return plateforme;
    }

    public char getSymbole() {
        return symbole;
    }

    public boolean estBloquant() {
        return bloquant;
    }

    public static TypeDecor depuisSymbole(char c) {
        for (TypeDecor t : values()) {
            if (t.symbole == c) {
                return t;
            }
        }
        return null;
    }
}
