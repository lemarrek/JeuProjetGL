package fr.polytech.jeu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class Case {
    private final List<Element> elements = new ArrayList<>();

    void ajouter(Element e) {
        elements.add(e);
    }

    void retirer(Element e) {
        elements.remove(e);
    }

    public List<Element> getElements() {
        return Collections.unmodifiableList(elements);
    }

    public boolean estVide() {
        return elements.isEmpty();
    }

    public boolean estBloquante() {
        for (Element e : elements) {
            if (e.estBloquant()) {
                return true;
            }
        }
        return false;
    }

    /** Vrai si la case contient une branche ou un nuage (praticable avec la marche des rêves). */
    public boolean estPlateforme() {
        for (Element e : elements) {
            if (e instanceof Decor && ((Decor) e).getType().estPlateforme()) {
                return true;
            }
        }
        return false;
    }

    public boolean contient(Class<? extends Element> type) {
        for (Element e : elements) {
            if (type.isInstance(e)) {
                return true;
            }
        }
        return false;
    }
}
