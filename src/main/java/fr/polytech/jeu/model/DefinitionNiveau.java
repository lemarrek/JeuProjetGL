package fr.polytech.jeu.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Tout ce qui décrit un niveau : sa carte, son ère graphique, les capacités
 * dont le joueur dispose en y entrant, l'astuce affichée au début et ce que
 * dit le Guide s'il y en a un.
 */
public final class DefinitionNiveau {

    private final String nom;
    private final Ere ere;
    private final String carte;
    private final List<String> lignes;
    private final String astuce;
    private final Set<Capacite> capacites;
    private final RepliquesGuide guide;

    /**
     * @param carte chemin de la carte dans les ressources, par exemple "/maps/map1.txt"
     * @param capacites capacités dont le joueur dispose dès l'entrée dans le niveau
     */
    public DefinitionNiveau(String nom, Ere ere, String carte, String astuce, Capacite... capacites) {
        this(nom, ere, carte, null, astuce, versEnsemble(capacites), null);
    }

    private DefinitionNiveau(String nom, Ere ere, String carte, List<String> lignes, String astuce,
                             Set<Capacite> capacites, RepliquesGuide guide) {
        this.nom = nom;
        this.ere = ere;
        this.carte = carte;
        this.lignes = lignes;
        this.astuce = astuce;
        this.capacites = Collections.unmodifiableSet(capacites);
        this.guide = guide;
    }

    /** Niveau dont la carte est donnée directement (pratique pour les tests). */
    public static DefinitionNiveau depuisLignes(String nom, Ere ere, List<String> lignes, Capacite... capacites) {
        return new DefinitionNiveau(nom, ere, null, List.copyOf(lignes), "", versEnsemble(capacites), null);
    }

    /** Même niveau, avec un Guide qui dit autre chose (et transmet éventuellement une autre capacité). */
    public DefinitionNiveau avecGuide(RepliquesGuide repliques) {
        return new DefinitionNiveau(nom, ere, carte, lignes, astuce, EnumSet.copyOf(versEnsemble(capacites)), repliques);
    }

    private static Set<Capacite> versEnsemble(Capacite... capacites) {
        Set<Capacite> ensemble = EnumSet.noneOf(Capacite.class);
        Collections.addAll(ensemble, capacites);
        return ensemble;
    }

    private static Set<Capacite> versEnsemble(Set<Capacite> capacites) {
        Set<Capacite> ensemble = EnumSet.noneOf(Capacite.class);
        ensemble.addAll(capacites);
        return ensemble;
    }

    /** Construit une grille neuve à partir de la carte. */
    public Grille creerGrille() {
        return lignes != null ? ChargeurNiveau.depuisLignes(lignes) : ChargeurNiveau.charger(carte);
    }

    public String getNom() {
        return nom;
    }

    public Ere getEre() {
        return ere;
    }

    public String getCarte() {
        return carte;
    }

    public String getAstuce() {
        return astuce;
    }

    public Set<Capacite> getCapacites() {
        return capacites;
    }

    /** Répliques du Guide de ce niveau, ou null pour garder celles par défaut. */
    public RepliquesGuide getGuide() {
        return guide;
    }

    @Override
    public String toString() {
        return nom + " (" + ere.getNom() + ")";
    }
}
