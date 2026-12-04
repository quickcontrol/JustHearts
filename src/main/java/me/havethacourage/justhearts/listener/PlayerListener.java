package me.havethacourage.justhearts.listener;

import me.havethacourage.justhearts.heart.HeartManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLevelChangeEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Поддерживает здоровье игроков актуальным при входе, респавне, смене мира и уровня. */
public final class PlayerListener implements Listener {

    private final JavaPlugin plugin;
    private final HeartManager hearts;

    public PlayerListener(JavaPlugin plugin, HeartManager hearts) {
        this.plugin = plugin;
        this.hearts = hearts;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        refreshLater(event.getPlayer(), 10L);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        refreshLater(event.getPlayer(), 1L);
    }

    @EventHandler
    public void onLevelChange(PlayerLevelChangeEvent event) {
        hearts.refresh(event.getPlayer(), event.getNewLevel(), true);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        hearts.refresh(event.getPlayer(), false);
    }

    private void refreshLater(Player player, long delayTicks) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                hearts.refresh(player, false);
            }
        }, delayTicks);
    }
}
