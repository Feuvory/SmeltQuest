package ru.smeltquest.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.smeltquest.SmeltQuestPlugin;

/**
 * Жизненный цикл данных игрока: асинхронная загрузка прогресса
 * ДО входа на сервер, сохранение и выгрузка при выходе.
 */
public final class PlayerConnectionListener implements Listener {

    private final SmeltQuestPlugin plugin;

    public PlayerConnectionListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        // Событие асинхронное — безопасно обращаться к БД, не нагружая главный поток.
        plugin.getProgressManager().loadPlayer(event.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getProgressManager().unloadPlayer(event.getPlayer().getUniqueId());
    }
}
