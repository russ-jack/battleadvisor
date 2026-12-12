package com.jackkai.battleadvisor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;

/** Automatic recommendations rendered next to DiosesMon's raid lobby or battle tower. */
public final class RaidAdvisorHud {
    private static final int BG = 0xEE111116;
    private static final int BORDER = 0xFFFEAEBB;
    private static final int TEXT = 0xFFF2F2F5;
    private static final int MUTED = 0xFF9A9AA5;
    private static final int GREEN = 0xFF7CFC9A;
    private static final int CYAN = 0xFF7FD8FF;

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

    private RaidAdvisorHud() {}

    public static void render(Screen screen, GuiGraphics graphics, int mouseX, int mouseY) {
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        if (!config.raidAdvisorEnabled) {
            interactive = false;
            dragging = false;
            resizeSession = null;
            return;
        }

        RaidAdvisor.RaidInfo raid = RaidAdvisor.currentPreBattle(screen);
        if (raid == null) {
            interactive = false;
            dragging = false;
            resizeSession = null;
            return;
        }

        List<RaidAdvisor.RaidRecommendation> recommendations = RaidAdvisor.recommendations(raid);
        Minecraft client = Minecraft.getInstance();
        Font font = client.font;
        double scale = config.raidScale;
        int width = 260;
        int guideLines = raid.strategy().isEmpty() ? 0 : raid.source().isEmpty() ? 1 : 2;
        int guideOffset = guideLines * 12;
        int height = 78 + guideOffset + Math.max(1, recommendations.size()) * 38;
        int scaledWidth = (int) Math.ceil(width * scale);
        int scaledHeight = (int) Math.ceil(height * scale);

        int anchorX, anchorY;
        if (config.raidCustomPosition) {
            anchorX = config.raidX;
            anchorY = config.raidY;
        } else {
            int screenWidth = graphics.guiWidth();
            int screenHeight = graphics.guiHeight();
            int mainHudX = BattleAdvisorHud.getPanelScreenX();
            int mainHudWidth = BattleAdvisorHud.getPanelScreenWidth();
            anchorX = mainHudX + mainHudWidth + 8;
            anchorY = Math.max(8, (screenHeight - scaledHeight) / 2);
            if (anchorX + scaledWidth > screenWidth - 4) {
                anchorX = Math.max(4, mainHudX - scaledWidth - 8);
            }
            if (anchorY + scaledHeight > screenHeight - 4) {
                anchorY = Math.max(4, screenHeight - scaledHeight - 4);
            }
        }

        int borderColor = raid.types().isEmpty() ? BORDER : raid.types().get(0).getColor();

        // Draw boss identity for raid lobby (not tower)
        if (RaidAdvisor.isRaidScreen(screen)) {
            drawBossIdentity(screen, graphics, raid, borderColor);
        }

        graphics.pose().pushPose();
        graphics.pose().translate(anchorX, anchorY, 0.0D);
        graphics.pose().scale((float) scale, (float) scale, 1.0F);
        int x = 0, y = 0;
        graphics.fill(x, y, x + width, y + height, BG);
        border(graphics, x, y, width, height, borderColor);

        // Title with indicator for tower vs raid
        String prefix = raid.source().contains("Torre") ? "ASESOR TORRE" : "ASESOR RAID";
        graphics.drawString(font, prefix + " · " + Math.round(scale * 100.0D) + "%", x + 8, y + 8, borderColor, false);

        String stars = raid.stars() > 0 ? "★".repeat(Math.min(6, raid.stars())) : "";
        graphics.drawString(font, stars, x + width - 8 - font.width(stars), y + 8, MUTED, false);

        String boss = raid.displayName() + " · " + raid.types().stream()
            .map(PokemonType::getDisplayNameEs).reduce((a, b) -> a + "/" + b).orElse("?");
        graphics.drawString(font, fit(font, boss, width - 16), x + 8, y + 21, TEXT, false);

        TypeMatchupGuide.Summary matchups = TypeMatchupGuide.against(raid.types());
        String offense = "Ataca: " + TypeMatchupGuide.format(matchups.effectiveAttacks(), 3);
        graphics.drawString(font, fit(font, offense, width - 16), x + 8, y + 33, GREEN, false);

        String defense = "Resiste: " + TypeMatchupGuide.format(matchups.resistedAttacks(), 2);
        if (!matchups.immuneAttacks().isEmpty()) {
            defense += " · 0x: " + TypeMatchupGuide.format(matchups.immuneAttacks(), 2);
        }
        graphics.drawString(font, fit(font, defense, width - 16), x + 8, y + 45, MUTED, false);

        int contentY = y + 57;
        if (!raid.strategy().isEmpty()) {
            String guide = raid.role().isEmpty() ? raid.strategy() : raid.role() + ": " + raid.strategy();
            graphics.drawString(font, fit(font, "GUÍA: " + guide, width - 16), x + 8, contentY, CYAN, false);
            contentY += 12;
            if (!raid.source().isEmpty()) {
                graphics.drawString(font, fit(font, "Fuente: " + raid.source(), width - 16), x + 8, contentY, MUTED, false);
                contentY += 12;
            }
        }

        graphics.drawString(font, recommendations.isEmpty() ? "Analizando equipo y PC…" : "Recomendado: #1",
            x + 8, contentY, GREEN, false);

        if (recommendations.isEmpty()) {
            graphics.drawString(font, "Sin recomendaciones todavía…", x + 8, contentY + 13, MUTED, false);
            graphics.pose().popPose();
            finishRender(anchorX, anchorY, scaledWidth, scaledHeight, width, height);
            HudResizeHandles.draw(graphics, panelScreenX, panelScreenY, panelScreenWidth, panelScreenHeight);
            return;
        }

        int row = 0;
        for (RaidAdvisor.RaidRecommendation recommendation : recommendations) {
            TeamAdvisorEngine.Candidate candidate = recommendation.candidate();
            PokemonView pokemon = candidate.pokemon();
            int rowY = y + 70 + guideOffset + row * 38;
            drawSprite(graphics, pokemon, x + 7, rowY, 30);
            String location = pokemon.storageLocation().isEmpty()
                ? (recommendation.pc() ? "PC" : "E")
                : pokemon.storageLocation();
            String name = "#" + (row + 1) + " " + pokemon.name() + " · " + location;
            graphics.drawString(font, fit(font, name, width - 52), x + 43, rowY + 1, row == 0 ? GREEN : TEXT, false);
            String move = candidate.bestMove() == null ? "Sin ataque usable" : candidate.bestMove().move().displayNameEs();
            graphics.drawString(font, fit(font, move, width - 52), x + 43, rowY + 13, row == 0 ? GREEN : CYAN, false);
            graphics.drawString(font, fit(font, candidate.reasonEs(), width - 52), x + 43, rowY + 25, MUTED, false);
            row++;
        }

        graphics.pose().popPose();
        finishRender(anchorX, anchorY, scaledWidth, scaledHeight, width, height);
        HudResizeHandles.draw(graphics, panelScreenX, panelScreenY, panelScreenWidth, panelScreenHeight);
    }

    private static void finishRender(int x, int y, int width, int height, int logicalWidth, int logicalHeight) {
        panelScreenX = x;
        panelScreenY = y;
        panelScreenWidth = width;
        panelScreenHeight = height;
        panelLogicalWidth = logicalWidth;
        panelLogicalHeight = logicalHeight;
        interactive = true;
    }

    private static void drawBossIdentity(Screen screen, GuiGraphics graphics, RaidAdvisor.RaidInfo raid, int color) {
        BossIdentityLayout layout = bossIdentityLayout(
            readInt(screen, "panelX", (graphics.guiWidth() - 500) / 2),
            readInt(screen, "panelY", 24),
            readInt(screen, "panelW", 500),
            readInt(screen, "panelH", 270)
        );
        Font font = Minecraft.getInstance().font;
        graphics.fill(layout.x(), layout.y(), layout.x() + layout.width(), layout.y() + layout.height(), BG);
        border(graphics, layout.x(), layout.y(), layout.width(), layout.height(), color);
        drawSpeciesSprite(graphics, raid.speciesId(), raid.displayName(), raid.types(),
            layout.x() + 4, layout.y() + 4, 32);
        int textX = layout.x() + 42;
        int textWidth = layout.width() - 47;
        String name = "JEFE: " + raid.displayName().toUpperCase(Locale.ROOT);
        String types = raid.types().stream().map(PokemonType::getDisplayNameEs)
            .reduce((left, right) -> left + " · " + right).orElse("?");
        graphics.drawString(font, fit(font, name, textWidth), textX, layout.y() + 7, TEXT, false);
        graphics.drawString(font, fit(font, types, textWidth), textX, layout.y() + 21, color, false);
    }

    record BossIdentityLayout(int x, int y, int width, int height) {}

    static BossIdentityLayout bossIdentityLayout(int panelX, int panelY, int panelW, int panelH) {
        int bossWidth = Math.max(150, panelW * 55 / 100);
        return new BossIdentityLayout(panelX + 8, panelY + panelH - 96, bossWidth - 16, 40);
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
                panelScreenWidth, panelScreenHeight, BattleAdvisorConfig.get().raidScale);
            dragging = false;
            return true;
        }
        dragging = true;
        dragMouseOffsetX = mouseX - panelScreenX;
        dragMouseOffsetY = mouseY - panelScreenY;
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        config.raidCustomPosition = true;
        config.raidX = panelScreenX;
        config.raidY = panelScreenY;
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
            config.raidCustomPosition = true;
            config.raidX = layout.offsetX() + 8;
            config.raidY = layout.offsetY();
            config.raidScale = layout.scale();
            panelScreenX = config.raidX;
            panelScreenY = config.raidY;
            panelScreenWidth = layout.pixelWidth();
            panelScreenHeight = layout.pixelHeight();
            return;
        }
        if (!dragging || !interactive) {
            return;
        }
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        config.raidCustomPosition = true;
        config.raidX = (int) Math.round(mouseX - dragMouseOffsetX);
        config.raidY = (int) Math.round(mouseY - dragMouseOffsetY);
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
        double scale = HudLayout.clampScale(config.raidScale + verticalScroll * 0.05D);
        if (Double.compare(scale, config.raidScale) == 0) {
            return true;
        }
        HudLayout.ScaledLayout layout = HudLayout.scaleAroundCenter(
            panelScreenX, panelScreenY, panelScreenWidth, panelScreenHeight,
            panelLogicalWidth, panelLogicalHeight, scale);
        config.raidCustomPosition = true;
        config.raidX = layout.offsetX() + 8;
        config.raidY = layout.offsetY();
        config.raidScale = layout.scale();
        BattleAdvisorConfig.save();
        return true;
    }

    static void resetLayoutView() {
        interactive = false;
        dragging = false;
        resizeSession = null;
    }

    private static boolean insidePanel(double mouseX, double mouseY) {
        return mouseX >= panelScreenX && mouseX < panelScreenX + panelScreenWidth
            && mouseY >= panelScreenY && mouseY < panelScreenY + panelScreenHeight;
    }

    private static int readInt(Screen screen, String name, int fallback) {
        Class<?> type = screen.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.getInt(screen);
            } catch (NoSuchFieldException exception) {
                type = type.getSuperclass();
            } catch (Exception exception) {
                return fallback;
            }
        }
        return fallback;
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