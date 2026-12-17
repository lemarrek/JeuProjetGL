package fr.polytech.jeu.view.son;

import static fr.polytech.jeu.view.son.Synthe.FE;

import fr.polytech.jeu.model.Ere;

/**
 * La musique du jeu : une seule mélodie (8 mesures, 96 battements par
 * minute, 20 secondes en boucle), arrangée différemment selon l'ère. Toutes
 * les boucles ont la même longueur : au dernier niveau, on peut passer de la
 * version 8-bit à la version « rêve » sans perdre le fil de la musique.
 */
final class Musiques {

    static final double TEMPO = 96;
    static final double NOIRE = 60.0 / TEMPO;
    static final int MESURES = 8;
    static final double DUREE = MESURES * 4 * NOIRE;

    /** {début (en temps), durée (en temps), note MIDI}. */
    private static final double[][] MELODIE = {
        {0, 1, 76}, {1, 0.5, 72}, {1.5, 0.5, 74}, {2, 1, 76}, {3, 1, 69},
        {4, 1, 77}, {5, 0.5, 76}, {5.5, 0.5, 74}, {6, 1.5, 72}, {7.5, 0.5, 69},
        {8, 1, 79}, {9, 1, 76}, {10, 1, 72}, {11, 1, 76},
        {12, 1.5, 74}, {13.5, 0.5, 72}, {14, 2, 71},
        {16, 1, 76}, {17, 1, 81}, {18, 0.5, 79}, {18.5, 0.5, 76}, {19, 1, 72},
        {20, 1, 77}, {21, 1, 81}, {22, 1, 79}, {23, 1, 77},
        {24, 1, 76}, {25, 1, 74}, {26, 1, 71}, {27, 1, 74},
        {28, 1.5, 71}, {29.5, 0.5, 68}, {30, 2, 64},
    };
    /** Une fondamentale de basse par mesure : la mi... la fa do sol la fa sol mi. */
    private static final int[] BASSES = {45, 41, 48, 43, 45, 41, 43, 40};
    private static final int[][] ACCORDS = {
        {57, 60, 64}, {53, 57, 60}, {55, 60, 64}, {55, 59, 62},
        {57, 60, 64}, {53, 57, 60}, {55, 59, 62}, {56, 59, 64},
    };

    private Musiques() {
    }

    /** La boucle de l'ère, ou null pour le silence (niveau 1). */
    static float[] pour(Ere ere) {
        float[] b = Synthe.vide(DUREE);
        switch (ere) {
            case TERMINAL:
                return null;
            case FORMES:
                melodie(b, Synthe.beeper(0.7), 0, 0.5);
                break;
            case PIXEL_8:
                melodie(b, Synthe.pulse(0.25, 0.005, 0.06, 0.65, 0.04), 0, 0.42);
                basseCroches(b, Synthe.triangleBasse(0.02), 0.5);
                charlestons(b, 0.16);
                break;
            case PIXEL_16:
                melodie(b, Synthe.pulseVibrato(), 0, 0.38);
                basseNoires(b, Synthe.basseDouce(), 0.42);
                arpeges(b, Synthe.pulse(0.125, 0.002, 0.03, 0.5, 0.02), 0.25, 0.09, 12, 0.12);
                Synthe.echo(b, NOIRE * 0.75, 0.3, 2, true);
                break;
            case PRERENDU:
                melodie(b, Synthe.cloche(3.5, 2.0, 0.6), 0, 0.42);
                basseBlanches(b, Synthe.sinusDoux(0.02, 0.3), 0.45);
                nappes(b, 0.2);
                Synthe.reverb(b, 1.0, 0.3, true);
                break;
            case CARTOON:
                melodie(b, Synthe.pincee(), 0, 0.5);
                basseNoires(b, Synthe.pincee(), 0.45);
                arpeges(b, Synthe.marimba(), 0.5, 0.25, 12, 0.2);
                batterie(b, 0.35);
                Synthe.reverb(b, 0.6, 0.2, true);
                break;
            case REVE:
                nappes(b, 0.32);
                melodie(b, Synthe.cloche(2.0, 1.2, 1.2), 12, 0.24);
                arpeges(b, Synthe.sinusDoux(0.005, 0.15), 0.5, 0.2, 24, 0.07);
                Synthe.echo(b, NOIRE * 1.5, 0.35, 3, true);
                Synthe.reverb(b, 1.6, 0.4, true);
                break;
        }
        return Synthe.niveler(b, 0.16, 0.9);
    }

    /** Musique de l'écran d'accueil : boîte à musique et nappe très douce. */
    static float[] menu() {
        float[] b = Synthe.vide(DUREE);
        nappes(b, 0.18);
        melodie(b, Synthe.cloche(4.0, 1.5, 0.8), 12, 0.3);
        Synthe.reverb(b, 1.6, 0.4, true);
        return Synthe.niveler(b, 0.13, 0.85);
    }

    // ------------------------------------------------------------------

    private static int position(double temps) {
        return (int) Math.round(temps * NOIRE * FE);
    }

    private static void melodie(float[] b, Synthe.Instrument inst, int transposition, double gain) {
        for (double[] n : MELODIE) {
            float[] note = inst.note(Synthe.frequence(n[2] + transposition), n[1] * NOIRE * 0.95);
            Synthe.ajouter(b, note, position(n[0]), gain, true);
        }
    }

    private static void basseCroches(float[] b, Synthe.Instrument inst, double gain) {
        for (int m = 0; m < MESURES; m++) {
            for (int c = 0; c < 8; c++) {
                int midi = BASSES[m] + (c % 2 == 0 ? 0 : 12);
                Synthe.ajouter(b, inst.note(Synthe.frequence(midi), NOIRE * 0.45), position(m * 4 + c * 0.5), gain, true);
            }
        }
    }

    private static void basseNoires(float[] b, Synthe.Instrument inst, double gain) {
        for (int m = 0; m < MESURES; m++) {
            for (int t = 0; t < 4; t++) {
                int midi = BASSES[m] + (t % 2 == 0 ? 0 : 7);
                Synthe.ajouter(b, inst.note(Synthe.frequence(midi), NOIRE * 0.9), position(m * 4 + t), gain, true);
            }
        }
    }

    private static void basseBlanches(float[] b, Synthe.Instrument inst, double gain) {
        for (int m = 0; m < MESURES; m++) {
            for (int t = 0; t < 4; t += 2) {
                Synthe.ajouter(b, inst.note(Synthe.frequence(BASSES[m]), NOIRE * 1.8), position(m * 4 + t), gain, true);
            }
        }
    }

    private static void nappes(float[] b, double gain) {
        Synthe.Instrument nappe = Synthe.nappe();
        for (int m = 0; m < MESURES; m++) {
            for (int midi : ACCORDS[m]) {
                Synthe.ajouter(b, nappe.note(Synthe.frequence(midi), NOIRE * 3.6), position(m * 4), gain, true);
            }
        }
    }

    /** Arpèges sur les notes de l'accord de chaque mesure. */
    private static void arpeges(float[] b, Synthe.Instrument inst, double pas, double dureeNote, int transposition,
                                double gain) {
        int parMesure = (int) Math.round(4 / pas);
        for (int m = 0; m < MESURES; m++) {
            int[] accord = ACCORDS[m];
            for (int k = 0; k < parMesure; k++) {
                int midi = accord[k % accord.length] + transposition + (k / accord.length % 2) * 12;
                Synthe.ajouter(b, inst.note(Synthe.frequence(midi), dureeNote), position(m * 4 + k * pas), gain, true);
            }
        }
    }

    private static void charlestons(float[] b, double gain) {
        for (int c = 0; c < MESURES * 8; c++) {
            if (c % 2 == 1) {
                Synthe.ajouter(b, Synthe.charleston(c + 1), position(c * 0.5), gain, true);
            }
        }
    }

    private static void batterie(float[] b, double gain) {
        float[] grosse = Synthe.grosseCaisse();
        for (int t = 0; t < MESURES * 4; t++) {
            if (t % 2 == 0) {
                Synthe.ajouter(b, grosse, position(t), gain, true);
            } else {
                Synthe.ajouter(b, Synthe.caisseClaire(t + 7), position(t), gain * 0.5, true);
            }
        }
    }
}
