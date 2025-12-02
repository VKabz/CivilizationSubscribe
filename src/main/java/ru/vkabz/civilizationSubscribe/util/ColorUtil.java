package ru.vkabz.civilizationSubscribe.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ColorUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.legacyAmpersand();

    private static final Pattern HEX_PATTERN_AMPERSAND = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern HEX_PATTERN_HASH = Pattern.compile("#([A-Fa-f0-9]{6})");

    public static String applyPlaceholders(@NotNull String text, Map<String, String> placeholders) {
        if (placeholders == null || placeholders.isEmpty()) {
            return text;
        }

        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String key = "%" + entry.getKey() + "%";
            result = result.replace(key, entry.getValue());
        }
        return result;
    }

    @NotNull
    public static Component colorize(@NotNull String text) {
        text = convertHexToMiniMessage(text);
        text = convertLegacyToMiniMessage(text);
        return MINI_MESSAGE.deserialize(text).decoration(TextDecoration.ITALIC, false);
    }

    @NotNull
    public static String colorizeToString(@NotNull String text) {
        Component component = colorize(text);
        return LEGACY_SERIALIZER.serialize(component);
    }

    @NotNull
    private static String convertHexToMiniMessage(@NotNull String text) {
        Matcher matcher = HEX_PATTERN_AMPERSAND.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(result, "<#" + matcher.group(1) + ">");
        }
        matcher.appendTail(result);

        text = result.toString();
        matcher = HEX_PATTERN_HASH.matcher(text);
        result = new StringBuilder();
        while (matcher.find()) {
            String hexCode = matcher.group(1);
            if (!text.substring(Math.max(0, matcher.start() - 1), matcher.start()).equals("<")) {
                matcher.appendReplacement(result, "<#" + hexCode + ">");
            } else {
                matcher.appendReplacement(result, matcher.group(0));
            }
        }
        matcher.appendTail(result);

        return result.toString();
    }

    @NotNull
    private static String convertLegacyToMiniMessage(@NotNull String text) {
        text = text.replace("&0", "<black>");
        text = text.replace("&1", "<dark_blue>");
        text = text.replace("&2", "<dark_green>");
        text = text.replace("&3", "<dark_aqua>");
        text = text.replace("&4", "<dark_red>");
        text = text.replace("&5", "<dark_purple>");
        text = text.replace("&6", "<gold>");
        text = text.replace("&7", "<gray>");
        text = text.replace("&8", "<dark_gray>");
        text = text.replace("&9", "<blue>");
        text = text.replace("&a", "<green>");
        text = text.replace("&b", "<aqua>");
        text = text.replace("&c", "<red>");
        text = text.replace("&d", "<light_purple>");
        text = text.replace("&e", "<yellow>");
        text = text.replace("&f", "<white>");
        text = text.replace("&k", "<obfuscated>");
        text = text.replace("&l", "<bold>");
        text = text.replace("&m", "<strikethrough>");
        text = text.replace("&n", "<underlined>");
        text = text.replace("&o", "<italic>");
        text = text.replace("&r", "<reset>");

        return text;
    }
}
