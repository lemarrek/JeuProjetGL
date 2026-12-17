package fr.polytech.jeu.model;

/** Éléments fixes de la carte, identifiés par leur symbole dans les fichiers de niveau. */
public enum TypeDecor {
    FEUILLE('F', false, true, false, null),
    ARBRE('T', false, false, false, null),
    NUAGE('N', false, true, false, null),
    ROCHER('R', true, false, false, null),
    MUR('#', true, false, false, null),
    /** Pics : traversables mais dangereux (−1 PV). */
    PICS('^', false, false, true, null),
    /** Bloc qui n'existe que dans la couche A du rêve. */
    BLOC_A('a', true, false, false, Couche.A),
    /** Bloc qui n'existe que dans la couche B du rêve. */
    BLOC_B('b', true, false, false, Couche.B);

    private final char symbole;
    private final boolean bloquant;
    /** Plateforme "de rêve" : on peut se tenir dessus avec la marche des rêves. */
    private final boolean plateforme;
    private final boolean dangereux;
    /** Couche du rêve à laquelle appartient le bloc, ou null s'il existe toujours. */
    private final Couche couche;

    TypeDecor(char symbole, boolean bloquant, boolean plateforme, boolean dangereux, Couche couche) {
        this.symbole = symbole;
        this.bloquant = bloquant;
        this.plateforme = plateforme;
        this.dangereux = dangereux;
        this.couche = couche;
    }

    public boolean estPlateforme() {
        return plateforme;
    }

    public char getSymbole() {
        return symbole;
    }

    /** Bloquant en dehors de toute notion de couche (les blocs de couche renvoient vrai). */
    public boolean estBloquant() {
        return bloquant;
    }

    public boolean estDangereux() {
        return dangereux;
    }

    public Couche getCouche() {
        return couche;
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
