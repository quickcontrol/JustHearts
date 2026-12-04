package me.havethacourage.justhearts.heart;

import me.havethacourage.justhearts.config.FeedbackType;
import me.havethacourage.justhearts.config.Settings;
import me.havethacourage.justhearts.feedback.Feedback;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Вся логика сердец: постоянные сердца, бонус за уровень, применение к атрибуту здоровья. */
public final class HeartManager {

    private static final double MIN_HEALTH = 2.0; // минимум одно сердце

    private final Settings settings;
    private final Feedback feedback;
    // ConcurrentHashMap: автосейв читает карту из async-потока
    private final Map<UUID, Integer> permanentHearts = new ConcurrentHashMap<>();

    public HeartManager(Settings settings, Feedback feedback) {
        this.settings = settings;
        this.feedback = feedback;
    }

    // ---------------- Data ----------------

    public void load(Map<UUID, Integer> stored) {
        permanentHearts.clear();
        permanentHearts.putAll(stored);
    }

    public Map<UUID, Integer> snapshot() {
        return Map.copyOf(permanentHearts);
    }

    // ---------------- Queries ----------------

    /** Постоянные сердца игрока; новым игрокам выдаётся стартовое значение. */
    public int permanent(UUID uuid) {
        return permanentHearts.computeIfAbsent(uuid, id -> settings.defaultHearts());
    }

    public int levelBonus(Player player) {
        return settings.levelBonus(player.getLevel());
    }

    public int totalHearts(Player player) {
        return permanent(player.getUniqueId()) + levelBonus(player);
    }

    /** Сколько ещё сердец игрок может получить до лимита max-hearts. */
    public int remainingCapacity(Player player) {
        return Math.max(0, settings.maxHearts() - totalHearts(player));
    }

    public double effectiveMaxHealth(Player player) {
        return effectiveMaxHealth(permanent(player.getUniqueId()), player.getLevel());
    }

    private double effectiveMaxHealth(int permanent, int level) {
        double wanted = (permanent + settings.levelBonus(level)) * 2.0;
        return Math.max(MIN_HEALTH, Math.min(wanted, settings.maxHealth()));
    }

    // ---------------- Changes ----------------

    /** Меняет постоянные сердца (в пределах 0..max-hearts) и сразу применяет их. */
    public void changePermanent(Player player, int delta, boolean notify) {
        permanentHearts.compute(player.getUniqueId(), (id, current) -> {
            long base = current != null ? current : settings.defaultHearts();
            return (int) Math.max(0, Math.min(base + delta, settings.maxHearts()));
        });
        refresh(player, notify);
    }

    public void refresh(Player player, boolean notify) {
        refresh(player, player.getLevel(), notify);
    }

    /** level передаётся явно: в PlayerLevelChangeEvent надёжнее брать event.getNewLevel(). */
    public void refresh(Player player, int level, boolean notify) {
        AttributeInstance attribute = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (attribute == null) {
            return;
        }

        double target = effectiveMaxHealth(permanent(player.getUniqueId()), level);
        double current = attribute.getBaseValue();
        if (Math.abs(current - target) < 1.0E-6) {
            return;
        }

        attribute.setBaseValue(target);
        if (player.getHealth() > target) {
            player.setHealth(target);
        }
        if (notify) {
            feedback.notify(player, target > current ? FeedbackType.GAIN : FeedbackType.LOSE);
        }
    }

    /** Обновляет всех онлайн-игроков, возвращает их количество. */
    public int refreshAll(boolean notify) {
        int count = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            refresh(player, notify);
            count++;
        }
        return count;
    }
}
