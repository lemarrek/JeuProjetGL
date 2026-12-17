package fr.polytech.jeu.view.theme;

import java.util.EnumMap;
import java.util.Map;

import fr.polytech.jeu.model.Couche;
import fr.polytech.jeu.model.DefinitionNiveau;
import fr.polytech.jeu.model.Ere;

/** Un thème par ère, tous partageant la même banque d'images. */
public final class Themes {

    private final BanqueImages images = new BanqueImages();
    private final Map<Ere, Theme> themes = new EnumMap<>(Ere.class);

    public Themes() {
        themes.put(Ere.TERMINAL, new ThemeTerminal(images));
        themes.put(Ere.FORMES, new ThemeFormes(images));
        themes.put(Ere.PIXEL_8, new ThemePixel8(images));
        themes.put(Ere.PIXEL_16, new ThemePixel16(images));
        themes.put(Ere.PRERENDU, new ThemePrerendu(images));
        themes.put(Ere.CARTOON, new ThemeCartoon(images));
        themes.put(Ere.REVE, new ThemeReve(images));
    }

    public Theme pour(Ere ere) {
        return themes.get(ere);
    }

    /**
     * Thème d'un niveau selon la couche du rêve active : la couche B du
     * dernier niveau est un souvenir des premiers rêves, dessiné en 8-bit.
     */
    public Theme pour(DefinitionNiveau niveau, Couche couche) {
        return couche == Couche.B ? pour(Ere.PIXEL_8) : pour(niveau.getEre());
    }

    public BanqueImages images() {
        return images;
    }
}
