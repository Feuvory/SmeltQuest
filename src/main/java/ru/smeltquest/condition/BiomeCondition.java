package ru.smeltquest.condition;

import ru.smeltquest.util.Glob;

import java.util.Locale;

/**
 * Условие {@code biome}: игрок стоит в одном из перечисленных биомов.
 * Примеры: {@code biome: DESERT}, {@code biome: "PLAINS, FOREST"}, {@code biome: "*_FOREST"}.
 */
public final class BiomeCondition implements QuestCondition {

    public static final String ID = "biome";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean test(ConditionContext context) {
        String current = context.player().getLocation().getBlock().getBiome()
                .getKey().getKey().toUpperCase(Locale.ROOT);
        for (String raw : context.value().split(",")) {
            String token = raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
            if (token.startsWith("MINECRAFT:")) {
                token = token.substring("MINECRAFT:".length());
            }
            if (!token.isEmpty() && Glob.matches(token, current)) {
                return true;
            }
        }
        return false;
    }
}
