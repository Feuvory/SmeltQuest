package ru.smeltquest.quest;

/**
 * Типы заданий SmeltQuest.
 */
public enum QuestType {

    PLANT("Посадить"),
    FISH("Выловить"),
    BRING("Принести"),
    BREAK("Сломать"),
    KILL("Убить"),
    CRAFT("Скрафтить"),
    EAT("Съесть");

    private final String displayName;

    QuestType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Следующий тип в списке (для циклического переключения в редакторе). */
    public QuestType next() {
        QuestType[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
