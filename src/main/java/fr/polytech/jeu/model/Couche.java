package fr.polytech.jeu.model;

/**
 * Les deux couches du rêve du dernier niveau : les blocs « a » n'existent que
 * dans la couche A, les blocs « b » que dans la couche B.
 */
public enum Couche {
    A,
    B;

    public Couche autre() {
        return this == A ? B : A;
    }
}
