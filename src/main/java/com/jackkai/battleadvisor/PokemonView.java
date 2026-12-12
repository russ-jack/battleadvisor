package com.jackkai.battleadvisor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A snapshot of one Pokémon as seen by the client. It deliberately contains no
 * Minecraft or Cobblemon types so the tactical engine can be unit tested.
 */
public final class PokemonView {
    private final String name;
    private final String speciesId;
    private final String form;
    private final List<PokemonType> types;
    private final int level;
    private final int currentHp;
    private final int maxHp;
    private final double hpPercent;
    private final int attack;
    private final int defence;
    private final int specialAttack;
    private final int specialDefence;
    private final int speed;
    private final Map<String, Integer> boosts;
    private final String status;
    private final String itemId;
    private final String itemName;
    private final String ability;
    private final List<MoveData> moves;
    private final boolean playerSide;
    private final Map<String, Integer> baseStats;
    private final Map<String, Integer> ivs;
    private final Map<String, Integer> evs;
    private final String nature;
    private final boolean setKnown;
    private final String storageLocation;

    private PokemonView(Builder builder) {
        this.name = TextUtils.defaultIfBlank(builder.name, "?");
        this.speciesId = TextUtils.defaultIfBlank(builder.speciesId, this.name);
        this.form = builder.form == null ? "" : builder.form;
        this.types = builder.types == null || builder.types.isEmpty() ? List.of(PokemonType.NORMAL) : List.copyOf(builder.types);
        this.level = Math.max(1, builder.level);
        this.maxHp = Math.max(1, builder.maxHp);
        this.currentHp = Math.max(0, Math.min(builder.currentHp, this.maxHp));
        this.hpPercent = builder.hpPercent > 0.0D
            ? Math.max(0.0D, Math.min(1.0D, builder.hpPercent))
            : (double) this.currentHp / this.maxHp;
        this.attack = Math.max(1, builder.attack);
        this.defence = Math.max(1, builder.defence);
        this.specialAttack = Math.max(1, builder.specialAttack);
        this.specialDefence = Math.max(1, builder.specialDefence);
        this.speed = Math.max(1, builder.speed);
        this.boosts = normalizeBoosts(builder.boosts);
        this.status = TextUtils.normalize(builder.status);
        this.itemId = TextUtils.normalize(builder.itemId);
        this.itemName = TextUtils.defaultIfBlank(builder.itemName, ItemDatabase.display(this.itemId));
        this.ability = builder.ability == null ? "" : builder.ability;
        this.moves = builder.moves == null ? List.of() : List.copyOf(builder.moves);
        this.playerSide = builder.playerSide;
        this.baseStats = builder.baseStats == null ? Map.of() : Map.copyOf(builder.baseStats);
        this.ivs = builder.ivs == null ? Map.of() : Map.copyOf(builder.ivs);
        this.evs = builder.evs == null ? Map.of() : Map.copyOf(builder.evs);
        this.nature = TextUtils.defaultIfBlank(builder.nature, "hardy");
        this.setKnown = builder.setKnown;
        this.storageLocation = TextUtils.defaultIfBlank(builder.storageLocation, "");
    }

    public static Builder builder() {
        return new Builder();
    }

    public String name() {
        return name;
    }

    public String speciesId() {
        return speciesId;
    }

    public String form() {
        return form;
    }

    public List<PokemonType> types() {
        return types;
    }

    public int level() {
        return level;
    }

    public int currentHp() {
        return currentHp;
    }

    public int maxHp() {
        return maxHp;
    }

    public double hpPercent() {
        return hpPercent;
    }

    public int attack() {
        return attack;
    }

    public int defence() {
        return defence;
    }

    public int specialAttack() {
        return specialAttack;
    }

    public int specialDefence() {
        return specialDefence;
    }

    public int speed() {
        return speed;
    }

    public Map<String, Integer> boosts() {
        return boosts;
    }

    public String status() {
        return status;
    }

    public String itemId() {
        return itemId;
    }

    public String itemName() {
        return itemName;
    }

    public String ability() {
        return ability;
    }

    public List<MoveData> moves() {
        return moves;
    }

    public boolean playerSide() {
        return playerSide;
    }

    public Map<String, Integer> baseStats() {
        return baseStats;
    }

    public Map<String, Integer> ivs() {
        return ivs;
    }

    public Map<String, Integer> evs() {
        return evs;
    }

    public String nature() {
        return nature;
    }

    public double ivPercent() {
        if (ivs.isEmpty()) return 0.0;
        int sum = ivs.values().stream().mapToInt(Integer::intValue).sum();
        return sum / 186.0; // 6 stats * 31 max = 186
    }

    /** False when the HUD had to assume the opponent's set. */
    public boolean hasKnownSet() {
        return setKnown;
    }

    /** Party/PC location such as C3-H12 (box 3, slot 12), or empty in battle. */
    public String storageLocation() {
        return storageLocation;
    }

    public boolean alive() {
        return currentHp > 0;
    }

    public int speedWithModifiers() {
        double value = speed * stageMultiplier("spe");
        if (ItemDatabase.is(itemId, "choicescarf")) {
            value *= 1.5D;
        }
        if ("par".equals(status) || "paralysis".equals(status)) {
            value *= 0.5D;
        }
        return Math.max(1, (int) Math.floor(value));
    }

    public int attackWithModifiers(MoveData.Category category) {
        int base = category == MoveData.Category.PHYSICAL ? attack : specialAttack;
        double value = base * stageMultiplier(category == MoveData.Category.PHYSICAL ? "atk" : "spa");
        if (category == MoveData.Category.PHYSICAL && ("brn".equals(status) || "burn".equals(status))) {
            value *= 0.5D;
        }
        return Math.max(1, (int) Math.floor(value));
    }

    public int defenceWithModifiers(MoveData.Category category) {
        int base = category == MoveData.Category.PHYSICAL ? defence : specialDefence;
        double value = base * stageMultiplier(category == MoveData.Category.PHYSICAL ? "def" : "spd");
        if (category == MoveData.Category.SPECIAL && ItemDatabase.is(itemId, "assaultvest")) {
            value *= 1.5D;
        }
        if (ItemDatabase.is(itemId, "eviolite")) {
            value *= 1.5D;
        }
        return Math.max(1, (int) Math.floor(value));
    }

    public double stageMultiplier(String stat) {
        int stage = boosts.getOrDefault(TextUtils.normalize(stat), 0);
        stage = Math.max(-6, Math.min(6, stage));
        return stage >= 0 ? (2.0D + stage) / 2.0D : 2.0D / (2.0D - stage);
    }

    public double effectivenessOf(PokemonType attack) {
        return PokemonType.effectivenessAgainst(attack, types);
    }

    /** Best offensive type multiplier across the four moves. */
    public double bestOffensiveEffectiveness(PokemonView defender) {
        double best = 0.0D;
        for (MoveData move : moves) {
            if (move.isDamaging()) {
                best = Math.max(best, defender.effectivenessOf(move.type()));
            }
        }
        return best;
    }

    public boolean hasSuperEffectiveMove(PokemonView defender, double threshold) {
        for (MoveData move : moves) {
            if (move.isDamaging() && defender.effectivenessOf(move.type()) >= threshold) {
                return true;
            }
        }
        return false;
    }

    public String boostSummary() {
        StringBuilder builder = new StringBuilder();
        for (String stat : List.of("atk", "def", "spa", "spd", "spe")) {
            int stage = boosts.getOrDefault(stat, 0);
            if (stage != 0) {
                builder.append(stat).append(stage > 0 ? "+" : "").append(stage).append(' ');
            }
        }
        return builder.toString().trim();
    }

    public static String normalizeStat(String stat) {
        return PokemonCompetitiveData.normalizeStatKey(stat);
    }

    private static Map<String, Integer> normalizeBoosts(Map<String, Integer> source) {
        Map<String, Integer> result = new LinkedHashMap<>();
        if (source == null) {
            return Map.of();
        }
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            if (entry.getValue() == null || entry.getValue() == 0) {
                continue;
            }
            result.put(normalizeStat(entry.getKey()), entry.getValue());
        }
        return Map.copyOf(result);
    }

    public static final class Builder {
        private String name;
        private String speciesId;
        private String form = "";
        private List<PokemonType> types = List.of();
        private int level = 100;
        private int currentHp;
        private int maxHp = 1;
        private double hpPercent;
        private int attack = 100;
        private int defence = 100;
        private int specialAttack = 100;
        private int specialDefence = 100;
        private int speed = 100;
        private Map<String, Integer> boosts = Map.of();
        private String status = "";
        private String itemId = "";
        private String itemName = "";
        private String ability = "";
        private List<MoveData> moves = List.of();
        private boolean playerSide;
        private Map<String, Integer> baseStats = Map.of();
        private Map<String, Integer> ivs = Map.of();
        private Map<String, Integer> evs = Map.of();
        private String nature = "hardy";
        private boolean setKnown = true;
        private String storageLocation = "";

        public Builder name(String value) {
            this.name = value;
            return this;
        }

        public Builder speciesId(String value) {
            this.speciesId = value;
            return this;
        }

        public Builder form(String value) {
            this.form = value;
            return this;
        }

        public Builder types(List<PokemonType> value) {
            this.types = value;
            return this;
        }

        public Builder level(int value) {
            this.level = value;
            return this;
        }

        public Builder currentHp(int value) {
            this.currentHp = value;
            return this;
        }

        public Builder maxHp(int value) {
            this.maxHp = value;
            return this;
        }

        public Builder hpPercent(double value) {
            this.hpPercent = value;
            return this;
        }

        public Builder attack(int value) {
            this.attack = value;
            return this;
        }

        public Builder defence(int value) {
            this.defence = value;
            return this;
        }

        public Builder specialAttack(int value) {
            this.specialAttack = value;
            return this;
        }

        public Builder specialDefence(int value) {
            this.specialDefence = value;
            return this;
        }

        public Builder speed(int value) {
            this.speed = value;
            return this;
        }

        public Builder boosts(Map<String, Integer> value) {
            this.boosts = value;
            return this;
        }

        public Builder status(String value) {
            this.status = value;
            return this;
        }

        public Builder itemId(String value) {
            this.itemId = value;
            return this;
        }

        public Builder itemName(String value) {
            this.itemName = value;
            return this;
        }

        public Builder ability(String value) {
            this.ability = value;
            return this;
        }

        public Builder moves(List<MoveData> value) {
            this.moves = value;
            return this;
        }

        public Builder playerSide(boolean value) {
            this.playerSide = value;
            return this;
        }

        public Builder baseStats(Map<String, Integer> value) {
            this.baseStats = value;
            return this;
        }

        public Builder ivs(Map<String, Integer> value) {
            this.ivs = value;
            return this;
        }

        public Builder evs(Map<String, Integer> value) {
            this.evs = value;
            return this;
        }

        public Builder nature(String value) {
            this.nature = value;
            return this;
        }

        public Builder setKnown(boolean value) {
            this.setKnown = value;
            return this;
        }

        public Builder storageLocation(String value) {
            this.storageLocation = value;
            return this;
        }

        public PokemonView build() {
            return new PokemonView(this);
        }
    }
}
