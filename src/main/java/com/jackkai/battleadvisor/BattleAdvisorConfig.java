package com.jackkai.battleadvisor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Small JSON configuration for the client HUD.
 *
 * <p>Saved as {@code config/battleadvisor.json}. Every field is optional when
 * reading, so configs from older versions keep working. Invalid values are
 * clamped instead of crashing the client.</p>
 */
public final class BattleAdvisorConfig {
    private static final Logger LOGGER = Logger.getLogger(BattleAdvisorConfig.class.getName());
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("battleadvisor.json");
    private static BattleAdvisorConfig instance;

    // Core HUD
    public boolean hudEnabled = true;
    /** TOP_CENTER, TOP_LEFT, TOP_RIGHT or BOTTOM_CENTER. */
    public String anchor = "TOP_CENTER";
    public int offsetX = 0;
    public int offsetY = 8;
    public double scale = 1.0D;
    /** Multiplier for the panel background/border alpha, not the text. */
    public double opacity = 0.9D;
    /** Compact mode by default - less vertical space, cleaner UI. */
    public boolean compact = true;
    /** Plain-language tactical explanations instead of competitive jargon. */
    public boolean beginnerMode = true;
    /** Disabled by default; local aggregate learning is always opt-in. */
    public boolean learningEnabled = false;

    // Raid Advisor (pre-battle raid lobby)
    public boolean raidAdvisorEnabled = true;
    public boolean raidCustomPosition = false;
    public int raidX = 0;
    public int raidY = 24;
    public double raidScale = 1.0D;

    // Switch Advisor (in-battle switch suggestions)
    public boolean switchAdvisorEnabled = true;
    public boolean switchCustomPosition = false;
    public int switchX = 0;
    public int switchY = 24;
    public double switchScale = 1.0D;

    // Team Lab / Battle Team (full team analysis screens)
    public boolean teamLabEnabled = true;
    public boolean teamCustomPosition = false;
    public int teamX = 0;
    public int teamY = 0;
    public double teamScale = 1.0D;

    // Battle Tower Support (NEW)
    public boolean towerAdvisorEnabled = true;
    public boolean towerCustomPosition = false;
    public int towerX = 0;
    public int towerY = 24;
    public double towerScale = 1.0D;

    public static BattleAdvisorConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static synchronized void load() {
        BattleAdvisorConfig loaded = new BattleAdvisorConfig();
        if (Files.isRegularFile(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                BattleAdvisorConfig parsed = GSON.fromJson(reader, BattleAdvisorConfig.class);
                if (parsed != null) {
                    loaded = parsed;
                }
            } catch (Exception exception) {
                LOGGER.log(Level.WARNING, "Could not read config/battleadvisor.json; using defaults", exception);
            }
        }
        loaded.sanitize();
        instance = loaded;
    }

    public static synchronized void save() {
        BattleAdvisorConfig config = get();
        config.sanitize();
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Could not save config/battleadvisor.json", exception);
        }
    }

    public String normalizedAnchor() {
        String value = anchor == null ? "TOP_CENTER" : anchor.trim().toUpperCase(Locale.ROOT);
        return switch (value) {
            case "TOP_LEFT", "TOP_RIGHT", "BOTTOM_CENTER" -> value;
            default -> "TOP_CENTER";
        };
    }

    private void sanitize() {
        anchor = normalizedAnchor();
        offsetX = clamp(offsetX, -10_000, 10_000);
        offsetY = clamp(offsetY, -10_000, 10_000);
        scale = HudLayout.clampScale(scale);
        raidScale = HudLayout.clampScale(raidScale);
        switchScale = HudLayout.clampScale(switchScale);
        teamScale = HudLayout.clampScale(teamScale);
        towerScale = HudLayout.clampScale(towerScale);
        raidX = clamp(raidX, -10_000, 10_000);
        raidY = clamp(raidY, -10_000, 10_000);
        switchX = clamp(switchX, -10_000, 10_000);
        switchY = clamp(switchY, -10_000, 10_000);
        teamX = clamp(teamX, -10_000, 10_000);
        teamY = clamp(teamY, -10_000, 10_000);
        towerX = clamp(towerX, -10_000, 10_000);
        towerY = clamp(towerY, -10_000, 10_000);
        if (!Double.isFinite(opacity)) {
            opacity = 0.9D;
        }
        opacity = clamp(opacity, 0.35D, 1.0D);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}