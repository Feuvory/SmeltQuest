package ru.smeltquest.condition;

/**
 * Условие {@code sneaking}: {@code true} — игрок крадётся (Shift), {@code false} — не крадётся.
 */
public final class SneakingCondition implements QuestCondition {

    public static final String ID = "sneaking";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean test(ConditionContext context) {
        return context.player().isSneaking() == Boolean.parseBoolean(context.value().trim());
    }
}
