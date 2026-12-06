package org.Cry_Legende.sHMessageAnnouncer.announcer;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.Cry_Legende.sHMessageAnnouncer.SHMessageAnnouncer;
import org.Cry_Legende.sHMessageAnnouncer.announcement.Announcement;
import org.Cry_Legende.sHMessageAnnouncer.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

public class AnnouncementManager {
    private final SHMessageAnnouncer plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    // Remplacés d'un bloc à chaque chargement : jamais lus à moitié remplis, d'où qu'on les lise
    private volatile Map<String, Announcement> announcements = Map.of();
    private volatile List<String> rotation = List.of();

    public AnnouncementManager(SHMessageAnnouncer plugin) {
        this.plugin = plugin;
    }

    /**
     * Loads announcements from the configuration. Legacy '&' codes are translated before parsing, and every line
     * without a placeholder is turned into its final text and component once, so that sending it costs nothing more
     * than the send itself.
     */
    public void loadAnnouncements() {
        Map<String, Announcement> loaded = new LinkedHashMap<>();
        ConfigurationSection section = plugin.getConfigManager().getAnnouncementsSection();
        if (section != null) {
            for (String id : section.getKeys(false)) {
                List<Announcement.Line> lines = new ArrayList<>();
                for (String rawLine : section.getStringList(id)) {
                    lines.add(Announcement.Line.parse(miniMessage, rawLine));
                }
                loaded.put(id, new Announcement(id, List.copyOf(lines)));
            }
        }
        announcements = Collections.unmodifiableMap(loaded);

        // A rotation entry without a definition would be a silent gap of one full interval: it is skipped and reported.
        List<String> active = new ArrayList<>();
        for (String id : plugin.getConfigManager().getIntervalList()) {
            if (loaded.containsKey(id)) {
                active.add(id);
            } else {
                plugin.getLogger().warning("Announcement '" + id + "' is in interval_announcement_list but is not defined in 'announcements': skipped.");
            }
        }
        rotation = List.copyOf(active);
        plugin.getLogger().info("Loaded " + loaded.size() + " announcements.");
    }

    /** Ids of the automatic rotation that have a definition, in the order of interval_announcement_list. */
    public List<String> getRotation() {
        return rotation;
    }

    /**
     * Sends an announcement to a specific audience, with the placeholders of {@code papiParser}.
     *
     * @param audience   The audience to send the message to.
     * @param id         The ID of the announcement to send.
     * @param papiParser The player to use for parsing PlaceholderAPI placeholders.
     */
    public void sendAnnouncement(Audience audience, String id, Player papiParser) {
        Announcement announcement = announcements.get(id);
        if (announcement == null) return;
        send(audience, components(announcement, papiParser, new HashMap<>()));
    }

    /**
     * Envoie l'annonce à tous les joueurs de ce serveur, chacun avec ses propres placeholders, ou avec ceux de
     * {@code papiParser} s'il est donné (alors évaluée une seule fois). Un joueur dont l'évaluation échoue ne coupe pas
     * l'envoi aux autres.
     */
    public void broadcast(String id, Player papiParser) {
        Announcement announcement = announcements.get(id);
        if (announcement == null) return;
        // Texte évalué -> composant : deux joueurs qui voient la même ligne partagent le même composant
        Map<String, Component> evaluated = new HashMap<>();
        List<Component> common = papiParser != null ? components(announcement, papiParser, evaluated) : null;
        int failed = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                send(player, common != null ? common : components(announcement, player, evaluated));
            } catch (RuntimeException e) {
                if (failed++ == 0) {
                    plugin.getLogger().log(Level.WARNING, "Announcement '" + id + "' failed for " + player.getName() + ", the other players still get it", e);
                }
            }
        }
        if (failed > 1) {
            plugin.getLogger().warning("Announcement '" + id + "' failed for " + (failed - 1) + " other player(s).");
        }
    }

    /**
     * Évalue les placeholders de l'annonce pour un joueur.
     *
     * @return les lignes finales, au format MiniMessage, ou null si l'annonce n'existe pas
     */
    public List<String> render(String id, Player papiParser) {
        Announcement announcement = announcements.get(id);
        if (announcement == null) return null;

        List<String> lines = new ArrayList<>(announcement.lines().size());
        for (Announcement.Line line : announcement.lines()) {
            lines.add(line.dynamic() ? evaluate(line, papiParser) : line.text());
        }
        return lines;
    }

    /** Envoie des lignes déjà évaluées, puis joue le son configuré. */
    public void sendRendered(Audience audience, List<String> lines) {
        send(audience, parse(lines));
    }

    /** Envoie des lignes déjà évaluées à tous les joueurs de ce serveur (lignes lues une seule fois). */
    public void broadcastRendered(List<String> lines) {
        List<Component> components = parse(lines);
        for (Player player : Bukkit.getOnlinePlayers()) {
            send(player, components);
        }
    }

    /**
     * Plays the configured sound to a given audience.
     *
     * @param audience The audience to play the sound to.
     */
    public void playSound(Audience audience) {
        Sound sound = plugin.getConfigManager().getSound();
        if (sound != null) {
            audience.playSound(sound);
        }
    }

    public Announcement getAnnouncement(String id) {
        return announcements.get(id);
    }

    public Set<String> getAnnouncementIds() {
        return announcements.keySet();
    }

    /** Composants de l'annonce pour un joueur : les lignes fixes telles quelles, les autres évaluées. */
    private List<Component> components(Announcement announcement, Player papiParser, Map<String, Component> evaluated) {
        List<Component> result = new ArrayList<>(announcement.lines().size());
        for (Announcement.Line line : announcement.lines()) {
            if (!line.dynamic()) {
                result.add(line.fixed());
                continue;
            }
            String text = evaluate(line, papiParser);
            Component component = evaluated.get(text);
            if (component == null) {
                component = miniMessage.deserialize(text);
                evaluated.put(text, component);
            }
            result.add(component);
        }
        return result;
    }

    /** Placeholders de PlaceholderAPI, puis codes &amp; que ceux-ci auraient rendus. */
    private static String evaluate(Announcement.Line line, Player papiParser) {
        return TextUtil.translateLegacyCodes(PlaceholderAPI.setPlaceholders(papiParser, line.template()));
    }

    private List<Component> parse(List<String> lines) {
        List<Component> components = new ArrayList<>(lines.size());
        for (String line : lines) {
            components.add(miniMessage.deserialize(line));
        }
        return components;
    }

    private void send(Audience audience, List<Component> lines) {
        for (Component line : lines) {
            audience.sendMessage(line);
        }
        playSound(audience);
    }
}
