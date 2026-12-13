package ru.smeltquest.progress;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.Quest;
import ru.smeltquest.quest.QuestManager;
import ru.smeltquest.quest.QuestType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Менеджер прогресса игроков.
 * <p>
 * Кэширует данные в памяти, все обращения к БД выполняет асинхронно:
 * загрузка — на AsyncPlayerPreLoginEvent, сохранение — по таймеру только
 * для «грязных» записей и при выходе игрока/выключении сервера.
 */
public final class ProgressManager {

    /** Отображаемый статус квеста для игрока. */
    public enum Status {
        LOCKED, AVAILABLE, ACTIVE, COOLDOWN, COMPLETED
    }

    private final SmeltQuestPlugin plugin;
    private final Map<UUID, PlayerProgress> cache = new ConcurrentHashMap<>();
    private volatile boolean saveRunning;

    public ProgressManager(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    /** Загрузить данные игрока. ТОЛЬКО из асинхронного контекста! */
    public void loadPlayer(UUID uuid) {
        PlayerProgress progress = new PlayerProgress(uuid);
        progress.getEntries().putAll(plugin.getStorageService().loadAll(uuid));
        cache.put(uuid, progress);
    }

    /** Сохранить и выгрузить данные игрока. */
    public void unloadPlayer(UUID uuid) {
        PlayerProgress progress = cache.remove(uuid);
        if (progress != null) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () ->
                    plugin.getStorageService().saveAll(uuid, progress.getEntries()));
        }
    }

    public PlayerProgress getProgress(UUID uuid) {
        return cache.get(uuid);
    }

    /** Принудительно начать квест игроку (обходит цепочку). */
    public boolean startQuest(Player player, Quest quest) {
        PlayerProgress progress = cache.get(player.getUniqueId());
        if (progress == null) {
            return false;
        }
        PlayerProgress.Entry entry = progress.getEntry(quest.getId());
        if (entry != null && entry.getState() == QuestState.COMPLETED) {
            if (isCooldownElapsed(quest, entry)) {
                entry.setState(QuestState.ACTIVE);
                entry.setProgress(0);
                entry.setCompletedAt(0);
            } else {
                return false;
            }
        } else if (entry == null) {
            progress.getEntries().put(quest.getId(), PlayerProgress.Entry.active(0));
        }
        progress.markDirty();
        return true;
    }

    /**
     * Центральная точка обработки игровых действий (посадка, ловля, добыча и т.д.).
     *
     * @param player   игрок
     * @param type     тип действия
     * @param target   материал предмета/блока или имя EntityType
     * @param location блок, с которым взаимодействовали (для анти-абуза), может быть null
     */
    public void handleAction(Player player, QuestType type, String target, Location location) {
        PlayerProgress progress = cache.get(player.getUniqueId());
        if (progress == null) {
            return;
        }
        QuestManager questManager = plugin.getQuestManager();
        for (Quest quest : questManager.getQuests()) {
            if (quest.getType() != type || !quest.getTarget().equalsIgnoreCase(target)) {
                continue;
            }
            // Доп. условия квеста (предмет в руке, мир, биом, условия модулей-аддонов): не выполнены — прогресса нет
            if (!plugin.getConditionRegistry().testAll(player, quest, type, target, location)) {
                continue;
            }
            PlayerProgress.Entry entry = progress.getEntry(quest.getId());

            if (entry != null && entry.getState() == QuestState.COMPLETED) {
                if (isCooldownElapsed(quest, entry)) {
                    // Кулдаун истёк — квест снова доступен
                    entry.setState(QuestState.ACTIVE);
                    entry.setProgress(0);
                    entry.setCompletedAt(0);
                } else {
                    continue;
                }
            }
            if (entry == null) {
                if (!quest.isAutoStart() || isChainLocked(progress, quest)) {
                    continue;
                }
                entry = PlayerProgress.Entry.active(0);
                progress.getEntries().put(quest.getId(), entry);
            }
            if (location != null && plugin.getAntiAbuseService().isRemembered(location)) {
                continue;
            }
            entry.setProgress(entry.getProgress() + 1);
            progress.markDirty();
            if (entry.getProgress() >= quest.getAmount()) {
                completeQuest(player, quest, entry);
            }
        }
    }

    /** Завершить квест: выдать награды и перевести запись в COMPLETED. */
    public void completeQuest(Player player, Quest quest, PlayerProgress.Entry entry) {
        entry.setState(QuestState.COMPLETED);
        entry.setProgress(quest.getAmount());
        entry.setCompletedAt(System.currentTimeMillis());
        PlayerProgress progress = cache.get(player.getUniqueId());
        if (progress != null) {
            progress.markDirty();
        }
        plugin.getMessageManager().send(player, "quest-completed",
                "%quest%", quest.getColoredName());
        plugin.getRewardService().grantRewards(player, quest);
        plugin.getModuleManager().fireQuestComplete(player, quest);
    }

    /**
     * Сдать квест типа BRING: изъять предметы и завершить квест.
     * Вызывается синхронно из BringService (команда /sq give).
     */
    public void completeBringQuest(Player player, Quest quest) {
        PlayerProgress progress = cache.get(player.getUniqueId());
        if (progress == null) {
            return;
        }
        PlayerProgress.Entry entry = progress.getEntry(quest.getId());
        if (entry == null) {
            entry = PlayerProgress.Entry.active(0);
            progress.getEntries().put(quest.getId(), entry);
        }
        entry.setProgress(quest.getAmount());
        completeQuest(player, quest, entry);
    }

    public boolean isCooldownElapsed(Quest quest, PlayerProgress.Entry entry) {
        if (quest.getCooldownSeconds() <= 0) {
            return false; // одноразовый квест не повторяется
        }
        long elapsed = System.currentTimeMillis() - entry.getCompletedAt();
        return elapsed >= quest.getCooldownSeconds() * 1000L;
    }

    /** Заблокирован ли квест цепочкой для игрока. */
    public boolean isChainLocked(PlayerProgress progress, Quest quest) {
        if (!quest.hasChain()) {
            return false;
        }
        PlayerProgress.Entry previous = progress.getEntry(quest.getChainAfter());
        return previous == null || previous.getState() != QuestState.COMPLETED;
    }

    /** Вычислить отображаемый статус квеста (лениво сбрасывает истёкший кулдаун). */
    public Status getStatus(PlayerProgress progress, Quest quest) {
        PlayerProgress.Entry entry = progress.getEntry(quest.getId());
        if (entry == null) {
            return isChainLocked(progress, quest) ? Status.LOCKED : Status.AVAILABLE;
        }
        if (entry.getState() == QuestState.ACTIVE) {
            return Status.ACTIVE;
        }
        if (isCooldownElapsed(quest, entry)) {
            // ленивый сброс для повторного прохождения
            entry.setState(QuestState.ACTIVE);
            entry.setProgress(0);
            entry.setCompletedAt(0);
            progress.markDirty();
            return Status.AVAILABLE;
        }
        return quest.getCooldownSeconds() > 0 ? Status.COOLDOWN : Status.COMPLETED;
    }

    public int getProgressValue(PlayerProgress progress, Quest quest) {
        PlayerProgress.Entry entry = progress.getEntry(quest.getId());
        return entry == null ? 0 : Math.min(entry.getProgress(), quest.getAmount());
    }

    /** Первый активный квест игрока (для плейсхолдеров active_*). */
    public Quest getActiveQuest(PlayerProgress progress) {
        for (Quest quest : plugin.getQuestManager().getQuests()) {
            PlayerProgress.Entry entry = progress.getEntry(quest.getId());
            if (entry != null && entry.getState() == QuestState.ACTIVE) {
                return quest;
            }
        }
        return null;
    }

    /** Первый активный квест типа BRING (для /sq give true). */
    public Quest getActiveBringQuest(PlayerProgress progress) {
        for (Quest quest : plugin.getQuestManager().getQuests()) {
            if (quest.getType() != QuestType.BRING) {
                continue;
            }
            PlayerProgress.Entry entry = progress.getEntry(quest.getId());
            if (entry != null && entry.getState() == QuestState.ACTIVE) {
                return quest;
            }
        }
        return null;
    }

    /** Запуск таймеров: автосохранение грязных записей + сброс истёкших кулдаунов. */
    public void startTasks() {
        long saveInterval = plugin.getConfigManager().getAutoSaveIntervalSeconds() * 20L;
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::saveDirty, saveInterval, saveInterval);

        long cooldownInterval = plugin.getConfigManager().getCooldownCheckIntervalSeconds() * 20L;
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::resetExpiredCooldowns, cooldownInterval, cooldownInterval);
    }

    private void saveDirty() {
        if (saveRunning) {
            return;
        }
        saveRunning = true;
        try {
            for (PlayerProgress progress : cache.values()) {
                if (progress.isDirty()) {
                    plugin.getStorageService().saveAll(progress.getPlayerUuid(), progress.getEntries());
                    progress.clearDirty();
                }
            }
        } finally {
            saveRunning = false;
        }
    }

    /** Пройти по кэшу и сбросить записи с истёкшим кулдауном. */
    private void resetExpiredCooldowns() {
        for (PlayerProgress progress : cache.values()) {
            boolean changed = false;
            for (Map.Entry<String, PlayerProgress.Entry> e : progress.getEntries().entrySet()) {
                Quest quest = plugin.getQuestManager().getQuest(e.getKey());
                if (quest == null) {
                    continue;
                }
                PlayerProgress.Entry entry = e.getValue();
                if (entry.getState() == QuestState.COMPLETED && isCooldownElapsed(quest, entry)) {
                    entry.setState(QuestState.ACTIVE);
                    entry.setProgress(0);
                    entry.setCompletedAt(0);
                    changed = true;
                }
            }
            if (changed) {
                progress.markDirty();
            }
        }
    }

    /** Сохранить всех игроков синхронно (при выключении сервера). */
    public void saveAllSync() {
        for (PlayerProgress progress : cache.values()) {
            plugin.getStorageService().saveAll(progress.getPlayerUuid(), progress.getEntries());
            progress.clearDirty();
        }
    }
}
