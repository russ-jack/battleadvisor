package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldEffectsTest {
    @Test
    void tailwindDoublesTheEffectiveSpeedUsedByTheEngine() {
        PokemonView player = pokemon("Player", PokemonType.ELECTRIC, 200, 200);
        PokemonView opponent = pokemon("Opponent", PokemonType.NORMAL, 90, 300);
        PokemonCompetitiveData set = speedSet(90);

        DamageAndMatchupEngine.SpeedMatchup normal = DamageAndMatchupEngine.compareSpeed(
            player, opponent, set, BattleConditions.CLEAR);
        DamageAndMatchupEngine.SpeedMatchup tailwind = DamageAndMatchupEngine.compareSpeed(
            player, opponent, set, BattleConditions.CLEAR.withTailwind(true, true));

        assertEquals(DamageAndMatchupEngine.SpeedVerdict.SLOWER, normal.verdict());
        assertEquals(400, tailwind.playerSpeed());
        assertEquals(DamageAndMatchupEngine.SpeedVerdict.TIE_OR_SCARF, tailwind.verdict());
    }

    @Test
    void trickRoomReversesWhoMovesFirst() {
        PokemonView player = pokemon("Fast", PokemonType.ELECTRIC, 500, 300);
        PokemonView opponent = pokemon("Slow", PokemonType.NORMAL, 90, 300);
        PokemonCompetitiveData set = speedSet(90);

        DamageAndMatchupEngine.SpeedMatchup normal = DamageAndMatchupEngine.compareSpeed(
            player, opponent, set, BattleConditions.CLEAR);
        DamageAndMatchupEngine.SpeedMatchup trickRoom = DamageAndMatchupEngine.compareSpeed(
            player, opponent, set, BattleConditions.CLEAR.withTrickRoom(true));

        assertEquals(DamageAndMatchupEngine.SpeedVerdict.FASTER, normal.verdict());
        assertEquals(DamageAndMatchupEngine.SpeedVerdict.SLOWER, trickRoom.verdict());
        assertTrue(trickRoom.trickRoom());
        assertTrue(trickRoom.labelEs().contains("TR"));
    }

    @Test
    void electricTerrainBoostsGroundedElectricAttacks() {
        PokemonView attacker = PokemonView.builder()
            .name("Miraidon")
            .speciesId("miraidon")
            .types(List.of(PokemonType.ELECTRIC, PokemonType.DRAGON))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .specialAttack(350)
            .attack(200)
            .speed(300)
            .playerSide(true)
            .build();
        PokemonView defender = pokemon("Defender", PokemonType.WATER, 100, 300);
        MoveData thunderbolt = MoveDatabase.get("thunderbolt");

        DamageAndMatchupEngine.DamageRoll clear = DamageAndMatchupEngine.estimateDamage(
            attacker, defender, thunderbolt, BattleConditions.CLEAR, true);
        DamageAndMatchupEngine.DamageRoll terrain = DamageAndMatchupEngine.estimateDamage(
            attacker, defender, thunderbolt,
            BattleConditions.CLEAR.withTerrain(BattleConditions.Terrain.ELECTRIC), true);

        assertTrue(terrain.maxDamage() > clear.maxDamage());
        assertEquals(Math.floor(clear.maxDamage() * 1.3D), terrain.maxDamage(), 2.0D);
    }

    @Test
    void grassyTerrainHalvesEarthquakeAgainstGroundedTargets() {
        PokemonView attacker = PokemonView.builder()
            .name("Garchomp")
            .speciesId("garchomp")
            .types(List.of(PokemonType.DRAGON, PokemonType.GROUND))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(350)
            .specialAttack(200)
            .speed(300)
            .playerSide(true)
            .build();
        PokemonView defender = pokemon("Defender", PokemonType.STEEL, 100, 300);
        MoveData earthquake = MoveDatabase.get("earthquake");

        DamageAndMatchupEngine.DamageRoll clear = DamageAndMatchupEngine.estimateDamage(
            attacker, defender, earthquake, BattleConditions.CLEAR, true);
        DamageAndMatchupEngine.DamageRoll terrain = DamageAndMatchupEngine.estimateDamage(
            attacker, defender, earthquake,
            BattleConditions.CLEAR.withTerrain(BattleConditions.Terrain.GRASSY), true);

        assertTrue(terrain.maxDamage() < clear.maxDamage());
        assertEquals(Math.floor(clear.maxDamage() * 0.5D), terrain.maxDamage(), 2.0D);
    }

    @Test
    void stealthRockUsesTypeEffectivenessAndFlyingIgnoresSpikes() {
        PokemonView charizard = PokemonView.builder()
            .name("Charizard")
            .speciesId("charizard")
            .types(List.of(PokemonType.FIRE, PokemonType.FLYING))
            .level(50)
            .currentHp(150)
            .maxHp(150)
            .build();
        BattleConditions hazards = BattleConditions.CLEAR
            .withStealthRock(true)
            .withSpikes(true)
            .withSpikes(true)
            .withSpikes(true)
            .withSpikes(true);

        assertEquals(3, hazards.spikesOnPlayer());
        assertEquals(50.0D, DamageAndMatchupEngine.incomingHazardPercent(charizard, hazards), 0.01D);
    }

    @Test
    void priorityIsExplainedInTheRecommendation() {
        PokemonView player = PokemonView.builder()
            .name("Scizor")
            .speciesId("scizor")
            .types(List.of(PokemonType.BUG, PokemonType.STEEL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(350)
            .defence(200)
            .specialDefence(200)
            .speed(100)
            .moves(List.of(MoveDatabase.get("bulletpunch")))
            .playerSide(true)
            .build();
        PokemonView opponent = PokemonView.builder()
            .name("Gengar")
            .speciesId("gengar")
            .types(List.of(PokemonType.GHOST, PokemonType.POISON))
            .level(100)
            .currentHp(40)
            .maxHp(300)
            .defence(100)
            .specialDefence(100)
            .speed(400)
            .playerSide(false)
            .build();
        BattleSnapshot snapshot = new BattleSnapshot(
            player, List.of(), opponent, new OpponentMemory(), BattleConditions.CLEAR,
            2, System.currentTimeMillis(), "");

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertEquals(1, analysis.bestMove().priority());
        assertTrue(analysis.reasonEs().contains("Prioridad +1"));
    }

    private static PokemonView pokemon(String name, PokemonType type, int speed, int hp) {
        return PokemonView.builder()
            .name(name)
            .speciesId(TextUtils.normalize(name))
            .types(List.of(type))
            .level(100)
            .currentHp(hp)
            .maxHp(hp)
            .attack(200)
            .defence(150)
            .specialAttack(200)
            .specialDefence(150)
            .speed(speed)
            .build();
    }

    private static PokemonCompetitiveData speedSet(int baseSpeed) {
        PokemonCompetitiveData set = new PokemonCompetitiveData();
        set.level = 100;
        set.baseStats = Map.of("hp", 80, "atk", 90, "def", 80, "spa", 90, "spd", 80, "spe", baseSpeed);
        set.prepare();
        return set;
    }
}
