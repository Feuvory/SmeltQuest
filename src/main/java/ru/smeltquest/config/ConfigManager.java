package ru.smeltquest.config;

import org.bukkit.configuration.file.FileConfiguration;
import ru.smeltquest.SmeltQuestPlugin;

/**
 * Типобезопасный доступ к config.yml.
 */
public final class ConfigManager {

    private final SmeltQuestPlugin plugin;
    private FileConfiguration config;

    public ConfigManager(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
    }

    public void reload() {
        this.config = plugin.getConfig();
    }

    public String getStorageType() {
        return config.getString("storage.type", "sqlite");
    }

    public String getMysqlHost() {
        return config.getString("storage.mysql.host", "localhost");
    }

    public int getMysqlPort() {
        return config.getInt("storage.mysql.port", 3306);
    }

    public String getMysqlDatabase() {
        return config.getString("storage.mysql.database", "smeltquest");
    }

    public String getMysqlUser() {
        return config.getString("storage.mysql.user", "root");
    }

    public String getMysqlPassword() {
        return config.getString("storage.mysql.password", "");
    }

    public String getMysqlTablePrefix() {
        return config.getString("storage.mysql.table-prefix", "smeltquest_");
    }

    /** Интервал автосохранения «грязных» данных игроков, секунды. */
    public int getAutoSaveIntervalSeconds() {
        return Math.max(5, config.getInt("settings.auto-save-interval-seconds", 60));
    }

    /** Через сколько секунд «поставленный игроком блок» перестаёт учитываться анти-абузом. */
    public int getPlacedBlockTimeoutSeconds() {
        return Math.max(10, config.getInt("settings.placed-block-timeout-seconds", 300));
    }

    /** Интервал проверки истёкших кулдаунов, секунды. */
    public int getCooldownCheckIntervalSeconds() {
        return Math.max(10, config.getInt("settings.cooldown-check-interval-seconds", 30));
    }
}
