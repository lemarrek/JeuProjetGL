package fr.polytech.jeu.view.son;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.polytech.jeu.model.DefinitionNiveau;
import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.model.Evenement;
import fr.polytech.jeu.model.Model;

/** Le son se teste sans carte son : on vérifie la synthèse et le mixage, échantillon par échantillon. */
class SonsTest {

    private static void verifierSignal(float[] s, String nom) {
        assertNotNull(s, nom);
        assertTrue(s.length > 100, nom + " trop court");
        double max = 0;
        for (float v : s) {
            assertTrue(Float.isFinite(v), nom + " contient une valeur invalide");
            max = Math.max(max, Math.abs(v));
        }
        assertTrue(max <= 1.0, nom + " sature (pic " + max + ")");
        assertTrue(max > 0.01, nom + " est muet");
    }

    @Test
    void chaqueBruitageExisteDansChaqueEre() {
        for (Ere ere : Ere.values()) {
            for (Son son : Son.values()) {
                verifierSignal(Bruitages.creer(son, ere), son + " en " + ere);
            }
        }
    }

    @Test
    void lesMusiquesOntToutesLaMemeLongueur() {
        assertNull(Musiques.pour(Ere.TERMINAL), "le terminal est silencieux");
        Set<Integer> longueurs = new HashSet<>();
        for (Ere ere : Ere.values()) {
            float[] m = Musiques.pour(ere);
            if (m != null) {
                verifierSignal(m, "musique " + ere);
                longueurs.add(m.length);
            }
        }
        assertEquals(1, longueurs.size(), "même longueur : on peut changer d'arrangement sans perdre le fil");
        verifierSignal(Musiques.menu(), "musique du menu");
    }

    /** Fausse sortie audio. */
    private static MoteurAudio moteurDeTest() {
        return new MoteurAudio(new MoteurAudio.Sortie() {
            @Override
            public void ecrire(byte[] donnees, int longueur) {
            }

            @Override
            public void fermer() {
            }
        });
    }

    @Test
    void leMixeurAdditionneLesBruitages() {
        MoteurAudio moteur = moteurDeTest();
        float[] son = new float[1000];
        java.util.Arrays.fill(son, 0.2f);
        moteur.jouer(son, 1f);
        moteur.jouer(son, 0.5f);
        float[] bloc = new float[MoteurAudio.BLOC];
        moteur.remplir(bloc);
        assertEquals(0.3f, bloc[100], 0.01f);
        moteur.remplir(bloc);
        moteur.remplir(bloc);
        assertEquals(0f, bloc[MoteurAudio.BLOC - 1], 1e-6f, "le bruitage est terminé");
    }

    @Test
    void laMusiqueChangeDArrangementSansPerdreLaPosition() {
        MoteurAudio moteur = moteurDeTest();
        float[] a = new float[44100];
        float[] b = new float[44100];
        for (int i = 0; i < a.length; i++) {
            a[i] = (i % 100) / 100f;
            b[i] = -(i % 100) / 100f;
        }
        moteur.musique(a, false, 0);
        float[] bloc = new float[MoteurAudio.BLOC];
        for (int k = 0; k < 10; k++) {
            moteur.remplir(bloc);
        }
        moteur.musique(b, true, 0);
        moteur.remplir(bloc);
        // juste après le changement, on lit b à la même position que a : 10 blocs plus loin
        float attendu = -((10 * MoteurAudio.BLOC) % 100) / 100f * MoteurAudio.VOLUME_MUSIQUE;
        assertEquals(attendu, bloc[0], 0.02f);
    }

    @Test
    void couperLeSonRameneLeVolumeAZero() {
        MoteurAudio moteur = moteurDeTest();
        float[] son = new float[44100];
        java.util.Arrays.fill(son, 0.5f);
        moteur.jouer(son, 1f);
        moteur.setMuet(true);
        float[] bloc = new float[MoteurAudio.BLOC];
        for (int k = 0; k < 20; k++) {
            moteur.remplir(bloc);
        }
        assertEquals(0f, bloc[MoteurAudio.BLOC - 1], 0.001f);
    }

    @Test
    void leReechantillonnageGardeLaDuree() {
        float[] source = new float[22050];
        assertEquals(44100, LecteurWav.reechantillonner(source, 22050, 44100).length);
        assertEquals(source, LecteurWav.reechantillonner(source, 44100, 44100));
    }

    @Test
    void sansCarteSonToutMarcheEnSilence() {
        Sons sons = new Sons(null);
        Model m = new Model(List.of(DefinitionNiveau.depuisLignes("t", Ere.REVE, List.of("#J P#"))));
        for (Evenement e : Evenement.values()) {
            sons.surEvenement(e, m, Ere.REVE);
        }
        sons.jouer(Son.SAUT, Ere.PIXEL_8);
        assertTrue(!sons.estActif());
    }
}
