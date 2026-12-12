package com.jackkai.battleadvisor;

import java.util.List;

/**
 * Immutable data needed to estimate one move. Cobblemon's own move objects are
 * converted into this type at the boundary, which keeps the tactical engine
 * independent from Minecraft classes and easy to test.
 */
public record MoveData(
    String id,
    String displayName,
    String displayNameEs,
    PokemonType type,
    Category category,
    int power,
    int accuracy,
    int priority,
    List<String> aliases,
    boolean estimated,
    int currentPp,
    int maxPp
) {
    public enum Category {
        PHYSICAL,
        SPECIAL,
        STATUS;

        public static Category fromId(String value) {
            String normalized = TextUtils.normalize(value);
            if (normalized.contains("physical") || normalized.contains("fisico")) {
                return PHYSICAL;
            }
            if (normalized.contains("special") || normalized.contains("especial")) {
                return SPECIAL;
            }
            return STATUS;
        }
    }

    public MoveData {
        id = TextUtils.normalize(id);
        displayName = TextUtils.defaultIfBlank(displayName, id);
        displayNameEs = TextUtils.defaultIfBlank(displayNameEs, displayName);
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
    }

    /** Backwards-compatible constructor for curated moves with known data. */
    public MoveData(
        String id,
        String displayName,
        String displayNameEs,
        PokemonType type,
        Category category,
        int power,
        int accuracy,
        int priority,
        List<String> aliases
    ) {
        this(id, displayName, displayNameEs, type, category, power, accuracy, priority, aliases, false, -1, -1);
    }

    /** Backwards-compatible constructor with the estimated flag. */
    public MoveData(
        String id,
        String displayName,
        String displayNameEs,
        PokemonType type,
        Category category,
        int power,
        int accuracy,
        int priority,
        List<String> aliases,
        boolean estimated
    ) {
        this(id, displayName, displayNameEs, type, category, power, accuracy, priority, aliases, estimated, -1, -1);
    }

    public MoveData withPp(int current, int max) {
        return new MoveData(
            id, displayName, displayNameEs, type, category, power, accuracy, priority,
            aliases, estimated, Math.max(-1, current), Math.max(-1, max)
        );
    }

    public boolean hasPpData() {
        return maxPp > 0;
    }

    public boolean isUsable() {
        return currentPp != 0;
    }

    public boolean isDamaging() {
        return category != Category.STATUS && power > 0;
    }

    public boolean isPhysical() {
        return category == Category.PHYSICAL;
    }

    public boolean hasKnownType() {
        return type != null;
    }

    public String nameFor(boolean spanish) {
        return spanish ? displayNameEs : displayName;
    }

    public static MoveData status(String id, String en, String es, PokemonType type, String... aliases) {
        return new MoveData(id, en, es, type, Category.STATUS, 0, -1, 0, List.of(aliases));
    }

    public static MoveData physical(String id, String en, String es, PokemonType type, int power, int accuracy, int priority, String... aliases) {
        return new MoveData(id, en, es, type, Category.PHYSICAL, power, accuracy, priority, List.of(aliases));
    }

    public static MoveData special(String id, String en, String es, PokemonType type, int power, int accuracy, int priority, String... aliases) {
        return new MoveData(id, en, es, type, Category.SPECIAL, power, accuracy, priority, List.of(aliases));
    }

    /**
     * Assumed STAB used when the opponent species has no curated set. It keeps
     * the OHKO/threat analysis useful without pretending the move was revealed:
     * {@link #estimated()} is true and the HUD labels the rival as {@code SET ?}.
     */
    public static MoveData assumed(String id, String name, PokemonType type, Category category) {
        return new MoveData(id, name, name, type, category, 80, 100, 0, List.of(name), true);
    }

    /**
     * Fallback for a move that neither the local dictionary nor Cobblemon's
     * registry could resolve (custom moves, unknown translations, addons).
     *
     * <p>The engine still has to show something tactical, so the estimate
     * assumes a neutral type, 80 base power and a physical category. The HUD
     * marks it with {@code TIPO ?} and {@code ~} percentages so the guess is
     * never mistaken for exact data.</p>
     */
    public static MoveData unknown(String rawName) {
        String name = BattleLogParser.cleanMoveName(rawName);
        if (TextUtils.nullOrBlank(name)) {
            name = "Movimiento ?";
        }
        return new MoveData(name, name, name, null, Category.PHYSICAL, 80, 100, 0, List.of(name), true);
    }
}
