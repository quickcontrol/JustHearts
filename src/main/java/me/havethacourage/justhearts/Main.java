package me.havethacourage.justhearts;

import me.havethacourage.justhearts.command.JustHeartsCommand;
import me.havethacourage.justhearts.config.Settings;
import me.havethacourage.justhearts.data.HeartStorage;
import me.havethacourage.justhearts.feedback.Feedback;
import me.havethacourage.justhearts.heart.HeartManager;
import me.havethacourage.justhearts.listener.PlayerListener;
import me.havethacourage.justhearts.listener.PvpListener;
import me.havethacourage.justhearts.update.UpdateChecker;
import me.havethacourage.justhearts.util.Text;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.Objects;

/** Точка входа: только собирает компоненты вместе, логики здесь нет. */
public final class Main extends JavaPlugin {

    private Settings settings;
    private HeartStorage storage;
    private HeartManager hearts;
    private BukkitTask autosaveTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        settings = new Settings(this);
        storage = new HeartStorage(new File(getDataFolder(), "data.yml"), getLogger());
        Feedback feedback = new Feedback(settings);
        hearts = new HeartManager(settings, feedback);
        hearts.load(storage.load());

        getServer().getPluginManager().registerEvents(new PlayerListener(this, hearts), this);
        getServer().getPluginManager().registerEvents(new PvpListener(settings, hearts, feedback), this);

        PluginCommand command = Objects.requireNonNull(getCommand("justhearts"), "justhearts missing in plugin.yml");
        JustHeartsCommand handler = new JustHeartsCommand(settings, hearts, this::reloadPlugin);
        command.setExecutor(handler);
        command.setTabCompleter(handler);

        // обновить игроков, которые уже онлайн (например, после /reload)
        getServer().getScheduler().runTaskLater(this, () -> hearts.refreshAll(false), 60L);

        startAutosave();
        if (settings.checkUpdates()) {
            new UpdateChecker(this).check();
        }
        getComponentLogger().info(Text.parse("<green>JustHearts enabled!"));
    }

    @Override
    public void onDisable() {
        stopAutosave();
        if (storage != null && hearts != null) {
            storage.save(hearts.snapshot());
        }
        getComponentLogger().info(Text.parse("<red>JustHearts disabled!"));
    }

    private void reloadPlugin() {
        settings.reload();
        startAutosave();
        hearts.refreshAll(false);
    }

    private void startAutosave() {
        stopAutosave();
        if (!settings.autosaveEnabled()) {
            return;
        }
        long ticks = 20L * 60L * settings.autosaveMinutes();
        autosaveTask = getServer().getScheduler().runTaskTimerAsynchronously(this, () -> {
            storage.save(hearts.snapshot());
            getLogger().info("Data autosaved.");
        }, ticks, ticks);
    }

    private void stopAutosave() {
        if (autosaveTask != null) {
            autosaveTask.cancel();
            autosaveTask = null;
        }
    }
}
