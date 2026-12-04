package me.havethacourage.justhearts.feedback;

import me.havethacourage.justhearts.config.FeedbackType;
import me.havethacourage.justhearts.config.Settings;
import me.havethacourage.justhearts.util.Text;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

import java.time.Duration;

/** Сообщения, звуки и частицы при получении/потере сердец. */
public final class Feedback {

    private static final Title.Times TITLE_TIMES =
            Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(2), Duration.ofMillis(500));

    private final Settings settings;

    public Feedback(Settings settings) {
        this.settings = settings;
    }

    /** Сообщение + звук + частицы. */
    public void notify(Player player, FeedbackType type) {
        sendMessage(player, type);
        playEffects(player, type);
    }

    public void sendMessage(Player player, FeedbackType type) {
        Component message = Text.parse(settings.message(type.key()));
        switch (settings.messageType(type)) {
            case ACTIONBAR -> player.sendActionBar(message);
            case TITLE -> player.showTitle(Title.title(message, Component.empty(), TITLE_TIMES));
            case CHAT -> player.sendMessage(message);
        }
    }

    public void playEffects(Player player, FeedbackType type) {
        playSound(player, type);
        spawnParticle(player, type);
    }

    public void playSound(Player player, FeedbackType type) {
        Settings.SoundEffect effect = settings.sound(type);
        if (!effect.enabled()) {
            return;
        }
        player.playSound(Sound.sound(effect.key(), Sound.Source.MASTER, effect.volume(), effect.pitch()));
    }

    public void spawnParticle(Player player, FeedbackType type) {
        Settings.ParticleEffect effect = settings.particle(type);
        if (!effect.enabled()) {
            return;
        }
        double spread = effect.spread();
        player.getWorld().spawnParticle(effect.particle(), player.getLocation().add(0, 1, 0),
                effect.count(), spread, spread, spread, 0);
    }
}
