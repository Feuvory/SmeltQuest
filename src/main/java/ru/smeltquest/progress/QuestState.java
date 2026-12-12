package ru.smeltquest.progress;

/**
 * Состояние конкретного квеста у конкретного игрока.
 */
public enum QuestState {
    /** Квест активен, прогресс копится. */
    ACTIVE,
    /** Квест выполнен (внутри кулдауна либо одноразовый). */
    COMPLETED
}
