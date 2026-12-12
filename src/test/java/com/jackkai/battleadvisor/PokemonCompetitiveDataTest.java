package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PokemonCompetitiveDataTest {
    @Test
    void statsAreRecomputedForDiosesmonLevelCaps() {
        PokemonCompetitiveData.load();
        PokemonCompetitiveData garchomp = PokemonCompetitiveData.findBySpecies("garchomp");

        assertNotNull(garchomp);
        Map<String, Integer> level100 = garchomp.getStatsAtLevel(100);
        Map<String, Integer> level50 = garchomp.getStatsAtLevel(50);

        assertTrue(level50.get("spe") < level100.get("spe"));
        assertTrue(level50.get("atk") < level100.get("atk"));
        assertEquals(garchomp.getSpeedAtLevel(50), level50.get("spe"));
        assertTrue(garchomp.getMaxSpeedAtLevel(50) >= garchomp.getSpeedAtLevel(50));
        assertTrue(garchomp.getScarfSpeedAtLevel(50) > garchomp.getMaxSpeedAtLevel(50));
    }

    @Test
    void setMovesOutsideTheLocalTableUseCobblemonOrAnEstimate() {
        PokemonCompetitiveData data = new PokemonCompetitiveData();
        data.species = "testmon";
        data.level = 100;
        data.baseStats = Map.of("hp", 80, "atk", 100, "def", 90, "spa", 90, "spd", 90, "spe", 100);
        data.moves = java.util.List.of("Rayo Inventado", "earthquake");
        data.prepare();

        assertNotNull(data.getMoveList());
        assertEquals(2, data.getMoveList().size());
        assertEquals(PokemonType.GROUND, data.getMoveList().get(1).type());
        assertTrue(data.getMoveList().get(0).estimated());
    }

    @Test
    void assumedStabIsMarkedAsAnEstimate() {
        MoveData assumed = MoveData.assumed(
            "assumed-dragon", "STAB Dragón", PokemonType.DRAGON, MoveData.Category.PHYSICAL);

        assertTrue(assumed.isDamaging());
        assertTrue(assumed.estimated());
        assertFalse(assumed.hasKnownType() && assumed.type() == null);
        assertEquals(PokemonType.DRAGON, assumed.type());
        assertEquals(80, assumed.power());
    }
}
