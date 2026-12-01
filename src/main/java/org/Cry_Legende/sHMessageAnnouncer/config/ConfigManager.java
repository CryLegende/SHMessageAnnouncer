package org.Cry_Legende.sHMessageAnnouncer.config;

import org.Cry_Legende.sHMessageAnnouncer.FichierConfig;
import org.Cry_Legende.sHMessageAnnouncer.NomsJeu;
import org.Cry_Legende.sHMessageAnnouncer.SHMessageAnnouncer;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class ConfigManager {

    private final SHMessageAnnouncer plugin;
    private boolean announcerEnabledOnStart;
    private boolean random;
    private int announceInterval;
    private boolean soundEnabled;
    private Sound soundName;
    private float soundVolume;
    private float soundPitch;
    private List<String> intervalList;
    private ConfigurationSection announcementsSection;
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

        this.soundEnabled = config.getBoolean("sound.enabled", false);
        String rawSound = config.getString("sound.sound_name", "BLOCK_NOTE_BLOCK_HARP");
        if (rawSound == null || rawSound.isBlank() || rawSound.trim().equalsIgnoreCase("none")) {
            // Son vide ou none : les annonces partent sans son
            this.soundEnabled = false;
            rawSound = "BLOCK_NOTE_BLOCK_HARP";
        }
        this.soundName = sound(rawSound);
        if (this.soundName == null) {
            plugin.getLogger().warning("Invalid sound name in config.yml: " + config.getString("sound.sound_name") + ". Using default.");
            this.soundName = Sound.BLOCK_NOTE_BLOCK_HARP;
        }
        this.soundVolume = (float) config.getDouble("sound.volume", 0.5);
        this.soundPitch = (float) config.getDouble("sound.pitch", 1.2);

        this.intervalList = config.getStringList("interval_announcement_list");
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

    /**
     * Saves a new set of announcements to the config.yml file.
     * This is used by the converter to write the modern MiniMessage format.
     *
     * @param convertedAnnouncements A map where the key is the announcement ID and the value is a list of MiniMessage strings.
     */
    public void saveConvertedConfig(Map<String, List<String>> convertedAnnouncements) {
        FileConfiguration config = plugin.getConfig();

        // Overwrite the announcements section with the new, converted data
        // Using `createSection` effectively clears the old one and ensures the path exists
        ConfigurationSection newAnnouncementsSection = config.createSection("announcements");

        for (Map.Entry<String, List<String>> entry : convertedAnnouncements.entrySet()) {
            newAnnouncementsSection.set(entry.getKey(), entry.getValue());
        }

        // Save the changes to the config.yml file on disk
        plugin.saveConfig();

        // Reload all config values into this manager to reflect the changes immediately
        this.load();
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

    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    public Sound getSoundName() {
        return soundName;
    }

    public float getSoundVolume() {
        return soundVolume;
    }

    public float getSoundPitch() {
        return soundPitch;
    }

    public List<String> getIntervalList() {
        return Collections.unmodifiableList(intervalList);
    }

    public ConfigurationSection getAnnouncementsSection() {
        return announcementsSection;
    }
}