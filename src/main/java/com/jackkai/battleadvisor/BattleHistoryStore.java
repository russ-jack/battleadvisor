package com.jackkai.battleadvisor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Persistent battle history and usage statistics.
 * Tracks wins, losses, and Pokemon usage across sessions.
 */
public final class BattleHistoryStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("battleadvisor").resolve("history.json");

    private static BattleHistoryStore INSTANCE;

    public record BattleRecord(
        long timestamp,
        String opponentName,
        boolean victory,
        String score,  // e.g. "3-0", "2-1"
        List<String> teamUsed,
        String format
    ) {}

    public static final class PokemonStats {
        public int battles = 0;
        public int wins = 0;
        public int losses = 0;
        public long lastUsed = 0;

        public double winrate() {
            return battles == 0 ? 0 : (double) wins / battles;
        }
    }

    private final List<BattleRecord> history = new ArrayList<>();
    private final Map<String, PokemonStats> pokemonUsage = new ConcurrentHashMap<>();
    private int totalBattles = 0;
    private int totalWins = 0;
    private int currentStreak = 0;
    private int bestStreak = 0;

    private BattleHistoryStore() {
        load();
    }

    public static BattleHistoryStore get() {
        if (INSTANCE == null) {
            INSTANCE = new BattleHistoryStore();
        }
        return INSTANCE;
    }

    public void recordBattle(String opponentName, boolean victory, String score,
                             List<String> teamUsed, String format) {
        BattleRecord record = new BattleRecord(
            System.currentTimeMillis(), opponentName, victory, score, teamUsed, format
        );
        history.add(0, record); // Most recent first

        // Keep only last 100 battles
        while (history.size() > 100) {
            history.remove(history.size() - 1);
        }

        // Update stats
        totalBattles++;
        if (victory) {
            totalWins++;
            currentStreak++;
            bestStreak = Math.max(bestStreak, currentStreak);
        } else {
            currentStreak = 0;
        }

        // Update Pokemon usage
        for (String species : teamUsed) {
            PokemonStats stats = pokemonUsage.computeIfAbsent(species, k -> new PokemonStats());
            stats.battles++;
            if (victory) stats.wins++; else stats.losses++;
            stats.lastUsed = System.currentTimeMillis();
        }

        save();
    }

    public List<BattleRecord> getRecentBattles(int count) {
        return history.stream().limit(count).collect(Collectors.toList());
    }

    public List<Map.Entry<String, PokemonStats>> getMostUsed(int count) {
        return pokemonUsage.entrySet().stream()
            .sorted(Comparator.comparingInt((Map.Entry<String, PokemonStats> e) -> e.getValue().battles).reversed())
            .limit(count)
            .collect(Collectors.toList());
    }

    public List<Map.Entry<String, PokemonStats>> getBestWinrate(int minBattles, int count) {
        return pokemonUsage.entrySet().stream()
            .filter(e -> e.getValue().battles >= minBattles)
            .sorted(Comparator.comparingDouble((Map.Entry<String, PokemonStats> e) -> e.getValue().winrate()).reversed())
            .limit(count)
            .collect(Collectors.toList());
    }

    public double getOverallWinrate() {
        return totalBattles == 0 ? 0 : (double) totalWins / totalBattles;
    }

    public int getTotalBattles() { return totalBattles; }
    public int getTotalWins() { return totalWins; }
    public int getCurrentStreak() { return currentStreak; }
    public int getBestStreak() { return bestStreak; }

    public PokemonStats getStatsFor(String species) {
        return pokemonUsage.getOrDefault(species, new PokemonStats());
    }

    public void clearHistory() {
        history.clear();
        pokemonUsage.clear();
        totalBattles = 0;
        totalWins = 0;
        currentStreak = 0;
        bestStreak = 0;
        save();
    }

    private void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("history", history);
            data.put("pokemonUsage", pokemonUsage);
            data.put("totalBattles", totalBattles);
            data.put("totalWins", totalWins);
            data.put("currentStreak", currentStreak);
            data.put("bestStreak", bestStreak);
            Files.writeString(FILE, GSON.toJson(data));
        } catch (IOException e) {
            // Silently fail - not critical
        }
    }

    @SuppressWarnings("unchecked")
    private void load() {
        try {
            if (!Files.isRegularFile(FILE)) return;
            String json = Files.readString(FILE);
            Map<String, Object> data = GSON.fromJson(json, new TypeToken<Map<String, Object>>() {}.getType());
            if (data == null) return;

            if (data.containsKey("history")) {
                List<BattleRecord> loaded = GSON.fromJson(GSON.toJson(data.get("history")),
                    new TypeToken<List<BattleRecord>>() {}.getType());
                if (loaded != null) history.addAll(loaded);
            }
            if (data.containsKey("pokemonUsage")) {
                Map<String, PokemonStats> loaded = GSON.fromJson(GSON.toJson(data.get("pokemonUsage")),
                    new TypeToken<Map<String, PokemonStats>>() {}.getType());
                if (loaded != null) pokemonUsage.putAll(loaded);
            }
            totalBattles = ((Number) data.getOrDefault("totalBattles", 0)).intValue();
            totalWins = ((Number) data.getOrDefault("totalWins", 0)).intValue();
            currentStreak = ((Number) data.getOrDefault("currentStreak", 0)).intValue();
            bestStreak = ((Number) data.getOrDefault("bestStreak", 0)).intValue();
        } catch (Exception e) {
            // Start fresh on error
        }
    }
}
