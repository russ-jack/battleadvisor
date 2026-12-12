package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleLogParserTest {
    @Test
    void parsesSpanishLineWithActorTagAndPossessiveTarget() {
        BattleLogParser.MoveUse use = BattleLogParser.parseMoveUse(
            "[Crobat] ¡Crobat ha usado Tajo Aéreo en Tyranitar de Enoch!"
        );

        assertNotNull(use);
        assertEquals("Crobat", use.actor());
        assertEquals("Tajo Aéreo", use.moveName());
        assertEquals("Tyranitar", use.target());
        assertFalse(use.revealed());
    }

    @Test
    void parsesTruncatedActorAndBracketedMoveName() {
        BattleLogParser.MoveUse use = BattleLogParser.parseMoveUse(
            "[Barco... de Jack_kai ha usado [Roca Afilada] en Crobat!"
        );

        assertNotNull(use);
        assertEquals("Barco...", use.actor());
        assertEquals("Roca Afilada", use.moveName());
        assertEquals("Crobat", use.target());
    }

    @Test
    void parsesDiosesmonOpponentMoveWithPlayerNameOnlyInTarget() {
        BattleLogParser.MoveUse use = BattleLogParser.parseMoveUse(
            "¡Excadrill de TOT19725 ha usado [Trampa Rocas] en Starmie de jack_kai!"
        );

        assertNotNull(use);
        assertEquals("Excadrill", use.actor());
        assertEquals("Trampa Rocas", use.moveName());
        assertEquals("Starmie", use.target());
    }

    @Test
    void parsesEnglishOpposingLine() {
        BattleLogParser.MoveUse use = BattleLogParser.parseMoveUse(
            "The opposing Toxapex used Scald on Garchomp!"
        );

        assertNotNull(use);
        assertEquals("Toxapex", use.actor());
        assertEquals("Scald", use.moveName());
        assertEquals("Garchomp", use.target());
    }

    @Test
    void acceptsUsioForm() {
        BattleLogParser.MoveUse use = BattleLogParser.parseMoveUse(
            "Gengar usó Bola Sombra en Crobat!"
        );

        assertNotNull(use);
        assertEquals("Gengar", use.actor());
        assertEquals("Bola Sombra", use.moveName());
    }

    @Test
    void parsesRevealedMoves() {
        BattleLogParser.MoveUse use = BattleLogParser.parseMoveUse("Crobat reveló Tajo Aéreo!");
        assertNotNull(use);
        assertTrue(use.revealed());
        assertEquals("Crobat", use.actor());
        assertEquals("Tajo Aéreo", use.moveName());

        use = BattleLogParser.parseMoveUse("Se ha revelado Bola Sombra de Gengar!");
        assertNotNull(use);
        assertTrue(use.revealed());
        assertEquals("Bola Sombra", use.moveName());
    }

    @Test
    void parsesTurnNumbers() {
        assertEquals(4, BattleLogParser.parseTurn("Turno 4"));
        assertEquals(12, BattleLogParser.parseTurn("Turn 12: Crobat used Return!"));
        assertEquals(-1, BattleLogParser.parseTurn("Crobat used Return!"));
    }

    @Test
    void ignoresUnrelatedLines() {
        assertNull(BattleLogParser.parseMoveUse("¡Un golpe crítico!"));
        assertNull(BattleLogParser.parseMoveUse("Es súper eficaz."));
        assertNull(BattleLogParser.parseMoveUse(""));
    }

    @Test
    void cleansBracketsAndPunctuationFromNames() {
        assertEquals("Roca Afilada", BattleLogParser.cleanMoveName("[Roca Afilada]"));
        assertEquals("Roca Afilada", BattleLogParser.cleanMoveName("«Roca Afilada»!"));
        assertEquals("Crobat", BattleLogParser.cleanActor("[Crobat]"));
        assertEquals("Crobat", BattleLogParser.cleanActor("The opposing Crobat"));
    }
}
