package org.Cry_Legende.sHMessageAnnouncer.util;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class TextUtilTest {

    /** La traduction d'origine : une passe de remplacement par code. */
    private static String ancienne(String text) {
        return text
            .replace("&k", "<obf>").replace("&l", "<b>").replace("&m", "<st>").replace("&n", "<u>").replace("&o", "<i>").replace("&r", "<reset>")
            .replace("&0", "<black>").replace("&1", "<dark_blue>").replace("&2", "<dark_green>").replace("&3", "<dark_aqua>").replace("&4", "<dark_red>").replace("&5", "<dark_purple>")
            .replace("&6", "<gold>").replace("&7", "<gray>").replace("&8", "<dark_gray>").replace("&9", "<blue>").replace("&a", "<green>").replace("&b", "<aqua>")
            .replace("&c", "<red>").replace("&d", "<light_purple>").replace("&e", "<yellow>").replace("&f", "<white>");
    }

    @Test
    void sameResultAsTheReplaceChainOnRandomText() {
        String alphabet = "&&&&&klmnor0123456789abcdefgxz <>%_:'\"/-";
        Random random = new Random(42);
        for (int i = 0; i < 20_000; i++) {
            StringBuilder sb = new StringBuilder();
            int length = random.nextInt(40);
            for (int j = 0; j < length; j++) {
                sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }
            String text = sb.toString();
            assertEquals(ancienne(text), TextUtil.translateLegacyCodes(text), text);
        }
    }

    @Test
    void realAnnouncementLine() {
        String line = "<hover:show_text:\"&dVotez pour obtenir le grade VIP (/vote)\">&d<b>Récompense</b> &8(&7/enchant&8) &d%math_0:_300-{shvotesreward_votes_monthly}% fois";
        assertEquals(ancienne(line), TextUtil.translateLegacyCodes(line));
    }

    @Test
    void upperCaseCodesAreCodesToo() {
        assertEquals("<red>x<b>y<green>", TextUtil.translateLegacyCodes("&Cx&Ly&A"));
    }

    @Test
    void textWithoutAmpersandIsReturnedAsIs() {
        String text = "<gold>déjà en MiniMessage";
        assertSame(text, TextUtil.translateLegacyCodes(text));
        assertEquals("", TextUtil.translateLegacyCodes(""));
        assertEquals("", TextUtil.translateLegacyCodes(null));
    }

    @Test
    void trailingAmpersandAndUnknownCodesStay() {
        assertEquals("a&", TextUtil.translateLegacyCodes("a&"));
        assertEquals("&z <gold>", TextUtil.translateLegacyCodes("&z &6"));
        assertNull(null);
    }
}
