package com.jackkai.battleadvisor;

import com.jackkai.battleadvisor.CardAnimation;
import com.cobblemon.mod.common.client.CobblemonClient;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Premium battle advisor panel with modern UI, smooth animations, and micro-interactions.
 * Design language: Hallmark-inspired, purposeful motion, premium feel.
 */
public final class BattleAdvisorHud {
    // Premium color palette
    private static final int BG_DEEP        = UI.BG_DEEP;
    private static final int BG_CARD        = UI.BG_CARD;
    private static final int BORDER_SUBTLE  = UI.BORDER_SUBTLE;
    private static final int BORDER_ACCENT  = UI.BORDER_ACCENT;
    private static final int TEXT_PRIMARY   = UI.TEXT_PRIMARY;
    private static final int TEXT_SECONDARY = UI.TEXT_SECONDARY;
    private static final int TEXT_MUTED     = UI.TEXT_MUTED;
    private static final int TEXT_ACCENT    = UI.TEXT_ACCENT;
    private static final int TEXT_SUCCESS   = UI.TEXT_SUCCESS;
    private static final int TEXT_WARNING   = UI.TEXT_WARNING;
    private static final int TEXT_DANGER    = UI.TEXT_DANGER;
    private static final int TEXT_INFO      = UI.TEXT_INFO;
    private static final int GOLD           = UI.GOLD;
    private static final int GOLD_DIM       = UI.GOLD_DIM;

    private static final int PADDING = 12;
    private static final int PANEL_WIDTH = 360;
    private static final int ROW_HEIGHT = 14;
    private static final int PANEL_HEIGHT_COMPACT = 140;
    private static final int PANEL_HEIGHT_FULL = 260;

    // Animation system
    private static final CardAnimation.AnimatedValue panelAlpha = new CardAnimation.AnimatedValue(0, CardAnimation.SpringConfig.SMOOTH);
    private static final CardAnimation.AnimatedValue panelSlide = new CardAnimation.AnimatedValue(-20, CardAnimation.SpringConfig.SNAPPY);
    private static final CardAnimation.AnimatedValue streakPulse = new CardAnimation.AnimatedValue(1.0, CardAnimation.SpringConfig.BOUNCY);
    private static final CardAnimation.AnimatedValue moveRowAlphas[] = new CardAnimation.AnimatedValue[4];
    private static final CardAnimation.AnimatedValue recommendationSlide = new CardAnimation.AnimatedValue(0, CardAnimation.SpringConfig.SMOOTH);
    private static long lastFrameTime = 0;

    // Static initializer - runs when class is loaded (NOT in constructor)
    static {
        for (int i = 0; i < 4; i++) {
            moveRowAlphas[i] = new CardAnimation.AnimatedValue(0, CardAnimation.SpringConfig.SNAPPY);
        }
    }

    private static boolean interactive;
    private static int panelScreenX;
    private static int panelScreenY;
    private static int panelScreenWidth;
    private static int panelScreenHeight;
    private static int panelLogicalWidth;
    private static int panelLogicalHeight;
    private static boolean dragging;
    private static HudLayout.ResizeSession resizeSession;
    private static double dragMouseOffsetX;
    private static double dragMouseOffsetY;
    private static boolean wasInBattle = false;

    private BattleAdvisorHud() {
        // Private constructor to prevent instantiation (utility class)
    }

    public static void register() {
        HudRenderCallback.EVENT.register(BattleAdvisorHud::onHudRender);
        // Keybind.consumeClick() is not delivered while a Cobblemon Screen is
        // open. Fabric's screen events make H work there too, and let the HUD
        // be dragged/resized without swallowing clicks elsewhere in the UI.
        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            ScreenKeyboardEvents.afterKeyPress(screen).register((current, key, scanCode, modifiers) -> {
                // Only 4 essential keybinds: H, G, P, K
                if (BattleAdvisorClient.isToggleKey(key, scanCode)) {
                    BattleAdvisorClient.toggleHud(client);
                } else if (BattleAdvisorClient.isTargetKey(key, scanCode)) {
                    BattleStateTracker.INSTANCE.cycleOpponentTarget();
                } else if (BattleAdvisorClient.isTeamKey(key, scanCode) && !(current instanceof TeamAdvisorScreen)) {
                    TeamAdvisorScreen.open(client);
                } else if (BattleAdvisorClient.isToggleSwitchAdvisorKey(key, scanCode)) {
                    BattleAdvisorClient.toggleSwitchAdvisor(client);
                }
                // Scale up/down: use mouse wheel on panel (see scaleAt)
                // Reset layout: delete config file or use /battleadvisor reset
                // Beginner mode, learning mode: configurable in battleadvisor.json
                // Battle Team: redundant with Team Lab (P)
            });
            ScreenMouseEvents.allowMouseClick(screen).register((current, mouseX, mouseY, button) -> {
                if (current instanceof TeamAdvisorScreen || current instanceof BattleTeamScreen) {
                    return true;
                }
                if (RaidAdvisorHud.beginMouseAction(mouseX, mouseY, button)) {
                    return false;
                }
                if (SwitchAdvisorHud.beginMouseAction(mouseX, mouseY, button)) {
                    return false;
                }
                return !beginMouseAction(mouseX, mouseY, button);
            });
            ScreenMouseEvents.afterMouseRelease(screen).register((current, mouseX, mouseY, button) -> {
                RaidAdvisorHud.endMouseAction(button);
                SwitchAdvisorHud.endMouseAction(button);
                endMouseAction(button);
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((current, mouseX, mouseY, horizontal, vertical) -> {
                if (current instanceof TeamAdvisorScreen || current instanceof BattleTeamScreen) {
                    return true;
                }
                if (RaidAdvisorHud.scaleAt(mouseX, mouseY, vertical)) {
                    return false;
                }
                if (SwitchAdvisorHud.scaleAt(mouseX, mouseY, vertical)) {
                    return false;
                }
                return !scaleAt(mouseX, mouseY, vertical);
            });
            ScreenEvents.afterRender(screen).register((current, graphics, mouseX, mouseY, delta) -> {
                RaidAdvisorHud.continueDrag(mouseX, mouseY);
                SwitchAdvisorHud.continueDrag(mouseX, mouseY);
                continueDrag(mouseX, mouseY);
                RaidAdvisorHud.render(current, graphics, mouseX, mouseY);
                SwitchAdvisorHud.render(graphics);
            });
        });
    }

    private static void onHudRender(GuiGraphics graphics, DeltaTracker tickCounter) {
        // Update animations
        updateAnimations(tickCounter);
        
        interactive = false;
        BattleStateTracker tracker = BattleStateTracker.INSTANCE;
        boolean inBattle = CobblemonClient.INSTANCE.getBattle() != null;
        
        // Handle battle start/end transitions
        if (inBattle && !wasInBattle) {
            panelAlpha.setTarget(1.0);
            panelSlide.setTarget(0);
            for (int i = 0; i < 4; i++) moveRowAlphas[i].setTarget(1.0);
            recommendationSlide.setTarget(0);
            streakPulse.setTarget(1.2);
        } else if (!inBattle && wasInBattle) {
            panelAlpha.setTarget(0.0);
            panelSlide.setTarget(-20);
            for (int i = 0; i < 4; i++) moveRowAlphas[i].setTarget(0.0);
        }
        wasInBattle = inBattle;
        
        if (!tracker.isHudEnabled() || !inBattle) {
            if (!panelAlpha.isAnimating()) {
                dragging = false;
                resizeSession = null;
            }
            return;
        }

        BattleSnapshot snapshot = tracker.getSnapshot();
        DamageAndMatchupEngine.BattleAnalysis analysis = tracker.getAnalysis();
        if (snapshot == null || analysis == null) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        Font font = client.font;
        int screenWidth = graphics.guiWidth();
        if (screenWidth < 120) return;

        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        boolean compact = config.compact;
        double scale = config.scale;
        int width = compact ? 300 : PANEL_WIDTH;
        int height = compact ? PANEL_HEIGHT_COMPACT : PANEL_HEIGHT_FULL;
        int scaledWidth = (int) Math.ceil(width * scale);
        int scaledHeight = (int) Math.ceil(height * scale);
        int screenHeight = graphics.guiHeight();

        int anchorX = (switch (config.normalizedAnchor()) {
            case "TOP_LEFT" -> 8;
            case "TOP_RIGHT" -> screenWidth - scaledWidth - 8;
            default -> (screenWidth - scaledWidth) / 2;
        }) + config.offsetX;
        int anchorY = "BOTTOM_CENTER".equals(config.normalizedAnchor())
            ? screenHeight - scaledHeight - config.offsetY
            : config.offsetY;

        // Apply entrance animation
        double currentAlpha = panelAlpha.get();
        double currentSlide = panelSlide.get();
        if (currentAlpha < 0.01 && !panelAlpha.isAnimating()) return;

        graphics.pose().pushPose();
        graphics.pose().translate(anchorX + currentSlide, anchorY, 0.0D);
        graphics.pose().scale((float) scale, (float) scale, 1.0F);

        int x = 0, y = 0;
        int cornerRadius = 12;
        
        // Main panel with premium styling
        UI.drawPanel(graphics, x, y, width, height, UI.BG_CARD, UI.BORDER_ACCENT, cornerRadius, 4);
        
        // Top accent line
        graphics.fill(x, y, x + width, y + 2, UI.GOLD);
        
        // Subtle inner glow at top
        graphics.fill(x + 1, y + 1, x + width - 1, y + 3, 0x1AFFFFFF);

        int left = x + PADDING;
        int right = x + width - PADDING;
        int textWidth = width - 2 * PADDING;
        int cy = y + 10;

        // ===== HEADER =====
        String title = "BATTLE ADVISOR";
        UI.drawTitle(graphics, font, left, cy, title, UI.TEXT_ACCENT);
        String turn = "T" + Math.max(1, snapshot.turn()) + " · " + Math.round(scale * 100.0D) + "%";
        UI.drawCaption(graphics, font, right - font.width(turn), cy, turn);
        
        // Streak counter (tower battles) with pulse animation
        if (tracker.isInTowerBattle()) {
            double pulse = streakPulse.get();
            String streak = "RACHA " + tracker.getCurrentStreak();
            int sw = font.width(streak);
            int sx = right - sw;
            int sy = cy + 14;
            // Pulse background
            int pulseAlpha = (int) (40 + 20 * Math.sin(System.currentTimeMillis() / 300.0));
            graphics.fill(sx - 6, sy - 2, sx + sw + 6, sy + 11, (pulseAlpha << 24) | 0x004ADE80);
            UI.drawTitle(graphics, font, sx, sy, streak, UI.TEXT_SUCCESS);
        }
        cy += 22;

        // ===== OPPONENT CARD =====
        PokemonView opponent = snapshot.opponentActive();
        String types = joinTypes(opponent.types());
        String levelText = "Nv" + opponent.level();
        String setBadge = opponent.hasKnownSet() ? "" : "SET ?";
        
        // Opponent card background
        int cardY = cy;
        int cardH = compact ? 56 : 72;
        UI.drawCard(graphics, left, cardY, textWidth, cardH, false, false, 8);
        
        int cx = left + 10;
        int ccy = cardY + 8;
        
        // Rival label + name
        String rivalLabel = tracker.getOpponentTargetCount() > 1
            ? "RIVAL " + (tracker.getOpponentTargetIndex() + 1) + "/" + tracker.getOpponentTargetCount()
            : "RIVAL";
        UI.drawCaption(graphics, font, cx, ccy, rivalLabel);
        String rivalName = UI.fit(font, opponent.name(), textWidth - 30 - font.width(rivalLabel) - font.width(levelText) - 10);
        UI.drawTitle(graphics, font, cx + font.width(rivalLabel) + 4, ccy, rivalName, UI.TEXT_PRIMARY);
        ccy += 14;
        
        // Type badges
        for (PokemonType type : opponent.types()) {
            UI.drawTypeBadge(graphics, font, cx, ccy, type.getDisplayNameEs(), type.getColor(), true);
            cx += font.width(type.getDisplayNameEs()) + 16;
        }
        cx = left + 10;
        ccy += 18;
        
        // Level + Set badge
        UI.drawCaption(graphics, font, cx, ccy, levelText);
        if (!setBadge.isEmpty()) {
            UI.drawBadge(graphics, font, right - font.width(setBadge) - 12, ccy - 1, setBadge, UI.DANGER_20, UI.TEXT_DANGER, 4, 6);
        }
        
        // Speed + Item row
        ccy += 16;
        DamageAndMatchupEngine.SpeedMatchup speed = analysis.speed();
        String speedText = speed == null ? "Vel —" : "Vel " + speed.playerSpeed() + " vs " + speed.opponentMaxSpeed();
        UI.drawCaption(graphics, font, cx, ccy, speedText);
        if (speed != null) {
            String speedLabel = speed.labelEs();
            int speedColor = switch (speed.verdict()) {
                case FASTER -> UI.TEXT_SUCCESS;
                case TIE_OR_SCARF -> UI.TEXT_WARNING;
                case SLOWER -> UI.TEXT_DANGER;
            };
            UI.drawBadge(graphics, font, cx + font.width(speedText) + 8, ccy - 1, speedLabel, 
                speedColor == UI.TEXT_SUCCESS ? UI.SUCCESS_20 : (speedColor == UI.TEXT_WARNING ? UI.WARNING_20 : UI.DANGER_20),
                speedColor, 4, 6);
        }
        
        String item = describedItem(tracker, opponent);
        UI.drawCaption(graphics, font, right - font.width(item), ccy, item);
        
        cy = cardY + cardH + 8;

        // ===== REVEALED INFO (compact hides) =====
        if (!compact) {
            String ability = describedAbility(tracker, opponent);
            String revealed = (ability.isEmpty() ? "" : "Hab: " + ability + "  ") + "Vistos: " + revealedMoves(tracker, opponent);
            UI.drawCaption(graphics, font, left, cy, UI.fit(font, revealed, textWidth));
            cy += 16;
        }

        // ===== DAMAGE SECTION =====
        UI.drawFancyDivider(graphics, left, cy, textWidth, UI.BORDER_SUBTLE);
        cy += 10;
        
        UI.drawTitle(graphics, font, left, cy, "DAÑO ESTIMADO", UI.TEXT_SECONDARY);
        String hp = Math.round(opponent.hpPercent() * 100.0D) + "% PS";
        UI.drawCaption(graphics, font, right - font.width(hp), cy, hp);
        cy += 16;

        // ===== MOVE ROWS WITH STAGGERED ANIMATION =====
        List<DamageAndMatchupEngine.MoveAnalysis> moves = analysis.moves();
        if (moves.isEmpty()) {
            UI.drawCaption(graphics, font, left, cy, "Sin movimientos detectados");
        } else {
            for (int index = 0; index < Math.min(4, moves.size()); index++) {
                DamageAndMatchupEngine.MoveAnalysis m = moves.get(index);
                double rowAlpha = moveRowAlphas[index].get();
                
                int rowY = cy;
                int rowH = ROW_HEIGHT;
                int rowAlphaInt = (int) (255 * rowAlpha);
                
                // Staggered entrance
                moveRowAlphas[index].setTarget(1.0);
                
                if (rowAlpha > 0.05) {
                    drawMoveRowPremium(graphics, font, left, right, rowY, rowH, m, 
                        analysis.choiceLocked(), analysis.lockedMoveId(), rowAlpha);
                }
                cy += rowH + 2;
            }
        }
        
        cy += 6;

        // ===== FIELD EFFECTS =====
        if (!compact) {
            String field = fieldSummary(snapshot.conditions());
            if (!field.isEmpty()) {
                UI.drawCaption(graphics, font, left, cy, UI.fit(font, field, textWidth));
                cy += 14;
            }
            if (analysis.opponentPlanEs() != null && !analysis.opponentPlanEs().isEmpty()) {
                UI.drawCaption(graphics, font, left, cy, "● " + analysis.opponentPlanEs());
                cy += 14;
            }
            if (analysis.opponentSwitchEs() != null && !analysis.opponentSwitchEs().isEmpty()) {
                UI.drawBadge(graphics, font, left, cy - 1, "CAMBIO: " + analysis.opponentSwitchEs(), 
                    UI.INFO_20, UI.TEXT_INFO, 4, 6);
                cy += 18;
            }
        }

        cy += 4;

        // ===== RECOMMENDATION =====
        UI.drawFancyDivider(graphics, left, cy, textWidth, UI.BORDER_SUBTLE);
        cy += 10;
        
        String recommendation = analysis.recommendationEs();
        String reason = config.beginnerMode 
            ? BeginnerText.recommendationReason(analysis)
            : (analysis.reasonEs() == null ? "" : analysis.reasonEs());
        
        // Animate recommendation entrance
        double recSlide = recommendationSlide.get();
        recommendationSlide.setTarget(0);
        
        int recColor = recommendation.contains("CAMBIAR") ? UI.TEXT_INFO 
            : recommendation.contains("ATACAR") ? UI.TEXT_SUCCESS : UI.TEXT_WARNING;
        
        UI.drawTitle(graphics, font, left + (int)recSlide, cy, "ACCIÓN: " + recommendation, recColor);
        cy += 16;
        
        if (!reason.isEmpty()) {
            UI.drawCaption(graphics, font, left + (int)recSlide, cy, UI.fit(font, reason, textWidth));
            cy += 14;
        }
        
        // Action options (full mode)
        if (!compact) {
            for (DamageAndMatchupEngine.ActionOption option : analysis.actions()) {
                int color = option.recommended() 
                    ? (option.kind() == DamageAndMatchupEngine.ActionKind.ATTACK ? UI.TEXT_SUCCESS
                        : option.kind() == DamageAndMatchupEngine.ActionKind.SWITCH ? UI.TEXT_INFO : UI.TEXT_WARNING)
                    : UI.TEXT_MUTED;
                String prefix = option.recommended() ? "▸ " : "  ";
                UI.drawCaption(graphics, font, left, cy, prefix + option.displayEs(config.beginnerMode));
                cy += 13;
            }
        }

        graphics.pose().popPose();

        panelScreenX = anchorX;
        panelScreenY = anchorY;
        panelScreenWidth = (int) (width * scale);
        panelScreenHeight = (int) (height * scale);
        panelLogicalWidth = width;
        panelLogicalHeight = height;
        interactive = true;
        
        // Draw resize handles with premium styling
        drawPremiumResizeHandles(graphics);
    }

    /** Exposed for SwitchAdvisorHud positioning. */
    public static int getPanelScreenX() {
        return panelScreenX;
    }

    /** Exposed for SwitchAdvisorHud positioning. */
    public static int getPanelScreenWidth() {
        return panelScreenWidth;
    }

    private static boolean beginMouseAction(double mouseX, double mouseY, int button) {
        if (!interactive || !insidePanel(mouseX, mouseY)) {
            return false;
        }
        if (button == 1) {
            double localY = (mouseY - panelScreenY) / BattleAdvisorConfig.get().scale;
            if (localY >= 14.0D && localY <= 30.0D) {
                BattleStateTracker.INSTANCE.cycleOpponentTarget();
                return true;
            }
            return false;
        }
        if (button != 0) {
            return false;
        }
        HudLayout.Corner corner = HudLayout.cornerAt(
            mouseX, mouseY, panelScreenX, panelScreenY, panelScreenWidth, panelScreenHeight,
            HudResizeHandles.HIT_SIZE);
        if (corner != null) {
            resizeSession = new HudLayout.ResizeSession(
                corner, mouseX, mouseY, panelScreenX, panelScreenY,
                panelScreenWidth, panelScreenHeight, BattleAdvisorConfig.get().scale);
            dragging = false;
            return true;
        }
        dragging = true;
        dragMouseOffsetX = mouseX - panelScreenX;
        dragMouseOffsetY = mouseY - panelScreenY;
        return true;
    }

    private static void continueDrag(double mouseX, double mouseY) {
        if (resizeSession != null) {
            if (!interactive) {
                resizeSession = null;
                return;
            }
            HudLayout.ScaledLayout layout = resizeSession.update(
                mouseX, mouseY, panelLogicalWidth, panelLogicalHeight);
            BattleAdvisorConfig config = BattleAdvisorConfig.get();
            config.anchor = "TOP_LEFT";
            config.offsetX = layout.offsetX();
            config.offsetY = layout.offsetY();
            config.scale = layout.scale();
            panelScreenX = layout.offsetX() + 8;
            panelScreenY = layout.offsetY();
            panelScreenWidth = layout.pixelWidth();
            panelScreenHeight = layout.pixelHeight();
            return;
        }
        if (!dragging || !interactive) {
            return;
        }
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        config.anchor = "TOP_LEFT";
        config.offsetX = (int) Math.round(mouseX - dragMouseOffsetX) - 8;
        config.offsetY = (int) Math.round(mouseY - dragMouseOffsetY);
    }

    private static void endMouseAction(int button) {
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

    private static boolean scaleAt(double mouseX, double mouseY, double verticalScroll) {
        if (!interactive || !insidePanel(mouseX, mouseY) || verticalScroll == 0.0D) {
            return false;
        }
        return adjustScale(verticalScroll * 0.05D);
    }

    /** Zoom with a real 40%-300% range, preserving the panel center. */
    public static boolean adjustScale(double delta) {
        if (!interactive || delta == 0.0D || !Double.isFinite(delta)) {
            return false;
        }
        resizeSession = null;
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        double requested = config.scale + delta;
        double scale = HudLayout.clampScale(requested);
        if (Double.compare(scale, config.scale) == 0) {
            return true;
        }
        HudLayout.ScaledLayout layout = HudLayout.scaleAroundCenter(
            panelScreenX,
            panelScreenY,
            panelScreenWidth,
            panelScreenHeight,
            panelLogicalWidth,
            panelLogicalHeight,
            scale
        );
        config.anchor = "TOP_LEFT";
        config.offsetX = layout.offsetX();
        config.offsetY = layout.offsetY();
        config.scale = layout.scale();
        BattleAdvisorConfig.save();
        return true;
    }

    /** Recovery for completely off-screen HUDs. */
    public static void resetLayout(Minecraft client) {
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        config.anchor = "TOP_CENTER";
        config.offsetX = 0;
        config.offsetY = 8;
        config.scale = 1.0D;
        config.raidCustomPosition = false;
        config.raidScale = 1.0D;
        config.switchCustomPosition = false;
        config.switchScale = 1.0D;
        config.teamCustomPosition = false;
        config.teamScale = 1.0D;
        dragging = false;
        resizeSession = null;
        RaidAdvisorHud.resetLayoutView();
        SwitchAdvisorHud.resetLayoutView();
        BattleAdvisorConfig.save();
        if (client != null && client.player != null) {
            client.player.displayClientMessage(
                net.minecraft.network.chat.Component.literal("Battle Advisor: posición y tamaño restablecidos"),
                true
            );
        }
    }

    private static boolean insidePanel(double mouseX, double mouseY) {
        return mouseX >= panelScreenX && mouseX < panelScreenX + panelScreenWidth
            && mouseY >= panelScreenY && mouseY < panelScreenY + panelScreenHeight;
    }

    private static void drawMoveRow(
        GuiGraphics graphics,
        Font font,
        int left,
        int right,
        int y,
        DamageAndMatchupEngine.MoveAnalysis analysis,
        boolean choiceLocked,
        String lockedMoveId
    ) {
        boolean blocked = choiceLocked
            && analysis.move() != null
            && !analysis.move().id().equals(lockedMoveId);
        MoveData move = analysis.move();
        String name = fit(font, move == null ? "—" : move.displayNameEs(), 78);
        graphics.drawString(font, name, left, y, blocked ? UI.MUTED : UI.TEXT, false);
        if (move != null && move.hasPpData()) {
            String pp = move.currentPp() + "/" + move.maxPp();
            graphics.drawString(font, pp, left + 82, y, move.currentPp() == 0 ? UI.RED : UI.MUTED, false);
        }
        if (blocked) {
            graphics.drawString(font, "BLOQ.", left + 116, y, UI.YELLOW, false);
            return;
        }

        String effectiveness = analysis.isDamaging() ? analysis.effectivenessLabel() : "ESTADO";
        int effectivenessColor;
        if (!analysis.isDamaging()) {
            effectivenessColor = UI.CYAN;
        } else if (analysis.move() != null && !analysis.move().hasKnownType()) {
            effectivenessColor = UI.YELLOW;
        } else if (analysis.effectiveness() <= 0.0D) {
            effectivenessColor = UI.CYAN;
        } else if (analysis.effectiveness() >= 2.0D) {
            effectivenessColor = UI.GREEN;
        } else if (analysis.effectiveness() < 1.0D) {
            effectivenessColor = UI.RED;
        } else {
            effectivenessColor = UI.TEXT;
        }
        graphics.drawString(font, effectiveness, left + 116, y, effectivenessColor, false);

        boolean estimated = analysis.move() != null && analysis.move().estimated();
        String damage = analysis.isDamaging()
            ? (estimated ? "~" : "")
                + DamageAndMatchupEngine.formatPercent(analysis.minPercent())
                + " - "
                + (estimated ? "~" : "")
                + DamageAndMatchupEngine.formatPercent(analysis.maxPercent())
            : "—";
        graphics.drawString(font, damage, left + 160, y, analysis.isDamaging() ? UI.TEXT : UI.MUTED, false);

        String tag = analysis.guaranteedOhko()
            ? "OHKO"
            : analysis.possibleOhko() ? "OHKO?" : analysis.guaranteed2Hko() ? "2HKO" : "";
        if (estimated && !tag.isEmpty()) {
            tag = "~" + tag;
        }
        if (!tag.isEmpty()) {
            int color = tag.contains("2HKO") ? UI.YELLOW : UI.GREEN;
            graphics.drawString(font, tag, right - font.width(tag), y, color, false);
        }
    }

    private static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height, int background, int border) {
        graphics.fill(x, y, x + width, y + height, background);
        graphics.fill(x, y, x + width, y + 1, border);
        graphics.fill(x, y + height - 1, x + width, y + height, border);
        graphics.fill(x, y, x + 1, y + height, border);
        graphics.fill(x + width - 1, y, x + width, y + height, border);
    }

    private static int applyOpacity(int argb, double opacity) {
        int alpha = (argb >>> 24) & 0xFF;
        int adjusted = Math.max(0, Math.min(255, (int) Math.round(alpha * opacity)));
        return (argb & 0x00FFFFFF) | (adjusted << 24);
    }

    private static String describedAbility(BattleStateTracker tracker, PokemonView opponent) {
        if (TextUtils.nullOrBlank(opponent.ability())) {
            return "";
        }
        boolean revealed = !tracker.getMemory().getAbility(opponent.speciesId()).isEmpty();
        return "Hab: " + AbilityDatabase.display(opponent.ability()) + (revealed ? "" : " (?)");
    }

    private static String describedItem(BattleStateTracker tracker, PokemonView opponent) {
        String itemName = opponent.itemName();
        if (TextUtils.nullOrBlank(itemName) || "—".equals(itemName)) {
            return "Obj: ?";
        }
        boolean revealed = tracker.getMemory().hasItem(opponent.itemId())
            || tracker.getMemory().getGlobalItems().contains(ItemDatabase.canonicalId(opponent.itemId()));
        return "Obj: " + itemName + (revealed ? "" : " (set)");
    }

    private static String revealedMoves(BattleStateTracker tracker, PokemonView opponent) {
        Set<String> rawMoves = tracker.getMemory().getMoves(opponent.speciesId());
        if (rawMoves.isEmpty()) {
            return "—";
        }
        StringBuilder builder = new StringBuilder();
        int count = 0;
        for (String raw : rawMoves) {
            MoveData resolved = MoveResolver.resolve(raw);
            String display = resolved == null ? raw : resolved.displayNameEs();
            if (resolved != null && !resolved.hasKnownType()) {
                display += " (?)";
            }
            int uses = resolved == null ? 0 : tracker.getMemory().getMoveUses(opponent.speciesId(), resolved.id());
            if (uses > 1) {
                display += " x" + uses;
            }
            if (resolved != null && resolved.hasPpData()) {
                int remaining = Math.max(0, resolved.maxPp() - uses);
                display += " ~" + remaining + "PP";
            }
            if (resolved != null && resolved.id().equals(tracker.getMemory().getLastMove(opponent.speciesId()))) {
                display += ItemDatabase.isChoiceItem(opponent.itemId()) ? " BLOQ." : " últ.";
            }
            if (count > 0) {
                builder.append(" · ");
            }
            builder.append(display);
            if (++count >= 4) {
                break;
            }
        }
        return builder.isEmpty() ? "—" : builder.toString();
    }

    private static String fieldSummary(BattleConditions conditions) {
        if (conditions == null) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        if (conditions.weather() != null && conditions.weather() != BattleConditions.Weather.NONE) {
            parts.add(conditions.weather().displayEs());
        }
        if (conditions.terrain() != null && conditions.terrain() != BattleConditions.Terrain.NONE) {
            parts.add(conditions.terrain().displayEs());
        }
        if (conditions.trickRoom()) {
            parts.add("Trick Room");
        }
        if (conditions.tailwindOnPlayer()) {
            parts.add("Tailwind tú");
        }
        if (conditions.tailwindOnOpponent()) {
            parts.add("Tailwind rival");
        }
        if (conditions.reflectOnPlayer() || conditions.lightScreenOnPlayer()) {
            parts.add("Pantallas tú");
        }
        if (conditions.reflectOnOpponent() || conditions.lightScreenOnOpponent()) {
            parts.add("Pantallas rival");
        }
        if (conditions.stealthRockOnPlayer() > 0) {
            parts.add("Rocas tú");
        }
        if (conditions.stealthRockOnOpponent() > 0) {
            parts.add("Rocas rival");
        }
        if (conditions.spikesOnPlayer() > 0) {
            parts.add("Púas tú x" + conditions.spikesOnPlayer());
        }
        if (conditions.spikesOnOpponent() > 0) {
            parts.add("Púas rival x" + conditions.spikesOnOpponent());
        }
        if (conditions.stickyWebOnPlayer()) {
            parts.add("Red tú");
        }
        if (conditions.stickyWebOnOpponent()) {
            parts.add("Red rival");
        }
        if (parts.isEmpty()) {
            return "";
        }
        return "CAMPO: " + String.join(" · ", parts);
    }

    private static String joinTypes(List<PokemonType> types) {
        if (types == null || types.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (PokemonType type : types) {
            if (builder.length() > 0) {
                builder.append('/');
            }
            builder.append(type.getDisplayNameEs());
        }
        return builder.toString();
    }

    private static String fit(Font font, String text, int maxWidth) {
        return UI.fit(font, text, maxWidth);
    }

    // ===== Animation Updates =====
    private static void updateAnimations(DeltaTracker tickCounter) {
        long now = System.nanoTime();
        if (lastFrameTime == 0) lastFrameTime = now;
        double dt = Math.min((now - lastFrameTime) / 1_000_000_000.0, 1.0 / 60.0);
        lastFrameTime = now;
        
        panelAlpha.update();
        panelSlide.update();
        streakPulse.update();
        recommendationSlide.update();
        for (int i = 0; i < 4; i++) moveRowAlphas[i].update();
        
        // Streak pulse animation
        if (streakPulse.get() >= 1.15) streakPulse.setTarget(0.85);
        else if (streakPulse.get() <= 0.85) streakPulse.setTarget(1.15);
    }

    // ===== Premium Move Row =====
    private static void drawMoveRowPremium(
        GuiGraphics graphics,
        Font font,
        int left,
        int right,
        int y,
        int rowH,
        DamageAndMatchupEngine.MoveAnalysis analysis,
        boolean choiceLocked,
        String lockedMoveId,
        double alpha
    ) {
        int alphaInt = (int) (255 * alpha);
        if (alphaInt < 10) return;
        
        boolean blocked = choiceLocked
            && analysis.move() != null
            && !analysis.move().id().equals(lockedMoveId);
        MoveData move = analysis.move();
        String name = UI.fit(font, move == null ? "—" : move.displayNameEs(), 80);
        
        // Row background on hover
        int rowBg = (blocked ? UI.DANGER_10 : 0x00000000);
        if (rowBg != 0) {
            graphics.fill(left - 4, y, right + 4, y + rowH, rowBg);
        }
        
        // Move name
        int nameColor = blocked ? UI.TEXT_MUTED : UI.TEXT_PRIMARY;
        nameColor = (nameColor & 0x00FFFFFF) | (Math.min(255, (int)(255 * alpha)) << 24);
        UI.drawBody(graphics, font, 12, y + 2, name);
        
        // PP
        if (move != null && move.hasPpData()) {
            String pp = move.currentPp() + "/" + move.maxPp();
            int ppColor = move.currentPp() == 0 ? UI.TEXT_DANGER : UI.TEXT_MUTED;
            ppColor = (ppColor & 0x00FFFFFF) | (Math.min(255, (int)(255 * alpha)) << 24);
            UI.drawCaption(graphics, font, right - font.width(pp) - 80, y + 2, pp);
        }
        
        if (blocked) {
            int blockColor = (UI.TEXT_WARNING & 0x00FFFFFF) | (Math.min(255, (int)(255 * alpha)) << 24);
            UI.drawBadge(graphics, font, right - 40, y, "BLOQ.", UI.DANGER_20, UI.TEXT_DANGER, 4, 4);
            return;
        }
        
        // Effectiveness badge
        String effText = analysis.isDamaging() ? analysis.effectivenessLabel() : "ESTADO";
        int effColor;
        if (!analysis.isDamaging()) effColor = UI.TEXT_INFO;
        else if (analysis.move() != null && !analysis.move().hasKnownType()) effColor = UI.TEXT_WARNING;
        else if (analysis.effectiveness() <= 0.0) effColor = UI.TEXT_INFO;
        else if (analysis.effectiveness() >= 4.0) effColor = UI.TEXT_SUCCESS;
        else if (analysis.effectiveness() >= 2.0) effColor = UI.TEXT_SUCCESS;
        else if (analysis.effectiveness() < 1.0) effColor = UI.TEXT_DANGER;
        else effColor = UI.TEXT_PRIMARY;
        
        int badgeX = right - font.width(effText) - 16;
        UI.drawBadge(graphics, font, badgeX, y + 1, effText,
            effColor == UI.TEXT_SUCCESS ? UI.SUCCESS_20 : 
            effColor == UI.TEXT_WARNING ? UI.WARNING_20 :
            effColor == UI.TEXT_DANGER ? UI.DANGER_20 : UI.INFO_20,
            effColor, 4, 6);
        
        // Damage range
        boolean estimated = analysis.move() != null && analysis.move().estimated();
        String dmgText = analysis.isDamaging()
            ? (estimated ? "~" : "") + DamageAndMatchupEngine.formatPercent(analysis.minPercent())
              + " – " + (estimated ? "~" : "") + DamageAndMatchupEngine.formatPercent(analysis.maxPercent())
            : "—";
        int dmgColor = analysis.isDamaging() ? UI.TEXT_PRIMARY : UI.TEXT_MUTED;
        dmgColor = (dmgColor & 0x00FFFFFF) | (Math.min(255, (int)(255 * alpha)) << 24);
        UI.drawBody(graphics, font, right - font.width(dmgText) - 60, y + 2, dmgText);
        
        // KO tags
        String tag = analysis.guaranteedOhko() ? "OHKO" 
            : analysis.possibleOhko() ? "OHKO?" 
            : analysis.guaranteed2Hko() ? "2HKO" : "";
        if (estimated && !tag.isEmpty()) tag = "~" + tag;
        if (!tag.isEmpty()) {
            int tagColor = tag.contains("2HKO") ? UI.TEXT_WARNING : UI.TEXT_SUCCESS;
            UI.drawBadge(graphics, font, right - font.width(tag) - 10, y + 1, tag,
                tagColor == UI.TEXT_WARNING ? UI.WARNING_20 : UI.SUCCESS_20,
                tagColor, 4, 4);
        }
    }

    // ===== Premium Resize Handles =====
    private static void drawPremiumResizeHandles(GuiGraphics graphics) {
        int handleSize = 14;
        int x = panelScreenX;
        int y = panelScreenY;
        int w = panelScreenWidth;
        int h = panelScreenHeight;
        int color = UI.GOLD;
        int bg = UI.BG_CARD;
        
        // Four corners with elegant design
        drawHandle(graphics, x, y, handleSize, color, bg);           // TL
        drawHandle(graphics, x + w - handleSize, y, handleSize, color, bg); // TR
        drawHandle(graphics, x, y + h - handleSize, handleSize, color, bg); // BL
        drawHandle(graphics, x + w - handleSize, y + h - handleSize, handleSize, color, bg); // BR
    }
    
    private static void drawHandle(GuiGraphics g, int x, int y, int size, int color, int bg) {
        // Outer glow - simplified
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0x40000000 | (color & 0xFFFFFF));
        // Handle background
        g.fill(x, y, x + size, y + size, bg);
        // Border
        g.fill(x, y, x + size, y + 1, color);
        g.fill(x, y + size - 1, x + size, y + size, color);
        g.fill(x, y, x + 1, y + size, color);
        g.fill(x + size - 1, y, x + size, y + size, color);
        // Inner accent
        g.fill(x + 3, y + 3, x + size - 3, y + 4, color);
        g.fill(x + 3, y + 3, x + 4, y + size - 3, color);
    }
}
