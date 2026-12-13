package ru.smeltquest.condition;

/**
 * Встроенное условие {@code world}: игрок находится в одном из перечисленных миров.
 * Пример: {@code world: world_nether} или {@code world: "world, world_the_end"}.
 */
public final class WorldCondition implements QuestCondition {

    public static final String ID = "world";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean test(ConditionContext context) {
        String current = context.player().getWorld().getName();
        for (String raw : context.value().split(",")) {
            if (current.equalsIgnoreCase(raw.trim())) {
                return true;
            }
        }
        return false;
    }
}
