package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TypeChartTest {
    @Test
    void immunitiesAreExact() {
        assertEquals(0.0D, PokemonType.GROUND.effectivenessAgainst(PokemonType.FLYING));
        assertEquals(0.0D, PokemonType.DRAGON.effectivenessAgainst(PokemonType.FAIRY));
        assertEquals(0.0D, PokemonType.NORMAL.effectivenessAgainst(PokemonType.GHOST));
        assertEquals(0.0D, PokemonType.FIGHTING.effectivenessAgainst(PokemonType.GHOST));
        assertEquals(0.0D, PokemonType.ELECTRIC.effectivenessAgainst(PokemonType.GROUND));
        assertEquals(0.0D, PokemonType.POISON.effectivenessAgainst(PokemonType.STEEL));
        assertEquals(0.0D, PokemonType.PSYCHIC.effectivenessAgainst(PokemonType.DARK));
    }

    @Test
    void dualTypesMultiplyToFourTimes() {
        assertEquals(4.0D, PokemonType.effectivenessAgainst(
            PokemonType.ICE, List.of(PokemonType.DRAGON, PokemonType.FLYING)));
        assertEquals(4.0D, PokemonType.effectivenessAgainst(
            PokemonType.FIGHTING, List.of(PokemonType.ICE, PokemonType.ROCK)));
        assertEquals(0.25D, PokemonType.effectivenessAgainst(
            PokemonType.FIRE, List.of(PokemonType.WATER, PokemonType.ROCK)));
    }

    @Test
    void stabRelevantMatchupsAreCorrect() {
        assertEquals(2.0D, PokemonType.FIRE.effectivenessAgainst(PokemonType.GRASS));
        assertEquals(2.0D, PokemonType.FAIRY.effectivenessAgainst(PokemonType.DRAGON));
        assertEquals(2.0D, PokemonType.STEEL.effectivenessAgainst(PokemonType.FAIRY));
        assertEquals(0.5D, PokemonType.STEEL.effectivenessAgainst(PokemonType.STEEL));
    }

    @Test
    void labelsMatchHudContract() {
        assertEquals("4x", PokemonType.formatMultiplier(4.0D));
        assertEquals("2x", PokemonType.formatMultiplier(2.0D));
        assertEquals("1x", PokemonType.formatMultiplier(1.0D));
        assertEquals("0.5x", PokemonType.formatMultiplier(0.5D));
        assertEquals("0.25x", PokemonType.formatMultiplier(0.25D));
        assertEquals("0x", PokemonType.formatMultiplier(0.0D));
    }
}
