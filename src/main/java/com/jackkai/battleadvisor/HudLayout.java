package com.jackkai.battleadvisor;

/** Minecraft-free math for free HUD positioning and center-preserving zoom. */
public final class HudLayout {
    public static final double MIN_SCALE = 0.40D;
    public static final double MAX_SCALE = 3.00D;

    private HudLayout() {
    }

    public record ScaledLayout(
        int offsetX,
        int offsetY,
        int pixelWidth,
        int pixelHeight,
        double scale
    ) {
    }

    /** One of the four resize handles, expressed as horizontal/vertical signs. */
    public record Corner(int x, int y) {
    }

    /** Immutable drag start used to resize without cumulative rounding drift. */
    public record ResizeSession(
        Corner corner,
        double startMouseX,
        double startMouseY,
        int panelX,
        int panelY,
        int pixelWidth,
        int pixelHeight,
        double startScale
    ) {
        public ScaledLayout update(
            double mouseX,
            double mouseY,
            int logicalWidth,
            int logicalHeight
        ) {
            double horizontal = (mouseX - startMouseX) * corner.x() / Math.max(1, logicalWidth);
            double vertical = (mouseY - startMouseY) * corner.y() / Math.max(1, logicalHeight);
            return scaleAroundCenter(
                panelX, panelY, pixelWidth, pixelHeight,
                logicalWidth, logicalHeight, startScale + horizontal + vertical);
        }
    }

    /** Returns a corner only when the pointer is inside its screen-pixel handle. */
    public static Corner cornerAt(
        double mouseX,
        double mouseY,
        int panelX,
        int panelY,
        int pixelWidth,
        int pixelHeight,
        int handleSize
    ) {
        if (mouseX < panelX || mouseY < panelY
            || mouseX >= panelX + pixelWidth || mouseY >= panelY + pixelHeight) {
            return null;
        }
        int handle = Math.max(4, handleSize);
        int horizontal = mouseX < panelX + handle ? -1
            : mouseX >= panelX + pixelWidth - handle ? 1 : 0;
        int vertical = mouseY < panelY + handle ? -1
            : mouseY >= panelY + pixelHeight - handle ? 1 : 0;
        return horizontal == 0 || vertical == 0 ? null : new Corner(horizontal, vertical);
    }

    public static double clampScale(double requested) {
        if (!Double.isFinite(requested)) {
            return 1.0D;
        }
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, requested));
    }

    /**
     * Returns TOP_LEFT config offsets that preserve the current panel center.
     * X has the same eight-pixel anchor used by the HUD; Y has no base margin.
     */
    public static ScaledLayout scaleAroundCenter(
        int currentX,
        int currentY,
        int currentPixelWidth,
        int currentPixelHeight,
        int logicalWidth,
        int logicalHeight,
        double requestedScale
    ) {
        double scale = clampScale(requestedScale);
        double centerX = currentX + currentPixelWidth / 2.0D;
        double centerY = currentY + currentPixelHeight / 2.0D;
        int pixelWidth = (int) Math.ceil(logicalWidth * scale);
        int pixelHeight = (int) Math.ceil(logicalHeight * scale);
        int offsetX = (int) Math.round(centerX - pixelWidth / 2.0D) - 8;
        int offsetY = (int) Math.round(centerY - pixelHeight / 2.0D);
        return new ScaledLayout(offsetX, offsetY, pixelWidth, pixelHeight, scale);
    }
}
