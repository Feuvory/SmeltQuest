package ru.smeltquest.condition;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import ru.smeltquest.SmeltQuestPlugin;
import ru.smeltquest.quest.Quest;
import ru.smeltquest.quest.QuestType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Реестр условий квестов. Встроенные условия регистрируются ядром (владелец {@link #CORE_OWNER}),
 * остальные — модулями-аддонами (владелец {@code module:<имя>}) и снимаются при их перезагрузке.
 */
public final class ConditionRegistry {

    public static final String CORE_OWNER = "core";

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_-]{1,32}");

    private record Entry(String owner, QuestCondition condition) {
    }

    private final SmeltQuestPlugin plugin;
    private final Map<String, Entry> conditions = new ConcurrentHashMap<>();
    /** Чтобы не спамить консоль: предупреждение о неизвестном условии — один раз на пару квест+условие. */
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    public ConditionRegistry(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Зарегистрировать условие.
     *
     * @return false, если условие с таким id уже есть (переопределять чужие условия нельзя)
     * @throws IllegalArgumentException если id не соответствует формату
     */
    public boolean register(String owner, QuestCondition condition) {
        String id = condition.getId() == null ? "" : condition.getId().toLowerCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Недопустимый id условия: '" + condition.getId()
                    + "' (разрешены a-z, 0-9, _ и -, до 32 символов)");
        }
        return conditions.putIfAbsent(id, new Entry(owner, condition)) == null;
    }

    /** Зарегистрировать все встроенные условия ядра. */
    public void registerBuiltIns() {
        register(CORE_OWNER, new ToolCondition());
        register(CORE_OWNER, new WorldCondition());
        register(CORE_OWNER, new BiomeCondition());
        register(CORE_OWNER, new TimeCondition());
        register(CORE_OWNER, new WeatherCondition());
        register(CORE_OWNER, new PermissionCondition());
        register(CORE_OWNER, new YLevelCondition());
        register(CORE_OWNER, new SneakingCondition());
    }

    /** Встроенное условие ядра по id (null, если такого нет или оно не из ядра). */
    public QuestCondition getCoreCondition(String id) {
        Entry entry = conditions.get(id.toLowerCase(Locale.ROOT));
        return entry != null && entry.owner().equals(CORE_OWNER) ? entry.condition() : null;
    }

    /** Снять все условия, зарегистрированные владельцем (при выгрузке аддона). */
    public void unregisterOwner(String owner) {
        conditions.values().removeIf(entry -> entry.owner().equals(owner));
    }

    public boolean isRegistered(String id) {
        return conditions.containsKey(id.toLowerCase(Locale.ROOT));
    }

    /** Список id всех зарегистрированных условий. */
    public Collection<String> getIds() {
        List<String> ids = new ArrayList<>(conditions.keySet());
        ids.sort(String::compareTo);
        return ids;
    }

    /** Сбросить память о выведенных предупреждениях (при /sq reload). */
    public void resetWarnings() {
        warned.clear();
    }

    /**
     * Проверить ВСЕ условия квеста. Неизвестное условие (например, не установлен аддон)
     * считается невыполненным, чтобы квест нельзя было пройти в обход ограничения.
     */
    public boolean testAll(Player player, Quest quest, QuestType type, String target, Location location) {
        if (quest.getConditions().isEmpty()) {
            return true;
        }
        for (Map.Entry<String, String> required : quest.getConditions().entrySet()) {
            Entry entry = conditions.get(required.getKey());
            if (entry == null) {
                if (warned.add(quest.getId() + ":" + required.getKey())) {
                    plugin.getLogger().warning("Квест '" + quest.getId() + "' использует условие '"
                            + required.getKey() + "', которое не зарегистрировано"
                            + " (не загружен нужный модуль из SmeltQuest-Addons?). Прогресс по квесту не засчитывается.");
                }
                return false;
            }
            try {
                ConditionContext context = new ConditionContext(player, quest, type, target,
                        location, required.getValue());
                if (!entry.condition().test(context)) {
                    return false;
                }
            } catch (Exception e) {
                if (warned.add(quest.getId() + ":" + required.getKey() + ":error")) {
                    plugin.getLogger().warning("Ошибка в условии '" + required.getKey()
                            + "' (владелец: " + entry.owner() + ") для квеста '" + quest.getId()
                            + "': " + e);
                }
                return false;
            }
        }
        return true;
    }
}
