package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeamAdvisorEngineTest {
    @Test
    void recommendsSuperEffectiveCoverageAgainstARaidBoss() {
        PokemonView gardevoir = PokemonView.builder()
            .name("Gardevoir")
            .speciesId("gardevoir")
            .types(List.of(PokemonType.PSYCHIC, PokemonType.FAIRY))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(200)
            .defence(200)
            .specialAttack(350)
            .specialDefence(200)
            .speed(260)
            .moves(List.of(MoveDatabase.get("moonblast"), MoveDatabase.get("psychic")))
            .playerSide(true)
            .build();
        PokemonView normalAttacker = PokemonView.builder()
            .name("Normal")
            .speciesId("normal")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(200)
            .defence(200)
            .specialAttack(350)
            .specialDefence(200)
            .speed(260)
            .moves(List.of(MoveDatabase.get("doubleedge")))
            .playerSide(true)
            .build();

        List<TeamAdvisorEngine.Candidate> result = TeamAdvisorEngine.recommend(
            List.of(normalAttacker, gardevoir), List.of(PokemonType.DARK, PokemonType.FIGHTING), 5);

        assertEquals(2, result.size());
        assertEquals("gardevoir", result.get(0).pokemon().speciesId());
        assertNotNull(result.get(0).bestMove());
        assertTrue(result.get(0).bestMove().effectiveness() >= 2.0D);
        assertEquals("moonblast", result.get(0).bestMove().move().id());
    }

    @Test
    void zeroPpMovesAreExcludedFromRaidRecommendations() {
        PokemonView candidate = PokemonView.builder()
            .name("No PP")
            .speciesId("nopp")
            .types(List.of(PokemonType.FIRE))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .specialAttack(300)
            .moves(List.of(MoveDatabase.get("flamethrower").withPp(0, 24)))
            .playerSide(true)
            .build();

        List<TeamAdvisorEngine.Candidate> result = TeamAdvisorEngine.recommend(
            List.of(candidate), List.of(PokemonType.GRASS), 5);

        assertEquals(1, result.size());
        assertTrue(result.get(0).moves().isEmpty());
        assertTrue(result.get(0).reasonEs().contains("Sin ataque"));
    }
}
