package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwitchAdvisorTest {
    @Test
    void singlesAndDoublesLimitsUseActiveOpponentCount() {
        assertEquals(2, SwitchAdvisor.recommendationLimit(1));
        assertEquals(4, SwitchAdvisor.recommendationLimit(2));
        assertEquals(4, SwitchAdvisor.recommendationLimit(3));
    }

    @Test
    void identicalSpeciesAtSameHpRemainIndependentCandidates() {
        MoveData tackle = tackle(35);
        PokemonView first = pokemon("Clone", PokemonType.NORMAL, 100, 100, tackle);
        PokemonView second = pokemon("Clone", PokemonType.NORMAL, 100, 100, tackle);

        List<SwitchAdvisor.Candidate> result = SwitchAdvisor.computeRecommendations(
            List.of(first, second), opponent(), BattleConditions.CLEAR, 2, false);

        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(candidate -> candidate.pokemon() == first));
        assertTrue(result.stream().anyMatch(candidate -> candidate.pokemon() == second));
    }

    @Test
    void faintedBenchPokemonAreExcluded() {
        PokemonView fainted = pokemon("Fainted", PokemonType.NORMAL, 0, 100, tackle(35));
        PokemonView living = pokemon("Living", PokemonType.NORMAL, 100, 100, tackle(35));

        List<SwitchAdvisor.Candidate> result = SwitchAdvisor.computeRecommendations(
            List.of(fainted, living), opponent(), BattleConditions.CLEAR, 4, false);

        assertEquals(1, result.size());
        assertEquals("living", result.get(0).pokemon().speciesId());
    }

    @Test
    void realFieldWeatherChangesRecommendationDamage() {
        MoveData flamethrower = MoveData.special(
            "flamethrower", "Flamethrower", "Lanzallamas", PokemonType.FIRE, 90, 100, 0)
            .withPp(15, 15);
        PokemonView fire = pokemon("Fire", PokemonType.FIRE, 200, 200, flamethrower);

        SwitchAdvisor.Candidate clear = SwitchAdvisor.computeRecommendations(
            List.of(fire), opponent(), BattleConditions.CLEAR, 2, false).get(0);
        SwitchAdvisor.Candidate sunny = SwitchAdvisor.computeRecommendations(
            List.of(fire), opponent(), BattleConditions.CLEAR.withWeather(BattleConditions.Weather.SUN), 2, false)
            .get(0);

        assertTrue(sunny.bestMove().maxDamage() > clear.bestMove().maxDamage());
    }

    @Test
    void lethalHazardEntryIsBlockedWhileActiveIsAlive() {
        PokemonView frail = pokemon("Frail", PokemonType.FIRE, 1, 100, tackle(35));
        PokemonView safe = pokemon("Safe", PokemonType.NORMAL, 100, 100, tackle(35));
        BattleConditions spikes = BattleConditions.CLEAR.withSpikes(true);

        List<SwitchAdvisor.Candidate> result = SwitchAdvisor.computeRecommendations(
            List.of(frail, safe), opponent(), spikes, 4, false);

        assertEquals(1, result.size());
        assertEquals("safe", result.get(0).pokemon().speciesId());
    }

    @Test
    void faintingEntriesRemainAvailableForForcedReplacement() {
        PokemonView frail = pokemon("Frail", PokemonType.FIRE, 1, 100, tackle(35));
        BattleConditions spikes = BattleConditions.CLEAR.withSpikes(true);

        List<SwitchAdvisor.Candidate> result = SwitchAdvisor.computeRecommendations(
            List.of(frail), opponent(), spikes, 4, true);

        assertEquals(1, result.size());
        assertTrue(result.get(0).reasonEs().contains("caería al entrar"));
    }

    @Test
    void cacheKeyChangesWithActivePokemonPpAndConditions() {
        PokemonView active = pokemon("Alpha", PokemonType.NORMAL, 100, 100, tackle(35));
        PokemonView bench = pokemon("Beta", PokemonType.WATER, 120, 120, tackle(35));
        PokemonView opponent = opponent();
        BattleSnapshot original = snapshot(active, bench, opponent, BattleConditions.CLEAR);

        String originalKey = SwitchAdvisor.buildCacheKey(original, 1);
        String switchedKey = SwitchAdvisor.buildCacheKey(snapshot(bench, active, opponent, BattleConditions.CLEAR), 1);
        PokemonView lowerPpBench = pokemon("Beta", PokemonType.WATER, 120, 120, tackle(34));
        String ppKey = SwitchAdvisor.buildCacheKey(snapshot(active, lowerPpBench, opponent, BattleConditions.CLEAR), 1);
        String weatherKey = SwitchAdvisor.buildCacheKey(snapshot(
            active, bench, opponent, BattleConditions.CLEAR.withWeather(BattleConditions.Weather.RAIN)), 1);

        assertNotEquals(originalKey, switchedKey);
        assertNotEquals(originalKey, ppKey);
        assertNotEquals(originalKey, weatherKey);
    }

    @Test
    void emptyInputsReturnNoCandidates() {
        assertTrue(SwitchAdvisor.computeRecommendations(
            List.of(), opponent(), BattleConditions.CLEAR, 2, false).isEmpty());
        assertTrue(SwitchAdvisor.computeRecommendations(
            null, opponent(), BattleConditions.CLEAR, 2, false).isEmpty());
        assertTrue(SwitchAdvisor.computeRecommendations(
            List.of(pokemon("Living", PokemonType.NORMAL, 100, 100, tackle(35))),
            opponent(), BattleConditions.CLEAR, 0, false).isEmpty());
    }

    private static BattleSnapshot snapshot(
        PokemonView active,
        PokemonView bench,
        PokemonView opponent,
        BattleConditions conditions
    ) {
        return new BattleSnapshot(
            active, List.of(bench), opponent, new OpponentMemory(), conditions, 1, 1L, "");
    }

    private static PokemonView opponent() {
        return PokemonView.builder()
            .name("Opponent")
            .speciesId("opponent")
            .types(List.of(PokemonType.NORMAL))
            .level(50)
            .currentHp(200)
            .maxHp(200)
            .attack(180)
            .defence(140)
            .specialAttack(180)
            .specialDefence(140)
            .speed(150)
            .playerSide(false)
            .build();
    }

    private static PokemonView pokemon(
        String name,
        PokemonType type,
        int currentHp,
        int maxHp,
        MoveData move
    ) {
        return PokemonView.builder()
            .name(name)
            .speciesId(TextUtils.normalize(name))
            .types(List.of(type))
            .level(50)
            .currentHp(currentHp)
            .maxHp(maxHp)
            .attack(180)
            .defence(140)
            .specialAttack(180)
            .specialDefence(140)
            .speed(150)
            .moves(List.of(move))
            .playerSide(true)
            .build();
    }

    private static MoveData tackle(int currentPp) {
        return MoveData.physical("tackle", "Tackle", "Placaje", PokemonType.NORMAL, 40, 100, 0)
            .withPp(currentPp, 35);
    }
}
