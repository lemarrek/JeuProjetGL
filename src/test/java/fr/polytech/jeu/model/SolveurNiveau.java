package fr.polytech.jeu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Explore les états atteignables d'un niveau, en jouant
 * exactement comme le contrôleur (intention, saut, capacités, puis un tic),
 * et renvoie une suite de commandes qui mène à la porte sans subir de dégât.
 * Comme l'exploration utilise le vrai modèle, une solution trouvée ici est
 * jouable dans le jeu.
 */
final class SolveurNiveau {

    /** Ce que le joueur fait pendant un tic. */
    record Commande(Direction intention, boolean saut, boolean marche, boolean couche, boolean parler) {
        void appliquer(Model m) {
            m.definirIntention(intention);
            if (parler) {
                m.interagir();
            }
            if (marche) {
                m.basculerCapacite();
            }
            if (couche) {
                m.basculerCouche();
            }
            if (saut) {
                m.sauter();
            }
            m.tic();
        }
    }

    record Resultat(List<Commande> solution, int etatsExplores) {
        boolean estTrouve() {
            return solution != null;
        }
    }

    private record Noeud(Instantane parent, Commande commande) {
    }

    private SolveurNiveau() {
    }

    static Resultat resoudre(Model modele, int limiteEtats) {
        List<Commande> commandes = commandesUtiles(modele);
        Instantane depart = canonique(modele);
        Map<Instantane, Noeud> parents = new HashMap<>();
        Map<Instantane, Integer> couts = new HashMap<>();
        // recherche guidée (A* pondéré) : on explore d'abord les états proches
        // du prochain objectif (fragment restant le plus proche, sinon la porte)
        PriorityQueue<Candidat> file = new PriorityQueue<>();
        parents.put(depart, null);
        couts.put(depart, 0);
        file.add(new Candidat(depart, 0, POIDS * heuristique(modele)));
        while (!file.isEmpty()) {
            Candidat candidat = file.poll();
            Instantane etat = candidat.etat();
            if (couts.get(etat) < candidat.cout()) {
                continue;
            }
            for (Commande c : commandes) {
                modele.restaurer(etat);
                Grille grille = modele.getGrille();
                int vie = modele.getJoueur().getPointsDeVie();
                c.appliquer(modele);
                if (modele.estNiveauTermine()) {
                    List<Commande> chemin = new ArrayList<>();
                    chemin.add(c);
                    Instantane courant = etat;
                    while (parents.get(courant) != null) {
                        Noeud n = parents.get(courant);
                        chemin.add(n.commande());
                        courant = n.parent();
                    }
                    Collections.reverse(chemin);
                    return new Resultat(chemin, parents.size());
                }
                if (modele.getGrille() != grille || modele.getJoueur().getPointsDeVie() < vie) {
                    continue; // on cherche un chemin sans dégât
                }
                int h = heuristique(modele);
                Instantane suivant = canonique(modele);
                int cout = candidat.cout() + 1;
                Integer connu = couts.get(suivant);
                if (connu == null || cout < connu) {
                    couts.put(suivant, cout);
                    parents.put(suivant, new Noeud(etat, c));
                    file.add(new Candidat(suivant, cout, cout + POIDS * h));
                    if (parents.size() > limiteEtats) {
                        return new Resultat(null, parents.size());
                    }
                }
            }
        }
        return new Resultat(null, parents.size());
    }

    private static final int POIDS = 3;

    private record Candidat(Instantane etat, int cout, int priorite) implements Comparable<Candidat> {
        @Override
        public int compareTo(Candidat autre) {
            return Integer.compare(priorite, autre.priorite);
        }
    }

    /** Distance (en cases) au fragment restant le plus proche, ou à la porte. */
    private static int heuristique(Model m) {
        int x = m.getJoueur().getX();
        int y = m.getJoueur().getY();
        int meilleure = Integer.MAX_VALUE;
        int restants = 0;
        for (Fragment f : m.getFragments()) {
            if (!f.estRamasse()) {
                restants++;
                meilleure = Math.min(meilleure, Math.abs(f.getX() - x) + Math.abs(f.getY() - y));
            }
        }
        if (restants == 0) {
            return Math.abs(m.getPorte().getX() - x) + Math.abs(m.getPorte().getY() - y);
        }
        return meilleure + 40 * (restants - 1) + 40;
    }

    /** L'intention et le regard n'influencent pas la suite : on les neutralise pour réduire l'exploration. */
    private static Instantane canonique(Model m) {
        m.definirIntention(null);
        m.getJoueur().setRegard(Direction.DROITE);
        return m.capturer();
    }

    private static List<Commande> commandesUtiles(Model m) {
        boolean marche = m.getJoueur().possedeMarcheDesReves();
        boolean guide = !m.getBots().isEmpty();
        boolean couche = m.getJoueur().possede(Capacite.BASCULE_COUCHE);
        for (Bot b : m.getBots()) {
            marche |= b.getDon() == Capacite.MARCHE_DES_REVES;
            couche |= b.getDon() == Capacite.BASCULE_COUCHE;
        }
        List<Commande> commandes = new ArrayList<>();
        Direction[] directions = {null, Direction.GAUCHE, Direction.DROITE};
        for (Direction d : directions) {
            commandes.add(new Commande(d, false, false, false, false));
            if (m.getJoueur().possede(Capacite.SAUT)) {
                commandes.add(new Commande(d, true, false, false, false));
            }
            if (marche) {
                commandes.add(new Commande(d, false, true, false, false));
            }
            if (couche) {
                commandes.add(new Commande(d, false, false, true, false));
                commandes.add(new Commande(d, true, false, true, false));
            }
        }
        if (guide) {
            commandes.add(new Commande(null, false, false, false, true));
        }
        return commandes;
    }
}
