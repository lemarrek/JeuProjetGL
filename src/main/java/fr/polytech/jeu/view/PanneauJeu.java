package fr.polytech.jeu.view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

import javax.swing.JPanel;

import fr.polytech.jeu.model.Capacite;
import fr.polytech.jeu.model.Cauchemar;
import fr.polytech.jeu.model.Couche;
import fr.polytech.jeu.model.DefinitionNiveau;
import fr.polytech.jeu.model.Direction;
import fr.polytech.jeu.model.Element;
import fr.polytech.jeu.model.EtatPartie;
import fr.polytech.jeu.model.Evenement;
import fr.polytech.jeu.model.Grille;
import fr.polytech.jeu.model.Joueur;
import fr.polytech.jeu.model.Model;
import fr.polytech.jeu.model.NuageMobile;
import fr.polytech.jeu.model.Porte;
import fr.polytech.jeu.view.son.Son;
import fr.polytech.jeu.view.son.Sons;
import fr.polytech.jeu.view.theme.InfosHUD;
import fr.polytech.jeu.view.theme.Mouvement;
import fr.polytech.jeu.view.theme.Theme;
import fr.polytech.jeu.view.theme.Themes;
import fr.polytech.jeu.view.transition.ContexteTransition;
import fr.polytech.jeu.view.transition.Transition;

/**
 * Affiche la partie. Ne modifie jamais le modèle : il le lit à chaque image
 * (60 par seconde), fait glisser ce qui bouge entre les cases selon l'ère,
 * gère la caméra, les effets, l'interface, la pause et les transitions.
 */
public class PanneauJeu extends JPanel {

    /** Ce que le menu de pause demande au contrôleur. */
    public interface Actions {
        void reprendre();

        void recommencer();

        void menuPrincipal();
    }

    /** Une image du jeu et la position (en pixels du panneau) du joueur et de la porte. */
    public record Capture(BufferedImage image, Point2D joueur, Point2D porte) {
    }

    private static final int C = Ecran.TAILLE_CASE;
    private static final String[] OPTIONS_PAUSE = {"Reprendre", "Recommencer le niveau", "Menu principal"};
    private static final double DUREE_ASTUCE = 7.5;
    /** Durée du fondu (en direct) entre les deux couches du rêve. */
    private static final double DUREE_BASCULE = 0.24;

    private final Model model;
    private final Themes themes;
    private final double dureeTic;
    private final RenduMonde rendu = new RenduMonde();
    private final Scene scene = new Scene();
    private final Particules particules = new Particules();
    private final Random hasard = new Random();
    private final Sons sons;
    private Actions actions;

    private double temps;
    private double tempsNiveau;
    private boolean positionsAJour;
    private double joueurX;
    private double joueurY;
    private double cameraX;
    private double cameraY;
    private double anticipation;
    private double phaseAnimation;
    private double etirement = 1;
    private double secousse;
    private double clignotement;
    private double voileNoir;
    private double effetCouche;
    private String texteAnnonce;
    private double annonce;

    private int choixPause;
    private final Rectangle2D[] zonesPause = new Rectangle2D[OPTIONS_PAUSE.length];

    private Transition transition;
    private BufferedImage imageAvant;
    private BufferedImage imageApres;
    private ContexteTransition contexte;
    private double debutTransition;
    private Runnable finTransition;

    public PanneauJeu(Model model, Themes themes, double dureeTic, Sons sons) {
        this.model = model;
        this.themes = themes;
        this.dureeTic = dureeTic;
        this.sons = sons;
        setBackground(Color.BLACK);
        setPreferredSize(new java.awt.Dimension(Ecran.LARGEUR, Ecran.HAUTEUR));
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = optionPauseSous(e);
                if (i >= 0) {
                    choixPause = i;
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int i = optionPauseSous(e);
                if (i >= 0) {
                    choixPause = i;
                    validerPause();
                }
            }
        };
        addMouseListener(souris);
        addMouseMotionListener(souris);
    }

    public void setActions(Actions actions) {
        this.actions = actions;
    }

    /** Le thème qui dessine le niveau en cours (au dernier niveau, il dépend de la couche du rêve). */
    public Theme themeCourant() {
        return themes.pour(model.getDefinition(), model.getGrille().getCoucheActive());
    }

    /**
     * Le thème qui règle les déplacements, la caméra et les effets : toujours
     * celui de l'ère du niveau. Au dernier niveau, la couche 8-bit garde donc la
     * même fluidité et la même caméra que la couche HD : rien ne saute à la bascule.
     */
    private Theme themeMouvement() {
        return themes.pour(model.getDefinition().getEre());
    }

    /** Petit message temporaire en bas de l'écran (par exemple « Son coupé »). */
    public void annoncer(String texte) {
        texteAnnonce = texte;
        annonce = 1.6;
    }

    // ------------------------------------------------------------------
    // Animation (appelée par la boucle de rendu, environ 60 fois par seconde)
    // ------------------------------------------------------------------

    public void avancer(double dt) {
        temps += dt;
        if (transition != null && temps - debutTransition >= transition.duree()) {
            terminerTransition();
        }
        if (model.getEtatPartie() == EtatPartie.PAUSE) {
            return;
        }
        tempsNiveau += dt;
        Theme t = themeMouvement();
        mettreAJourPositions(t, dt);
        mettreAJourCamera(t, dt);
        mettreAJourPose(t, dt);
        if (t.effets()) {
            particules.avancer(dt);
            t.ambiance(particules, scene, dt);
        }
        secousse = Math.max(0, secousse - dt);
        clignotement = Math.max(0, clignotement - dt);
        voileNoir = Math.max(0, voileNoir - dt);
        effetCouche = Math.max(0, effetCouche - dt);
        annonce = Math.max(0, annonce - dt);
    }

    private void mettreAJourPositions(Theme t, double dt) {
        Joueur j = model.getJoueur();
        if (!positionsAJour) {
            joueurX = j.getX();
            joueurY = j.getY();
            scene.positions.clear();
            positionsAJour = true;
        }
        double[] p = approcher(t.mouvement(), joueurX, joueurY, j.getX(), j.getY(), dt, 1);
        joueurX = p[0];
        joueurY = p[1];
        for (Cauchemar c : model.getCauchemars()) {
            suivre(c, t, dt);
        }
        for (NuageMobile n : model.getNuagesMobiles()) {
            suivre(n, t, dt);
        }
    }

    private void suivre(Element e, Theme t, double dt) {
        Point2D.Double p = scene.positions.get(e);
        if (p == null) {
            p = new Point2D.Double(e.getX(), e.getY());
            scene.positions.put(e, p);
        }
        double[] r = approcher(t.mouvement(), p.x, p.y, e.getX(), e.getY(), dt, Model.TICS_PAR_PAS_MOBILE);
        p.x = r[0];
        p.y = r[1];
    }

    /** Rapproche la position affichée de la case cible, selon le mode de mouvement de l'ère. */
    private double[] approcher(Mouvement mouvement, double x, double y, double cx, double cy, double dt, int ticsParCase) {
        double dx = cx - x;
        double dy = cy - y;
        if (mouvement == Mouvement.SACCADE || Math.abs(dx) > 2.6 || Math.abs(dy) > 2.6) {
            return new double[] {cx, cy};
        }
        if (mouvement == Mouvement.GLISSE) {
            double pas = dt / (dureeTic * ticsParCase);
            return new double[] {x + Math.max(-pas, Math.min(pas, dx)), y + Math.max(-pas, Math.min(pas, dy))};
        }
        double tau = 0.055 * ticsParCase;
        return new double[] {Courbes.amortir(x, cx, tau, dt), Courbes.amortir(y, cy, tau, dt)};
    }

    private void mettreAJourCamera(Theme t, double dt) {
        Grille g = model.getGrille();
        double cible = 0;
        if (t.cameraAnticipe()) {
            cible = model.getJoueur().getRegard() == Direction.GAUCHE ? -1.5 : 1.5;
        }
        anticipation = t.cameraAnticipe() ? Courbes.amortir(anticipation, cible, 0.9, dt) : 0;
        double cx = Scene.cameraCentree(joueurX + anticipation, Ecran.LARGEUR, g.getLargeur());
        double cy = Scene.cameraCentree(joueurY, Ecran.HAUTEUR, g.getHauteur());
        if (t.cameraAmortie() && dt > 0) {
            cameraX = Courbes.amortir(cameraX, cx, 0.16, dt);
            cameraY = Courbes.amortir(cameraY, cy, 0.2, dt);
        } else {
            cameraX = cx;
            cameraY = cy;
        }
    }

    private void mettreAJourPose(Theme t, double dt) {
        Joueur j = model.getJoueur();
        boolean bouge = Math.abs(j.getX() - joueurX) > 0.03
            || (model.getIntention() != null && j.getEtat() == fr.polytech.jeu.model.EtatJoueur.AU_SOL);
        Pose.Etat etat = switch (j.getEtat()) {
            case EN_SAUT -> Pose.Etat.SAUT;
            case EN_CHUTE -> Pose.Etat.CHUTE;
            default -> bouge ? Pose.Etat.MARCHE : Pose.Etat.REPOS;
        };
        phaseAnimation += dt;
        etirement = Courbes.amortir(etirement, 1, 0.09, dt);
        scene.pose = new Pose(etat, j.getRegard() == Direction.GAUCHE, phaseAnimation, t.effets() ? etirement : 1);
    }

    /** Réaction visuelle aux événements du modèle. */
    public void surEvenement(Evenement e) {
        Theme t = themeMouvement();
        Joueur j = model.getJoueur();
        double px = (j.getX() + 0.5) * C;
        double py = (j.getY() + 1) * C;
        Color poussiere = new Color(230, 220, 200);
        switch (e) {
            case NIVEAU_CHARGE -> {
                positionsAJour = false;
                particules.vider();
                tempsNiveau = 0;
                anticipation = 0;
                etirement = 1;
                clignotement = 0;
                effetCouche = 0;
                mettreAJourPositions(t, 0);
                mettreAJourCamera(t, 0);
                mettreAJourPose(t, 0);
                if (model.aDesCouches()) {
                    prechauffer();
                }
            }
            case SAUT -> {
                if (t.effets()) {
                    etirement = 1.22;
                    particules.emettre(px, py, 6, poussiere, 40, 0.35, 4, 60, false);
                }
            }
            case ATTERRISSAGE -> {
                if (t.effets()) {
                    etirement = 0.8;
                    particules.emettre(px, py, 8, poussiere, 55, 0.4, 4, 80, false);
                }
            }
            case FRAGMENT -> {
                if (t.effets()) {
                    particules.emettre(px, py - C / 2.0, 26, new Color(140, 225, 255), 130, 0.8, 4, 30, true);
                }
            }
            case PORTE_OUVERTE -> {
                if (t.effets()) {
                    Porte porte = model.getPorte();
                    particules.emettre((porte.getX() + 0.5) * C, (porte.getY() + 0.5) * C, 30,
                        new Color(255, 214, 110), 110, 1.0, 5, 0, true);
                }
            }
            case CHECKPOINT -> {
                if (t.effets()) {
                    particules.emettre(px, py - C * 0.7, 16, new Color(255, 214, 120), 70, 0.8, 4, -10, true);
                }
            }
            case DEGAT -> {
                clignotement = 1.0;
                if (t.effets()) {
                    secousse = 0.35;
                    particules.emettre(px, py - C / 2.0, 14, new Color(255, 90, 110), 120, 0.5, 4, 120, false);
                }
            }
            case MORT -> {
                voileNoir = 0.7;
                clignotement = 0;
            }
            case ENNEMI_ECRASE -> {
                if (t.effets()) {
                    particules.emettre(px, py, 18, new Color(120, 70, 170), 90, 0.6, 7, -20, false);
                }
            }
            case COUCHE -> effetCouche = DUREE_BASCULE;
            case COUCHE_REFUSEE -> {
                if (t.effets()) {
                    secousse = 0.15;
                }
            }
            case POMME_RAMASSEE -> {
                if (t.effets()) {
                    particules.emettre(px, py - C / 2.0, 10, new Color(255, 120, 120), 60, 0.5, 3, -20, true);
                }
            }
            case SOIN -> {
                if (t.effets()) {
                    particules.emettre(px, py - C / 2.0, 20, new Color(255, 120, 150), 80, 0.9, 4, -40, true);
                    particules.emettre(px, py - C / 2.0, 8, new Color(140, 255, 160), 60, 0.7, 3, -30, true);
                }
            }
            case ETAT_PARTIE -> {
                if (model.getEtatPartie() == EtatPartie.PAUSE) {
                    choixPause = 0;
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------
    // Dessin
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        if (transition != null) {
            dessinerTransition(g);
        } else {
            g.transform(Ecran.transformation(getWidth(), getHeight()));
            g.clip(new Rectangle(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR));
            dessinerImage(g, themeCourant(), true);
        }
        g.dispose();
        Toolkit.getDefaultToolkit().sync();
    }

    private void remplirScene(Theme t, Couche couche) {
        Joueur j = model.getJoueur();
        scene.grille = model.getGrille();
        scene.joueurX = joueurX;
        scene.joueurY = joueurY;
        scene.joueurVisible = clignotement <= 0 || ((int) (clignotement * 14)) % 2 == 0;
        scene.porteOuverte = model.estPorteOuverte();
        scene.marcheActive = j.estMarcheDesRevesActive();
        scene.couche = couche;
        double sx = 0;
        double sy = 0;
        boolean effets = themeMouvement().effets();
        if (secousse > 0 && effets) {
            double force = 9 * secousse / 0.35;
            sx = (hasard.nextDouble() - 0.5) * force;
            sy = (hasard.nextDouble() - 0.5) * force;
        }
        int f = t.facteurPixel();
        scene.cameraX = f > 1 ? Math.round(cameraX / f) * (double) f : cameraX + sx;
        scene.cameraY = f > 1 ? Math.round(cameraY / f) * (double) f : cameraY + sy;
        scene.temps = temps;
        scene.particules = effets ? particules : null;
    }

    private void dessinerImage(Graphics2D g, Theme t, boolean avecInterface) {
        remplirScene(t, model.getGrille().getCoucheActive());
        rendu.dessiner(g, t, scene);
        if (effetCouche > 0 && avecInterface) {
            dessinerBascule(g);
        }
        if (voileNoir > 0) {
            Composite avant = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, voileNoir / 0.5)));
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
            g.setComposite(avant);
        }
        if (avecInterface) {
            Graphics2D h = (Graphics2D) g.create();
            t.preparer(h);
            t.dessinerHUD(h, infos());
            h.dispose();
            if (annonce > 0 && texteAnnonce != null) {
                Graphics2D a = (Graphics2D) g.create();
                t.preparer(a);
                a.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, annonce / 0.4)));
                t.dessinerBulle(a, texteAnnonce, Ecran.HAUTEUR - 86);
                a.dispose();
            }
            if (model.getEtatPartie() == EtatPartie.PAUSE) {
                dessinerPause(g, t);
            }
        }
    }

    /**
     * Bascule de couche : le monde change tout de suite (rien ne se fige, on voit
     * toujours où on va) ; un anneau de lumière part du joueur et l'écran prend
     * un instant la couleur de la nouvelle couche.
     */
    private void dessinerBascule(Graphics2D g) {
        double p = effetCouche / DUREE_BASCULE;
        Color couleur = model.getGrille().getCoucheActive() == Couche.A ? new Color(150, 240, 255) : new Color(255, 160, 220);
        Graphics2D gc = (Graphics2D) g.create();
        gc.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.22 * p)));
        gc.setColor(couleur);
        gc.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        gc.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.8 * p)));
        gc.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double cx = (joueurX + 0.5) * C - scene.cameraX;
        double cy = (joueurY + 0.5) * C - scene.cameraY;
        double r = 24 + (1 - p) * 460;
        gc.setStroke(new java.awt.BasicStroke((float) (2 + 9 * p)));
        gc.draw(new java.awt.geom.Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        gc.dispose();
    }

    /**
     * Dessine une fois chaque couche du niveau au chargement (pendant la
     * transition d'entrée), pour que la première bascule n'ait rien à calculer.
     */
    private void prechauffer() {
        int l = getWidth() > 0 ? getWidth() : Ecran.LARGEUR;
        int h = getHeight() > 0 ? getHeight() : Ecran.HAUTEUR;
        BufferedImage brouillon = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB);
        for (Couche c : Couche.values()) {
            Theme th = themes.pour(model.getDefinition(), c);
            remplirScene(th, c);
            Graphics2D g = brouillon.createGraphics();
            g.transform(Ecran.transformation(l, h));
            rendu.dessiner(g, th, scene);
            th.preparer(g);
            th.dessinerHUD(g, infos());
            g.dispose();
        }
    }

    private InfosHUD infos() {
        Joueur j = model.getJoueur();
        DefinitionNiveau d = model.getDefinition();
        double opacite = tempsNiveau < DUREE_ASTUCE - 1.5 ? 1 : Math.max(0, (DUREE_ASTUCE - tempsNiveau) / 1.5);
        return new InfosHUD(model.getIndexNiveau() + 1, d.getNom(), j.getPointsDeVie(), j.getPointsDeVieMax(),
            model.aDesDangers(), model.getPommesEnReserve(), model.getFragmentsTotal() - model.getFragmentsRestants(), model.getFragmentsTotal(),
            j.possedeMarcheDesReves(), j.estMarcheDesRevesActive(), j.possede(Capacite.BASCULE_COUCHE),
            model.getGrille().getCoucheActive(), model.getMessage(),
            model.getMessage() == null && model.botProche() != null, d.getAstuce(), opacite);
    }

    private void dessinerPause(Graphics2D g, Theme t) {
        Graphics2D h = (Graphics2D) g.create();
        t.preparer(h);
        h.setColor(new Color(0, 0, 0, 150));
        h.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        double l = 380;
        double hauteur = 260;
        double x = (Ecran.LARGEUR - l) / 2;
        double y = (Ecran.HAUTEUR - hauteur) / 2;
        t.dessinerPanneau(h, x, y, l, hauteur);
        h.setFont(t.police(30f));
        FontMetrics fm = h.getFontMetrics();
        t.dessinerTexte(h, "PAUSE", x + (l - fm.stringWidth("PAUSE")) / 2, y + 52, t.couleurTexte());
        h.setFont(t.police(20f));
        fm = h.getFontMetrics();
        for (int i = 0; i < OPTIONS_PAUSE.length; i++) {
            boolean choisi = i == choixPause;
            String texte = (choisi ? "> " : "  ") + OPTIONS_PAUSE[i];
            double ty = y + 108 + i * 44;
            zonesPause[i] = new Rectangle2D.Double(x + 20, ty - fm.getAscent() - 8, l - 40, fm.getHeight() + 14);
            t.dessinerTexte(h, texte, x + (l - fm.stringWidth(texte)) / 2, ty, choisi ? t.couleurAccent() : t.couleurTexte());
        }
        h.setFont(t.police(13f));
        fm = h.getFontMetrics();
        String aide = "Échap : reprendre  ·  R : recommencer";
        t.dessinerTexte(h, aide, x + (l - fm.stringWidth(aide)) / 2, y + hauteur - 18, t.couleurDiscrete());
        h.dispose();
    }

    // ------------------------------------------------------------------
    // Transitions
    // ------------------------------------------------------------------

    /** Image du jeu tel qu'il est maintenant, à la taille du panneau (interface comprise). */
    public Capture capturer() {
        int l = getWidth() > 0 ? getWidth() : Ecran.LARGEUR;
        int h = getHeight() > 0 ? getHeight() : Ecran.HAUTEUR;
        BufferedImage img = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, l, h);
        AffineTransform t = Ecran.transformation(l, h);
        g.transform(t);
        g.clip(new Rectangle(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR));
        dessinerImage(g, themeCourant(), true);
        g.dispose();
        Point2D joueur = t.transform(new Point2D.Double((joueurX + 0.5) * C - scene.cameraX,
            (joueurY + 0.5) * C - scene.cameraY), null);
        Porte p = model.getPorte();
        Point2D porte = t.transform(new Point2D.Double((p.getX() + 0.5) * C - scene.cameraX,
            (p.getY() + 0.5) * C - scene.cameraY), null);
        return new Capture(img, joueur, porte);
    }

    /** Joue une transition ; {@code fin} est appelé quand elle est terminée. */
    public void jouerTransition(Transition t, Capture avant, Capture apres, String titre, Runnable fin) {
        if (t.duree() <= 0) {
            fin.run();
            return;
        }
        transition = t;
        imageAvant = avant.image();
        imageApres = apres == null ? null : apres.image();
        contexte = new ContexteTransition(imageAvant.getWidth(), imageAvant.getHeight(), avant.joueur(),
            apres == null ? null : apres.joueur(), avant.porte(), titre);
        debutTransition = temps;
        finTransition = fin;
    }

    public boolean transitionEnCours() {
        return transition != null;
    }

    private void dessinerTransition(Graphics2D g) {
        double ecoule = temps - debutTransition;
        int ips = transition.imagesParSeconde();
        double t = Math.min(1, Math.floor(ecoule * ips) / ips / transition.duree());
        if (imageAvant.getWidth() != getWidth() || imageAvant.getHeight() != getHeight()) {
            g.scale(getWidth() / (double) imageAvant.getWidth(), getHeight() / (double) imageAvant.getHeight());
        }
        transition.dessiner(g, imageAvant, imageApres, t, contexte);
    }

    private void terminerTransition() {
        Runnable fin = finTransition;
        transition = null;
        imageAvant = null;
        imageApres = null;
        finTransition = null;
        if (fin != null) {
            fin.run();
        }
    }

    // ------------------------------------------------------------------
    // Menu de pause
    // ------------------------------------------------------------------

    public void pauseHaut() {
        choixPause = (choixPause + OPTIONS_PAUSE.length - 1) % OPTIONS_PAUSE.length;
        sons.jouer(Son.MENU_DEPLACER, themeCourant().ere());
    }

    public void pauseBas() {
        choixPause = (choixPause + 1) % OPTIONS_PAUSE.length;
        sons.jouer(Son.MENU_DEPLACER, themeCourant().ere());
    }

    public void validerPause() {
        if (actions == null || model.getEtatPartie() != EtatPartie.PAUSE) {
            return;
        }
        sons.jouer(Son.MENU_VALIDER, themeCourant().ere());
        switch (choixPause) {
            case 0 -> actions.reprendre();
            case 1 -> actions.recommencer();
            default -> actions.menuPrincipal();
        }
    }

    private int optionPauseSous(MouseEvent e) {
        if (model.getEtatPartie() != EtatPartie.PAUSE) {
            return -1;
        }
        Point2D p = Ecran.versLogique(e.getPoint(), getWidth(), getHeight());
        for (int i = 0; i < zonesPause.length; i++) {
            if (zonesPause[i] != null && zonesPause[i].contains(p)) {
                return i;
            }
        }
        return -1;
    }
}
