package fr.polytech.jeu.view.son;

/**
 * Les bruitages du jeu. Chacun peut être remplacé par un fichier
 * {@code /assets/sons/<dossier de l'ère>/<fichier>.wav}.
 */
public enum Son {
    SAUT(0.45f),
    ATTERRISSAGE(0.35f),
    FRAGMENT(0.55f),
    PORTE_OUVERTE(0.55f),
    PORTE_SCELLEE(0.45f),
    DEGAT(0.6f),
    MORT(0.6f),
    ENNEMI_ECRASE(0.55f),
    CHECKPOINT(0.5f),
    DIALOGUE(0.35f),
    CAPACITE(0.55f),
    COUCHE(0.5f),
    COUCHE_EN_ATTENTE(0.3f),
    COUCHE_REFUSEE(0.4f),
    MARCHE(0.35f),
    /** Une pomme rejoint la réserve. */
    POMME(0.5f),
    /** On mange une pomme (touche G). */
    CROQUE(0.6f),
    /** Action impossible (pas de pomme, vie déjà pleine...). */
    REFUS(0.35f),
    MENU_DEPLACER(0.25f),
    MENU_VALIDER(0.4f),
    TRANSITION(0.5f),
    REVEIL(0.6f);

    private final float volume;

    Son(float volume) {
        this.volume = volume;
    }

    public float volume() {
        return volume;
    }

    /** Nom du fichier de remplacement, par exemple « porte_ouverte ». */
    public String fichier() {
        return name().toLowerCase();
    }
}
