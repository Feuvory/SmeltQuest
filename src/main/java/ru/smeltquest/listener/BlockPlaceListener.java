package ru.smeltquest.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import ru.smeltquest.SmeltQuestPlugin;

/**
 * Запоминает блоки, поставленные игроком, чтобы добыча таких блоков
 * не засчитывалась в квесты BREAK (анти-дюп прогресса).
 */
public final class BlockPlaceListener implements Listener {

    private final SmeltQuestPlugin plugin;

    public BlockPlaceListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        plugin.getAntiAbuseService().remember(event.getBlock().getLocation());
    }
}
