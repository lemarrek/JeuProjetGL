package fr.polytech.jeu.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public class Joueur extends Personnage {
    public static final int VIE_INITIALE = 3;
    public static final int HAUTEUR_SAUT = 2;

    private Direction regard = Direction.DROITE;
    private EtatJoueur etat = EtatJoueur.AU_SOL;
    private int monteeRestante = 0;

    private final EnumSet<Capacite> capacites = EnumSet.noneOf(Capacite.class);
    private boolean marcheDesRevesActive = false;

    public Joueur(int x, int y) {
        super(x, y, VIE_INITIALE);
    }

    public Direction getRegard() {
        return regard;
    }

    void setRegard(Direction regard) {
        this.regard = regard;
    }

    public EtatJoueur getEtat() {
        return etat;
    }

    void setEtat(EtatJoueur etat) {
        this.etat = etat;
    }

    int getMonteeRestante() {
        return monteeRestante;
    }

    void setMonteeRestante(int monteeRestante) {
        this.monteeRestante = monteeRestante;
    }

    public boolean possede(Capacite capacite) {
        return capacites.contains(capacite);
    }

    public Set<Capacite> getCapacites() {
        return Collections.unmodifiableSet(capacites);
    }

    /** Le joueur reçoit une capacité ; la marche des rêves est activée d'office. */
    void obtenir(Capacite capacite) {
        capacites.add(capacite);
        if (capacite == Capacite.MARCHE_DES_REVES) {
            marcheDesRevesActive = true;
        }
    }

    public boolean possedeMarcheDesReves() {
        return possede(Capacite.MARCHE_DES_REVES);
    }

    public boolean estMarcheDesRevesActive() {
        return possedeMarcheDesReves() && marcheDesRevesActive;
    }

    /** Active / désactive la marche des rêves (si le joueur la possède). */
    void basculerMarcheDesReves() {
        if (possedeMarcheDesReves()) {
            marcheDesRevesActive = !marcheDesRevesActive;
        }
    }

    // ---- utilisés par les instantanés du modèle ----

    int capacitesMasque() {
        int masque = 0;
        for (Capacite c : capacites) {
            masque |= 1 << c.ordinal();
        }
        return masque;
    }

    void setCapacitesMasque(int masque) {
        capacites.clear();
        for (Capacite c : Capacite.values()) {
            if ((masque & (1 << c.ordinal())) != 0) {
                capacites.add(c);
            }
        }
    }

    boolean marcheDesRevesActiveBrute() {
        return marcheDesRevesActive;
    }

    void setMarcheDesRevesActiveBrute(boolean active) {
        this.marcheDesRevesActive = active;
    }

    @Override
    public String toString() {
        return "J";
    }
}
