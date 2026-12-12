package com.jackkai.battleadvisor;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A competitive set plus its derived stats.
 *
 * <p>The data comes from {@code /assets/battleadvisor/data/competitive_sets.json}.
 * Missing species fall back to a generated 252/252/4 spread based on their two
 * highest base stats, as required by the advisor's default assumptions.</p>
 *
 * <p>Diosesmon raises its level cap as trainers earn badges, so the set stores
 * its spread at a reference level (normally 100) but exposes
 * {@link #getStatsAtLevel(int)} to recompute the same EVs, IVs and nature at the
 * level of the current battle. That keeps gym and Battle Tower estimates useful
 * below the level cap.</p>
 */
public final class PokemonCompetitiveData {
    private static final Logger LOGGER = Logger.getLogger(PokemonCompetitiveData.class.getName());
    private static final String RESOURCE = "/assets/battleadvisor/data/competitive_sets.json";
    private static final Gson GSON = new Gson();
    private static final Object LOCK = new Object();
    private static volatile Map<String, PokemonCompetitiveData> registry = Map.of();
    private static volatile Map<String, List<PokemonCompetitiveData>> alternativeRegistry = Map.of();
    private static volatile boolean loaded;

    // Serialized fields
    public String species = "";
    public String displayName = "";
    public List<String> types = new ArrayList<>();
    public int level = 100;
    public String ability = "";
    public String item = "";
    public String nature = "serious";
    public Map<String, Integer> evs = new LinkedHashMap<>();
    public Map<String, Integer> ivs = new LinkedHashMap<>();
    public Map<String, Integer> baseStats = new LinkedHashMap<>();
    public List<String> moves = new ArrayList<>();
    public List<String> aliases = new ArrayList<>();
    public String setName = "";
    public String role = "";
    public String strategy = "";
    public String source = "";
    public String format = "";

    // Derived fields
    private transient List<PokemonType> typeList = List.of();
    private transient List<MoveData> moveList = List.of();
    private transient Map<String, Integer> finalStats = Map.of();

    public static void load() {
        if (loaded) {
            return;
        }
        synchronized (LOCK) {
            if (loaded) {
                return;
            }
            Map<String, PokemonCompetitiveData> map = new LinkedHashMap<>();
            try (InputStream input = PokemonCompetitiveData.class.getResourceAsStream(RESOURCE)) {
                if (input == null) {
                    LOGGER.severe("Missing competitive set resource: " + RESOURCE);
                } else {
                    try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                        JsonObject root = GSON.fromJson(reader, JsonObject.class);
                        JsonObject sets = root == null ? null : root.getAsJsonObject("sets");
                        if (sets != null) {
                            for (Map.Entry<String, JsonElement> entry : sets.entrySet()) {
                                PokemonCompetitiveData data = GSON.fromJson(entry.getValue(), PokemonCompetitiveData.class);
                                if (data == null) {
                                    continue;
                                }
                                data.species = TextUtils.defaultIfBlank(data.species, entry.getKey());
                                data.displayName = TextUtils.defaultIfBlank(data.displayName, data.species);
                                data.prepare();
                                map.put(TextUtils.normalize(entry.getKey()), data);
                                // Form-specific sets (Mega, Crowned, Single Strike)
                                // must not replace the base species fallback.
                                map.putIfAbsent(TextUtils.normalize(data.species), data);
                                map.putIfAbsent(TextUtils.normalize(data.displayName), data);
                                for (String alias : data.aliases) {
                                    map.putIfAbsent(TextUtils.normalize(alias), data);
                                }
                            }
                        }
                    }
                }
            } catch (Exception exception) {
                LOGGER.log(Level.SEVERE, "Could not load competitive sets", exception);
            }
            Map<String, List<PokemonCompetitiveData>> alternatives = new LinkedHashMap<>();
            for (PokemonCompetitiveData data : map.values()) {
                alternatives.computeIfAbsent(TextUtils.normalize(data.species), ignored -> new ArrayList<>()).add(data);
            }
            alternatives.replaceAll((ignored, values) -> List.copyOf(values));
            alternativeRegistry = Map.copyOf(alternatives);
            registry = Map.copyOf(map);
            loaded = true;
        }
    }

    public static PokemonCompetitiveData find(String speciesPath, String form) {
        load();
        if (TextUtils.nullOrBlank(speciesPath)) {
            return null;
        }
        String speciesKey = TextUtils.normalize(speciesPath);
        String formKey = TextUtils.normalize(form);
        List<String> candidates = new ArrayList<>();
        if (!formKey.isEmpty()) {
            candidates.add(speciesKey + formKey);
            candidates.add(formKey + speciesKey);
        }
        candidates.add(speciesKey);
        for (String candidate : candidates) {
            PokemonCompetitiveData data = registry.get(candidate);
            if (data != null) {
                return data;
            }
        }
        return null;
    }

    public static PokemonCompetitiveData findBySpecies(String species) {
        return find(species, null);
    }

    /** All imported alternatives for a species, ordered by source/format import priority. */
    public static List<PokemonCompetitiveData> alternatives(String speciesPath) {
        load();
        if (TextUtils.nullOrBlank(speciesPath)) {
            return List.of();
        }
        return alternativeRegistry.getOrDefault(TextUtils.normalize(speciesPath), List.of());
    }

    /**
     * Builds a usable synthetic set when the species is not in the JSON.
     * Top two base stats receive 252 EVs; a favorable nature is chosen.
     */
    public static PokemonCompetitiveData fallbackFor(PokemonView view) {
        PokemonCompetitiveData data = new PokemonCompetitiveData();
        data.species = TextUtils.defaultIfBlank(view.speciesId(), TextUtils.normalize(view.name()));
        data.displayName = TextUtils.defaultIfBlank(view.name(), data.species);
        data.level = Math.max(1, view.level());
        data.item = view.itemId();
        data.ability = view.ability();
        data.types = view.types().stream().map(PokemonType::getId).toList();
        data.baseStats = new LinkedHashMap<>(view.baseStats());
        if (data.baseStats.isEmpty()) {
            data.baseStats.putAll(deriveBaseStats(view));
        }
        for (String stat : STAT_KEYS) {
            data.ivs.put(stat, 31);
            data.evs.put(stat, 0);
        }

        List<Map.Entry<String, Integer>> ranked = data.baseStats.entrySet().stream()
            .filter(entry -> !"hp".equals(normalizeStatKey(entry.getKey())))
            .sorted((left, right) -> Integer.compare(right.getValue(), left.getValue()))
            .toList();
        if (ranked.size() >= 2) {
            data.evs.put(normalizeStatKey(ranked.get(0).getKey()), 252);
            data.evs.put(normalizeStatKey(ranked.get(1).getKey()), 252);
            data.evs.put("hp", 4);
            data.nature = favorableNature(normalizeStatKey(ranked.get(0).getKey()));
        } else {
            data.evs.put("hp", 252);
            data.evs.put("atk", 252);
            data.evs.put("spe", 4);
            data.nature = "adamant";
        }
        data.moves = view.moves().stream().map(MoveData::id).toList();
        data.prepare();
        return data;
    }

    public void prepare() {
        typeList = new ArrayList<>();
        for (String type : types) {
            PokemonType parsed = PokemonType.fromId(type);
            if (parsed != null) {
                typeList.add(parsed);
            }
        }
        if (typeList.isEmpty()) {
            typeList = List.of(PokemonType.NORMAL);
        }
        typeList = List.copyOf(typeList);

        List<MoveData> resolvedMoves = new ArrayList<>();
        for (String move : moves) {
            // Sets can mention moves that are not in the local table (new Gen 9
            // moves, datapack moves, Spanish names). Resolve them through
            // Cobblemon before falling back to a marked estimate.
            MoveData resolved = MoveResolver.resolve(move);
            resolvedMoves.add(resolved == null ? MoveData.unknown(move) : resolved);
        }
        moveList = List.copyOf(resolvedMoves);

        // Normalize the maps so callers can always use hp/atk/def/spa/spd/spe.
        evs = normalizeStatMap(evs, 0);
        ivs = normalizeStatMap(ivs, 31);
        baseStats = normalizeStatMap(baseStats, 100);
        finalStats = computeStats(level);
    }

    private Map<String, Integer> computeStats(int battleLevel) {
        int effectiveLevel = clampLevel(battleLevel);
        Map<String, Integer> stats = new LinkedHashMap<>();
        int hpBase = baseStats.getOrDefault("hp", 100);
        stats.put("hp", (int) Math.floor(((2 * hpBase + ivs.getOrDefault("hp", 31) + evs.getOrDefault("hp", 0) / 4.0) * effectiveLevel) / 100.0) + effectiveLevel + 10);
        for (String stat : List.of("atk", "def", "spa", "spd", "spe")) {
            int base = baseStats.getOrDefault(stat, 100);
            double raw = Math.floor(((2 * base + ivs.getOrDefault(stat, 31) + evs.getOrDefault(stat, 0) / 4.0) * effectiveLevel) / 100.0) + 5.0;
            stats.put(stat, (int) Math.floor(raw * natureMultiplier(stat)));
        }
        return Map.copyOf(stats);
    }

    public int getStat(String stat) {
        return finalStats.getOrDefault(normalizeStatKey(stat), 1);
    }

    /**
     * Recomputes the set at the level of the current battle. Diosesmon's gym
     * caps and Battle Tower floors use levels far below 100, so using the
     * level-100 table there would overestimate every opponent stat.
     */
    public Map<String, Integer> getStatsAtLevel(int battleLevel) {
        return computeStats(battleLevel);
    }

    public int getSpeedAtLevel(int battleLevel) {
        return getStatsAtLevel(battleLevel).getOrDefault("spe", 1);
    }

    /** Worst-case speed: 252 EVs, 31 IVs and a positive nature. */
    public int getMaxSpeedAtLevel(int battleLevel) {
        int effectiveLevel = clampLevel(battleLevel);
        int base = baseStats.getOrDefault("spe", 100);
        double raw = Math.floor(((2 * base + 31 + 63) * effectiveLevel) / 100.0) + 5.0;
        return (int) Math.floor(raw * 1.1D);
    }

    /** 252 EVs and 31 IVs with a neutral nature. */
    public int getNeutralMaxSpeedAtLevel(int battleLevel) {
        int effectiveLevel = clampLevel(battleLevel);
        int base = baseStats.getOrDefault("spe", 100);
        double raw = Math.floor(((2 * base + 31 + 63) * effectiveLevel) / 100.0) + 5.0;
        return (int) Math.floor(raw);
    }

    public int getUninvestedNeutralSpeedAtLevel(int battleLevel) {
        int effectiveLevel = clampLevel(battleLevel);
        int base = baseStats.getOrDefault("spe", 100);
        double raw = Math.floor(((2 * base + 31) * effectiveLevel) / 100.0) + 5.0;
        return (int) Math.floor(raw);
    }

    public int getScarfSpeedAtLevel(int battleLevel) {
        return (int) Math.floor(getMaxSpeedAtLevel(battleLevel) * 1.5D);
    }

    public int getMaxSpeed() {
        return getMaxSpeedAtLevel(level);
    }

    public int getNeutralMaxSpeed() {
        return getNeutralMaxSpeedAtLevel(level);
    }

    public int getUninvestedNeutralSpeed() {
        return getUninvestedNeutralSpeedAtLevel(level);
    }

    public int getScarfSpeed() {
        return getScarfSpeedAtLevel(level);
    }

    private static int clampLevel(int battleLevel) {
        return Math.max(1, Math.min(100, battleLevel));
    }

    public double natureMultiplier(String stat) {
        String key = normalizeStatKey(stat);
        String natureKey = TextUtils.normalize(nature);
        String increased = switch (natureKey) {
            case "lonely", "adamant", "naughty", "brave" -> "atk";
            case "bold", "impish", "lax", "relaxed" -> "def";
            case "modest", "mild", "rash", "quiet" -> "spa";
            case "calm", "gentle", "careful", "sassy" -> "spd";
            case "timid", "hasty", "jolly", "naive" -> "spe";
            default -> "";
        };
        String decreased = switch (natureKey) {
            case "bold", "modest", "calm", "timid" -> "atk";
            case "lonely", "mild", "gentle", "hasty" -> "def";
            case "adamant", "impish", "careful", "jolly" -> "spa";
            case "naughty", "lax", "rash", "naive" -> "spd";
            case "brave", "relaxed", "quiet", "sassy" -> "spe";
            default -> "";
        };
        if (key.equals(increased)) {
            return 1.1D;
        }
        if (key.equals(decreased)) {
            return 0.9D;
        }
        return 1.0D;
    }

    public List<PokemonType> getTypeList() {
        return typeList;
    }

    public List<MoveData> getMoveList() {
        return moveList;
    }

    public Map<String, Integer> getStats() {
        return finalStats;
    }

    public static String normalizeStatKey(String stat) {
        String key = TextUtils.normalize(stat);
        return switch (key) {
            case "hp" -> "hp";
            case "atk", "attack" -> "atk";
            case "def", "defence", "defense" -> "def";
            case "spa", "specialattack" -> "spa";
            case "spd", "specialdefence", "specialdefense" -> "spd";
            case "spe", "speed" -> "spe";
            default -> key;
        };
    }

    private static Map<String, Integer> normalizeStatMap(Map<String, Integer> source, int fallback) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String stat : STAT_KEYS) {
            result.put(stat, fallback);
        }
        if (source != null) {
            for (Map.Entry<String, Integer> entry : source.entrySet()) {
                String key = normalizeStatKey(entry.getKey());
                if (result.containsKey(key) && entry.getValue() != null) {
                    result.put(key, entry.getValue());
                }
            }
        }
        return result;
    }

    private static String favorableNature(String bestStat) {
        return switch (bestStat) {
            case "atk" -> "adamant";
            case "def" -> "bold";
            case "spa" -> "modest";
            case "spd" -> "calm";
            case "spe" -> "timid";
            default -> "serious";
        };
    }

    private static Map<String, Integer> deriveBaseStats(PokemonView view) {
        Map<String, Integer> derived = new LinkedHashMap<>();
        derived.put("hp", Math.max(1, (int) Math.round((view.maxHp() - 204) / 2.0)));
        derived.put("atk", deriveBase(view.attack()));
        derived.put("def", deriveBase(view.defence()));
        derived.put("spa", deriveBase(view.specialAttack()));
        derived.put("spd", deriveBase(view.specialDefence()));
        derived.put("spe", deriveBase(view.speed()));
        return derived;
    }

    private static int deriveBase(int stat) {
        return Math.max(1, (int) Math.round((stat - 99) / 2.0));
    }

    private static final List<String> STAT_KEYS = List.of("hp", "atk", "def", "spa", "spd", "spe");

    @Override
    public String toString() {
        return "PokemonCompetitiveData{" + species + ", level=" + level + ", types=" + typeList + '}';
    }

    public String strategyEs() {
        return TextUtils.defaultIfBlank(strategy, "");
    }

    public String roleEs() {
        return TextUtils.defaultIfBlank(role, "");
    }

    public String sourceLabelEs() {
        if (TextUtils.nullOrBlank(source)) {
            return "";
        }
        String details = TextUtils.defaultIfBlank(format, "");
        if (!TextUtils.nullOrBlank(setName)) {
            details += (details.isEmpty() ? "" : " · ") + setName;
        }
        return source + (details.isEmpty() ? "" : " · " + details);
    }

    /** Spanish display helper used by the HUD. */
    public String displayName(boolean spanish) {
        return spanish ? TextUtils.defaultIfBlank(displayName, species) : TextUtils.defaultIfBlank(displayName, species);
    }

    /** Returns the first available localized name for debugging/tests. */
    public String key() {
        return TextUtils.normalize(species).toLowerCase(Locale.ROOT);
    }
}
