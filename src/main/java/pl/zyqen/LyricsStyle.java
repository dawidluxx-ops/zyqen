package pl.zyqen;

import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Czcionka napisow w wybranej grubosci i rozjasnianie dla neonu. */
public class LyricsStyle {
    public static final String[] NAMES = {"Cienka", "Poppins", "Gruba", "Pacifico", "Bebas", "Lobster",
            "Anton", "Righteous", "Pixel", "Odręczna", "Kaligrafia", "Komiks"};
    private static final String[] FONTS = {"light", "ui", "bold", "pacifico", "bebas", "lobster",
            "anton", "righteous", "pixel", "indie", "vibes", "bangers"};

    public static Text text(String s) {
        return text(s, ZyqenVisuals.config.lyricsFont);
    }

    public static Text text(String s, int font) {
        return Text.literal(s).setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(
                Identifier.of("zyqenvisuals", FONTS[Math.floorMod(font, FONTS.length)]))));
    }

    /** Srodek neonowej litery jest prawie bialy. */
    public static int brighten(int rgb) {
        int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF;
        r += (255 - r) * 3 / 5;
        g += (255 - g) * 3 / 5;
        b += (255 - b) * 3 / 5;
        return r << 16 | g << 8 | b;
    }
}
