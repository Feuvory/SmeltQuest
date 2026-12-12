package ru.smeltquest.editor;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.smeltquest.SmeltQuestPlugin;

/**
 * Слушатель событий GUI-редактора: клики, закрытие инвентаря, ввод в чат.
 */
public final class EditorListener implements Listener {

    private final SmeltQuestPlugin plugin;

    public EditorListener(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof EditorHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        // Клики только по верхнему инвентарю
        if (event.getClickedInventory() == null
                || event.getClickedInventory().getHolder() != holder) {
            return;
        }
        if (holder.getMode() == EditorHolder.Mode.QUEST_LIST) {
            plugin.getEditorManager().handleListClick(player, event.getSlot());
        } else {
            plugin.getEditorManager().handleClick(player, event.getSlot(), event.getClick());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof EditorHolder)) {
            return;
        }
        if (event.getPlayer() instanceof Player player) {
            plugin.getEditorManager().handleClose(player);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (plugin.getEditorManager().handleChat(player, plain)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getEditorManager().handleClose(event.getPlayer());
    }
}
