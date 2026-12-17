package fr.polytech.jeu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SauvegardeTest {

    @TempDir
    Path dossier;

    @Test
    void uneNouvelleSauvegardeCommenceAuPremierNiveau() {
        Sauvegarde s = new Sauvegarde(dossier.resolve("sauvegarde.properties"));
        assertEquals(0, s.getNiveauMax());
        assertTrue(s.estDebloque(0));
        assertFalse(s.estDebloque(1));
    }

    @Test
    void laProgressionEstConserveeEntreDeuxLancements() {
        Path fichier = dossier.resolve("sous-dossier/sauvegarde.properties");
        Sauvegarde s = new Sauvegarde(fichier);
        s.debloquer(3);
        s.debloquer(1); // un retour en arrière ne fait pas perdre la progression
        assertEquals(3, new Sauvegarde(fichier).getNiveauMax());
    }

    @Test
    void lesPommesSontSauvegardeesAvecLaProgression() {
        Path fichier = dossier.resolve("sauvegarde.properties");
        Sauvegarde s = new Sauvegarde(fichier);
        s.enregistrerProgression(2, 4);
        s.enregistrerProgression(1, 9); // rejouer un ancien niveau ne change rien
        s.enregistrerProgression(2, 1); // au même niveau, on garde la plus grande réserve
        Sauvegarde relue = new Sauvegarde(fichier);
        assertEquals(2, relue.getNiveauMax());
        assertEquals(4, relue.getPommes());
        relue.enregistrerProgression(3, 1);
        assertEquals(1, new Sauvegarde(fichier).getPommes(), "un nouveau niveau atteint reprend la réserve du moment");
    }

    @Test
    void unFichierAbimeNEmpechePasDeJouer() throws IOException {
        Path fichier = dossier.resolve("sauvegarde.properties");
        Files.writeString(fichier, "niveauMax=pas un nombre");
        assertEquals(0, new Sauvegarde(fichier).getNiveauMax());
    }
}
