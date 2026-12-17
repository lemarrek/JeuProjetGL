package fr.polytech.jeu.view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Petites particules (poussière, étincelles, fumée) pour les ères HD. Coordonnées en pixels du monde. */
public final class Particules {

    private static final int MAX = 600;

    private static final class Particule {
        double x, y, vx, vy, vie, duree, taille, gravite;
        Color couleur;
        boolean lumineuse;
    }

    private final List<Particule> liste = new ArrayList<>();
    private final Random hasard = new Random(7);

    public void vider() {
        liste.clear();
    }

    public int nombre() {
        return liste.size();
    }

    /** Émet {@code n} particules autour de (x, y). */
    public void emettre(double x, double y, int n, Color couleur, double vitesse, double duree,
                        double taille, double gravite, boolean lumineuse) {
        for (int i = 0; i < n && liste.size() < MAX; i++) {
            Particule p = new Particule();
            double angle = hasard.nextDouble() * Math.PI * 2;
            double v = vitesse * (0.4 + 0.6 * hasard.nextDouble());
            p.x = x;
            p.y = y;
            p.vx = Math.cos(angle) * v;
            p.vy = Math.sin(angle) * v - vitesse * 0.3;
            p.duree = duree * (0.6 + 0.4 * hasard.nextDouble());
            p.vie = p.duree;
            p.taille = taille * (0.6 + 0.6 * hasard.nextDouble());
            p.gravite = gravite;
            p.couleur = couleur;
            p.lumineuse = lumineuse;
            liste.add(p);
        }
    }

    /** Une particule d'ambiance qui flotte lentement vers le haut. */
    public void flotter(double x, double y, Color couleur, double taille, double duree) {
        if (liste.size() >= MAX) {
            return;
        }
        Particule p = new Particule();
        p.x = x;
        p.y = y;
        p.vx = (hasard.nextDouble() - 0.5) * 12;
        p.vy = -8 - hasard.nextDouble() * 14;
        p.duree = duree;
        p.vie = duree;
        p.taille = taille;
        p.couleur = couleur;
        p.lumineuse = true;
        liste.add(p);
    }

    public double hasard() {
        return hasard.nextDouble();
    }

    public void avancer(double dt) {
        Iterator<Particule> it = liste.iterator();
        while (it.hasNext()) {
            Particule p = it.next();
            p.vie -= dt;
            if (p.vie <= 0) {
                it.remove();
                continue;
            }
            p.vy += p.gravite * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        }
    }

    public void dessiner(Graphics2D g) {
        Composite avant = g.getComposite();
        for (Particule p : liste) {
            float alpha = (float) Math.max(0, Math.min(1, p.vie / p.duree));
            double t = p.taille * (p.lumineuse ? 0.6 + 0.4 * alpha : 1);
            if (p.lumineuse) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * 0.25f));
                g.setColor(p.couleur);
                g.fill(new Ellipse2D.Double(p.x - t * 1.8, p.y - t * 1.8, t * 3.6, t * 3.6));
            }
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g.setColor(p.couleur);
            g.fill(new Ellipse2D.Double(p.x - t / 2, p.y - t / 2, t, t));
        }
        g.setComposite(avant);
    }
}
