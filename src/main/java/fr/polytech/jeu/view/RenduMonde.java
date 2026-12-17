package fr.polytech.jeu.view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import fr.polytech.jeu.model.Bot;
import fr.polytech.jeu.model.Case;
import fr.polytech.jeu.model.Cauchemar;
import fr.polytech.jeu.model.Checkpoint;
import fr.polytech.jeu.model.Decor;
import fr.polytech.jeu.model.Element;
import fr.polytech.jeu.model.Fragment;
import fr.polytech.jeu.model.Grille;
import fr.polytech.jeu.model.NuageMobile;
import fr.polytech.jeu.model.Pomme;
import fr.polytech.jeu.model.Porte;
import fr.polytech.jeu.model.TypeDecor;
import fr.polytech.jeu.view.theme.Theme;

/**
 * Dessine une {@link Scene} avec un {@link Theme}. Pour les ères pixel, le
 * monde est d'abord calculé dans une petite image (800/f × 600/f) puis agrandi
 * sans lissage : tout devient pixelisé, y compris le texte et les formes.
 */
public final class RenduMonde {

    private static final int C = Ecran.TAILLE_CASE;

    private BufferedImage tampon;

    public void dessiner(Graphics2D g, Theme theme, Scene s) {
        int f = theme.facteurPixel();
        if (f <= 1) {
            Graphics2D gc = (Graphics2D) g.create();
            theme.preparer(gc);
            contenu(gc, theme, s);
            gc.dispose();
            return;
        }
        int l = Ecran.LARGEUR / f;
        int h = Ecran.HAUTEUR / f;
        if (tampon == null || tampon.getWidth() != l || tampon.getHeight() != h) {
            tampon = new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
        }
        Graphics2D gt = tampon.createGraphics();
        gt.setComposite(AlphaComposite.Src);
        gt.setColor(new Color(0, 0, 0, 0));
        gt.fillRect(0, 0, l, h);
        gt.setComposite(AlphaComposite.SrcOver);
        gt.scale(1.0 / f, 1.0 / f);
        theme.preparer(gt);
        contenu(gt, theme, s);
        gt.dispose();
        Graphics2D gc = (Graphics2D) g.create();
        gc.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        gc.drawImage(tampon, 0, 0, Ecran.LARGEUR, Ecran.HAUTEUR, null);
        gc.dispose();
    }

    private void contenu(Graphics2D g, Theme theme, Scene s) {
        theme.dessinerFond(g, s);
        Grille grille = s.grille;
        Graphics2D m = (Graphics2D) g.create();
        m.translate(-s.cameraX, -s.cameraY);
        int x0 = Math.max(0, (int) Math.floor(s.cameraX / C) - 2);
        int x1 = Math.min(grille.getLargeur() - 1, (int) Math.floor((s.cameraX + Ecran.LARGEUR) / C) + 2);
        int y0 = Math.max(0, (int) Math.floor(s.cameraY / C) - 2);
        int y1 = Math.min(grille.getHauteur() - 1, (int) Math.floor((s.cameraY + Ecran.HAUTEUR) / C) + 2);

        // 1. décor fixe
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (Element e : grille.getCase(x, y).getElements()) {
                    if (e instanceof Decor d) {
                        theme.dessinerDecor(m, d.getType(), masque(grille, x, y, d.getType()), x, y, s);
                    }
                }
            }
        }
        // 2. liseré des plateformes de rêve
        if (s.marcheActive) {
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    if (grille.getCase(x, y).estPlateforme() && (y == 0 || !grille.getCase(x, y - 1).estPlateforme())) {
                        theme.dessinerLueur(m, x, y, s);
                    }
                }
            }
        }
        // 3. objets fixes
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                Case c = grille.getCase(x, y);
                for (Element e : c.getElements()) {
                    if (e instanceof Porte) {
                        theme.dessinerPorte(m, x, y, s.porteOuverte, s);
                    } else if (e instanceof Checkpoint cp) {
                        theme.dessinerCheckpoint(m, x, y, cp.estActif(), s);
                    } else if (e instanceof Fragment f && !f.estRamasse()) {
                        theme.dessinerFragment(m, x, y, s);
                    } else if (e instanceof Pomme p && !p.estRamassee()) {
                        theme.dessinerPomme(m, x, y, s);
                    } else if (e instanceof Bot) {
                        theme.dessinerGuide(m, x, y, s);
                    }
                }
            }
        }
        // 4. ce qui bouge, à sa position affichée
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (Element e : grille.getCase(x, y).getElements()) {
                    if (e instanceof NuageMobile) {
                        theme.dessinerNuageMobile(m, s.x(e) * C, s.y(e) * C, s);
                    }
                }
            }
        }
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (Element e : grille.getCase(x, y).getElements()) {
                    if (e instanceof Cauchemar c && c.estVivant()) {
                        theme.dessinerCauchemar(m, s.x(e) * C, s.y(e) * C, s);
                    }
                }
            }
        }
        if (s.joueurVisible) {
            theme.dessinerJoueur(m, s.joueurX * C, s.joueurY * C, s.pose, s);
        }
        if (s.particules != null) {
            s.particules.dessiner(m);
        }
        m.dispose();
        theme.dessinerEffetsEcran(g, s);
    }

    /** Masque des voisins de même nature (voir {@link Theme#HAUT}...). L'extérieur de la carte compte comme du mur. */
    static int masque(Grille g, int x, int y, TypeDecor type) {
        int m = 0;
        if (meme(g, x, y - 1, type)) {
            m |= Theme.HAUT;
        }
        if (meme(g, x + 1, y, type)) {
            m |= Theme.DROITE;
        }
        if (meme(g, x, y + 1, type)) {
            m |= Theme.BAS;
        }
        if (meme(g, x - 1, y, type)) {
            m |= Theme.GAUCHE;
        }
        return m;
    }

    private static boolean meme(Grille g, int x, int y, TypeDecor type) {
        if (!g.estDansLaGrille(x, y)) {
            return type == TypeDecor.MUR;
        }
        return g.getCase(x, y).getTypeDecor() == type;
    }
}
