package com.jackkai.battleadvisor;

import java.util.List;

/**
 * The 18 elemental types and the complete Gen 1 - Gen 9 effectiveness chart.
 *
 * <p>The chart is indexed by {@link #ordinal()} and only contains the attacking
 * side. Defending dual types are handled by multiplying both columns, which
 * naturally produces 4x, 2x, 1x, 0.5x, 0.25x and 0x.</p>
 */
public enum PokemonType {
    NORMAL("normal", "Normal", "Normal", 0xFFA8A878),
    FIRE("fire", "Fuego", "Fire", 0xFFF08030),
    WATER("water", "Agua", "Water", 0xFF6890F0),
    GRASS("grass", "Planta", "Grass", 0xFF78C850),
    ELECTRIC("electric", "Eléctrico", "Electric", 0xFFF8D030),
    ICE("ice", "Hielo", "Ice", 0xFF98D8D8),
    FIGHTING("fighting", "Lucha", "Fighting", 0xFFC03028),
    POISON("poison", "Veneno", "Poison", 0xFFA040A0),
    GROUND("ground", "Tierra", "Ground", 0xFFE0C068),
    FLYING("flying", "Volador", "Flying", 0xFFA890F0),
    PSYCHIC("psychic", "Psíquico", "Psychic", 0xFFF85888),
    BUG("bug", "Bicho", "Bug", 0xFFA8B820),
    ROCK("rock", "Roca", "Rock", 0xFFB8A038),
    GHOST("ghost", "Fantasma", "Ghost", 0xFF705898),
    DRAGON("dragon", "Dragón", "Dragon", 0xFF7038F8),
    DARK("dark", "Siniestro", "Dark", 0xFF705848),
    STEEL("steel", "Acero", "Steel", 0xFFB8B8D0),
    FAIRY("fairy", "Hada", "Fairy", 0xFFEE99AC);

    private static final double[][] CHART = new double[values().length][values().length];

    static {
        // Everything starts neutral, then only the non-1x matchups are written.
        for (double[] row : CHART) {
            java.util.Arrays.fill(row, 1.0D);
        }

        // Normal
        set(NORMAL, ROCK, 0.5);
        set(NORMAL, GHOST, 0.0);
        set(NORMAL, STEEL, 0.5);

        // Fire
        set(FIRE, FIRE, 0.5);
        set(FIRE, WATER, 0.5);
        set(FIRE, GRASS, 2.0);
        set(FIRE, ICE, 2.0);
        set(FIRE, BUG, 2.0);
        set(FIRE, ROCK, 0.5);
        set(FIRE, DRAGON, 0.5);
        set(FIRE, STEEL, 2.0);

        // Water
        set(WATER, FIRE, 2.0);
        set(WATER, WATER, 0.5);
        set(WATER, GRASS, 0.5);
        set(WATER, GROUND, 2.0);
        set(WATER, ROCK, 2.0);
        set(WATER, DRAGON, 0.5);

        // Grass
        set(GRASS, FIRE, 0.5);
        set(GRASS, WATER, 2.0);
        set(GRASS, GRASS, 0.5);
        set(GRASS, POISON, 0.5);
        set(GRASS, GROUND, 2.0);
        set(GRASS, FLYING, 0.5);
        set(GRASS, BUG, 0.5);
        set(GRASS, ROCK, 2.0);
        set(GRASS, DRAGON, 0.5);
        set(GRASS, STEEL, 0.5);

        // Electric
        set(ELECTRIC, WATER, 2.0);
        set(ELECTRIC, ELECTRIC, 0.5);
        set(ELECTRIC, GRASS, 0.5);
        set(ELECTRIC, GROUND, 0.0);
        set(ELECTRIC, FLYING, 2.0);
        set(ELECTRIC, DRAGON, 0.5);

        // Ice
        set(ICE, FIRE, 0.5);
        set(ICE, WATER, 0.5);
        set(ICE, GRASS, 2.0);
        set(ICE, ICE, 0.5);
        set(ICE, GROUND, 2.0);
        set(ICE, FLYING, 2.0);
        set(ICE, DRAGON, 2.0);
        set(ICE, STEEL, 0.5);

        // Fighting
        set(FIGHTING, NORMAL, 2.0);
        set(FIGHTING, ICE, 2.0);
        set(FIGHTING, POISON, 0.5);
        set(FIGHTING, FLYING, 0.5);
        set(FIGHTING, PSYCHIC, 0.5);
        set(FIGHTING, BUG, 0.5);
        set(FIGHTING, ROCK, 2.0);
        set(FIGHTING, GHOST, 0.0);
        set(FIGHTING, DARK, 2.0);
        set(FIGHTING, STEEL, 2.0);
        set(FIGHTING, FAIRY, 0.5);

        // Poison
        set(POISON, GRASS, 2.0);
        set(POISON, POISON, 0.5);
        set(POISON, GROUND, 0.5);
        set(POISON, ROCK, 0.5);
        set(POISON, GHOST, 0.5);
        set(POISON, STEEL, 0.0);
        set(POISON, FAIRY, 2.0);

        // Ground
        set(GROUND, FIRE, 2.0);
        set(GROUND, ELECTRIC, 2.0);
        set(GROUND, GRASS, 0.5);
        set(GROUND, POISON, 2.0);
        set(GROUND, FLYING, 0.0);
        set(GROUND, BUG, 0.5);
        set(GROUND, ROCK, 2.0);
        set(GROUND, STEEL, 2.0);

        // Flying
        set(FLYING, ELECTRIC, 0.5);
        set(FLYING, GRASS, 2.0);
        set(FLYING, FIGHTING, 2.0);
        set(FLYING, BUG, 2.0);
        set(FLYING, ROCK, 0.5);
        set(FLYING, STEEL, 0.5);

        // Psychic
        set(PSYCHIC, FIGHTING, 2.0);
        set(PSYCHIC, POISON, 2.0);
        set(PSYCHIC, PSYCHIC, 0.5);
        set(PSYCHIC, DARK, 0.0);
        set(PSYCHIC, STEEL, 0.5);

        // Bug
        set(BUG, FIRE, 0.5);
        set(BUG, GRASS, 2.0);
        set(BUG, FIGHTING, 0.5);
        set(BUG, POISON, 0.5);
        set(BUG, FLYING, 0.5);
        set(BUG, PSYCHIC, 2.0);
        set(BUG, GHOST, 0.5);
        set(BUG, DARK, 2.0);
        set(BUG, STEEL, 0.5);
        set(BUG, FAIRY, 0.5);

        // Rock
        set(ROCK, FIRE, 2.0);
        set(ROCK, ICE, 2.0);
        set(ROCK, FIGHTING, 0.5);
        set(ROCK, GROUND, 0.5);
        set(ROCK, FLYING, 2.0);
        set(ROCK, BUG, 2.0);
        set(ROCK, STEEL, 0.5);

        // Ghost
        set(GHOST, NORMAL, 0.0);
        set(GHOST, PSYCHIC, 2.0);
        set(GHOST, GHOST, 2.0);
        set(GHOST, DARK, 0.5);

        // Dragon
        set(DRAGON, DRAGON, 2.0);
        set(DRAGON, STEEL, 0.5);
        set(DRAGON, FAIRY, 0.0);

        // Dark
        set(DARK, FIGHTING, 0.5);
        set(DARK, PSYCHIC, 2.0);
        set(DARK, GHOST, 2.0);
        set(DARK, DARK, 0.5);
        set(DARK, FAIRY, 0.5);

        // Steel
        set(STEEL, FIRE, 0.5);
        set(STEEL, WATER, 0.5);
        set(STEEL, ELECTRIC, 0.5);
        set(STEEL, ICE, 2.0);
        set(STEEL, ROCK, 2.0);
        set(STEEL, STEEL, 0.5);
        set(STEEL, FAIRY, 2.0);

        // Fairy
        set(FAIRY, FIRE, 0.5);
        set(FAIRY, FIGHTING, 2.0);
        set(FAIRY, POISON, 0.5);
        set(FAIRY, DRAGON, 2.0);
        set(FAIRY, DARK, 2.0);
        set(FAIRY, STEEL, 0.5);
    }

    private final String id;
    private final String displayNameEs;
    private final String displayNameEn;
    private final int color;

    PokemonType(String id, String displayNameEs, String displayNameEn, int color) {
        this.id = id;
        this.displayNameEs = displayNameEs;
        this.displayNameEn = displayNameEn;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getDisplayNameEs() {
        return displayNameEs;
    }

    public String getDisplayNameEn() {
        return displayNameEn;
    }

    public int getColor() {
        return color;
    }

    public double effectivenessAgainst(PokemonType defender) {
        return CHART[ordinal()][defender.ordinal()];
    }

    public static double effectivenessAgainst(PokemonType attack, List<PokemonType> defenders) {
        if (attack == null || defenders == null || defenders.isEmpty()) {
            return 1.0D;
        }
        double multiplier = 1.0D;
        for (PokemonType defender : defenders) {
            if (defender != null) {
                multiplier *= CHART[attack.ordinal()][defender.ordinal()];
            }
        }
        return multiplier;
    }

    /**
     * Converts a Cobblemon type id ("fire", "fighting", ...) or a localized
     * English/Spanish type name into this enum.
     */
    public static PokemonType fromId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = TextUtils.normalize(value);
        for (PokemonType type : values()) {
            if (TextUtils.normalize(type.id).equals(normalized)
                || TextUtils.normalize(type.displayNameEn).equals(normalized)
                || TextUtils.normalize(type.displayNameEs).equals(normalized)) {
                return type;
            }
        }
        return null;
    }

    public static String formatMultiplier(double effectiveness) {
        if (effectiveness <= 0.0D) {
            return "0x";
        }
        if (Math.abs(effectiveness - 1.0D) < 0.001D) {
            return "1x";
        }
        if (effectiveness >= 4.0D) {
            return "4x";
        }
        if (effectiveness >= 2.0D) {
            return "2x";
        }
        if (effectiveness <= 0.25D) {
            return "0.25x";
        }
        return "0.5x";
    }

    private static void set(PokemonType attack, PokemonType defend, double multiplier) {
        CHART[attack.ordinal()][defend.ordinal()] = multiplier;
    }
}
