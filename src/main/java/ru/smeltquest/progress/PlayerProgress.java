package ru.smeltquest.progress;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Данные прогресса одного игрока по всем квестам.
 */
public final class PlayerProgress {

    /** Запись прогресса по одному квесту. */
    public static final class Entry {
        private QuestState state;
        private int progress;
        private long completedAt;

        public Entry(QuestState state, int progress, long completedAt) {
            this.state = state;
            this.progress = progress;
            this.completedAt = completedAt;
        }

        public static Entry active(int progress) {
            return new Entry(QuestState.ACTIVE, progress, 0L);
        }

        public static Entry completed(long completedAt) {
            return new Entry(QuestState.COMPLETED, 0, completedAt);
        }

        public QuestState getState() {
            return state;
        }

        public void setState(QuestState state) {
            this.state = state;
        }

        public int getProgress() {
            return progress;
        }

        public void setProgress(int progress) {
            this.progress = progress;
        }

        public long getCompletedAt() {
            return completedAt;
        }

        public void setCompletedAt(long completedAt) {
            this.completedAt = completedAt;
        }
    }

    private final UUID playerUuid;
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private volatile boolean dirty;

    public PlayerProgress(UUID playerUuid) {
        this.playerUuid = playerUuid;
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public Map<String, Entry> getEntries() {
        return entries;
    }

    public Entry getEntry(String questId) {
        return entries.get(questId);
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void clearDirty() {
        this.dirty = false;
    }
}
