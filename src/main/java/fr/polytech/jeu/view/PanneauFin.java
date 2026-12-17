package fr.polytech.jeu.view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;

import javax.swing.JPanel;

import fr.polytech.jeu.model.Ere;
import fr.polytech.jeu.view.theme.Theme;
import fr.polytech.jeu.view.theme.Themes;

/** Écran de fin : le réveil, puis les crédits. */
public class PanneauFin extends JPanel {

    /** Crédits affichés à la fin (à compléter librement). */
    private static final String[] CREDITS = {
        "1ception",
        "",
        "Un jeu de",
        "Emilio Stien",
        "Kelig Le Marrec",
        "Marcus Sabon",
        "",
        "Projet de génie logiciel",
        "Polytech",
        "",
        "Merci d'avoir joué !",
    };

    private final Themes themes;
    private double temps;

    public PanneauFin(Themes themes) {
        this.themes = themes;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(Ecran.LARGEUR, Ecran.HAUTEUR));
    }

    public void demarrer() {
        temps = 0;
    }

    public void avancer(double dt) {
        temps += dt;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.transform(Ecran.transformation(getWidth(), getHeight()));
        g.clip(new Rectangle(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR));
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setPaint(new GradientPaint(0, 0, new Color(255, 214, 160), 0, Ecran.HAUTEUR, new Color(255, 246, 226)));
        g.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        Theme reve = themes.pour(Ere.REVE);
        double apparition = Courbes.borner((temps - 0.8) / 1.5);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) apparition));
        reve.dessinerTitre(g, "Tu as atteint la profondeur des rêves", Ecran.LARGEUR / 2.0, 120, temps);

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        FontMetrics fm = g.getFontMetrics();
        double y = Ecran.HAUTEUR + 20 - Math.max(0, temps - 2.5) * 34;
        for (String ligne : CREDITS) {
            // apparaît en bas (sans passer sous l'aide), s'efface sous le titre
            double alpha = Courbes.borner((y - 200) / 60) * Courbes.borner((548 - y) / 50);
            if (alpha > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, alpha)));
                g.setColor(ligne.equals("1ception") ? new Color(200, 90, 150) : new Color(96, 60, 110));
                g.drawString(ligne, (float) ((Ecran.LARGEUR - fm.stringWidth(ligne)) / 2), (float) y);
            }
            y += 38;
        }
        if (temps > 3 && ((int) (temps * 1.6)) % 2 == 0) {
            g.setComposite(AlphaComposite.SrcOver);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
            FontMetrics fa = g.getFontMetrics();
            String aide = "Entrée : retour au menu";
            g.setColor(new Color(120, 90, 130));
            g.drawString(aide, (float) ((Ecran.LARGEUR - fa.stringWidth(aide)) / 2), Ecran.HAUTEUR - 20);
        }
        // on arrive du fondu au blanc
        double blanc = 1 - Courbes.borner(temps / 1.6);
        if (blanc > 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) blanc));
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, Ecran.LARGEUR, Ecran.HAUTEUR);
        }
        g.dispose();
        Toolkit.getDefaultToolkit().sync();
    }
}
