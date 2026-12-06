package org.Cry_Legende.sHMessageAnnouncer.announcement;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.Cry_Legende.sHMessageAnnouncer.util.TextUtil;

import java.util.List;

/**
 * Une annonce : ses lignes, préparées une fois au chargement de config.yml.
 */
public record Announcement(String id, List<Line> lines) {

    /**
     * Une ligne au format MiniMessage. Sans placeholder ({@code %...%}), le texte final et son composant sont prêts
     * dès le chargement et identiques pour tous les joueurs ; avec placeholders, seul le modèle est connu et chaque
     * joueur voit sa propre évaluation.
     *
     * @param template modèle MiniMessage, codes &amp; déjà traduits
     * @param text     texte final d'une ligne sans placeholder, null sinon
     * @param fixed    composant de {@code text}, null si la ligne a des placeholders
     */
    public record Line(String template, String text, Component fixed) {

        /**
         * Prépare une ligne de config.yml : codes &amp; traduits en tags MiniMessage, ligne relue sous sa forme
         * canonique, puis texte final et composant tout de suite si elle n'a aucun placeholder.
         */
        public static Line parse(MiniMessage miniMessage, String rawLine) {
            String template = miniMessage.serialize(miniMessage.deserialize(TextUtil.translateLegacyCodes(rawLine)));
            if (template.indexOf('%') >= 0) {
                return new Line(template, null, null);
            }
            String text = TextUtil.translateLegacyCodes(template);
            return new Line(template, text, miniMessage.deserialize(text));
        }

        /** Vrai si la ligne doit être évaluée pour chaque joueur. */
        public boolean dynamic() {
            return fixed == null;
        }
    }
}
