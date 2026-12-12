package ru.smeltquest.storage;

import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.progress.PlayerProgress;
import ru.smeltquest.progress.QuestState;

import java.io.File;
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
 * Хранилище прогресса в локальном файле SQLite (по умолчанию).
 */
public final class SQLiteStorage implements StorageService {

    private final SmeltQuestPlugin plugin;
    private Connection connection;

    public SQLiteStorage(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void init() {
        try {
            File dbFile = new File(plugin.getDataFolder(), "progress.db");
            //noinspection ResultOfMethodCallIgnored
            plugin.getDataFolder().mkdirs();
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("PRAGMA journal_mode=WAL;");
                statement.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS smeltquest_progress ("
                                + "uuid TEXT NOT NULL, "
                                + "quest_id TEXT NOT NULL, "
                                + "state TEXT NOT NULL, "
                                + "progress INTEGER NOT NULL DEFAULT 0, "
                                + "completed_at BIGINT NOT NULL DEFAULT 0, "
                                + "PRIMARY KEY (uuid, quest_id))");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка инициализации SQLite: " + e.getMessage());
        }
    }

    @Override
    public Map<String, PlayerProgress.Entry> loadAll(UUID uuid) {
        Map<String, PlayerProgress.Entry> result = new HashMap<>();
        String sql = "SELECT quest_id, state, progress, completed_at FROM smeltquest_progress WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    QuestState state = QuestState.valueOf(rs.getString("state"));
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
        String sql = "INSERT OR REPLACE INTO smeltquest_progress "
                + "(uuid, quest_id, state, progress, completed_at) VALUES (?, ?, ?, ?, ?)";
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
            plugin.getLogger().warning("Ошибка закрытия SQLite: " + e.getMessage());
        }
    }
}
