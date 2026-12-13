package ru.smeltquest.condition;

/**
 * Условие {@code y}: высота игрока в диапазоне {@code от..до} (границы включительно).
 * Любую границу можно опустить: {@code "..0"} — не выше 0, {@code "60.."} — не ниже 60,
 * {@code "-64..16"} — глубокие шахты.
 */
public final class YLevelCondition implements QuestCondition {

    public static final String ID = "y";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean test(ConditionContext context) {
        String value = context.value().trim();
        int separator = value.indexOf("..");
        if (separator < 0) {
            throw new IllegalArgumentException("ожидается диапазон вида 'от..до', получено: " + value);
        }
        String from = value.substring(0, separator).trim();
        String to = value.substring(separator + 2).trim();
        int y = context.player().getLocation().getBlockY();
        if (!from.isEmpty() && y < Integer.parseInt(from)) {
            return false;
        }
        return to.isEmpty() || y <= Integer.parseInt(to);
    }
}
