package me.havethacourage.justhearts.listener;

import me.havethacourage.justhearts.config.FeedbackType;
import me.havethacourage.justhearts.config.Settings;
import me.havethacourage.justhearts.feedback.Feedback;
import me.havethacourage.justhearts.heart.HeartManager;
import me.havethacourage.justhearts.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Кража сердец при убийстве игрока игроком (секция pvp-steal в config.yml). */
public final class PvpListener implements Listener {

    private final Settings settings;
    private final HeartManager hearts;
    private final Feedback feedback;

    public PvpListener(Settings settings, HeartManager hearts, Feedback feedback) {
        this.settings = settings;
        this.hearts = hearts;
        this.feedback = feedback;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Settings.Pvp pvp = settings.pvp();
        if (!pvp.enabled()) {
            return;
        }

        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) {
            return;
        }

        // у убийцы уже максимум — кража не происходит
        if (hearts.remainingCapacity(killer) <= 0) {
            killer.sendMessage(Text.parse(settings.message("pvp-steal-max")));
            return;
        }

        int available = hearts.permanent(victim.getUniqueId());
        boolean success = available > 0 && ThreadLocalRandom.current().nextDouble() < pvp.chance();
        if (!success) {
            if (pvp.missFeedback()) {
                killer.sendMessage(Text.parse(settings.message("pvp-steal-miss")));
                feedback.playSound(killer, FeedbackType.LOSE);
            }
            return;
        }

        int stolen = Math.min(pvp.amount(), Math.min(available, hearts.remainingCapacity(killer)));
        hearts.changePermanent(victim, -stolen, false);
        hearts.changePermanent(killer, stolen, false);

        Map<String, String> placeholders = Map.of(
                "amount", String.valueOf(stolen),
                "killer", killer.getName(),
                "victim", victim.getName());
        killer.sendMessage(Text.parse(settings.message("pvp-steal-killer"), placeholders));
        victim.sendMessage(Text.parse(settings.message("pvp-steal-victim"), placeholders));
        feedback.playEffects(killer, FeedbackType.GAIN);
        feedback.playEffects(victim, FeedbackType.LOSE);
    }
}
