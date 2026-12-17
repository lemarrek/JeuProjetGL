package fr.polytech.jeu.model;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Progression du joueur : l'indice du niveau le plus avancé débloqué. Stockée
 * dans {@code ~/.1ception/sauvegarde.properties}. Une erreur d'écriture ou de
 * lecture n'empêche jamais de jouer.
 */
public class Sauvegarde {

    private static final String CLE_NIVEAU_MAX = "niveauMax";
    private static final String CLE_POMMES = "pommes";

    private final Path fichier;
    private int niveauMax;
    private int pommes;

    public Sauvegarde() {
        this(Path.of(System.getProperty("user.home"), ".1ception", "sauvegarde.properties"));
    }

    public Sauvegarde(Path fichier) {
        this.fichier = fichier;
        charger();
    }

    /** Indice (à partir de 0) du niveau le plus avancé que le joueur a atteint. */
    public int getNiveauMax() {
        return niveauMax;
    }

    public boolean estDebloque(int indexNiveau) {
        return indexNiveau <= niveauMax;
    }

    /** Pommes en réserve au début du niveau le plus avancé (rendues par « Continuer »). */
    public int getPommes() {
        return pommes;
    }

    /** Débloque le niveau (et tous les précédents) et enregistre si c'est un progrès. */
    public void debloquer(int indexNiveau) {
        enregistrerProgression(indexNiveau, pommes);
    }

    /**
     * Retient qu'on a atteint ce niveau avec cette réserve de pommes. Rejouer
     * un niveau plus ancien ne fait jamais perdre de pommes : au même niveau,
     * on garde la plus grande réserve.
     */
    public void enregistrerProgression(int indexNiveau, int pommesEnReserve) {
        int reserve = Math.max(0, pommesEnReserve);
        if (indexNiveau > niveauMax) {
            niveauMax = indexNiveau;
            pommes = reserve;
            enregistrer();
        } else if (indexNiveau == niveauMax && reserve > pommes) {
            pommes = reserve;
            enregistrer();
        }
    }

    private void charger() {
        if (!Files.exists(fichier)) {
            return;
        }
        Properties proprietes = new Properties();
        try (InputStream in = Files.newInputStream(fichier)) {
            proprietes.load(in);
            niveauMax = Math.max(0, Integer.parseInt(proprietes.getProperty(CLE_NIVEAU_MAX, "0").trim()));
            pommes = Math.max(0, Integer.parseInt(proprietes.getProperty(CLE_POMMES, "0").trim()));
        } catch (IOException | NumberFormatException e) {
            System.err.println("Sauvegarde illisible (" + fichier + ") : " + e.getMessage());
            niveauMax = 0;
            pommes = 0;
        }
    }

    private void enregistrer() {
        Properties proprietes = new Properties();
        proprietes.setProperty(CLE_NIVEAU_MAX, String.valueOf(niveauMax));
        proprietes.setProperty(CLE_POMMES, String.valueOf(pommes));
        try {
            Path dossier = fichier.getParent();
            if (dossier != null) {
                Files.createDirectories(dossier);
            }
            try (OutputStream out = Files.newOutputStream(fichier)) {
                proprietes.store(out, "1ception : progression");
            }
        } catch (IOException e) {
            System.err.println("Impossible d'enregistrer la sauvegarde (" + fichier + ") : " + e.getMessage());
        }
    }
}
