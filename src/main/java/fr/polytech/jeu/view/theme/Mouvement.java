package fr.polytech.jeu.view.theme;

/** Comment les personnages passent d'une case à l'autre à l'écran. */
public enum Mouvement {
    /** Case par case, sans intermédiaire (rétro). */
    SACCADE,
    /** Glissement à vitesse constante entre les cases. */
    GLISSE,
    /** Glissement amorti (accélère puis ralentit), le plus fluide. */
    AMORTI
}
