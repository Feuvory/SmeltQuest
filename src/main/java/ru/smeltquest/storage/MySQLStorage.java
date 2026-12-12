package ru.smeltquest.storage;

import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.progress.PlayerProgress;
import ru.smeltquest.progress.QuestState;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Хранилище прогресса в MySQL (выбирается через storage.type: mysql).
 */
public final class MySQLStorage implements StorageService {

    private final SmeltQuestPlugin plugin;
    private final String table;
    private Connection connection;

    public MySQLStorage(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
        this.table = plugin.getConfigManager().getMysqlTablePrefix() + "progress";
    }

    @Override
    public void init() {
        reconnect();
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS " + table + " ("
                            + "uuid VARCHAR(36) NOT NULL, "
                            + "quest_id VARCHAR(64) NOT NULL, "
                            + "state VARCHAR(16) NOT NULL, "
                            + "progress INT NOT NULL DEFAULT 0, "
                            + "completed_at BIGINT NOT NULL DEFAULT 0, "
                            + "PRIMARY KEY (uuid, quest_id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка инициализации MySQL: " + e.getMessage());
        }
    }

    private void reconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                return;
            }
        } catch (SQLException ignored) {
        }
        var cfg = plugin.getConfigManager();
        String url = "jdbc:mysql://" + cfg.getMysqlHost() + ":" + cfg.getMysqlPort()
                + "/" + cfg.getMysqlDatabase()
                + "?useSSL=false&autoReconnect=true&characterEncoding=utf8mb4&useUnicode=true";
        try {
            connection = DriverManager.getConnection(url, cfg.getMysqlUser(), cfg.getMysqlPassword());
        } catch (SQLException e) {
            plugin.getLogger().severe("Не удалось подключиться к MySQL: " + e.getMessage());
        }
    }

    @Override
    public Map<String, PlayerProgress.Entry> loadAll(UUID uuid) {
        reconnect();
        Map<String, PlayerProgress.Entry> result = new HashMap<>();
        String sql = "SELECT quest_id, state, progress, completed_at FROM " + table + " WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    QuestState state;
                    try {
                        state = QuestState.valueOf(rs.getString("state"));
                    } catch (IllegalArgumentException ex) {
                        state = QuestState.ACTIVE;
                    }
                    PlayerProgress.Entry entry = new PlayerProgress.Entry(
                            state, rs.getInt("progress"), rs.getLong("completed_at"));
                    result.put(rs.getString("quest_id"), entry);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка чтения прогресса " + uuid + ": " + e.getMessage());
        }
        return result;
    }

    @Override
    public void saveAll(UUID uuid, Map<String, PlayerProgress.Entry> entries) {
        if (entries.isEmpty()) {
            return;
        }
        reconnect();
        String sql = "INSERT INTO " + table
                + " (uuid, quest_id, state, progress, completed_at) VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE state = VALUES(state), progress = VALUES(progress), "
                + "completed_at = VALUES(completed_at)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (Map.Entry<String, PlayerProgress.Entry> e : entries.entrySet()) {
                ps.setString(1, uuid.toString());
                ps.setString(2, e.getKey());
                ps.setString(3, e.getValue().getState().name());
                ps.setInt(4, e.getValue().getProgress());
                ps.setLong(5, e.getValue().getCompletedAt());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка сохранения прогресса " + uuid + ": " + e.getMessage());
        }
    }

    @Override
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка закрытия MySQL: " + e.getMessage());
        }
    }
}
