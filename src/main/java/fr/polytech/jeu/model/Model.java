package fr.polytech.jeu.model;

import java.util.ArrayList;
import java.util.List;

public class Model {

    private static final String[] NIVEAUX = {
        "/maps/map1.txt",
        "/maps/map2.txt",
        "/maps/map3.txt"
    };

    private Grille grille;
    private Joueur joueur;
    private Porte porte;
    private int profondeur;
    private boolean partieGagnee;
    private String message; // réplique du bot affichée à l'écran (null = rien)
    private final List<Observateur> observateurs = new ArrayList<>();

    public Model() {
        this.profondeur = 0;
        this.partieGagnee = false;
        chargerNiveau(NIVEAUX[profondeur]);
    }

    public void ajouterObservateur(Observateur o) {
        observateurs.add(o);
    }

    public void retirerObservateur(Observateur o) {
        observateurs.remove(o);
    }

    private void notifierObservateurs() {
        for (Observateur o : observateurs) {
            o.miseAJour();
        }
    }

    public void chargerNiveau(String chemin) {
        this.grille = ChargeurNiveau.charger(chemin);
        this.joueur = grille.trouver(Joueur.class).get(0);
        this.porte = grille.trouver(Porte.class).get(0);
        this.message = null;
        notifierObservateurs();
    }

    public boolean deplacerJoueur(Direction direction) {
        if (partieGagnee) {
            return false;
        }
        joueur.setRegard(direction);
        boolean aBouge = essayerDeplacer(direction.getDx(), 0);
        if (aBouge) {
            notifierObservateurs();
        }
        return aBouge;
    }

    public void sauter() {
        if (partieGagnee || joueur.getEtat() != EtatJoueur.AU_SOL) {
            return;
        }
        joueur.setEtat(EtatJoueur.EN_SAUT);
        joueur.setMonteeRestante(Joueur.HAUTEUR_SAUT);
    }



    /** Parler au bot le plus proche (s'il y en a un à côté du joueur). */
    public void interagir() {
        if (partieGagnee) {
            return;
        }
        Bot bot = botProche();
        if (bot != null) {
            message = bot.interagir(joueur);
            notifierObservateurs();
        }
    }

    /** Active / désactive la marche des rêves. */
    public void basculerCapacite() {
        if (partieGagnee || !joueur.possedeMarcheDesReves()) {
            return;
        }
        joueur.basculerMarcheDesReves();
        notifierObservateurs();
    }

    /** Le bot à côté du joueur, ou null s'il n'y en a pas. */
    public Bot botProche() {
        for (Bot bot : grille.trouver(Bot.class)) {
            if (bot.estProcheDe(joueur)) {
                return bot;
            }
        }
        return null;
    }

    public void tic() {
        if (partieGagnee) {
            return;
        }
        switch (joueur.getEtat()) {
            case EN_SAUT:
                // on monte d'une case si c'est possible et s'il reste de l'élan
                if (joueur.getMonteeRestante() > 0 && essayerDeplacer(0, -1)) {
                    joueur.setMonteeRestante(joueur.getMonteeRestante() - 1);
                } else {
                    // plus d'élan, ou tête contre un plafond : on commence à tomber
                    joueur.setMonteeRestante(0);
                    joueur.setEtat(EtatJoueur.EN_CHUTE);
                }
                break;

            case EN_CHUTE:
                // quelque chose sous les pieds (sol, ou branche/nuage avec la capacité) : atterrissage
                if (estAuSol() || !essayerDeplacer(0, 1)) {
                    joueur.setEtat(EtatJoueur.AU_SOL);
                }
                break;

            case AU_SOL:
                if (!estAuSol()) {
                    joueur.setEtat(EtatJoueur.EN_CHUTE); // le sol a disparu (on a marché dans le vide)
                }
                break;
        }
        // on efface la réplique du bot quand le joueur s'éloigne
        if (message != null && botProche() == null) {
            message = null;
        }
        notifierObservateurs();
    }

    private boolean estAuSol() {
        int x = joueur.getX();
        int y = joueur.getY();
        boolean capacite = joueur.estMarcheDesRevesActive();
        // avec la capacité, on tient aussi DANS une branche/un nuage : ça permet de
        // s'y accrocher puis de ressauter pour grimper de plateforme en plateforme
        return grille.peutPorter(x, y + 1, capacite)
            || (capacite && grille.getCase(x, y).estPlateforme());
    }

    private boolean essayerDeplacer(int dx, int dy) {
        int nx = joueur.getX() + dx;
        int ny = joueur.getY() + dy;
        if (grille.estBloquante(nx, ny)) {
            return false;
        }
        grille.deplacer(joueur, nx, ny);
        if (grille.getCase(nx, ny).contient(Porte.class)) {
            descendre();
        }
        return true;
    }

    private void descendre() {
        if (profondeur + 1 < NIVEAUX.length) {
            profondeur++;
            chargerNiveau(NIVEAUX[profondeur]);
        } else {
            partieGagnee = true;
        }
    }

    public Grille getGrille() {
        return grille;
    }

    public Joueur getJoueur() {
        return joueur;
    }

    public int getProfondeur() {
        return profondeur;
    }

    public String getMessage() {
        return message;
    }

    public boolean estPartieGagnee() {
        return partieGagnee;
    }
}
