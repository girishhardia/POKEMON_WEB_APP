package com.pokesim.engine.calc;

import com.pokesim.engine.model.PokemonType;

import java.util.EnumMap;
import java.util.List;

import static com.pokesim.engine.model.PokemonType.*;

public final class TypeChart {
    private static final EnumMap<PokemonType, EnumMap<PokemonType, Double>> CHART = new EnumMap<>(PokemonType.class);

    static {
        for (PokemonType atk : PokemonType.values()) {
            CHART.put(atk, new EnumMap<>(PokemonType.class));
        }

        // Normal
        resists(NORMAL, ROCK, STEEL);
        immune(NORMAL, GHOST);

        // Fire
        superEffective(FIRE, GRASS, ICE, BUG, STEEL);
        resists(FIRE, FIRE, WATER, ROCK, DRAGON);

        // Water
        superEffective(WATER, FIRE, GROUND, ROCK);
        resists(WATER, WATER, GRASS, DRAGON);

        // Electric
        superEffective(ELECTRIC, WATER, FLYING);
        resists(ELECTRIC, ELECTRIC, GRASS, DRAGON);
        immune(ELECTRIC, GROUND);

        // Grass
        superEffective(GRASS, WATER, GROUND, ROCK);
        resists(GRASS, FIRE, GRASS, POISON, FLYING, BUG, DRAGON, STEEL);

        // Ice
        superEffective(ICE, GRASS, GROUND, FLYING, DRAGON);
        resists(ICE, FIRE, WATER, ICE, STEEL);

        // Fighting
        superEffective(FIGHTING, NORMAL, ICE, ROCK, DARK, STEEL);
        resists(FIGHTING, POISON, FLYING, PSYCHIC, BUG, FAIRY);
        immune(FIGHTING, GHOST);

        // Poison
        superEffective(POISON, GRASS, FAIRY);
        resists(POISON, POISON, GROUND, ROCK, GHOST);
        immune(POISON, STEEL);

        // Ground
        superEffective(GROUND, FIRE, ELECTRIC, POISON, ROCK, STEEL);
        resists(GROUND, GRASS, BUG);
        immune(GROUND, FLYING);

        // Flying
        superEffective(FLYING, GRASS, FIGHTING, BUG);
        resists(FLYING, ELECTRIC, ROCK, STEEL);

        // Psychic
        superEffective(PSYCHIC, FIGHTING, POISON);
        resists(PSYCHIC, PSYCHIC, STEEL);
        immune(PSYCHIC, DARK);

        // Bug
        superEffective(BUG, GRASS, PSYCHIC, DARK);
        resists(BUG, FIRE, FIGHTING, POISON, FLYING, GHOST, STEEL, FAIRY);

        // Rock
        superEffective(ROCK, FIRE, ICE, FLYING, BUG);
        resists(ROCK, FIGHTING, GROUND, STEEL);

        // Ghost
        superEffective(GHOST, PSYCHIC, GHOST);
        resists(GHOST, DARK);
        immune(GHOST, NORMAL);

        // Dragon
        superEffective(DRAGON, DRAGON);
        resists(DRAGON, STEEL);
        immune(DRAGON, FAIRY);

        // Dark
        superEffective(DARK, PSYCHIC, GHOST);
        resists(DARK, FIGHTING, DARK, FAIRY);

        // Steel
        superEffective(STEEL, ICE, ROCK, FAIRY);
        resists(STEEL, FIRE, WATER, ELECTRIC, STEEL);

        // Fairy
        superEffective(FAIRY, FIGHTING, DRAGON, DARK);
        resists(FAIRY, FIRE, POISON, STEEL);
    }

    private TypeChart() {
    }

    private static void superEffective(PokemonType atk, PokemonType... defenders) {
        for (PokemonType def : defenders) {
            CHART.get(atk).put(def, 2.0);
        }
    }

    private static void resists(PokemonType atk, PokemonType... defenders) {
        for (PokemonType def : defenders) {
            CHART.get(atk).put(def, 0.5);
        }
    }

    private static void immune(PokemonType atk, PokemonType... defenders) {
        for (PokemonType def : defenders) {
            CHART.get(atk).put(def, 0.0);
        }
    }

    public static double singleMultiplier(PokemonType moveType, PokemonType defenderType) {
        return CHART.get(moveType).getOrDefault(defenderType, 1.0);
    }

    public static double multiplier(PokemonType moveType, List<PokemonType> defenderTypes) {
        double product = 1.0;
        for (PokemonType defenderType : defenderTypes) {
            product *= singleMultiplier(moveType, defenderType);
        }
        return product;
    }
}
