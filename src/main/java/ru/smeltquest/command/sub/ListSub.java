package ru.smeltquest.command.sub;

import org.bukkit.command.CommandSender;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.Quest;

import java.util.stream.Collectors;

/**
 * /sq list — список всех загруженных квестов.
 */
public final class ListSub implements SubCommand {

    private final SmeltQuestPlugin plugin;

    public ListSub(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "list";
    }

    @Override
    public String getDescription() {
        return "Список всех загруженных квестов";
    }

    @Override
    public String getUsage() {
        return "/sq list";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        plugin.getMessageManager().sendRaw(sender, "list.header",
                "%count%", String.valueOf(plugin.getQuestManager().getQuests().size()));
        for (Quest quest : plugin.getQuestManager().getQuests()) {
            String chain = quest.hasChain() ? " §8→ после §f" + quest.getChainAfter() : "";
            String cooldown = quest.getCooldownSeconds() > 0
                    ? " §8| §7кулдаун: §f" + formatCooldown(quest.getCooldownSeconds())
                    : " §8| §7одноразовый";
            String conditions = quest.getConditions().isEmpty() ? ""
                    : " §8| §7условия: §f" + formatConditions(quest);
            sender.sendMessage(" §8• " + quest.getColoredName()
                    + " §8(§7" + quest.getId() + "§8)"
                    + " §8| §7" + quest.getType().getDisplayName()
                    + " §f" + quest.getTarget() + " x" + quest.getAmount()
                    + conditions + chain + cooldown);
        }
        plugin.getMessageManager().sendRaw(sender, "list.footer");
    }

    private String formatConditions(Quest quest) {
        return quest.getConditions().entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("§7, §f"));
    }

    private String formatCooldown(long seconds) {
        if (seconds % 86400 == 0) {
            return (seconds / 86400) + " дн.";
        }
        if (seconds % 3600 == 0) {
            return (seconds / 3600) + " ч.";
        }
        if (seconds % 60 == 0) {
            return (seconds / 60) + " мин.";
        }
        return seconds + " сек.";
    }
}
