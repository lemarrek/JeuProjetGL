package fr.polytech.jeu.view.theme;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

import fr.polytech.jeu.model.Couche;
import fr.polytech.jeu.model.TypeDecor;
import fr.polytech.jeu.view.Ecran;
import fr.polytech.jeu.view.Pose;
import fr.polytech.jeu.view.Scene;

/**
 * Base des ères HD (niveaux 5 à 7) : tout est dessiné en formes vectorielles
 * lissées. La géométrie est commune ; chaque ère choisit sa palette
 * ({@link #couleur}) et sa façon de peindre une forme ({@link #remplir}) :
 * dégradé « 3D » en 32-bit, aplat + contour en cartoon, pastel lumineux en rêve.
 *
 * Si un fichier image existe pour un élément (voir docs/ASSETS.md), il est
 * utilisé à la place du dessin.
 */
public abstract class ThemeVectoriel extends Theme {

    /** Débord autorisé des tuiles sur les côtés exposés (touffes d'herbe, bosses des nuages). */
    private static final int MARGE = 10;

    /** Rôles de couleur de la palette. */
    protected enum Teinte {
        HERBE, HERBE_SOMBRE, TERRE, TERRE_SOMBRE, ROCHE, ROCHE_SOMBRE, TRONC, FEUILLE, FEUILLE_CLAIRE,
        NUAGE, NUAGE_OMBRE, PICS, PEAU, CHEVEUX, TSHIRT, PANTALON, CHAUSSURES, YEUX, JOUES,
        ROBE, BARBE, BATON, CRISTAL, OR, PORTAIL, PORTAIL_CLAIR, FRAGMENT, CAUCHEMAR, YEUX_CAUCHEMAR,
        LANTERNE, POMME, CONTOUR
    }

    protected ThemeVectoriel(BanqueImages images) {
        super(images);
    }

    protected abstract Color couleur(Teinte teinte);

    /** Peint une forme dans le style de l'ère (personnages et objets). */
    protected abstract void remplir(Graphics2D g, Shape forme, Color couleur);

    /** Contour d'une forme (seulement en cartoon). */
    protected void contour(Graphics2D g, Shape forme) {
    }

    /** Peint une tuile de décor : aplat + lumière sur le bord haut exposé, ombre sur le bord bas exposé. */
    protected void remplirTuile(Graphics2D g, Shape forme, Color couleur, int masque) {
        g.setColor(couleur);
        g.fill(forme);
        Shape clipAvant = g.getClip();
        g.clip(forme);
        if ((masque & HAUT) == 0) {
            g.setColor(new Color(255, 255, 255, 55));
            g.fill(new Rectangle2D.Double(-MARGE, -MARGE, C + 2 * MARGE, MARGE + 5));
        }
        if ((masque & BAS) == 0) {
            g.setColor(new Color(0, 0, 0, 60));
            g.fill(new Rectangle2D.Double(-MARGE, C - 6, C + 2 * MARGE, MARGE + 6));
        }
        g.setClip(clipAvant);
        contour(g, forme);
    }

    /** Halo lumineux. */
    protected void lueur(Graphics2D g, double cx, double cy, double rayon, Color c, float intensite) {
        if (rayon <= 0) {
            return;
        }
        Color centre = new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.min(255, (int) (255 * intensite)));
        Color bord = new Color(c.getRed(), c.getGreen(), c.getBlue(), 0);
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, (float) rayon,
            new float[] {0f, 1f}, new Color[] {centre, bord}));
        g.fill(new Ellipse2D.Double(cx - rayon, cy - rayon, rayon * 2, rayon * 2));
    }

    @Override
    public boolean lisse() {
        return true;
    }

    @Override
    public Mouvement mouvement() {
        return Mouvement.AMORTI;
    }

    @Override
    public boolean cameraAmortie() {
        return true;
    }

    @Override
    public boolean effets() {
        return true;
    }

    protected static Color clair(Color c, float t) {
        return PixelArt.melanger(c, Color.WHITE, t);
    }

    protected static Color sombre(Color c, float t) {
        return PixelArt.melanger(c, Color.BLACK, t);
    }

    protected static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    // ------------------------------------------------------------------
    // Fonds en parallaxe
    // ------------------------------------------------------------------

    /**
     * Dessine un plan de décor de 800×600 qui se répète horizontalement et
     * défile à {@code parallaxe} × la vitesse de la caméra. Calculé une fois.
     */
    protected void plan(Graphics2D g, String nom, double parallaxe, Scene s, Consumer<Graphics2D> peintre) {
        plan(g, nom, parallaxe, s, 0, Ecran.HAUTEUR, peintre);
    }

    /** Plan qui n'occupe que la bande {@code yHaut..yBas} de l'écran (moins de pixels à recopier). */
    protected void plan(Graphics2D g, String nom, double parallaxe, Scene s, double yHaut, double yBas,
                        Consumer<Graphics2D> peintre) {
        double decalage = -(((s.cameraX * parallaxe) % Ecran.LARGEUR) + Ecran.LARGEUR) % Ecran.LARGEUR;
        BufferedImage fichier = images.image(ere(), nom);
        if (fichier != null) {
            dessinerImage(g, fichier, decalage, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
            dessinerImage(g, fichier, decalage + Ecran.LARGEUR, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
            return;
        }
        // le premier plan (ciel, fixe) est opaque : sa copie est encore plus rapide
        dessinerBande(g, ere() + "/plan/" + nom, parallaxe == 0, decalage, parallaxe != 0, yHaut, yBas, peintre);
    }

    /** Ligne de crête raccordable : somme de sinus dont les périodes divisent 800. */
    protected static Path2D.Double crete(double base, double[] amplitudes, int[] frequences, double phase) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(0, Ecran.HAUTEUR);
        for (int x = 0; x <= Ecran.LARGEUR; x += 4) {
            double a = 2 * Math.PI * x / Ecran.LARGEUR;
            double y = base;
            for (int i = 0; i < amplitudes.length; i++) {
                y -= amplitudes[i] * Math.sin(a * frequences[i] + phase * (i + 1));
            }
            p.lineTo(x, y);
        }
        p.lineTo(Ecran.LARGEUR, Ecran.HAUTEUR);
        p.closePath();
        return p;
    }

    // ------------------------------------------------------------------
    // Décor (tuiles calculées une fois par forme de voisinage)
    // ------------------------------------------------------------------

    private static String nomFichier(TypeDecor type) {
        return switch (type) {
            case MUR -> "sol";
            case ROCHER -> "rocher";
            case ARBRE -> "tronc";
            case FEUILLE -> "feuillage";
            case NUAGE -> "nuage";
            case PICS -> "pics";
            default -> null;
        };
    }

    @Override
    public void dessinerDecor(Graphics2D g, TypeDecor type, int masque, int x, int y, Scene s) {
        String nom = nomFichier(type);
        if (nom != null) {
            BufferedImage[] fichier = images.planche(ere(), nom);
            if (fichier != null) {
                int i = type == TypeDecor.MUR && (masque & HAUT) != 0 && fichier.length > 1 ? 1 : 0;
                dessinerImage(g, fichier[i], x * C, y * C, C, C);
                return;
            }
        }
        boolean actif = type.getCouche() == null || type.getCouche() == s.couche;
        int variante = (x * 7 + y * 13) % 3;
        // la tuile est calculée une fois à sa taille exacte en pixels réels, puis recopiée telle quelle
        java.awt.Rectangle r = pixels(g, x * C - MARGE, y * C - MARGE, C + 2 * MARGE, C + 2 * MARGE);
        if (r == null || r.width <= 0 || r.height <= 0) {
            return;
        }
        String cle = ere() + "/tuile/" + type + "/" + masque + "/" + actif + "/" + variante + "@" + r.width + "x" + r.height;
        BufferedImage tuile = images.derivee(cle, () -> {
            BufferedImage img = new BufferedImage(r.width, r.height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gt = img.createGraphics();
            preparer(gt);
            double ex = r.width / (double) (C + 2 * MARGE);
            double ey = r.height / (double) (C + 2 * MARGE);
            gt.scale(ex, ey);
            gt.translate(MARGE, MARGE);
            // côtés reliés : on déborde d'un pixel réel sur la voisine pour qu'aucun liseré n'apparaisse
            double px = 1 / ex;
            double py = 1 / ey;
            double x0 = (masque & GAUCHE) != 0 ? -px : -MARGE;
            double y0 = (masque & HAUT) != 0 ? -py : -MARGE;
            double x1 = (masque & DROITE) != 0 ? C + px : C + MARGE;
            double y1 = (masque & BAS) != 0 ? C + py : C + MARGE;
            gt.clip(new Rectangle2D.Double(x0, y0, x1 - x0, y1 - y0));
            peindreTuile(gt, type, masque, actif, variante);
            gt.dispose();
            return img;
        });
        copierPixels(g, tuile, r);
    }

    /** Rectangle arrondi qui déborde sur les côtés reliés : les cases voisines se fondent en une seule forme. */
    protected static Shape formeReliee(int masque, double rayon) {
        double e = rayon + 3;
        double x0 = (masque & GAUCHE) != 0 ? -e : 0;
        double y0 = (masque & HAUT) != 0 ? -e : 0;
        double x1 = (masque & DROITE) != 0 ? C + e : C;
        double y1 = (masque & BAS) != 0 ? C + e : C;
        return new RoundRectangle2D.Double(x0, y0, x1 - x0, y1 - y0, rayon * 2, rayon * 2);
    }

    protected void peindreTuile(Graphics2D g, TypeDecor type, int masque, boolean actif, int variante) {
        switch (type) {
            case MUR -> tuileSol(g, masque, variante);
            case ROCHER -> {
                Shape roche = formeReliee(masque, 11);
                remplirTuile(g, roche, couleur(Teinte.ROCHE), masque);
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(couleur(Teinte.ROCHE_SOMBRE));
                double d = variante * 5;
                g.draw(new Line2D.Double(10 + d, 12, 17 + d, 19));
                g.draw(new Line2D.Double(17 + d, 19, 14 + d, 27));
                g.draw(new Line2D.Double(26 - d, 25, 31 - d, 30));
            }
            case ARBRE -> {
                double haut = (masque & HAUT) != 0 ? -6 : 0;
                double bas = (masque & BAS) != 0 ? C + 6 : C;
                Shape tronc = new RoundRectangle2D.Double(13, haut, 14, bas - haut, 6, 6);
                remplirTuile(g, tronc, couleur(Teinte.TRONC), masque | HAUT | BAS);
                g.setColor(sombre(couleur(Teinte.TRONC), 0.3f));
                g.setStroke(new BasicStroke(1.4f));
                g.draw(new Line2D.Double(18, haut + 4, 17, bas - 4));
                g.draw(new Line2D.Double(23, haut + 8, 23.5, bas - 10));
                if ((masque & BAS) == 0) {
                    Path2D.Double racines = new Path2D.Double();
                    racines.moveTo(8, C);
                    racines.quadTo(13, C - 4, 14, C - 12);
                    racines.lineTo(26, C - 12);
                    racines.quadTo(27, C - 4, 32, C);
                    racines.closePath();
                    remplirTuile(g, racines, couleur(Teinte.TRONC), masque | HAUT);
                }
            }
            case FEUILLE -> bouffant(g, masque, couleur(Teinte.FEUILLE), couleur(Teinte.FEUILLE_CLAIRE), 15, 7, variante);
            case NUAGE -> bouffant(g, masque, couleur(Teinte.NUAGE), couleur(Teinte.NUAGE_OMBRE), 16, 9, variante);
            case PICS -> {
                for (int i = 0; i < 3; i++) {
                    double x0 = 1 + i * 12.7;
                    Path2D.Double pic = new Path2D.Double();
                    pic.moveTo(x0, C);
                    pic.lineTo(x0 + 6.3, C * 0.28);
                    pic.lineTo(x0 + 12.6, C);
                    pic.closePath();
                    remplir(g, pic, couleur(Teinte.PICS));
                    contour(g, pic);
                }
            }
            case BLOC_A, BLOC_B -> tuileBloc(g, type.getCouche(), masque, actif);
        }
    }

    private void tuileSol(Graphics2D g, int masque, int variante) {
        Shape terre = formeReliee(masque, 9);
        remplirTuile(g, terre, couleur(Teinte.TERRE), masque);
        g.setColor(couleur(Teinte.TERRE_SOMBRE));
        for (int i = 0; i < 3; i++) {
            double px = 6 + bruit(variante, i) * 26;
            double py = 15 + bruit(i, variante + 4) * 20;
            g.fill(new Ellipse2D.Double(px, py, 4 + i % 2 * 2, 3));
        }
        if ((masque & HAUT) == 0) {
            Area herbe = new Area(new Rectangle2D.Double((masque & GAUCHE) != 0 ? -12 : 0, 0,
                C + ((masque & GAUCHE) != 0 ? 12 : 0) + ((masque & DROITE) != 0 ? 12 : 0), 11));
            for (int i = 0; i < 4; i++) {
                double bx = 2 + i * 12 + variante * 2;
                herbe.add(new Area(new Ellipse2D.Double(bx - 4, -4, 9, 10)));
            }
            herbe.intersect(new Area(new RoundRectangle2D.Double((masque & GAUCHE) != 0 ? -20 : 0, -8,
                C + ((masque & GAUCHE) != 0 ? 20 : 0) + ((masque & DROITE) != 0 ? 20 : 0), 30, 18, 18)));
            remplirTuile(g, herbe, couleur(Teinte.HERBE), masque | BAS);
            Area liseret = new Area(new Rectangle2D.Double(-12, 10, C + 24, 2.5));
            liseret.intersect(herbe);
            g.setColor(couleur(Teinte.HERBE_SOMBRE));
            g.fill(liseret);
        }
    }

    private void bouffant(Graphics2D g, int masque, Color couleur, Color detail, double rayon, double bosse, int variante) {
        Area forme = new Area(formeReliee(masque, rayon));
        if ((masque & HAUT) == 0) {
            for (int i = 0; i < 3; i++) {
                double bx = 7 + i * 13 + (variante - 1) * 1.5;
                forme.add(new Area(new Ellipse2D.Double(bx - bosse, -bosse * 0.55, bosse * 2, bosse * 2)));
            }
        }
        remplirTuile(g, forme, couleur, masque);
        g.setColor(alpha(detail, 140));
        for (int i = 0; i < 2; i++) {
            double px = 8 + bruit(variante + 3, i) * 22;
            double py = 14 + bruit(i + 5, variante) * 16;
            g.fill(new Ellipse2D.Double(px, py, 7, 5));
        }
    }

    private void tuileBloc(Graphics2D g, Couche couche, int masque, boolean actif) {
        Color c = PixelArt.couleurCouche(couche);
        if (actif) {
            Shape bloc = formeReliee(masque, 6);
            remplirTuile(g, bloc, PixelArt.melanger(couleur(Teinte.TERRE), c, 0.55f), masque);
            g.setColor(alpha(clair(c, 0.5f), 200));
            if (couche == Couche.A) {
                g.fill(new Rectangle2D.Double(16, 16, 8, 8));
            } else {
                g.fill(new Ellipse2D.Double(15, 15, 10, 10));
            }
        } else {
            g.setColor(alpha(c, 130));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {5f, 5f}, 0f));
            g.draw(new RoundRectangle2D.Double(3, 3, C - 6, C - 6, 8, 8));
            g.setColor(alpha(c, 30));
            g.fill(new RoundRectangle2D.Double(3, 3, C - 6, C - 6, 8, 8));
        }
    }

    // ------------------------------------------------------------------
    // Objets et personnages (dessinés à chaque image)
    // ------------------------------------------------------------------

    /** Image d'animation tirée d'un fichier de l'ère, ou null. */
    private BufferedImage imageAnimee(String nom, double temps, double ips) {
        BufferedImage[] p = images.planche(ere(), nom);
        return p == null ? null : p[(int) (temps * ips) % p.length];
    }

    @Override
    public void dessinerLueur(Graphics2D g, int x, int y, Scene s) {
        Composite avant = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        g.setColor(new Color(190, 235, 255));
        g.fill(new RoundRectangle2D.Double(x * C + 3, y * C - 3, C - 6, 4, 4, 4));
        g.setComposite(avant);
    }

    @Override
    public void dessinerPorte(Graphics2D g, int x, int y, boolean ouverte, Scene s) {
        BufferedImage img = imageAnimee("porte", s.temps, 6);
        double px = x * C;
        double py = y * C;
        if (ouverte) {
            lueur(g, px + 20, py + 22, 34, couleur(Teinte.PORTAIL_CLAIR), 0.45f);
        }
        if (img != null) {
            dessinerImage(g, img, px, py, C, C);
        } else {
            Area cadre = new Area(new Rectangle2D.Double(px + 5, py + 16, 30, 24));
            cadre.add(new Area(new Ellipse2D.Double(px + 5, py + 2, 30, 30)));
            remplir(g, cadre, couleur(Teinte.OR));
            contour(g, cadre);
            Area interieur = new Area(new Rectangle2D.Double(px + 9, py + 17, 22, 23));
            interieur.add(new Area(new Ellipse2D.Double(px + 9, py + 6, 22, 22)));
            if (ouverte) {
                remplir(g, interieur, couleur(Teinte.PORTAIL));
                Shape clip = g.getClip();
                g.clip(interieur);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int k = 0; k < 3; k++) {
                    double r = 3 + k * 4;
                    g.setColor(alpha(couleur(Teinte.PORTAIL_CLAIR), 220 - k * 50));
                    g.draw(new Arc2D.Double(px + 20 - r, py + 22 - r, r * 2, r * 2,
                        s.temps * 220 + k * 70, 230, Arc2D.OPEN));
                }
                g.setClip(clip);
            } else {
                remplir(g, interieur, new Color(44, 40, 60));
                Shape corps = new RoundRectangle2D.Double(px + 14, py + 22, 12, 10, 3, 3);
                g.setColor(couleur(Teinte.OR));
                g.setStroke(new BasicStroke(2.2f));
                g.draw(new Arc2D.Double(px + 16, py + 15, 8, 12, 0, 180, Arc2D.OPEN));
                remplir(g, corps, couleur(Teinte.OR));
            }
        }
    }

    @Override
    public void dessinerGuide(Graphics2D g, int x, int y, Scene s) {
        BufferedImage img = imageAnimee("guide", s.temps, 2);
        if (img != null) {
            dessinerImage(g, img, x * C, y * C, C, C);
            return;
        }
        Graphics2D h = (Graphics2D) g.create();
        h.translate(x * C + C / 2.0, y * C + C);
        h.translate(0, Math.sin(s.temps * 2.2) * 0.8);
        lueur(h, 12, -33, 9, couleur(Teinte.CRISTAL), 0.6f);
        h.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        h.setColor(couleur(Teinte.BATON));
        h.draw(new Line2D.Double(12, -31, 12, 0));
        Shape cristal = new Ellipse2D.Double(9, -36, 6, 6);
        remplir(h, cristal, couleur(Teinte.CRISTAL));
        Path2D.Double robe = new Path2D.Double();
        robe.moveTo(-11, 0);
        robe.lineTo(11, 0);
        robe.lineTo(6, -20);
        robe.lineTo(-6, -20);
        robe.closePath();
        remplir(h, robe, couleur(Teinte.ROBE));
        contour(h, robe);
        Shape visage = new Ellipse2D.Double(-5, -28, 10, 10);
        remplir(h, visage, couleur(Teinte.PEAU));
        Path2D.Double barbe = new Path2D.Double();
        barbe.moveTo(-5.5, -22);
        barbe.quadTo(0, -19, 5.5, -22);
        barbe.lineTo(0, -9);
        barbe.closePath();
        remplir(h, barbe, couleur(Teinte.BARBE));
        contour(h, barbe);
        h.setColor(couleur(Teinte.YEUX));
        h.fill(new Ellipse2D.Double(-2.6, -25, 1.8, 1.8));
        h.fill(new Ellipse2D.Double(1, -25, 1.8, 1.8));
        Path2D.Double chapeau = new Path2D.Double();
        chapeau.moveTo(-10, -26);
        chapeau.lineTo(10, -26);
        chapeau.lineTo(3, -44);
        chapeau.closePath();
        remplir(h, chapeau, sombre(couleur(Teinte.ROBE), 0.1f));
        contour(h, chapeau);
        h.setColor(couleur(Teinte.OR));
        h.fill(etoile(1.5, -34, 2.6));
        h.dispose();
    }

    protected static Shape etoile(double cx, double cy, double r) {
        Path2D.Double e = new Path2D.Double();
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i - Math.PI / 2;
            double rr = i % 2 == 0 ? r : r * 0.4;
            double px = cx + Math.cos(a) * rr;
            double py = cy + Math.sin(a) * rr;
            if (i == 0) {
                e.moveTo(px, py);
            } else {
                e.lineTo(px, py);
            }
        }
        e.closePath();
        return e;
    }

    @Override
    public void dessinerFragment(Graphics2D g, int x, int y, Scene s) {
        double flottement = Math.sin(s.temps * 3 + x) * 3;
        BufferedImage img = imageAnimee("fragment", s.temps, 8);
        double cx = x * C + C / 2.0;
        double cy = y * C + C / 2.0 + flottement;
        lueur(g, cx, cy, 22, couleur(Teinte.FRAGMENT), 0.5f);
        if (img != null) {
            dessinerImage(g, img, x * C, y * C + flottement, C, C);
            return;
        }
        double largeur = 9 * Math.abs(Math.cos(s.temps * 1.6)) + 3;
        Path2D.Double gauche = new Path2D.Double();
        gauche.moveTo(cx, cy - 12);
        gauche.lineTo(cx - largeur, cy);
        gauche.lineTo(cx, cy + 12);
        gauche.closePath();
        Path2D.Double droite = new Path2D.Double();
        droite.moveTo(cx, cy - 12);
        droite.lineTo(cx + largeur, cy);
        droite.lineTo(cx, cy + 12);
        droite.closePath();
        remplir(g, gauche, clair(couleur(Teinte.FRAGMENT), 0.35f));
        remplir(g, droite, sombre(couleur(Teinte.FRAGMENT), 0.15f));
        Area tout = new Area(gauche);
        tout.add(new Area(droite));
        contour(g, tout);
        g.setColor(new Color(255, 255, 255, 220));
        g.fill(etoile(cx - 3, cy - 6, 3 + Math.sin(s.temps * 5) * 1.2));
    }

    @Override
    public void dessinerPomme(Graphics2D g, int x, int y, Scene s) {
        double flottement = Math.sin(s.temps * 2.5 + x) * 1.5;
        BufferedImage img = imageAnimee("pomme", s.temps, 4);
        double cx = x * C + C / 2.0;
        double cy = y * C + 25 + flottement;
        lueur(g, cx, cy, 18, couleur(Teinte.POMME), 0.25f);
        if (img != null) {
            dessinerImage(g, img, x * C, y * C + flottement, C, C);
            return;
        }
        Area pomme = new Area(new Ellipse2D.Double(cx - 11, cy - 10, 13, 18));
        pomme.add(new Area(new Ellipse2D.Double(cx - 2, cy - 10, 13, 18)));
        pomme.add(new Area(new Ellipse2D.Double(cx - 8, cy - 6, 16, 14)));
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(couleur(Teinte.TRONC));
        g.draw(new Line2D.Double(cx, cy - 8, cx + 1.5, cy - 15));
        remplir(g, pomme, couleur(Teinte.POMME));
        contour(g, pomme);
        Path2D.Double feuille = new Path2D.Double();
        feuille.moveTo(cx + 1.5, cy - 13);
        feuille.quadTo(cx + 6, cy - 19, cx + 11, cy - 15);
        feuille.quadTo(cx + 6, cy - 11, cx + 1.5, cy - 13);
        feuille.closePath();
        remplir(g, feuille, couleur(Teinte.FEUILLE));
        contour(g, feuille);
        g.setColor(new Color(255, 255, 255, 150));
        g.fill(new Ellipse2D.Double(cx - 7, cy - 6, 4, 6));
    }

    @Override
    public void dessinerCheckpoint(Graphics2D g, int x, int y, boolean actif, Scene s) {
        BufferedImage[] p = images.planche(ere(), "checkpoint");
        double px = x * C;
        double py = y * C;
        if (actif) {
            lueur(g, px + 20, py + 11, 26 + Math.sin(s.temps * 4) * 2, couleur(Teinte.LANTERNE), 0.55f);
        }
        if (p != null) {
            dessinerImage(g, p[actif && p.length > 1 ? 1 : 0], px, py, C, C);
            return;
        }
        Shape poteau = new RoundRectangle2D.Double(px + 18, py + 14, 4, 26, 2, 2);
        remplir(g, poteau, couleur(Teinte.TRONC));
        contour(g, poteau);
        Shape cadre = new RoundRectangle2D.Double(px + 12, py + 3, 16, 15, 5, 5);
        remplir(g, cadre, new Color(70, 66, 86));
        contour(g, cadre);
        Shape verre = new RoundRectangle2D.Double(px + 14.5, py + 5.5, 11, 10, 3, 3);
        remplir(g, verre, actif ? couleur(Teinte.LANTERNE) : new Color(110, 112, 134));
    }

    @Override
    public void dessinerCauchemar(Graphics2D g, double x, double y, Scene s) {
        double flotte = Math.sin(s.temps * 2.6 + x * 0.05) * 2.5;
        BufferedImage img = imageAnimee("cauchemar", s.temps, 5);
        if (img != null) {
            dessinerImage(g, img, x, y + flotte, C, C);
            return;
        }
        double px = x;
        double py = y + flotte;
        lueur(g, px + 20, py + 20, 26, sombre(couleur(Teinte.CAUCHEMAR), 0.2f), 0.35f);
        Path2D.Double corps = new Path2D.Double();
        corps.moveTo(px + 5, py + 20);
        corps.curveTo(px + 5, py + 2, px + 35, py + 2, px + 35, py + 20);
        corps.lineTo(px + 35, py + 33);
        double phase = s.temps * 8;
        for (int i = 0; i < 4; i++) {
            double xa = px + 35 - (i + 0.5) * 7.5;
            double xb = px + 35 - (i + 1) * 7.5;
            corps.quadTo(xa, py + 33 + 4 * Math.sin(phase + i * 1.7), xb, py + 33);
        }
        corps.closePath();
        remplir(g, corps, couleur(Teinte.CAUCHEMAR));
        contour(g, corps);
        g.setColor(couleur(Teinte.YEUX_CAUCHEMAR));
        g.fill(new Ellipse2D.Double(px + 12, py + 14, 6, 7));
        g.fill(new Ellipse2D.Double(px + 22, py + 14, 6, 7));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(px + 13.5, py + 15, 2, 2));
        g.fill(new Ellipse2D.Double(px + 23.5, py + 15, 2, 2));
    }

    @Override
    public void dessinerNuageMobile(Graphics2D g, double x, double y, Scene s) {
        BufferedImage img = images.image(ere(), "nuage_mobile");
        if (img != null) {
            dessinerImage(g, img, x, y, C, C);
            return;
        }
        Area nuage = new Area(new RoundRectangle2D.Double(x - 1, y + 14, C + 2, 18, 16, 16));
        nuage.add(new Area(new Ellipse2D.Double(x + 4, y + 6, 18, 18)));
        nuage.add(new Area(new Ellipse2D.Double(x + 16, y + 3, 20, 20)));
        g.setColor(new Color(0, 0, 0, 35));
        g.fill(new Ellipse2D.Double(x + 4, y + 30, C - 8, 6));
        remplir(g, nuage, clair(couleur(Teinte.NUAGE), 0.1f));
        contour(g, nuage);
        g.setColor(alpha(couleur(Teinte.NUAGE_OMBRE), 160));
        g.fill(new RoundRectangle2D.Double(x + 3, y + 25, C - 6, 5, 5, 5));
    }

    @Override
    public void dessinerJoueur(Graphics2D g, double x, double y, Pose pose, Scene s) {
        Graphics2D h = (Graphics2D) g.create();
        h.translate(x + C / 2.0, y + C);
        double e = Math.max(0.72, Math.min(1.3, pose.etirement()));
        h.scale(1 / Math.sqrt(e), e);
        if (pose.versGauche()) {
            h.scale(-1, 1);
        }
        BufferedImage img = imageJoueur(pose);
        if (img != null) {
            dessinerImage(h, img, -C / 2.0, -C, C, C);
            h.dispose();
            return;
        }
        boolean marche = pose.etat() == Pose.Etat.MARCHE;
        boolean enLair = pose.etat() == Pose.Etat.SAUT || pose.etat() == Pose.Etat.CHUTE;
        double cycle = marche ? Math.sin(pose.phase() * 13) : 0;
        double rebond = marche ? Math.abs(Math.sin(pose.phase() * 13)) * 1.6
            : (pose.etat() == Pose.Etat.REPOS ? Math.sin(pose.phase() * 3) * 0.6 : 0);

        // jambes et chaussures
        double j = enLair ? 2.5 : 4 * cycle;
        double replie = enLair ? 3 : 0;
        Shape jambeA = new RoundRectangle2D.Double(-6.5 + j, -12 + replie * 0.3, 5.5, 10 - replie, 3, 3);
        Shape jambeB = new RoundRectangle2D.Double(1 - j, -12, 5.5, 10 - replie, 3, 3);
        Shape chaussureA = new RoundRectangle2D.Double(-7.5 + j, -3.5 - replie, 8, 4, 3, 3);
        Shape chaussureB = new RoundRectangle2D.Double(0.5 - j, -3.5 - replie, 8, 4, 3, 3);
        remplir(h, jambeB, sombre(couleur(Teinte.PANTALON), 0.15f));
        contour(h, jambeB);
        remplir(h, chaussureB, sombre(couleur(Teinte.CHAUSSURES), 0.15f));
        contour(h, chaussureB);
        remplir(h, jambeA, couleur(Teinte.PANTALON));
        contour(h, jambeA);
        remplir(h, chaussureA, couleur(Teinte.CHAUSSURES));
        contour(h, chaussureA);

        h.translate(0, -rebond);
        // bras arrière, corps, bras avant
        double b = enLair ? -5 : 3 * cycle;
        Shape brasArriere = new RoundRectangle2D.Double(-11, -21 - b * 0.5, 4.5, 9, 3, 3);
        remplir(h, brasArriere, sombre(couleur(Teinte.TSHIRT), 0.15f));
        Shape corps = new RoundRectangle2D.Double(-8, -22, 16, 12.5, 6, 6);
        remplir(h, corps, couleur(Teinte.TSHIRT));
        contour(h, corps);
        Shape brasAvant = new RoundRectangle2D.Double(6.5, -21 + b * 0.5, 4.5, 9, 3, 3);
        remplir(h, brasAvant, couleur(Teinte.TSHIRT));
        contour(h, brasAvant);
        remplir(h, new Ellipse2D.Double(6.8, -13.5 + b * 0.5, 4, 4), couleur(Teinte.PEAU));

        // tête
        Shape tete = new Ellipse2D.Double(-9, -39, 18, 18);
        remplir(h, tete, couleur(Teinte.PEAU));
        contour(h, tete);
        Area cheveux = new Area(new Ellipse2D.Double(-10, -41, 20, 12));
        cheveux.add(new Area(new Ellipse2D.Double(-10, -37, 6, 10)));
        Path2D.Double meche = new Path2D.Double();
        meche.moveTo(2, -37);
        meche.lineTo(11, -33);
        meche.lineTo(5, -31);
        meche.closePath();
        cheveux.add(new Area(meche));
        remplir(h, cheveux, couleur(Teinte.CHEVEUX));
        contour(h, cheveux);
        h.setColor(couleur(Teinte.YEUX));
        boolean cligne = ((int) (s.temps * 10)) % 37 == 0;
        if (cligne) {
            h.fill(new Rectangle2D.Double(1, -30, 3, 1));
            h.fill(new Rectangle2D.Double(5.5, -30, 3, 1));
        } else {
            h.fill(new Ellipse2D.Double(1.2, -32, 2.6, 3.6));
            h.fill(new Ellipse2D.Double(5.6, -32, 2.6, 3.6));
        }
        h.setColor(alpha(couleur(Teinte.JOUES), 150));
        h.fill(new Ellipse2D.Double(-2, -27.5, 3.5, 2.2));
        h.fill(new Ellipse2D.Double(6.5, -27.5, 3.2, 2.2));
        h.dispose();
    }

    private BufferedImage imageJoueur(Pose pose) {
        String nom = switch (pose.etat()) {
            case MARCHE -> "joueur_marche";
            case SAUT, CHUTE -> "joueur_saut";
            default -> "joueur_repos";
        };
        BufferedImage[] p = images.planche(ere(), nom);
        if (p == null && !nom.equals("joueur_repos")) {
            p = images.planche(ere(), "joueur_repos");
        }
        if (p == null) {
            return null;
        }
        if (pose.etat() == Pose.Etat.SAUT || pose.etat() == Pose.Etat.CHUTE) {
            return p[pose.etat() == Pose.Etat.SAUT ? 0 : p.length - 1];
        }
        return p[(int) (pose.phase() * (pose.etat() == Pose.Etat.MARCHE ? 10 : 2)) % p.length];
    }

    // ------------------------------------------------------------------
    // Interface
    // ------------------------------------------------------------------

    @Override
    public void dessinerCoeur(Graphics2D g, double x, double y, double t, boolean plein) {
        Path2D.Double coeur = new Path2D.Double();
        coeur.moveTo(x + t / 2, y + t * 0.95);
        coeur.curveTo(x - t * 0.1, y + t * 0.5, x + t * 0.05, y - t * 0.05, x + t / 2, y + t * 0.28);
        coeur.curveTo(x + t * 0.95, y - t * 0.05, x + t * 1.1, y + t * 0.5, x + t / 2, y + t * 0.95);
        coeur.closePath();
        remplir(g, coeur, plein ? new Color(236, 60, 86) : new Color(110, 100, 128));
        contour(g, coeur);
    }

    @Override
    public void dessinerIconeFragment(Graphics2D g, double x, double y, double t) {
        Path2D.Double d = new Path2D.Double();
        d.moveTo(x + t / 2, y);
        d.lineTo(x + t * 0.85, y + t / 2);
        d.lineTo(x + t / 2, y + t);
        d.lineTo(x + t * 0.15, y + t / 2);
        d.closePath();
        remplir(g, d, couleur(Teinte.FRAGMENT));
        contour(g, d);
    }
}
