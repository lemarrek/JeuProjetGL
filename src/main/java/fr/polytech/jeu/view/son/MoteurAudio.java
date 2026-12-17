package fr.polytech.jeu.view.son;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Table de mixage logicielle : une seule sortie audio, un fil dédié qui
 * mélange les bruitages (autant qu'on veut en même temps) et la musique
 * (avec fondu enchaîné), puis envoie le tout à la carte son par petits blocs.
 * Les autres fils ne font que déposer des commandes : aucun blocage.
 */
public final class MoteurAudio {

    /** Où partent les échantillons : la carte son, ou un faux dans les tests. */
    interface Sortie {
        void ecrire(byte[] donnees, int longueur);

        void fermer();
    }

    static final int BLOC = 512;
    static final float VOLUME_MUSIQUE = 0.32f;

    private static final class Voix {
        final float[] son;
        final float volume;
        int position;

        Voix(float[] son, float volume) {
            this.son = son;
            this.volume = volume;
        }
    }

    private final Sortie sortie;
    private final ConcurrentLinkedQueue<Runnable> commandes = new ConcurrentLinkedQueue<>();
    // ---- état réservé au fil audio ----
    private final List<Voix> voix = new ArrayList<>();
    private float[] musique;
    private int position;
    private float[] ancienne;
    private int positionAncienne;
    private float fondu = 1f;
    private float pasFondu;
    private float volumeMusique = VOLUME_MUSIQUE;
    private float volumeMusiqueCible = VOLUME_MUSIQUE;
    private float gain = 1f;
    // ---------------------------------
    private volatile boolean muet;
    private volatile boolean actif = true;

    MoteurAudio(Sortie sortie) {
        this.sortie = sortie;
    }

    /** Ouvre la sortie audio et démarre le mixage, ou renvoie null s'il n'y a pas de son disponible. */
    static MoteurAudio ouvrir() {
        try {
            AudioFormat format = new AudioFormat(Synthe.FE, 16, 1, true, false);
            SourceDataLine ligne = AudioSystem.getSourceDataLine(format);
            ligne.open(format, BLOC * 2 * 6);
            ligne.start();
            MoteurAudio moteur = new MoteurAudio(new Sortie() {
                @Override
                public void ecrire(byte[] donnees, int longueur) {
                    ligne.write(donnees, 0, longueur);
                }

                @Override
                public void fermer() {
                    ligne.close();
                }
            });
            Thread fil = new Thread(moteur::boucle, "1ception-son");
            fil.setDaemon(true);
            fil.setPriority(Thread.MAX_PRIORITY - 1);
            fil.start();
            return moteur;
        } catch (Exception | LinkageError e) {
            System.err.println("Son désactivé : " + e.getMessage());
            return null;
        }
    }

    /** Joue un bruitage (il se mélange à ceux déjà en cours). */
    public void jouer(float[] son, float volume) {
        if (son != null && son.length > 0) {
            commandes.add(() -> voix.add(new Voix(son, volume)));
        }
    }

    /**
     * Change de musique avec un fondu enchaîné. {@code garderPosition} :
     * la nouvelle boucle reprend au même endroit (même mélodie, autre arrangement).
     * Une boucle null fait taire la musique.
     */
    public void musique(float[] boucle, boolean garderPosition, double dureeFondu) {
        commandes.add(() -> changerMusique(boucle, garderPosition, dureeFondu));
    }

    /** Volume de la musique relatif à la normale (1 = normal, plus bas pendant la pause). */
    public void volumeMusique(float relatif) {
        commandes.add(() -> volumeMusiqueCible = VOLUME_MUSIQUE * relatif);
    }

    public void setMuet(boolean muet) {
        this.muet = muet;
    }

    public boolean estMuet() {
        return muet;
    }

    public void fermer() {
        actif = false;
    }

    private void boucle() {
        float[] melange = new float[BLOC];
        byte[] octets = new byte[BLOC * 2];
        while (actif) {
            remplir(melange);
            convertir(melange, octets);
            sortie.ecrire(octets, octets.length);
        }
        sortie.fermer();
    }

    /** Calcule le bloc suivant (appelé par le fil audio, ou directement dans les tests). */
    void remplir(float[] melange) {
        Runnable c;
        while ((c = commandes.poll()) != null) {
            c.run();
        }
        Arrays.fill(melange, 0);
        Iterator<Voix> it = voix.iterator();
        while (it.hasNext()) {
            Voix v = it.next();
            int n = Math.min(melange.length, v.son.length - v.position);
            for (int i = 0; i < n; i++) {
                melange[i] += v.son[v.position + i] * v.volume;
            }
            v.position += n;
            if (v.position >= v.son.length) {
                it.remove();
            }
        }
        float cible = muet ? 0f : 1f;
        for (int i = 0; i < melange.length; i++) {
            volumeMusique += (volumeMusiqueCible - volumeMusique) * 0.0004f;
            float m = 0;
            if (musique != null) {
                m += musique[position] * fondu;
                position = (position + 1) % musique.length;
            }
            if (ancienne != null) {
                m += ancienne[positionAncienne] * (1 - fondu);
                positionAncienne = (positionAncienne + 1) % ancienne.length;
            }
            if (fondu < 1) {
                fondu = Math.min(1, fondu + pasFondu);
                if (fondu >= 1) {
                    ancienne = null;
                }
            }
            gain += (cible - gain) * 0.002f;
            float x = (melange[i] + m * volumeMusique) * gain;
            // limiteur doux : jamais de saturation brutale
            melange[i] = x > 0.8f || x < -0.8f ? (float) Math.tanh(x) : x;
        }
    }

    private void changerMusique(float[] boucle, boolean garderPosition, double dureeFondu) {
        if (boucle == musique) {
            return;
        }
        int nouvellePosition = garderPosition && musique != null && boucle != null ? position % boucle.length : 0;
        ancienne = musique;
        positionAncienne = position;
        musique = boucle;
        position = nouvellePosition;
        if (dureeFondu <= 0 || ancienne == null) {
            fondu = 1;
            ancienne = null;
        } else {
            fondu = 0;
            pasFondu = (float) (1.0 / (dureeFondu * Synthe.FE));
        }
    }

    static void convertir(float[] melange, byte[] octets) {
        for (int i = 0; i < melange.length; i++) {
            int v = (int) (Math.max(-1f, Math.min(1f, melange[i])) * 32767);
            octets[2 * i] = (byte) v;
            octets[2 * i + 1] = (byte) (v >> 8);
        }
    }
}
