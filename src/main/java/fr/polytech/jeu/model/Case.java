package fr.polytech.jeu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class Case {
    private final List<Element> elements = new ArrayList<>(2);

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

    /**
     * Vrai si un élément de la case bloque le passage. {@code coucheActive}
     * décide des blocs de couche ; null = on ignore les blocs de couche.
     */
    public boolean estBloquante(Couche coucheActive) {
        for (Element e : elements) {
            if (e.estBloquant(coucheActive)) {
                return true;
            }
        }
        return false;
    }

    /** Vrai si la case contient une branche ou un nuage (praticable avec la marche des rêves). */
    public boolean estPlateforme() {
        for (Element e : elements) {
            if (e instanceof Decor d && d.getType().estPlateforme()) {
                return true;
            }
        }
        return false;
    }

    /** Vrai si la case contient des pics. */
    public boolean estDangereuse() {
        for (Element e : elements) {
            if (e instanceof Decor d && d.getType().estDangereux()) {
                return true;
            }
        }
        return false;
    }

    public boolean contientNuageMobile() {
        return contient(NuageMobile.class);
    }

    /** Le décor de la case, ou null s'il n'y en a pas. */
    public TypeDecor getTypeDecor() {
        for (Element e : elements) {
            if (e instanceof Decor d) {
                return d.getType();
            }
        }
        return null;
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
