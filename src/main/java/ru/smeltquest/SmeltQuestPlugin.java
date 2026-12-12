package ru.smeltquest;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import ru.smeltquest.command.SmeltQuestCommand;
import ru.smeltquest.command.sub.*;
import ru.smeltquest.config.ConfigManager;
import ru.smeltquest.config.MessageManager;
import ru.smeltquest.editor.EditorListener;
import ru.smeltquest.editor.EditorManager;
import ru.smeltquest.listener.*;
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

    private ConfigManager configManager;
    private MessageManager messageManager;
    private QuestManager questManager;
    private StorageService storageService;
    private ProgressManager progressManager;
    private AntiAbuseService antiAbuseService;
    private RewardService rewardService;
    private BringService bringService;
    private EditorManager editorManager;

    @Override
    public void onEnable() {
        long start = System.currentTimeMillis();

        // Конфигурация и сообщения
        saveDefaultConfig();
        this.configManager = new ConfigManager(this);
        this.messageManager = new MessageManager(this);

        // Квесты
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

        getLogger().info("Плагин включён за " + (System.currentTimeMillis() - start) + " мс. "
                + "Загружено квестов: " + questManager.getQuests().size()
                + " | Хранилище: " + storageType.toUpperCase());
    }

    @Override
    public void onDisable() {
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
}
