package ru.smeltquest.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import ru.smeltquest.SmeltQuestPlugin;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Защита от накрутки прогресса:
 * помнит блоки, поставленные игроком (и недавно сломанные грядки),
 * чтобы действия с ними не засчитывались в квесты BREAK/PLANT.
 */
public final class AntiAbuseService {

    private final SmeltQuestPlugin plugin;
    /** packed block position -> время истечения ( millis ) */
    private final Map<Long, Long> remembered = new ConcurrentHashMap<>();

    public AntiAbuseService(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    /** Запомнить блок как «тронутый игроком». */
    public void remember(Location location) {
        remembered.put(pack(location), System.currentTimeMillis() + getTimeoutMillis());
    }

    /** Блок недавно поставлен/тронут игроком? */
    public boolean isRemembered(Location location) {
        Long expiresAt = remembered.get(pack(location));
        if (expiresAt == null) {
            return false;
        }
        if (expiresAt < System.currentTimeMillis()) {
            remembered.remove(pack(location));
            return false;
        }
        return true;
    }

    private long getTimeoutMillis() {
        return plugin.getConfigManager().getPlacedBlockTimeoutSeconds() * 1000L;
    }

    /** Периодическая очистка просроченных записей. */
    public void startCleanupTask() {
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            long now = System.currentTimeMillis();
            Iterator<Map.Entry<Long, Long>> iterator = remembered.entrySet().iterator();
            while (iterator.hasNext()) {
                if (iterator.next().getValue() < now) {
                    iterator.remove();
                }
            }
        }, 20L * 60, 20L * 60);
    }

    private long pack(Location location) {
        return ((long) location.getBlockX() & 0x3FFFFFF)
                | (((long) location.getBlockZ() & 0x3FFFFFF) << 26)
                | ((long) location.getBlockY() << 52);
    }
}
