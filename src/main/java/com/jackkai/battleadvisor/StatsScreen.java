package com.jackkai.battleadvisor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.systems.RenderSystem;

import java.util.List;
import java.util.Map;

/**
 * Statistics screen showing battle history and Pokemon usage.
 */
public final class StatsScreen extends Screen {
    private final Screen parent;
    private Button closeButton;
    private Button clearButton;
    private int scroll = 0;

    public StatsScreen(Screen parent) {
        super(Component.literal("Estadísticas"));
        this.parent = parent;
    }

    public static void open(Minecraft client, Screen parent) {
        client.setScreen(new StatsScreen(parent));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        closeButton = Button.builder(
            Component.literal("Cerrar"),
            btn -> onClose()
        ).bounds(centerX - 105, this.height - 35, 100, 20).build();
        addRenderableWidget(closeButton);

        clearButton = Button.builder(
            Component.literal("🗑️ Limpiar historial"),
            btn -> {
                BattleHistoryStore.get().clearHistory();
                if (Minecraft.getInstance().player != null) {
                    Minecraft.getInstance().player.displayClientMessage(
                        Component.literal("Historial borrado"), true);
                }
            }
        ).bounds(centerX + 5, this.height - 35, 120, 20).build();
        addRenderableWidget(clearButton);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);

        BattleHistoryStore store = BattleHistoryStore.get();
        int centerX = this.width / 2;
        int leftX = 30;
        int rightX = this.width / 2 + 20;
        int cy = 15;

        // Title
        String title = "📊 ESTADÍSTICAS DE BATALLA";
        font.drawInBatch(title, centerX - font.width(title) / 2, cy, 0xFFF0B4A4, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 25;

        // ===== LEFT COLUMN: General Stats =====
        int leftCy = cy;

        // Overall stats card
        drawStatsCard(graphics, leftX, leftCy, 200, 80, "RESUMEN GENERAL");
        leftCy += 18;

        int totalBattles = store.getTotalBattles();
        int totalWins = store.getTotalWins();
        double winrate = store.getOverallWinrate() * 100;

        drawStatRow(graphics, leftX + 10, leftCy, "Batallas:", String.valueOf(totalBattles), 0xFF9AA4B8);
        leftCy += 14;
        drawStatRow(graphics, leftX + 10, leftCy, "Victorias:", String.valueOf(totalWins), 0xFF4ADE80);
        leftCy += 14;
        drawStatRow(graphics, leftX + 10, leftCy, "Winrate:",
            String.format("%.1f%%", winrate), winrate >= 50 ? 0xFF4ADE80 : 0xFFF87171);
        leftCy += 14;
        drawStatRow(graphics, leftX + 10, leftCy, "Racha actual:",
            String.valueOf(store.getCurrentStreak()), store.getCurrentStreak() > 0 ? 0xFF4ADE80 : 0xFF9AA4B8);
        leftCy += 14;
        drawStatRow(graphics, leftX + 10, leftCy, "Mejor racha:",
            String.valueOf(store.getBestStreak()), 0xFFF0B4A4);

        leftCy += 30;

        // Most used Pokemon
        drawStatsCard(graphics, leftX, leftCy, 200, 120, "MÁS USADOS");
        leftCy += 18;

        var mostUsed = store.getMostUsed(5);
        if (mostUsed.isEmpty()) {
            font.drawInBatch("Sin datos aún", leftX + 10, leftCy, 0xFF6B7A94, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        } else {
            for (var entry : mostUsed) {
                String species = entry.getKey();
                var stats = entry.getValue();

                // Sprite
                drawPokemonSprite(graphics, species, leftX + 10, leftCy - 4, 24);

                // Name and stats
                String name = capitalize(species);
                font.drawInBatch(name, leftX + 40, leftCy, 0xFFF5F5F7, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

                String usage = stats.battles + " batallas (" + String.format("%.0f%%", stats.winrate() * 100) + ")";
                font.drawInBatch(usage, leftX + 40, leftCy + 10, 0xFF9AA4B8, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

                leftCy += 26;
            }
        }

        // ===== RIGHT COLUMN: Recent Battles =====
        int rightCy = cy;
        int rightW = this.width - rightX - 30;

        drawStatsCard(graphics, rightX, rightCy, rightW, 200, "ÚLTIMAS BATALLAS");
        rightCy += 18;

        var recent = store.getRecentBattles(8);
        if (recent.isEmpty()) {
            font.drawInBatch("Sin batallas registradas", rightX + 10, rightCy, 0xFF6B7A94, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            rightCy += 14;
            font.drawInBatch("Las batallas se registran automáticamente", rightX + 10, rightCy, 0xFF6B7A94, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        } else {
            for (var battle : recent) {
                // Victory/defeat indicator
                String icon = battle.victory() ? "✅" : "❌";
                int color = battle.victory() ? 0xFF4ADE80 : 0xFFF87171;

                font.drawInBatch(icon, rightX + 10, rightCy, color, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

                // Opponent name
                String opponent = UI.fit(font, battle.opponentName(), rightW - 100);
                font.drawInBatch(opponent, rightX + 28, rightCy, 0xFFF5F5F7, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

                // Score
                font.drawInBatch(battle.score(), rightX + rightW - 50, rightCy, color, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

                // Time ago
                String timeAgo = formatTimeAgo(battle.timestamp());
                font.drawInBatch(timeAgo, rightX + 28, rightCy + 10, 0xFF6B7A94, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

                rightCy += 24;
            }
        }

        super.render(graphics, mouseX, mouseY, delta);
    }

    private void drawStatsCard(GuiGraphics graphics, int x, int y, int w, int h, String title) {
        // Card background
        graphics.fill(x, y, x + w, y + h, 0xFF1A1D29);
        graphics.fill(x, y, x + w, y + 2, 0x15FFFFFF);

        // Border
        graphics.fill(x, y, x + w, y + 1, 0x33FFFFFF);
        graphics.fill(x, y + h - 1, x + w, y + h, 0x33FFFFFF);
        graphics.fill(x, y, x + 1, y + h, 0x33FFFFFF);
        graphics.fill(x + w - 1, y, x + w, y + h, 0x33FFFFFF);

        // Title
        font.drawInBatch(title, x + 10, y + 6, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }

    private void drawStatRow(GuiGraphics graphics, int x, int y, String label, String value, int valueColor) {
        font.drawInBatch(label, x, y, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        font.drawInBatch(value, x + 100, y, valueColor, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }

    private void drawPokemonSprite(GuiGraphics graphics, String species, int x, int y, int size) {
        graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF0D0E14);

        ResourceLocation sprite = PokemonSpriteCache.get(species);
        if (sprite != null) {
            RenderSystem.setShaderTexture(0, sprite);
            RenderSystem.enableBlend();
            graphics.blit(sprite, x, y, 0, 0, size, size, size, size);
            RenderSystem.disableBlend();
        } else {
            String initial = species.substring(0, 1).toUpperCase();
            font.drawInBatch(initial, x + size / 2 - 3, y + size / 2 - 4, 0xFF6B7A94, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        }
    }

    private String formatTimeAgo(long timestamp) {
        long diff = System.currentTimeMillis() - timestamp;
        long minutes = diff / 60000;
        if (minutes < 1) return "Ahora";
        if (minutes < 60) return "Hace " + minutes + "m";
        long hours = minutes / 60;
        if (hours < 24) return "Hace " + hours + "h";
        long days = hours / 24;
        return "Hace " + days + "d";
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1).replace('_', ' ');
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
