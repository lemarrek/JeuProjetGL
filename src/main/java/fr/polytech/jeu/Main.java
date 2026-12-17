package fr.polytech.jeu;

import javax.swing.SwingUtilities;

import fr.polytech.jeu.controller.Controleur;
import fr.polytech.jeu.model.Model;
import fr.polytech.jeu.model.Sauvegarde;
import fr.polytech.jeu.view.Vue;

/**
 * Point d'entrée. Options : {@code --niveau N} démarre directement au
 * niveau N (de 1 à 7) sans passer par l'accueil ; {@code --muet} lance le
 * jeu sans son.
 */
public class Main {
    public static void main(String[] args) {
        // animations plus régulières sous Linux
        System.setProperty("sun.java2d.xrender", System.getProperty("sun.java2d.xrender", "true"));
        int niveau = niveauDemande(args);
        if (java.util.Arrays.asList(args).contains("--muet")) {
            System.setProperty("jeu.son", "non");
        }
        SwingUtilities.invokeLater(() -> {
            Model model = new Model();
            Sauvegarde sauvegarde = new Sauvegarde();
            Vue vue = new Vue(model, sauvegarde, Controleur.DELAI_TIC_MS / 1000.0);
            model.ajouterObservateur(vue);
            Controleur controleur = new Controleur(model, vue, sauvegarde);
            vue.afficher();
            controleur.demarrer();
            if (niveau >= 0) {
                controleur.lancer(Math.min(niveau, model.getNiveaux().size() - 1));
            }
        });
    }

    private static int niveauDemande(String[] args) {
        for (int i = 0; i + 1 < args.length; i++) {
            if (args[i].equals("--niveau")) {
                try {
                    return Integer.parseInt(args[i + 1]) - 1;
                } catch (NumberFormatException e) {
                    System.err.println("Niveau invalide : " + args[i + 1]);
                }
            }
        }
        return -1;
    }
}
