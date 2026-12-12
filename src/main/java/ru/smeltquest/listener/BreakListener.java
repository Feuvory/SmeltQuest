package ru.smeltquest.listener;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.QuestType;

import java.util.EnumSet;
import java.util.Set;

/**
 * BREAK — отслеживание добычи блоков.
 * <p>
 * Защита от дюпа: блоки, поставленные игроком (AntiAbuseService),
 * не засчитываются. Сломанная грядка запоминается — мгновенная
 * пересадка на это место не засчитается в PLANT.
 */
public final class BreakListener implements Listener {

    /** Культуры: их слом не учитываем в BREAK, но помечаем для защиты PLANT. */
    private static final Set<Material> CROPS = EnumSet.of(
            Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS,
            Material.NETHER_WART, Material.MELON_STEM, Material.PUMPKIN_STEM,
            Material.MELON, Material.PUMPKIN, Material.SUGAR_CANE, Material.CACTUS,
            Material.COCOA, Material.SWEET_BERRY_BUSH, Material.BAMBOO,
            Material.TORCHFLOWER_CROP, Material.PITCHER_CROP);

    private final SmeltQuestPlugin plugin;

    public BreakListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();

        if (CROPS.contains(block.getType())) {
            // Запоминаем сломанную культуру: повторная посадка на это место
            // в ближайшие минуты не даст прогресс по PLANT.
            plugin.getAntiAbuseService().remember(block.getLocation());
            return;
        }
        plugin.getProgressManager().handleAction(player, QuestType.BREAK,
                block.getType().name(), block.getLocation());
    }
}
