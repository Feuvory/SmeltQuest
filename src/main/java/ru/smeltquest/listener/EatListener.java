package ru.smeltquest.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.QuestType;

/**
 * EAT — отслеживание употребления еды и напитков.
 */
public final class EatListener implements Listener {

    private final SmeltQuestPlugin plugin;

    public EatListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        plugin.getProgressManager().handleAction(player, QuestType.EAT,
                event.getItem().getType().name(), null);
    }
}
