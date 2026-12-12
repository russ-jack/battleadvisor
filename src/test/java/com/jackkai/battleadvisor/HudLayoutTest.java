package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HudLayoutTest {
    @Test
    void zoomInKeepsThePanelCenterAndReallyDoublesItsSize() {
        HudLayout.ScaledLayout layout = HudLayout.scaleAroundCenter(100, 50, 348, 184, 348, 184, 2.0D);

        assertEquals(696, layout.pixelWidth());
        assertEquals(368, layout.pixelHeight());
        assertEquals(2.0D, layout.scale());
        assertEquals(274.0D, layout.offsetX() + 8 + layout.pixelWidth() / 2.0D);
        assertEquals(142.0D, layout.offsetY() + layout.pixelHeight() / 2.0D);
    }

    @Test
    void zoomOutKeepsThePanelCenterAndUsesTheRequestedScale() {
        HudLayout.ScaledLayout layout = HudLayout.scaleAroundCenter(100, 50, 348, 184, 348, 184, 0.5D);

        assertEquals(174, layout.pixelWidth());
        assertEquals(92, layout.pixelHeight());
        assertEquals(0.5D, layout.scale());
        assertEquals(274.0D, layout.offsetX() + 8 + layout.pixelWidth() / 2.0D);
        assertEquals(142.0D, layout.offsetY() + layout.pixelHeight() / 2.0D);
    }

    @Test
    void negativeEdgePositionsAreNotClampedBackOnScreen() {
        HudLayout.ScaledLayout layout = HudLayout.scaleAroundCenter(-200, -80, 348, 184, 348, 184, 2.0D);

        assertEquals(-382, layout.offsetX());
        assertEquals(-172, layout.offsetY());
        assertEquals(2.0D, layout.scale());
    }

    @Test
    void scaleLimitsAreWideButFinite() {
        assertEquals(0.40D, HudLayout.clampScale(0.01D));
        assertEquals(3.0D, HudLayout.clampScale(50.0D));
        assertEquals(1.0D, HudLayout.clampScale(Double.NaN));
    }

    @Test
    void detectsAllFourCornersButNotTheCenterOrOutside() {
        assertEquals(new HudLayout.Corner(-1, -1),
            HudLayout.cornerAt(101, 51, 100, 50, 200, 100, 12));
        assertEquals(new HudLayout.Corner(1, -1),
            HudLayout.cornerAt(299, 51, 100, 50, 200, 100, 12));
        assertEquals(new HudLayout.Corner(-1, 1),
            HudLayout.cornerAt(101, 149, 100, 50, 200, 100, 12));
        assertEquals(new HudLayout.Corner(1, 1),
            HudLayout.cornerAt(299, 149, 100, 50, 200, 100, 12));
        assertNull(HudLayout.cornerAt(200, 100, 100, 50, 200, 100, 12));
        assertNull(HudLayout.cornerAt(99, 50, 100, 50, 200, 100, 12));
    }

    @Test
    void bottomRightDragGrowsAndShrinksAroundTheOriginalCenter() {
        HudLayout.ResizeSession session = new HudLayout.ResizeSession(
            new HudLayout.Corner(1, 1), 300, 150, 100, 50, 200, 100, 1.0D);

        HudLayout.ScaledLayout grown = session.update(400, 200, 200, 100);
        HudLayout.ScaledLayout shrunk = session.update(250, 125, 200, 100);

        assertEquals(2.0D, grown.scale());
        assertEquals(400, grown.pixelWidth());
        assertEquals(200, grown.pixelHeight());
        assertEquals(200.0D, grown.offsetX() + 8 + grown.pixelWidth() / 2.0D);
        assertEquals(100.0D, grown.offsetY() + grown.pixelHeight() / 2.0D);
        assertEquals(0.5D, shrunk.scale());
        assertEquals(200.0D, shrunk.offsetX() + 8 + shrunk.pixelWidth() / 2.0D);
        assertEquals(100.0D, shrunk.offsetY() + shrunk.pixelHeight() / 2.0D);
    }

    @Test
    void topLeftDragOutwardAlsoGrowsThePanel() {
        HudLayout.ResizeSession session = new HudLayout.ResizeSession(
            new HudLayout.Corner(-1, -1), 100, 50, 100, 50, 200, 100, 1.0D);

        HudLayout.ScaledLayout layout = session.update(50, 25, 200, 100);

        assertEquals(1.5D, layout.scale());
        assertEquals(200.0D, layout.offsetX() + 8 + layout.pixelWidth() / 2.0D);
        assertEquals(100.0D, layout.offsetY() + layout.pixelHeight() / 2.0D);
    }
}
