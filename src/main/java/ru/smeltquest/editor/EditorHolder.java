package ru.smeltquest.editor;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/**
 * Маркер инвентаря редактора: позволяет отличать клики в GUI SmeltQuest
 * от любых других инвентарей, не привязываясь к названию.
 */
public final class EditorHolder implements InventoryHolder {

    public enum Mode {
        QUEST_LIST,
        QUEST_EDIT
    }

    private final Mode mode;
    private final String questId;

    public EditorHolder(Mode mode, String questId) {
        this.mode = mode;
        this.questId = questId;
    }

    public Mode getMode() {
        return mode;
    }

    /** ID редактируемого квеста (только для режима QUEST_EDIT). */
    public String getQuestId() {
        return questId;
    }

    @Override
    public @NotNull Inventory getInventory() {
        // Заглушка: инвентарь назначается Bukkit при создании.
        throw new UnsupportedOperationException("Используйте event.getView().getTopInventory()");
    }
}
