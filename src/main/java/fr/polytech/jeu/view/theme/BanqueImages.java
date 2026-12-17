package fr.polytech.jeu.view.theme;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import javax.imageio.ImageIO;

import fr.polytech.jeu.model.Ere;

/**
 * Charge les images de {@code /assets/<ère>/<nom>.png} une seule fois, les
 * découpe en planches d'animation et garde en cache les images calculées
 * (agrandissements, tuiles dessinées en code...). Un fichier absent n'est
 * pas une erreur : chaque thème a un dessin de secours.
 */
public final class BanqueImages {

    private final Map<String, BufferedImage> chargees = new HashMap<>();
    private final Set<String> absentes = new HashSet<>();
    private final Map<String, BufferedImage[]> planches = new HashMap<>();
    private final Map<String, BufferedImage> derivees = new HashMap<>();

    /** Dossier des images d'une ère (voir docs/ASSETS.md). */
    public static String dossier(Ere ere) {
        return switch (ere) {
            case TERMINAL -> "e1_terminal";
            case FORMES -> "e2_formes";
            case PIXEL_8 -> "e3_8bit";
            case PIXEL_16 -> "e4_16bit";
            case PRERENDU -> "e5_32bit";
            case CARTOON -> "e6_hd";
            case REVE -> "e7_reve";
        };
    }

    /** L'image {@code nom.png} de l'ère, ou null si le fichier n'existe pas. */
    public BufferedImage image(Ere ere, String nom) {
        String chemin = "/assets/" + dossier(ere) + "/" + nom + ".png";
        if (absentes.contains(chemin)) {
            return null;
        }
        BufferedImage img = chargees.get(chemin);
        if (img == null) {
            img = lire(chemin);
            if (img == null) {
                absentes.add(chemin);
                return null;
            }
            chargees.put(chemin, img);
        }
        return img;
    }

    /** Les images d'une planche horizontale (images carrées), ou null si le fichier n'existe pas. */
    public BufferedImage[] planche(Ere ere, String nom) {
        String cle = ere + "/" + nom;
        if (planches.containsKey(cle)) {
            return planches.get(cle);
        }
        BufferedImage img = image(ere, nom);
        BufferedImage[] images = img == null ? null : decouper(img);
        planches.put(cle, images);
        return images;
    }

    /** Image calculée une seule fois puis gardée en cache. */
    public BufferedImage derivee(String cle, Supplier<BufferedImage> fabrique) {
        if (derivees.containsKey(cle)) {
            return derivees.get(cle);
        }
        BufferedImage img = fabrique.get();
        derivees.put(cle, img);
        return img;
    }

    /** Planche calculée une seule fois puis gardée en cache. */
    public BufferedImage[] planchesDerivees(String cle, Supplier<BufferedImage[]> fabrique) {
        if (planches.containsKey(cle)) {
            return planches.get(cle);
        }
        BufferedImage[] images = fabrique.get();
        planches.put(cle, images);
        return images;
    }

    /** Découpe une planche horizontale en images carrées de la hauteur de la planche. */
    public static BufferedImage[] decouper(BufferedImage planche) {
        int h = planche.getHeight();
        int n = Math.max(1, planche.getWidth() / h);
        BufferedImage[] images = new BufferedImage[n];
        for (int i = 0; i < n; i++) {
            images[i] = planche.getSubimage(i * h, 0, Math.min(h, planche.getWidth() - i * h), h);
        }
        return images;
    }

    /** Réduction de bonne qualité : divisions successives par deux en bilinéaire. */
    public static BufferedImage reduire(BufferedImage source, int largeur, int hauteur) {
        largeur = Math.max(1, largeur);
        hauteur = Math.max(1, hauteur);
        BufferedImage courante = source;
        int l = source.getWidth();
        int h = source.getHeight();
        do {
            l = Math.max(largeur, l / 2);
            h = Math.max(hauteur, h / 2);
            if (l < largeur * 2 && h < hauteur * 2) {
                l = largeur;
                h = hauteur;
            }
            BufferedImage etape = new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = etape.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(courante, 0, 0, l, h, null);
            g.dispose();
            courante = etape;
        } while (l != largeur || h != hauteur);
        return courante;
    }

    private static BufferedImage lire(String chemin) {
        try (InputStream in = BanqueImages.class.getResourceAsStream(chemin)) {
            if (in == null) {
                return null;
            }
            BufferedImage brute = ImageIO.read(in);
            if (brute == null) {
                return null;
            }
            BufferedImage img = new BufferedImage(brute.getWidth(), brute.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.drawImage(brute, 0, 0, null);
            g.dispose();
            return img;
        } catch (IOException e) {
            System.err.println("Image illisible : " + chemin + " (" + e.getMessage() + ")");
            return null;
        }
    }
}
