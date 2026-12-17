package fr.polytech.jeu.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.IntStream;

/**
 * Chaque niveau de la campagne doit pouvoir être terminé sans prendre de
 * dégât. Le solveur trouve une solution, puis on la rejoue sur un modèle
 * neuf pour s'assurer qu'elle mène bien à la porte.
 */
class NiveauxFaisablesTest {

    private static final int LIMITE_ETATS = 4_000_000;

    static IntStream niveaux() {
        return IntStream.range(0, Campagne.NIVEAUX.size());
    }

    @ParameterizedTest(name = "niveau {0} faisable")
    @MethodSource("niveaux")
    void leNiveauPeutEtreTermine(int index) {
        Model explorateur = new Model();
        explorateur.lancerNiveau(index);
        long debut = System.nanoTime();
        SolveurNiveau.Resultat resultat = SolveurNiveau.resoudre(explorateur, LIMITE_ETATS);
        System.out.printf("Niveau %d (%s) : %s en %d tics, %d états explorés, %d ms%n",
            index + 1, Campagne.NIVEAUX.get(index).getNom(),
            resultat.estTrouve() ? "solution" : "AUCUNE solution",
            resultat.estTrouve() ? resultat.solution().size() : 0,
            resultat.etatsExplores(), (System.nanoTime() - debut) / 1_000_000);
        assertTrue(resultat.estTrouve(), "Aucun chemin sans dégât jusqu'à la porte du niveau " + (index + 1));

        Model rejeu = new Model();
        rejeu.lancerNiveau(index);
        for (SolveurNiveau.Commande c : resultat.solution()) {
            c.appliquer(rejeu);
        }
        assertTrue(rejeu.estNiveauTermine(), "La solution trouvée ne mène pas à la porte au rejeu");

        // même solution, jouée comme avec le clavier : un appui sur une flèche fait un pas immédiat,
        // puis viennent les autres touches, puis le tic
        Model clavier = new Model();
        clavier.lancerNiveau(index);
        Direction tenue = null;
        for (SolveurNiveau.Commande c : resultat.solution()) {
            if (c.intention() != tenue) {
                if (c.intention() != null) {
                    clavier.deplacerJoueur(c.intention());
                }
                tenue = c.intention();
                clavier.definirIntention(tenue);
            }
            if (c.parler()) {
                clavier.interagir();
            }
            if (c.marche()) {
                clavier.basculerCapacite();
            }
            if (c.couche()) {
                clavier.basculerCouche();
            }
            if (c.saut()) {
                clavier.sauter();
            }
            clavier.tic();
        }
        assertTrue(clavier.estNiveauTermine(), "La solution jouée au clavier ne mène pas à la porte");
    }
}
