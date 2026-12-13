package ru.smeltquest.quest;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.smeltquest.util.ColorUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Модель квеста. Полностью описывается файлом Quests/<id>.yml.
 */
public final class Quest {

    /** Идентификатор условия: маленькие буквы, цифры, _ и -. */
    private static final Pattern CONDITION_ID = Pattern.compile("[a-z0-9_-]{1,32}");
    /** Идентификатор встроенного условия «предмет в основной руке». */
    public static final String CONDITION_TOOL = "tool";

    private final String id;
    private String name;
    private QuestType type;
    /** Цель задания: материал предмета/блока либо имя EntityType (для KILL, поддерживается PLAYER). */
    private String target;
    private int amount;
    /** ID квеста-цепочки, который должен быть выполнен до этого. Пусто = доступен сразу. */
    private String chainAfter;
    /** Кулдаун между повторными выполнениями, секунды. 0 = одноразовый квест. */
    private long cooldownSeconds;
    /** Автоматически активировать квест при первом подходящем действии игрока. */
    private boolean autoStart;
    private final List<String> rewards = new ArrayList<>();
    /**
     * Дополнительные условия засчитывания прогресса: «id условия → значение».
     * Встроенные условия: tool (предмет в руке), world (мир). Остальные добавляют аддоны.
     */
    private final Map<String, String> conditions = new LinkedHashMap<>();

    public Quest(String id) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.name = "&fКвест " + id;
        this.type = QuestType.BREAK;
        this.target = "STONE";
        this.amount = 16;
        this.chainAfter = "";
        this.cooldownSeconds = 0;
        this.autoStart = true;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public QuestType getType() {
        return type;
    }

    public void setType(QuestType type) {
        this.type = type;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target.toUpperCase(Locale.ROOT);
    }

    /** Материальная цель (для PLANT/FISH/BRING/BREAK/CRAFT/EAT). Может быть null, если target — EntityType. */
    public Material getTargetMaterial() {
        return Material.matchMaterial(target);
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = Math.max(1, amount);
    }

    public String getChainAfter() {
        return chainAfter;
    }

    public void setChainAfter(String chainAfter) {
        this.chainAfter = chainAfter == null ? "" : chainAfter.toLowerCase(Locale.ROOT);
    }

    public boolean hasChain() {
        return !chainAfter.isEmpty();
    }

    public long getCooldownSeconds() {
        return cooldownSeconds;
    }

    public void setCooldownSeconds(long cooldownSeconds) {
        this.cooldownSeconds = Math.max(0, cooldownSeconds);
    }

    public boolean isAutoStart() {
        return autoStart;
    }

    public void setAutoStart(boolean autoStart) {
        this.autoStart = autoStart;
    }

    public List<String> getRewards() {
        return rewards;
    }

    /** Условия квеста (изменяемая карта «id условия → значение»). */
    public Map<String, String> getConditions() {
        return conditions;
    }

    public String getCondition(String conditionId) {
        return conditions.get(conditionId.toLowerCase(Locale.ROOT));
    }

    /** Установить условие. Пустое значение удаляет условие. */
    public void setCondition(String conditionId, String value) {
        String key = conditionId.toLowerCase(Locale.ROOT);
        if (!CONDITION_ID.matcher(key).matches()) {
            throw new IllegalArgumentException("Недопустимый id условия: " + conditionId);
        }
        if (value == null || value.isBlank()) {
            conditions.remove(key);
        } else {
            conditions.put(key, value.trim());
        }
    }

    /** Требуемый предмет в основной руке (пусто = любой). Можно список через запятую и маски вида *_SWORD. */
    public String getTool() {
        return conditions.getOrDefault(CONDITION_TOOL, "");
    }

    public void setTool(String tool) {
        setCondition(CONDITION_TOOL, tool == null ? "" : tool.toUpperCase(Locale.ROOT));
    }

    public boolean hasTool() {
        return conditions.containsKey(CONDITION_TOOL);
    }

    /** Цветное название квеста (для GUI и чата). */
    public String getColoredName() {
        return ColorUtil.color(name);
    }

    public void loadFrom(YamlConfiguration yaml) {
        this.name = yaml.getString("name", name);
        String typeRaw = yaml.getString("type", type.name());
        try {
            this.type = QuestType.valueOf(typeRaw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            this.type = QuestType.BREAK;
        }
        this.target = yaml.getString("material", target).toUpperCase(Locale.ROOT);
        this.amount = Math.max(1, yaml.getInt("amount", amount));
        this.chainAfter = yaml.getString("chain-after", "").toLowerCase(Locale.ROOT);
        this.cooldownSeconds = Math.max(0, yaml.getLong("cooldown", 0));
        this.autoStart = yaml.getBoolean("auto-start", true);
        this.rewards.clear();
        this.rewards.addAll(yaml.getStringList("rewards"));

        // Условия: раздел conditions + короткая запись tool (с поддержкой списка)
        this.conditions.clear();
        ConfigurationSection section = yaml.getConfigurationSection("conditions");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                String value = readValue(section, key);
                String normalized = key.toLowerCase(Locale.ROOT);
                if (!value.isEmpty() && CONDITION_ID.matcher(normalized).matches()) {
                    this.conditions.put(normalized, value);
                }
            }
        }
        String tool = readValue(yaml, "tool");
        if (!tool.isEmpty()) {
            this.conditions.put(CONDITION_TOOL, tool.toUpperCase(Locale.ROOT));
        }
    }

    /** Прочитать значение как строку; YAML-список склеивается через запятую. */
    private static String readValue(ConfigurationSection section, String key) {
        if (section.isList(key)) {
            return String.join(",", section.getStringList(key)).trim();
        }
        String value = section.getString(key);
        return value == null ? "" : value.trim();
    }

    public void saveTo(File file) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", name);
        yaml.set("type", type.name());
        yaml.set("material", target);
        yaml.set("amount", amount);
        if (hasTool()) {
            yaml.set("tool", getTool());
        }
        yaml.set("chain-after", chainAfter);
        yaml.set("cooldown", cooldownSeconds);
        yaml.set("auto-start", autoStart);
        yaml.set("rewards", new ArrayList<>(rewards));
        for (Map.Entry<String, String> entry : conditions.entrySet()) {
            if (!entry.getKey().equals(CONDITION_TOOL)) {
                yaml.set("conditions." + entry.getKey(), entry.getValue());
            }
        }
        yaml.save(file);
    }
}
