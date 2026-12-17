package fr.polytech.jeu.model;

/** Fragment de rêve à ramasser : la porte reste scellée tant qu'il en reste. */
public class Fragment extends Element {
    private boolean ramasse;

    public Fragment(int x, int y) {
        super(x, y);
    }

    public boolean estRamasse() {
        return ramasse;
    }

    void setRamasse(boolean ramasse) {
        this.ramasse = ramasse;
    }

    @Override
    public boolean estBloquant() {
        return false;
    }

    @Override
    public String toString() {
        return ramasse ? " " : "*";
    }
}
