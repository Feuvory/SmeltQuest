package ru.smeltquest.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.command.sub.SubCommand;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Главная команда /smeltquest (/sq): диспетчер подкоманд.
 */
public final class SmeltQuestCommand implements CommandExecutor, TabCompleter {

    private final SmeltQuestPlugin plugin;
    private final Map<String, SubCommand> subCommands = new LinkedHashMap<>();

    public SmeltQuestCommand(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    public void register(SubCommand subCommand) {
        subCommands.put(subCommand.getName(), subCommand);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("smeltquest.admin")) {
            plugin.getMessageManager().send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            sendHelp(sender, label);
            return true;
        }
        SubCommand sub = subCommands.get(args[0].toLowerCase());
        if (sub == null) {
            sendHelp(sender, label);
            return true;
        }
        String permission = sub.getPermission() != null ? sub.getPermission() : "smeltquest.admin";
        if (!sender.hasPermission(permission)) {
            plugin.getMessageManager().send(sender, "no-permission");
            return true;
        }
        sub.execute(sender, args);
        return true;
    }

    private void sendHelp(CommandSender sender, String label) {
        plugin.getMessageManager().sendRaw(sender, "help.header", "%command%", label);
        for (SubCommand sub : subCommands.values()) {
            sender.sendMessage("§7/" + label + " §f" + sub.getName()
                    + " §8— §7" + sub.getDescription());
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("smeltquest.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return subCommands.values().stream()
                    .map(SubCommand::getName)
                    .filter(name -> name.startsWith(prefix))
                    .collect(Collectors.toList());
        }
        SubCommand sub = subCommands.get(args[0].toLowerCase());
        if (sub != null) {
            String[] subArgs = new String[args.length - 1];
            System.arraycopy(args, 1, subArgs, 0, subArgs.length);
            List<String> result = sub.tabComplete(sender, subArgs);
            if (result != null) {
                String last = args[args.length - 1].toLowerCase();
                return result.stream()
                        .filter(s -> s.toLowerCase().startsWith(last))
                        .collect(Collectors.toCollection(ArrayList::new));
            }
        }
        return List.of();
    }
}
