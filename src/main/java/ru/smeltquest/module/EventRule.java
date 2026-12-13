package ru.smeltquest.module;

import ru.smeltquest.quest.Quest;
import ru.smeltquest.util.Glob;

import java.util.List;
import java.util.Locale;

/**
 * Правило модуля: при событии для подходящих квестов выполнить список действий.
 *
 * @param name    имя правила (для логов)
 * @param quests  ID квестов или маски ({@code *}, {@code daily_*}); пусто = все квесты
 * @param actions строки действий (те же форматы, что в {@code rewards})
 */
record EventRule(String name, List<String> quests, List<String> actions) {

    boolean matches(Quest quest) {
        if (quests.isEmpty()) {
            return true;
        }
        for (String pattern : quests) {
            if (Glob.matches(pattern.toLowerCase(Locale.ROOT), quest.getId())) {
                return true;
            }
        }
        return false;
    }
}
