package fr.polytech.jeu.view.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;

import fr.polytech.jeu.model.Couche;
import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.model.TypeDecor;
import fr.polytech.jeu.view.Pose;
import fr.polytech.jeu.view.Scene;

/**
 * Base des ères en pixel art (8-bit et 16-bit) : tout est dessiné avec des
 * sprites. On prend l'image de l'ère si elle existe ; sinon celle de l'ère
 * 8-bit, transformée par {@link #deriver} ; sinon un petit motif dessiné en code.
 */
public abstract class ThemePixel extends Theme {

    protected ThemePixel(BanqueImages images) {
        super(images);
    }

    /** Passage d'un sprite 8-bit (20×20) à cette ère. */
    protected BufferedImage deriver(BufferedImage sprite8bit) {
        return sprite8bit;
    }

    protected BufferedImage sprite(String nom, Supplier<BufferedImage> motif) {
        BufferedImage img = images.image(ere(), nom);
        if (img != null) {
            return img;
        }
        return images.derivee(ere() + "/derive/" + nom, () -> {
            BufferedImage base = images.image(Ere.PIXEL_8, nom);
            if (base == null && motif != null) {
                base = motif.get();
            }
            return base == null ? null : deriver(base);
        });
    }

    protected BufferedImage[] planche(String nom, Supplier<BufferedImage[]> motifs) {
        BufferedImage[] p = images.planche(ere(), nom);
        if (p != null) {
            return p;
        }
        return images.planchesDerivees(ere() + "/derive-planche/" + nom, () -> {
            BufferedImage[] base = images.planche(Ere.PIXEL_8, nom);
            if (base == null && motifs != null) {
                base = motifs.get();
            }
            if (base == null) {
                return null;
            }
            BufferedImage[] res = new BufferedImage[base.length];
            for (int i = 0; i < base.length; i++) {
                res[i] = deriver(base[i]);
            }
            return res;
        });
    }

    @Override
    public Font police(float taille) {
        return policeFichier(new Font(Font.MONOSPACED, Font.BOLD, 12)).deriveFont(taille);
    }

    @Override
    public double arrondi() {
        return 0;
    }

    @Override
    public void dessinerTexte(Graphics2D g, String texte, double x, double y, Color couleur) {
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(texte, (float) x + 2, (float) y + 2);
        g.setColor(couleur);
        g.drawString(texte, (float) x, (float) y);
    }

    // ------------------------------------------------------------------

    protected BufferedImage tuile(TypeDecor type, int masque, Scene s) {
        switch (type) {
            case MUR: {
                BufferedImage[] sol = planche("sol", null);
                if (sol == null) {
                    return null;
                }
                boolean surface = (masque & HAUT) == 0;
                return sol[surface || sol.length < 2 ? 0 : 1];
            }
            case ROCHER:
                return sprite("rocher", null);
            case ARBRE:
                return sprite("tronc", null);
            case FEUILLE:
                return sprite("feuillage", null);
            case NUAGE:
                return sprite("nuage", null);
            case PICS:
                return sprite("pics", PixelArt::pics);
            case BLOC_A:
            case BLOC_B:
            default:
                return bloc(type.getCouche(), type.getCouche() == s.couche);
        }
    }

    /** Bloc d'une couche du rêve : la terre teintée de la couleur de la couche, ou un fantôme pointillé. */
    protected BufferedImage bloc(Couche couche, boolean actif) {
        String nom = "bloc_" + couche.name().toLowerCase() + (actif ? "" : "_fantome");
        BufferedImage img = images.image(ere(), nom);
        if (img != null) {
            return img;
        }
        return images.derivee(ere() + "/derive/" + nom, () -> {
            if (!actif) {
                return deriver(PixelArt.blocCouche(couche, false));
            }
            BufferedImage[] sol = images.planche(Ere.PIXEL_8, "sol");
            BufferedImage base = sol != null ? sol[sol.length - 1] : PixelArt.blocCouche(couche, true);
            BufferedImage teinte = PixelArt.teinter(base, PixelArt.couleurCouche(couche), 0.45f);
            Graphics2D g = teinte.createGraphics();
            g.setColor(PixelArt.couleurCouche(couche).brighter());
            g.drawRect(0, 0, teinte.getWidth() - 1, teinte.getHeight() - 1);
            g.dispose();
            return deriver(teinte);
        });
    }

    @Override
    public void dessinerDecor(Graphics2D g, TypeDecor type, int masque, int x, int y, Scene s) {
        dessinerImage(g, tuile(type, masque, s), x * C, y * C, C, C);
    }

    @Override
    public void dessinerPorte(Graphics2D g, int x, int y, boolean ouverte, Scene s) {
        BufferedImage[] p = planche("porte", null);
        if (p != null) {
            dessinerImage(g, p[(int) (s.temps * 4) % p.length], x * C, y * C, C, C);
        }
        if (!ouverte) {
            g.setColor(new Color(10, 8, 20, 150));
            g.fillRect(x * C + 4, y * C + 4, C - 8, C - 8);
            dessinerImage(g, images.derivee("cadenas", PixelArt::cadenas), x * C + 15, y * C + 13, 10, 14);
        }
    }

    @Override
    public void dessinerGuide(Graphics2D g, int x, int y, Scene s) {
        BufferedImage[] p = planche("guide", null);
        if (p != null) {
            dessinerImage(g, p[(int) (s.temps * 2) % p.length], x * C, y * C, C, C);
        }
    }

    @Override
    public void dessinerFragment(Graphics2D g, int x, int y, Scene s) {
        int saut = ((int) (s.temps * 3)) % 2 == 0 ? 0 : -2;
        dessinerImage(g, sprite("fragment", PixelArt::fragment), x * C, y * C + saut, C, C);
    }

    @Override
    public void dessinerPomme(Graphics2D g, int x, int y, Scene s) {
        int saut = ((int) (s.temps * 2 + x)) % 2 == 0 ? 0 : -2;
        dessinerImage(g, sprite("pomme", PixelArt::pomme), x * C, y * C + saut, C, C);
    }

    @Override
    public void dessinerCheckpoint(Graphics2D g, int x, int y, boolean actif, Scene s) {
        BufferedImage[] p = planche("checkpoint",
            () -> new BufferedImage[] {PixelArt.checkpoint(false), PixelArt.checkpoint(true)});
        dessinerImage(g, p[actif && p.length > 1 ? 1 : 0], x * C, y * C, C, C);
    }

    @Override
    public void dessinerCauchemar(Graphics2D g, double x, double y, Scene s) {
        BufferedImage[] p = planche("cauchemar",
            () -> new BufferedImage[] {PixelArt.cauchemar(0), PixelArt.cauchemar(1)});
        dessinerImage(g, p[(int) (s.temps * 4) % p.length], x, y, C, C);
    }

    @Override
    public void dessinerNuageMobile(Graphics2D g, double x, double y, Scene s) {
        dessinerImage(g, sprite("nuage_mobile", () -> {
            BufferedImage nuage = images.image(Ere.PIXEL_8, "nuage");
            return nuage == null ? PixelArt.blocCouche(Couche.A, true) : PixelArt.nuageMobile(nuage);
        }), x, y, C, C);
    }

    @Override
    public void dessinerJoueur(Graphics2D g, double x, double y, Pose pose, Scene s) {
        BufferedImage[] repos = planche("joueur_repos", null);
        if (repos == null) {
            return;
        }
        BufferedImage img = repos[(int) (pose.phase() * 2) % repos.length];
        double decalage = 0;
        switch (pose.etat()) {
            case MARCHE -> {
                BufferedImage[] marche = planche("joueur_marche", null);
                int image = (int) (pose.phase() * 8);
                if (marche != null) {
                    img = marche[image % marche.length];
                } else {
                    decalage = image % 2 == 0 ? 0 : -2;
                }
            }
            case SAUT, CHUTE -> {
                BufferedImage[] saut = planche("joueur_saut", null);
                if (saut != null) {
                    img = saut[pose.etat() == Pose.Etat.SAUT ? 0 : saut.length - 1];
                }
            }
            default -> {
            }
        }
        dessinerImage(g, img, x, y + decalage, C, C, pose.versGauche());
    }

    @Override
    public void dessinerCoeur(Graphics2D g, double x, double y, double t, boolean plein) {
        BufferedImage coeur = images.derivee("coeur/" + plein, () -> PixelArt.coeur(plein));
        dessinerImage(g, coeur, x, y + 1, 21, 18);
    }

    @Override
    public void dessinerIconePomme(Graphics2D g, double x, double y, double t) {
        dessinerImage(g, sprite("pomme", PixelArt::pomme), x - 3, y - 3, t + 6, t + 6);
    }

    @Override
    public void dessinerIconeFragment(Graphics2D g, double x, double y, double t) {
        dessinerImage(g, sprite("fragment", PixelArt::fragment), x - 2, y - 2, t + 4, t + 4);
    }
}
