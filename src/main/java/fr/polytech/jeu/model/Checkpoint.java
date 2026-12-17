package fr.polytech.jeu.model;

/** Point de sauvegarde : après un dégât, le joueur réapparaît sur le dernier activé. */
public class Checkpoint extends Element {
    private boolean actif;

    public Checkpoint(int x, int y) {
        super(x, y);
    }

    public boolean estActif() {
        return actif;
    }

    void setActif(boolean actif) {
        this.actif = actif;
    }

    @Override
    public boolean estBloquant() {
        return false;
    }

    @Override
    public String toString() {
        return "C";
    }
}
