package me.havethacourage.justhearts.update;

import me.havethacourage.justhearts.util.Text;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Асинхронно сверяет версию плагина с version.txt на GitHub. */
public final class UpdateChecker {

    private static final URI VERSION_URL =
            URI.create("https://raw.githubusercontent.com/quickcontrol/JustHearts/refs/heads/main/version.txt");

    private final JavaPlugin plugin;

    public UpdateChecker(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void check() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::fetchAndCompare);
    }

    private void fetchAndCompare() {
        HttpRequest request = HttpRequest.newBuilder(VERSION_URL)
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                plugin.getLogger().warning("Can't check for updates (HTTP " + response.statusCode() + ").");
                return;
            }

            String latest = response.body().trim();
            String current = plugin.getPluginMeta().getVersion();
            if (current.equalsIgnoreCase(latest)) {
                plugin.getComponentLogger().info(Text.parse("<green>You are using the latest version."));
            } else {
                Map<String, String> placeholders = Map.of("latest", latest, "current", current);
                plugin.getComponentLogger().info(Text.parse(
                        "<yellow>A new update is available: <aqua>%latest%</aqua> (your version: %current%)", placeholders));
                plugin.getComponentLogger().info(Text.parse(
                        "<gray>→ Download the new one: https://github.com/quickcontrol/JustHearts/releases"));
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Can't check for updates.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
