package ru.smeltquest.config;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.util.ColorUtil;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Доступ к сообщениям из config.yml с поддержкой HEX-цветов и префикса.
 */
public final class MessageManager {

    private final SmeltQuestPlugin plugin;
    private FileConfiguration config;
    private String prefix;

    public MessageManager(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        this.config = plugin.getConfig();
        this.prefix = ColorUtil.color(config.getString("messages.prefix", ""));
    }

    /**
     * Отправить сообщение с префиксом и подстановкой плейсхолдеров.
     *
     * @param placeholders пары вида (ключ, значение, ключ, значение...)
     */
    public void send(CommandSender sender, String key, String... placeholders) {
        String raw = config.getString("messages." + key, null);
        if (raw == null || raw.isEmpty()) {
            return;
        }
        String message = ColorUtil.color(raw);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            message = message.replace(placeholders[i], placeholders[i + 1]);
        }
        sender.sendMessage(prefix + message);
    }

    /** Отправить сообщение без префикса. */
    public void sendRaw(CommandSender sender, String key, String... placeholders) {
        String raw = config.getString("messages." + key, null);
        if (raw == null || raw.isEmpty()) {
            return;
        }
        String message = ColorUtil.color(raw);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            message = message.replace(placeholders[i], placeholders[i + 1]);
        }
        sender.sendMessage(message);
    }

    /** Просто получить строку сообщения (с цветами, без префикса). */
    public String get(String key) {
        return ColorUtil.color(config.getString("messages." + key, ""));
    }

    /** Список строк сообщения (например, header для /sq list). */
    public List<String> getList(String key) {
        return config.getStringList("messages." + key).stream()
                .map(ColorUtil::color)
                .collect(Collectors.toList());
    }
}
