package org.Cry_Legende.sHMessageAnnouncer.util;

/**
 * Utility class for text manipulation.
 */
public final class TextUtil {

    /**
     * Translates traditional ampersand (&) color codes into MiniMessage tags.
     * This allows using both formats in configuration files.
     *
     * @param text The string to translate.
     * @return The translated string, ready for MiniMessage parsing.
     */
    public static String translateLegacyCodes(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        if (text.indexOf('&') < 0) {
            return text;
        }
        // One pass over the text; the letters are case-insensitive, like the legacy codes.
        StringBuilder out = new StringBuilder(text.length() + 16);
        int last = text.length() - 1;
        for (int i = 0; i <= last; i++) {
            char c = text.charAt(i);
            String tag = c == '&' && i < last ? tag(text.charAt(i + 1)) : null;
            if (tag != null) {
                out.append(tag);
                i++;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** MiniMessage tag of a legacy code character, null if it is not one. */
    private static String tag(char code) {
        return switch (Character.toLowerCase(code)) {
            case 'k' -> "<obf>";
            case 'l' -> "<b>";
            case 'm' -> "<st>";
            case 'n' -> "<u>";
            case 'o' -> "<i>";
            case 'r' -> "<reset>";
            case '0' -> "<black>";
            case '1' -> "<dark_blue>";
            case '2' -> "<dark_green>";
            case '3' -> "<dark_aqua>";
            case '4' -> "<dark_red>";
            case '5' -> "<dark_purple>";
            case '6' -> "<gold>";
            case '7' -> "<gray>";
            case '8' -> "<dark_gray>";
            case '9' -> "<blue>";
            case 'a' -> "<green>";
            case 'b' -> "<aqua>";
            case 'c' -> "<red>";
            case 'd' -> "<light_purple>";
            case 'e' -> "<yellow>";
            case 'f' -> "<white>";
            default -> null;
        };
    }
}
