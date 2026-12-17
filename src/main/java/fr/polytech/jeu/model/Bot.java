package fr.polytech.jeu.model;

/**
 * Personnage non joueur. Quand le joueur lui parle, il lui transmet une
 * capacité (par défaut la « marche des rêves », qui permet de se tenir debout
 * sur les branches et les nuages), puis donne un conseil.
 */
public class Bot extends Element {

    private RepliquesGuide repliques = RepliquesGuide.PAR_DEFAUT;

    public Bot(int x, int y) {
        super(x, y);
    }

    public Bot(int x, int y, RepliquesGuide repliques) {
        super(x, y);
        this.repliques = repliques;
    }

    void configurer(RepliquesGuide repliques) {
        this.repliques = repliques;
    }

    @Override
    public boolean estBloquant() {
        return true;
    }

    public boolean estProcheDe(Joueur joueur) {
        int distanceX = Math.abs(this.getX() - joueur.getX());
        int distanceY = Math.abs(this.getY() - joueur.getY());
        return distanceX <= 1 && distanceY <= 1;
    }

    /**
     * Le joueur parle au bot : s'il n'a pas encore la capacité, le bot la lui
     * donne (et l'active directement).
     * @return la réplique du bot
     */
    public String interagir(Joueur joueur) {
        Capacite don = repliques.don();
        if (don != null && !joueur.possede(don)) {
            joueur.obtenir(don);
            return repliques.nom() + " : \"" + repliques.message() + "\"";
        }
        return repliques.nom() + " : \"" + repliques.messageApresDon() + "\"";
    }

    public String getNom() {
        return repliques.nom();
    }

    public Capacite getDon() {
        return repliques.don();
    }

    @Override
    public String toString() {
        return "B";
    }
}
