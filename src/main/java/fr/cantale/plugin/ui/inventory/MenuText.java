package fr.cantale.plugin.ui.inventory;

import java.util.regex.Pattern;

/** Largeurs en pixels logiques, indépendantes du facteur de zoom. */
public final class MenuText {
    private static final Pattern COLORS = Pattern.compile("(?i)[&§][0-9a-fk-orx]");
    private MenuText() {}

    public static String categoryTitle(String displayName) {
        return "§6" + fit(displayName, 154);
    }

    public static String rewardSubtitle(String name) {
        return "§e" + fit(name, 144);
    }

    // Budget prudent pour les caractères français. Un sous-titre est rendu à échelle double.
    static String fit(String text, int limit) {
        String plain = COLORS.matcher(text).replaceAll("").strip();
        int width = 0, cut = 0;
        for (int i = 0; i < plain.length();) {
            int c = plain.codePointAt(i);
            width += switch (c) {
                case 'i', '!', '.', ':', ',', '|' -> 2;
                case 'l', ' ' -> 4;
                default -> c < 256 ? 6 : 10;
            };
            if (width > limit) return plain.substring(0, cut).stripTrailing() + "...";
            i += Character.charCount(c);
            if (width <= limit - 6) cut = i;
        }
        return plain;
    }
}
