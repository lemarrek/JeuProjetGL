package fr.polytech.jeu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ModelTest {

    /** Un modèle d'un seul niveau, déjà lancé. */
    private static Model modele(List<String> lignes, Capacite... capacites) {
        Model m = new Model(List.of(DefinitionNiveau.depuisLignes("test", Ere.PIXEL_8, lignes, capacites)));
        m.lancerNiveau(0);
        return m;
    }

    private static void tics(Model m, int n) {
        for (int i = 0; i < n; i++) {
            m.tic();
        }
    }

    @Test
    void lePremierEtatEstLeMenuPuisLeJeu() {
        Model m = new Model();
        assertEquals(EtatPartie.MENU, m.getEtatPartie());
        m.lancerNiveau(2);
        assertEquals(EtatPartie.EN_JEU, m.getEtatPartie());
        assertEquals(2, m.getIndexNiveau());
        assertEquals(Ere.PIXEL_8, m.getDefinition().getEre());
    }

    @Test
    void unMurBloqueLeJoueur() {
        Model m = modele(List.of(
            "#####",
            "#J P#",
            "#####"));
        assertFalse(m.deplacerJoueur(Direction.GAUCHE));
        assertEquals(1, m.getJoueur().getX());
    }

    @Test
    void auPlusUnPasHorizontalEntreDeuxTics() {
        Model m = modele(List.of(
            "#######",
            "#J   P#",
            "#######"));
        assertTrue(m.deplacerJoueur(Direction.DROITE));
        assertFalse(m.deplacerJoueur(Direction.DROITE));
        assertEquals(2, m.getJoueur().getX());
        m.tic();
        assertTrue(m.deplacerJoueur(Direction.DROITE));
        assertEquals(3, m.getJoueur().getX());
    }

    @Test
    void lIntentionFaitAvancerDUneCaseParTic() {
        Model m = modele(List.of(
            "########",
            "#J    P#",
            "########"));
        m.definirIntention(Direction.DROITE);
        tics(m, 3);
        assertEquals(4, m.getJoueur().getX());
        m.definirIntention(null);
        tics(m, 3);
        assertEquals(4, m.getJoueur().getX());
    }

    @Test
    void leSautMonteDeDeuxCasesPuisLeJoueurRetombe() {
        Model m = modele(List.of(
            "#####",
            "#   #",
            "#   #",
            "#   #",
            "#J P#",
            "#####"), Capacite.SAUT);
        m.sauter();
        List<Integer> hauteurs = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            m.tic();
            hauteurs.add(m.getJoueur().getY());
        }
        assertEquals(List.of(3, 2, 2, 3, 4, 4), hauteurs);
        assertEquals(EtatJoueur.AU_SOL, m.getJoueur().getEtat());
    }

    @Test
    void onPeutSauterEnAppuyantSurUneFlecheAuBordDuVide() {
        Model m = modele(List.of(
            "######",
            "#    #",
            "#    #",
            "#J  P#",
            "##   #",
            "#    #",
            "######"), Capacite.SAUT);
        m.deplacerJoueur(Direction.DROITE); // le pas immédiat amène au-dessus du vide...
        m.sauter();                          // ...mais le saut part encore du bord
        m.tic();
        assertEquals(EtatJoueur.EN_SAUT, m.getJoueur().getEtat());
        assertEquals(2, m.getJoueur().getY());
    }

    @Test
    void sansLaCapaciteOnNePeutPasSauter() {
        Model m = modele(List.of(
            "#####",
            "#   #",
            "#J P#",
            "#####"));
        m.sauter();
        m.tic();
        assertEquals(2, m.getJoueur().getY());
    }

    @Test
    void laMarcheDesRevesPermetDeTenirSurUnNuage() {
        List<String> carte = List.of(
            "#####",
            "#J P#",
            "#N  #",
            "#   #",
            "#####");
        Model sans = modele(carte);
        tics(sans, 4);
        assertEquals(3, sans.getJoueur().getY(), "sans la capacité, on traverse le nuage");

        Model avec = modele(carte, Capacite.MARCHE_DES_REVES);
        tics(avec, 4);
        assertEquals(1, avec.getJoueur().getY(), "avec la capacité, on tient dessus");
        avec.basculerCapacite();
        tics(avec, 4);
        assertEquals(3, avec.getJoueur().getY(), "capacité désactivée : on retombe");
    }

    @Test
    void leGuideTransmetSaCapacite() {
        Model m = modele(List.of(
            "######",
            "#BJ P#",
            "######"));
        assertNotNull(m.botProche());
        m.interagir();
        assertTrue(m.getJoueur().possedeMarcheDesReves());
        assertTrue(m.getMessage().startsWith("Guide"));
        m.deplacerJoueur(Direction.DROITE);
        m.tic();
        assertNull(m.getMessage(), "la réplique s'efface quand on s'éloigne");
    }

    @Test
    void laPorteTermineLeNiveauEtLanceLaTransition() {
        Model m = new Model(List.of(
            DefinitionNiveau.depuisLignes("un", Ere.TERMINAL, List.of("#JP#")),
            DefinitionNiveau.depuisLignes("deux", Ere.FORMES, List.of("#J P#"))));
        m.lancerNiveau(0);
        m.deplacerJoueur(Direction.DROITE);
        assertTrue(m.estNiveauTermine());
        assertEquals(EtatPartie.TRANSITION, m.getEtatPartie());
        m.tic();
        assertEquals(EtatPartie.TRANSITION, m.getEtatPartie(), "le jeu est figé pendant la transition");

        m.passerAuNiveauSuivant();
        assertEquals(1, m.getIndexNiveau());
        assertEquals(Ere.FORMES, m.getDefinition().getEre());
        m.finirTransition();
        assertEquals(EtatPartie.EN_JEU, m.getEtatPartie());
    }

    @Test
    void apresLeDernierNiveauCEstLaFin() {
        Model m = modele(List.of("#JP#"));
        m.deplacerJoueur(Direction.DROITE);
        m.passerAuNiveauSuivant();
        assertTrue(m.estPartieGagnee());
        m.terminerPartie();
        assertEquals(EtatPartie.FIN, m.getEtatPartie());
    }

    @Test
    void laPorteResteScelleeTantQuIlResteDesFragments() {
        Model m = modele(List.of("#J*P#"));
        assertEquals(1, m.getFragmentsTotal());
        m.deplacerJoueur(Direction.DROITE);
        assertEquals(0, m.getFragmentsRestants());
        assertTrue(m.estPorteOuverte());

        Model m2 = modele(List.of("#*JP#"));
        m2.deplacerJoueur(Direction.DROITE);
        assertFalse(m2.estNiveauTermine());
        assertTrue(m2.getMessage().contains("scellée"));
    }

    @Test
    void lesPicsBlessentEtRenvoientAuDernierCheckpoint() {
        Model m = modele(List.of(
            "########",
            "#J C^ P#",
            "########"));
        m.definirIntention(Direction.DROITE);
        tics(m, 2);
        assertEquals(3, m.getJoueur().getX(), "checkpoint atteint");
        assertTrue(m.getCheckpoints().get(0).estActif());
        m.tic();
        assertEquals(2, m.getJoueur().getPointsDeVie());
        assertEquals(3, m.getJoueur().getX(), "retour sur le checkpoint");
    }

    @Test
    void sansPointDeVieLeNiveauRecommence() {
        Model m = modele(List.of("#J^ P#"));
        for (int i = 0; i < 3; i++) {
            m.deplacerJoueur(Direction.DROITE);
            m.tic();
        }
        assertEquals(Joueur.VIE_INITIALE, m.getJoueur().getPointsDeVie());
        assertEquals(1, m.getJoueur().getX());
        assertTrue(m.aDesDangers());
    }

    @Test
    void retomberSurUnCauchemarLeDissipe() {
        Model m = modele(List.of(
            "#####",
            "#J  #",
            "#M  #",
            "#  P#",
            "#####"));
        Cauchemar c = m.getCauchemars().get(0);
        tics(m, 2); // le joueur se met à tomber, puis retombe sur le cauchemar
        assertFalse(c.estVivant());
        assertEquals(Joueur.VIE_INITIALE, m.getJoueur().getPointsDeVie());
        assertEquals(EtatJoueur.EN_SAUT, m.getJoueur().getEtat(), "le joueur rebondit");
    }

    @Test
    void toucherUnCauchemarDeCoteBlesse() {
        Model m = modele(List.of("#J M  P#"));
        tics(m, 4); // le cauchemar avance d'une case tous les deux tics
        assertEquals(Joueur.VIE_INITIALE - 1, m.getJoueur().getPointsDeVie());
    }

    @Test
    void unNuageMobileEmporteLeJoueur() {
        Model m = modele(List.of(
            "#########",
            "#J     P#",
            "#==     #",
            "#########"));
        int depart = m.getJoueur().getX();
        tics(m, 4);
        assertEquals(depart + 2, m.getJoueur().getX());
        assertEquals(1, m.getJoueur().getY());
    }

    @Test
    void basculerDeCoucheChangeLesBlocsSolides() {
        Model m = modele(List.of("#J aP#"), Capacite.BASCULE_COUCHE);
        m.deplacerJoueur(Direction.DROITE);
        m.tic();
        assertFalse(m.deplacerJoueur(Direction.DROITE), "bloc A solide en couche A");
        m.basculerCouche();
        assertEquals(Couche.B, m.getGrille().getCoucheActive());
        assertTrue(m.deplacerJoueur(Direction.DROITE), "bloc A traversable en couche B");
    }

    @Test
    void onNePeutPasBasculerSiOnSeRetrouveraitCoince() {
        Model m = modele(List.of("#J bP#"), Capacite.BASCULE_COUCHE);
        m.deplacerJoueur(Direction.DROITE);
        m.tic();
        m.deplacerJoueur(Direction.DROITE); // on entre dans le bloc B (traversable en couche A)
        assertEquals(3, m.getJoueur().getX());
        m.basculerCouche();
        assertEquals(Couche.A, m.getGrille().getCoucheActive(), "bascule refusée");
    }

    @Test
    void unePommeRejointLaReserveMemeAvecTousSesCoeurs() {
        Model m = modele(List.of("#Jo P#"));
        List<Evenement> recus = new ArrayList<>();
        m.ajouterObservateur(recus::add);
        m.deplacerJoueur(Direction.DROITE);
        assertEquals(1, m.getPommesEnReserve());
        assertEquals(Joueur.VIE_INITIALE, m.getJoueur().getPointsDeVie(), "ramasser ne soigne pas");
        assertTrue(m.getPommes().get(0).estRamassee());
        assertTrue(recus.contains(Evenement.POMME_RAMASSEE));
    }

    @Test
    void mangerUnePommeRendUnCoeur() {
        Model m = modele(List.of("#Jo P#"));
        m.getJoueur().setPointsDeVie(1);
        m.deplacerJoueur(Direction.DROITE);
        List<Evenement> recus = new ArrayList<>();
        m.ajouterObservateur(recus::add);
        m.mangerPomme();
        assertEquals(2, m.getJoueur().getPointsDeVie());
        assertEquals(0, m.getPommesEnReserve());
        assertTrue(recus.contains(Evenement.SOIN));
    }

    @Test
    void onNeMangePasSansPommeNiAvecTousSesCoeurs() {
        Model m = modele(List.of("#Jo P#"));
        m.mangerPomme();
        assertTrue(m.getMessage().contains("pas de pomme"));
        m.deplacerJoueur(Direction.DROITE);
        List<Evenement> recus = new ArrayList<>();
        m.ajouterObservateur(recus::add);
        m.mangerPomme();
        assertEquals(1, m.getPommesEnReserve(), "la pomme est gardée pour plus tard");
        assertTrue(m.getMessage().contains("pleine forme"));
        assertTrue(recus.contains(Evenement.POMME_REFUSEE));
    }

    @Test
    void laReserveSuitLeJoueurMaisRevientAuDebutSiLeNiveauRecommence() {
        Model m = new Model(List.of(
            DefinitionNiveau.depuisLignes("un", Ere.PIXEL_8, List.of("#JoP#")),
            DefinitionNiveau.depuisLignes("deux", Ere.PIXEL_8, List.of("#Jo  P#"))));
        m.lancerNiveau(0);
        m.deplacerJoueur(Direction.DROITE);
        m.tic();
        m.deplacerJoueur(Direction.DROITE); // porte
        m.passerAuNiveauSuivant();
        m.finirTransition();
        assertEquals(1, m.getPommesEnReserve(), "la pomme du niveau 1 est toujours là");
        m.deplacerJoueur(Direction.DROITE);
        assertEquals(2, m.getPommesEnReserve());
        m.recommencerNiveau();
        assertEquals(1, m.getPommesEnReserve(), "recommencer rend la réserve du début du niveau");
    }

    @Test
    void laReserveEstLimitee() {
        Model m = new Model(List.of(DefinitionNiveau.depuisLignes("t", Ere.PIXEL_8, List.of("#Jo P#"))));
        m.lancerNiveau(0, Model.RESERVE_MAX);
        m.deplacerJoueur(Direction.DROITE);
        assertEquals(Model.RESERVE_MAX, m.getPommesEnReserve());
        assertFalse(m.getPommes().get(0).estRamassee(), "la pomme reste par terre");
    }

    @Test
    void uneBasculeImpossibleEstRetenueQuelquesTics() {
        Model m = modele(List.of("#J b  P#"), Capacite.BASCULE_COUCHE);
        m.deplacerJoueur(Direction.DROITE);
        m.tic();
        m.deplacerJoueur(Direction.DROITE); // dans le bloc B (traversable en couche A)
        m.basculerCouche();
        assertEquals(Couche.A, m.getGrille().getCoucheActive(), "impossible tout de suite");
        m.tic();
        m.deplacerJoueur(Direction.DROITE); // on sort du bloc
        m.tic();
        assertEquals(Couche.B, m.getGrille().getCoucheActive(), "la bascule retenue se fait dès que possible");
    }

    @Test
    void apresUneBasculeOnALeTempsDeSauter() {
        List<String> carte = List.of(
            "#####",
            "#   #",
            "#J  #",
            "#a P#",
            "#   #",
            "#####");
        Model m = modele(carte, Capacite.BASCULE_COUCHE, Capacite.SAUT);
        m.basculerCouche(); // le bloc A disparaît sous les pieds du joueur
        tics(m, 2);
        assertEquals(2, m.getJoueur().getY(), "le joueur reste un court instant suspendu");
        m.tic();
        assertEquals(EtatJoueur.EN_CHUTE, m.getJoueur().getEtat());

        Model saut = modele(carte, Capacite.BASCULE_COUCHE, Capacite.SAUT);
        saut.basculerCouche();
        saut.tic();
        saut.sauter();
        saut.tic();
        assertEquals(1, saut.getJoueur().getY(), "on peut encore sauter pendant ce court instant");
    }

    @Test
    void laPauseFigeLeJeu() {
        Model m = modele(List.of("#J   P#"));
        m.definirIntention(Direction.DROITE);
        m.mettreEnPause();
        assertEquals(EtatPartie.PAUSE, m.getEtatPartie());
        tics(m, 3);
        assertEquals(1, m.getJoueur().getX());
        m.reprendre();
        m.definirIntention(Direction.DROITE);
        m.tic();
        assertEquals(2, m.getJoueur().getX());
    }

    @Test
    void lesObservateursRecoiventLesEvenements() {
        Model m = new Model(List.of(DefinitionNiveau.depuisLignes("t", Ere.PIXEL_8, List.of("#J*P#"))));
        List<Evenement> recus = new ArrayList<>();
        m.ajouterObservateur(recus::add);
        m.lancerNiveau(0);
        m.deplacerJoueur(Direction.DROITE);
        assertTrue(recus.contains(Evenement.NIVEAU_CHARGE));
        assertTrue(recus.contains(Evenement.ETAT_PARTIE));
        assertTrue(recus.contains(Evenement.FRAGMENT));
        assertTrue(recus.contains(Evenement.PORTE_OUVERTE));
    }
}
