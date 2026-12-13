package ru.smeltquest.module;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.condition.ConditionRegistry;
import ru.smeltquest.condition.QuestCondition;
import ru.smeltquest.quest.Quest;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Менеджер модулей-аддонов: загружает {@code *.yml} из папки {@code SmeltQuest-Addons},
 * регистрирует их именованные условия и выполняет их правила на события.
 * <p>
 * Ошибка в одном модуле (опечатка, неизвестное условие) не мешает остальным:
 * проблема пишется в консоль, а некорректная часть пропускается.
 */
public final class ModuleManager {

    /** Имя папки модулей внутри plugins/SmeltQuest/. */
    public static final String FOLDER_NAME = "SmeltQuest-Addons";

    private static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_-]{1,32}");

    private final SmeltQuestPlugin plugin;
    private final Map<String, AddonModule> modules = new LinkedHashMap<>();

    public ModuleManager(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    /** Папка {@code plugins/SmeltQuest/SmeltQuest-Addons/} (создаётся при необходимости). */
    public File getFolder() {
        File folder = new File(plugin.getDataFolder(), FOLDER_NAME);
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Не удалось создать папку модулей: " + folder);
        }
        return folder;
    }

    /** Загрузить все модули из папки. */
    public void loadAll() {
        File[] files = getFolder().listFiles((dir, name) -> {
            String lower = name.toLowerCase(Locale.ROOT);
            return lower.endsWith(".yml") || lower.endsWith(".yaml");
        });
        if (files == null || files.length == 0) {
            return;
        }
        Arrays.sort(files);
        int enabled = 0;
        for (File file : files) {
            try {
                AddonModule module = loadModule(file);
                if (module != null && module.isEnabled()) {
                    enabled++;
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Модуль " + file.getName() + " не загружен: " + e);
            }
        }
        plugin.getLogger().info("Модулей-аддонов: " + modules.size() + " (включено: " + enabled + ")");
    }

    private AddonModule loadModule(File file) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        String fileName = file.getName();
        String baseName = fileName.substring(0, fileName.lastIndexOf('.'));

        String name = yaml.getString("name", baseName).trim();
        if (!NAME_PATTERN.matcher(name).matches()) {
            plugin.getLogger().warning("Модуль " + fileName + " пропущен: недопустимое name '" + name
                    + "' (разрешены A-Z, a-z, 0-9, _ и -, до 32 символов).");
            return null;
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (modules.containsKey(key)) {
            plugin.getLogger().warning("Модуль " + fileName + " пропущен: модуль с именем '" + name
                    + "' уже загружен.");
            return null;
        }

        List<String> authors = yaml.isList("authors")
                ? yaml.getStringList("authors")
                : yaml.getString("author") != null ? List.of(yaml.getString("author")) : List.of();
        boolean enabled = yaml.getBoolean("enabled", true);

        List<String> conditionIds = new ArrayList<>();
        List<EventRule> rules = new ArrayList<>();
        if (enabled) {
            loadConditions(yaml, name, fileName, conditionIds);
            loadRules(yaml, name, fileName, rules);
        }

        AddonModule module = new AddonModule(name, yaml.getString("version", "1.0.0"), authors,
                yaml.getString("description", ""), file, enabled, conditionIds, rules);
        modules.put(key, module);
        return module;
    }

    // ---------------------------------------------------------------- условия

    private void loadConditions(YamlConfiguration yaml, String moduleName, String fileName, List<String> loadedIds) {
        ConfigurationSection section = yaml.getConfigurationSection("conditions");
        if (section == null) {
            return;
        }
        ConditionRegistry registry = plugin.getConditionRegistry();
        for (String rawId : section.getKeys(false)) {
            String id = rawId.toLowerCase(Locale.ROOT);
            String where = fileName + " → conditions." + rawId;
            ConfigurationSection definition = section.getConfigurationSection(rawId);
            if (!ID_PATTERN.matcher(id).matches()) {
                plugin.getLogger().warning(where + ": недопустимый id (разрешены a-z, 0-9, _ и -, до 32 символов). Пропущено.");
                continue;
            }
            if (definition == null) {
                plugin.getLogger().warning(where + ": ожидается раздел с полями match и checks. Пропущено.");
                continue;
            }
            String match = definition.getString("match", "all").trim().toLowerCase(Locale.ROOT);
            if (!match.equals("all") && !match.equals("any")) {
                plugin.getLogger().warning(where + ": match должен быть all или any, получено '" + match + "'. Пропущено.");
                continue;
            }
            List<ModuleCondition.Check> checks = readChecks(definition.getConfigurationSection("checks"), where);
            if (checks == null) {
                continue;
            }
            if (checks.isEmpty()) {
                plugin.getLogger().warning(where + ": в разделе checks нет ни одной проверки. Пропущено.");
                continue;
            }
            ModuleCondition condition = new ModuleCondition(id, match.equals("any"), checks);
            if (!registry.register("module:" + moduleName, condition)) {
                plugin.getLogger().warning(where + ": условие с id '" + id + "' уже существует. Пропущено.");
                continue;
            }
            loadedIds.add(id);
        }
    }

    /** @return список проверок или null, если в разделе есть ошибка (условие тогда не создаётся целиком) */
    private List<ModuleCondition.Check> readChecks(ConfigurationSection checksSection, String where) {
        List<ModuleCondition.Check> checks = new ArrayList<>();
        if (checksSection == null) {
            return checks;
        }
        for (String checkId : checksSection.getKeys(false)) {
            QuestCondition core = plugin.getConditionRegistry().getCoreCondition(checkId);
            if (core == null) {
                // Опечатка не должна тихо ослаблять условие, поэтому пропускаем его целиком
                plugin.getLogger().warning(where + ".checks: неизвестная проверка '" + checkId
                        + "'. Доступны: tool, world, biome, time, weather, permission, y, sneaking. Условие пропущено.");
                return null;
            }
            String value = checksSection.isList(checkId)
                    ? String.join(",", checksSection.getStringList(checkId))
                    : checksSection.getString(checkId, "");
            if (value.isBlank()) {
                plugin.getLogger().warning(where + ".checks." + checkId + ": пустое значение. Условие пропущено.");
                return null;
            }
            checks.add(new ModuleCondition.Check(core, value.trim()));
        }
        return checks;
    }

    // ---------------------------------------------------------------- правила на события

    private void loadRules(YamlConfiguration yaml, String moduleName, String fileName, List<EventRule> rules) {
        ConfigurationSection section = yaml.getConfigurationSection("events.quest-complete");
        if (section == null) {
            return;
        }
        for (String ruleName : section.getKeys(false)) {
            String where = fileName + " → events.quest-complete." + ruleName;
            ConfigurationSection rule = section.getConfigurationSection(ruleName);
            if (rule == null) {
                plugin.getLogger().warning(where + ": ожидается раздел с полями quests и actions. Пропущено.");
                continue;
            }
            List<String> actions = rule.getStringList("actions");
            if (actions.isEmpty()) {
                plugin.getLogger().warning(where + ": пустой список actions. Пропущено.");
                continue;
            }
            List<String> quests = new ArrayList<>();
            List<String> rawQuests = rule.isList("quests")
                    ? rule.getStringList("quests")
                    : rule.getString("quests") == null ? List.of() : List.of(rule.getString("quests"));
            for (String quest : rawQuests) {
                if (!quest.isBlank()) {
                    quests.add(quest.trim().toLowerCase(Locale.ROOT));
                }
            }
            rules.add(new EventRule(ruleName, quests, List.copyOf(actions)));
        }
    }

    /** Вызывается ядром, когда игрок выполнил квест: запускает подходящие правила всех модулей. */
    public void fireQuestComplete(Player player, Quest quest) {
        for (AddonModule module : modules.values()) {
            for (EventRule rule : module.getCompleteRules()) {
                if (!rule.matches(quest)) {
                    continue;
                }
                try {
                    plugin.getRewardService().runActions(player, quest, rule.actions());
                } catch (Exception e) {
                    plugin.getLogger().warning("Ошибка в правиле '" + rule.name() + "' модуля "
                            + module.getName() + ": " + e);
                }
            }
        }
    }

    // ---------------------------------------------------------------- жизненный цикл

    /** Выгрузить все модули и снять их условия. */
    public void unloadAll() {
        for (AddonModule module : modules.values()) {
            plugin.getConditionRegistry().unregisterOwner("module:" + module.getName());
        }
        modules.clear();
    }

    /** Перечитать все файлы модулей. */
    public void reload() {
        unloadAll();
        loadAll();
    }

    public Collection<AddonModule> getModules() {
        return Collections.unmodifiableCollection(modules.values());
    }
}
