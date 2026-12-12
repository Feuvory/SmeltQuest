package ru.smeltquest.command.sub;

import org.bukkit.command.CommandSender;
import ru.smeltquest.SmeltQuestPlugin;

import java.util.List;
import java.util.stream.Collectors;

/**
 * /sq remove <id> — удалить квест и его файл.
 */
public final class RemoveSub implements SubCommand {

    private final SmeltQuestPlugin plugin;

    public RemoveSub(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "remove";
    }

    @Override
    public String getDescription() {
        return "Удалить квест (файл удаляется безвозвратно)";
    }

    @Override
    public String getUsage() {
        return "/sq remove <id>";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "usage", "%usage%", getUsage());
            return;
        }
        if (plugin.getQuestManager().removeQuest(args[1])) {
            plugin.getMessageManager().send(sender, "quest-removed", "%id%", args[1].toLowerCase());
        } else {
            plugin.getMessageManager().send(sender, "quest-not-found", "%id%", args[1]);
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return plugin.getQuestManager().getQuests().stream()
                .map(ru.smeltquest.quest.Quest::getId)
                .collect(Collectors.toList());
    }
}
