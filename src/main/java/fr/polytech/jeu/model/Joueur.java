package fr.polytech.jeu.model;

public class Joueur extends Personnage {
    private static final int VIE_INITIALE = 3;

    private Direction regard = Direction.DROITE;
    private EtatJoueur etat = EtatJoueur.AU_SOL;
    private int monteeRestante = 0; 
    public static final int HAUTEUR_SAUT = 2;

    /** Capacité donnée par le bot : marcher sur les branches et les nuages. */
    private boolean possedeMarcheDesReves = false;
    private boolean marcheDesRevesActive = false;

    public Joueur(int x, int y) {
        super(x, y, VIE_INITIALE);
    }

    public Direction getRegard() {
        return regard;
    }

    public void setRegard(Direction regard) {
        this.regard = regard;
    }

    public void setEtat(EtatJoueur etat) {
        this.etat = etat;
    }

    int getMonteeRestante() {
        return monteeRestante;
    }

     void setMonteeRestante(int monteeRestante) {
        this.monteeRestante = monteeRestante;
    }

    public EtatJoueur getEtat(){
        return etat;
    }

    public boolean possedeMarcheDesReves() {
        return possedeMarcheDesReves;
    }

    public boolean estMarcheDesRevesActive() {
        return possedeMarcheDesReves && marcheDesRevesActive;
    }

    /** Appelé par le bot : le joueur reçoit la capacité, activée d'office. */
    void obtenirMarcheDesReves() {
        possedeMarcheDesReves = true;
        marcheDesRevesActive = true;
    }

    /** Active / désactive la capacité (si le joueur la possède). */
    void basculerMarcheDesReves() {
        if (possedeMarcheDesReves) {
            marcheDesRevesActive = !marcheDesRevesActive;
        }
    }

    @Override
    public String toString() {
        return "J";
    }
}
