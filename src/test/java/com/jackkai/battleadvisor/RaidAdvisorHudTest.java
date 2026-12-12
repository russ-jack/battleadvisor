package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RaidAdvisorHudTest {
    @Test
    void bossIdentityCardFitsBelowTheModelAndAboveTheRules() {
        RaidAdvisorHud.BossIdentityLayout layout = RaidAdvisorHud.bossIdentityLayout(241, 141, 500, 270);

        assertEquals(249, layout.x());
        assertEquals(315, layout.y());
        assertEquals(259, layout.width());
        assertEquals(40, layout.height());
        assertTrue(layout.y() + layout.height() <= 141 + 270 - 50,
            "The identity card must not cover the rules area");
        assertTrue(layout.x() + layout.width() <= 241 + 500 * 55 / 100,
            "The identity card must stay inside the boss side of the lobby");
    }
}
