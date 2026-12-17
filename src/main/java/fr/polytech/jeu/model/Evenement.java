package fr.polytech.jeu.model;

/** Ce qui vient de se passer dans le modèle, transmis aux observateurs. */
public enum Evenement {
    /** Changement d'état de la partie (menu, jeu, pause, transition, fin). */
    ETAT_PARTIE,
    /** Un niveau vient d'être (re)chargé. */
    NIVEAU_CHARGE,
    /** Le joueur a franchi la porte. */
    NIVEAU_TERMINE,
    TIC,
    SAUT,
    ATTERRISSAGE,
    DIALOGUE,
    /** Le joueur a reçu une capacité. */
    CAPACITE,
    /** Marche des rêves activée ou désactivée. */
    MARCHE_DES_REVES,
    COUCHE,
    /** Bascule demandée mais impossible pour l'instant (joueur dans un bloc) : elle est retenue quelques tics. */
    COUCHE_EN_ATTENTE,
    /** Bascule de couche abandonnée : le joueur est resté coincé dans un bloc. */
    COUCHE_REFUSEE,
    FRAGMENT,
    /** Une pomme rejoint la réserve du joueur. */
    POMME_RAMASSEE,
    /** Le joueur a mangé une pomme et regagné un cœur. */
    SOIN,
    /** Impossible de manger : pas de pomme, ou déjà tous ses cœurs. */
    POMME_REFUSEE,
    PORTE_OUVERTE,
    PORTE_SCELLEE,
    CHECKPOINT,
    DEGAT,
    /** Plus de points de vie : le niveau recommence. */
    MORT,
    ENNEMI_ECRASE
}
