package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DamageAndMatchupEngineTest {
    private static PokemonView attacker() {
        return PokemonView.builder()
            .name("Charizard")
            .speciesId("charizard")
            .types(List.of(PokemonType.FIRE, PokemonType.FLYING))
            .level(100)
            .currentHp(297)
            .maxHp(297)
            .attack(293)
            .defence(192)
            .specialAttack(348)
            .specialDefence(206)
            .speed(328)
            .moves(List.of(MoveDatabase.get("flamethrower"), MoveDatabase.get("earthquake")))
            .playerSide(true)
            .build();
    }

    private static PokemonView defender() {
        return PokemonView.builder()
            .name("Venusaur")
            .speciesId("venusaur")
            .types(List.of(PokemonType.GRASS, PokemonType.POISON))
            .level(100)
            .currentHp(364)
            .maxHp(364)
            .attack(200)
            .defence(202)
            .specialAttack(236)
            .specialDefence(236)
            .speed(196)
            .moves(List.of(MoveDatabase.get("sludgebomb")))
            .playerSide(false)
            .build();
    }

    @Test
    void immuneMatchupDealsZeroDamage() {
        PokemonView ghost = PokemonView.builder()
            .name("Gengar")
            .speciesId("gengar")
            .types(List.of(PokemonType.GHOST, PokemonType.POISON))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .build();

        MoveData normalMove = MoveDatabase.get("doubleedge");
        DamageAndMatchupEngine.DamageRoll roll = DamageAndMatchupEngine.estimateDamage(
            attacker(), ghost, normalMove, BattleConditions.CLEAR, true);

        assertEquals(0.0D, roll.effectiveness());
        assertEquals(0, roll.minDamage());
        assertEquals(0, roll.maxDamage());
    }

    @Test
    void damageIsStabbedAndSuperEffective() {
        MoveData flamethrower = MoveDatabase.get("flamethrower");
        DamageAndMatchupEngine.DamageRoll roll = DamageAndMatchupEngine.estimateDamage(
            attacker(), defender(), flamethrower, BattleConditions.CLEAR, true);

        assertEquals(2.0D, roll.effectiveness());
        assertTrue(roll.maxDamage() > roll.minDamage());
        assertTrue(roll.minDamage() > 0);
    }

    @Test
    void analysisProducesFourMoveAnalysesAndRecommendation() {
        BattleSnapshot snapshot = new BattleSnapshot(attacker(), List.of(), defender(),
            new OpponentMemory(), BattleConditions.CLEAR, 1, System.currentTimeMillis(), "");

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertEquals(2, analysis.moves().size());
        assertNotNull(analysis.bestMove());
        assertTrue(analysis.recommendationEs().contains("ATACAR"));
        assertTrue(analysis.speed() != null);
    }

    @Test
    void scarfWarningTriggersWhenOpponentCanOutspeed() {
        PokemonView player = PokemonView.builder()
            .name("Slow")
            .speciesId("slowpoke")
            .types(List.of(PokemonType.WATER))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .speed(420)
            .build();
        PokemonView opponent = PokemonView.builder()
            .name("Fast")
            .speciesId("fast")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .speed(130)
            .itemId("choicescarf")
            .build();
        PokemonCompetitiveData set = new PokemonCompetitiveData();
        set.level = 100;
        set.baseStats = Map.of("hp", 70, "atk", 90, "def", 80, "spa", 90, "spd", 80, "spe", 130);
        set.prepare();

        DamageAndMatchupEngine.SpeedMatchup matchup = DamageAndMatchupEngine.compareSpeed(player, opponent, set);

        assertEquals(DamageAndMatchupEngine.SpeedVerdict.TIE_OR_SCARF, matchup.verdict());
        assertNotNull(matchup.labelEs());
    }

    @Test
    void revealedStatusMovesDoNotCountAsOffensiveThreats() {
        PokemonView player = PokemonView.builder()
            .name("Machamp")
            .speciesId("machamp")
            .types(List.of(PokemonType.FIGHTING))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(300)
            .speed(200)
            .moves(List.of(MoveDatabase.get("closecombat")))
            .playerSide(true)
            .build();
        PokemonView opponent = PokemonView.builder()
            .name("Gengar")
            .speciesId("gengar")
            .types(List.of(PokemonType.GHOST, PokemonType.POISON))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .specialAttack(300)
            .speed(300)
            .moves(List.of(MoveDatabase.get("shadowball")))
            .playerSide(false)
            .build();
        OpponentMemory memory = new OpponentMemory();
        memory.recordMove("gengar", "Hipnosis");

        BattleSnapshot snapshot = new BattleSnapshot(
            player, List.of(), opponent, memory, BattleConditions.CLEAR, 2, System.currentTimeMillis(), "");
        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertFalse(analysis.opponentHasTypeAdvantage());
    }

    @Test
    void choiceItemLocksRecommendationToLastMove() {
        PokemonView player = PokemonView.builder()
            .name("Garchomp")
            .speciesId("garchomp")
            .types(List.of(PokemonType.DRAGON, PokemonType.GROUND))
            .level(100)
            .currentHp(357)
            .maxHp(357)
            .attack(359)
            .defence(226)
            .specialAttack(176)
            .specialDefence(206)
            .speed(333)
            .itemId("choicescarf")
            .moves(List.of(MoveDatabase.get("earthquake"), MoveDatabase.get("dragonclaw")))
            .playerSide(true)
            .build();

        BattleSnapshot snapshot = new BattleSnapshot(
            player, List.of(), defender(), new OpponentMemory(), BattleConditions.CLEAR,
            3, System.currentTimeMillis(), "earthquake");
        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertTrue(analysis.choiceLocked());
        assertEquals("earthquake", analysis.lockedMoveId());
        assertTrue(analysis.recommendationEs().contains("Terremoto"));
    }

    @Test
    void unknownMoveStillProducesANeutralEstimate() {
        MoveData unknown = MoveData.unknown("Rayo Inventado");

        assertTrue(unknown.estimated());
        assertNull(unknown.type());
        assertTrue(unknown.isDamaging());

        DamageAndMatchupEngine.MoveAnalysis analysis = DamageAndMatchupEngine.analyzeMove(
            attacker(), defender(), unknown, BattleConditions.CLEAR);

        assertEquals(1.0D, analysis.effectiveness());
        assertEquals("TIPO ?", analysis.effectivenessLabel());
        assertTrue(analysis.maxPercent() > 0.0D);
        assertTrue(analysis.maxPercent() < 100.0D);
    }

    @Test
    void bestSwitchPrefersImmuneOrResistantBench() {
        PokemonView opponent = PokemonView.builder()
            .name("Garchomp")
            .speciesId("garchomp")
            .types(List.of(PokemonType.DRAGON, PokemonType.GROUND))
            .level(100)
            .currentHp(350)
            .maxHp(350)
            .attack(350)
            .speed(300)
            .moves(List.of(MoveDatabase.get("earthquake"), MoveDatabase.get("dragonclaw")))
            .playerSide(false)
            .build();

        PokemonView flyingBench = PokemonView.builder()
            .name("Skarmory")
            .speciesId("skarmory")
            .types(List.of(PokemonType.STEEL, PokemonType.FLYING))
            .level(100)
            .currentHp(330)
            .maxHp(330)
            .attack(200)
            .defence(400)
            .speed(180)
            .moves(List.of(MoveDatabase.get("ironhead")))
            .playerSide(true)
            .build();

        PokemonView fireBench = PokemonView.builder()
            .name("Charizard")
            .speciesId("charizard")
            .types(List.of(PokemonType.FIRE, PokemonType.FLYING))
            .level(100)
            .currentHp(290)
            .maxHp(290)
            .attack(300)
            .speed(320)
            .moves(List.of(MoveDatabase.get("flamethrower")))
            .playerSide(true)
            .build();

        DamageAndMatchupEngine.SwitchRecommendation recommendation = DamageAndMatchupEngine.evaluateBestSwitch(
            attacker(), List.of(fireBench, flyingBench), opponent, new OpponentMemory(), BattleConditions.CLEAR);

        assertNotNull(recommendation);
        assertEquals("skarmory", recommendation.pokemon().speciesId());
    }

    @Test
    void levitateMakesGroundMovesImmuneEvenWithASuperEffectiveType() {
        PokemonView tynamo = PokemonView.builder()
            .name("Tynamo")
            .speciesId("tynamo")
            .types(List.of(PokemonType.ELECTRIC))
            .ability("levitate")
            .level(30)
            .currentHp(70)
            .maxHp(70)
            .defence(50)
            .specialDefence(50)
            .build();

        DamageAndMatchupEngine.DamageRoll roll = DamageAndMatchupEngine.estimateDamage(
            attacker(), tynamo, MoveDatabase.get("earthquake"), BattleConditions.CLEAR, true);

        assertEquals(0.0D, roll.effectiveness());
        assertEquals(0, roll.maxDamage());
    }

    @Test
    void raidWithoutSwitchingRecommendsTheBestAttackInstead() {
        PokemonView whimsicott = PokemonView.builder()
            .name("Whimsicott")
            .speciesId("whimsicott")
            .types(List.of(PokemonType.GRASS, PokemonType.FAIRY))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .specialAttack(250)
            .speed(300)
            .moves(List.of(MoveDatabase.get("moonblast")))
            .playerSide(true)
            .build();
        BattleSnapshot snapshot = new BattleSnapshot(
            attacker(), List.of(whimsicott), defender(), new OpponentMemory(), BattleConditions.CLEAR,
            2, System.currentTimeMillis(), "", false);

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertFalse(analysis.shouldSwitch());
        assertTrue(analysis.recommendationEs().startsWith("ATACAR"));
    }

    @Test
    void faintedActiveAlwaysRecommendsALivingBenchMember() {
        PokemonView fainted = PokemonView.builder()
            .name("Fainted")
            .speciesId("fainted")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(0)
            .maxHp(300)
            .moves(List.of(MoveDatabase.get("doubleedge")))
            .playerSide(true)
            .build();
        PokemonView bench = PokemonView.builder()
            .name("Starmie")
            .speciesId("starmie")
            .types(List.of(PokemonType.WATER, PokemonType.PSYCHIC))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .specialAttack(300)
            .speed(350)
            .moves(List.of(MoveDatabase.get("hydropump")))
            .playerSide(true)
            .build();
        BattleSnapshot snapshot = new BattleSnapshot(
            fainted, List.of(bench), defender(), new OpponentMemory(), BattleConditions.CLEAR,
            2, System.currentTimeMillis(), "");

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertTrue(analysis.shouldSwitch());
        assertTrue(analysis.recommendationEs().contains("Starmie"));
        assertTrue(analysis.reasonEs().contains("debilitado"));
    }

    @Test
    void zeroPpMoveIsNotRecommendedWhenAnotherMoveHasPp() {
        MoveData noPp = MoveDatabase.get("flamethrower").withPp(0, 24);
        MoveData usable = MoveDatabase.get("earthquake").withPp(5, 16);
        PokemonView player = PokemonView.builder()
            .name("Charizard")
            .speciesId("charizard")
            .types(List.of(PokemonType.FIRE, PokemonType.FLYING))
            .level(100)
            .currentHp(297)
            .maxHp(297)
            .attack(293)
            .defence(192)
            .specialAttack(348)
            .specialDefence(206)
            .speed(328)
            .moves(List.of(noPp, usable))
            .playerSide(true)
            .build();
        BattleSnapshot snapshot = new BattleSnapshot(
            player, List.of(), defender(), new OpponentMemory(), BattleConditions.CLEAR,
            2, System.currentTimeMillis(), "");

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertEquals("earthquake", analysis.bestMove().move().id());
        assertEquals(5, analysis.bestMove().move().currentPp());
    }

    @Test
    void moldBreakerBypassesLevitate() {
        PokemonView excadrill = PokemonView.builder()
            .name("Excadrill")
            .speciesId("excadrill")
            .types(List.of(PokemonType.GROUND, PokemonType.STEEL))
            .ability("moldbreaker")
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(350)
            .defence(200)
            .speed(300)
            .playerSide(true)
            .build();
        PokemonView tynamo = PokemonView.builder()
            .name("Tynamo")
            .speciesId("tynamo")
            .types(List.of(PokemonType.ELECTRIC))
            .ability("levitate")
            .level(30)
            .currentHp(70)
            .maxHp(70)
            .defence(50)
            .specialDefence(50)
            .build();

        DamageAndMatchupEngine.DamageRoll roll = DamageAndMatchupEngine.estimateDamage(
            excadrill, tynamo, MoveDatabase.get("earthquake"), BattleConditions.CLEAR, true);

        assertTrue(roll.maxDamage() > 0);
        assertEquals(2.0D, roll.effectiveness());
    }

    @Test
    void immuneAttackIsNotRecommendedAsTheBestMove() {
        PokemonView normal = PokemonView.builder()
            .name("Normal")
            .speciesId("normal")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(250)
            .moves(List.of(MoveDatabase.get("doubleedge"), MoveDatabase.get("swordsdance")))
            .playerSide(true)
            .build();
        PokemonView ghost = PokemonView.builder()
            .name("Gengar")
            .speciesId("gengar")
            .types(List.of(PokemonType.GHOST, PokemonType.POISON))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .specialAttack(300)
            .moves(List.of(MoveDatabase.get("shadowball")))
            .playerSide(false)
            .build();

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(
            new BattleSnapshot(normal, List.of(), ghost, new OpponentMemory(), BattleConditions.CLEAR,
                1, System.currentTimeMillis(), ""), null);

        assertNotNull(analysis);
        assertFalse(analysis.recommendationEs().contains("Doble Filo"));
        assertTrue(analysis.bestMove() == null
            || !analysis.bestMove().isDamaging()
            || analysis.bestMove().effectiveness() > 0.0D);
    }

    @Test
    void higherDamageBenchIsRecommendedWhenItReallyImprovesKoTempo() {
        PokemonView magnezone = neutralMagnezone(100, 300, 100);
        PokemonView megaKangaskhan = normalBoss();
        PokemonView garchomp = strongGarchomp(400, 220, 250);

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(
            new BattleSnapshot(magnezone, List.of(garchomp), megaKangaskhan, new OpponentMemory(),
                BattleConditions.CLEAR, 1, System.currentTimeMillis(), ""), null);

        assertNotNull(analysis);
        assertTrue(analysis.shouldSwitch());
        assertEquals("garchomp", analysis.switchRecommendation().pokemon().speciesId());
        assertTrue(analysis.recommendationEs().contains("Garchomp"));
        assertTrue(analysis.reasonEs().contains("Terremoto"));
    }

    @Test
    void seismicTossUsesLevelInsteadOfAttackStats() {
        DamageAndMatchupEngine.DamageRoll roll = DamageAndMatchupEngine.estimateDamage(
            normalBoss(1200), defender(), MoveDatabase.get("seismictoss"), BattleConditions.CLEAR, true);

        assertEquals(100, roll.minDamage());
        assertEquals(100, roll.maxDamage());
    }

    @Test
    void psyshockUsesPhysicalDefenceInsteadOfSpecialDefence() {
        PokemonView attacker = PokemonView.builder()
            .name("Reuniclus")
            .speciesId("reuniclus")
            .types(List.of(PokemonType.PSYCHIC))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .specialAttack(400)
            .playerSide(true)
            .build();
        PokemonView physicallyFragile = PokemonView.builder()
            .name("Fragile")
            .speciesId("fragile")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .defence(50)
            .specialDefence(400)
            .build();
        PokemonView speciallyFragile = PokemonView.builder()
            .name("Bulky")
            .speciesId("bulky")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .defence(400)
            .specialDefence(50)
            .build();

        DamageAndMatchupEngine.DamageRoll physicalRoll = DamageAndMatchupEngine.estimateDamage(
            attacker, physicallyFragile, MoveDatabase.get("psyshock"), BattleConditions.CLEAR, true);
        DamageAndMatchupEngine.DamageRoll specialRoll = DamageAndMatchupEngine.estimateDamage(
            attacker, speciallyFragile, MoveDatabase.get("psyshock"), BattleConditions.CLEAR, true);

        assertTrue(physicalRoll.maxDamage() > specialRoll.maxDamage());
    }

    @Test
    void supportChoiceDependsOnSituationInsteadOfAlwaysHealing() {
        PokemonView player = PokemonView.builder()
            .name("Support")
            .speciesId("support")
            .types(List.of(PokemonType.ELECTRIC, PokemonType.STEEL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .specialAttack(250)
            .moves(List.of(MoveDatabase.get("recover"), MoveDatabase.get("lightscreen"), MoveDatabase.get("thunderbolt")))
            .playerSide(true)
            .build();

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(
            new BattleSnapshot(player, List.of(), normalBoss(), new OpponentMemory(), BattleConditions.CLEAR,
                1, System.currentTimeMillis(), ""), null);

        assertNotNull(analysis);
        assertTrue(analysis.actions().stream()
            .filter(option -> option.kind() == DamageAndMatchupEngine.ActionKind.SUPPORT)
            .findFirst()
            .orElseThrow()
            .titleEs()
            .contains("Pantalla de Luz"));
    }

    @Test
    void analysisOffersThreeScoredActionsWithBeginnerExplanations() {
        PokemonView magnezone = neutralMagnezone(170, 300, 100);
        PokemonView megaKangaskhan = normalBoss();
        PokemonView garchomp = strongGarchomp(300, 220, 250);

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(
            new BattleSnapshot(magnezone, List.of(garchomp), megaKangaskhan, new OpponentMemory(),
                BattleConditions.CLEAR, 1, System.currentTimeMillis(), ""), null);

        assertNotNull(analysis);
        assertEquals(3, analysis.actions().size());
        assertEquals(1, analysis.actions().stream().filter(DamageAndMatchupEngine.ActionOption::recommended).count());
        for (DamageAndMatchupEngine.ActionOption option : analysis.actions()) {
            assertTrue(option.rating() >= 0 && option.rating() <= 100);
            assertFalse(option.explanationEs().isBlank());
            assertFalse(option.beginnerEs().isBlank());
            assertFalse(option.displayEs(true).isBlank());
        }
    }

    @Test
    void higherDamageBenchDoesNotForceSwitchWhenTheLostTurnErasesTheGain() {
        PokemonView magnezone = neutralMagnezone(170, 300, 100);
        PokemonView megaKangaskhan = normalBoss();
        PokemonView garchomp = strongGarchomp(300, 220, 250);

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(
            new BattleSnapshot(magnezone, List.of(garchomp), megaKangaskhan, new OpponentMemory(),
                BattleConditions.CLEAR, 1, System.currentTimeMillis(), ""), null);

        assertNotNull(analysis);
        assertFalse(analysis.shouldSwitch());
        assertTrue(analysis.recommendationEs().contains("ATACAR"));
        assertTrue(analysis.reasonEs().contains("Garchomp"));
        assertTrue(analysis.reasonEs().contains("no acelera"));
    }

    @Test
    void choiceLockDoesNotReintroduceAnImmuneAttack() {
        PokemonView normal = PokemonView.builder()
            .name("Normal")
            .speciesId("normal")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(250)
            .itemId("choiceband")
            .moves(List.of(MoveDatabase.get("doubleedge"), MoveDatabase.get("swordsdance")))
            .playerSide(true)
            .build();
        PokemonView ghost = PokemonView.builder()
            .name("Gengar")
            .speciesId("gengar")
            .types(List.of(PokemonType.GHOST, PokemonType.POISON))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .moves(List.of(MoveDatabase.get("shadowball")))
            .playerSide(false)
            .build();
        BattleSnapshot snapshot = new BattleSnapshot(normal, List.of(), ghost, new OpponentMemory(),
            BattleConditions.CLEAR, 1, System.currentTimeMillis(), "doubleedge", false);

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertFalse(analysis.recommendationEs().contains("ATACAR con Doble Filo"));
    }

    @Test
    void lethalEntryHazardsDoNotForceASwitch() {
        PokemonView normal = PokemonView.builder()
            .name("Normal")
            .speciesId("normal")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(250)
            .moves(List.of(MoveDatabase.get("doubleedge"), MoveDatabase.get("swordsdance")))
            .playerSide(true)
            .build();
        PokemonView fragileCharizard = PokemonView.builder()
            .name("Charizard")
            .speciesId("charizard")
            .types(List.of(PokemonType.FIRE, PokemonType.FLYING))
            .level(100)
            .currentHp(10)
            .maxHp(100)
            .specialAttack(300)
            .moves(List.of(MoveDatabase.get("flamethrower")))
            .playerSide(true)
            .build();
        PokemonView ghost = PokemonView.builder()
            .name("Gengar")
            .speciesId("gengar")
            .types(List.of(PokemonType.GHOST, PokemonType.POISON))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .moves(List.of(MoveDatabase.get("shadowball")))
            .playerSide(false)
            .build();
        BattleSnapshot snapshot = new BattleSnapshot(normal, List.of(fragileCharizard), ghost,
            new OpponentMemory(), BattleConditions.CLEAR.withStealthRock(true), 1,
            System.currentTimeMillis(), "");

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertFalse(analysis.shouldSwitch());
        assertFalse(analysis.recommendationEs().contains("CAMBIAR"));
    }

    @Test
    void parentalBondAddsTheSecondHitToDamage() {
        PokemonView plain = strongGarchomp(300, 220, 250);
        PokemonView bonded = PokemonView.builder()
            .name("Bonded")
            .speciesId("bonded")
            .types(List.of(PokemonType.DRAGON, PokemonType.GROUND))
            .level(100)
            .currentHp(350)
            .maxHp(350)
            .attack(300)
            .defence(220)
            .specialDefence(220)
            .speed(250)
            .ability("parentalbond")
            .moves(List.of(MoveDatabase.get("earthquake")))
            .playerSide(true)
            .build();

        DamageAndMatchupEngine.DamageRoll plainRoll = DamageAndMatchupEngine.estimateDamage(
            plain, normalBoss(), MoveDatabase.get("earthquake"), BattleConditions.CLEAR, true);
        DamageAndMatchupEngine.DamageRoll bondedRoll = DamageAndMatchupEngine.estimateDamage(
            bonded, normalBoss(), MoveDatabase.get("earthquake"), BattleConditions.CLEAR, true);

        assertEquals(plainRoll.maxDamage() * 1.75D, bondedRoll.maxDamage(), 1.0D);
    }

    @Test
    void opponentZeroPpMoveCannotThreatenOhko() {
        PokemonView player = PokemonView.builder()
            .name("Fragile")
            .speciesId("fragile")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(50)
            .maxHp(50)
            .defence(50)
            .specialDefence(50)
            .moves(List.of(MoveDatabase.get("swordsdance")))
            .playerSide(true)
            .build();
        PokemonView opponent = PokemonView.builder()
            .name("No PP")
            .speciesId("nopp")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(1000)
            .moves(List.of(MoveDatabase.get("doubleedge").withPp(0, 24)))
            .playerSide(false)
            .build();
        BattleSnapshot snapshot = new BattleSnapshot(player, List.of(), opponent, new OpponentMemory(),
            BattleConditions.CLEAR, 1, System.currentTimeMillis(), "");

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertFalse(analysis.opponentThreatensOhko());
        assertTrue(analysis.opponentPlanEs().isEmpty());
    }

    @Test
    void higherDamageBenchIsNotRecommendedWhenItFaintsOnEntry() {
        PokemonView magnezone = neutralMagnezone(100, 300, 100);
        PokemonView boss = normalBoss(1200);
        PokemonView fragileGarchomp = PokemonView.builder()
            .name("Garchomp")
            .speciesId("garchomp")
            .types(List.of(PokemonType.DRAGON, PokemonType.GROUND))
            .level(100)
            .currentHp(200)
            .maxHp(200)
            .attack(400)
            .defence(100)
            .specialDefence(100)
            .speed(250)
            .moves(List.of(MoveDatabase.get("earthquake")))
            .playerSide(true)
            .build();

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(
            new BattleSnapshot(magnezone, List.of(fragileGarchomp), boss, new OpponentMemory(),
                BattleConditions.CLEAR, 1, System.currentTimeMillis(), ""), null);

        assertNotNull(analysis);
        assertFalse(analysis.shouldSwitch(), () -> analysis.recommendationEs() + " · " + analysis.reasonEs()
            + " · score=" + (analysis.switchRecommendation() == null ? "?" : analysis.switchRecommendation().score()));
        assertTrue(analysis.recommendationEs().contains("ATACAR"));
        assertTrue(analysis.reasonEs().contains("OHKO"));
    }

    @Test
    void opponentSwitchHintUsesSynchronizedBenchAndTypePressure() {
        PokemonView vaporeon = PokemonView.builder()
            .name("Vaporeon")
            .speciesId("vaporeon")
            .types(List.of(PokemonType.WATER))
            .level(100)
            .currentHp(400)
            .maxHp(400)
            .attack(200)
            .defence(240)
            .specialAttack(300)
            .specialDefence(300)
            .speed(180)
            .moves(List.of(MoveDatabase.get("surf")))
            .playerSide(false)
            .build();
        BattleSnapshot snapshot = new BattleSnapshot(
            attacker(), List.of(), defender(), new OpponentMemory(), BattleConditions.CLEAR,
            2, System.currentTimeMillis(), "", true, List.of(vaporeon));

        DamageAndMatchupEngine.BattleAnalysis analysis = DamageAndMatchupEngine.analyze(snapshot, null);

        assertNotNull(analysis);
        assertTrue(analysis.opponentSwitchEs().contains("Vaporeon"),
            "switch='" + analysis.opponentSwitchEs() + "', best=" + analysis.bestMove().move().id()
                + ", effectiveness=" + analysis.bestMove().effectiveness());
        assertTrue(analysis.opponentSwitchEs().contains("0.5x"));
    }

    private static PokemonView neutralMagnezone(int specialAttack, int defence, int speed) {
        return PokemonView.builder()
            .name("Magnezone")
            .speciesId("magnezone")
            .types(List.of(PokemonType.ELECTRIC, PokemonType.STEEL))
            .level(84)
            .currentHp(230)
            .maxHp(230)
            .defence(defence)
            .specialDefence(defence)
            .specialAttack(specialAttack)
            .speed(speed)
            .moves(List.of(MoveDatabase.get("thunderbolt"), MoveDatabase.get("lightscreen")))
            .playerSide(true)
            .build();
    }

    private static PokemonView normalBoss() {
        return normalBoss(200);
    }

    private static PokemonView normalBoss(int attack) {
        return PokemonView.builder()
            .name("Mega Kangaskhan")
            .speciesId("kangaskhan")
            .form("mega")
            .types(List.of(PokemonType.NORMAL))
            .level(100)
            .currentHp(300)
            .maxHp(300)
            .attack(attack)
            .defence(150)
            .specialDefence(150)
            .speed(200)
            .ability("parentalbond")
            .moves(List.of(MoveDatabase.get("doubleedge"), MoveDatabase.get("fakeout")))
            .playerSide(false)
            .build();
    }

    private static PokemonView strongGarchomp(int attack, int defence, int speed) {
        return PokemonView.builder()
            .name("Garchomp")
            .speciesId("garchomp")
            .types(List.of(PokemonType.DRAGON, PokemonType.GROUND))
            .level(100)
            .currentHp(350)
            .maxHp(350)
            .attack(attack)
            .defence(defence)
            .specialDefence(defence)
            .speed(speed)
            .moves(List.of(MoveDatabase.get("earthquake"), MoveDatabase.get("dragonclaw")))
            .playerSide(true)
            .build();
    }
}
