package fr.polytech.jeu.model;

/**
 * Machine d'états de l'application :
 * MENU → EN_JEU ⇄ PAUSE, EN_JEU → TRANSITION → EN_JEU … → FIN → MENU.
 */
public enum EtatPartie {
    MENU,
    EN_JEU,
    PAUSE,
    /** Porte franchie : le jeu est figé le temps que la vue joue la transition. */
    TRANSITION,
    FIN
}
