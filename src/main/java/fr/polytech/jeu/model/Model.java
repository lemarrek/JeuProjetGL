package fr.polytech.jeu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * L'état du jeu et ses règles. Le monde est une grille : tout se déplace
 * d'une case à la fois, au rythme des tics envoyés par le contrôleur. La
 * fluidité est l'affaire de la vue, qui interpole entre les cases.
 *
 * Machine d'états : MENU → EN_JEU ⇄ PAUSE ; EN_JEU → TRANSITION (porte
 * franchie) → EN_JEU (niveau suivant) … → FIN.
 */
public class Model {

    /** Un cauchemar ou un nuage mobile avance d'une case tous les N tics. */
    public static final int TICS_PAR_PAS_MOBILE = 2;
    /** Durée d'affichage d'un message temporaire, en tics. */
    static final int DUREE_MESSAGE = 25;
    /** Après une bascule de couche, le joueur qui perd son appui reste suspendu ce nombre de tics (le temps de sauter). */
    static final int GRACE_BASCULE = 2;
    /** Une bascule impossible sur le moment est retenue ce nombre de tics (Tab appuyé un peu trop tôt). */
    static final int ATTENTE_BASCULE = 3;
    /** Nombre maximal de pommes en réserve. */
    public static final int RESERVE_MAX = 9;

    private final List<DefinitionNiveau> niveaux;
    private final List<Observateur> observateurs = new ArrayList<>();

    private EtatPartie etatPartie = EtatPartie.MENU;
    private int indexNiveau;
    private DefinitionNiveau definition;
    private Grille grille;
    private Joueur joueur;
    private Porte porte;
    private List<Bot> bots;
    private List<Fragment> fragments;
    private List<Pomme> pommes;
    private List<Checkpoint> checkpoints;
    private List<Cauchemar> cauchemars;
    private List<NuageMobile> nuagesMobiles;
    private List<GroupeNuages> groupesNuages;
    private boolean dangers;
    private boolean couches;
    private int graceBascule;
    private int basculeEnAttente;
    /** Pommes en réserve : elles suivent le joueur d'un niveau à l'autre. */
    private int pommesEnReserve;
    /** Réserve au début du niveau : on y revient si le niveau recommence (pas de pommes gagnées en mourant). */
    private int pommesAuDebut;
    private int departX;
    private int departY;
    private Checkpoint checkpointActif;

    /** Direction maintenue par le joueur (null = aucune). */
    private Direction intention;
    /** Au plus un pas horizontal entre deux tics, même en martelant les touches. */
    private boolean aBougeHorizontalement;
    /** Le joueur avait un appui juste avant ce pas : il peut encore sauter (flèche + saut en même temps). */
    private boolean appuiAvantPas;
    private boolean niveauTermine;
    private boolean partieGagnee;
    /** Le tic en cours doit s'arrêter (dégât, mort ou porte franchie). */
    private boolean interrompu;
    private String message;
    /** > 0 : message temporaire ; 0 : réplique du Guide, effacée quand on s'éloigne. */
    private int messageTics;
    private long numeroTic;

    public Model() {
        this(Campagne.NIVEAUX);
    }

    public Model(List<DefinitionNiveau> niveaux) {
        if (niveaux.isEmpty()) {
            throw new IllegalArgumentException("Il faut au moins un niveau");
        }
        this.niveaux = List.copyOf(niveaux);
        chargerNiveau(0);
    }

    // ------------------------------------------------------------------
    // Observateurs
    // ------------------------------------------------------------------

    public void ajouterObservateur(Observateur o) {
        observateurs.add(o);
    }

    public void retirerObservateur(Observateur o) {
        observateurs.remove(o);
    }

    private void notifier(Evenement evenement) {
        for (Observateur o : List.copyOf(observateurs)) {
            o.miseAJour(evenement);
        }
    }

    private void changerEtat(EtatPartie nouvelEtat) {
        if (etatPartie != nouvelEtat) {
            etatPartie = nouvelEtat;
            notifier(Evenement.ETAT_PARTIE);
        }
    }

    // ------------------------------------------------------------------
    // Cycle de vie d'une partie
    // ------------------------------------------------------------------

    /** Démarre (ou redémarre) le niveau d'indice donné, sans pomme en réserve. */
    public void lancerNiveau(int index) {
        lancerNiveau(index, 0);
    }

    /** Démarre le niveau d'indice donné avec des pommes en réserve (partie reprise). */
    public void lancerNiveau(int index, int pommes) {
        pommesEnReserve = Math.max(0, Math.min(RESERVE_MAX, pommes));
        pommesAuDebut = pommesEnReserve;
        chargerNiveau(index);
        partieGagnee = false;
        changerEtat(EtatPartie.EN_JEU);
    }

    /** Recommence le niveau en cours depuis le début. */
    public void recommencerNiveau() {
        if (etatPartie == EtatPartie.EN_JEU || etatPartie == EtatPartie.PAUSE) {
            pommesEnReserve = pommesAuDebut;
            chargerNiveau(indexNiveau);
            changerEtat(EtatPartie.EN_JEU);
        }
    }

    public void mettreEnPause() {
        if (etatPartie == EtatPartie.EN_JEU) {
            intention = null;
            changerEtat(EtatPartie.PAUSE);
        }
    }

    public void reprendre() {
        if (etatPartie == EtatPartie.PAUSE) {
            changerEtat(EtatPartie.EN_JEU);
        }
    }

    public void retourMenu() {
        intention = null;
        changerEtat(EtatPartie.MENU);
    }

    public boolean aUnNiveauSuivant() {
        return indexNiveau + 1 < niveaux.size();
    }

    /**
     * Après la porte : charge le niveau suivant (le jeu reste figé en
     * TRANSITION), ou note la victoire s'il n'y en a plus.
     */
    public void passerAuNiveauSuivant() {
        if (etatPartie != EtatPartie.TRANSITION || !niveauTermine) {
            return;
        }
        if (aUnNiveauSuivant()) {
            pommesAuDebut = pommesEnReserve; // la réserve suit le joueur dans le niveau suivant
            chargerNiveau(indexNiveau + 1);
        } else {
            partieGagnee = true;
        }
    }

    /** La vue a fini de jouer la transition : on rend la main au joueur. */
    public void finirTransition() {
        if (etatPartie == EtatPartie.TRANSITION && !niveauTermine) {
            changerEtat(EtatPartie.EN_JEU);
        }
    }

    /** Après le dernier niveau : écran de fin. */
    public void terminerPartie() {
        if (partieGagnee) {
            changerEtat(EtatPartie.FIN);
        }
    }

    private void chargerNiveau(int index) {
        if (index < 0 || index >= niveaux.size()) {
            throw new IllegalArgumentException("Niveau inexistant : " + index);
        }
        this.indexNiveau = index;
        this.definition = niveaux.get(index);
        this.grille = definition.creerGrille();
        this.joueur = grille.trouver(Joueur.class).get(0);
        this.porte = grille.trouver(Porte.class).get(0);
        this.bots = grille.trouver(Bot.class);
        this.fragments = grille.trouver(Fragment.class);
        this.pommes = grille.trouver(Pomme.class);
        this.checkpoints = grille.trouver(Checkpoint.class);
        this.cauchemars = grille.trouver(Cauchemar.class);
        this.nuagesMobiles = grille.trouver(NuageMobile.class);
        this.groupesNuages = GroupeNuages.regrouper(nuagesMobiles);
        this.dangers = !cauchemars.isEmpty() || contientDesPics(grille);
        this.couches = contientDesCouches(grille);
        this.graceBascule = 0;
        this.basculeEnAttente = 0;
        for (Capacite c : definition.getCapacites()) {
            joueur.obtenir(c);
        }
        if (definition.getGuide() != null) {
            for (Bot bot : bots) {
                bot.configurer(definition.getGuide());
            }
        }
        departX = joueur.getX();
        departY = joueur.getY();
        checkpointActif = null;
        intention = null;
        aBougeHorizontalement = false;
        niveauTermine = false;
        interrompu = true;
        message = null;
        messageTics = 0;
        notifier(Evenement.NIVEAU_CHARGE);
    }

    private static boolean contientDesCouches(Grille grille) {
        for (int y = 0; y < grille.getHauteur(); y++) {
            for (int x = 0; x < grille.getLargeur(); x++) {
                TypeDecor t = grille.getCase(x, y).getTypeDecor();
                if (t != null && t.getCouche() != null) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean contientDesPics(Grille grille) {
        for (int y = 0; y < grille.getHauteur(); y++) {
            for (int x = 0; x < grille.getLargeur(); x++) {
                if (grille.getCase(x, y).estDangereuse()) {
                    return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Commandes du joueur
    // ------------------------------------------------------------------

    /** Direction maintenue (null quand le joueur lâche les flèches). */
    public void definirIntention(Direction direction) {
        this.intention = direction;
        if (direction != null && etatPartie == EtatPartie.EN_JEU) {
            joueur.setRegard(direction);
        }
    }

    /**
     * Pas immédiat quand on appuie sur une flèche (pour la réactivité). Au plus
     * un pas horizontal entre deux tics.
     */
    public boolean deplacerJoueur(Direction direction) {
        if (etatPartie != EtatPartie.EN_JEU) {
            return false;
        }
        joueur.setRegard(direction);
        if (aBougeHorizontalement) {
            return false;
        }
        interrompu = false;
        boolean appui = peutPrendreAppui();
        boolean aBouge = essayerDeplacerJoueur(direction.getDx(), 0);
        if (aBouge && !interrompu) {
            aBougeHorizontalement = true;
            appuiAvantPas = appui;
        }
        return aBouge;
    }

    /** Debout sur quelque chose (ou en train d'y atterrir). */
    private boolean peutPrendreAppui() {
        EtatJoueur etat = joueur.getEtat();
        return etat == EtatJoueur.AU_SOL || (etat == EtatJoueur.EN_CHUTE && estAuSol());
    }

    public void sauter() {
        if (etatPartie != EtatPartie.EN_JEU || !joueur.possede(Capacite.SAUT)) {
            return;
        }
        if (!peutPrendreAppui() && !(aBougeHorizontalement && appuiAvantPas)) {
            return;
        }
        joueur.setEtat(EtatJoueur.EN_SAUT);
        joueur.setMonteeRestante(Joueur.HAUTEUR_SAUT);
        graceBascule = 0;
        notifier(Evenement.SAUT);
    }

    /** Parler au Guide le plus proche (s'il y en a un à côté du joueur). */
    public void interagir() {
        if (etatPartie != EtatPartie.EN_JEU) {
            return;
        }
        Bot bot = botProche();
        if (bot != null) {
            Set<Capacite> avant = copieCapacites();
            message = bot.interagir(joueur);
            messageTics = 0;
            notifier(Evenement.DIALOGUE);
            if (!avant.containsAll(joueur.getCapacites())) {
                notifier(Evenement.CAPACITE);
            }
        }
    }

    /** Mange une pomme de la réserve pour regagner un cœur (touche G). */
    public void mangerPomme() {
        if (etatPartie != EtatPartie.EN_JEU) {
            return;
        }
        if (pommesEnReserve == 0) {
            afficherMessage("Tu n'as pas de pomme en réserve.");
            notifier(Evenement.POMME_REFUSEE);
        } else if (joueur.getPointsDeVie() >= joueur.getPointsDeVieMax()) {
            afficherMessage("Tu es déjà en pleine forme : garde ta pomme pour plus tard.");
            notifier(Evenement.POMME_REFUSEE);
        } else {
            pommesEnReserve--;
            joueur.setPointsDeVie(joueur.getPointsDeVie() + 1);
            notifier(Evenement.SOIN);
        }
    }

    /** Active / désactive la marche des rêves. */
    public void basculerCapacite() {
        if (etatPartie != EtatPartie.EN_JEU || !joueur.possedeMarcheDesReves()) {
            return;
        }
        joueur.basculerMarcheDesReves();
        notifier(Evenement.MARCHE_DES_REVES);
    }

    /**
     * Passe à l'autre couche du rêve. Si le joueur s'y retrouverait coincé
     * dans un bloc, la demande est retenue quelques tics : elle se fera dès
     * qu'il en sera sorti.
     */
    public void basculerCouche() {
        if (etatPartie != EtatPartie.EN_JEU || !joueur.possede(Capacite.BASCULE_COUCHE)) {
            return;
        }
        if (!essayerBasculer()) {
            basculeEnAttente = ATTENTE_BASCULE;
            notifier(Evenement.COUCHE_EN_ATTENTE);
        }
    }

    private boolean essayerBasculer() {
        Couche nouvelle = grille.getCoucheActive().autre();
        if (grille.getCase(joueur.getX(), joueur.getY()).estBloquante(nouvelle)) {
            return false;
        }
        grille.setCoucheActive(nouvelle);
        basculeEnAttente = 0;
        graceBascule = GRACE_BASCULE;
        notifier(Evenement.COUCHE);
        return true;
    }

    /** Le Guide à côté du joueur, ou null s'il n'y en a pas. */
    public Bot botProche() {
        for (Bot bot : bots) {
            if (bot.estProcheDe(joueur)) {
                return bot;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Boucle de jeu
    // ------------------------------------------------------------------

    public void tic() {
        if (etatPartie != EtatPartie.EN_JEU) {
            return;
        }
        numeroTic++;
        interrompu = false;
        if (intention != null && !aBougeHorizontalement) {
            joueur.setRegard(intention);
            essayerDeplacerJoueur(intention.getDx(), 0);
        }
        if (!interrompu) {
            physiqueVerticale();
        }
        if (!interrompu) {
            deplacerNuages();
        }
        if (!interrompu) {
            deplacerCauchemars();
        }
        if (!interrompu && basculeEnAttente > 0 && !essayerBasculer()) {
            basculeEnAttente--;
            if (basculeEnAttente == 0) {
                notifier(Evenement.COUCHE_REFUSEE);
            }
        }
        aBougeHorizontalement = false;
        if (message != null) {
            if (messageTics > 0) {
                messageTics--;
                if (messageTics == 0) {
                    message = null;
                }
            } else if (botProche() == null) {
                message = null; // on efface la réplique du Guide quand le joueur s'éloigne
            }
        }
        notifier(Evenement.TIC);
    }

    private void physiqueVerticale() {
        switch (joueur.getEtat()) {
            case EN_SAUT:
                // on monte d'une case si c'est possible et s'il reste de l'élan
                if (joueur.getMonteeRestante() > 0 && essayerDeplacerJoueur(0, -1)) {
                    if (!interrompu) {
                        joueur.setMonteeRestante(joueur.getMonteeRestante() - 1);
                    }
                } else if (!interrompu) {
                    // plus d'élan, ou tête contre un plafond : on commence à tomber
                    joueur.setMonteeRestante(0);
                    joueur.setEtat(EtatJoueur.EN_CHUTE);
                }
                break;

            case EN_CHUTE:
                // quelque chose sous les pieds (sol, ou branche/nuage avec la capacité) : atterrissage
                if (estAuSol()) {
                    atterrir();
                } else if (!essayerDeplacerJoueur(0, 1) && !interrompu) {
                    atterrir();
                }
                break;

            case AU_SOL:
                if (estAuSol()) {
                    graceBascule = 0;
                } else if (graceBascule > 0) {
                    graceBascule--; // le sol vient de disparaître avec la couche : un court instant pour sauter
                } else {
                    joueur.setEtat(EtatJoueur.EN_CHUTE); // le sol a disparu (on a marché dans le vide)
                }
                break;
        }
    }

    private void atterrir() {
        joueur.setEtat(EtatJoueur.AU_SOL);
        notifier(Evenement.ATTERRISSAGE);
    }

    private boolean estAuSol() {
        int x = joueur.getX();
        int y = joueur.getY();
        boolean capacite = joueur.estMarcheDesRevesActive();
        // avec la capacité, on tient aussi DANS une branche/un nuage : ça permet de
        // s'y accrocher puis de ressauter pour grimper de plateforme en plateforme
        return grille.peutPorter(x, y + 1, capacite)
            || (capacite && grille.getCase(x, y).estPlateforme());
    }

    private boolean essayerDeplacerJoueur(int dx, int dy) {
        int nx = joueur.getX() + dx;
        int ny = joueur.getY() + dy;
        if (grille.estBloquante(nx, ny)) {
            return false;
        }
        Cauchemar cible = cauchemarVivantEn(nx, ny);
        grille.deplacer(joueur, nx, ny);
        if (cible != null && dy > 0) {
            // on retombe sur un cauchemar : il se dissipe et on rebondit
            cible.setVivant(false);
            joueur.setEtat(EtatJoueur.EN_SAUT);
            joueur.setMonteeRestante(1);
            notifier(Evenement.ENNEMI_ECRASE);
        }
        verifierCaseJoueur();
        return true;
    }

    /** Ce qui se passe quand le joueur arrive sur une case. */
    private void verifierCaseJoueur() {
        int x = joueur.getX();
        int y = joueur.getY();
        if (grille.getCase(x, y).estDangereuse() || cauchemarVivantEn(x, y) != null) {
            subirDegat();
            return;
        }
        for (Fragment f : fragments) {
            if (!f.estRamasse() && f.getX() == x && f.getY() == y) {
                f.setRamasse(true);
                notifier(Evenement.FRAGMENT);
                if (getFragmentsRestants() == 0) {
                    notifier(Evenement.PORTE_OUVERTE);
                }
            }
        }
        for (Pomme p : pommes) {
            if (!p.estRamassee() && p.getX() == x && p.getY() == y && pommesEnReserve < RESERVE_MAX) {
                p.setRamassee(true);
                pommesEnReserve++;
                notifier(Evenement.POMME_RAMASSEE);
            }
        }
        for (Checkpoint c : checkpoints) {
            if (c != checkpointActif && c.getX() == x && c.getY() == y) {
                if (checkpointActif != null) {
                    checkpointActif.setActif(false);
                }
                c.setActif(true);
                checkpointActif = c;
                notifier(Evenement.CHECKPOINT);
            }
        }
        if (porte.getX() == x && porte.getY() == y) {
            int restants = getFragmentsRestants();
            if (restants == 0) {
                terminerNiveau();
            } else {
                afficherMessage("La porte est scellée : il manque " + restants
                    + (restants > 1 ? " fragments." : " fragment."));
                notifier(Evenement.PORTE_SCELLEE);
            }
        }
    }

    private void terminerNiveau() {
        niveauTermine = true;
        interrompu = true;
        intention = null;
        changerEtat(EtatPartie.TRANSITION);
        notifier(Evenement.NIVEAU_TERMINE);
    }

    private void subirDegat() {
        interrompu = true;
        joueur.subirDegats(1);
        if (!joueur.estVivant()) {
            // plus de vie : le niveau recommence, mais on garde ce que le Guide a donné
            Set<Capacite> acquises = copieCapacites();
            notifier(Evenement.MORT);
            pommesEnReserve = pommesAuDebut;
            chargerNiveau(indexNiveau);
            for (Capacite c : acquises) {
                joueur.obtenir(c);
            }
            return;
        }
        notifier(Evenement.DEGAT);
        int x = checkpointActif != null ? checkpointActif.getX() : departX;
        int y = checkpointActif != null ? checkpointActif.getY() : departY;
        grille.deplacer(joueur, x, y);
        joueur.setEtat(EtatJoueur.AU_SOL);
        joueur.setMonteeRestante(0);
        graceBascule = 0;
        basculeEnAttente = 0;
    }

    private Set<Capacite> copieCapacites() {
        Set<Capacite> copie = EnumSet.noneOf(Capacite.class);
        copie.addAll(joueur.getCapacites());
        return copie;
    }

    private void afficherMessage(String texte) {
        message = texte;
        messageTics = DUREE_MESSAGE;
    }

    private Cauchemar cauchemarVivantEn(int x, int y) {
        for (Cauchemar c : cauchemars) {
            if (c.estVivant() && c.getX() == x && c.getY() == y) {
                return c;
            }
        }
        return null;
    }

    private void deplacerNuages() {
        for (GroupeNuages groupe : groupesNuages) {
            groupe.compteur++;
            if (groupe.compteur < TICS_PAR_PAS_MOBILE) {
                continue;
            }
            groupe.compteur = 0;
            int dx = groupe.direction.getDx();
            NuageMobile tete = groupe.tete();
            if (grille.estBloquanteStatique(tete.getX() + dx, tete.getY())) {
                groupe.direction = groupe.direction.inverse();
                continue;
            }
            boolean porteLeJoueur = joueurDeboutSur(groupe);
            for (NuageMobile n : groupe.membres) {
                grille.deplacer(n, n.getX() + dx, n.getY());
            }
            if (porteLeJoueur && !grille.estBloquante(joueur.getX() + dx, joueur.getY())) {
                grille.deplacer(joueur, joueur.getX() + dx, joueur.getY());
                verifierCaseJoueur();
                if (interrompu) {
                    return;
                }
            }
        }
    }

    private boolean joueurDeboutSur(GroupeNuages groupe) {
        if (joueur.getEtat() == EtatJoueur.EN_SAUT || joueur.getY() + 1 != groupe.membres.get(0).getY()) {
            return false;
        }
        for (NuageMobile n : groupe.membres) {
            if (n.getX() == joueur.getX()) {
                return true;
            }
        }
        return false;
    }

    private void deplacerCauchemars() {
        for (Cauchemar c : cauchemars) {
            if (!c.estVivant()) {
                continue;
            }
            c.setCompteur(c.getCompteur() + 1);
            if (c.getCompteur() < TICS_PAR_PAS_MOBILE) {
                continue;
            }
            c.setCompteur(0);
            int nx = c.getX() + c.getDirection().getDx();
            if (grille.estBloquanteStatique(nx, c.getY()) || cauchemarVivantEn(nx, c.getY()) != null) {
                c.setDirection(c.getDirection().inverse());
                continue;
            }
            grille.deplacer(c, nx, c.getY());
            if (joueur.getX() == nx && joueur.getY() == c.getY()) {
                subirDegat();
                return;
            }
        }
    }

    // ------------------------------------------------------------------
    // Instantanés (exploration automatique des niveaux dans les tests)
    // ------------------------------------------------------------------

    Instantane capturer() {
        int[] d = new int[20 + fragments.size() + pommes.size() + 4 * cauchemars.size() + 3 * groupesNuages.size()];
        d[0] = joueur.getX();
        d[1] = joueur.getY();
        d[2] = joueur.getEtat().ordinal();
        d[3] = joueur.getMonteeRestante();
        d[4] = joueur.getRegard().ordinal();
        d[5] = joueur.getPointsDeVie();
        d[6] = joueur.capacitesMasque();
        d[7] = joueur.marcheDesRevesActiveBrute() ? 1 : 0;
        d[8] = grille.getCoucheActive().ordinal();
        d[9] = checkpointActif == null ? -1 : checkpoints.indexOf(checkpointActif);
        d[10] = intention == null ? -1 : intention.ordinal();
        d[11] = aBougeHorizontalement ? 1 : 0;
        d[12] = niveauTermine ? 1 : 0;
        d[13] = etatPartie.ordinal();
        d[14] = indexNiveau;
        d[15] = partieGagnee ? 1 : 0;
        d[16] = graceBascule;
        d[17] = basculeEnAttente;
        d[18] = pommesEnReserve;
        d[19] = pommesAuDebut;
        int i = 20;
        for (Fragment f : fragments) {
            d[i++] = f.estRamasse() ? 1 : 0;
        }
        for (Pomme p : pommes) {
            d[i++] = p.estRamassee() ? 1 : 0;
        }
        for (Cauchemar c : cauchemars) {
            d[i++] = c.getX();
            d[i++] = c.getDirection().ordinal();
            d[i++] = c.getCompteur();
            d[i++] = c.estVivant() ? 1 : 0;
        }
        for (GroupeNuages g : groupesNuages) {
            d[i++] = g.membres.get(0).getX();
            d[i++] = g.direction.ordinal();
            d[i++] = g.compteur;
        }
        return new Instantane(d);
    }

    void restaurer(Instantane instantane) {
        int[] d = instantane.donnees();
        if (d[14] != indexNiveau || grille == null) {
            chargerNiveau(d[14]);
        }
        grille.deplacer(joueur, d[0], d[1]);
        joueur.setEtat(EtatJoueur.values()[d[2]]);
        joueur.setMonteeRestante(d[3]);
        joueur.setRegard(Direction.values()[d[4]]);
        joueur.setPointsDeVie(d[5]);
        joueur.setCapacitesMasque(d[6]);
        joueur.setMarcheDesRevesActiveBrute(d[7] == 1);
        grille.setCoucheActive(Couche.values()[d[8]]);
        for (Checkpoint c : checkpoints) {
            c.setActif(false);
        }
        checkpointActif = d[9] < 0 ? null : checkpoints.get(d[9]);
        if (checkpointActif != null) {
            checkpointActif.setActif(true);
        }
        intention = d[10] < 0 ? null : Direction.values()[d[10]];
        aBougeHorizontalement = d[11] == 1;
        niveauTermine = d[12] == 1;
        etatPartie = EtatPartie.values()[d[13]];
        partieGagnee = d[15] == 1;
        graceBascule = d[16];
        basculeEnAttente = d[17];
        pommesEnReserve = d[18];
        pommesAuDebut = d[19];
        int i = 20;
        for (Fragment f : fragments) {
            f.setRamasse(d[i++] == 1);
        }
        for (Pomme p : pommes) {
            p.setRamassee(d[i++] == 1);
        }
        for (Cauchemar c : cauchemars) {
            grille.deplacer(c, d[i++], c.getY());
            c.setDirection(Direction.values()[d[i++]]);
            c.setCompteur(d[i++]);
            c.setVivant(d[i++] == 1);
        }
        for (GroupeNuages g : groupesNuages) {
            int x0 = d[i++];
            for (int k = 0; k < g.membres.size(); k++) {
                NuageMobile n = g.membres.get(k);
                grille.deplacer(n, x0 + k, n.getY());
            }
            g.direction = Direction.values()[d[i++]];
            g.compteur = d[i++];
        }
        message = null;
        messageTics = 0;
        interrompu = false;
    }

    // ------------------------------------------------------------------
    // Consultation (pour la vue)
    // ------------------------------------------------------------------

    public EtatPartie getEtatPartie() {
        return etatPartie;
    }

    public int getIndexNiveau() {
        return indexNiveau;
    }

    public List<DefinitionNiveau> getNiveaux() {
        return niveaux;
    }

    public DefinitionNiveau getDefinition() {
        return definition;
    }

    public Grille getGrille() {
        return grille;
    }

    public Joueur getJoueur() {
        return joueur;
    }

    public Porte getPorte() {
        return porte;
    }

    public List<Bot> getBots() {
        return Collections.unmodifiableList(bots);
    }

    public List<Fragment> getFragments() {
        return Collections.unmodifiableList(fragments);
    }

    public List<Pomme> getPommes() {
        return Collections.unmodifiableList(pommes);
    }

    /** Pommes que le joueur a en réserve (à manger avec G). */
    public int getPommesEnReserve() {
        return pommesEnReserve;
    }

    public List<Checkpoint> getCheckpoints() {
        return Collections.unmodifiableList(checkpoints);
    }

    public List<Cauchemar> getCauchemars() {
        return Collections.unmodifiableList(cauchemars);
    }

    public List<NuageMobile> getNuagesMobiles() {
        return Collections.unmodifiableList(nuagesMobiles);
    }

    public int getFragmentsTotal() {
        return fragments.size();
    }

    public int getFragmentsRestants() {
        int restants = 0;
        for (Fragment f : fragments) {
            if (!f.estRamasse()) {
                restants++;
            }
        }
        return restants;
    }

    public boolean estPorteOuverte() {
        return getFragmentsRestants() == 0;
    }

    /** Le niveau contient-il des pics ou des cauchemars (on affiche alors les cœurs) ? */
    public boolean aDesDangers() {
        return dangers;
    }

    /** Le niveau a-t-il des blocs de couche (niveau 7) ? */
    public boolean aDesCouches() {
        return couches;
    }

    public Direction getIntention() {
        return intention;
    }

    public String getMessage() {
        return message;
    }

    public long getNumeroTic() {
        return numeroTic;
    }

    public boolean estNiveauTermine() {
        return niveauTermine;
    }

    public boolean estPartieGagnee() {
        return partieGagnee;
    }

    // ------------------------------------------------------------------

    /** Nuages mobiles voisins sur une même ligne : ils bougent ensemble. */
    private static final class GroupeNuages {
        private final List<NuageMobile> membres = new ArrayList<>();
        private Direction direction = Direction.DROITE;
        private int compteur;

        NuageMobile tete() {
            return direction == Direction.DROITE ? membres.get(membres.size() - 1) : membres.get(0);
        }

        static List<GroupeNuages> regrouper(List<NuageMobile> nuages) {
            List<GroupeNuages> groupes = new ArrayList<>();
            GroupeNuages courant = null;
            // trouver() parcourt la grille ligne par ligne, de gauche à droite
            for (NuageMobile n : nuages) {
                NuageMobile dernier = courant == null ? null : courant.membres.get(courant.membres.size() - 1);
                if (dernier == null || dernier.getY() != n.getY() || dernier.getX() + 1 != n.getX()) {
                    courant = new GroupeNuages();
                    groupes.add(courant);
                }
                courant.membres.add(n);
            }
            return groupes;
        }
    }
}
