package me.havethacourage.justhearts.data;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Чтение и запись data.yml. Потокобезопасна: save можно вызывать из async-задачи. */
public final class HeartStorage {

    private final File file;
    private final Logger logger;
    private final Object writeLock = new Object();

    public HeartStorage(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public Map<UUID, Integer> load() {
        Map<UUID, Integer> result = new HashMap<>();
        if (!file.exists()) {
            return result;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("hearts");
        if (section == null) {
            return result;
        }

        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                if (section.contains(key + ".amount")) {
                    result.put(uuid, Math.max(0, section.getInt(key + ".amount")));
                }
            } catch (IllegalArgumentException e) {
                logger.warning("Invalid UUID in data.yml: " + key);
            }
        }
        return result;
    }

    /** Сохраняет переданный снимок. Пишет во временный файл и подменяет оригинал, чтобы не повредить данные. */
    public void save(Map<UUID, Integer> hearts) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of("JustHearts data: permanent hearts per player UUID."));
        hearts.forEach((uuid, amount) -> yaml.set("hearts." + uuid + ".amount", amount));
        String content = yaml.saveToString();

        synchronized (writeLock) {
            try {
                Path target = file.toPath();
                Path temp = target.resolveSibling(file.getName() + ".tmp");
                Files.createDirectories(target.toAbsolutePath().getParent());
                Files.writeString(temp, content, StandardCharsets.UTF_8);
                try {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Could not save data.yml", e);
            }
        }
    }
}
