package ru.smeltquest.listener;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.QuestType;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * PLANT — отслеживание посадки культур.
 * <p>
 * Защита от абуза: засчитывается только посадка на валидную почву
 * (например, пшеница только на farmland), а блок, недавно сломанный
 * игроком, не засчитывается (анти-пересадка из AntiAbuseService).
 */
public final class PlantListener implements Listener {

    /** Валидная почва под культурой. */
    private static final Map<Material, Set<Material>> VALID_SOIL = new EnumMap<>(Material.class);

    static {
        Set<Material> farmland = EnumSet.of(Material.FARMLAND);
        VALID_SOIL.put(Material.WHEAT, farmland);
        VALID_SOIL.put(Material.CARROTS, farmland);
        VALID_SOIL.put(Material.POTATOES, farmland);
        VALID_SOIL.put(Material.BEETROOTS, farmland);
        VALID_SOIL.put(Material.MELON_STEM, farmland);
        VALID_SOIL.put(Material.PUMPKIN_STEM, farmland);
        VALID_SOIL.put(Material.TORCHFLOWER_CROP, farmland);
        VALID_SOIL.put(Material.PITCHER_CROP, farmland);
        VALID_SOIL.put(Material.NETHER_WART, EnumSet.of(Material.SOUL_SAND, Material.SOUL_SOIL));
        VALID_SOIL.put(Material.SUGAR_CANE, EnumSet.of(
                Material.GRASS_BLOCK, Material.DIRT, Material.SAND, Material.PODZOL,
                Material.ROOTED_DIRT, Material.MUD, Material.MOSS_BLOCK));
        VALID_SOIL.put(Material.CACTUS, EnumSet.of(Material.SAND, Material.RED_SAND));
        VALID_SOIL.put(Material.COCOA, EnumSet.of(
                Material.JUNGLE_LOG, Material.JUNGLE_WOOD, Material.STRIPPED_JUNGLE_LOG));
        VALID_SOIL.put(Material.SWEET_BERRY_BUSH, EnumSet.of(
                Material.GRASS_BLOCK, Material.DIRT, Material.PODZOL, Material.COARSE_DIRT, Material.FARMLAND));
        VALID_SOIL.put(Material.BAMBOO, EnumSet.of(
                Material.GRASS_BLOCK, Material.DIRT, Material.SAND, Material.PODZOL,
                Material.ROOTED_DIRT, Material.MOSS_BLOCK));
        VALID_SOIL.put(Material.KELP, EnumSet.of(
                Material.SAND, Material.DIRT, Material.GRAVEL, Material.CLAY));
        VALID_SOIL.put(Material.SEAGRASS, EnumSet.of(
                Material.SAND, Material.DIRT, Material.GRAVEL, Material.CLAY));
    }

    private final SmeltQuestPlugin plugin;

    public PlantListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlant(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        Set<Material> soil = VALID_SOIL.get(block.getType());
        if (soil == null) {
            return; // не культура — не наша забота
        }
        Block below = block.getRelative(org.bukkit.block.BlockFace.DOWN);
        if (!soil.contains(below.getType())) {
            return; // посажено не на ту почву — абуз, не засчитываем
        }
        plugin.getProgressManager().handleAction(player, QuestType.PLANT,
                block.getType().name(), block.getLocation());
    }
}
