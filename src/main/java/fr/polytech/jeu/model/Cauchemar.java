package fr.polytech.jeu.model;

/**
 * Ennemi flottant qui patrouille horizontalement et fait demi-tour contre les
 * obstacles. Toucher un cauchemar coûte un point de vie ; lui tomber dessus le
 * dissipe.
 */
public class Cauchemar extends Personnage {
    private Direction direction = Direction.GAUCHE;
    private int compteur;

    public Cauchemar(int x, int y) {
        super(x, y, 1);
    }

    public Direction getDirection() {
        return direction;
    }

    void setDirection(Direction direction) {
        this.direction = direction;
    }

    int getCompteur() {
        return compteur;
    }

    void setCompteur(int compteur) {
        this.compteur = compteur;
    }

    void setVivant(boolean vivant) {
        setPointsDeVie(vivant ? 1 : 0);
    }

    @Override
    public String toString() {
        return estVivant() ? "M" : " ";
    }
}
