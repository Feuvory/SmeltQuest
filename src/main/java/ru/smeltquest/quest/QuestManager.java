package ru.smeltquest.quest;

import org.bukkit.configuration.file.YamlConfiguration;
import ru.smeltquest.SmeltQuestPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Менеджер жизненного цикла квестов: загрузка, создание, удаление.
 */
public final class QuestManager {

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_-]{1,32}");

    private final SmeltQuestPlugin plugin;
    private final Map<String, Quest> quests = new LinkedHashMap<>();

    public QuestManager(SmeltQuestPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        quests.clear();
        File folder = plugin.getQuestsFolder();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }
        int failed = 0;
        for (File file : files) {
            String id = file.getName().substring(0, file.getName().length() - 4).toLowerCase(Locale.ROOT);
            try {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
                Quest quest = new Quest(id);
                quest.loadFrom(yaml);
                quests.put(id, quest);
            } catch (Exception e) {
                failed++;
                plugin.getLogger().warning("Не удалось загрузить квест " + file.getName() + ": " + e.getMessage());
            }
        }
        if (failed > 0) {
            plugin.getLogger().warning("Провалено загрузок квестов: " + failed);
        }
    }

    public void reload() {
        loadAll();
    }

    public Quest getQuest(String id) {
        if (id == null) {
            return null;
        }
        return quests.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Quest> getQuests() {
        return quests.values();
    }

    public boolean isValidId(String id) {
        return id != null && ID_PATTERN.matcher(id).matches();
    }

    /**
     * Создать новый квест из шаблона и сразу загрузить его.
     *
     * @return null при успехе, иначе текст ошибки
     */
    public String createQuest(String id) {
        String lowerId = id.toLowerCase(Locale.ROOT);
        if (!isValidId(lowerId)) {
            return "invalid-id";
        }
        if (quests.containsKey(lowerId)) {
            return "already-exists";
        }
        File file = new File(plugin.getQuestsFolder(), lowerId + ".yml");
        Quest quest = new Quest(lowerId);
        try {
            quest.saveTo(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось записать файл квеста: " + e.getMessage());
            return "io-error";
        }
        quests.put(lowerId, quest);
        return null;
    }

    /** Удалить квест вместе с файлом. Прогресс игроков сохраняется. */
    public boolean removeQuest(String id) {
        Quest removed = quests.remove(id.toLowerCase(Locale.ROOT));
        File file = new File(plugin.getQuestsFolder(), id.toLowerCase(Locale.ROOT) + ".yml");
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
        return removed != null;
    }

    /** Проверка целостности цепочек: вернуть первый квест, чей chain-after не существует. */
    public Quest findBrokenChain() {
        for (Quest quest : quests.values()) {
            if (quest.hasChain() && !quests.containsKey(quest.getChainAfter())) {
                return quest;
            }
        }
        return null;
    }
}
