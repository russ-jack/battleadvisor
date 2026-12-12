package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpponentMemoryTest {
    @Test
    void recordsSpanishMovesAndItemsFromTheBattleLog() {
        OpponentMemory memory = new OpponentMemory();

        memory.parseLine(
            "[Crobat] ¡Crobat ha usado Tajo Aéreo en Tyranitar de Enoch!",
            "crobat",
            true
        );
        memory.parseLine(
            "Toxapex restored a little HP using its Black Sludge!",
            "toxapex",
            true
        );

        assertTrue(memory.getMoves("crobat").contains("Tajo Aéreo"));
        assertEquals("blacksludge", memory.getItem("toxapex"));
    }

    @Test
    void speciesSpecificMovesDoNotLeakToOtherOpponents() {
        OpponentMemory memory = new OpponentMemory();
        memory.recordMove("crobat", "Tajo Aéreo");

        assertTrue(memory.getMoves("toxapex").isEmpty());
        assertTrue(memory.getGlobalMoves().contains("Tajo Aéreo"));
    }

    @Test
    void playerLinesAreIgnored() {
        OpponentMemory memory = new OpponentMemory();
        memory.parseLine(
            "[Barco... de Jack_kai ha usado [Roca Afilada] en Crobat!",
            "crobat",
            false
        );

        assertFalse(memory.getMoves("crobat").contains("Roca Afilada"));
    }

    @Test
    void tracksPpUsesLastMoveAndRevealedAbility() {
        OpponentMemory memory = new OpponentMemory();
        memory.recordMove("kingdra", "Danza Lluvia");
        memory.recordMove("kingdra", "Danza Lluvia");
        memory.recordAbility("kingdra", "swiftswim");

        assertEquals(2, memory.getMoveUses("kingdra", "raindance"));
        assertEquals("raindance", memory.getLastMove("kingdra"));
        assertEquals("swiftswim", memory.getAbility("kingdra"));
        assertEquals(0, memory.getMoveUses("crobat", "raindance"));
    }

    @Test
    void resolvesKnownAndUnknownMoves() {
        MoveData airSlash = MoveResolver.resolve("Tajo Aéreo");
        assertNotNull(airSlash);
        assertEquals(PokemonType.FLYING, airSlash.type());
        assertFalse(airSlash.estimated());

        MoveData unknown = MoveResolver.resolve("Rayo Inventado");
        assertNotNull(unknown);
        assertTrue(unknown.estimated());
        assertEquals("TIPO ?", DamageAndMatchupEngine.analyzeMove(
            attacker(), defender(), unknown, BattleConditions.CLEAR
        ).effectivenessLabel());
    }

    private static PokemonView attacker() {
        return PokemonView.builder()
            .name("Garchomp")
            .speciesId("garchomp")
            .types(java.util.List.of(PokemonType.DRAGON, PokemonType.GROUND))
            .level(100)
            .currentHp(357)
            .maxHp(357)
            .attack(359)
            .specialAttack(176)
            .speed(333)
            .build();
    }

    private static PokemonView defender() {
        return PokemonView.builder()
            .name("Crobat")
            .speciesId("crobat")
            .types(java.util.List.of(PokemonType.POISON, PokemonType.FLYING))
            .level(100)
            .currentHp(310)
            .maxHp(310)
            .defence(226)
            .specialDefence(206)
            .build();
    }
}
