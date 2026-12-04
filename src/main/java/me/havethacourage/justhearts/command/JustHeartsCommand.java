package me.havethacourage.justhearts.command;

import me.havethacourage.justhearts.config.Settings;
import me.havethacourage.justhearts.heart.HeartManager;
import me.havethacourage.justhearts.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Команда /justhearts и её автодополнение. */
public final class JustHeartsCommand implements TabExecutor {

    private record Sub(String permission, String usage, String description) {
    }

    private static final Map<String, Sub> SUBS = new LinkedHashMap<>();

    static {
        SUBS.put("add", new Sub("justhearts.add", "/justhearts add <player> <amount>", "Adds hearts to a player"));
        SUBS.put("remove", new Sub("justhearts.remove", "/justhearts remove <player> <amount>", "Removes hearts from a player"));
        SUBS.put("info", new Sub("justhearts.info", "/justhearts info <player>", "Shows player heart info"));
        SUBS.put("checkup", new Sub("justhearts.checkup", "/justhearts checkup", "Checks all online players hearts based on levels"));
        SUBS.put("reload", new Sub("justhearts.reload", "/justhearts reload", "Reloads the plugin config"));
    }

    private final Settings settings;
    private final HeartManager hearts;
    private final Runnable reloadAction;

    public JustHeartsCommand(Settings settings, HeartManager hearts, Runnable reloadAction) {
        this.settings = settings;
        this.hearts = hearts;
        this.reloadAction = reloadAction;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Sub sub = args.length > 0 ? SUBS.get(args[0].toLowerCase(Locale.ROOT)) : null;
        if (sub == null) {
            sendHelp(sender);
            return true;
        }
        if (!sender.hasPermission(sub.permission())) {
            reply(sender, "no-permission");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "add" -> changeHearts(sender, args, true);
            case "remove" -> changeHearts(sender, args, false);
            case "info" -> info(sender, args);
            case "checkup" -> checkup(sender);
            case "reload" -> {
                reloadAction.run();
                reply(sender, "reload-message");
            }
        }
        return true;
    }

    // ---------------- Subcommands ----------------

    private void changeHearts(CommandSender sender, String[] args, boolean add) {
        if (args.length < 3) {
            reply(sender, add ? "usage-add" : "usage-remove");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            reply(sender, "player-not-found");
            return;
        }
        int amount = parseAmount(args[2]);
        if (amount <= 0) {
            reply(sender, "invalid-amount");
            return;
        }

        hearts.changePermanent(target, add ? amount : -amount, true);
        reply(sender, add ? "add-heart-admin-message" : "remove-heart-admin-message",
                Map.of("player", target.getName(), "amount", String.valueOf(amount)));
    }

    private void info(CommandSender sender, String[] args) {
        if (args.length < 2) {
            reply(sender, "usage-info");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            reply(sender, "player-not-found");
            return;
        }

        sender.sendMessage(Text.parse(settings.message("info-header")));
        infoLine(sender, "info-player", target.getName());
        infoLine(sender, "info-permanent", String.valueOf(hearts.permanent(target.getUniqueId())));
        infoLine(sender, "info-level", String.valueOf(hearts.levelBonus(target)));
        infoLine(sender, "info-total", String.valueOf((int) hearts.effectiveMaxHealth(target)));
    }

    private void infoLine(CommandSender sender, String key, String value) {
        sender.sendMessage(Text.parse(settings.message(key)).appendSpace().append(Component.text(value)));
    }

    private void checkup(CommandSender sender) {
        int updated = hearts.refreshAll(false);
        reply(sender, "checkup", Map.of("count", String.valueOf(updated)));
    }

    private void sendHelp(CommandSender sender) {
        List<Sub> allowed = SUBS.values().stream().filter(sub -> sender.hasPermission(sub.permission())).toList();
        if (allowed.isEmpty()) {
            reply(sender, "no-permission");
            return;
        }
        sender.sendMessage(Component.space());
        sender.sendMessage(Text.parse(settings.message("help-header")));
        for (Sub sub : allowed) {
            sender.sendMessage(Component.text(sub.usage(), NamedTextColor.RED)
                    .append(Component.text(" » " + sub.description(), NamedTextColor.WHITE)));
        }
        sender.sendMessage(Component.space());
    }

    // ---------------- Helpers ----------------

    private void reply(CommandSender sender, String key) {
        reply(sender, key, Map.of());
    }

    private void reply(CommandSender sender, String key, Map<String, String> placeholders) {
        sender.sendMessage(Text.parse(settings.prefix() + settings.message(key), placeholders));
    }

    private static int parseAmount(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---------------- Tab completion ----------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            List<String> names = new ArrayList<>();
            SUBS.forEach((name, sub) -> {
                if (sender.hasPermission(sub.permission())) {
                    names.add(name);
                }
            });
            return filter(names, args[0]);
        }

        Sub sub = SUBS.get(args[0].toLowerCase(Locale.ROOT));
        if (sub == null || !sender.hasPermission(sub.permission())) {
            return List.of();
        }
        String name = args[0].toLowerCase(Locale.ROOT);
        boolean needsPlayer = name.equals("add") || name.equals("remove") || name.equals("info");

        if (args.length == 2 && needsPlayer) {
            List<String> players = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                players.add(player.getName());
            }
            return filter(players, args[1]);
        }
        if (args.length == 3 && (name.equals("add") || name.equals("remove"))) {
            return filter(List.of("1", "2", "5", "10"), args[2]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String partial) {
        String lower = partial.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
