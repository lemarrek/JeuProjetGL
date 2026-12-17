package fr.polytech.jeu.view.son;

/**
 * Petit synthétiseur : formes d'onde, enveloppes, instruments et effets.
 * Tout est calculé en float, mono, à 44 100 échantillons par seconde.
 */
final class Synthe {

    static final int FE = 44100;

    private static final int TABLE = 4096;
    private static final float[] SINUS = new float[TABLE + 1];

    static {
        for (int i = 0; i <= TABLE; i++) {
            SINUS[i] = (float) Math.sin(2 * Math.PI * i / TABLE);
        }
    }

    private Synthe() {
    }

    /** Une note : durée tenue en secondes → échantillons (la queue de relâche est incluse). */
    @FunctionalInterface
    interface Instrument {
        float[] note(double frequence, double duree);
    }

    static float[] vide(double secondes) {
        return new float[Math.max(1, (int) Math.round(secondes * FE))];
    }

    static double frequence(double midi) {
        return 440.0 * Math.pow(2, (midi - 69) / 12.0);
    }

    // ------------------------------------------------------------------
    // Formes d'onde (phase en cycles)
    // ------------------------------------------------------------------

    static double sinus(double phase) {
        double f = phase - Math.floor(phase);
        double x = f * TABLE;
        int i = (int) x;
        double fr = x - i;
        return SINUS[i] + (SINUS[i + 1] - SINUS[i]) * fr;
    }

    static double carre(double phase, double rapport) {
        double f = phase - Math.floor(phase);
        return f < rapport ? 1 : -1;
    }

    static double triangle(double phase) {
        double f = phase - Math.floor(phase);
        return f < 0.5 ? 4 * f - 1 : 3 - 4 * f;
    }

    /** Dent de scie adoucie (quelques harmoniques seulement : son chaud, sans repliement). */
    static double scieDouce(double phase, int harmoniques) {
        double s = 0;
        for (int k = 1; k <= harmoniques; k++) {
            s += sinus(k * phase) / k;
        }
        return s * 0.6;
    }

    /** Bruit blanc reproductible (xorshift). */
    static final class Bruit {
        private long etat;

        Bruit(long graine) {
            etat = graine == 0 ? 0x2545F4914F6CDD1DL : graine;
        }

        double suivant() {
            etat ^= etat << 13;
            etat ^= etat >>> 7;
            etat ^= etat << 17;
            return ((etat >>> 11) & 0xFFFF) / 32767.5 - 1;
        }
    }

    /** Enveloppe ADSR (secondes) d'une note tenue {@code duree} secondes. */
    static double adsr(double t, double duree, double a, double d, double s, double r) {
        if (t < 0) {
            return 0;
        }
        double v;
        if (t < a) {
            v = t / a;
        } else if (t < a + d) {
            v = 1 - (1 - s) * (t - a) / d;
        } else {
            v = s;
        }
        if (t > duree) {
            double tr = t - duree;
            v = tr >= r ? 0 : v * (1 - tr / r);
        }
        return v;
    }

    // ------------------------------------------------------------------
    // Instruments
    // ------------------------------------------------------------------

    /** Haut-parleur de PC : carré sans nuance, coupé net. */
    static Instrument beeper(double portionTenue) {
        return (f, d) -> {
            double tenue = d * portionTenue;
            float[] b = vide(tenue + 0.004);
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                double env = Math.min(1, Math.min(t / 0.002, (tenue + 0.002 - t) / 0.002));
                if (env > 0) {
                    b[i] = (float) (carre(f * t, 0.5) * env * 0.45);
                }
            }
            return b;
        };
    }

    /** Onde carrée à rapport cyclique réglable (puce 8-bit). */
    static Instrument pulse(double rapport, double a, double dec, double s, double r) {
        return (f, d) -> {
            float[] b = vide(d + r);
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                b[i] = (float) (carre(f * t, rapport) * adsr(t, d, a, dec, s, r) * 0.45);
            }
            return b;
        };
    }

    /** Carré 50 % avec vibrato qui arrive après l'attaque (16-bit). */
    static Instrument pulseVibrato() {
        return (f, d) -> {
            float[] b = vide(d + 0.08);
            double phase = 0;
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                double vib = t > 0.12 ? 0.006 * sinus(5.5 * t) * Math.min(1, (t - 0.12) / 0.15) : 0;
                phase += f * (1 + vib) / FE;
                b[i] = (float) (carre(phase, 0.5) * adsr(t, d, 0.01, 0.12, 0.6, 0.08) * 0.4);
            }
            return b;
        };
    }

    static Instrument triangleBasse(double relache) {
        return (f, d) -> {
            float[] b = vide(d + relache);
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                b[i] = (float) (triangle(f * t) * adsr(t, d, 0.003, 0.02, 1, relache) * 0.6);
            }
            return b;
        };
    }

    static Instrument basseDouce() {
        return (f, d) -> {
            float[] b = vide(d + 0.06);
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                b[i] = (float) (scieDouce(f * t, 5) * adsr(t, d, 0.006, 0.12, 0.7, 0.06) * 0.6);
            }
            return b;
        };
    }

    static Instrument sinusDoux(double a, double r) {
        return (f, d) -> {
            float[] b = vide(d + r);
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                b[i] = (float) ((sinus(f * t) + 0.2 * sinus(2 * f * t)) * adsr(t, d, a, 0.2, 0.7, r) * 0.6);
            }
            return b;
        };
    }

    /** Cloche ou piano électrique en synthèse FM. */
    static Instrument cloche(double rapport, double indice, double resonance) {
        return (f, d) -> {
            double longueur = Math.max(d, resonance) + 0.12;
            float[] b = vide(longueur);
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                double mod = indice * Math.exp(-t / (resonance * 0.4)) / (2 * Math.PI);
                double env = Math.min(1, t / 0.003) * Math.exp(-t / resonance);
                if (t > longueur - 0.12) {
                    env *= (longueur - t) / 0.12;
                }
                b[i] = (float) (sinus(f * t + mod * sinus(rapport * f * t)) * env * 0.55);
            }
            return b;
        };
    }

    /** Nappe : trois scies adoucies légèrement désaccordées, attaque lente. */
    static Instrument nappe() {
        return (f, d) -> {
            float[] b = vide(d + 0.8);
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                double v = scieDouce(f * t, 4) + scieDouce(f * 1.004 * t, 4) + scieDouce(f * 0.996 * t, 4);
                b[i] = (float) (v * adsr(t, d, 0.35, 0.3, 0.75, 0.75) * 0.22);
            }
            lisser(b, 0.25);
            return b;
        };
    }

    /** Corde pincée (algorithme de Karplus-Strong). */
    static Instrument pincee() {
        return (f, d) -> {
            int n = Math.max(2, (int) Math.round(FE / f));
            float[] b = vide(d + 0.3);
            Bruit bruit = new Bruit(Double.doubleToLongBits(f) * 31 + n);
            double[] ligne = new double[n];
            for (int k = 0; k < n; k++) {
                ligne[k] = bruit.suivant();
            }
            int idx = 0;
            for (int i = 0; i < b.length; i++) {
                double v = ligne[idx];
                ligne[idx] = (v + ligne[(idx + 1) % n]) * 0.5 * 0.995;
                double t = i / (double) FE;
                double env = t > d ? Math.max(0, 1 - (t - d) / 0.3) : 1;
                b[i] = (float) (v * 0.55 * env);
                idx = (idx + 1) % n;
            }
            return b;
        };
    }

    static Instrument marimba() {
        return (f, d) -> {
            float[] b = vide(Math.min(d, 0.5) + 0.3);
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) FE;
                double v = sinus(f * t) + 0.35 * sinus(4 * f * t) * Math.exp(-t / 0.04);
                b[i] = (float) (v * Math.min(1, t / 0.002) * Math.exp(-t / 0.28) * 0.55);
            }
            return b;
        };
    }

    // ------------------------------------------------------------------
    // Percussions et bruits
    // ------------------------------------------------------------------

    static float[] bruit(double duree, double decroissance, double lissage, long graine) {
        float[] b = vide(duree);
        Bruit bruit = new Bruit(graine);
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) FE;
            b[i] = (float) (bruit.suivant() * Math.exp(-t / decroissance) * 0.6);
        }
        if (lissage < 1) {
            lisser(b, lissage);
        }
        return b;
    }

    static float[] charleston(long graine) {
        float[] b = bruit(0.05, 0.012, 1, graine);
        for (int i = b.length - 1; i > 0; i--) {
            b[i] = b[i] - b[i - 1];
        }
        return b;
    }

    static float[] caisseClaire(long graine) {
        float[] b = bruit(0.16, 0.05, 0.7, graine);
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) FE;
            b[i] += (float) (sinus(185 * t) * Math.exp(-t / 0.03) * 0.4);
        }
        return b;
    }

    static float[] grosseCaisse() {
        float[] b = vide(0.25);
        double phase = 0;
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) FE;
            phase += (45 + 95 * Math.exp(-t / 0.03)) / FE;
            b[i] = (float) (sinus(phase) * Math.exp(-t / 0.11) * 0.9);
        }
        return b;
    }

    /** Glissando d'une fréquence à l'autre (exponentiel), avec une onde au choix. */
    static float[] balayage(java.util.function.DoubleUnaryOperator onde, double f0, double f1, double duree,
                            double attaque, double relache) {
        float[] b = vide(duree);
        double phase = 0;
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) FE;
            double f = f0 * Math.pow(f1 / f0, t / duree);
            phase += f / FE;
            double env = Math.min(1, t / Math.max(1e-4, attaque)) * Math.min(1, (duree - t) / Math.max(1e-4, relache));
            b[i] = (float) (onde.applyAsDouble(phase) * Math.max(0, env) * 0.5);
        }
        return b;
    }

    // ------------------------------------------------------------------
    // Mixage et effets
    // ------------------------------------------------------------------

    /** Ajoute {@code source} dans {@code dest} à partir de {@code debut} (en boucle si demandé). */
    static void ajouter(float[] dest, float[] source, int debut, double gain, boolean boucle) {
        for (int i = 0; i < source.length; i++) {
            int j = debut + i;
            if (boucle) {
                j = Math.floorMod(j, dest.length);
            } else if (j >= dest.length) {
                break;
            } else if (j < 0) {
                continue;
            }
            dest[j] += (float) (source[i] * gain);
        }
    }

    /** Échos : copies retardées de plus en plus faibles (circulaires pour une boucle). */
    static void echo(float[] b, double retard, double gain, int repetitions, boolean boucle) {
        int d = Math.max(1, (int) (retard * FE));
        float[] source = b.clone();
        double g = gain;
        for (int k = 1; k <= repetitions; k++, g *= gain) {
            ajouter(b, source, k * d, g, boucle);
        }
    }

    /** Réverbération légère : quelques échos courts adoucis. */
    static void reverb(float[] b, double taille, double quantite, boolean boucle) {
        double[] retards = {0.029, 0.043, 0.061, 0.083, 0.113, 0.149, 0.197};
        float[] source = b.clone();
        lisser(source, 0.35);
        for (int k = 0; k < retards.length; k++) {
            ajouter(b, source, (int) (retards[k] * taille * FE), quantite * Math.pow(0.8, k), boucle);
        }
    }

    /** Filtre passe-bas à un pôle (0 < alpha ≤ 1, plus petit = plus sourd). */
    static void lisser(float[] b, double alpha) {
        double y = 0;
        for (int i = 0; i < b.length; i++) {
            y += alpha * (b[i] - y);
            b[i] = (float) y;
        }
    }

    static float[] allonger(float[] b, double secondes) {
        float[] r = vide(b.length / (double) FE + secondes);
        System.arraycopy(b, 0, r, 0, b.length);
        return r;
    }

    static float[] normaliser(float[] b, double pic) {
        double max = 0;
        for (float v : b) {
            max = Math.max(max, Math.abs(v));
        }
        if (max > 1e-9) {
            float g = (float) (pic / max);
            for (int i = 0; i < b.length; i++) {
                b[i] *= g;
            }
        }
        return b;
    }

    /**
     * Règle le volume moyen (RMS) plutôt que le pic : une onde carrée et une
     * sinusoïde de même pic n'ont pas du tout la même force à l'oreille.
     */
    static float[] niveler(float[] b, double rmsCible, double picMax) {
        double somme = 0;
        double max = 0;
        for (float v : b) {
            somme += v * v;
            max = Math.max(max, Math.abs(v));
        }
        double rms = Math.sqrt(somme / Math.max(1, b.length));
        if (rms < 1e-9) {
            return b;
        }
        float g = (float) Math.min(rmsCible / rms, picMax / max);
        for (int i = 0; i < b.length; i++) {
            b[i] *= g;
        }
        return b;
    }

    /** Petits fondus aux extrémités pour éviter les clics. */
    static float[] adoucirBords(float[] b) {
        int n = Math.min(b.length / 2, FE / 400);
        for (int i = 0; i < n; i++) {
            float g = i / (float) n;
            b[i] *= g;
            b[b.length - 1 - i] *= g;
        }
        return b;
    }
}
