package fr.polytech.jeu.view.son;

import java.io.BufferedInputStream;
import java.io.InputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/** Lit un fichier WAV des ressources et le convertit au format du mixeur (mono, 44 100 Hz). */
final class LecteurWav {

    private LecteurWav() {
    }

    /** Les échantillons du fichier, ou null s'il n'existe pas ou n'est pas lisible. */
    static float[] lire(String chemin) {
        try (InputStream brut = LecteurWav.class.getResourceAsStream(chemin)) {
            if (brut == null) {
                return null;
            }
            AudioInputStream source = AudioSystem.getAudioInputStream(new BufferedInputStream(brut));
            AudioFormat f = source.getFormat();
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, f.getSampleRate(), 16,
                f.getChannels(), f.getChannels() * 2, f.getSampleRate(), false);
            byte[] octets = AudioSystem.getAudioInputStream(pcm, source).readAllBytes();
            int canaux = Math.max(1, f.getChannels());
            int n = octets.length / (2 * canaux);
            float[] mono = new float[n];
            for (int i = 0; i < n; i++) {
                float somme = 0;
                for (int c = 0; c < canaux; c++) {
                    int k = (i * canaux + c) * 2;
                    short v = (short) ((octets[k] & 0xFF) | (octets[k + 1] << 8));
                    somme += v / 32768f;
                }
                mono[i] = somme / canaux;
            }
            return reechantillonner(mono, f.getSampleRate(), Synthe.FE);
        } catch (Exception e) {
            System.err.println("Son illisible : " + chemin + " (" + e.getMessage() + ")");
            return null;
        }
    }

    static float[] reechantillonner(float[] source, float de, float vers) {
        if (Math.abs(de - vers) < 1) {
            return source;
        }
        int n = (int) ((long) source.length * vers / de);
        float[] r = new float[n];
        for (int i = 0; i < n; i++) {
            double pos = i * (double) de / vers;
            int k = (int) pos;
            double fr = pos - k;
            float a = source[Math.min(k, source.length - 1)];
            float b = source[Math.min(k + 1, source.length - 1)];
            r[i] = (float) (a + (b - a) * fr);
        }
        return r;
    }
}
