package fr.polytech.jeu.view;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Frame;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;

import fr.polytech.jeu.model.EtatPartie;
import fr.polytech.jeu.model.Evenement;
import fr.polytech.jeu.model.Model;
import fr.polytech.jeu.model.Observateur;
import fr.polytech.jeu.model.Sauvegarde;
import fr.polytech.jeu.view.son.Sons;
import fr.polytech.jeu.view.theme.Themes;

/**
 * La fenêtre. Elle montre l'écran qui correspond à l'état de la partie
 * (accueil, jeu, fin) et fait tourner la boucle de rendu à environ 60 images
 * par seconde, indépendamment des tics du jeu.
 */
public class Vue implements Observateur {

    private static final String ACCUEIL = "accueil";
    private static final String JEU = "jeu";
    private static final String FIN = "fin";

    private final Model model;
    private JFrame fenetre;
    private final CardLayout cartes = new CardLayout();
    private final JPanel conteneur = new JPanel(cartes);
    private final PanneauAccueil accueil;
    private final PanneauJeu jeu;
    private final PanneauFin fin;
    private final Sons sons;
    private final Timer boucleRendu;
    private long dernierInstant;
    private String carteAffichee;

    /** @param dureeTic durée d'un tic du jeu en secondes (pour régler la vitesse des glissements) */
    public Vue(Model model, Sauvegarde sauvegarde, double dureeTic) {
        this.model = model;
        Themes themes = new Themes();
        sons = Sons.creer();
        accueil = new PanneauAccueil(themes, sauvegarde, model.getNiveaux(), sons);
        jeu = new PanneauJeu(model, themes, dureeTic, sons);
        fin = new PanneauFin(themes);
        conteneur.add(accueil, ACCUEIL);
        conteneur.add(jeu, JEU);
        conteneur.add(fin, FIN);
        conteneur.setPreferredSize(new Dimension(Ecran.LARGEUR, Ecran.HAUTEUR));
        afficherEcran(model.getEtatPartie());

        boucleRendu = new Timer(15, e -> rafraichir());
        boucleRendu.setCoalesce(true);
    }

    /** Crée et montre la fenêtre, puis lance la boucle de rendu. */
    public void afficher() {
        fenetre = new JFrame("1ception");
        fenetre.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        fenetre.setFocusTraversalKeysEnabled(false);
        fenetre.setContentPane(conteneur);
        fenetre.pack();
        fenetre.setMinimumSize(new Dimension(Ecran.LARGEUR / 2, Ecran.HAUTEUR / 2));
        fenetre.setLocationRelativeTo(null);
        fenetre.setVisible(true);
        if (model.getEtatPartie() == EtatPartie.MENU) {
            sons.musiqueMenu();
        }
        dernierInstant = System.nanoTime();
        boucleRendu.start();
    }

    public void fermer() {
        boucleRendu.stop();
        sons.fermer();
        if (fenetre != null) {
            fenetre.dispose();
        }
    }

    private void rafraichir() {
        long maintenant = System.nanoTime();
        double dt = Math.min(0.05, (maintenant - dernierInstant) / 1e9);
        dernierInstant = maintenant;
        avancer(dt);
    }

    /** Fait avancer les animations de l'écran visible et le redessine. */
    public void avancer(double dt) {
        switch (carteAffichee) {
            case ACCUEIL -> {
                accueil.avancer(dt);
                accueil.repaint();
            }
            case FIN -> {
                fin.avancer(dt);
                fin.repaint();
            }
            default -> {
                jeu.avancer(dt);
                jeu.repaint();
            }
        }
    }

    @Override
    public void miseAJour(Evenement evenement) {
        if (evenement == Evenement.ETAT_PARTIE) {
            afficherEcran(model.getEtatPartie());
        }
        jeu.surEvenement(evenement);
        sons.surEvenement(evenement, model, jeu.themeCourant().ere());
    }

    /** Coupe ou remet le son (touche M) et l'annonce à l'écran. */
    public void basculerSon() {
        if (!sons.estDisponible()) {
            jeu.annoncer("Pas de sortie audio disponible");
            return;
        }
        jeu.annoncer(sons.basculerMuet() ? "Son activé" : "Son coupé");
    }

    private void afficherEcran(EtatPartie etat) {
        String carte = switch (etat) {
            case MENU -> ACCUEIL;
            case FIN -> FIN;
            default -> JEU;
        };
        if (!carte.equals(carteAffichee)) {
            carteAffichee = carte;
            cartes.show(conteneur, carte);
            if (carte.equals(ACCUEIL)) {
                accueil.ouvrir();
            } else if (carte.equals(FIN)) {
                fin.demarrer();
            }
        }
    }

    /** Agrandit la fenêtre à tout l'écran, ou la remet à sa taille. */
    public void basculerPleinEcran() {
        if (fenetre == null) {
            return;
        }
        int etat = fenetre.getExtendedState();
        boolean agrandie = (etat & Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH;
        fenetre.setExtendedState(agrandie ? Frame.NORMAL : Frame.MAXIMIZED_BOTH);
    }

    /** Le panneau actuellement montré (accueil, jeu ou fin). */
    public JPanel getEcranVisible() {
        return switch (carteAffichee) {
            case ACCUEIL -> accueil;
            case FIN -> fin;
            default -> jeu;
        };
    }

    /** Le conteneur des écrans (pour l'insérer ailleurs, par exemple dans un test). */
    public JPanel getConteneur() {
        return conteneur;
    }

    public PanneauAccueil getAccueil() {
        return accueil;
    }

    public PanneauJeu getJeu() {
        return jeu;
    }
}
