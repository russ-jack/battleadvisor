package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

class BreedingAdvisorTest {

    @Test
    void trickRoomSetHasZeroSpeedIv() {
        var rec = BreedingAdvisor.recommend("porygon2", "doubles", "trick_room");
        assertNotNull(rec);
        assertEquals(0, rec.idealIvs().getOrDefault("spe", 31),
            "Trick Room Pokemon should have 0 Spe IV");
        assertTrue(rec.ivNotes().contains("0 Spe"),
            "IV notes should explain 0 Spe");
    }

    @Test
    void specialAttackerHasZeroAttackIv() {
        var rec = BreedingAdvisor.recommend("dragapult", "singles", "standard");
        assertNotNull(rec);
        assertEquals(0, rec.idealIvs().getOrDefault("atk", 31),
            "Special attacker should have 0 Atk IV");
    }

    @Test
    void physicalAttackerHasPerfectIvs() {
        var rec = BreedingAdvisor.recommend("garchomp", "singles", "standard");
        assertNotNull(rec);
        assertEquals(31, rec.idealIvs().getOrDefault("atk", 0),
            "Physical attacker should have 31 Atk IV");
        assertEquals(31, rec.idealIvs().getOrDefault("spe", 0),
            "Physical attacker should have 31 Spe IV");
    }

    @Test
    void vgcSupportHasFakeOut() {
        var rec = BreedingAdvisor.recommend("incineroar", "doubles", "standard");
        assertNotNull(rec);
        assertTrue(rec.idealMoves().contains("Fake Out"),
            "Incineroar should have Fake Out");
        assertEquals("Intimidate", rec.idealAbility(),
            "Incineroar should have Intimidate");
    }

    @Test
    void trickRoomNatureIsBraveOrQuiet() {
        var rec = BreedingAdvisor.recommend("conkeldurr", "singles", "trick_room");
        assertNotNull(rec);
        assertEquals("Brave", rec.idealNature(),
            "Physical TR sweeper should be Brave");
        assertTrue(rec.alternativeNatures().contains("Quiet") ||
                   rec.alternativeNatures().contains("Adamant"),
            "Should have alternative natures");
    }

    @Test
    void eggMovesHaveAlternatives() {
        var rec = BreedingAdvisor.recommend("gible", "singles", "standard");
        assertNotNull(rec);
        // Gible should have Outrage as egg move
        if (rec.eggMovesNeeded().contains("Outrage")) {
            assertTrue(rec.eggMoveFathers().containsKey("Outrage"),
                "Should list fathers for Outrage");
        }
    }

    @Test
    void warningsIncludeHiddenAbility() {
        var rec = BreedingAdvisor.recommend("grookey", "doubles", "standard");
        assertNotNull(rec);
        // Grassy Surge is hidden ability
        if (rec.idealAbility().equals("Grassy Surge")) {
            assertTrue(rec.warnings().stream().anyMatch(w -> w.contains("OCULTA") || w.contains("hidden")),
                "Should warn about hidden ability");
        }
    }

    @Test
    void genericRecommendationForUnknownSpecies() {
        var rec = BreedingAdvisor.recommend("unknownpokemon", "singles", "standard");
        assertNotNull(rec);
        assertTrue(rec.warnings().stream().anyMatch(w -> w.contains("genérica") || w.contains("No hay set")),
            "Should warn about generic recommendation");
    }

    @Test
    void availableArchetypesIncludeTrickRoom() {
        var archetypes = BreedingAdvisor.getAvailableArchetypes("porygon2");
        assertTrue(archetypes.contains("trick_room"),
            "Porygon2 should have trick_room archetype");
    }

    @Test
    void hasBreedingDataForKnownSpecies() {
        assertTrue(BreedingAdvisor.hasBreedingData("incineroar"),
            "Incineroar should have breeding data");
        assertTrue(BreedingAdvisor.hasBreedingData("garchomp"),
            "Garchomp should have breeding data");
        assertFalse(BreedingAdvisor.hasBreedingData("unknownpokemon"),
            "Unknown species should not have breeding data");
    }

    @Test
    void evSpreadIsValid() {
        var rec = BreedingAdvisor.recommend("incineroar", "doubles", "standard");
        assertNotNull(rec);
        int total = rec.recommendedEvs().values().stream().mapToInt(Integer::intValue).sum();
        assertTrue(total <= 510,
            "EV total should not exceed 510, got " + total);
    }

    @Test
    void abilityNotesAreInformative() {
        var rec = BreedingAdvisor.recommend("incineroar", "doubles", "standard");
        assertNotNull(rec);
        assertTrue(rec.abilityNotes().contains("Intimidate") || rec.abilityNotes().contains("Reduce"),
            "Ability notes should explain what Intimidate does");
    }
}
