package fr.polytech.jeu.model;

/**
 * Personnage non joueur. Quand le joueur lui parle, il lui transmet sa
 * capacité : la "marche des rêves", qui permet de se tenir debout sur les
 * branches (feuilles) et les nuages.
 */
public class Bot extends Element {

    private final String nom;
    private final String message;
    private final String messageApresDon;

    public Bot(int x, int y) {
        this(x, y, "Guide",
            "Bienvenue dans le rêve ! Je te confie la marche des rêves : appuie sur A pour marcher sur les branches et les nuages.",
            "La porte est tout là-haut, au-dessus des nuages... Active ta capacité avec A !");
    }

    public Bot(int x, int y, String nom, String message, String messageApresDon) {
        super(x, y);
        this.nom = nom;
        this.message = message;
        this.messageApresDon = messageApresDon;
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
     * donne et l'active directement.
     * @return la réplique du bot
     */
    public String interagir(Joueur joueur) {
        if (!joueur.possedeMarcheDesReves()) {
            joueur.obtenirMarcheDesReves();
            return nom + " : \"" + message + "\"";
        }
        return nom + " : \"" + messageApresDon + "\"";
    }

    public String getNom() {
        return nom;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return "B";
    }
}
