package ru.smeltquest.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.QuestType;

/**
 * KILL — отслеживание убийств мобов и игроков.
 * В качестве target указывается имя EntityType (ZOMBIE, SKELETON, PLAYER и т.д.).
 */
public final class KillListener implements Listener {

    private final SmeltQuestPlugin plugin;

    public KillListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) {
            return; // смерть не от игрока
        }
        plugin.getProgressManager().handleAction(killer, QuestType.KILL,
                event.getEntity().getType().name(), null);
    }
}
