package fr.polytech.jeu.view.theme;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.model.TypeDecor;
import fr.polytech.jeu.view.Ecran;
import fr.polytech.jeu.view.Particules;
import fr.polytech.jeu.view.Pose;
import fr.polytech.jeu.view.Scene;

/**
 * Façon de dessiner le jeu pour une ère donnée (patron Stratégie). Chaque ère
 * a son thème : il décide de la résolution (pixelisé ou net), de la fluidité
 * des déplacements, du décor, des personnages et de l'interface.
 *
 * Toutes les coordonnées sont celles de l'écran logique (800×600, cases de
 * 40 px) ; les méthodes « monde » reçoivent des coordonnées du monde (la
 * caméra est déjà appliquée).
 */
public abstract class Theme {

    public static final int C = Ecran.TAILLE_CASE;

    /** Bits du masque des voisins : même décor au-dessus, à droite, en dessous, à gauche. */
    public static final int HAUT = 1;
    public static final int DROITE = 2;
    public static final int BAS = 4;
    public static final int GAUCHE = 8;

    protected static final Color LUEUR = new Color(170, 220, 255, 200);

    private static final Map<String, Font> POLICES_CHARGEES = new HashMap<>();

    protected final BanqueImages images;

    protected Theme(BanqueImages images) {
        this.images = images;
    }

    public abstract Ere ere();

    /** 1 = pleine résolution ; 2 ou 4 = le monde est calculé en basse résolution puis agrandi. */
    public int facteurPixel() {
        return 1;
    }

    /** Antialiasing et interpolation lisse des images. */
    public boolean lisse() {
        return false;
    }

    public Mouvement mouvement() {
        return Mouvement.SACCADE;
    }

    public boolean cameraAmortie() {
        return false;
    }

    public boolean cameraAnticipe() {
        return false;
    }

    /** Particules, secousses, étirements des personnages. */
    public boolean effets() {
        return false;
    }

    /** Réglages de rendu du Graphics2D selon l'ère. */
    public void preparer(Graphics2D g) {
        boolean l = lisse();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
            l ? RenderingHints.VALUE_ANTIALIAS_ON : RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
            l ? RenderingHints.VALUE_TEXT_ANTIALIAS_ON : RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
            l ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,
            l ? RenderingHints.VALUE_RENDER_QUALITY : RenderingHints.VALUE_RENDER_SPEED);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
            l ? RenderingHints.VALUE_STROKE_PURE : RenderingHints.VALUE_STROKE_NORMALIZE);
    }

    // ------------------------------------------------------------------
    // Le monde
    // ------------------------------------------------------------------

    /** Remplit tout l'écran (coordonnées écran). */
    public abstract void dessinerFond(Graphics2D g, Scene s);

    public abstract void dessinerDecor(Graphics2D g, TypeDecor type, int masque, int x, int y, Scene s);

    /** Liseré lumineux sur les branches et nuages quand la marche des rêves est active. */
    public void dessinerLueur(Graphics2D g, int x, int y, Scene s) {
        g.setColor(LUEUR);
        g.fillRect(x * C + 2, y * C, C - 4, 3);
    }

    public abstract void dessinerPorte(Graphics2D g, int x, int y, boolean ouverte, Scene s);

    public abstract void dessinerGuide(Graphics2D g, int x, int y, Scene s);

    public abstract void dessinerFragment(Graphics2D g, int x, int y, Scene s);

    public abstract void dessinerCheckpoint(Graphics2D g, int x, int y, boolean actif, Scene s);

    /** Pomme qui rend un cœur (dessin simple par défaut, redéfini par chaque famille d'ères). */
    public void dessinerPomme(Graphics2D g, int x, int y, Scene s) {
        g.setColor(new Color(220, 40, 50));
        g.fillOval(x * C + 10, y * C + 12, C - 20, C - 18);
        g.setColor(new Color(60, 170, 60));
        g.fillRect(x * C + C / 2, y * C + 8, 6, 4);
    }

    /** x, y : coin de la case en pixels du monde (positions interpolées). */
    public abstract void dessinerCauchemar(Graphics2D g, double x, double y, Scene s);

    public abstract void dessinerNuageMobile(Graphics2D g, double x, double y, Scene s);

    public abstract void dessinerJoueur(Graphics2D g, double x, double y, Pose pose, Scene s);

    /** Effets par-dessus le monde, en coordonnées écran (vignettage...). */
    public void dessinerEffetsEcran(Graphics2D g, Scene s) {
    }

    /** Particules d'ambiance émises en continu (lucioles, poussières de rêve...). */
    public void ambiance(Particules p, Scene s, double dt) {
    }

    // ------------------------------------------------------------------
    // L'interface
    // ------------------------------------------------------------------

    public Font police(float taille) {
        return policeFichier(new Font(Font.SANS_SERIF, Font.BOLD, 12)).deriveFont(taille);
    }

    /**
     * Police de l'ère : {@code /assets/polices/<dossier de l'ère>.ttf} si le
     * fichier existe, sinon la police donnée.
     */
    protected Font policeFichier(Font defaut) {
        String chemin = "/assets/polices/" + BanqueImages.dossier(ere()) + ".ttf";
        synchronized (POLICES_CHARGEES) {
            if (!POLICES_CHARGEES.containsKey(chemin)) {
                Font f = null;
                try (InputStream in = Theme.class.getResourceAsStream(chemin)) {
                    if (in != null) {
                        f = Font.createFont(Font.TRUETYPE_FONT, in);
                    }
                } catch (IOException | FontFormatException e) {
                    System.err.println("Police illisible : " + chemin + " (" + e.getMessage() + ")");
                }
                POLICES_CHARGEES.put(chemin, f);
            }
            Font f = POLICES_CHARGEES.get(chemin);
            return f != null ? f : defaut;
        }
    }

    public Color couleurTexte() {
        return Color.WHITE;
    }

    public Color couleurDiscrete() {
        return new Color(200, 200, 210);
    }

    public Color couleurAccent() {
        return LUEUR;
    }

    public Color couleurPanneau() {
        return new Color(0, 0, 0, 175);
    }

    public double arrondi() {
        return 12;
    }

    public void dessinerPanneau(Graphics2D g, double x, double y, double l, double h) {
        g.setColor(couleurPanneau());
        if (arrondi() > 0) {
            g.fill(new RoundRectangle2D.Double(x, y, l, h, arrondi(), arrondi()));
        } else {
            g.fill(new Rectangle2D.Double(x, y, l, h));
        }
    }

    public void dessinerTexte(Graphics2D g, String texte, double x, double y, Color couleur) {
        g.setColor(couleur);
        g.drawString(texte, (float) x, (float) y);
    }

    public void dessinerCoeur(Graphics2D g, double x, double y, double t, boolean plein) {
        Path2D.Double coeur = new Path2D.Double();
        coeur.moveTo(x + t / 2, y + t * 0.95);
        coeur.curveTo(x - t * 0.1, y + t * 0.5, x + t * 0.05, y - t * 0.05, x + t / 2, y + t * 0.28);
        coeur.curveTo(x + t * 0.95, y - t * 0.05, x + t * 1.1, y + t * 0.5, x + t / 2, y + t * 0.95);
        coeur.closePath();
        g.setColor(plein ? new Color(235, 58, 82) : new Color(90, 82, 104));
        g.fill(coeur);
    }

    /** Petite pomme de l'interface (l'image pomme.png de l'ère si elle existe). */
    public void dessinerIconePomme(Graphics2D g, double x, double y, double t) {
        BufferedImage[] fichier = images.planche(ere(), "pomme");
        if (fichier != null) {
            dessinerImage(g, fichier[0], x - 2, y - 2, t + 4, t + 4);
            return;
        }
        g.setColor(new Color(110, 70, 30));
        g.fill(new Rectangle2D.Double(x + t * 0.46, y, t * 0.09, t * 0.3));
        g.setColor(new Color(225, 40, 52));
        g.fill(new java.awt.geom.Ellipse2D.Double(x + t * 0.08, y + t * 0.22, t * 0.84, t * 0.76));
        g.setColor(new Color(255, 170, 175));
        g.fill(new java.awt.geom.Ellipse2D.Double(x + t * 0.22, y + t * 0.36, t * 0.18, t * 0.22));
        g.setColor(new Color(70, 170, 60));
        g.fill(new java.awt.geom.Ellipse2D.Double(x + t * 0.52, y + t * 0.02, t * 0.36, t * 0.2));
    }

    public void dessinerIconeFragment(Graphics2D g, double x, double y, double t) {
        Path2D.Double d = new Path2D.Double();
        d.moveTo(x + t / 2, y);
        d.lineTo(x + t * 0.85, y + t / 2);
        d.lineTo(x + t / 2, y + t);
        d.lineTo(x + t * 0.15, y + t / 2);
        d.closePath();
        g.setColor(new Color(110, 215, 255));
        g.fill(d);
    }

    /** Le logo du jeu dans le style de l'ère (le fichier logo.png de l'ère s'il existe). */
    public void dessinerTitre(Graphics2D g, String texte, double cx, double cy, double temps) {
        BufferedImage logo = images.image(ere(), "logo");
        if (logo != null) {
            double l = Math.min(420, logo.getWidth() * (lisse() ? 1.0 : 2.0));
            double h = l * logo.getHeight() / logo.getWidth();
            dessinerImage(g, logo, cx - l / 2, cy - h / 2, l, h, false);
            return;
        }
        dessinerTitreCode(g, texte, cx, cy, temps);
    }

    protected void dessinerTitreCode(Graphics2D g, String texte, double cx, double cy, double temps) {
        Font f = police(64f);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        double x = cx - fm.stringWidth(texte) / 2.0;
        double y = cy + fm.getAscent() / 2.0 - 6;
        dessinerTexte(g, texte, x + 3, y + 3, new Color(0, 0, 0, 150));
        dessinerTexte(g, texte, x, y, couleurTexte());
    }

    /** L'interface en jeu : niveau, cœurs, fragments, capacités, dialogue, astuce. */
    public void dessinerHUD(Graphics2D g, InfosHUD i) {
        Font f = police(15f);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        double h = fm.getHeight() + 8;

        String titre = i.numero() + " · " + i.nomNiveau();
        dessinerPanneau(g, 10, 10, fm.stringWidth(titre) + 20, h);
        dessinerTexte(g, titre, 20, 14 + fm.getAscent(), couleurTexte());

        double xd = Ecran.LARGEUR - 10;
        if (i.fragmentsTotal() > 0) {
            String txt = i.fragmentsRamasses() + "/" + i.fragmentsTotal();
            double l = fm.stringWidth(txt) + 46;
            xd -= l;
            dessinerPanneau(g, xd, 10, l, h);
            dessinerIconeFragment(g, xd + 10, 10 + (h - 18) / 2, 18);
            dessinerTexte(g, txt, xd + 34, 14 + fm.getAscent(), couleurTexte());
            xd -= 8;
        }
        if (i.coeurs()) {
            xd = dessinerCoeurs(g, i, images.planche(ere(), "coeur"), xd, h);
        }
        if (i.coeurs() || i.pommes() > 0) {
            // réserve de pommes, à gauche des cœurs
            String txt = "×" + i.pommes();
            double l = fm.stringWidth(txt) + 44;
            xd -= 8 + l;
            dessinerPanneau(g, xd, 10, l, h);
            dessinerIconePomme(g, xd + 9, 10 + (h - 18) / 2, 18);
            dessinerTexte(g, txt, xd + 32, 14 + fm.getAscent(), i.pommes() > 0 ? couleurTexte() : couleurDiscrete());
        }
        List<String> lignes = new ArrayList<>();
        List<Color> couleurs = new ArrayList<>();
        if (i.marche()) {
            lignes.add("Marche des rêves : " + (i.marcheActive() ? "active" : "inactive") + "  [A]");
            couleurs.add(i.marcheActive() ? couleurAccent() : couleurDiscrete());
        }
        if (i.bascule()) {
            lignes.add("Couche " + i.couche() + "  [TAB]");
            couleurs.add(couleurAccent());
        }
        if (i.pommes() > 0 && i.pointsDeVie() < i.pointsDeVieMax()) {
            lignes.add("Manger une pomme  [G]");
            couleurs.add(couleurAccent());
        }
        double yb = Ecran.HAUTEUR - 10 - lignes.size() * (h + 6) + 6;
        for (int k = 0; k < lignes.size(); k++) {
            dessinerPanneau(g, 10, yb, fm.stringWidth(lignes.get(k)) + 20, h);
            dessinerTexte(g, lignes.get(k), 20, yb + 4 + fm.getAscent(), couleurs.get(k));
            yb += h + 6;
        }

        // astuce du niveau en haut au centre, puis la bulle de dialogue en dessous
        double yBulle = 52;
        if (i.astuce() != null && !i.astuce().isEmpty() && i.opaciteAstuce() > 0.01) {
            Composite avant = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                (float) Math.max(0, Math.min(1, i.opaciteAstuce()))));
            g.setFont(police(17f));
            FontMetrics fa = g.getFontMetrics();
            double l = fa.stringWidth(i.astuce()) + 32;
            double ha = fa.getHeight() + 14;
            double x = (Ecran.LARGEUR - l) / 2;
            dessinerPanneau(g, x, 52, l, ha);
            dessinerTexte(g, i.astuce(), x + 16, 52 + 7 + fa.getAscent(), couleurAccent());
            g.setComposite(avant);
            yBulle += (ha + 10) * Math.min(1, i.opaciteAstuce() * 2);
        }
        if (i.message() != null) {
            dessinerBulle(g, i.message(), yBulle);
        } else if (i.invitationParler()) {
            dessinerBulle(g, "[E] Parler", yBulle);
        }
    }

    /** Les cœurs en haut à droite (coeur.png : image 0 = plein, image 1 = vide) ; renvoie le nouveau bord gauche. */
    private double dessinerCoeurs(Graphics2D g, InfosHUD i, BufferedImage[] fichier, double xd, double h) {
        double t = 18;
        double pas = 24;
        double l = i.pointsDeVieMax() * pas + 14;
        xd -= l;
        dessinerPanneau(g, xd, 10, l, h);
        for (int k = 0; k < i.pointsDeVieMax(); k++) {
            boolean plein = k < i.pointsDeVie();
            if (fichier != null) {
                dessinerImage(g, fichier[plein || fichier.length < 2 ? 0 : 1], xd + 9 + k * pas, 10 + (h - t) / 2, t, t);
            } else {
                dessinerCoeur(g, xd + 9 + k * pas, 10 + (h - t) / 2, t, plein);
            }
        }
        return xd;
    }

    /** Bulle de texte centrée, coupée en plusieurs lignes si besoin. */
    public void dessinerBulle(Graphics2D g, String texte, double y) {
        g.setFont(police(16f));
        FontMetrics fm = g.getFontMetrics();
        List<String> lignes = couperLignes(texte, fm, 620);
        double l = 0;
        for (String ligne : lignes) {
            l = Math.max(l, fm.stringWidth(ligne));
        }
        l += 28;
        double h = lignes.size() * fm.getHeight() + 16;
        double x = (Ecran.LARGEUR - l) / 2;
        dessinerPanneau(g, x, y, l, h);
        double ty = y + 8 + fm.getAscent();
        for (String ligne : lignes) {
            dessinerTexte(g, ligne, x + 14, ty, couleurTexte());
            ty += fm.getHeight();
        }
    }

    // ------------------------------------------------------------------
    // Outils
    // ------------------------------------------------------------------

    /** Découpe un texte en lignes qui tiennent dans la largeur donnée. */
    public static List<String> couperLignes(String texte, FontMetrics fm, double largeurMax) {
        List<String> lignes = new ArrayList<>();
        StringBuilder courante = new StringBuilder();
        for (String mot : texte.split(" ")) {
            String essai = courante.length() == 0 ? mot : courante + " " + mot;
            if (fm.stringWidth(essai) <= largeurMax || courante.length() == 0) {
                courante.setLength(0);
                courante.append(essai);
            } else {
                lignes.add(courante.toString());
                courante.setLength(0);
                courante.append(mot);
            }
        }
        if (courante.length() > 0) {
            lignes.add(courante.toString());
        }
        return lignes;
    }

    /**
     * Dessine une image en alignant ses bords sur les pixels de l'écran : deux
     * tuiles voisines se touchent exactement, sans liseré entre elles. En
     * rendu lisse, une image bien plus grande que sa place à l'écran est
     * d'abord réduite proprement (une seule fois, gardée en cache).
     */
    protected void dessinerImage(Graphics2D g, BufferedImage img, double x, double y, double l, double h,
                                 boolean miroir) {
        if (img == null) {
            return;
        }
        AffineTransform t = g.getTransform();
        if (t.getShearX() != 0 || t.getShearY() != 0) {
            if (miroir) {
                g.drawImage(img, (int) Math.round(x + l), (int) Math.round(y), (int) Math.round(x), (int) Math.round(y + h),
                    0, 0, img.getWidth(), img.getHeight(), null);
            } else {
                g.drawImage(img, (int) Math.round(x), (int) Math.round(y), (int) Math.round(l), (int) Math.round(h), null);
            }
            return;
        }
        double ax = t.getTranslateX() + x * t.getScaleX();
        double ay = t.getTranslateY() + y * t.getScaleY();
        double bx = t.getTranslateX() + (x + l) * t.getScaleX();
        double by = t.getTranslateY() + (y + h) * t.getScaleY();
        int x0 = (int) Math.round(Math.min(ax, bx));
        int x1 = (int) Math.round(Math.max(ax, bx));
        int y0 = (int) Math.round(Math.min(ay, by));
        int y1 = (int) Math.round(Math.max(ay, by));
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        BufferedImage source = img;
        if (lisse() && (x1 - x0) < img.getWidth() * 0.7) {
            int lc = x1 - x0;
            int hc = y1 - y0;
            source = images.derivee("reduite/" + System.identityHashCode(img) + "/" + lc + "x" + hc,
                () -> BanqueImages.reduire(img, lc, hc));
        }
        boolean inverse = miroir ^ (t.getScaleX() < 0);
        g.setTransform(new AffineTransform());
        if (inverse) {
            g.drawImage(source, x0, y0, x1, y1, source.getWidth(), 0, 0, source.getHeight(), null);
        } else {
            g.drawImage(source, x0, y0, x1, y1, 0, 0, source.getWidth(), source.getHeight(), null);
        }
        g.setTransform(t);
    }

    protected void dessinerImage(Graphics2D g, BufferedImage img, double x, double y, double l, double h) {
        dessinerImage(g, img, x, y, l, h, false);
    }

    /**
     * Image de la taille de l'écran, calculée une seule fois à la taille
     * exacte en pixels réels puis copiée sans mise à l'échelle (le plus rapide).
     * @param decalage décalage horizontal en pixels logiques
     * @param repeter dessine une seconde copie à droite (plans qui défilent en boucle)
     */
    protected void dessinerPleinEcran(Graphics2D g, String cle, boolean opaque, double decalage, boolean repeter,
                                      java.util.function.Consumer<Graphics2D> peintre) {
        dessinerBande(g, cle, opaque, decalage, repeter, 0, Ecran.HAUTEUR, peintre);
    }

    /**
     * Comme {@link #dessinerPleinEcran}, mais seulement pour la bande horizontale
     * {@code yHaut..yBas} (en pixels logiques) : moins de pixels à recopier quand
     * un plan de décor n'occupe qu'une partie de la hauteur.
     */
    protected void dessinerBande(Graphics2D g, String cle, boolean opaque, double decalage, boolean repeter,
                                 double yHaut, double yBas, java.util.function.Consumer<Graphics2D> peintre) {
        AffineTransform t = g.getTransform();
        double sx = t.getScaleX();
        double sy = t.getScaleY();
        int l = (int) Math.round(Ecran.LARGEUR * sx);
        int y0 = (int) Math.round(t.getTranslateY() + yHaut * sy);
        int h = (int) Math.round(t.getTranslateY() + yBas * sy) - y0;
        if (l <= 0 || h <= 0 || t.getShearX() != 0 || t.getShearY() != 0) {
            return;
        }
        BufferedImage img = images.derivee(cle + "@" + l + "x" + h + "/" + yHaut, () -> {
            BufferedImage p = new BufferedImage(l, h, opaque ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
            Graphics2D gp = p.createGraphics();
            preparer(gp);
            gp.scale(l / (double) Ecran.LARGEUR, h / (yBas - yHaut));
            gp.translate(0, -yHaut);
            peintre.accept(gp);
            gp.dispose();
            return p;
        });
        int x0 = (int) Math.round(t.getTranslateX() + decalage * sx);
        g.setTransform(new AffineTransform());
        g.drawImage(img, x0, y0, null);
        if (repeter) {
            g.drawImage(img, x0 + l, y0, null);
        }
        g.setTransform(t);
    }

    /** Zone logique convertie en pixels réels arrondis (null si la transformation tourne ou retourne l'image). */
    protected static java.awt.Rectangle pixels(Graphics2D g, double x, double y, double l, double h) {
        AffineTransform t = g.getTransform();
        if (t.getShearX() != 0 || t.getShearY() != 0 || t.getScaleX() <= 0 || t.getScaleY() <= 0) {
            return null;
        }
        int x0 = (int) Math.round(t.getTranslateX() + x * t.getScaleX());
        int y0 = (int) Math.round(t.getTranslateY() + y * t.getScaleY());
        int x1 = (int) Math.round(t.getTranslateX() + (x + l) * t.getScaleX());
        int y1 = (int) Math.round(t.getTranslateY() + (y + h) * t.getScaleY());
        return new java.awt.Rectangle(x0, y0, x1 - x0, y1 - y0);
    }

    /** Recopie telle quelle une image déjà calculée à la taille du rectangle (pixels réels). */
    protected static void copierPixels(Graphics2D g, BufferedImage img, java.awt.Rectangle r) {
        AffineTransform t = g.getTransform();
        g.setTransform(new AffineTransform());
        g.drawImage(img, r.x, r.y, null);
        g.setTransform(t);
    }

    /** Facteur entier ≥ 1 pour calculer des images en cache assez fines pour l'échelle courante. */
    protected static int echelleCache(Graphics2D g) {
        double s = Math.abs(g.getTransform().getScaleX());
        return (int) Math.max(1, Math.min(4, Math.ceil(s - 0.01)));
    }

    /**
     * Texte pixelisé : écrit en petit sans lissage puis agrandi en plus
     * proche voisin (pour les titres des ères rétro). Gardé en cache.
     */
    protected void dessinerTextePixelise(Graphics2D g, String texte, Font font, Color couleur, Color contour,
                                         double cx, double cy, int facteur) {
        String cle = "texte/" + texte + "/" + font.getName() + font.getStyle() + font.getSize2D()
            + "/" + couleur.getRGB() + "/" + (contour == null ? 0 : contour.getRGB()) + "/" + facteur;
        BufferedImage img = images.derivee(cle, () -> {
            Font petite = font.deriveFont(font.getSize2D() / facteur);
            BufferedImage mesure = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gm = mesure.createGraphics();
            gm.setFont(petite);
            FontMetrics fm = gm.getFontMetrics();
            int l = fm.stringWidth(texte) + 4;
            int h = fm.getHeight() + 4;
            int ascent = fm.getAscent();
            gm.dispose();
            BufferedImage brut = new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gi = brut.createGraphics();
            gi.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            gi.setFont(petite);
            gi.setColor(couleur);
            gi.drawString(texte, 2, 2 + ascent);
            gi.dispose();
            return contour == null ? brut : PixelArt.contour(brut, contour);
        });
        double l = img.getWidth() * (double) facteur;
        double h = img.getHeight() * (double) facteur;
        Object interpolation = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, (int) Math.round(cx - l / 2), (int) Math.round(cy - h / 2), (int) l, (int) h, null);
        if (interpolation != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
        }
    }

    /** Petit générateur pseudo-aléatoire déterministe (décors reproductibles). */
    protected static double bruit(int a, int b) {
        long h = a * 73856093L ^ b * 19349663L;
        h = (h ^ (h >>> 13)) * 0x5bd1e995L;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65535.0;
    }
}
