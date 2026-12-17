package fr.polytech.jeu.view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import fr.polytech.jeu.model.ChargeurNiveau;
import fr.polytech.jeu.model.Couche;
import fr.polytech.jeu.model.DefinitionNiveau;
import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.model.Grille;
import fr.polytech.jeu.model.Joueur;
import fr.polytech.jeu.model.Sauvegarde;
import fr.polytech.jeu.view.son.Son;
import fr.polytech.jeu.view.son.Sons;
import fr.polytech.jeu.view.theme.BanqueImages;
import fr.polytech.jeu.view.theme.Mouvement;
import fr.polytech.jeu.view.theme.Theme;
import fr.polytech.jeu.view.theme.Themes;
import fr.polytech.jeu.view.transition.ContexteTransition;
import fr.polytech.jeu.view.transition.Transition;
import fr.polytech.jeu.view.transition.Transitions;

/**
 * Écran d'accueil : menu (continuer, nouvelle partie, choisir un niveau,
 * quitter), choix du niveau avec miniatures, et en fond un petit décor qui
 * traverse les ères pour donner un avant-goût du jeu (avec un bref aperçu
 * du rêve lucide, sans tout dévoiler).
 */
public class PanneauAccueil extends JPanel {

    /** Ce que le menu demande au contrôleur. */
    public interface Actions {
        void continuer();

        void nouvellePartie();

        void choisirNiveau(int index);

        void quitter();
    }

    private enum Mode { MENU, NIVEAUX }

    private enum Phase { ERE, BALAYAGE, FLASH, APERCU, RETOUR }

    private static final String[] DIORAMA = {
        "                    ",
        "                    ",
        "    NNN         NN  ",
        "   NNNNN       NNNN ",
        "                    ",
        "                    ",
        "                    ",
        "                    ",
        "  FFF               ",
        " FFFFF          FFF ",
        "  FFF          FFFFF",
        "   T             T  ",
        "J  T             T P",
        "####################",
        "####################",
    };
    /** Les ères montrées par le teaser, puis un bref aperçu de la dernière. */
    private static final Ere[] CYCLE = {Ere.TERMINAL, Ere.FORMES, Ere.PIXEL_8, Ere.PIXEL_16};
    private static final double DUREE_ERE = 2.6;
    private static final double DUREE_BALAYAGE = 0.7;
    private static final double DUREE_FLASH = 0.3;
    private static final double DUREE_APERCU = 1.1;
    private static final double DUREE_RETOUR = 0.2;
    private static final double CYCLE_TOTAL = CYCLE.length * DUREE_ERE + (CYCLE.length - 1) * DUREE_BALAYAGE
        + DUREE_FLASH + DUREE_APERCU + DUREE_RETOUR;

    private static final Color PANNEAU = new Color(12, 10, 28, 200);
    private static final Color TEXTE = new Color(240, 236, 255);
    private static final Color DISCRET = new Color(170, 165, 200);
    private static final Color ACCENT = new Color(255, 205, 110);

    private final Themes themes;
    private final Sauvegarde sauvegarde;
    private final List<DefinitionNiveau> niveaux;
    private final Grille diorama = ChargeurNiveau.depuisLignes(List.of(DIORAMA));
    private final RenduMonde rendu = new RenduMonde();
    private final Scene scene = new Scene();
    private final Transition balayage = Transitions.balayage();
    private final Map<Integer, BufferedImage> miniatures = new HashMap<>();
    private final Sons sons;
    private Actions actions;

    private BufferedImage imageA;
    private BufferedImage imageB;
    private double temps;
    private Mode mode = Mode.MENU;
    private int choix;
    private int choixNiveau;
    private final List<String> options = new ArrayList<>();
    private final List<Rectangle2D> zonesOptions = new ArrayList<>();
    private final Rectangle2D[] zonesNiveaux;

    public PanneauAccueil(Themes themes, Sauvegarde sauvegarde, List<DefinitionNiveau> niveaux, Sons sons) {
        this.themes = themes;
        this.sauvegarde = sauvegarde;
        this.niveaux = niveaux;
        this.sons = sons;
        this.zonesNiveaux = new Rectangle2D[niveaux.size()];
        setBackground(Color.BLACK);
        setPreferredSize(new Dimension(Ecran.LARGEUR, Ecran.HAUTEUR));
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = zoneSous(e);
                if (i >= 0) {
                    int avant = mode == Mode.MENU ? choix : choixNiveau;
                    if (mode == Mode.MENU) {
                        choix = i;
                    } else {
                        choixNiveau = i;
                    }
                    if (i != avant) {
                        bip();
                    }
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (zoneSous(e) >= 0) {
                    valider();
                }
            }
        };
        addMouseListener(souris);
        addMouseMotionListener(souris);
        ouvrir();
    }

    public void setActions(Actions actions) {
        this.actions = actions;
    }

    /** Appelé à chaque retour sur l'accueil : menu principal, options à jour. */
    public void ouvrir() {
        mode = Mode.MENU;
        options.clear();
        if (sauvegarde.getNiveauMax() > 0) {
            int n = Math.min(sauvegarde.getNiveauMax(), niveaux.size() - 1);
            options.add("Continuer : niveau " + (n + 1));
        }
        options.add("Nouvelle partie");
        options.add("Choisir un niveau");
        options.add("Quitter");
        choix = 0;
        choixNiveau = Math.min(sauvegarde.getNiveauMax(), niveaux.size() - 1);
        miniatures.clear();
    }

    public void avancer(double dt) {
        temps += dt;
    }

    // ------------------------------------------------------------------
    // Navigation (clavier : appelée par le contrôleur)
    // ------------------------------------------------------------------

    private void bip() {
        sons.jouer(Son.MENU_DEPLACER, Ere.REVE);
    }

    public void haut() {
        bip();
        if (mode == Mode.MENU) {
            choix = (choix + options.size() - 1) % options.size();
        } else if (choixNiveau >= 4) {
            choixNiveau = Math.min(choixNiveau - 4, 3);
        }
    }

    public void bas() {
        bip();
        if (mode == Mode.MENU) {
            choix = (choix + 1) % options.size();
        } else if (choixNiveau < 4) {
            choixNiveau = Math.min(niveaux.size() - 1, choixNiveau + 4);
        }
    }

    public void gauche() {
        if (mode == Mode.NIVEAUX) {
            bip();
            choixNiveau = (choixNiveau + niveaux.size() - 1) % niveaux.size();
        }
    }

    public void droite() {
        if (mode == Mode.NIVEAUX) {
            bip();
            choixNiveau = (choixNiveau + 1) % niveaux.size();
        }
    }

    public void valider() {
        if (actions == null) {
            return;
        }
        if (mode == Mode.NIVEAUX) {
            if (sauvegarde.estDebloque(choixNiveau)) {
                sons.jouer(Son.MENU_VALIDER, Ere.REVE);
                actions.choisirNiveau(choixNiveau);
            } else {
                sons.jouer(Son.COUCHE_REFUSEE, Ere.REVE);
            }
            return;
        }
        sons.jouer(Son.MENU_VALIDER, Ere.REVE);
        String option = options.get(choix);
        if (option.startsWith("Continuer")) {
            actions.continuer();
        } else if (option.equals("Nouvelle partie")) {
            actions.nouvellePartie();
        } else if (option.equals("Choisir un niveau")) {
            mode = Mode.NIVEAUX;
        } else {
            actions.quitter();
        }
    }

    public void retour() {
        if (mode == Mode.NIVEAUX) {
            mode = Mode.MENU;
        }
    }

    private int zoneSous(MouseEvent e) {
        Point2D p = Ecran.versLogique(e.getPoint(), getWidth(), getHeight());
        if (mode == Mode.MENU) {
            for (int i = 0; i < zonesOptions.size(); i++) {
                if (zonesOptions.get(i).contains(p)) {
                    return i;
                }
            }
        } else {
            for (int i = 0; i < zonesNiveaux.length; i++) {
                if (zonesNiveaux[i] != null && zonesNiveaux[i].contains(p)) {
                    return i;
                }
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Dessin
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        dessinerTeaser(g);
        g.transform(Ecran.transformation(getWidth(), getHeight()));
        g.clip(new Rectangle(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR));
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (mode == Mode.MENU) {
            dessinerMenu(g);
        } else {
            dessinerNiveaux(g);
        }
        g.dispose();
        Toolkit.getDefaultToolkit().sync();
    }

    /** Le décor du teaser, dans l'ère du moment, avec le logo. */
    private void dessinerTeaser(Graphics2D g) {
        int l = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        if (imageA == null || imageA.getWidth() != l || imageA.getHeight() != h) {
            imageA = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB);
            imageB = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB);
        }
        double t = temps % CYCLE_TOTAL;
        Ere ereA = CYCLE[0];
        Ere ereB = null;
        Phase phase = Phase.ERE;
        double avancement = 0;
        for (int i = 0; i < CYCLE.length; i++) {
            if (t < DUREE_ERE) {
                ereA = CYCLE[i];
                break;
            }
            t -= DUREE_ERE;
            if (i < CYCLE.length - 1) {
                if (t < DUREE_BALAYAGE) {
                    ereA = CYCLE[i];
                    ereB = CYCLE[i + 1];
                    phase = Phase.BALAYAGE;
                    avancement = t / DUREE_BALAYAGE;
                    break;
                }
                t -= DUREE_BALAYAGE;
            } else if (t < DUREE_FLASH) {
                ereA = CYCLE[i];
                phase = Phase.FLASH;
                avancement = t / DUREE_FLASH;
                break;
            } else if (t < DUREE_FLASH + DUREE_APERCU) {
                ereA = Ere.REVE;
                phase = Phase.APERCU;
                avancement = (t - DUREE_FLASH) / DUREE_APERCU;
                break;
            } else {
                ereA = Ere.REVE;
                phase = Phase.RETOUR;
                avancement = (t - DUREE_FLASH - DUREE_APERCU) / DUREE_RETOUR;
                break;
            }
        }
        rendreDiorama(ereA, imageA);
        if (phase == Phase.BALAYAGE) {
            rendreDiorama(ereB, imageB);
            balayage.dessiner(g, imageA, imageB, avancement, new ContexteTransition(l, h, null, null, null, ""));
        } else {
            g.drawImage(imageA, 0, 0, null);
        }
        Composite avant = g.getComposite();
        if (phase == Phase.FLASH) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Courbes.entree(avancement)));
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, l, h);
        } else if (phase == Phase.APERCU && avancement < 0.4) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - avancement / 0.4)));
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, l, h);
        } else if (phase == Phase.RETOUR) {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, l, h);
        }
        g.setComposite(avant);
    }

    private void rendreDiorama(Ere ere, BufferedImage cible) {
        Theme theme = themes.pour(ere);
        Graphics2D g = cible.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, cible.getWidth(), cible.getHeight());
        g.transform(Ecran.transformation(cible.getWidth(), cible.getHeight()));
        g.clip(new Rectangle(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR));
        // le héros traverse le décor jusqu'à la porte, en boucle
        double cycle = temps % 9.0;
        double x = Math.min(18.6, 0.3 + cycle * 2.6);
        if (theme.mouvement() == Mouvement.SACCADE) {
            x = Math.floor(x);
        }
        scene.grille = diorama;
        scene.joueurX = x;
        scene.joueurY = 12;
        scene.joueurVisible = cycle < 7.4;
        scene.pose = new Pose(x < 18.6 ? Pose.Etat.MARCHE : Pose.Etat.REPOS, false, temps, 1);
        scene.porteOuverte = true;
        scene.marcheActive = false;
        scene.couche = Couche.A;
        scene.cameraX = 0;
        scene.cameraY = 0;
        scene.temps = temps;
        scene.particules = null;
        rendu.dessiner(g, theme, scene);
        g.setColor(new Color(0, 0, 0, 70));
        g.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        Graphics2D titre = (Graphics2D) g.create();
        theme.preparer(titre);
        theme.dessinerTitre(titre, "1ception", Ecran.LARGEUR / 2.0, 112, temps);
        titre.dispose();
        g.dispose();
    }

    private void dessinerMenu(Graphics2D g) {
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, 22);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        double pas = 46;
        double l = 380;
        double h = options.size() * pas + 30;
        double x = (Ecran.LARGEUR - l) / 2;
        double y = 222;
        g.setColor(PANNEAU);
        g.fill(new RoundRectangle2D.Double(x, y, l, h, 22, 22));
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(new Color(255, 255, 255, 60));
        g.draw(new RoundRectangle2D.Double(x, y, l, h, 22, 22));
        zonesOptions.clear();
        for (int i = 0; i < options.size(); i++) {
            double ty = y + 22 + i * pas;
            Rectangle2D zone = new Rectangle2D.Double(x + 14, ty, l - 28, pas - 6);
            zonesOptions.add(zone);
            boolean choisi = i == choix;
            if (choisi) {
                g.setPaint(new GradientPaint((float) zone.getX(), 0, new Color(255, 205, 110, 70),
                    (float) zone.getMaxX(), 0, new Color(255, 205, 110, 10)));
                g.fill(new RoundRectangle2D.Double(zone.getX(), zone.getY(), zone.getWidth(), zone.getHeight(), 14, 14));
                g.setColor(ACCENT);
                g.fill(new RoundRectangle2D.Double(zone.getX(), zone.getY() + 6, 5, zone.getHeight() - 12, 4, 4));
            }
            g.setColor(choisi ? ACCENT : TEXTE);
            String texte = options.get(i);
            g.drawString(texte, (float) (x + (l - fm.stringWidth(texte)) / 2),
                (float) (zone.getCenterY() + fm.getAscent() / 2.0 - 3));
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        FontMetrics fa = g.getFontMetrics();
        String aide = "↑ ↓ choisir   ·   Entrée valider   ·   F11 plein écran   ·   M son "
            + (sons.estActif() ? "activé" : "coupé");
        g.setColor(DISCRET);
        g.drawString(aide, (float) ((Ecran.LARGEUR - fa.stringWidth(aide)) / 2), Ecran.HAUTEUR - 18);
    }

    private void dessinerNiveaux(Graphics2D g) {
        g.setColor(new Color(8, 6, 20, 175));
        g.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
        FontMetrics fm = g.getFontMetrics();
        String titre = "Choisir un niveau";
        g.setColor(TEXTE);
        g.drawString(titre, (float) ((Ecran.LARGEUR - fm.stringWidth(titre)) / 2), 62);

        double lc = 168;
        double hm = 126;
        double hc = hm + 52;
        double ecart = 24;
        for (int i = 0; i < niveaux.size(); i++) {
            int ligne = i < 4 ? 0 : 1;
            int col = i < 4 ? i : i - 4;
            int parLigne = ligne == 0 ? Math.min(4, niveaux.size()) : niveaux.size() - 4;
            double x0 = (Ecran.LARGEUR - (parLigne * lc + (parLigne - 1) * ecart)) / 2;
            double x = x0 + col * (lc + ecart);
            double y = 92 + ligne * (hc + 26);
            zonesNiveaux[i] = new Rectangle2D.Double(x, y, lc, hc);
            dessinerCarte(g, i, x, y, lc, hm, hc, i == choixNiveau);
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        FontMetrics fa = g.getFontMetrics();
        String aide = "← → ↑ ↓ choisir   ·   Entrée jouer   ·   Échap retour";
        g.setColor(DISCRET);
        g.drawString(aide, (float) ((Ecran.LARGEUR - fa.stringWidth(aide)) / 2), Ecran.HAUTEUR - 22);
    }

    private void dessinerCarte(Graphics2D g, int i, double x, double y, double l, double hm, double h, boolean choisi) {
        DefinitionNiveau d = niveaux.get(i);
        boolean ouvert = sauvegarde.estDebloque(i);
        RoundRectangle2D carte = new RoundRectangle2D.Double(x, y, l, h, 16, 16);
        g.setColor(new Color(20, 18, 40, 235));
        g.fill(carte);
        Graphics2D gc = (Graphics2D) g.create();
        gc.clip(new RoundRectangle2D.Double(x, y, l, hm, 16, 16));
        if (ouvert) {
            gc.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gc.drawImage(miniature(i), (int) x, (int) y, (int) l, (int) hm, null);
        } else {
            gc.setColor(new Color(36, 32, 60));
            gc.fill(new Rectangle2D.Double(x, y, l, hm));
            dessinerCadenas(gc, x + l / 2, y + hm / 2);
        }
        gc.dispose();
        g.setStroke(new BasicStroke(choisi ? 3f : 1.5f));
        g.setColor(choisi ? ACCENT : new Color(255, 255, 255, 50));
        g.draw(carte);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        String nom = ouvert ? (i + 1) + ". " + d.getNom() : (i + 1) + ". ???";
        g.setColor(choisi ? ACCENT : TEXTE);
        g.drawString(nom, (float) (x + 10), (float) (y + hm + 21));
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        g.setColor(DISCRET);
        g.drawString(ouvert ? d.getEre().getNom() : "Verrouillé", (float) (x + 10), (float) (y + hm + 40));
    }

    private static void dessinerCadenas(Graphics2D g, double cx, double cy) {
        g.setColor(new Color(150, 145, 190));
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - 12, cy - 26, 24, 30, 0, 180, Arc2D.OPEN));
        g.fill(new RoundRectangle2D.Double(cx - 18, cy - 10, 36, 28, 8, 8));
        g.setColor(new Color(36, 32, 60));
        g.fill(new RoundRectangle2D.Double(cx - 3, cy - 2, 6, 12, 4, 4));
    }

    /** Miniature d'un niveau : sa carte au départ du joueur, dans son ère. Calculée une fois. */
    private BufferedImage miniature(int i) {
        return miniatures.computeIfAbsent(i, k -> {
            DefinitionNiveau d = niveaux.get(k);
            Grille g = d.creerGrille();
            Joueur j = g.trouver(Joueur.class).get(0);
            Scene s = new Scene();
            s.grille = g;
            s.joueurX = j.getX();
            s.joueurY = j.getY();
            s.pose = Pose.REPOS;
            s.porteOuverte = true;
            s.marcheActive = false;
            s.couche = Couche.A;
            s.temps = 0.6;
            s.cameraX = Scene.cameraCentree(j.getX() + 7, Ecran.LARGEUR, g.getLargeur());
            s.cameraY = Scene.cameraCentree(j.getY(), Ecran.HAUTEUR, g.getHauteur());
            BufferedImage img = new BufferedImage(Ecran.LARGEUR, Ecran.HAUTEUR, BufferedImage.TYPE_INT_RGB);
            Graphics2D gi = img.createGraphics();
            new RenduMonde().dessiner(gi, themes.pour(d.getEre()), s);
            gi.dispose();
            return BanqueImages.reduire(img, 336, 252);
        });
    }
}
