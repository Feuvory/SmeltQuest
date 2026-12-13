package ru.smeltquest.condition;

/**
 * Условие {@code permission}: у игрока есть хотя бы одно из перечисленных прав.
 * Пример: {@code permission: smeltquest.vip} или {@code permission: "group.vip, group.donor"}.
 */
public final class PermissionCondition implements QuestCondition {

    public static final String ID = "permission";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean test(ConditionContext context) {
        for (String raw : context.value().split(",")) {
            String permission = raw.trim();
            if (!permission.isEmpty() && context.player().hasPermission(permission)) {
                return true;
            }
        }
        return false;
    }
}
