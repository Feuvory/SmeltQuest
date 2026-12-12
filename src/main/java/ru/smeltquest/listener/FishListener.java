package ru.smeltquest.listener;

import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.QuestType;

/**
 * FISH — отслеживание вылова предметов удочкой.
 */
public final class FishListener implements Listener {

    private final SmeltQuestPlugin plugin;

    public FishListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) {
            return;
        }
        if (!(event.getCaught() instanceof Item caughtItem)) {
            return;
        }
        Player player = event.getPlayer();
        plugin.getProgressManager().handleAction(player, QuestType.FISH,
                caughtItem.getItemStack().getType().name(), null);
    }
}
