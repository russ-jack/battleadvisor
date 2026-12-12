package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BeginnerTextTest {
    @Test
    void explainsEffectivenessWithoutCompetitiveJargon() {
        assertEquals("es doble súper eficaz", BeginnerText.effectiveness(4.0D));
        assertEquals("es súper eficaz", BeginnerText.effectiveness(2.0D));
        assertEquals("tiene daño normal", BeginnerText.effectiveness(1.0D));
        assertEquals("es poco eficaz", BeginnerText.effectiveness(0.5D));
        assertEquals("no afecta", BeginnerText.effectiveness(0.0D));
    }

    @Test
    void expandsPartyAndPcLocations() {
        assertEquals("Equipo 2", BeginnerText.location("E2"));
        assertEquals("Caja 5 · Hueco 28", BeginnerText.location("C5-H28"));
        assertEquals("PC", BeginnerText.location("pc"));
    }
}
