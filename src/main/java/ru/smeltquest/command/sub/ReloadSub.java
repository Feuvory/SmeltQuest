package ru.smeltquest.command.sub;

import org.bukkit.command.CommandSender;
import ru.smeltquest.SmeltQuestPlugin;

/**
 * /sq reload — перезагрузка конфигурации, всех квестов и аддонов.
 */
public final class ReloadSub implements SubCommand {

    private final SmeltQuestPlugin plugin;

    public ReloadSub(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "reload";
    }

    @Override
    public String getDescription() {
        return "Перезагрузить конфигурацию, квесты и аддоны";
    }

    @Override
    public String getUsage() {
        return "/sq reload";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        plugin.reloadPlugin();
        plugin.getMessageManager().send(sender, "reloaded",
                "%count%", String.valueOf(plugin.getQuestManager().getQuests().size()));
    }
}
