package com.jackkai.battleadvisor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Opt-in, local-only aggregate knowledge learned from observed raid/battle actions. */
public final class LearningStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static LearningStore instance;

    private final Path file;
    private final Map<String, Map<String, Integer>> moves = new ConcurrentHashMap<>();
    private final Map<String, Integer> switches = new ConcurrentHashMap<>();
    private volatile boolean enabled;
    private int pendingChanges;

    LearningStore(Path file) {
        this.file = file;
    }

    public static synchronized LearningStore getInstance() {
        if (instance == null) {
            Path file;
            try {
                file = FabricLoader.getInstance().getConfigDir()
                    .resolve("battleadvisor").resolve("learning.json");
            } catch (Throwable ignored) {
                // Unit tests and lightweight engine usage have no Fabric config dir.
                file = Path.of("config", "battleadvisor", "learning.json");
            }
            instance = new LearningStore(file);
            instance.load();
        }
        return instance;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            save();
        }
    }

    public void recordMove(String species, String rawMove) {
        if (!enabled || TextUtils.nullOrBlank(species) || TextUtils.nullOrBlank(rawMove)) {
            return;
        }
        MoveData resolved = MoveResolver.resolve(rawMove);
        String moveId = resolved == null ? TextUtils.normalize(rawMove) : resolved.id();
        if (moveId.isEmpty()) {
            return;
        }
        String key = TextUtils.normalize(species);
        moves.computeIfAbsent(key, ignored -> new ConcurrentHashMap<>())
            .merge(moveId, 1, Integer::sum);
        markChanged();
    }

    public void recordSwitch(String fromSpecies, String toSpecies) {
        if (!enabled || TextUtils.nullOrBlank(fromSpecies) || TextUtils.nullOrBlank(toSpecies)) {
            return;
        }
        String from = TextUtils.normalize(fromSpecies);
        String to = TextUtils.normalize(toSpecies);
        if (from.isEmpty() || to.isEmpty() || from.equals(to)) {
            return;
        }
        switches.merge(from + ">" + to, 1, Integer::sum);
        markChanged();
    }

    public int moveCount(String species, String moveId) {
        return moves.getOrDefault(TextUtils.normalize(species), Map.of())
            .getOrDefault(TextUtils.normalize(moveId), 0);
    }

    public int switchCount(String fromSpecies, String toSpecies) {
        return switches.getOrDefault(TextUtils.normalize(fromSpecies) + ">" + TextUtils.normalize(toSpecies), 0);
    }

    /** Small empirical prior, deliberately bounded below damage-based scoring. */
    public double movePredictionBonus(String species, String moveId) {
        if (!enabled) {
            return 0.0D;
        }
        Map<String, Integer> speciesMoves = moves.get(TextUtils.normalize(species));
        if (speciesMoves == null || speciesMoves.isEmpty()) {
            return 0.0D;
        }
        int total = speciesMoves.values().stream().mapToInt(Integer::intValue).sum();
        int count = speciesMoves.getOrDefault(TextUtils.normalize(moveId), 0);
        return 20.0D * (count + 1.0D) / (total + 4.0D);
    }

    public double switchPredictionBonus(String fromSpecies, String toSpecies) {
        return enabled ? Math.min(2.0D, switchCount(fromSpecies, toSpecies) * 0.25D) : 0.0D;
    }

    public boolean hasSpeciesData(String species) {
        return enabled && moves.containsKey(TextUtils.normalize(species));
    }

    private synchronized void markChanged() {
        pendingChanges++;
        if (pendingChanges >= 4) {
            save();
        }
    }

    public final synchronized void load() {
        moves.clear();
        switches.clear();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Data data = GSON.fromJson(reader, Data.class);
            if (data != null) {
                if (data.moves != null) {
                    data.moves.forEach((species, values) -> moves.put(species, new ConcurrentHashMap<>(values)));
                }
                if (data.switches != null) {
                    switches.putAll(data.switches);
                }
            }
        } catch (Exception ignored) {
            // A corrupt optional learning file must never block the client.
        }
    }

    public final synchronized void save() {
        if (pendingChanges == 0 && !Files.isRegularFile(file)) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            Data data = new Data();
            data.moves = new LinkedHashMap<>(moves);
            data.switches = new LinkedHashMap<>(switches);
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                GSON.toJson(data, writer);
            }
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            pendingChanges = 0;
        } catch (Exception ignored) {
            // Learning is optional and must never break battle rendering.
        }
    }

    private static final class Data {
        private Map<String, Map<String, Integer>> moves = new LinkedHashMap<>();
        private Map<String, Integer> switches = new LinkedHashMap<>();
    }
}
