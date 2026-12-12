package ru.smeltquest.command.sub;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.Quest;

import java.util.List;
import java.util.stream.Collectors;

/**
 * /sq start <игрок> <id_квеста> — принудительно активировать квест.
 * Используется при клике по FancyNpcs или из DeluxeMenus:
 * [console] sq start %player% my_quest
 */
public final class StartSub implements SubCommand {

    private final SmeltQuestPlugin plugin;

    public StartSub(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "start";
    }

    @Override
    public String getDescription() {
        return "Принудительно начать квест игроку (NPC/меню)";
    }

    @Override
    public String getUsage() {
        return "/sq start <игрок> <id_квеста>";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "usage", "%usage%", getUsage());
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.getMessageManager().send(sender, "player-not-found", "%player%", args[1]);
            return;
        }
        Quest quest = plugin.getQuestManager().getQuest(args[2]);
        if (quest == null) {
            plugin.getMessageManager().send(sender, "quest-not-found", "%id%", args[2]);
            return;
        }
        if (plugin.getProgressManager().startQuest(target, quest)) {
            plugin.getMessageManager().send(target, "quest-started", "%quest%", quest.getColoredName());
            if (sender != target) {
                plugin.getMessageManager().send(sender, "quest-started-other",
                        "%player%", target.getName(), "%quest%", quest.getColoredName());
            }
        } else {
            plugin.getMessageManager().send(sender, "quest-start-failed",
                    "%player%", target.getName(), "%quest%", quest.getColoredName());
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            return plugin.getQuestManager().getQuests().stream()
                    .map(Quest::getId)
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
