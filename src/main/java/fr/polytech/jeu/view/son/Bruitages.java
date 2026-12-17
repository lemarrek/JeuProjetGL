package fr.polytech.jeu.view.son;

import static fr.polytech.jeu.view.son.Synthe.FE;

import java.util.function.DoubleUnaryOperator;

import fr.polytech.jeu.model.Ere;

/**
 * Les bruitages, synthétisés selon l'ère : bips de haut-parleur de PC,
 * puis puce 8-bit (et 16-bit avec écho), puis synthés doux, puis cloches
 * réverbérées du rêve. Une même « recette » par bruitage, jouée avec le
 * timbre de l'ère.
 */
final class Bruitages {

    /** Familles de timbres. */
    enum Famille {
        BIP, PUCE, DOUX, REVE;

        static Famille de(Ere ere) {
            return switch (ere) {
                case TERMINAL, FORMES -> BIP;
                case PIXEL_8, PIXEL_16 -> PUCE;
                case PRERENDU, CARTOON -> DOUX;
                case REVE -> REVE;
            };
        }
    }

    private Bruitages() {
    }

    static float[] creer(Son son, Ere ere) {
        Famille f = Famille.de(ere);
        float[] s = switch (son) {
            case SAUT -> glisse(f, 280, 680, 0.14);
            case ATTERRISSAGE -> melange(Synthe.bruit(0.09, 0.025, 0.12, 11), basse(90, 0.08));
            case FRAGMENT -> notes(f, ere, new double[] {88, 95}, 0.07, 0.14);
            case PORTE_OUVERTE -> notes(f, ere, new double[] {72, 76, 79, 84}, 0.08, 0.24);
            case PORTE_SCELLEE, COUCHE_REFUSEE -> refus(f);
            case DEGAT -> melange(glisse(f, 620, 150, 0.26), attenuer(Synthe.bruit(0.15, 0.05, 0.5, 23), 0.6));
            case MORT -> melange(notes(f, ere, new double[] {72, 67, 63, 60}, 0.13, 0.24), glisse(f, 300, 70, 0.6));
            case ENNEMI_ECRASE -> melange(glisse(f, 950, 210, 0.11), Synthe.bruit(0.07, 0.02, 0.6, 37));
            case CHECKPOINT -> notes(f, ere, new double[] {79, 86}, 0.1, 0.4);
            case DIALOGUE -> notes(f, ere, new double[] {81}, 0, 0.06);
            case CAPACITE -> notes(f, ere, new double[] {72, 76, 79, 84, 88, 91, 96}, 0.05, 0.14);
            case COUCHE -> ere == Ere.PIXEL_8 || f != Famille.REVE
                ? melange(glisse(Famille.PUCE, 180, 1300, 0.22), notes(Famille.PUCE, Ere.PIXEL_8, new double[] {84, 91}, 0.05, 0.08))
                : chatoiement(new double[] {84, 88, 91, 96}, 0.04, 0.4);
            case COUCHE_EN_ATTENTE -> attenuer(notes(f, ere, new double[] {64}, 0, 0.05), 0.6);
            case MARCHE -> glisse(f, 660, 990, 0.07);
            case POMME -> notes(f, ere, new double[] {84, 96}, 0.05, 0.1);
            case CROQUE -> melange(croc(), decaler(notes(f, ere, new double[] {76, 83, 88}, 0.06, 0.16), 0.05));
            case REFUS -> attenuer(refus(f), 0.7);
            case MENU_DEPLACER -> notes(f, ere, new double[] {91}, 0, 0.03);
            case MENU_VALIDER -> notes(f, ere, new double[] {84, 91}, 0.06, 0.14);
            case TRANSITION -> transition(f);
            case REVEIL -> reveil();
        };
        if (f == Famille.REVE && son != Son.MENU_DEPLACER) {
            s = Synthe.allonger(s, 0.35);
            Synthe.reverb(s, 1.4, 0.35, false);
        } else if (ere == Ere.PIXEL_16) {
            s = Synthe.allonger(s, 0.25);
            Synthe.echo(s, 0.09, 0.35, 2, false);
        }
        return Synthe.niveler(Synthe.adoucirBords(s), 0.22, 0.9);
    }

    // ------------------------------------------------------------------

    private static DoubleUnaryOperator onde(Famille f) {
        return switch (f) {
            case BIP -> p -> Synthe.carre(p, 0.5);
            case PUCE -> p -> Synthe.carre(p, 0.25);
            case DOUX -> p -> Synthe.sinus(p) + 0.25 * Synthe.sinus(2 * p);
            case REVE -> Synthe::sinus;
        };
    }

    private static float[] glisse(Famille f, double f0, double f1, double duree) {
        boolean doux = f == Famille.DOUX || f == Famille.REVE;
        return Synthe.balayage(onde(f), f0, f1, duree, doux ? 0.01 : 0.002, doux ? duree * 0.6 : 0.02);
    }

    private static Synthe.Instrument meneur(Famille f, Ere ere) {
        return switch (f) {
            case BIP -> Synthe.beeper(0.85);
            case PUCE -> Synthe.pulse(0.25, 0.002, 0.05, 0.6, 0.03);
            case DOUX -> ere == Ere.CARTOON ? Synthe.marimba() : Synthe.cloche(3.5, 2.0, 0.35);
            case REVE -> Synthe.cloche(2.0, 1.2, 0.8);
        };
    }

    private static float[] notes(Famille f, Ere ere, double[] midis, double pas, double dureeNote) {
        Synthe.Instrument inst = meneur(f, ere);
        float[][] parties = new float[midis.length][];
        int longueur = 0;
        for (int i = 0; i < midis.length; i++) {
            parties[i] = inst.note(Synthe.frequence(midis[i]), dureeNote);
            longueur = Math.max(longueur, (int) (i * pas * FE) + parties[i].length);
        }
        float[] b = new float[Math.max(1, longueur)];
        for (int i = 0; i < midis.length; i++) {
            Synthe.ajouter(b, parties[i], (int) (i * pas * FE), 1, false);
        }
        return b;
    }

    private static float[] refus(Famille f) {
        if (f == Famille.BIP || f == Famille.PUCE) {
            float[] b = Synthe.vide(0.22);
            Synthe.ajouter(b, Synthe.beeper(1).note(110, 0.08), 0, 1, false);
            Synthe.ajouter(b, Synthe.beeper(1).note(110, 0.08), (int) (0.12 * FE), 1, false);
            return b;
        }
        return Synthe.balayage(onde(f), 160, 105, 0.18, 0.005, 0.12);
    }

    private static float[] basse(double frequence, double duree) {
        return Synthe.balayage(Synthe::sinus, frequence, frequence * 0.7, duree, 0.002, duree * 0.8);
    }

    private static float[] croc() {
        float[] b = Synthe.bruit(0.06, 0.018, 1, 53);
        for (int i = b.length - 1; i > 0; i--) {
            b[i] = b[i] - 0.7f * b[i - 1];
        }
        return b;
    }

    private static float[] chatoiement(double[] midis, double pas, double dureeNote) {
        float[] cloches = notes(Famille.REVE, Ere.REVE, midis, pas, dureeNote);
        float[] souffle = Synthe.bruit(0.5, 0.18, 0.05, 71);
        return melange(cloches, attenuer(souffle, 0.8));
    }

    private static float[] transition(Famille f) {
        return switch (f) {
            case BIP -> glisse(f, 200, 900, 0.35);
            case PUCE -> {
                float[] b = Synthe.vide(0.6);
                double phase = 0;
                for (int i = 0; i < b.length; i++) {
                    double t = i / (double) FE;
                    double fr = 120 * Math.pow(15, t / 0.6) * (1 + 0.04 * Synthe.sinus(18 * t));
                    phase += fr / FE;
                    b[i] = (float) (Synthe.carre(phase, 0.25) * Math.min(1, (0.6 - t) / 0.1) * 0.45);
                }
                yield b;
            }
            case DOUX -> {
                float[] souffle = Synthe.bruit(0.9, 0.5, 0.04, 89);
                for (int i = 0; i < souffle.length; i++) {
                    double t = i / (double) FE;
                    souffle[i] *= (float) Math.sin(Math.PI * Math.min(1, t / 0.9));
                }
                yield melange(attenuer(souffle, 1.4), decaler(notes(f, Ere.PRERENDU, new double[] {79, 84}, 0.12, 0.3), 0.3));
            }
            case REVE -> melange(chatoiement(new double[] {72, 76, 79, 84, 88, 91, 96, 100}, 0.09, 0.6),
                attenuer(Synthe.nappe().note(Synthe.frequence(60), 1.0), 0.8));
        };
    }

    private static float[] reveil() {
        float[] b = Synthe.vide(3.2);
        for (double midi : new double[] {60, 64, 67, 72}) {
            Synthe.ajouter(b, Synthe.nappe().note(Synthe.frequence(midi), 1.8), 0, 0.7, false);
        }
        Synthe.ajouter(b, notes(Famille.REVE, Ere.REVE, new double[] {84, 88, 91, 96}, 0.15, 1.0), (int) (0.2 * FE), 0.8, false);
        return b;
    }

    // ------------------------------------------------------------------

    private static float[] melange(float[] a, float[] b) {
        float[] r = new float[Math.max(a.length, b.length)];
        Synthe.ajouter(r, a, 0, 1, false);
        Synthe.ajouter(r, b, 0, 1, false);
        return r;
    }

    private static float[] attenuer(float[] b, double gain) {
        for (int i = 0; i < b.length; i++) {
            b[i] *= (float) gain;
        }
        return b;
    }

    private static float[] decaler(float[] b, double secondes) {
        float[] r = Synthe.vide(b.length / (double) FE + secondes);
        Synthe.ajouter(r, b, (int) (secondes * FE), 1, false);
        return r;
    }
}
