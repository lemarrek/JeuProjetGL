package fr.polytech.jeu.model;

/**
 * Ce que dit le Guide dans un niveau, et la capacité qu'il transmet
 * (null s'il ne fait que donner un conseil).
 */
public record RepliquesGuide(String nom, String message, String messageApresDon, Capacite don) {

    /** Le Guide du niveau 3 : il transmet la marche des rêves. */
    public static final RepliquesGuide PAR_DEFAUT = new RepliquesGuide("Guide",
        "Bienvenue dans le rêve ! Je te confie la marche des rêves : appuie sur A pour marcher sur les branches et les nuages.",
        "La porte est tout là-haut, au-dessus des nuages... Active ta capacité avec A !",
        Capacite.MARCHE_DES_REVES);
}
