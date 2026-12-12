package ru.smeltquest.command.sub;

import org.bukkit.command.CommandSender;
import ru.smeltquest.SmeltQuestPlugin;

/**
 * /sq create <id> — создать шаблон квеста и сразу загрузить его.
 */
public final class CreateSub implements SubCommand {

    private final SmeltQuestPlugin plugin;

    public CreateSub(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "create";
    }

    @Override
    public String getDescription() {
        return "Создать новый квест из шаблона";
    }

    @Override
    public String getUsage() {
        return "/sq create <id>";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "usage", "%usage%", getUsage());
            return;
        }
        String error = plugin.getQuestManager().createQuest(args[1]);
        if (error == null) {
            plugin.getMessageManager().send(sender, "quest-created", "%id%", args[1].toLowerCase());
        } else {
            plugin.getMessageManager().send(sender, "quest-create-error",
                    "%id%", args[1], "%error%", error);
        }
    }
}
