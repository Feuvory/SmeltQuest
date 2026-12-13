package ru.smeltquest.condition;

import org.bukkit.Material;
import ru.smeltquest.util.Glob;

import java.util.Locale;

/**
 * Встроенное условие {@code tool}: предмет в основной руке игрока.
 * <p>
 * Формат значения — один или несколько вариантов через запятую:
 * <ul>
 *   <li>точное имя предмета: {@code IRON_SWORD}</li>
 *   <li>маска со звёздочкой: {@code *_SWORD}, {@code IRON_*}</li>
 *   <li>{@code EMPTY} (или {@code HAND}, {@code NONE}) — пустая рука</li>
 *   <li>{@code ANY} или {@code *} — любой предмет, в том числе пустая рука</li>
 * </ul>
 */
public final class ToolCondition implements QuestCondition {

    public static final String ID = "tool";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean test(ConditionContext context) {
        Material held = context.player().getInventory().getItemInMainHand().getType();
        String heldName = held.isAir() ? "EMPTY" : held.name();
        for (String raw : context.value().split(",")) {
            String token = normalize(raw);
            if (!token.isEmpty() && matches(token, heldName)) {
                return true;
            }
        }
        return false;
    }

    /** Привести вариант из конфига к виду имени Material (или EMPTY / ANY). */
    static String normalize(String raw) {
        String token = raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        if (token.startsWith("MINECRAFT:")) {
            token = token.substring("MINECRAFT:".length());
        }
        return switch (token) {
            case "HAND", "NONE" -> "EMPTY";
            default -> token;
        };
    }

    /** Сравнение имени предмета с вариантом (с поддержкой маски *). */
    static boolean matches(String pattern, String name) {
        if (pattern.equals("ANY") || pattern.equals("*")) {
            return true;
        }
        return Glob.matches(pattern, name);
    }
}
