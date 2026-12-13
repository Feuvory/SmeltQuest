package ru.smeltquest.condition;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import ru.smeltquest.quest.Quest;
import ru.smeltquest.quest.QuestType;

/**
 * Контекст проверки условия: что именно сейчас сделал игрок.
 *
 * @param player   игрок, совершивший действие
 * @param quest    квест, для которого проверяется условие
 * @param type     тип действия (KILL, BREAK и т.д.)
 * @param target   материал или имя EntityType, с которым связано действие
 * @param location блок, с которым взаимодействовали (может быть null)
 * @param value    значение условия из файла квеста (например, {@code IRON_SWORD})
 */
public record ConditionContext(Player player, Quest quest, QuestType type,
                               String target, Location location, String value) {
}
