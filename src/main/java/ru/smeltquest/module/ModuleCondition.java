package ru.smeltquest.module;

import ru.smeltquest.condition.ConditionContext;
import ru.smeltquest.condition.QuestCondition;

import java.util.List;

/**
 * Именованное условие из модуля: набор проверок встроенных условий,
 * объединённых по правилу {@code all} (все) или {@code any} (любая).
 * В квесте записывается как {@code conditions: <id>: true}.
 */
final class ModuleCondition implements QuestCondition {

    /** Одна проверка: встроенное условие + его значение из модуля. */
    record Check(QuestCondition condition, String value) {
    }

    private final String id;
    private final boolean any;
    private final List<Check> checks;

    ModuleCondition(String id, boolean any, List<Check> checks) {
        this.id = id;
        this.any = any;
        this.checks = List.copyOf(checks);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public boolean test(ConditionContext context) {
        for (Check check : checks) {
            ConditionContext inner = new ConditionContext(context.player(), context.quest(),
                    context.type(), context.target(), context.location(), check.value());
            boolean passed = check.condition().test(inner);
            if (any && passed) {
                return true;
            }
            if (!any && !passed) {
                return false;
            }
        }
        return !any;
    }
}
