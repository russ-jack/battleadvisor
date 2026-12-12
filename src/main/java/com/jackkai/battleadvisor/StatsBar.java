package com.jackkai.battleadvisor;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * CSS-style stat bars for visual stat display.
 * Shows HP, Atk, Def, SpA, SpD, Spe with animated bars.
 */
public final class StatsBar {
    private StatsBar() {}

    private static final String[] STAT_KEYS = {"hp", "atk", "def", "spa", "spd", "spe"};
    private static final String[] STAT_LABELS = {"HP", "Atk", "Def", "SpA", "SpD", "Spe"};
    private static final int[] STAT_COLORS = {
        0xFF4ADE80, // HP - green
        0xFFF87171, // Atk - red
        0xFFFBBF24, // Def - yellow
        0xFF60A5FA, // SpA - blue
        0xFFFB923C, // SpD - orange
        0xFFF472B6  // Spe - pink
    };

    /**
     * Draw a single stat bar with label, value, and animated fill.
     */
    public static void draw(GuiGraphics g, Font font, int x, int y, int width,
                            String label, int value, int maxValue, int color, double animatedProgress) {
        int barHeight = 6;
        int labelWidth = 24;
        int valueWidth = 30;
        int barWidth = width - labelWidth - valueWidth - 8;

        // Label
        font.drawInBatch(label, x, y - 1, 0xFF9AA4B8, false,
            g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        // Bar background
        int barX = x + labelWidth;
        g.fill(barX, y, barX + barWidth, y + barHeight, 0xFF0D0E14);

        // Bar fill (animated)
        double ratio = Math.min(1.0, (double) value / maxValue);
        int fillWidth = (int) (barWidth * ratio * animatedProgress);
        if (fillWidth > 0) {
            // Gradient effect - darker on left, brighter on right
            g.fill(barX, y, barX + fillWidth, y + barHeight, color);
            // Top highlight
            g.fill(barX, y, barX + fillWidth, y + 1, brighten(color, 0.3f));
        }

        // Bar border
        g.fill(barX, y, barX + barWidth, y + 1, 0x20FFFFFF);
        g.fill(barX, y + barHeight - 1, barX + barWidth, y + barHeight, 0x20FFFFFF);

        // Value
        String valueText = String.valueOf(value);
        font.drawInBatch(valueText, x + width - font.width(valueText), y - 1,
            getValueColor(value, maxValue), false,
            g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }

    /**
     * Draw all 6 stats in a compact grid layout.
     */
    public static void drawAll(GuiGraphics g, Font font, int x, int y, int width,
                                PokemonView pokemon, double animatedProgress) {
        var baseStats = pokemon.baseStats();
        if (baseStats.isEmpty()) {
            // Estimate from actual stats
            baseStats = java.util.Map.of(
                "hp", pokemon.maxHp(), "atk", pokemon.attack(), "def", pokemon.defence(),
                "spa", pokemon.specialAttack(), "spd", pokemon.specialDefence(), "spe", pokemon.speed()
            );
        }

        for (int i = 0; i < 6; i++) {
            String key = STAT_KEYS[i];
            int value = baseStats.getOrDefault(key, 50);
            int rowY = y + i * 10;
            draw(g, font, x, rowY, width, STAT_LABELS[i], value, 255, STAT_COLORS[i], animatedProgress);
        }
    }

    /**
     * Draw compact horizontal bars for card view.
     */
    public static void drawCompact(GuiGraphics g, Font font, int x, int y, int width,
                                    PokemonView pokemon, double animatedProgress) {
        var baseStats = pokemon.baseStats();
        if (baseStats.isEmpty()) return;

        // Calculate BST (Base Stat Total)
        int bst = 0;
        for (String key : STAT_KEYS) {
            bst += baseStats.getOrDefault(key, 0);
        }

        // Draw mini bars
        int barWidth = (width - 60) / 6;
        for (int i = 0; i < 6; i++) {
            String key = STAT_KEYS[i];
            int value = baseStats.getOrDefault(key, 50);
            int barX = x + i * (barWidth + 2);
            int barHeight = 20;

            // Background
            g.fill(barX, y, barX + barWidth, y + barHeight, 0xFF0D0E14);

            // Fill from bottom
            double ratio = Math.min(1.0, (double) value / 180.0);
            int fillHeight = (int) (barHeight * ratio * animatedProgress);
            if (fillHeight > 0) {
                g.fill(barX, y + barHeight - fillHeight, barX + barWidth, y + barHeight, STAT_COLORS[i]);
            }

            // Label below
            font.drawInBatch(STAT_LABELS[i], barX, y + barHeight + 2, 0xFF6B7A94, false,
                g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        }

        // BST total
        String bstText = "BST: " + bst;
        font.drawInBatch(bstText, x + width - font.width(bstText), y + 6, 0xFFF0B4A4, false,
            g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }

    private static int getValueColor(int value, int maxValue) {
        double ratio = (double) value / maxValue;
        if (ratio >= 0.6) return 0xFF4ADE80; // Good
        if (ratio >= 0.4) return 0xFFFBBF24; // Average
        return 0xFF9AA4B8; // Low
    }

    private static int brighten(int color, float factor) {
        int a = (color >> 24) & 0xFF;
        int r = Math.min(255, (int) (((color >> 16) & 0xFF) * (1 + factor)));
        int g = Math.min(255, (int) (((color >> 8) & 0xFF) * (1 + factor)));
        int b = Math.min(255, (int) ((color & 0xFF) * (1 + factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
