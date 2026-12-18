package fr.polytech.jeu.view;

import java.awt.Image;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

/**
 * Charge toutes les images du jeu une seule fois, au démarrage,
 * et les associe au symbole de l'élément (celui de la carte .txt).
 */
public class BanqueImages {

    private static final String DOSSIER = "/assets/";

    private final Map<String, Image> images = new HashMap<>();

    public BanqueImages() {
        // symbole de l'élément -> nom du fichier dans src/main/resources/assets/
        // 👉 adapte les noms de fichiers à ceux de ton dossier
        charger("J", "J.png");
        charger("P", "P.png");
        charger("#", "sol.png");
        charger("F", "F.png");
        charger("T", "T.png");
        charger("N", "N.png");
        charger("R", "R.png");
    }

    private void charger(String symbole, String fichier) {
        URL url = getClass().getResource(DOSSIER + fichier);
        if (url == null) {
            System.err.println("Image introuvable : " + DOSSIER + fichier);
            return; // le jeu continue, on dessinera une forme à la place
        }
        try {
            images.put(symbole, ImageIO.read(url));
        } catch (IOException e) {
            System.err.println("Impossible de lire " + DOSSIER + fichier + " : " + e.getMessage());
        }
    }

    /** Renvoie l'image associée au symbole, ou null s'il n'y en a pas. */
    public Image get(String symbole) {
        return images.get(symbole);
    }
}