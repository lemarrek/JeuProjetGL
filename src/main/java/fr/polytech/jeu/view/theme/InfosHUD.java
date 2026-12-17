package fr.polytech.jeu.view.theme;

import fr.polytech.jeu.model.Couche;

/** Tout ce que l'interface en jeu (HUD) doit afficher. */
public record InfosHUD(
    int numero,
    String nomNiveau,
    int pointsDeVie,
    int pointsDeVieMax,
    boolean coeurs,
    int pommes,
    int fragmentsRamasses,
    int fragmentsTotal,
    boolean marche,
    boolean marcheActive,
    boolean bascule,
    Couche couche,
    String message,
    boolean invitationParler,
    String astuce,
    double opaciteAstuce) {
}
