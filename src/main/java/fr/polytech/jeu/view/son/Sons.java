package fr.polytech.jeu.view.son;

import java.awt.GraphicsEnvironment;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import fr.polytech.jeu.model.EtatPartie;
import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.model.Evenement;
import fr.polytech.jeu.model.Model;
import fr.polytech.jeu.view.theme.BanqueImages;

/**
 * Le son du jeu : bruitages et musique, qui évoluent avec les ères comme les
 * graphismes (silence et bips, puis puce 8-bit, 16-bit, synthés doux, rêve).
 * Tout est synthétisé en code, en arrière-plan ; un fichier
 * {@code /assets/sons/<ère>/<nom>.wav} remplace le son correspondant.
 *
 * Sans carte son (ou en mode sans écran, ou avec {@code -Djeu.son=non}),
 * tout continue de marcher, en silence.
 */
public final class Sons {

    private final MoteurAudio moteur;
    private final ExecutorService preparation;
    private final Map<Ere, CompletableFuture<float[]>> musiques = new EnumMap<>(Ere.class);
    private CompletableFuture<float[]> musiqueMenu;
    private final Map<String, float[]> effets = new ConcurrentHashMap<>();
    private final AtomicInteger demande = new AtomicInteger();

    Sons(MoteurAudio moteur) {
        this.moteur = moteur;
        if (moteur == null) {
            preparation = null;
            return;
        }
        preparation = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "1ception-synthese");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
        musiqueMenu = CompletableFuture.supplyAsync(() -> {
            float[] fichier = LecteurWav.lire("/assets/sons/musique_menu.wav");
            return fichier != null ? fichier : Musiques.menu();
        }, preparation);
        preparerBruitages(Ere.REVE);
        for (Ere ere : Ere.values()) {
            musiques.put(ere, CompletableFuture.supplyAsync(() -> musiqueDe(ere), preparation));
        }
    }

    /** Ouvre la sortie audio (ou crée un son muet s'il n'y en a pas). */
    public static Sons creer() {
        boolean coupe = GraphicsEnvironment.isHeadless() || "non".equalsIgnoreCase(System.getProperty("jeu.son", "oui"));
        return new Sons(coupe ? null : MoteurAudio.ouvrir());
    }

    public boolean estDisponible() {
        return moteur != null;
    }

    public boolean estActif() {
        return moteur != null && !moteur.estMuet();
    }

    /** Coupe ou remet le son ; renvoie vrai si le son est maintenant actif. */
    public boolean basculerMuet() {
        if (moteur != null) {
            moteur.setMuet(!moteur.estMuet());
        }
        return estActif();
    }

    public void jouer(Son son, Ere ere) {
        if (moteur != null) {
            moteur.jouer(effet(son, ere), son.volume());
        }
    }

    /** Calcule à l'avance (en arrière-plan) les bruitages d'une ère : aucun à-coup au premier saut. */
    public void preparerBruitages(Ere ere) {
        if (preparation != null) {
            preparation.execute(() -> {
                for (Son s : Son.values()) {
                    effet(s, ere);
                }
            });
        }
    }

    private float[] effet(Son son, Ere ere) {
        String cle = BanqueImages.dossier(ere) + "/" + son.fichier();
        float[] s = effets.get(cle);
        if (s == null) {
            float[] fichier = LecteurWav.lire("/assets/sons/" + cle + ".wav");
            s = fichier != null ? fichier : Bruitages.creer(son, ere);
            float[] deja = effets.putIfAbsent(cle, s);
            if (deja != null) {
                s = deja;
            }
        }
        return s;
    }

    private static float[] musiqueDe(Ere ere) {
        float[] fichier = LecteurWav.lire("/assets/sons/" + BanqueImages.dossier(ere) + "/musique.wav");
        return fichier != null ? fichier : Musiques.pour(ere);
    }

    // ------------------------------------------------------------------
    // Musique
    // ------------------------------------------------------------------

    public void musiqueMenu() {
        lancer(musiqueMenu, false, 1.2);
    }

    public void musiqueNiveau(Ere ere, boolean garderPosition, double fondu) {
        lancer(musiques.get(ere), garderPosition, fondu);
    }

    /** Baisse la musique pendant la pause. */
    public void attenuer(boolean attenuee) {
        if (moteur != null) {
            moteur.volumeMusique(attenuee ? 0.35f : 1f);
        }
    }

    private void lancer(CompletableFuture<float[]> boucle, boolean garderPosition, double fondu) {
        if (moteur == null || boucle == null) {
            return;
        }
        int numero = demande.incrementAndGet();
        // si la musique n'est pas encore prête, elle démarrera dès qu'elle le sera,
        // sauf si on a demandé autre chose entre-temps
        boucle.thenAccept(b -> {
            if (demande.get() == numero) {
                moteur.musique(b, garderPosition, fondu);
            }
        });
    }

    public void fermer() {
        if (moteur != null) {
            moteur.fermer();
        }
        if (preparation != null) {
            preparation.shutdownNow();
        }
    }

    // ------------------------------------------------------------------
    // Réaction aux événements du jeu
    // ------------------------------------------------------------------

    /**
     * @param ere l'ère affichée (au dernier niveau, la couche 8-bit a des sons 8-bit)
     */
    public void surEvenement(Evenement e, Model m, Ere ere) {
        if (moteur == null) {
            return;
        }
        switch (e) {
            case SAUT -> jouer(Son.SAUT, ere);
            case ATTERRISSAGE -> {
                Bruitages.Famille f = Bruitages.Famille.de(ere);
                if (f == Bruitages.Famille.DOUX || f == Bruitages.Famille.REVE) {
                    jouer(Son.ATTERRISSAGE, ere);
                }
            }
            case FRAGMENT -> jouer(Son.FRAGMENT, ere);
            case PORTE_OUVERTE -> jouer(Son.PORTE_OUVERTE, ere);
            case PORTE_SCELLEE -> jouer(Son.PORTE_SCELLEE, ere);
            case DEGAT -> jouer(Son.DEGAT, ere);
            case MORT -> jouer(Son.MORT, ere);
            case ENNEMI_ECRASE -> jouer(Son.ENNEMI_ECRASE, ere);
            case CHECKPOINT -> jouer(Son.CHECKPOINT, ere);
            case DIALOGUE -> jouer(Son.DIALOGUE, ere);
            case CAPACITE -> jouer(Son.CAPACITE, ere);
            case POMME_RAMASSEE -> jouer(Son.POMME, ere);
            case SOIN -> jouer(Son.CROQUE, ere);
            case POMME_REFUSEE -> jouer(Son.REFUS, ere);
            case MARCHE_DES_REVES -> jouer(Son.MARCHE, ere);
            case COUCHE_EN_ATTENTE -> jouer(Son.COUCHE_EN_ATTENTE, ere);
            case COUCHE_REFUSEE -> jouer(Son.COUCHE_REFUSEE, ere);
            case COUCHE -> {
                // même mélodie, même endroit : seul l'arrangement change avec la couche
                jouer(Son.COUCHE, ere);
                musiqueNiveau(ere, true, 0.25);
            }
            case NIVEAU_TERMINE -> {
                Ere suivante = m.aUnNiveauSuivant() ? m.getNiveaux().get(m.getIndexNiveau() + 1).getEre() : Ere.REVE;
                jouer(Son.TRANSITION, suivante);
                preparerBruitages(suivante);
            }
            case NIVEAU_CHARGE -> {
                preparerBruitages(m.getDefinition().getEre());
                if (m.aDesCouches()) {
                    preparerBruitages(Ere.PIXEL_8);
                }
                if (m.getEtatPartie() == EtatPartie.TRANSITION || m.getEtatPartie() == EtatPartie.EN_JEU) {
                    musiqueNiveau(ere, false, 1.0);
                }
            }
            case ETAT_PARTIE -> {
                switch (m.getEtatPartie()) {
                    case MENU -> {
                        attenuer(false);
                        musiqueMenu();
                    }
                    case EN_JEU -> {
                        attenuer(false);
                        musiqueNiveau(ere, false, 1.0);
                    }
                    case PAUSE -> attenuer(true);
                    case FIN -> {
                        jouer(Son.REVEIL, Ere.REVE);
                        musiqueNiveau(Ere.REVE, false, 2.0);
                    }
                    default -> {
                    }
                }
            }
            default -> {
            }
        }
    }
}
