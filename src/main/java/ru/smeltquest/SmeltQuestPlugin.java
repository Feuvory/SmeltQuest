package ru.smeltquest;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import ru.smeltquest.command.SmeltQuestCommand;
import ru.smeltquest.command.sub.*;
import ru.smeltquest.condition.ConditionRegistry;
import ru.smeltquest.config.ConfigManager;
import ru.smeltquest.config.MessageManager;
import ru.smeltquest.editor.EditorListener;
import ru.smeltquest.editor.EditorManager;
import ru.smeltquest.listener.*;
import ru.smeltquest.module.ModuleManager;
import ru.smeltquest.placeholder.SmeltQuestExpansion;
import ru.smeltquest.progress.ProgressManager;
import ru.smeltquest.quest.QuestManager;
import ru.smeltquest.service.AntiAbuseService;
import ru.smeltquest.service.BringService;
import ru.smeltquest.service.RewardService;
import ru.smeltquest.storage.MySQLStorage;
import ru.smeltquest.storage.SQLiteStorage;
import ru.smeltquest.storage.StorageService;

import java.io.File;

/**
 * Главный класс плагина SmeltQuest.
 * Связывает все менеджеры/сервисы между собой (лёгкий DI вручную).
 */
public final class SmeltQuestPlugin extends JavaPlugin {

    /** Стартовые квесты, которые кладутся в Quests/ при самом первом запуске. */
    private static final String[] DEFAULT_QUESTS = {
            "example", "iron_sword_zombies", "iron_pickaxe_stone"
    };

    /** Стартовые модули-аддоны, которые кладутся в SmeltQuest-Addons/ при самом первом запуске. */
    private static final String[] DEFAULT_MODULES = {
            "example", "broadcast", "conditions-pack"
    };

    private ConfigManager configManager;
    private MessageManager messageManager;
    private QuestManager questManager;
    private StorageService storageService;
    private ProgressManager progressManager;
    private AntiAbuseService antiAbuseService;
    private RewardService rewardService;
    private BringService bringService;
    private EditorManager editorManager;
    private ConditionRegistry conditionRegistry;
    private ModuleManager moduleManager;

    @Override
    public void onEnable() {
        long start = System.currentTimeMillis();

        // Конфигурация и сообщения
        saveDefaultConfig();
        this.configManager = new ConfigManager(this);
        this.messageManager = new MessageManager(this);

        // Условия квестов (встроенные: tool, world, biome, time, weather, permission, y, sneaking)
        this.conditionRegistry = new ConditionRegistry(this);
        this.conditionRegistry.registerBuiltIns();

        // Квесты (при первом запуске кладём примеры в Quests/)
        seedDefaultQuests();
        this.questManager = new QuestManager(this);
        this.questManager.loadAll();

        // Хранилище прогресса (SQLite по умолчанию, MySQL — по выбору)
        String storageType = configManager.getStorageType();
        if (storageType.equalsIgnoreCase("mysql")) {
            this.storageService = new MySQLStorage(this);
        } else {
            this.storageService = new SQLiteStorage(this);
        }
        this.storageService.init();

        // Сервисы
        this.antiAbuseService = new AntiAbuseService(this);
        this.rewardService = new RewardService(this);
        this.progressManager = new ProgressManager(this);
        this.bringService = new BringService(this);
        this.editorManager = new EditorManager(this);

        // Регистрация слушателей
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new PlantListener(this), this);
        pm.registerEvents(new FishListener(this), this);
        pm.registerEvents(new BreakListener(this), this);
        pm.registerEvents(new KillListener(this), this);
        pm.registerEvents(new CraftListener(this), this);
        pm.registerEvents(new EatListener(this), this);
        pm.registerEvents(new BlockPlaceListener(this), this);
        pm.registerEvents(new PlayerConnectionListener(this), this);
        pm.registerEvents(new EditorListener(this), this);

        // Команды
        SmeltQuestCommand command = new SmeltQuestCommand(this);
        command.register(new ReloadSub(this));
        command.register(new ListSub(this));
        command.register(new CreateSub(this));
        command.register(new RemoveSub(this));
        command.register(new EditorSub(this));
        command.register(new GiveSub(this));
        command.register(new StartSub(this));
        command.register(new AddonsSub(this));
        PluginCommand pluginCommand = getCommand("smeltquest");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        // PlaceholderAPI
        if (pm.getPlugin("PlaceholderAPI") != null) {
            new SmeltQuestExpansion(this).register();
            getLogger().info("PlaceholderAPI найден — плейсхолдеры зарегистрированы.");
        } else {
            getLogger().warning("PlaceholderAPI не найден — плейсхолдеры недоступны.");
        }

        // Запуск фоновых задач (автосохранение, очистка анти-абуза, сброс кулдаунов)
        progressManager.startTasks();
        antiAbuseService.startCleanupTask();

        // Модули-аддоны из SmeltQuest-Addons/*.yml (в конце: все сервисы ядра уже готовы)
        seedDefaultModules();
        this.moduleManager = new ModuleManager(this);
        this.moduleManager.loadAll();
        warnAboutUnknownConditions();

        getLogger().info("Плагин включён за " + (System.currentTimeMillis() - start) + " мс. "
                + "Загружено квестов: " + questManager.getQuests().size()
                + " | Хранилище: " + storageType.toUpperCase());
    }

    @Override
    public void onDisable() {
        if (moduleManager != null) {
            moduleManager.unloadAll();
        }
        if (progressManager != null) {
            progressManager.saveAllSync();
        }
        if (storageService != null) {
            storageService.close();
        }
        getLogger().info("Плагин выключен. Прогресс игроков сохранён.");
    }

    /** Полный цикл перезагрузки: конфиг -> квесты -> кэш. */
    public void reloadPlugin() {
        reloadConfig();
        configManager.reload();
        messageManager.reload();
        questManager.reload();
        conditionRegistry.resetWarnings();
        moduleManager.reload();
        warnAboutUnknownConditions();
    }

    /** Перезагрузить только модули-аддоны (команда /sq addons reload). */
    public void reloadModules() {
        conditionRegistry.resetWarnings();
        moduleManager.reload();
        warnAboutUnknownConditions();
    }

    /** Первый запуск (нет папки Quests): разложить примеры квестов из .jar. */
    private void seedDefaultQuests() {
        if (new File(getDataFolder(), "Quests").exists()) {
            return;
        }
        for (String name : DEFAULT_QUESTS) {
            saveDefaultResource("Quests/" + name + ".yml");
        }
    }

    /** Первый запуск (нет папки SmeltQuest-Addons): разложить стартовые модули из .jar. */
    private void seedDefaultModules() {
        if (new File(getDataFolder(), ModuleManager.FOLDER_NAME).exists()) {
            return;
        }
        for (String name : DEFAULT_MODULES) {
            saveDefaultResource(ModuleManager.FOLDER_NAME + "/" + name + ".yml");
        }
    }

    /** Положить файл из .jar в папку плагина; отсутствие файла в .jar не должно ронять запуск. */
    private void saveDefaultResource(String path) {
        try {
            saveResource(path, false);
        } catch (IllegalArgumentException e) {
            getLogger().warning("Не удалось создать стартовый файл " + path + ": " + e.getMessage());
        }
    }

    /** Предупредить в консоли о квестах, чьи условия никто не зарегистрировал (нет модуля). */
    private void warnAboutUnknownConditions() {
        for (var quest : questManager.getQuests()) {
            for (String conditionId : quest.getConditions().keySet()) {
                if (!conditionRegistry.isRegistered(conditionId)) {
                    getLogger().warning("Квест '" + quest.getId() + "' требует условие '" + conditionId
                            + "', которого нет (нужен модуль из " + ModuleManager.FOLDER_NAME
                            + "?). Прогресс по этому квесту не будет засчитываться.");
                }
            }
        }
    }

    public File getQuestsFolder() {
        File folder = new File(getDataFolder(), "Quests");
        //noinspection ResultOfMethodCallIgnored
        folder.mkdirs();
        return folder;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public QuestManager getQuestManager() {
        return questManager;
    }

    public StorageService getStorageService() {
        return storageService;
    }

    public ProgressManager getProgressManager() {
        return progressManager;
    }

    public AntiAbuseService getAntiAbuseService() {
        return antiAbuseService;
    }

    public RewardService getRewardService() {
        return rewardService;
    }

    public BringService getBringService() {
        return bringService;
    }

    public EditorManager getEditorManager() {
        return editorManager;
    }

    public ConditionRegistry getConditionRegistry() {
        return conditionRegistry;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }
}
