package ru.smeltquest.command.sub;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.smeltquest.SmeltQuestPlugin;

/**
 * /sq editor — открыть визуальный редактор квестов в игре.
 */
public final class EditorSub implements SubCommand {

    private final SmeltQuestPlugin plugin;

    public EditorSub(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "editor";
    }

    @Override
    public String getDescription() {
        return "Открыть GUI-редактор квестов";
    }

    @Override
    public String getUsage() {
        return "/sq editor";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getMessageManager().send(sender, "players-only");
            return;
        }
        plugin.getEditorManager().openQuestList(player);
    }
}
