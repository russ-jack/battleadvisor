package com.jackkai.battleadvisor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.logging.Logger;

/**
 * Loads competitive sets from JSON files (user-editable).
 * Falls back to bundled defaults if user file doesn't exist.
 * This allows users to customize sets without recompiling.
 */
public final class JsonSetLoader {
    private static final Logger LOGGER = Logger.getLogger(JsonSetLoader.class.getName());
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path configDir = null;
    private static Path vgcFile = null;
    private static Path singlesFile = null;
    private static Path eggMovesFile = null;

    private static Path getConfigDir() {
        if (configDir == null) {
            try {
                configDir = FabricLoader.getInstance().getConfigDir().resolve("battleadvisor");
            } catch (Throwable t) {
                // In tests, FabricLoader may not be available - use temp dir
                configDir = Path.of(System.getProperty("java.io.tmpdir"), "battleadvisor-test");
            }
        }
        return configDir;
    }

    private static Path getVgcFile() {
        if (vgcFile == null) vgcFile = getConfigDir().resolve("vgc_sets.json");
        return vgcFile;
    }

    private static Path getSinglesFile() {
        if (singlesFile == null) singlesFile = getConfigDir().resolve("singles_sets.json");
        return singlesFile;
    }

    private static Path getEggMovesFile() {
        if (eggMovesFile == null) eggMovesFile = getConfigDir().resolve("egg_moves.json");
        return eggMovesFile;
    }

    private static Map<String, List<VGCSetDatabase.VGCSet>> vgcCache = null;
    private static Map<String, List<CompetitiveSetDatabase.IdealSet>> singlesCache = null;
    private static Map<String, EggMoveDatabase.BreedingInfo> eggMovesCache = null;

    private JsonSetLoader() {}

    /**
     * Load VGC sets from JSON (or bundled default).
     */
    public static Map<String, List<VGCSetDatabase.VGCSet>> loadVgcSets() {
        if (vgcCache != null) return vgcCache;

        try {
            // Ensure config directory exists
            Files.createDirectories(getConfigDir());

            // Copy default if doesn't exist
            if (!Files.exists(getVgcFile())) {
                copyDefault("/assets/battleadvisor/data/vgc_sets.json", getVgcFile());
            }

            // Load from file
            String json = Files.readString(getVgcFile());
            Map<String, List<VGCSetDatabase.VGCSet>> loaded = GSON.fromJson(json,
                new TypeToken<Map<String, List<VGCSetDatabase.VGCSet>>>() {}.getType());

            if (loaded != null && !loaded.isEmpty()) {
                vgcCache = loaded;
                LOGGER.info("Loaded " + loaded.size() + " VGC sets from user JSON");
                return vgcCache;
            }
        } catch (Exception e) {
            LOGGER.warning("Failed to load VGC sets from JSON: " + e.getMessage());
        }

        // Fallback to hardcoded database
        LOGGER.info("Using bundled VGC sets database");
        return new HashMap<>(); // Empty = use VGCSetDatabase directly
    }

    /**
     * Load Singles sets from JSON (or bundled default).
     */
    public static Map<String, List<CompetitiveSetDatabase.IdealSet>> loadSinglesSets() {
        if (singlesCache != null) return singlesCache;

        try {
            Files.createDirectories(getConfigDir());

            if (!Files.exists(getSinglesFile())) {
                copyDefault("/assets/battleadvisor/data/singles_sets.json", getSinglesFile());
            }

            String json = Files.readString(getSinglesFile());
            Map<String, List<CompetitiveSetDatabase.IdealSet>> loaded = GSON.fromJson(json,
                new TypeToken<Map<String, List<CompetitiveSetDatabase.IdealSet>>>() {}.getType());

            if (loaded != null && !loaded.isEmpty()) {
                singlesCache = loaded;
                LOGGER.info("Loaded " + loaded.size() + " Singles sets from user JSON");
                return singlesCache;
            }
        } catch (Exception e) {
            LOGGER.warning("Failed to load Singles sets from JSON: " + e.getMessage());
        }

        return new HashMap<>();
    }

    /**
     * Load egg moves from JSON (or bundled default).
     */
    public static Map<String, EggMoveDatabase.BreedingInfo> loadEggMoves() {
        if (eggMovesCache != null) return eggMovesCache;

        try {
            Files.createDirectories(getConfigDir());

            if (!Files.exists(getEggMovesFile())) {
                copyDefault("/assets/battleadvisor/data/egg_moves.json", getEggMovesFile());
            }

            String json = Files.readString(getEggMovesFile());
            Map<String, EggMoveDatabase.BreedingInfo> loaded = GSON.fromJson(json,
                new TypeToken<Map<String, EggMoveDatabase.BreedingInfo>>() {}.getType());

            if (loaded != null && !loaded.isEmpty()) {
                eggMovesCache = loaded;
                LOGGER.info("Loaded " + loaded.size() + " egg move entries from user JSON");
                return eggMovesCache;
            }
        } catch (Exception e) {
            LOGGER.warning("Failed to load egg moves from JSON: " + e.getMessage());
        }

        return new HashMap<>();
    }

    /**
     * Copy default JSON from resources to config directory.
     */
    private static void copyDefault(String resourcePath, Path destination) {
        try (InputStream in = JsonSetLoader.class.getResourceAsStream(resourcePath)) {
            if (in != null) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.info("Copied default " + destination.getFileName() + " to config");
            } else {
                // Create empty template if no bundled default
                createEmptyTemplate(destination);
            }
        } catch (IOException e) {
            LOGGER.warning("Failed to copy default " + destination.getFileName() + ": " + e.getMessage());
        }
    }

    /**
     * Create empty JSON template for users to fill.
     */
    private static void createEmptyTemplate(Path destination) throws IOException {
        Map<String, Object> template = new LinkedHashMap<>();
        template.put("_comment", "Add your custom sets here. Format: species -> list of sets");
        template.put("_example", Map.of(
            "garchomp", List.of(Map.of(
                "setName", "Example Set",
                "nature", "Jolly",
                "ability", "Rough Skin",
                "item", "Life Orb",
                "moves", List.of("Earthquake", "Dragon Claw", "Swords Dance", "Protect")
            ))
        ));
        Files.writeString(destination, GSON.toJson(template));
    }

    /**
     * Reload all data (clears cache).
     */
    public static void reload() {
        vgcCache = null;
        singlesCache = null;
        eggMovesCache = null;
        LOGGER.info("Set cache cleared - will reload on next access");
    }

    /**
     * Get VGC sets for a species (JSON first, then hardcoded).
     * Safe for tests - falls back to hardcoded if JSON fails.
     */
    public static List<VGCSetDatabase.VGCSet> getVgcSets(String speciesId) {
        try {
            Map<String, List<VGCSetDatabase.VGCSet>> jsonSets = loadVgcSets();
            if (jsonSets.containsKey(speciesId.toLowerCase())) {
                return jsonSets.get(speciesId.toLowerCase());
            }
        } catch (Throwable t) {
            // Silently fall back to hardcoded database (safe for tests)
        }
        return VGCSetDatabase.getSets(speciesId);
    }

    /**
     * Get Singles sets for a species (JSON first, then hardcoded).
     * Safe for tests - falls back to hardcoded if JSON fails.
     */
    public static List<CompetitiveSetDatabase.IdealSet> getSinglesSets(String speciesId) {
        try {
            Map<String, List<CompetitiveSetDatabase.IdealSet>> jsonSets = loadSinglesSets();
            if (jsonSets.containsKey(speciesId.toLowerCase())) {
                return jsonSets.get(speciesId.toLowerCase());
            }
        } catch (Throwable t) {
            // Silently fall back to hardcoded database (safe for tests)
        }
        return CompetitiveSetDatabase.getSets(speciesId);
    }

    /**
     * Get egg moves for a species (JSON first, then hardcoded).
     * Safe for tests - falls back to hardcoded if JSON fails.
     */
    public static EggMoveDatabase.BreedingInfo getEggMoves(String speciesId) {
        try {
            Map<String, EggMoveDatabase.BreedingInfo> jsonSets = loadEggMoves();
            if (jsonSets.containsKey(speciesId.toLowerCase())) {
                return jsonSets.get(speciesId.toLowerCase());
            }
        } catch (Throwable t) {
            // Silently fall back to hardcoded database (safe for tests)
        }
        return EggMoveDatabase.getInfo(speciesId);
    }

    /**
     * Check if user has custom JSON files.
     */
    public static boolean hasCustomFiles() {
        return Files.exists(getVgcFile()) || Files.exists(getSinglesFile()) || Files.exists(getEggMovesFile());
    }

    /**
     * Get config directory path for user reference.
     */
    public static String getConfigPath() {
        return getConfigDir().toString();
    }
}
