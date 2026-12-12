package ru.smeltquest.storage;

import ru.smeltquest.progress.PlayerProgress;

import java.util.Map;
import java.util.UUID;

/**
 * Контракт хранилища прогресса игроков.
 * Все методы синхронные — вызывать только из асинхронных задач!
 */
public interface StorageService {

    /** Создать таблицы/индексы при старте. */
    void init();

    /** Загрузить весь прогресс игрока. */
    Map<String, PlayerProgress.Entry> loadAll(UUID uuid);

    /** Сохранить все записи игрока. */
    void saveAll(UUID uuid, Map<String, PlayerProgress.Entry> entries);

    /** Закрыть соединения. */
    void close();
}
