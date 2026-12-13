package ru.smeltquest.command.sub;

import org.bukkit.command.CommandSender;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.module.AddonModule;

import java.util.Collection;
import java.util.List;

/**
 * /sq addons [reload] — список модулей-аддонов (SmeltQuest-Addons/*.yml) и их перезагрузка.
 */
public final class AddonsSub implements SubCommand {

    private final SmeltQuestPlugin plugin;

    public AddonsSub(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "addons";
    }

    @Override
    public String getDescription() {
        return "Модули-аддоны (addons reload — перезагрузить)";
    }

    @Override
    public String getUsage() {
        return "/sq addons [reload]";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length >= 2 && args[1].equalsIgnoreCase("reload")) {
            plugin.reloadModules();
            plugin.getMessageManager().send(sender, "addons.reloaded",
                    "%count%", String.valueOf(plugin.getModuleManager().getModules().size()));
            return;
        }

        Collection<AddonModule> modules = plugin.getModuleManager().getModules();
        plugin.getMessageManager().sendRaw(sender, "addons.header",
                "%count%", String.valueOf(modules.size()));
        if (modules.isEmpty()) {
            plugin.getMessageManager().sendRaw(sender, "addons.empty");
            return;
        }
        for (AddonModule module : modules) {
            String authors = module.getAuthors().isEmpty() ? "-" : String.join(", ", module.getAuthors());
            String description = module.getDescription().isEmpty() ? "-" : module.getDescription();
            plugin.getMessageManager().sendRaw(sender, "addons.entry",
                    "%name%", module.getName(),
                    "%version%", module.getVersion(),
                    "%status%", plugin.getMessageManager().get(
                            module.isEnabled() ? "addons.status-on" : "addons.status-off"),
                    "%conditions%", String.valueOf(module.getConditionIds().size()),
                    "%rules%", String.valueOf(module.getRuleCount()),
                    "%authors%", authors,
                    "%description%", description);
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return args.length == 1 ? List.of("reload") : List.of();
    }
}
