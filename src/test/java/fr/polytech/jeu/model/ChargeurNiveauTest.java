package fr.polytech.jeu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class ChargeurNiveauTest {

    @Test
    void chargeUneCarteValide() {
        Grille g = ChargeurNiveau.depuisLignes(List.of(
            "######",
            "#J  P#",
            "######"));
        assertEquals(6, g.getLargeur());
        assertEquals(3, g.getHauteur());
        assertEquals(1, g.trouver(Joueur.class).size());
        assertEquals(1, g.trouver(Porte.class).size());
        assertTrue(g.estBloquante(0, 0));
        assertTrue(!g.estBloquante(2, 1));
    }

    @Test
    void refuseDesLignesDeLongueursDifferentes() {
        assertThrows(NiveauInvalideException.class, () -> ChargeurNiveau.depuisLignes(List.of(
            "#####",
            "#J P#",
            "####")));
    }

    @Test
    void exigeExactementUnJoueur() {
        assertThrows(NiveauInvalideException.class, () -> ChargeurNiveau.depuisLignes(List.of("#  P#")));
        assertThrows(NiveauInvalideException.class, () -> ChargeurNiveau.depuisLignes(List.of("#JJP#")));
    }

    @Test
    void exigeExactementUnePorte() {
        assertThrows(NiveauInvalideException.class, () -> ChargeurNiveau.depuisLignes(List.of("#J  #")));
        assertThrows(NiveauInvalideException.class, () -> ChargeurNiveau.depuisLignes(List.of("#JPP#")));
    }

    @Test
    void refuseUnCaractereInconnu() {
        NiveauInvalideException e = assertThrows(NiveauInvalideException.class,
            () -> ChargeurNiveau.depuisLignes(List.of("#J?P#")));
        assertTrue(e.getMessage().contains("'?'"));
    }

    @Test
    void reconnaitTousLesNouveauxSymboles() {
        Grille g = ChargeurNiveau.depuisLignes(List.of("J*^CM=abP"));
        assertEquals(1, g.trouver(Fragment.class).size());
        assertEquals(1, g.trouver(Checkpoint.class).size());
        assertEquals(1, g.trouver(Cauchemar.class).size());
        assertEquals(1, g.trouver(NuageMobile.class).size());
        assertTrue(g.getCase(2, 0).estDangereuse());
        assertEquals(TypeDecor.BLOC_A, g.getCase(6, 0).getTypeDecor());
        assertEquals(TypeDecor.BLOC_B, g.getCase(7, 0).getTypeDecor());
    }

    @Test
    void lesBlocsDeCoucheDependentDeLaCoucheActive() {
        Grille g = ChargeurNiveau.depuisLignes(List.of("JabP"));
        assertTrue(g.estBloquante(1, 0));
        assertTrue(!g.estBloquante(2, 0));
        g.setCoucheActive(Couche.B);
        assertTrue(!g.estBloquante(1, 0));
        assertTrue(g.estBloquante(2, 0));
        assertTrue(!g.estBloquanteStatique(1, 0) && !g.estBloquanteStatique(2, 0));
    }

    @Test
    void chaqueCarteDeLaCampagneSeCharge() {
        for (DefinitionNiveau d : Campagne.NIVEAUX) {
            Grille g = d.creerGrille();
            assertTrue(g.getLargeur() > 0, d.getNom());
        }
    }
}
