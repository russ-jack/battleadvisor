package com.jackkai.battleadvisor;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;

/**
 * Modern UI component system with premium styling.
 * Simplified to use only standard GuiGraphics methods.
 */
public final class UI {
    private UI() {}

    // ===== Color Palette (Premium Dark Theme) =====
    public static final int BG_DEEP       = 0xFF0D0E14;
    public static final int BG_CARD       = 0xFF161821;
    public static final int BG_CARD_HOVER = 0xFF1C1F2E;
    public static final int BG_ACCENT     = 0xFF1E2236;
    
    public static final int BORDER_SUBTLE = 0x33FFFFFF;
    public static final int BORDER_ACCENT = 0x66F0B4A4;
    public static final int BORDER_FOCUS  = 0xCCF0B4A4;
    
    public static final int TEXT_PRIMARY  = 0xFFF5F5F7;
    public static final int TEXT_SECONDARY= 0xFF9AA4B8;
    public static final int TEXT_MUTED    = 0xFF6B7A94;
    public static final int TEXT_ACCENT   = 0xFFF0B4A4;
    public static final int TEXT_SUCCESS  = 0xFF4ADE80;
    public static final int TEXT_WARNING  = 0xFFFBBF24;
    public static final int TEXT_DANGER   = 0xFFF87171;
    public static final int TEXT_INFO     = 0xFF60A5FA;
    
    // Legacy color constants used by BattleAdvisorHud
    public static final int BG         = 0xCC111116;
    public static final int BORDER     = 0xFFFEAEBB;
    public static final int TEXT       = 0xFFF2F2F5;
    public static final int MUTED      = 0xFF9A9AA5;
    public static final int GREEN      = 0xFF7CFC9A;
    public static final int YELLOW     = 0xFFFFD966;
    public static final int RED        = 0xFFFF6B6B;
    public static final int CYAN       = 0xFF7FD8FF;
    
    public static final int GOLD          = 0xFFF0B4A4;
    public static final int GOLD_DIM      = 0x88F0B4A4;
    public static final int GOLD_BRIGHT   = 0xFFF5D19A;
    
    public static final int SUCCESS_10    = 0x1A4ADE80;
    public static final int SUCCESS_20    = 0x334ADE80;
    public static final int WARNING_10    = 0x1AFBBF24;
    public static final int WARNING_20    = 0x33FBBF24;
    public static final int DANGER_10     = 0x1AF87171;
    public static final int DANGER_20     = 0x33F87171;
    public static final int INFO_10       = 0x1A60A5FA;
    public static final int INFO_20       = 0x3360A5FA;
    public static final int ACCENT_10     = 0x1AF0B4A4;
    public static final int ACCENT_20     = 0x33F0B4A4;

    // ===== Panel Components =====
    public static void drawPanel(GuiGraphics g, int x, int y, int w, int h, int bgColor, int borderColor, int cornerRadius) {
        drawPanel(g, x, y, w, h, bgColor, borderColor, cornerRadius, 0);
    }
    
    public static void drawPanel(GuiGraphics g, int x, int y, int w, int h, int bgColor, int borderColor, int cornerRadius, int elevation) {
        g.fill(x, y, x + w, y + h, bgColor);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x1AFFFFFF);
        if (borderColor != 0) {
            drawRoundedBorder(g, x, y, w, h, borderColor, cornerRadius, 1);
        }
    }
    
    public static void drawRoundedBorder(GuiGraphics g, int x, int y, int w, int h, int color, int radius, int thickness) {
        int r = Math.min(radius, Math.min(w, h) / 2);
        g.fill(x + r, y, x + w - r, y + thickness, color);
        g.fill(x + r, y + h - thickness, x + w - r, y + h, color);
        g.fill(x, y + r, x + thickness, y + h - r, color);
        g.fill(x + w - thickness, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int dy = (int) Math.sqrt(r * r - (r - i) * (r - i));
            g.fill(x + i, y + r - dy, x + i + 1, y + r - dy + 1, color);
            g.fill(x + w - i - 1, y + r - dy, x + w - i, y + r - dy + 1, color);
            g.fill(x + i, y + h - r + dy - 1, x + i + 1, y + h - r + dy, color);
            g.fill(x + w - i - 1, y + h - r + dy - 1, x + w - i, y + h - r + dy, color);
        }
    }
    
    // ===== Card Components =====
    public static void drawCard(GuiGraphics g, int x, int y, int w, int h, boolean selected, boolean hovered, int cornerRadius) {
        int bg = selected ? 0xFF1E253A : (hovered ? 0xFF1C1F2E : 0xFF161821);
        int border = selected ? 0xCCF0B4A4 : (hovered ? 0x66F0B4A4 : 0x33FFFFFF);
        drawPanel(g, x, y, w, h, bg, border, 8);
        if (selected) g.fill(x, y, x + 3, y + h, 0xFFF0B4A4);
    }
    
    public static void drawCard(GuiGraphics g, int x, int y, int w, int h, boolean selected, boolean hovered, int cornerRadius, GuiGraphics graphics) {
        int bg = selected ? 0xFF1E253A : (hovered ? 0xFF1C1F2E : 0xFF161821);
        int border = selected ? 0xCCF0B4A4 : (hovered ? 0x66F0B4A4 : 0x33FFFFFF);
        drawPanel(graphics, x, y, w, h, bg, border, 8);
        if (selected) graphics.fill(x, y, x + 3, y + h, 0xFFF0B4A4);
    }
    
    // ===== Badge/Chip =====
    public static void drawBadge(GuiGraphics g, Font font, int x, int y, String text, 
                                 int bgColor, int textColor, int cornerRadius, int padding) {
        int tw = font.width(text);
        int w = tw + padding * 2;
        int h = 16;
        g.fill(x, y, x + w, y + h, bgColor);
        drawRoundedBorder(g, x, y, w, h, 0, cornerRadius, 0);
        int tx = x + (w - tw) / 2;
        int ty = y + (h - 9) / 2;
        font.drawInBatch(text, tx, ty, textColor, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }
    
    // ===== Divider =====
    public static void drawDivider(GuiGraphics g, int x, int y, int w, int color) {
        g.fill(x, y, x + w, y + 1, color);
    }
    
    public static void drawFancyDivider(GuiGraphics g, int x, int y, int w, int color) {
        g.fill(x, y, x + w / 4, y + 1, 0x00000000);
        g.fill(x + w / 4, y, x + 3 * w / 4, y + 1, color);
        g.fill(x + 3 * w / 4, y, x + w, y + 1, 0x00000000);
    }
    
    // ===== Type Badge =====
    public static void drawTypeBadge(GuiGraphics g, Font font, int x, int y, String typeName, int typeColor, boolean small) {
        int padding = small ? 6 : 8;
        int h = small ? 14 : 18;
        int tw = font.width(typeName);
        int w = tw + padding * 2;
        int radius = small ? 4 : 6;
        
        g.fill(x, y, x + w, y + h, typeColor | 0xFF000000);
        g.fill(x, y, x + w, y + h, typeColor | 0xFF000000);
        
        int tx = x + (w - tw) / 2;
        int ty = y + (h - 9) / 2;
        font.drawInBatch(typeName, tx, ty, 0xE6FFFFFF, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }
    
    // ===== Typography Helpers =====
    public static void drawTitle(GuiGraphics g, Font font, int x, int y, String text, int color) {
        font.drawInBatch(text, x, y, color, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }
    
    public static void drawSubtitle(GuiGraphics g, Font font, int x, int y, String text) {
        font.drawInBatch(text, x, y, 0xFF9AA4B8, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }
    
    public static void drawBody(GuiGraphics g, Font font, int x, int y, String text) {
        font.drawInBatch(text, x, y, 0xFFF5F5F7, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }
    
    public static void drawCaption(GuiGraphics g, Font font, int x, int y, String text) {
        font.drawInBatch(text, x, y, 0xFF6B7A94, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }
    
    // ===== Text Truncation =====
    public static String fit(Font font, String text, int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        String ellipsis = "…";
        int ellipsisWidth = font.width(ellipsis);
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (font.width(builder.toString() + c) + font.width("…") > maxWidth) break;
            builder.append(c);
        }
        return builder.append("…").toString();
    }
    
    // ===== Color Helpers =====
    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
    
    public static int lerpColor(int from, int to, double t) {
        int a1 = (from >> 24) & 0xFF;
        int r1 = (from >> 16) & 0xFF;
        int g1 = (from >> 8) & 0xFF;
        int b1 = from & 0xFF;
        int a2 = (to >> 24) & 0xFF;
        int r2 = (to >> 16) & 0xFF;
        int g2 = (to >> 8) & 0xFF;
        int b2 = to & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}