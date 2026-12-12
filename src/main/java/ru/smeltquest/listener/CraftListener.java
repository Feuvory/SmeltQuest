package ru.smeltquest.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.inventory.Recipe;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.QuestType;

/**
 * CRAFT — отслеживание создания предметов в верстаке (и в инвентаре 2x2).
 */
public final class CraftListener implements Listener {

    private final SmeltQuestPlugin plugin;

    public CraftListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Recipe recipe = event.getRecipe();
        int crafted = recipe.getResult().getAmount();
        // Засчитываем ровно столько предметов, сколько создано одним кликом
        for (int i = 0; i < crafted; i++) {
            plugin.getProgressManager().handleAction(player, QuestType.CRAFT,
                    recipe.getResult().getType().name(), null);
        }
    }
}
