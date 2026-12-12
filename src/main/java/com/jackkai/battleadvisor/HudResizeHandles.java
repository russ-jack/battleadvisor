package com.jackkai.battleadvisor;

import net.minecraft.client.gui.GuiGraphics;

/** Screen-pixel corner handles shared by every resizable advisor panel. */
final class HudResizeHandles {
    private static final int COLOR = 0xFF7FD8FF;
    private static final int SIZE = 4;
    static final int HIT_SIZE = 12;

    private HudResizeHandles() {
    }

    static void draw(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + SIZE, y + SIZE, COLOR);
        graphics.fill(x + width - SIZE, y, x + width, y + SIZE, COLOR);
        graphics.fill(x, y + height - SIZE, x + SIZE, y + height, COLOR);
        graphics.fill(x + width - SIZE, y + height - SIZE, x + width, y + height, COLOR);
    }
}
