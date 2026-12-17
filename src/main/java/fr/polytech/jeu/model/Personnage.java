package fr.polytech.jeu.model;


public abstract class Personnage extends Element {
    private final int pointsDeVieMax;
    private int pointsDeVie;

    protected Personnage(int x, int y, int pointsDeVie) {
        super(x, y);
        this.pointsDeVieMax = pointsDeVie;
        this.pointsDeVie = pointsDeVie;
    }

    public int getPointsDeVie() {
        return pointsDeVie;
    }

    public int getPointsDeVieMax() {
        return pointsDeVieMax;
    }

    void setPointsDeVie(int pointsDeVie) {
        this.pointsDeVie = Math.max(0, Math.min(pointsDeVieMax, pointsDeVie));
    }

    public boolean estVivant() {
        return pointsDeVie > 0;
    }

    public void subirDegats(int degats) {
        pointsDeVie = Math.max(0, pointsDeVie - degats);
    }

    @Override
    public boolean estBloquant() {
        return false;
    }
}
