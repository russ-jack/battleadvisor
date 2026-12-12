package com.jackkai.battleadvisor;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompetitiveSetsTest {
    @Test
    void bundledSetsLoadAndResolve() {
        PokemonCompetitiveData.load();

        PokemonCompetitiveData whimsicott = PokemonCompetitiveData.findBySpecies("whimsicott");
        assertNotNull(whimsicott);
        assertEquals(List.of(PokemonType.GRASS, PokemonType.FAIRY), whimsicott.getTypeList());
        assertEquals("leftovers", whimsicott.item);
        assertTrue(whimsicott.getMaxSpeed() > 0);

        PokemonCompetitiveData salamence = PokemonCompetitiveData.findBySpecies("salamence");
        assertNotNull(salamence);
        assertEquals(135, salamence.baseStats.get("atk"));
        assertTrue(salamence.getMoveList().stream().anyMatch(move -> move.id().equals("dragondance")));

        // Diosesmon includes Mega Showdown, so Mega forms must remain separate
        // from (and must not overwrite) their base species sets.
        PokemonCompetitiveData megaSalamence = PokemonCompetitiveData.find("salamence", "mega");
        assertNotNull(megaSalamence);
        assertEquals(145, megaSalamence.baseStats.get("atk"));
        assertEquals("aerilate", megaSalamence.ability);
        assertTrue(megaSalamence.getMoveList().stream().anyMatch(move -> move.id().equals("doubleedge")));

        assertEquals(PokemonCompetitiveData.findBySpecies("gengar"), PokemonCompetitiveData.find("gengar", "gmax"),
            "An unrelated form must not inherit the Mega set");

        PokemonCompetitiveData megaCharizardX = PokemonCompetitiveData.find("charizard", "megax");
        assertNotNull(megaCharizardX);
        assertEquals(List.of(PokemonType.FIRE, PokemonType.DRAGON), megaCharizardX.getTypeList());

        PokemonCompetitiveData megaKangaskhan = PokemonCompetitiveData.find("kangaskhan", "mega");
        assertNotNull(megaKangaskhan);
        assertEquals(125, megaKangaskhan.baseStats.get("atk"));
        assertEquals("parentalbond", megaKangaskhan.ability);
        assertEquals(megaKangaskhan, PokemonCompetitiveData.findBySpecies("Mega Kangaskhan"));
        assertEquals(95, PokemonCompetitiveData.findBySpecies("kangaskhan").baseStats.get("atk"));
        assertTrue(megaKangaskhan.getMoveList().stream().anyMatch(move -> move.id().equals("fakeout")));

        PokemonCompetitiveData landorus = PokemonCompetitiveData.find("landorus", "therian");
        assertNotNull(landorus);
        assertEquals("landorus", landorus.species);
        assertEquals("sheerforce", PokemonCompetitiveData.findBySpecies("landorus").ability);

        PokemonCompetitiveData zacian = PokemonCompetitiveData.findBySpecies("zacian");
        assertNotNull(zacian);
        assertEquals(List.of(PokemonType.FAIRY), zacian.getTypeList());
        assertEquals("rustedsword", PokemonCompetitiveData.find("zacian", "crowned").item);
    }

    @Test
    void expertSetsIncludeSourceFormatRoleAndStrategy() {
        PokemonCompetitiveData amoonguss = PokemonCompetitiveData.findBySpecies("amoonguss");
        assertNotNull(amoonguss);
        assertEquals("Smogon dex", amoonguss.source);
        assertEquals("gen9doublesou", amoonguss.format);
        assertTrue(amoonguss.sourceLabelEs().contains("Redirection Support"));
        assertTrue(amoonguss.strategyEs().contains("Espora"));
        assertTrue(amoonguss.getMoveList().stream().anyMatch(move -> move.id().equals("ragepowder")));

        PokemonCompetitiveData blissey = PokemonCompetitiveData.findBySpecies("blissey");
        assertNotNull(blissey);
        assertTrue(blissey.getMoveList().stream().anyMatch(move -> move.id().equals("seismictoss")));
        assertTrue(blissey.roleEs().contains("Muro"));
        assertTrue(PokemonCompetitiveData.alternatives("dragonite").size() > 1,
            "The expert library must expose alternative sets per species");
    }

    @Test
    void jsonContainsLargeCompleteExpertLibrary() throws Exception {
        Gson gson = new Gson();
        try (InputStream input = getClass().getResourceAsStream("/assets/battleadvisor/data/competitive_sets.json")) {
            assertNotNull(input);
            JsonObject root = gson.fromJson(new InputStreamReader(input, StandardCharsets.UTF_8), JsonObject.class);
            JsonObject sets = root.getAsJsonObject("sets");
            assertNotNull(sets);
            assertTrue(sets.size() >= 1000, "Expected the large offline expert library");

            for (Map.Entry<String, JsonElement> entry : sets.entrySet()) {
                JsonObject set = entry.getValue().getAsJsonObject();
                assertTrue(set.getAsJsonArray("types").size() >= 1, entry.getKey() + " lacks types");
                assertEquals(6, set.getAsJsonObject("baseStats").size(), entry.getKey() + " lacks base stats");
                assertEquals(4, set.getAsJsonArray("moves").size(), entry.getKey() + " must have 4 moves");

                for (JsonElement move : set.getAsJsonArray("moves")) {
                    String id = move.getAsString();
                    assertNotNull(MoveDatabase.get(id), entry.getKey() + " uses unknown move " + id);
                }
            }
        }
    }
}
