package ru.smeltquest.util;

import net.md_5.bungee.api.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Утилита цветов: поддерживает HEX-формат &#RRGGBB и стандартные коды &a, &l и т.д.
 */
public final class ColorUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private ColorUtil() {
    }

    /**
     * Перевести строку с цветовыми кодами в цветной текст.
     * Порядок: сначала HEX (&#RRGGBB), затем legacy-коды &.
     */
    public static String color(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        Matcher matcher = HEX_PATTERN.matcher(input);
        StringBuilder buffer = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(buffer,
                    ChatColor.of("#" + matcher.group(1)).toString());
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    /** Убрать все цветовые коды из строки. */
    public static String strip(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String noHex = HEX_PATTERN.matcher(input).replaceAll("");
        return ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', noHex));
    }
}
