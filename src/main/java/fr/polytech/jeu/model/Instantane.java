package fr.polytech.jeu.model;

import java.util.Arrays;

/**
 * Photographie compacte de tout ce qui bouge dans un niveau (joueur, couche,
 * fragments, checkpoint, cauchemars, nuages mobiles). Sert à explorer
 * automatiquement les niveaux pour vérifier qu'ils sont faisables.
 */
final class Instantane {
    private final int[] donnees;

    Instantane(int[] donnees) {
        this.donnees = donnees;
    }

    int[] donnees() {
        return donnees;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Instantane autre && Arrays.equals(donnees, autre.donnees);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(donnees);
    }
}
