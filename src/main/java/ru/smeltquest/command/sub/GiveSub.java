package ru.smeltquest.command.sub;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.progress.PlayerProgress;
import ru.smeltquest.quest.Quest;
import ru.smeltquest.service.BringService;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * /sq give <игрок> <id> — сервисная команда сдачи ресурсов для квестов BRING.
 * Также поддерживается /sq give true от имени игрока (активный BRING-квест).
 * <p>
 * Предназначена для вызова из DeluxeMenus: [console] sq give %player% my_quest
 * или напрямую игроком из меню (право smeltquest.give).
 */
public final class GiveSub implements SubCommand {

    private final SmeltQuestPlugin plugin;

    public GiveSub(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "give";
    }

    @Override
    public String getDescription() {
        return "Сдать ресурсы по квесту BRING (для DeluxeMenus)";
    }

    @Override
    public String getUsage() {
        return "/sq give <игрок|true> <id_квеста>";
    }

    @Override
    public String getPermission() {
        return "smeltquest.give";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "usage", "%usage%", getUsage());
            return;
        }

        Player target;
        String questId;

        if (args[1].equalsIgnoreCase("true")) {
            // От имени игрока: /sq give true <id> или /sq give true (активный BRING-квест)
            if (!(sender instanceof Player player)) {
                plugin.getMessageManager().send(sender, "players-only");
                return;
            }
            target = player;
            if (args.length < 3) {
                PlayerProgress progress = plugin.getProgressManager().getProgress(target.getUniqueId());
                Quest active = progress == null ? null
                        : plugin.getProgressManager().getActiveBringQuest(progress);
                if (active == null) {
                    plugin.getMessageManager().send(sender, "give-no-active-bring");
                    return;
                }
                processGive(target, active);
                return;
            }
            questId = args[2];
        } else {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.getMessageManager().send(sender, "player-not-found", "%player%", args[1]);
                return;
            }
            if (args.length < 3) {
                plugin.getMessageManager().send(sender, "usage", "%usage%", getUsage());
                return;
            }
            questId = args[2];
        }

        Quest quest = plugin.getQuestManager().getQuest(questId);
        if (quest == null) {
            plugin.getMessageManager().send(sender, "quest-not-found", "%id%", questId);
            return;
        }
        processGive(target, quest);
    }

    private void processGive(Player target, Quest quest) {
        BringService.BringResult result = plugin.getBringService().give(target, quest);
        switch (result) {
            case SUCCESS -> {
                // Сообщение об успехе отправляется в completeQuest
            }
            case NOT_ENOUGH -> plugin.getMessageManager().send(target, "give-fail",
                    "%quest%", quest.getColoredName(),
                    "%material%", quest.getTarget(),
                    "%amount%", String.valueOf(quest.getAmount()));
            case NOT_ACTIVE -> plugin.getMessageManager().send(target, "give-not-active",
                    "%quest%", quest.getColoredName());
            case WRONG_TYPE -> plugin.getMessageManager().send(target, "give-wrong-type",
                    "%quest%", quest.getColoredName());
            case NO_PROGRESS -> plugin.getMessageManager().send(target, "data-loading");
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> result = new ArrayList<>();
            result.add("true");
            for (Player player : Bukkit.getOnlinePlayers()) {
                result.add(player.getName());
            }
            return result;
        }
        if (args.length == 2) {
            return plugin.getQuestManager().getQuests().stream()
                    .filter(q -> q.getType() == ru.smeltquest.quest.QuestType.BRING)
                    .map(Quest::getId)
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
