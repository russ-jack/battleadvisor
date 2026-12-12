package com.jackkai.battleadvisor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Real-time switch recommendation panel rendered during regular battles.
 * Shows top 2 (singles) or 4 (doubles/multi) living candidates from the
 * actual battle party. PC Pokémon are not available during battle.
 */
public final class SwitchAdvisorHud {
    private static final int BG = 0xEE111116;
    private static final int BORDER = 0xFFFEAEBB;
    private static final int TEXT = 0xFFF2F2F5;
    private static final int MUTED = 0xFF9A9AA5;
    private static final int GREEN = 0xFF7CFC9A;
    private static final int CYAN = 0xFF7FD8FF;
    private static final int YELLOW = 0xFFFFD966;
    private static final int RED = 0xFFFF6B6B;

    private static boolean interactive;
    private static boolean dragging;
    private static HudLayout.ResizeSession resizeSession;
    private static int panelScreenX;
    private static int panelScreenY;
    private static int panelScreenWidth;
    private static int panelScreenHeight;
    private static int panelLogicalWidth;
    private static int panelLogicalHeight;
    private static double dragMouseOffsetX;
    private static double dragMouseOffsetY;
    private static boolean enabled = true;

    private SwitchAdvisorHud() {}

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            resetLayoutView();
        }
    }

    static void resetLayoutView() {
        interactive = false;
        dragging = false;
        resizeSession = null;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggle() {
        enabled = !enabled;
    }

    public static void render(GuiGraphics graphics) {
        if (!enabled) {
            interactive = false;
            dragging = false;
            return;
        }

        BattleStateTracker tracker = BattleStateTracker.INSTANCE;
        if (!tracker.isHudEnabled() || !tracker.hasBattle()) {
            interactive = false;
            dragging = false;
            return;
        }

        BattleSnapshot snapshot = tracker.getSnapshot();
        if (snapshot == null || !snapshot.valid() || snapshot.opponentActive() == null) {
            interactive = false;
            return;
        }

        // Only show when switching is allowed
        if (!snapshot.switchAllowed()) {
            interactive = false;
            return;
        }

        List<SwitchAdvisor.Candidate> recommendations = SwitchAdvisor.recommendations(
            snapshot, tracker.getOpponentTargetCount());
        if (recommendations.isEmpty()) {
            interactive = false;
            return;
        }

        Minecraft client = Minecraft.getInstance();
        Font font = client.font;
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        double scale = config.switchScale;
        int width = 260;
        int rowHeight = 38;
        int height = 54 + recommendations.size() * rowHeight;
        int scaledWidth = (int) Math.ceil(width * scale);
        int scaledHeight = (int) Math.ceil(height * scale);
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();

        int mainHudX = BattleAdvisorHud.getPanelScreenX();
        int mainHudWidth = BattleAdvisorHud.getPanelScreenWidth();
        int anchorX;
        int anchorY;
        if (config.switchCustomPosition) {
            // Custom placement is free, like the main HUD. F8 is the recovery
            // mechanism if the player deliberately leaves the panel off-screen.
            anchorX = config.switchX;
            anchorY = config.switchY;
        } else {
            // Automatic placement stays beside the main HUD and inside view.
            anchorX = mainHudX + mainHudWidth + 8;
            anchorY = Math.max(8, (screenHeight - scaledHeight) / 2);
            if (anchorX + scaledWidth > screenWidth - 4) {
                anchorX = Math.max(4, mainHudX - scaledWidth - 8);
            }
            if (anchorY + scaledHeight > screenHeight - 4) {
                anchorY = Math.max(4, screenHeight - scaledHeight - 4);
            }
        }

        graphics.pose().pushPose();
        graphics.pose().translate(anchorX, anchorY, 0.0D);
        graphics.pose().scale((float) scale, (float) scale, 1.0F);

        int x = 0;
        int y = 0;
        graphics.fill(x, y, x + width, y + height, BG);
        border(graphics, x, y, width, height, BORDER);

        // Header
        String title = "CAMBIOS SUGERIDOS · " + Math.round(scale * 100.0D) + "%";
        graphics.drawString(font, title, x + 8, y + 8, BORDER, false);
        
        // Predicted switch alert
        if (!recommendations.isEmpty()) {
            SwitchAdvisor.Candidate top = recommendations.get(0);
            DamageAndMatchupEngine.MoveAnalysis incoming = SwitchAdvisor.bestMoveAgainst(
                snapshot.opponentActive(), top.pokemon(), snapshot.conditions());
            if (incoming != null && incoming.guaranteedOhko()) {
                String alert = "⚠ ¡CAMBIO PREDICHO! El rival te hace OHKO";
                graphics.drawString(font, fit(font, alert, width - 16), x + 8, y + 46, RED, false);
            } else if (incoming != null && incoming.maxPercent() >= 70) {
                String alert = "⚠ Riesgo alto: " + incoming.maxPercent() + "% daño";
                graphics.drawString(font, fit(font, alert, width - 16), x + 8, y + 46, YELLOW, false);
            }
        }

        // Opponent info
        PokemonView opponent = snapshot.opponentActive();
        String oppTypes = opponent.types().stream()
            .map(PokemonType::getDisplayNameEs).reduce((a, b) -> a + "/" + b).orElse("?");
        String oppInfo = opponent.name() + " Nv" + opponent.level() + " · " + oppTypes;
        graphics.drawString(font, fit(font, oppInfo, width - 16), x + 8, y + 22, TEXT, false);

        // Type matchup guide
        TypeMatchupGuide.Summary matchups = TypeMatchupGuide.against(opponent.types());
        String offense = "Ataca con: " + TypeMatchupGuide.format(matchups.effectiveAttacks(), 3);
        graphics.drawString(font, fit(font, offense, width - 16), x + 8, y + 34, GREEN, false);

        // Recommendations
        int row = 0;
        for (SwitchAdvisor.Candidate candidate : recommendations) {
            PokemonView pokemon = candidate.pokemon();
            int rowY = y + 48 + row * rowHeight;
            drawSprite(graphics, pokemon, x + 6, rowY, 30);

            String location = pokemon.storageLocation().isEmpty()
                ? (candidate.pc() ? "PC" : "E")
                : pokemon.storageLocation();
            String name = "#" + (row + 1) + " " + pokemon.name() + " · " + location;
            int nameColor = row == 0 ? GREEN : TEXT;
            graphics.drawString(font, fit(font, name, width - 52), x + 42, rowY + 1, nameColor, false);

            String move = candidate.bestMove() == null ? "Sin ataque usable" : candidate.bestMove().move().displayNameEs();
            int moveColor = row == 0 ? GREEN : CYAN;
            graphics.drawString(font, fit(font, move, width - 52), x + 42, rowY + 13, moveColor, false);

            graphics.drawString(font, fit(font, candidate.reasonEs(), width - 52), x + 42, rowY + 25, MUTED, false);
            row++;
        }

        graphics.pose().popPose();

        panelScreenX = anchorX;
        panelScreenY = anchorY;
        panelScreenWidth = scaledWidth;
        panelScreenHeight = scaledHeight;
        panelLogicalWidth = width;
        panelLogicalHeight = height;
        interactive = true;
        HudResizeHandles.draw(graphics, panelScreenX, panelScreenY, panelScreenWidth, panelScreenHeight);
    }

    private static void drawSprite(GuiGraphics graphics, PokemonView pokemon, int x, int y, int size) {
        drawSpeciesSprite(graphics, pokemon.speciesId(), pokemon.name(), pokemon.types(), x, y, size);
    }

    private static void drawSpeciesSprite(
        GuiGraphics graphics,
        String speciesId,
        String displayName,
        List<PokemonType> types,
        int x,
        int y,
        int size
    ) {
        ResourceLocation sprite = PokemonSpriteCache.get(speciesId);
        if (sprite != null) {
            graphics.blit(sprite, x, y, 0.0F, 0.0F, size, size, size, size);
            return;
        }
        int color = types.isEmpty() ? MUTED : types.get(0).getColor();
        graphics.fill(x, y, x + size, y + size, 0xFF1B1B23);
        border(graphics, x, y, size, size, color);
        String initial = displayName.isEmpty() ? "?" : displayName.substring(0, 1).toUpperCase();
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, initial, x + size / 2 - font.width(initial) / 2, y + size / 2 - 4, color, false);
    }

    public static boolean beginMouseAction(double mouseX, double mouseY, int button) {
        if (!interactive || button != 0 || !insidePanel(mouseX, mouseY)) {
            return false;
        }
        HudLayout.Corner corner = HudLayout.cornerAt(
            mouseX, mouseY, panelScreenX, panelScreenY, panelScreenWidth, panelScreenHeight,
            HudResizeHandles.HIT_SIZE);
        if (corner != null) {
            resizeSession = new HudLayout.ResizeSession(
                corner, mouseX, mouseY, panelScreenX, panelScreenY,
                panelScreenWidth, panelScreenHeight, BattleAdvisorConfig.get().switchScale);
            dragging = false;
            return true;
        }
        dragging = true;
        dragMouseOffsetX = mouseX - panelScreenX;
        dragMouseOffsetY = mouseY - panelScreenY;
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        config.switchCustomPosition = true;
        config.switchX = panelScreenX;
        config.switchY = panelScreenY;
        return true;
    }

    public static void continueDrag(double mouseX, double mouseY) {
        if (resizeSession != null) {
            if (!interactive) {
                resizeSession = null;
                return;
            }
            HudLayout.ScaledLayout layout = resizeSession.update(
                mouseX, mouseY, panelLogicalWidth, panelLogicalHeight);
            BattleAdvisorConfig config = BattleAdvisorConfig.get();
            config.switchCustomPosition = true;
            config.switchX = layout.offsetX() + 8;
            config.switchY = layout.offsetY();
            config.switchScale = layout.scale();
            panelScreenX = config.switchX;
            panelScreenY = config.switchY;
            panelScreenWidth = layout.pixelWidth();
            panelScreenHeight = layout.pixelHeight();
            return;
        }
        if (!dragging || !interactive) {
            return;
        }
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        config.switchCustomPosition = true;
        config.switchX = (int) Math.round(mouseX - dragMouseOffsetX);
        config.switchY = (int) Math.round(mouseY - dragMouseOffsetY);
    }

    public static void endMouseAction(int button) {
        if (button == 0 && resizeSession != null) {
            resizeSession = null;
            BattleAdvisorConfig.save();
            return;
        }
        if (button == 0 && dragging) {
            dragging = false;
            BattleAdvisorConfig.save();
        }
    }

    public static boolean scaleAt(double mouseX, double mouseY, double verticalScroll) {
        if (!interactive || !insidePanel(mouseX, mouseY) || verticalScroll == 0.0D) {
            return false;
        }
        resizeSession = null;
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        double scale = HudLayout.clampScale(config.switchScale + verticalScroll * 0.05D);
        if (Double.compare(scale, config.switchScale) == 0) {
            return true;
        }
        HudLayout.ScaledLayout layout = HudLayout.scaleAroundCenter(
            panelScreenX, panelScreenY, panelScreenWidth, panelScreenHeight,
            panelLogicalWidth, panelLogicalHeight, scale);
        config.switchCustomPosition = true;
        config.switchX = layout.offsetX() + 8;
        config.switchY = layout.offsetY();
        config.switchScale = layout.scale();
        BattleAdvisorConfig.save();
        return true;
    }

    private static boolean insidePanel(double mouseX, double mouseY) {
        return mouseX >= panelScreenX && mouseX < panelScreenX + panelScreenWidth
            && mouseY >= panelScreenY && mouseY < panelScreenY + panelScreenHeight;
    }

    private static String fit(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String value = text;
        while (value.length() > 1 && font.width(value + "…") > maxWidth) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "…";
    }

    private static void border(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }
}