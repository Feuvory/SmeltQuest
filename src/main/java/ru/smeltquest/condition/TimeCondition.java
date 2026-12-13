package ru.smeltquest.condition;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Условие {@code time}: время суток в мире игрока.
 * <ul>
 *   <li>{@code DAY} — день (тики 23000–12999)</li>
 *   <li>{@code NIGHT} — ночь (тики 13000–22999, когда спавнятся мобы)</li>
 *   <li>{@code 6000-9000} — свой диапазон в тиках (можно через полночь: {@code 22000-2000})</li>
 * </ul>
 * Можно перечислить несколько вариантов через запятую.
 */
public final class TimeCondition implements QuestCondition {

    public static final String ID = "time";

    private static final Pattern RANGE = Pattern.compile("(\\d{1,5})-(\\d{1,5})");

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean test(ConditionContext context) {
        long time = context.player().getWorld().getTime() % 24000L;
        boolean night = time >= 13000L && time < 23000L;
        for (String raw : context.value().split(",")) {
            String token = raw.trim().toUpperCase(Locale.ROOT);
            if (token.equals("DAY") && !night) {
                return true;
            }
            if (token.equals("NIGHT") && night) {
                return true;
            }
            Matcher range = RANGE.matcher(token);
            if (range.matches()) {
                long from = Long.parseLong(range.group(1));
                long to = Long.parseLong(range.group(2));
                boolean inside = from <= to
                        ? time >= from && time <= to
                        : time >= from || time <= to; // диапазон через полночь
                if (inside) {
                    return true;
                }
            }
        }
        return false;
    }
}
