package ru.smeltquest.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.progress.PlayerProgress;
import ru.smeltquest.progress.ProgressManager;
import ru.smeltquest.quest.Quest;

/**
 * PlaceholderAPI-расширение SmeltQuest.
 * <p>
 * Плейсхолдеры:
 * <ul>
 *   <li>%smeltquest_progress_<id>% — текущий прогресс</li>
 *   <li>%smeltquest_required_<id>% — необходимое количество</li>
 *   <li>%smeltquest_percent_<id>% — процент выполнения</li>
 *   <li>%smeltquest_status_<id>% — статус квеста</li>
 *   <li>%smeltquest_tool_<id>% — требуемый предмет в руке (или «любой»)</li>
 *   <li>%smeltquest_active_name% — название активного квеста</li>
 *   <li>%smeltquest_active_progress% — прогресс активного квеста "x/y"</li>
 * </ul>
 */
public final class SmeltQuestExpansion extends PlaceholderExpansion {

    private final SmeltQuestPlugin plugin;

    public SmeltQuestExpansion(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "smeltquest";
    }

    @Override
    public @NotNull String getAuthor() {
        return "SmeltQuest Team";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null || params.isEmpty()) {
            return "";
        }
        String lower = params.toLowerCase();

        if (lower.equals("active_name")) {
            return activeName(player);
        }
        if (lower.equals("active_progress")) {
            return activeProgress(player);
        }

        for (String prefix : new String[]{"progress_", "required_", "percent_", "status_", "tool_"}) {
            if (lower.startsWith(prefix)) {
                String id = lower.substring(prefix.length());
                Quest quest = plugin.getQuestManager().getQuest(id);
                if (quest == null) {
                    return "";
                }
                return switch (prefix) {
                    case "progress_" -> String.valueOf(progressValue(player, quest));
                    case "required_" -> String.valueOf(quest.getAmount());
                    case "percent_" -> String.valueOf(percent(player, quest));
                    case "status_" -> statusText(player, quest);
                    case "tool_" -> quest.hasTool() ? quest.getTool()
                            : plugin.getMessageManager().get("tool-any");
                    default -> "";
                };
            }
        }
        return "";
    }

    private PlayerProgress progress(OfflinePlayer player) {
        return plugin.getProgressManager().getProgress(player.getUniqueId());
    }

    private int progressValue(OfflinePlayer player, Quest quest) {
        PlayerProgress progress = progress(player);
        return progress == null ? 0
                : plugin.getProgressManager().getProgressValue(progress, quest);
    }

    private int percent(OfflinePlayer player, Quest quest) {
        if (quest.getAmount() <= 0) {
            return 100;
        }
        return Math.min(100, progressValue(player, quest) * 100 / quest.getAmount());
    }

    private String statusText(OfflinePlayer player, Quest quest) {
        PlayerProgress progress = progress(player);
        if (progress == null) {
            return plugin.getMessageManager().get("status.locked");
        }
        ProgressManager.Status status = plugin.getProgressManager().getStatus(progress, quest);
        return switch (status) {
            case LOCKED -> plugin.getMessageManager().get("status.locked");
            case AVAILABLE -> plugin.getMessageManager().get("status.available");
            case ACTIVE -> plugin.getMessageManager().get("status.active");
            case COOLDOWN -> plugin.getMessageManager().get("status.cooldown");
            case COMPLETED -> plugin.getMessageManager().get("status.completed");
        };
    }

    private String activeName(OfflinePlayer player) {
        PlayerProgress progress = progress(player);
        if (progress == null) {
            return plugin.getMessageManager().get("active-none");
        }
        Quest active = plugin.getProgressManager().getActiveQuest(progress);
        return active == null ? plugin.getMessageManager().get("active-none")
                : active.getColoredName();
    }

    private String activeProgress(OfflinePlayer player) {
        PlayerProgress progress = progress(player);
        if (progress == null) {
            return "-";
        }
        Quest active = plugin.getProgressManager().getActiveQuest(progress);
        if (active == null) {
            return "-";
        }
        return plugin.getProgressManager().getProgressValue(progress, active)
                + "/" + active.getAmount();
    }
}
