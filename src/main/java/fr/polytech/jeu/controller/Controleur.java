package fr.polytech.jeu.controller;

import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import javax.swing.Timer;

import fr.polytech.jeu.model.Direction;
import fr.polytech.jeu.model.EtatPartie;
import fr.polytech.jeu.model.Model;
import fr.polytech.jeu.model.Sauvegarde;
import fr.polytech.jeu.view.PanneauAccueil;
import fr.polytech.jeu.view.PanneauJeu;
import fr.polytech.jeu.view.Vue;
import fr.polytech.jeu.view.transition.Transition;
import fr.polytech.jeu.view.transition.Transitions;

/**
 * Relie le clavier, l'horloge du jeu et les menus au modèle.
 *
 * Toutes les touches passent par un seul {@link java.awt.KeyEventDispatcher} :
 * elles marchent quel que soit le composant qui a le focus, et Tab n'est pas
 * avalé par Swing. Les touches enfoncées sont mémorisées : maintenir une
 * flèche fait avancer d'une case par tic, quelle que soit la répétition
 * clavier du système.
 */
public class Controleur implements PanneauAccueil.Actions, PanneauJeu.Actions {

    public static final int DELAI_TIC_MS = 120;

    private final Model model;
    private final Vue vue;
    private final Sauvegarde sauvegarde;
    private final Timer boucleDeJeu;
    private final Set<Integer> touches = new HashSet<>();
    /** Directions maintenues, la plus récente en tête. */
    private final Deque<Direction> directions = new ArrayDeque<>();
    private boolean transitionEnCours;

    public Controleur(Model model, Vue vue, Sauvegarde sauvegarde) {
        this.model = model;
        this.vue = vue;
        this.sauvegarde = sauvegarde;
        this.boucleDeJeu = new Timer(DELAI_TIC_MS, e -> tic());
        vue.getAccueil().setActions(this);
        vue.getJeu().setActions(this);
    }

    public void demarrer() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(this::recevoir);
        boucleDeJeu.start();
    }

    /** Un tic du jeu (appelé par l'horloge toutes les {@value #DELAI_TIC_MS} ms). */
    void tic() {
        if (model.getEtatPartie() == EtatPartie.EN_JEU) {
            model.tic();
        }
        verifierFinDeNiveau();
    }

    // ------------------------------------------------------------------
    // Clavier
    // ------------------------------------------------------------------

    /** Toutes les touches de l'application arrivent ici. */
    boolean recevoir(KeyEvent e) {
        if (e.getID() == KeyEvent.KEY_PRESSED) {
            appui(e.getKeyCode());
            return true;
        }
        if (e.getID() == KeyEvent.KEY_RELEASED) {
            relache(e.getKeyCode());
            return true;
        }
        return e.getKeyCode() == KeyEvent.VK_TAB;
    }

    private void appui(int code) {
        boolean repetition = !touches.add(code);
        if (code == KeyEvent.VK_F11) {
            if (!repetition) {
                vue.basculerPleinEcran();
            }
            return;
        }
        if (code == KeyEvent.VK_M) {
            if (!repetition) {
                vue.basculerSon();
            }
            return;
        }
        switch (model.getEtatPartie()) {
            case MENU -> toucheMenu(code);
            case EN_JEU -> toucheJeu(code, repetition);
            case PAUSE -> touchePause(code, repetition);
            case FIN -> {
                if (!repetition && (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ESCAPE)) {
                    model.retourMenu();
                }
            }
            default -> {
            }
        }
    }

    private void relache(int code) {
        touches.remove(code);
        Direction d = direction(code);
        if (d != null && !directionEncoreTenue(d)) {
            directions.remove(d);
            model.definirIntention(directions.peek());
        }
    }

    private static Direction direction(int code) {
        return switch (code) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_Q -> Direction.GAUCHE;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> Direction.DROITE;
            default -> null;
        };
    }

    /** Vrai si une autre touche de la même direction est encore enfoncée (flèche et lettre). */
    private boolean directionEncoreTenue(Direction d) {
        for (int code : touches) {
            if (direction(code) == d) {
                return true;
            }
        }
        return false;
    }

    private void toucheJeu(int code, boolean repetition) {
        Direction d = direction(code);
        if (d != null) {
            if (!repetition) {
                directions.remove(d);
                directions.push(d);
                model.deplacerJoueur(d);
            }
            model.definirIntention(directions.peek());
        } else {
            switch (code) {
                case KeyEvent.VK_SPACE, KeyEvent.VK_UP, KeyEvent.VK_Z, KeyEvent.VK_W -> model.sauter();
                case KeyEvent.VK_E -> {
                    if (!repetition) {
                        model.interagir();
                    }
                }
                case KeyEvent.VK_G -> {
                    if (!repetition) {
                        model.mangerPomme();
                    }
                }
                case KeyEvent.VK_A -> {
                    if (!repetition) {
                        model.basculerCapacite();
                    }
                }
                case KeyEvent.VK_TAB -> {
                    if (!repetition) {
                        model.basculerCouche();
                    }
                }
                case KeyEvent.VK_ESCAPE, KeyEvent.VK_P -> {
                    if (!repetition) {
                        model.mettreEnPause();
                    }
                }
                case KeyEvent.VK_R -> {
                    if (!repetition) {
                        recommencer();
                    }
                }
                default -> {
                }
            }
        }
        verifierFinDeNiveau();
    }

    private void touchePause(int code, boolean repetition) {
        PanneauJeu jeu = vue.getJeu();
        switch (code) {
            case KeyEvent.VK_UP, KeyEvent.VK_Z, KeyEvent.VK_W -> jeu.pauseHaut();
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> jeu.pauseBas();
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                if (!repetition) {
                    jeu.validerPause();
                }
            }
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_P -> {
                if (!repetition) {
                    reprendre();
                }
            }
            case KeyEvent.VK_R -> {
                if (!repetition) {
                    recommencer();
                }
            }
            default -> {
            }
        }
    }

    private void toucheMenu(int code) {
        PanneauAccueil accueil = vue.getAccueil();
        switch (code) {
            case KeyEvent.VK_UP, KeyEvent.VK_Z, KeyEvent.VK_W -> accueil.haut();
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> accueil.bas();
            case KeyEvent.VK_LEFT, KeyEvent.VK_Q -> accueil.gauche();
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> accueil.droite();
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> accueil.valider();
            case KeyEvent.VK_ESCAPE -> accueil.retour();
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------
    // Fin de niveau : transition vers le suivant
    // ------------------------------------------------------------------

    private void verifierFinDeNiveau() {
        if (transitionEnCours || model.getEtatPartie() != EtatPartie.TRANSITION || !model.estNiveauTermine()) {
            return;
        }
        transitionEnCours = true;
        PanneauJeu jeu = vue.getJeu();
        PanneauJeu.Capture avant = jeu.capturer();
        model.passerAuNiveauSuivant();
        if (model.estPartieGagnee()) {
            jeu.jouerTransition(Transitions.fin(), avant, null, "", () -> {
                transitionEnCours = false;
                model.terminerPartie();
            });
            return;
        }
        sauvegarde.enregistrerProgression(model.getIndexNiveau(), model.getPommesEnReserve());
        PanneauJeu.Capture apres = jeu.capturer();
        Transition t = Transitions.versEre(model.getDefinition().getEre());
        String titre = "Niveau " + (model.getIndexNiveau() + 1) + " : " + model.getDefinition().getNom();
        jeu.jouerTransition(t, avant, apres, titre, () -> {
            transitionEnCours = false;
            model.finirTransition();
            model.definirIntention(directions.peek());
        });
    }

    // ------------------------------------------------------------------
    // Actions des menus
    // ------------------------------------------------------------------

    /** Lance un niveau sans pomme en réserve (sans vérifier qu'il est débloqué : utilisé par l'option --niveau). */
    public void lancer(int index) {
        lancer(index, 0);
    }

    private void lancer(int index, int pommes) {
        directions.clear();
        touches.clear();
        model.lancerNiveau(index, pommes);
        sauvegarde.enregistrerProgression(index, pommes);
    }

    /** Reprend au niveau le plus avancé, avec les pommes qu'on avait en y arrivant. */
    @Override
    public void continuer() {
        lancer(Math.min(sauvegarde.getNiveauMax(), model.getNiveaux().size() - 1), sauvegarde.getPommes());
    }

    @Override
    public void nouvellePartie() {
        lancer(0, 0);
    }

    @Override
    public void choisirNiveau(int index) {
        if (sauvegarde.estDebloque(index)) {
            // le niveau le plus avancé se reprend avec la réserve sauvegardée ; les autres sans pomme
            lancer(index, index == sauvegarde.getNiveauMax() ? sauvegarde.getPommes() : 0);
        }
    }

    @Override
    public void quitter() {
        vue.fermer();
        System.exit(0);
    }

    @Override
    public void reprendre() {
        model.reprendre();
        model.definirIntention(directions.peek());
    }

    @Override
    public void recommencer() {
        model.recommencerNiveau();
    }

    @Override
    public void menuPrincipal() {
        directions.clear();
        model.retourMenu();
    }
}
