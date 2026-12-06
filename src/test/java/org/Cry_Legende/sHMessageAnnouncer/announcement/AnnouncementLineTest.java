package org.Cry_Legende.sHMessageAnnouncer.announcement;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.Cry_Legende.sHMessageAnnouncer.util.TextUtil;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnnouncementLineTest {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private static final List<String> LIGNES = List.of(
        "<hover:show_text:\"<#40E0D0>Cliquez pour voter ! <gray>(Merci ❤)\"><click:open_url:'https://skyhand.fr/vote'>\n <br> <#40E0D0><b>Votez pour SkyHand !</b> <#40E0D0>✨\n <br> \n <br> <white>Voter permet de gagner des récompenses\n <br> ",
        "<hover:show_text:\"&dVotez (/vote)\"><click:run_command:'/vote'>\n <br> &d<b>Récompense !</b> &d🎉\n <br> <white>Votez encore &d%math_0:_300-{shvotesreward_votes_monthly}% fois<white> ce mois ci\n <br> <gray>(Uniquement pour les joueurs)",
        "<br> <gradient:#FDB813:#FFD700><b>Tokens en Folie !</b></gradient> <#FFD700>💸 <white>avec d''autres &8(&7/trade <joueur>&8)",
        "<#EC407A>%shvotesreward_top_daily_name_1%<white> est le joueur ayant le plus voté aujourd'hui !"
    );

    /** Le traitement d'origine, joueur par joueur : sérialiser le composant du chargement, placeholders, codes &, lecture. */
    private static Component ancien(String raw, UnaryOperator<String> papi) {
        Component charge = MM.deserialize(TextUtil.translateLegacyCodes(raw));
        String serialise = MM.serialize(charge);
        return MM.deserialize(TextUtil.translateLegacyCodes(papi.apply(serialise)));
    }

    /** Ce que le client reçoit : le JSON du composant (deux composants égaux pour le joueur donnent le même JSON). */
    private static String envoye(Component component) {
        return GsonComponentSerializer.gson().serialize(component);
    }

    @Test
    void sameComponentAsTheOldPipelineForEveryLine() {
        UnaryOperator<String> papi = s -> s.replace("%shvotesreward_top_daily_name_1%", "Joueur_1")
            .replace("%math_0:_300-{shvotesreward_votes_monthly}%", "42");
        for (String raw : LIGNES) {
            Announcement.Line line = Announcement.Line.parse(MM, raw);
            Component attendu = ancien(raw, papi);
            Component obtenu = line.dynamic()
                ? MM.deserialize(TextUtil.translateLegacyCodes(papi.apply(line.template())))
                : line.fixed();
            assertEquals(envoye(attendu), envoye(obtenu), raw);
        }
    }

    @Test
    void lineWithoutPlaceholderIsReadyAndIdenticalForAllPlayers() {
        Announcement.Line line = Announcement.Line.parse(MM, LIGNES.get(0));
        assertFalse(line.dynamic());
        assertEquals(TextUtil.translateLegacyCodes(line.template()), line.text());
        // Même résultat que l'ancien traitement quel que soit le joueur : PlaceholderAPI ne touche pas un texte sans « % »
        assertEquals(envoye(ancien(LIGNES.get(0), UnaryOperator.identity())), envoye(line.fixed()));
    }

    @Test
    void lineWithPlaceholderStaysATemplate() {
        Announcement.Line line = Announcement.Line.parse(MM, LIGNES.get(3));
        assertTrue(line.dynamic());
        assertNull(line.text());
        assertTrue(line.template().contains("%shvotesreward_top_daily_name_1%"));
    }
}
