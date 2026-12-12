package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TypeMatchupGuideTest {
    @Test
    void fairyShowsPoisonAndSteelAsEffectiveAttacksAndDragonAsImmunity() {
        TypeMatchupGuide.Summary summary = TypeMatchupGuide.against(List.of(PokemonType.FAIRY));

        assertEquals(2, summary.effectiveAttacks().size());
        assertTrue(summary.effectiveAttacks().stream().anyMatch(entry ->
            entry.attack() == PokemonType.POISON && entry.effectiveness() == 2.0D));
        assertTrue(summary.effectiveAttacks().stream().anyMatch(entry ->
            entry.attack() == PokemonType.STEEL && entry.effectiveness() == 2.0D));
        assertEquals(1, summary.immuneAttacks().size());
        assertEquals(PokemonType.DRAGON, summary.immuneAttacks().get(0).attack());
        assertTrue(summary.resistedAttacks().stream().anyMatch(entry ->
            entry.attack() == PokemonType.DARK && entry.effectiveness() == 0.5D));
    }

    @Test
    void dualTypesKeepFourTimesAndZeroMultipliers() {
        TypeMatchupGuide.Summary summary = TypeMatchupGuide.against(
            List.of(PokemonType.DRAGON, PokemonType.FLYING));

        assertTrue(summary.effectiveAttacks().stream().anyMatch(entry ->
            entry.attack() == PokemonType.ICE && entry.effectiveness() == 4.0D));
        assertTrue(summary.immuneAttacks().stream().anyMatch(entry ->
            entry.attack() == PokemonType.GROUND && entry.effectiveness() == 0.0D));
    }

    @Test
    void emptyTargetHasNoMadeUpMatchups() {
        TypeMatchupGuide.Summary summary = TypeMatchupGuide.against(List.of());

        assertTrue(summary.effectiveAttacks().isEmpty());
        assertTrue(summary.resistedAttacks().isEmpty());
        assertTrue(summary.immuneAttacks().isEmpty());
    }
}
