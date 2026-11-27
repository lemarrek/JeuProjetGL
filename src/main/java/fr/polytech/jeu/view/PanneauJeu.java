package fr.polytech.jeu.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;

import javax.swing.JPanel;

import fr.polytech.jeu.model.Decor;
import fr.polytech.jeu.model.Element;
import fr.polytech.jeu.model.Grille;
import fr.polytech.jeu.model.Joueur;
import fr.polytech.jeu.model.Model;
import fr.polytech.jeu.model.Porte;

/**
 * Dessine la grille du modèle, avec une caméra centrée sur le joueur. Ne
 * modifie jamais le modèle : elle ne fait que le lire.
 */
public class PanneauJeu extends JPanel {

    /**
     * Taille d'une case à l'écran, en pixels (c'est le "zoom").
     */
    private static final int TAILLE_CASE = 40;

    private static final Color FOND = new Color(24, 22, 40);

    private static final Font POLICE_LETTRE = new Font(Font.MONOSPACED, Font.BOLD, TAILLE_CASE * 6 / 10);

    private static final Color COULEUR_BOT = new Color(180, 120, 255);

    private final Model model;

    // ---- Images chargées une seule fois ----
    private BufferedImage imgJ;
    private BufferedImage imgP;
    private BufferedImage imgMur; // pour "#"
    private BufferedImage imgF;
    private BufferedImage imgT;
    private BufferedImage imgN;
    private BufferedImage imgR;
    private BufferedImage imgB;

    public PanneauJeu(Model model) {
        this.model = model;
        setPreferredSize(new Dimension(800, 600));
        setBackground(FOND);
        chargerImages();
    }

    /**
     * Charge toutes les images en mémoire au démarrage du panneau.
     */
    private void chargerImages() {
        imgJ = chargerUneImage("/assets/J.png");
        imgP = chargerUneImage("/assets/P.png");
        imgMur = chargerUneImage("/assets/Mur.png"); // ou "/assets/#.png" selon le nom de ton fichier
        imgF = chargerUneImage("/assets/F.png");
        imgT = chargerUneImage("/assets/T.png");
        imgN = chargerUneImage("/assets/N.png");
        imgR = chargerUneImage("/assets/R.png");
        imgB = chargerUneImage("/assets/B.png");
    }

    private BufferedImage chargerUneImage(String chemin) {
        try {
            var stream = getClass().getResourceAsStream(chemin);
            if (stream != null) {
                return ImageIO.read(stream);
            } else {
                System.err.println("Image introuvable : " + chemin);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g); // efface avec la couleur de fond
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Grille grille = model.getGrille();
        Joueur joueur = model.getJoueur();
        int niveau = niveauGraphique();
        // ---- Caméra : décalage pour que le joueur soit au centre du panneau ----
        int decalageX = calculerDecalage(joueur.getX(), getWidth(), grille.getLargeur());
        int decalageY = calculerDecalage(joueur.getY(), getHeight(), grille.getHauteur());

        // ---- Dessin de toutes les cases ----
        for (int y = 0; y < grille.getHauteur(); y++) {
            for (int x = 0; x < grille.getLargeur(); x++) {
                int px = x * TAILLE_CASE - decalageX;
                int py = y * TAILLE_CASE - decalageY;

                // on ne dessine pas ce qui sort de l'écran
                if (px + TAILLE_CASE < 0 || py + TAILLE_CASE < 0 || px > getWidth() || py > getHeight()) {
                    continue;
                }
                for (Element e : grille.getCase(x, y).getElements()) {
                    paintElement(g2, e, px, py, niveau);
                }
            }
        }
        dessinerInterface(g2, joueur);
        if (model.estPartieGagnee()) {
            g2.setColor(Color.WHITE);
            g2.drawString("Vous avez atteint le rêve le plus profond !", 20, 30);
        }
    }

    private static final Color LUEUR = new Color(170, 220, 255, 200);
    private static final Font POLICE_INTERFACE = new Font(Font.SANS_SERIF, Font.BOLD, 14);

    /** Liseré lumineux au-dessus des branches/nuages quand la capacité est active. */
    private void dessinerLueur(Graphics2D g, Element e, int px, int py) {
        if (model.getJoueur().estMarcheDesRevesActive()
                && e instanceof Decor && ((Decor) e).getType().estPlateforme()) {
            g.setColor(LUEUR);
            g.fillRect(px + 2, py, TAILLE_CASE - 4, 3);
        }
    }

    /** État de la capacité + bulle de dialogue du bot. */
    private void dessinerInterface(Graphics2D g, Joueur joueur) {
        g.setFont(POLICE_INTERFACE);
        if (joueur.possedeMarcheDesReves()) {
            boolean active = joueur.estMarcheDesRevesActive();
            g.setColor(active ? LUEUR : Color.GRAY);
            g.drawString("Marche des rêves : " + (active ? "ACTIVE" : "inactive") + "  [A]", 20, getHeight() - 20);
        }

        String texte = model.getMessage();
        if (texte == null && model.botProche() != null) {
            texte = "[E] Parler";
        }
        if (texte != null) {
            FontMetrics fm = g.getFontMetrics();
            int largeur = Math.min(fm.stringWidth(texte) + 20, getWidth() - 20);
            int x = (getWidth() - largeur) / 2;
            int y = 50;
            g.setColor(new Color(0, 0, 0, 180));
            g.fillRoundRect(x, y, largeur, fm.getHeight() + 12, 12, 12);
            g.setColor(Color.WHITE);
            g.drawString(texte, x + 10, y + 6 + fm.getAscent());
        }
    }

    private int niveauGraphique() {
        return model.getProfondeur();
    }

    /**
     * Calcule le décalage (en pixels) pour centrer la caméra sur une case, sans
     * montrer de vide au-delà des bords de la carte.
     */
    private int calculerDecalage(int caseJoueur, int tailleEcran, int nbCases) {
        int tailleCarte = nbCases * TAILLE_CASE;
        if (tailleCarte <= tailleEcran) {
            return -(tailleEcran - tailleCarte) / 2; // carte plus petite que l'écran : on la centre
        }
        int decalage = caseJoueur * TAILLE_CASE + TAILLE_CASE / 2 - tailleEcran / 2;
        return Math.max(0, Math.min(decalage, tailleCarte - tailleEcran));
    }

    /**
     * Choisit comment dessiner chaque type d'élément (formes simples en
     * attendant les images).
     */
    private void dessinerLettre(Graphics2D g, String texte, Color couleur, int px, int py) {
        g.setFont(POLICE_LETTRE);
        g.setColor(couleur);
        FontMetrics fm = g.getFontMetrics();

        // horizontal : on retire la moitié de la largeur du texte
        int x = px + (TAILLE_CASE - fm.stringWidth(texte)) / 2;
        // vertical : on part du centre de la case et on descend de la moitié de la hauteur des lettres
        int y = py + (TAILLE_CASE - fm.getHeight()) / 2 + fm.getAscent();

        g.drawString(texte, x, y);
    }

    private void paintElement(Graphics2D g, Element e, int px, int py, int niveau) {
        switch (niveau) {
            case 0:
                dessinerLettre(g, e.toString(), couleurDe(e), px, py);
                break;
            case 1:
                dessinerFormBasiqueLvl2(g, e, px, py);
                break;
            case 2:
                dessinerFormBasiqueLvl3(g, e, px, py);
                break;
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
            default:
                dessinerFormBasiqueLvl3(g, e, px, py);
                break;
        }
        dessinerLueur(g, e, px, py);
    }
    
    private Color couleurDe(Element e) {
        switch (e.toString()) {
            case "J":
                return new Color(230, 90, 90);   // Rouge
            case "P":
                return new Color(255, 255, 20);  // Jaune
            case "#":
                return Color.BLACK;              // Noir
            case "F":
                return Color.GREEN;              // Vert
            case "T":
                return new Color(137, 81, 41);   // Marron
            case "N":
                return Color.WHITE;              // Blanc
            case "R":
                return new Color(85, 85, 85);    // Gris
            case "B":
                return COULEUR_BOT;              // Violet
            default:
                return Color.WHITE;
        }
    }

    private void dessinerFormBasiqueLvl2(Graphics2D g, Element e, int px, int py) {
        switch (e.toString()) {
            case "J":
                g.setColor(new Color(230, 90, 90));
                g.fillOval(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
            case "P":
                g.setColor(new Color(255, 255, 20));
                g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
            case "#":
                g.setColor(Color.BLACK);
                g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
            case "F":
                g.setColor(Color.GREEN);
                g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
            case "T":
                g.setColor(new Color(137, 81, 41));
                g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
            case "N":
                g.setColor(Color.WHITE);
                g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
            case "R":
                g.setColor(new Color(85, 85, 85));
                g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
            case "B":
                g.setColor(COULEUR_BOT);
                g.fillOval(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
            default:
                g.setColor(Color.WHITE);
                g.drawRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
        }
    }

    private void dessinerFormBasiqueLvl3(Graphics2D g, Element e, int px, int py) {
        switch (e.toString()) {
            case "J":
                if (imgJ != null) {
                    g.drawImage(imgJ, px, py, TAILLE_CASE, TAILLE_CASE, null);
                } else {
                    g.setColor(new Color(230, 90, 90));
                    g.fillOval(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                }
                break;
            case "P":
                if (imgP != null) {
                    g.drawImage(imgP, px, py, TAILLE_CASE, TAILLE_CASE, null);
                } else {
                    g.setColor(new Color(255, 255, 20));
                    g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                }
                break;
            case "#":
                if (imgMur != null) {
                    g.drawImage(imgMur, px, py, TAILLE_CASE, TAILLE_CASE, null);
                } else {
                    g.setColor(Color.BLACK);
                    g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                }
                break;
            case "F":
                if (imgF != null) {
                    g.drawImage(imgF, px, py, TAILLE_CASE, TAILLE_CASE, null);
                } else {
                    g.setColor(Color.GREEN);
                    g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                }
                break;
            case "T":
                if (imgT != null) {
                    g.drawImage(imgT, px, py, TAILLE_CASE, TAILLE_CASE, null);
                } else {
                    g.setColor(new Color(137, 81, 41)); // Marron corrigé ici
                    g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                }
                break;
            case "N":
                if (imgN != null) {
                    g.drawImage(imgN, px, py, TAILLE_CASE, TAILLE_CASE, null);
                } else {
                    g.setColor(Color.WHITE);
                    g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                }
                break;
            case "R":
                if (imgR != null) {
                    g.drawImage(imgR, px, py, TAILLE_CASE, TAILLE_CASE, null);
                } else {
                    g.setColor(new Color(85, 85, 85));
                    g.fillRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                }
                break;
            case "B":
                if (imgB != null) {
                    g.drawImage(imgB, px, py, TAILLE_CASE, TAILLE_CASE, null);
                } else {
                    g.setColor(COULEUR_BOT);
                    g.fillOval(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                }
                break;
            default:
                g.setColor(Color.WHITE);
                g.drawRect(px + 5, py + 5, TAILLE_CASE - 10, TAILLE_CASE - 10);
                break;
        }
    }
}