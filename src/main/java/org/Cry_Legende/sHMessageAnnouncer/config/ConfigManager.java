package org.Cry_Legende.sHMessageAnnouncer.config;

import org.Cry_Legende.sHMessageAnnouncer.FichierConfig;
import org.Cry_Legende.sHMessageAnnouncer.NomsJeu;
import org.Cry_Legende.sHMessageAnnouncer.SHMessageAnnouncer;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ConfigManager {

    private final SHMessageAnnouncer plugin;
    // Remplacés au rechargement : volatiles, lus par le minuteur et par les messages du réseau
    private volatile boolean announcerEnabledOnStart;
    private volatile boolean random;
    private volatile int announceInterval;
    // Son joué avec chaque annonce, construit une fois au chargement ; null = aucun son
    private volatile net.kyori.adventure.sound.Sound sound;
    private volatile List<String> intervalList = List.of();
    private volatile ConfigurationSection announcementsSection;
    // config.yml lu par FichierConfig : complété des options nouvelles du jar, valeurs du jar par défaut
    private volatile YamlConfiguration config = new YamlConfiguration();

    /** La rotation et les annonces sont celles du serveur : les exemples du jar n'y sont jamais ajoutés. */
    private static final String[] CONTENT = {"interval_announcement_list", "announcements"};

    public ConfigManager(SHMessageAnnouncer plugin) {
        this.plugin = plugin;
    }

    /**
     * Lit config.yml (créé depuis le jar s'il manque, complété des options nouvelles du jar). Un fichier illisible
     * donne les valeurs du jar, sans annonce.
     */
    public void load() {
        YamlConfiguration config;
        try {
            config = FichierConfig.charger(plugin, "config.yml", CONTENT);
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().severe("config.yml is invalid, using the defaults of the jar: " + e.getMessage());
            config = new YamlConfiguration();
            InputStream in = plugin.getResource("config.yml");
            if (in != null) {
                config.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
            }
        }
        this.config = config;

        this.announcerEnabledOnStart = config.getBoolean("announcer_enabled", true);
        this.random = config.getBoolean("announcer_random", false);
        this.announceInterval = config.getInt("announce_interval", 300);

        boolean soundEnabled = config.getBoolean("sound.enabled", false);
        String rawSound = config.getString("sound.sound_name", "BLOCK_NOTE_BLOCK_HARP");
        if (rawSound == null || rawSound.isBlank() || rawSound.trim().equalsIgnoreCase("none")) {
            // Son vide ou none : les annonces partent sans son
            soundEnabled = false;
            rawSound = "BLOCK_NOTE_BLOCK_HARP";
        }
        Sound soundName = sound(rawSound);
        if (soundName == null) {
            plugin.getLogger().warning("Invalid sound name in config.yml: " + config.getString("sound.sound_name") + ". Using default.");
            soundName = Sound.BLOCK_NOTE_BLOCK_HARP;
        }
        float soundVolume = (float) config.getDouble("sound.volume", 0.5);
        float soundPitch = (float) config.getDouble("sound.pitch", 1.2);
        this.sound = soundEnabled
            ? net.kyori.adventure.sound.Sound.sound(soundName, net.kyori.adventure.sound.Sound.Source.MASTER, soundVolume, soundPitch)
            : null;

        this.intervalList = List.copyOf(config.getStringList("interval_announcement_list"));
        this.announcementsSection = config.getConfigurationSection("announcements");

        if (this.announcementsSection == null) {
            plugin.getLogger().severe("The 'announcements' section is missing from your config.yml! Creating a new one.");
            this.announcementsSection = config.createSection("announcements");
        }
    }

    /**
     * Son lu en config : ancien nom (ENTITY_PLAYER_LEVELUP) ou clé (minecraft:entity.player.levelup).
     */
    static Sound sound(String raw) {
        return NomsJeu.son(raw, null, null);
    }

    /** config.yml tel qu'il a été chargé (valeurs du jar pour les options absentes). */
    public YamlConfiguration getConfig() {
        return config;
    }

    // --- Getters for all loaded values ---

    public boolean isAnnouncerEnabledOnStart() {
        return announcerEnabledOnStart;
    }

    public boolean isRandom() {
        return random;
    }

    public int getAnnounceInterval() {
        return announceInterval;
    }

    /** Son joué avec chaque annonce, ou null si les annonces partent sans son. */
    public net.kyori.adventure.sound.Sound getSound() {
        return sound;
    }

    /** interval_announcement_list tel qu'écrit dans config.yml (immuable). */
    public List<String> getIntervalList() {
        return intervalList;
    }

    public ConfigurationSection getAnnouncementsSection() {
        return announcementsSection;
    }
}