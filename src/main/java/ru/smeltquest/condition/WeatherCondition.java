package ru.smeltquest.condition;

import org.bukkit.World;

import java.util.Locale;

/**
 * Условие {@code weather}: погода в мире игрока.
 * <ul>
 *   <li>{@code CLEAR} — ясно</li>
 *   <li>{@code RAIN} — идёт дождь/снег (в том числе во время грозы)</li>
 *   <li>{@code THUNDER} — гроза</li>
 * </ul>
 * Можно перечислить несколько вариантов через запятую.
 */
public final class WeatherCondition implements QuestCondition {

    public static final String ID = "weather";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean test(ConditionContext context) {
        World world = context.player().getWorld();
        for (String raw : context.value().split(",")) {
            switch (raw.trim().toUpperCase(Locale.ROOT)) {
                case "CLEAR" -> {
                    if (!world.hasStorm()) {
                        return true;
                    }
                }
                case "RAIN" -> {
                    if (world.hasStorm()) {
                        return true;
                    }
                }
                case "THUNDER" -> {
                    if (world.isThundering()) {
                        return true;
                    }
                }
                default -> {
                    // неизвестное значение — пропускаем
                }
            }
        }
        return false;
    }
}
