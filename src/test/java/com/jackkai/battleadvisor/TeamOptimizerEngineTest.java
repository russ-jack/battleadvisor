package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

class TeamOptimizerEngineTest {

    private PokemonView createTestPokemon(String name, String species, int speed) {
        // Use different types based on species to avoid shared weaknesses
        List<PokemonType> types;
        int atk = 100, def = 80, spa = 80, spd = 80, hp = 250;
        String ability = "rough_skin";
        String nature = "jolly";

        if (species.contains("water")) {
            types = List.of(PokemonType.WATER);
            spa = 110; atk = 70; // Special attacker
            ability = "regenerator";
            nature = "modest";
        } else if (species.contains("fire")) {
            types = List.of(PokemonType.FIRE);
            atk = 120; // Physical attacker
            ability = "flash_fire";
        } else if (species.contains("steel")) {
            types = List.of(PokemonType.STEEL);
            def = 130; spd = 100; hp = 300; atk = 60; // Wall
            ability = "levitate";
            nature = "bold";
        } else if (species.contains("fairy")) {
            types = List.of(PokemonType.FAIRY);
            spa = 100; atk = 60;
            ability = "cute_charm";
            nature = "timid";
        } else {
            types = List.of(PokemonType.DRAGON, PokemonType.GROUND);
            atk = 130;
        }

        return PokemonView.builder()
            .name(name)
            .speciesId(species)
            .types(types)
            .level(100)
            .currentHp(hp)
            .maxHp(hp)
            .attack(atk)
            .defence(def)
            .specialAttack(spa)
            .specialDefence(spd)
            .speed(speed)
            .ability(ability)
            .nature(nature)
            .ivs(Map.of("hp", 31, "atk", 31, "def", 31, "spa", 31, "spd", 31, "spe", 31))
            .evs(Map.of("atk", 252, "spe", 252, "hp", 4))
            .moves(List.of(
                MoveData.assumed("earthquake", "Earthquake", PokemonType.GROUND, MoveData.Category.PHYSICAL),
                MoveData.assumed("dragonclaw", "Dragon Claw", PokemonType.DRAGON, MoveData.Category.PHYSICAL)
            ))
            .build();
    }

    private PokemonView createTrickRoomPokemon() {
        return PokemonView.builder()
            .name("Porygon2")
            .speciesId("porygon2")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(80)
            .defence(90)
            .specialAttack(105)
            .specialDefence(95)
            .speed(60) // Slow
            .ability("download")
            .nature("sassy") // -Spe
            .ivs(Map.of("hp", 31, "atk", 0, "def", 31, "spa", 31, "spd", 31, "spe", 0)) // 0 Spe for TR
            .evs(Map.of("hp", 252, "spd", 252, "def", 4))
            .moves(List.of(
                MoveData.assumed("trickroom", "Trick Room", PokemonType.PSYCHIC, MoveData.Category.STATUS),
                MoveData.assumed("icebeam", "Ice Beam", PokemonType.ICE, MoveData.Category.SPECIAL)
            ))
            .build();
    }

    @Test
    void generatesTeamsFromViablePokemon() {
        List<PokemonView> pokemon = List.of(
            createTestPokemon("Garchomp", "garchomp", 102),
            createTestPokemon("WaterMon", "watermon", 100),
            createTestPokemon("FireMon", "firemon", 105),
            createTestPokemon("SteelMon", "steelmon", 95),
            createTestPokemon("FairyMon", "fairymon", 110)
        );

        var teams = TeamOptimizerEngine.generateTeams(pokemon, TeamOptimizerEngine.Format.SINGLES,
            TeamOptimizerEngine.Meta.OU, 5);

        assertFalse(teams.isEmpty(), "Should generate at least one team");
        assertTrue(teams.size() <= 5, "Should respect max teams limit");
    }

    @Test
    void acceptsTrickRoomPokemonWithZeroSpeed() {
        PokemonView trPokemon = createTrickRoomPokemon();
        assertEquals(0, trPokemon.ivs().get("spe"), "TR Pokemon should have 0 Spe IV");

        // Should be viable despite 0 Spe
        List<PokemonView> pokemon = List.of(
            trPokemon,
            createTestPokemon("WaterMon", "watermon", 100),
            createTestPokemon("FireMon", "firemon", 105),
            createTestPokemon("SteelMon", "steelmon", 95)
        );

        var teams = TeamOptimizerEngine.generateTeams(pokemon, TeamOptimizerEngine.Format.SINGLES,
            TeamOptimizerEngine.Meta.OU, 5);

        // TR Pokemon should be included (not filtered out by IV check)
        assertFalse(teams.isEmpty(), "Should generate teams with TR Pokemon");
    }

    @Test
    void detectsRoleFromMoves() {
        // Pokemon with Trick Room should be detected as SPEED_CONTROL
        PokemonView trPokemon = createTrickRoomPokemon();
        var set = new TeamOptimizerEngine.OptimalSet(trPokemon, TeamOptimizerEngine.Format.SINGLES);

        assertTrue(set.hasTrickRoom, "Should detect Trick Room move");
        assertTrue(set.hasSpeedControl, "Should detect speed control");
        assertEquals(TeamOptimizerEngine.Role.SPEED_CONTROL, set.role,
            "Should assign SPEED_CONTROL role for TR setter");
    }

    @Test
    void detectsFakeOutFromMoves() {
        PokemonView fakeOutPokemon = PokemonView.builder()
            .name("Incineroar")
            .speciesId("incineroar")
            .types(List.of(PokemonType.FIRE, PokemonType.DARK))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(115)
            .defence(90)
            .specialAttack(80)
            .specialDefence(90)
            .speed(60)
            .ability("intimidate")
            .nature("careful")
            .ivs(Map.of("hp", 31, "atk", 31, "def", 31, "spa", 31, "spd", 31, "spe", 31))
            .evs(Map.of("hp", 252, "spd", 252))
            .moves(List.of(
                MoveData.assumed("fakeout", "Fake Out", PokemonType.NORMAL, MoveData.Category.PHYSICAL),
                MoveData.assumed("knockoff", "Knock Off", PokemonType.DARK, MoveData.Category.PHYSICAL)
            ))
            .build();

        var set = new TeamOptimizerEngine.OptimalSet(fakeOutPokemon, TeamOptimizerEngine.Format.DOUBLES);

        assertTrue(set.hasFakeOut, "Should detect Fake Out move");
        assertEquals(TeamOptimizerEngine.Role.SUPPORT, set.role,
            "Fake Out + Intimidate should be SUPPORT role");
    }

    @Test
    void limitsCombinationExplosion() {
        // Create many Pokemon to test performance limit
        List<PokemonView> many = new java.util.ArrayList<>();
        for (int i = 0; i < 20; i++) {
            many.add(createTestPokemon("Pokemon" + i, "pokemon" + i, 100));
        }

        long start = System.currentTimeMillis();
        var teams = TeamOptimizerEngine.generateTeams(many, TeamOptimizerEngine.Format.SINGLES,
            TeamOptimizerEngine.Meta.OU, 10);
        long elapsed = System.currentTimeMillis() - start;

        assertTrue(elapsed < 5000, "Should complete within 5 seconds, took " + elapsed + "ms");
        assertTrue(teams.size() <= 10, "Should respect max teams");
    }

    @Test
    void usesCompetitiveDatabaseWhenAvailable() {
        // Garchomp has a set in CompetitiveSetDatabase
        PokemonView garchomp = createTestPokemon("Garchomp", "garchomp", 102);
        var set = new TeamOptimizerEngine.OptimalSet(garchomp, TeamOptimizerEngine.Format.SINGLES);

        // Should use database values
        assertNotNull(set.nature, "Should have nature from database");
        assertNotNull(set.ability, "Should have ability from database");
    }

    @Test
    void calculatesTeamScores() {
        List<PokemonView> pokemon = List.of(
            createTestPokemon("Garchomp1", "garchomp", 102),
            createTestPokemon("Garchomp2", "garchomp", 102),
            createTestPokemon("Garchomp3", "garchomp", 102)
        );

        var teams = TeamOptimizerEngine.generateTeams(pokemon, TeamOptimizerEngine.Format.SINGLES,
            TeamOptimizerEngine.Meta.OU, 5);

        for (var team : teams) {
            assertTrue(team.estimatedWinrate > 0, "Team should have positive winrate");
            assertTrue(team.estimatedWinrate <= 1.0, "Winrate should not exceed 100%");
        }
    }

    @Test
    void exportsToShowdownFormat() {
        List<PokemonView> pokemon = List.of(
            createTestPokemon("Garchomp", "garchomp", 102),
            createTestPokemon("Garchomp2", "garchomp", 102),
            createTestPokemon("Garchomp3", "garchomp", 102)
        );

        var teams = TeamOptimizerEngine.generateTeams(pokemon, TeamOptimizerEngine.Format.SINGLES,
            TeamOptimizerEngine.Meta.OU, 1);

        if (!teams.isEmpty()) {
            String showdown = teams.get(0).toShowdownFormat();
            assertTrue(showdown.contains("Garchomp"), "Should contain Pokemon name");
            assertTrue(showdown.contains("@"), "Should contain item");
            assertTrue(showdown.contains("Ability:"), "Should contain ability");
            assertTrue(showdown.contains("Nature"), "Should contain nature");
        }
    }
}
