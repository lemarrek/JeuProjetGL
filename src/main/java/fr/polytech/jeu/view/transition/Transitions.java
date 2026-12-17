package fr.polytech.jeu.view.transition;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.view.Courbes;

/** Les transitions du jeu, de la plus brute à la plus douce. */
public final class Transitions {

    private Transitions() {
    }

    /** La transition qui fait entrer dans un niveau de l'ère donnée. */
    public static Transition versEre(Ere ere) {
        return switch (ere) {
            case TERMINAL -> new CoupureSeche();
            case FORMES -> new EcranNoir();
            case PIXEL_8 -> new RideauDeBlocs();
            case PIXEL_16 -> new Mosaique();
            case PRERENDU -> new Iris();
            case CARTOON -> new FonduZoom();
            case REVE -> new Plongee();
        };
    }

    /** Après le dernier niveau : long fondu au blanc (le réveil). */
    public static Transition fin() {
        return new FonduBlanc();
    }

    /** Pour l'écran d'accueil : un trait balaie l'écran, l'ancienne ère à droite, la nouvelle à gauche. */
    public static Transition balayage() {
        return new Balayage();
    }

    // ------------------------------------------------------------------

    static void image(Graphics2D g, BufferedImage img) {
        if (img != null) {
            g.drawImage(img, 0, 0, null);
        }
    }

    static void noir(Graphics2D g, ContexteTransition c) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, c.largeur(), c.hauteur());
    }

    /** Image agrandie ou réduite autour d'un point, avec une opacité. */
    static void imageZoomee(Graphics2D g, BufferedImage img, double zoom, Point2D centre, float opacite) {
        if (img == null) {
            return;
        }
        Graphics2D z = (Graphics2D) g.create();
        z.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        z.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, opacite))));
        AffineTransform t = new AffineTransform();
        t.translate(centre.getX(), centre.getY());
        t.scale(zoom, zoom);
        t.translate(-centre.getX(), -centre.getY());
        z.drawImage(img, t, null);
        z.dispose();
    }

    static void voile(Graphics2D g, ContexteTransition c, Color couleur, double opacite) {
        Composite avant = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Courbes.borner(opacite)));
        g.setColor(couleur);
        g.fillRect(0, 0, c.largeur(), c.hauteur());
        g.setComposite(avant);
    }

    // ------------------------------------------------------------------

    /** Rien : l'image change d'un coup. */
    static final class CoupureSeche implements Transition {
        @Override
        public double duree() {
            return 0;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            image(g, apres);
        }
    }

    /** Écran noir, le nom du niveau clignote, puis l'image change d'un coup. */
    static final class EcranNoir implements Transition {
        @Override
        public double duree() {
            return 1.2;
        }

        @Override
        public int imagesParSeconde() {
            return 8;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            if (t < 0.12) {
                image(g, avant);
                return;
            }
            if (t >= 0.9) {
                image(g, apres);
                return;
            }
            noir(g, c);
            if (((int) (t * 12)) % 2 == 0) {
                Font f = new Font(Font.MONOSPACED, Font.BOLD, Math.max(16, c.hauteur() / 18));
                g.setFont(f);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
                FontMetrics fm = g.getFontMetrics();
                String texte = c.titre().toUpperCase();
                g.setColor(Color.WHITE);
                g.drawString(texte, (c.largeur() - fm.stringWidth(texte)) / 2, c.hauteur() / 2);
            }
        }
    }

    /** Un rideau de gros blocs recouvre l'écran colonne par colonne, puis découvre le niveau suivant. */
    static final class RideauDeBlocs implements Transition {
        @Override
        public double duree() {
            return 1.0;
        }

        @Override
        public int imagesParSeconde() {
            return 12;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            int bloc = Math.max(8, c.hauteur() / 15);
            int colonnes = (c.largeur() + bloc - 1) / bloc;
            int lignes = (c.hauteur() + bloc - 1) / bloc;
            g.setColor(Color.BLACK);
            if (t < 0.5) {
                image(g, avant);
                double p = t / 0.5;
                for (int i = 0; i < colonnes; i++) {
                    for (int j = 0; j < lignes; j++) {
                        // la colonne se remplit de haut en bas, en décalé
                        if (p * (colonnes + lignes) > i + j) {
                            g.fillRect(i * bloc, j * bloc, bloc, bloc);
                        }
                    }
                }
            } else {
                image(g, apres);
                double p = (t - 0.5) / 0.5;
                for (int i = 0; i < colonnes; i++) {
                    for (int j = 0; j < lignes; j++) {
                        if (p * (colonnes + lignes) <= i + j) {
                            g.fillRect(i * bloc, j * bloc, bloc, bloc);
                        }
                    }
                }
            }
        }
    }

    /** Effet mosaïque des consoles 16-bit : l'image se pixelise, puis la suivante se dé-pixelise. */
    static final class Mosaique implements Transition {
        private BufferedImage petite;

        @Override
        public double duree() {
            return 1.1;
        }

        @Override
        public int imagesParSeconde() {
            return 20;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            BufferedImage img = t < 0.5 ? avant : apres;
            double p = t < 0.5 ? t / 0.5 : 1 - (t - 0.5) / 0.5;
            int facteur = 1 + (int) Math.round(p * 31);
            if (img == null) {
                return;
            }
            if (facteur <= 1) {
                image(g, img);
                return;
            }
            int l = Math.max(1, c.largeur() / facteur);
            int h = Math.max(1, c.hauteur() / facteur);
            if (petite == null || petite.getWidth() != l || petite.getHeight() != h) {
                petite = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB);
            }
            Graphics2D gp = petite.createGraphics();
            gp.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gp.drawImage(img, 0, 0, l, h, null);
            gp.dispose();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(petite, 0, 0, c.largeur(), c.hauteur(), null);
            voile(g, c, Color.BLACK, p * 0.35);
        }
    }

    /** Un cercle se referme sur le joueur, puis s'ouvre sur sa nouvelle position. */
    static final class Iris implements Transition {
        @Override
        public double duree() {
            return 1.2;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            noir(g, c);
            double rayonMax = Math.hypot(c.largeur(), c.hauteur());
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (t < 0.45) {
                double r = rayonMax * (1 - Courbes.entreeSortie(t / 0.45));
                cercle(g, avant, c.joueurAvant(), r);
            } else if (t > 0.55) {
                double r = rayonMax * Courbes.entreeSortie((t - 0.55) / 0.45);
                cercle(g, apres, c.joueurApres(), r);
            }
        }

        private static void cercle(Graphics2D g, BufferedImage img, Point2D centre, double r) {
            if (img == null || r <= 0.5) {
                return;
            }
            Graphics2D gc = (Graphics2D) g.create();
            gc.clip(new Ellipse2D.Double(centre.getX() - r, centre.getY() - r, 2 * r, 2 * r));
            gc.drawImage(img, 0, 0, null);
            gc.dispose();
        }
    }

    /** Fondu enchaîné avec un léger zoom. */
    static final class FonduZoom implements Transition {
        @Override
        public double duree() {
            return 1.1;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            double e = Courbes.entreeSortie(t);
            Point2D centre = new Point2D.Double(c.largeur() / 2.0, c.hauteur() / 2.0);
            noir(g, c);
            imageZoomee(g, avant, 1 + 0.08 * e, c.joueurAvant() != null ? c.joueurAvant() : centre, 1f);
            imageZoomee(g, apres, 1.08 - 0.08 * e, c.joueurApres() != null ? c.joueurApres() : centre, (float) e);
        }
    }

    /** On plonge dans la porte : zoom, flou, flash blanc, puis le nouveau niveau apparaît dans la lumière. */
    static final class Plongee implements Transition {
        private BufferedImage flou;
        /** Petites images réutilisées d'une image à l'autre (une par force de flou). */
        private final BufferedImage[] petites = new BufferedImage[10];

        @Override
        public double duree() {
            return 1.8;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            Point2D porte = c.porte() != null ? c.porte() : new Point2D.Double(c.largeur() / 2.0, c.hauteur() / 2.0);
            if (t < 0.5) {
                double p = Courbes.entree(t / 0.5);
                BufferedImage img = floue(avant, 1 + (int) (p * 7), c);
                noir(g, c);
                imageZoomee(g, img, 1 + 3.5 * p, porte, 1f);
                voile(g, c, Color.WHITE, p);
            } else {
                double p = Courbes.sortie((t - 0.5) / 0.5);
                Point2D centre = c.joueurApres() != null ? c.joueurApres()
                    : new Point2D.Double(c.largeur() / 2.0, c.hauteur() / 2.0);
                noir(g, c);
                imageZoomee(g, apres, 1.15 - 0.15 * p, centre, 1f);
                voile(g, c, Color.WHITE, 1 - p);
            }
        }

        /** Flou rapide : on réduit l'image puis on la ré-agrandit en bilinéaire. */
        private BufferedImage floue(BufferedImage img, int force, ContexteTransition c) {
            if (img == null || force <= 1) {
                return img;
            }
            int l = Math.max(1, c.largeur() / force);
            int h = Math.max(1, c.hauteur() / force);
            BufferedImage petite = petites[force];
            if (petite == null || petite.getWidth() != l || petite.getHeight() != h) {
                petite = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB);
                petites[force] = petite;
            }
            Graphics2D gp = petite.createGraphics();
            gp.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gp.drawImage(img, 0, 0, l, h, null);
            gp.dispose();
            if (flou == null || flou.getWidth() != c.largeur() || flou.getHeight() != c.hauteur()) {
                flou = new BufferedImage(c.largeur(), c.hauteur(), BufferedImage.TYPE_INT_RGB);
            }
            Graphics2D gf = flou.createGraphics();
            gf.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gf.drawImage(petite, 0, 0, c.largeur(), c.hauteur(), null);
            gf.dispose();
            return flou;
        }
    }

    /** Fondu au blanc (fin du jeu). */
    static final class FonduBlanc implements Transition {
        @Override
        public double duree() {
            return 2.2;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            image(g, avant);
            voile(g, c, Color.WHITE, Courbes.entreeSortie(t));
        }
    }

    /** Balayage vertical lumineux (teaser de l'accueil). */
    static final class Balayage implements Transition {
        @Override
        public double duree() {
            return 0.7;
        }

        @Override
        public void dessiner(Graphics2D g, BufferedImage avant, BufferedImage apres, double t, ContexteTransition c) {
            double x = Courbes.entreeSortie(t) * c.largeur();
            image(g, avant);
            Graphics2D gc = (Graphics2D) g.create();
            gc.clipRect(0, 0, (int) Math.round(x), c.hauteur());
            image(gc, apres);
            gc.dispose();
            Composite composite = g.getComposite();
            for (int i = 0; i < 6; i++) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f - i * 0.08f));
                g.setColor(new Color(255, 255, 255));
                g.fillRect((int) Math.round(x) - i * 2 - 1, 0, 2 + i * 4, c.hauteur());
            }
            g.setComposite(composite);
        }
    }
}
