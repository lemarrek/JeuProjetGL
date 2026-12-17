package fr.polytech.jeu.view.transition;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Passage animé d'une image (fin du niveau) à une autre (début du suivant),
 * patron Stratégie. Plus on avance dans le jeu, plus la transition est fine
 * (gros blocs → pixels → continu) et fluide (10 images/s → 60 images/s).
 */
public interface Transition {

    /** Durée en secondes. */
    double duree();

    /** Cadence de l'animation : les transitions rétro sont volontairement saccadées. */
    default int imagesParSeconde() {
        return 60;
    }

    /**
     * @param avant dernière image du niveau terminé
     * @param apres première image du niveau suivant (null s'il n'y en a pas)
     * @param t avancement entre 0 et 1
     */
    void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition contexte);
}
