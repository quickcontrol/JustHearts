package me.havethacourage.justhearts.config;

import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.logging.Logger;

/**
 * Разобранный и проверенный config.yml. Всё парсится один раз при загрузке/перезагрузке,
 * а не при каждом событии.
 */
public final class Settings {

    public enum MessageType {
        CHAT, ACTIONBAR, TITLE;

        static MessageType parse(String raw) {
            if (raw != null) {
                for (MessageType type : values()) {
                    if (type.name().equalsIgnoreCase(raw.trim())) {
                        return type;
                    }
                }
            }
            return CHAT;
        }
    }

    public record Pvp(boolean enabled, int amount, double chance, boolean missFeedback) {
    }

    public record SoundEffect(boolean enabled, Key key, float volume, float pitch) {
    }

    public record ParticleEffect(boolean enabled, Particle particle, int count, double spread) {
    }

    private final JavaPlugin plugin;
    private FileConfiguration config;

    private double maxHealth;
    private int maxHearts;
    private int defaultHearts;
    private String prefix;
    private boolean checkUpdates;
    private boolean autosaveEnabled;
    private int autosaveMinutes;
    private Pvp pvp;

    private final NavigableMap<Integer, Integer> levelHearts = new TreeMap<>();
    private final Map<FeedbackType, MessageType> messageTypes = new EnumMap<>(FeedbackType.class);
    private final Map<FeedbackType, SoundEffect> sounds = new EnumMap<>(FeedbackType.class);
    private final Map<FeedbackType, ParticleEffect> particles = new EnumMap<>(FeedbackType.class);

    public Settings(JavaPlugin plugin) {
        this.plugin = plugin;
        parse();
    }

    public void reload() {
        plugin.reloadConfig();
        parse();
    }

    private void parse() {
        config = plugin.getConfig();
        Logger log = plugin.getLogger();

        // max-hearts задаётся в HP (2 HP = 1 сердце) — так код работал и раньше
        maxHealth = Math.max(2, config.getInt("max-hearts", 40));
        maxHearts = (int) (maxHealth / 2);
        defaultHearts = Math.max(0, config.getInt("default-hearts", 10));
        prefix = config.getString("prefix", "");
        checkUpdates = config.getBoolean("check-updates", true);
        autosaveEnabled = config.getBoolean("autosave.enabled", true);
        autosaveMinutes = Math.max(1, config.getInt("autosave.interval", 5));

        levelHearts.clear();
        ConfigurationSection levels = config.getConfigurationSection("level-hearts");
        if (levels != null) {
            for (String key : levels.getKeys(false)) {
                try {
                    levelHearts.put(Integer.parseInt(key), levels.getInt(key, 0));
                } catch (NumberFormatException e) {
                    log.warning("Invalid level in level-hearts: '" + key + "' (skipped)");
                }
            }
        }

        double chance = Math.min(1.0, Math.max(0.0, config.getDouble("pvp-steal.chance", 1.0)));
        pvp = new Pvp(
                config.getBoolean("pvp-steal.enabled", true),
                Math.max(1, config.getInt("pvp-steal.amount", 1)),
                chance,
                config.getBoolean("pvp-steal.miss-feedback", true));

        messageTypes.clear();
        sounds.clear();
        particles.clear();
        for (FeedbackType type : FeedbackType.values()) {
            String key = type.key();
            messageTypes.put(type, MessageType.parse(config.getString("message-type." + key)));
            sounds.put(type, parseSound("sounds." + key));
            particles.put(type, parseParticle("particles." + key));
        }
    }

    private SoundEffect parseSound(String path) {
        boolean enabled = config.getBoolean(path + ".enabled", true);
        String name = config.getString(path + ".name", "");
        float volume = (float) config.getDouble(path + ".volume", 1.0);
        float pitch = (float) config.getDouble(path + ".pitch", 1.0);

        Key key = null;
        if (enabled) {
            if (name == null || name.isBlank()) {
                plugin.getLogger().warning("Empty sound name in " + path + " — sound disabled.");
                enabled = false;
            } else {
                try {
                    key = Key.key(name.trim().toLowerCase(Locale.ROOT));
                } catch (InvalidKeyException e) {
                    plugin.getLogger().warning("Invalid sound name '" + name + "' in " + path + " — sound disabled.");
                    enabled = false;
                }
            }
        }
        return new SoundEffect(enabled, key, volume, pitch);
    }

    private ParticleEffect parseParticle(String path) {
        boolean enabled = config.getBoolean(path + ".enabled", true);
        String name = config.getString(path + ".name", "HEART");
        int count = Math.max(1, config.getInt(path + ".count", 10));
        double spread = config.getDouble(path + ".spread", 0.5);

        Particle particle = null;
        if (enabled) {
            try {
                particle = Particle.valueOf(name.trim().toUpperCase(Locale.ROOT));
                if (particle.getDataType() != Void.class) {
                    plugin.getLogger().warning("Particle '" + name + "' in " + path
                            + " needs extra data and is not supported — particle disabled.");
                    enabled = false;
                }
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid particle name '" + name + "' in " + path + " — particle disabled.");
                enabled = false;
            }
        }
        return new ParticleEffect(enabled, particle, count, spread);
    }

    // ---------------- Getters ----------------

    public double maxHealth() {
        return maxHealth;
    }

    public int maxHearts() {
        return maxHearts;
    }

    public int defaultHearts() {
        return defaultHearts;
    }

    public String prefix() {
        return prefix;
    }

    public boolean checkUpdates() {
        return checkUpdates;
    }

    public boolean autosaveEnabled() {
        return autosaveEnabled;
    }

    public int autosaveMinutes() {
        return autosaveMinutes;
    }

    public Pvp pvp() {
        return pvp;
    }

    /** Суммарный бонус сердец за уровень. */
    public int levelBonus(int level) {
        int bonus = 0;
        for (int value : levelHearts.headMap(level, true).values()) {
            bonus += value;
        }
        return bonus;
    }

    public MessageType messageType(FeedbackType type) {
        return messageTypes.get(type);
    }

    public SoundEffect sound(FeedbackType type) {
        return sounds.get(type);
    }

    public ParticleEffect particle(FeedbackType type) {
        return particles.get(type);
    }

    /** Сырой шаблон сообщения из секции messages. */
    public String message(String key) {
        return config.getString("messages." + key, "<red>Missing message: " + key);
    }
}
