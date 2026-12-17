package fr.polytech.jeu.model;

/**
 * Pomme : passer dessus la met dans la réserve du joueur ; on la mange plus
 * tard (touche G) pour regagner un cœur.
 */
public class Pomme extends Element {
    private boolean ramassee;

    public Pomme(int x, int y) {
        super(x, y);
    }

    public boolean estRamassee() {
        return ramassee;
    }

    void setRamassee(boolean ramassee) {
        this.ramassee = ramassee;
    }

    @Override
    public boolean estBloquant() {
        return false;
    }

    @Override
    public String toString() {
        return ramassee ? " " : "o";
    }
}
