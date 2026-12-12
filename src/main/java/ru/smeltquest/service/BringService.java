package ru.smeltquest.service;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.progress.PlayerProgress;
import ru.smeltquest.quest.Quest;

import java.util.HashMap;
import java.util.Map;

/**
 * Сервис сдачи ресурсов для квестов типа BRING.
 * Проверяет наличие нужного количества предметов (включая разброс
 * по слотам и неполные стаки), изымает их и завершает квест.
 */
public final class BringService {

    private final SmeltQuestPlugin plugin;

    public BringService(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Попытаться сдать ресурсы по квесту.
     *
     * @return результат операции
     */
    public BringResult give(Player player, Quest quest) {
        if (quest.getType() != ru.smeltquest.quest.QuestType.BRING) {
            return BringResult.WRONG_TYPE;
        }
        Material material = quest.getTargetMaterial();
        if (material == null) {
            return BringResult.WRONG_TYPE;
        }
        PlayerProgress progress = plugin.getProgressManager().getProgress(player.getUniqueId());
        if (progress == null) {
            return BringResult.NO_PROGRESS;
        }
        // Квест должен быть активен (в т.ч. после истечения кулдауна — ленивый сброс)
        var status = plugin.getProgressManager().getStatus(progress, quest);
        if (status != ru.smeltquest.progress.ProgressManager.Status.ACTIVE) {
            return BringResult.NOT_ACTIVE;
        }

        int required = quest.getAmount();
        int found = countItems(player, material);
        if (found < required) {
            return BringResult.NOT_ENOUGH;
        }

        removeItems(player, material, required);
        plugin.getProgressManager().completeBringQuest(player, quest);
        return BringResult.SUCCESS;
    }

    /** Посчитать количество предметов материала в инвентаре (основной + броня + второй руки не считаем). */
    private int countItems(Player player, Material material) {
        int total = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item != null && item.getType() == material) {
                total += item.getAmount();
            }
        }
        return total;
    }

    /** Изъять нужное количество предметов, проходя по всем слотам. */
    private void removeItems(Player player, Material material, int toRemove) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        Map<Integer, ItemStack> changes = new HashMap<>();
        int remaining = toRemove;
        for (int slot = 0; slot < contents.length && remaining > 0; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType() != material) {
                continue;
            }
            int take = Math.min(item.getAmount(), remaining);
            item.setAmount(item.getAmount() - take);
            remaining -= take;
            if (item.getAmount() <= 0) {
                changes.put(slot, null);
            } else {
                changes.put(slot, item);
            }
        }
        changes.forEach((slot, item) -> player.getInventory().setItem(slot, item));
    }

    /** Результат попытки сдачи ресурсов. */
    public enum BringResult {
        SUCCESS,
        NOT_ENOUGH,
        NOT_ACTIVE,
        WRONG_TYPE,
        NO_PROGRESS
    }
}
