package me.havethacourage.justhearts.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Превращает строки из конфига в Adventure-компоненты.
 * Понимает MiniMessage (градиенты, hex) и старые коды вида &a / &#ff8800,
 * а также плейсхолдеры вида %player%.
 */
public final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final Pattern LEGACY = Pattern.compile("&(#[0-9a-fA-F]{6}|[0-9a-fA-Fk-oK-OrR])");

    private static final Map<Character, String> LEGACY_TAGS = Map.ofEntries(
            Map.entry('0', "black"), Map.entry('1', "dark_blue"),
            Map.entry('2', "dark_green"), Map.entry('3', "dark_aqua"),
            Map.entry('4', "dark_red"), Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"), Map.entry('7', "gray"),
            Map.entry('8', "dark_gray"), Map.entry('9', "blue"),
            Map.entry('a', "green"), Map.entry('b', "aqua"),
            Map.entry('c', "red"), Map.entry('d', "light_purple"),
            Map.entry('e', "yellow"), Map.entry('f', "white"),
            Map.entry('k', "obfuscated"), Map.entry('l', "bold"),
            Map.entry('m', "strikethrough"), Map.entry('n', "underlined"),
            Map.entry('o', "italic"), Map.entry('r', "reset")
    );

    private Text() {
    }

    public static Component parse(String template) {
        return parse(template, Map.of());
    }

    public static Component parse(String template, Map<String, String> placeholders) {
        if (template == null || template.isEmpty()) {
            return Component.empty();
        }
        String text = convertLegacy(template);
        TagResolver.Builder resolvers = TagResolver.builder();
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            text = text.replace("%" + entry.getKey() + "%", "<" + entry.getKey() + ">");
            resolvers.resolver(Placeholder.unparsed(entry.getKey(), entry.getValue()));
        }
        return MINI.deserialize(text, resolvers.build());
    }

    private static String convertLegacy(String input) {
        Matcher matcher = LEGACY.matcher(input);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String code = matcher.group(1).toLowerCase();
            String tag = code.startsWith("#") ? code : LEGACY_TAGS.get(code.charAt(0));
            matcher.appendReplacement(result, Matcher.quoteReplacement("<" + tag + ">"));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
