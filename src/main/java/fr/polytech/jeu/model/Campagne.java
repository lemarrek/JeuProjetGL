package fr.polytech.jeu.model;

import static fr.polytech.jeu.model.Capacite.MARCHE_DES_REVES;
import static fr.polytech.jeu.model.Capacite.SAUT;

import java.util.List;

/**
 * Les niveaux du jeu, dans l'ordre. Chaque niveau fait évoluer le rendu (son
 * ère) et apporte une seule nouveauté de gameplay.
 */
public final class Campagne {

    private Campagne() {
    }

    public static final List<DefinitionNiveau> NIVEAUX = List.of(
        new DefinitionNiveau("Le terminal", Ere.TERMINAL, "/maps/map1.txt",
            "← → ou Q D pour avancer jusqu'à la porte P"),
        new DefinitionNiveau("Les formes", Ere.FORMES, "/maps/map2.txt",
            "ESPACE pour sauter : évite les pics, les pommes rendent un cœur", SAUT),
        new DefinitionNiveau("Le premier rêve", Ere.PIXEL_8, "/maps/map3.txt",
            "Approche-toi du Guide et appuie sur E pour lui parler", SAUT)
            .avecGuide(new RepliquesGuide("Guide",
                RepliquesGuide.PAR_DEFAUT.message(),
                "La porte est tout là-haut, au-dessus des nuages. Gare aux pics en bas : la lanterne retiendra ta position.",
                Capacite.MARCHE_DES_REVES)),
        new DefinitionNiveau("Les fragments", Ere.PIXEL_16, "/maps/map4.txt",
            "Ramasse les 3 fragments pour desceller la porte", SAUT, MARCHE_DES_REVES)
            .avecGuide(new RepliquesGuide("Guide",
                "Ce rêve devient plus net... mais la porte est scellée. Trouve les 3 fragments !",
                "Un fragment se cache sur les rochers, un dans les nuages, un au fond du ravin, derrière des pics.",
                null)),
        new DefinitionNiveau("Les profondeurs", Ere.PRERENDU, "/maps/map5.txt",
            "Descends prudemment : les lanternes retiennent ta position", SAUT, MARCHE_DES_REVES)
            .avecGuide(new RepliquesGuide("Guide",
                "Ici, le rêve descend très profond. Allume chaque lanterne en passant : elle retient ta position.",
                "Si tu tombes sur des pics, tu repartiras de la dernière lanterne allumée. Une pomme ne se mange que si tu es blessé.",
                null)),
        new DefinitionNiveau("Les cauchemars", Ere.CARTOON, "/maps/map6.txt",
            "Saute sur les cauchemars pour les dissiper", SAUT, MARCHE_DES_REVES)
            .avecGuide(new RepliquesGuide("Guide",
                "Des cauchemars rôdent. Ne les touche pas de côté : retombe-leur dessus !",
                "Les nuages mobiles te portent au-dessus des pics. Attends le bon moment.",
                null)),
        new DefinitionNiveau("Le rêve lucide", Ere.REVE, "/maps/map7.txt",
            "Parle au Guide, puis TAB pour changer de couche du rêve", SAUT, MARCHE_DES_REVES)
            .avecGuide(new RepliquesGuide("Guide",
                "Tu es presque réveillé. Ce rêve a deux couches : appuie sur TAB pour passer de l'une à l'autre.",
                "Les blocs pâles appartiennent à l'autre couche. TAB pour basculer, même en plein saut : si le sol disparaît, tu as un court instant pour sauter.",
                Capacite.BASCULE_COUCHE))
    );
}
