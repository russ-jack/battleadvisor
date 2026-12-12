package com.jackkai.battleadvisor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The tactical core: type chart damage, speed comparison and switch scoring.
 *
 * <p>Damage uses the standard level-100 formula:</p>
 * <pre>
 * (((2 * level / 5 + 2) * power * atk / def) / 50 + 2)
 *      * STAB * typeEffectiveness * weather * screens * item
 * </pre>
 * The 0.85 - 1.00 random roll is returned as a min/max range.
 */
public final class DamageAndMatchupEngine {
    private DamageAndMatchupEngine() {
    }

    public record MoveAnalysis(
        MoveData move,
        double effectiveness,
        int minDamage,
        int maxDamage,
        double minPercent,
        double maxPercent,
        boolean stab,
        boolean guaranteedOhko,
        boolean possibleOhko,
        boolean guaranteed2Hko,
        boolean possible2Hko
    ) {
        public boolean isDamaging() {
            return move != null && move.isDamaging();
        }

        /** Move priority; used to explain why a slower Pokémon strikes first. */
        public int priority() {
            return move == null ? 0 : move.priority();
        }

        public String effectivenessLabel() {
            if (move == null) {
                return "?";
            }
            if (!move.hasKnownType()) {
                return move.isDamaging() ? "TIPO ?" : "ESTADO";
            }
            if (!isDamaging()) {
                return "ESTADO";
            }
            if (effectiveness <= 0.0D) {
                return "INMUNE";
            }
            return PokemonType.formatMultiplier(effectiveness);
        }

        public double averagePercent() {
            return (minPercent + maxPercent) / 2.0D;
        }
    }

    public record DamageRoll(double effectiveness, int minDamage, int maxDamage) {
        public static DamageRoll zero(double effectiveness) {
            return new DamageRoll(effectiveness, 0, 0);
        }
    }

    public enum SpeedVerdict {
        FASTER,
        TIE_OR_SCARF,
        SLOWER
    }

    public record SpeedMatchup(
        int playerSpeed,
        int opponentMaxSpeed,
        int opponentNeutralSpeed,
        int opponentScarfSpeed,
        SpeedVerdict verdict,
        boolean trickRoom
    ) {
        public SpeedMatchup(int playerSpeed, int opponentMaxSpeed, int opponentNeutralSpeed, int opponentScarfSpeed, SpeedVerdict verdict) {
            this(playerSpeed, opponentMaxSpeed, opponentNeutralSpeed, opponentScarfSpeed, verdict, false);
        }

        public String labelEs() {
            return switch (verdict) {
                case FASTER -> trickRoom ? "[MUEVES 1º · TR]" : "[MÁS RÁPIDO]";
                case TIE_OR_SCARF -> trickRoom ? "[DUDA · TR]" : "[EMPATE / SCARF?]";
                case SLOWER -> trickRoom ? "[RIVAL 1º · TR]" : "[MÁS LENTO]";
            };
        }

        public String warningEs() {
            if (trickRoom) {
                return switch (verdict) {
                    case FASTER -> "Trick Room activo: tu Pokémon más lento entra primero.";
                    case TIE_OR_SCARF -> "Trick Room activo y velocidades parecidas: el orden es una moneda.";
                    case SLOWER -> "Trick Room activo: el rival entra primero por ser más lento.";
                };
            }
            return switch (verdict) {
                case FASTER -> "Sin riesgo de Scarf.";
                case TIE_OR_SCARF -> "El rival podría llevar Pañuelo Elegido (" + opponentScarfSpeed + " vel.).";
                case SLOWER -> "El rival es más rápido (máx. " + opponentMaxSpeed + ").";
            };
        }
    }

    public record SwitchRecommendation(
        PokemonView pokemon,
        double score,
        String reasonEs,
        MoveAnalysis bestMove,
        MoveAnalysis incomingMove,
        int turnsToKoIncludingSwitch,
        boolean entryFaints
    ) {
        public SwitchRecommendation(PokemonView pokemon, double score, String reasonEs) {
            this(pokemon, score, reasonEs, null, null, Integer.MAX_VALUE, false);
        }
    }

    public enum ActionKind {
        ATTACK,
        SWITCH,
        SUPPORT
    }

    /** One explainable tactical choice; rating is not a win probability. */
    public record ActionOption(
        ActionKind kind,
        String titleEs,
        int rating,
        String explanationEs,
        String beginnerEs,
        boolean recommended
    ) {
        public String displayEs(boolean beginnerMode) {
            return titleEs + " · " + rating + " · " + (beginnerMode ? beginnerEs : explanationEs);
        }
    }

    public record BattleAnalysis(
        PokemonView player,
        PokemonView opponent,
        List<MoveAnalysis> moves,
        MoveAnalysis bestMove,
        SpeedMatchup speed,
        SwitchRecommendation switchRecommendation,
        boolean shouldSwitch,
        boolean opponentThreatensOhko,
        boolean opponentHasTypeAdvantage,
        String recommendationEs,
        String reasonEs,
        String lockedMoveId,
        boolean choiceLocked,
        String opponentPlanEs,
        String opponentSwitchEs,
        List<ActionOption> actions
    ) {
        public BattleAnalysis {
            moves = moves == null ? List.of() : List.copyOf(moves);
            actions = actions == null ? List.of() : List.copyOf(actions);
        }
    }

    public static BattleAnalysis analyze(BattleSnapshot snapshot, PokemonCompetitiveData opponentSet) {
        if (snapshot == null || !snapshot.valid()) {
            return null;
        }
        PokemonView player = snapshot.playerActive();
        PokemonView opponent = snapshot.opponentActive();
        OpponentMemory memory = snapshot.memory();
        BattleConditions conditions = snapshot.conditions();

        List<MoveAnalysis> analyses = new ArrayList<>();
        for (MoveData move : player.moves()) {
            analyses.add(analyzeMove(player, opponent, move, conditions));
        }

        MoveAnalysis bestMove = pickBestMove(analyses);
        String lockedMoveId = TextUtils.normalize(snapshot.lockedMoveId());
        MoveAnalysis lockedAnalysis = null;
        if (!lockedMoveId.isEmpty()) {
            for (MoveAnalysis analysis : analyses) {
                if (analysis.move() != null && analysis.move().id().equals(lockedMoveId)) {
                    lockedAnalysis = analysis;
                    break;
                }
            }
        }
        boolean choiceLocked = lockedAnalysis != null && lockedAnalysis.move().isUsable();
        if (choiceLocked) {
            bestMove = lockedAnalysis;
        }
        SpeedMatchup speed = compareSpeed(player, opponent, opponentSet, conditions);
        SwitchRecommendation switchRecommendation = snapshot.switchAllowed()
            ? evaluateBestSwitch(player, snapshot.playerBench(), opponent, memory, conditions)
            : null;

        boolean priorityFinisher = bestMove != null
            && bestMove.isDamaging()
            && bestMove.priority() > 0
            && bestMove.possibleOhko();
        double stayScore = stayScore(player, opponent, bestMove, speed, memory, conditions);
        boolean opponentThreatensOhko = opponentThreatensOhko(opponent, player, conditions);
        boolean opponentHasTypeAdvantage = opponentHasTypeAdvantage(opponent, player, memory);
        MoveAnalysis incomingOnStay = bestMoveAgainst(opponent, player, conditions);
        boolean heavyIncomingDamage = incomingOnStay != null && incomingOnStay.maxPercent() >= 70.0D;
        boolean danger = (opponentThreatensOhko || opponentHasTypeAdvantage || heavyIncomingDamage) && !priorityFinisher;
        boolean playerFainted = !player.alive();
        boolean hasStayAttack = hasPositiveDamage(bestMove);
        int stayTurns = estimatedTurnsToKo(bestMove, 0);
        boolean tempoImproves = switchRecommendation != null
            && switchRecommendation.turnsToKoIncludingSwitch() < stayTurns;
        boolean shouldSwitch = snapshot.switchAllowed() && switchRecommendation != null
            && (playerFainted
                || (!switchRecommendation.entryFaints()
                    && (!hasStayAttack
                        || (switchRecommendation.score() > stayScore + (danger ? 0.75D : 2.0D)
                            && (danger || tempoImproves)))));

        String recommendation;
        String reason;
        if (shouldSwitch) {
            recommendation = "CAMBIAR a " + switchRecommendation.pokemon().name();
            String tempo = stayTurns < Integer.MAX_VALUE && switchRecommendation.turnsToKoIncludingSwitch() < Integer.MAX_VALUE
                ? " · ~" + switchRecommendation.turnsToKoIncludingSwitch() + "T vs ~" + stayTurns + "T"
                : "";
            reason = playerFainted
                ? "Tu Pokémon está debilitado · " + switchRecommendation.reasonEs()
                : switchRecommendation.reasonEs() + tempo;
        } else if (playerFainted) {
            recommendation = "SIN POKÉMON DISPONIBLE";
            reason = "No quedan Pokémon vivos en la banca.";
        } else if (choiceLocked && bestMove != null && !bestMove.isDamaging()) {
            recommendation = "USAR " + bestMove.move().displayNameEs();
            reason = "BLOQUEADO por objeto Elección";
        } else if (hasPositiveDamage(bestMove)) {
            recommendation = "ATACAR con " + bestMove.move().displayNameEs();
            reason = bestMove.effectivenessLabel()
                + " · " + formatPercent(bestMove.minPercent()) + " - " + formatPercent(bestMove.maxPercent());
            if (bestMove.priority() > 0) {
                reason += " · Prioridad +" + bestMove.priority();
            }
            if (bestMove.guaranteedOhko()) {
                reason += " · OHKO asegurado";
            } else if (bestMove.possibleOhko()) {
                reason += " · posible OHKO";
            } else if (bestMove.guaranteed2Hko()) {
                reason += " · 2HKO asegurado";
            }
            if (bestMove.move().estimated()) {
                reason += " · aprox.";
            }
            if (choiceLocked) {
                reason += " · BLOQ. por Elección";
            }
            if (bestMove.priority() > 0 && speed.verdict() != SpeedVerdict.FASTER) {
                reason += " · golpeas primero";
            }
            if (switchRecommendation != null
                && hasPositiveDamage(switchRecommendation.bestMove())
                && switchRecommendation.bestMove().averagePercent() > bestMove.averagePercent() + 3.0D) {
                if (switchRecommendation.turnsToKoIncludingSwitch() >= stayTurns) {
                    reason += " · " + switchRecommendation.pokemon().name() + " no acelera el KO";
                } else if (switchRecommendation.incomingMove() != null
                    && switchRecommendation.incomingMove().possibleOhko()) {
                    reason += " · " + switchRecommendation.pokemon().name() + " arriesga OHKO al entrar";
                }
            }
        } else {
            recommendation = "SIN MOVIMIENTO OFENSIVO";
            reason = switchRecommendation != null && switchRecommendation.entryFaints()
                ? "El relevo disponible también cae al entrar"
                : "El ataque disponible es 0x o no tiene daño; usa estado o cambia si puedes.";
        }

        String opponentPlan = predictOpponentPlan(opponent, player, memory, conditions);
        String opponentSwitch = predictOpponentSwitch(player, opponent, snapshot.opponentBench(), conditions);
        List<ActionOption> actions = buildActionOptions(
            player, opponent, analyses, bestMove, switchRecommendation, shouldSwitch,
            stayScore, stayTurns, conditions);

        return new BattleAnalysis(
            player,
            opponent,
            analyses,
            bestMove,
            speed,
            shouldSwitch ? switchRecommendation : null,
            shouldSwitch,
            opponentThreatensOhko,
            opponentHasTypeAdvantage,
            recommendation,
            reason,
            choiceLocked ? lockedMoveId : "",
            choiceLocked,
            opponentPlan,
            opponentSwitch,
            actions
        );
    }

    private static List<ActionOption> buildActionOptions(
        PokemonView player,
        PokemonView opponent,
        List<MoveAnalysis> analyses,
        MoveAnalysis bestMove,
        SwitchRecommendation switchRecommendation,
        boolean shouldSwitch,
        double stayScore,
        int stayTurns,
        BattleConditions conditions
    ) {
        List<ActionOption> options = new ArrayList<>();
        if (hasPositiveDamage(bestMove)) {
            String turns = stayTurns < Integer.MAX_VALUE ? " · ~" + stayTurns + "T" : "";
            options.add(new ActionOption(
                ActionKind.ATTACK,
                "ATACAR · " + bestMove.move().displayNameEs(),
                tacticalRating(stayScore),
                bestMove.effectivenessLabel() + " ~" + formatPercent(bestMove.averagePercent()) + turns,
                BeginnerText.effectiveness(bestMove.effectiveness())
                    + " y quita ~" + formatPercent(bestMove.averagePercent()),
                !shouldSwitch
            ));
        }

        if (switchRecommendation != null) {
            boolean improves = switchRecommendation.turnsToKoIncludingSwitch() < stayTurns;
            double adjustedScore = switchRecommendation.score()
                - (switchRecommendation.entryFaints() ? 100.0D : 0.0D)
                - (improves ? 0.0D : 2.0D);
            String explanation = switchRecommendation.entryFaints()
                ? "caería al entrar"
                : switchRecommendation.reasonEs();
            String beginner = switchRecommendation.entryFaints()
                ? "No cambies todavía: caería al entrar"
                : switchRecommendation.pokemon().name() + " ofrece un mejor siguiente turno";
            options.add(new ActionOption(
                ActionKind.SWITCH,
                "CAMBIAR · " + switchRecommendation.pokemon().name(),
                tacticalRating(adjustedScore),
                explanation,
                beginner,
                shouldSwitch
            ));
        }

        MoveAnalysis support = pickSupportMove(player, opponent, analyses, conditions);
        if (support != null) {
            double supportScore = stayScore - 1.0D + supportValue(player, opponent, support, conditions);
            options.add(new ActionOption(
                ActionKind.SUPPORT,
                "APOYO · " + support.move().displayNameEs(),
                tacticalRating(supportScore),
                supportReason(support),
                supportReason(support),
                !shouldSwitch && !hasPositiveDamage(bestMove) && bestMove == support
            ));
        } else {
            MoveAnalysis alternative = pickAlternativeAttack(analyses, bestMove);
            if (alternative != null) {
                options.add(new ActionOption(
                    ActionKind.ATTACK,
                    "ATACAR · " + alternative.move().displayNameEs(),
                    tacticalRating(stayScore - 1.5D),
                    alternative.effectivenessLabel() + " ~" + formatPercent(alternative.averagePercent()),
                    BeginnerText.effectiveness(alternative.effectiveness())
                        + " y quita ~" + formatPercent(alternative.averagePercent()),
                    false
                ));
            }
        }

        options.sort((left, right) -> {
            if (left.recommended() != right.recommended()) {
                return left.recommended() ? -1 : 1;
            }
            return Integer.compare(right.rating(), left.rating());
        });
        return options.size() > 3 ? List.copyOf(options.subList(0, 3)) : List.copyOf(options);
    }

    private static int tacticalRating(double rawScore) {
        return (int) Math.round(Math.max(0.0D, Math.min(100.0D, 50.0D + rawScore * 6.0D)));
    }

    private static MoveAnalysis pickSupportMove(
        PokemonView player,
        PokemonView opponent,
        List<MoveAnalysis> analyses,
        BattleConditions conditions
    ) {
        MoveAnalysis best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (MoveAnalysis analysis : analyses) {
            if (analysis == null || analysis.isDamaging() || analysis.move() == null || !analysis.move().isUsable()) {
                continue;
            }
            double score = supportValue(player, opponent, analysis, conditions)
                + supportPriority(analysis.move().id()) / 100.0D;
            if (score > bestScore) {
                best = analysis;
                bestScore = score;
            }
        }
        return best;
    }

    private static int supportPriority(String moveId) {
        String id = TextUtils.normalize(moveId);
        if (isRecoveryMove(id)) {
            return 5;
        }
        return switch (id) {
            case "protect" -> 4;
            case "reflect", "lightscreen", "auroraveil" -> 3;
            case "swordsdance", "nastyplot", "calmmind", "dragondance", "bulkup", "irondefense" -> 2;
            default -> 1;
        };
    }

    private static double supportValue(
        PokemonView player,
        PokemonView opponent,
        MoveAnalysis support,
        BattleConditions conditions
    ) {
        String id = support.move().id();
        if ("rest".equals(id)) {
            return player.hpPercent() < 0.35D && !opponentThreatensOhko(opponent, player, conditions) ? 1.5D : -1.5D;
        }
        if (isRecoveryMove(id)) {
            return player.hpPercent() >= 0.75D ? -1.5D : (1.0D - player.hpPercent()) * 4.0D;
        }
        if ("protect".equals(id)) {
            return opponentThreatensOhko(opponent, player, conditions) ? 3.0D : 0.25D;
        }
        if ("reflect".equals(id) || "lightscreen".equals(id) || "auroraveil".equals(id)) {
            boolean active = switch (id) {
                case "reflect" -> conditions.reflectOnPlayer();
                case "lightscreen" -> conditions.lightScreenOnPlayer();
                default -> conditions.reflectOnPlayer() && conditions.lightScreenOnPlayer();
            };
            return active ? -2.0D : 2.0D;
        }
        if (supportPriority(id) == 2) {
            return opponentThreatensOhko(opponent, player, conditions) ? -1.0D : 1.25D;
        }
        return 0.0D;
    }

    private static String supportReason(MoveAnalysis support) {
        String id = support.move().id();
        if ("rest".equals(id)) {
            return "Cura todo, pero te deja dormido";
        }
        if (isRecoveryMove(id)) {
            return "Recupera PS si aguantas el turno";
        }
        return switch (id) {
            case "protect" -> "Evita el daño de este turno";
            case "reflect", "lightscreen", "auroraveil" -> "Reduce el daño rival";
            case "swordsdance", "nastyplot", "calmmind", "dragondance", "bulkup", "irondefense" ->
                "Más fuerza si el rival no te debilita";
            default -> "Apoyo sin daño directo";
        };
    }

    private static boolean isRecoveryMove(String moveId) {
        return switch (TextUtils.normalize(moveId)) {
            case "recover", "softboiled", "roost", "slackoff", "wish", "moonlight", "synthesis", "morningsun" -> true;
            default -> false;
        };
    }

    private static MoveAnalysis pickAlternativeAttack(List<MoveAnalysis> analyses, MoveAnalysis selected) {
        MoveAnalysis alternative = null;
        for (MoveAnalysis analysis : analyses) {
            if (!hasPositiveDamage(analysis) || analysis == selected) {
                continue;
            }
            if (alternative == null || moveScore(analysis) > moveScore(alternative)) {
                alternative = analysis;
            }
        }
        return alternative;
    }

    public static MoveAnalysis analyzeMove(PokemonView attacker, PokemonView defender, MoveData move, BattleConditions conditions) {
        if (move == null || defender == null || attacker == null) {
            return new MoveAnalysis(move, 1.0D, 0, 0, 0.0D, 0.0D, false, false, false, false, false);
        }
        double effectiveness = move.hasKnownType() ? defender.effectivenessOf(move.type()) : 1.0D;
        if (!move.isDamaging()) {
            return new MoveAnalysis(move, effectiveness, 0, 0, 0.0D, 0.0D,
                move.hasKnownType() && attacker.types().contains(move.type()), false, false, false, false);
        }

        DamageRoll roll = estimateDamage(attacker, defender, move, conditions, attacker.playerSide());
        int hp = Math.max(1, defender.currentHp());
        double minPercent = 100.0D * roll.minDamage() / hp;
        double maxPercent = 100.0D * roll.maxDamage() / hp;
        boolean guaranteedOhko = roll.minDamage() >= hp;
        boolean possibleOhko = roll.maxDamage() >= hp;
        boolean guaranteed2Hko = roll.minDamage() * 2 >= hp;
        boolean possible2Hko = roll.maxDamage() * 2 >= hp;
        return new MoveAnalysis(
            move,
            effectiveness,
            roll.minDamage(),
            roll.maxDamage(),
            minPercent,
            maxPercent,
            move.hasKnownType() && attacker.types().contains(move.type()),
            guaranteedOhko,
            possibleOhko,
            guaranteed2Hko,
            possible2Hko
        );
    }

    /**
     * Estimates one damage roll range. {@code attackerIsPlayer} tells the
     * engine which side of the field owns the screens.
     */
    public static DamageRoll estimateDamage(
        PokemonView attacker,
        PokemonView defender,
        MoveData move,
        BattleConditions conditions,
        boolean attackerIsPlayer
    ) {
        if (attacker == null || defender == null || move == null || !move.isDamaging()) {
            return DamageRoll.zero(1.0D);
        }
        BattleConditions field = conditions == null ? BattleConditions.CLEAR : conditions;
        double effectiveness = defender.effectivenessOf(move.type());
        boolean ignoresDefenderAbility = ignoresDefenderAbility(attacker.ability());

        if (effectiveness <= 0.0D) {
            return DamageRoll.zero(0.0D);
        }
        if (!ignoresDefenderAbility && abilityBlocksMove(defender.ability(), move)) {
            return DamageRoll.zero(0.0D);
        }
        if (!ignoresDefenderAbility
            && "wonderguard".equals(TextUtils.normalize(defender.ability()))
            && effectiveness < 2.0D) {
            return DamageRoll.zero(effectiveness);
        }

        if ("seismictoss".equals(TextUtils.normalize(move.id()))) {
            int damage = attacker.level();
            return new DamageRoll(effectiveness, damage, damage);
        }

        int attack = attacker.attackWithModifiers(move.category());
        int defence = "psyshock".equals(TextUtils.normalize(move.id()))
            ? defender.defenceWithModifiers(MoveData.Category.PHYSICAL)
            : defender.defenceWithModifiers(move.category());

        // Weather defensive boosts (Gen 6+): Rock gets SpD in sand, Ice gets Def in snow.
        if (field.weather() == BattleConditions.Weather.SAND
            && move.category() == MoveData.Category.SPECIAL
            && defender.types().contains(PokemonType.ROCK)) {
            defence = (int) Math.floor(defence * 1.5D);
        }
        if (field.weather() == BattleConditions.Weather.SNOW
            && move.category() == MoveData.Category.PHYSICAL
            && defender.types().contains(PokemonType.ICE)) {
            defence = (int) Math.floor(defence * 1.5D);
        }

        double base = ((2.0D * attacker.level() / 5.0D + 2.0D) * move.power() * attack / Math.max(1, defence)) / 50.0D + 2.0D;

        double stab = move.hasKnownType() && attacker.types().contains(move.type()) ? 1.5D : 1.0D;
        if ("adaptability".equals(TextUtils.normalize(attacker.ability())) && stab > 1.0D) {
            stab = 2.0D;
        }
        double abilityMultiplier = 1.0D;
        if ("technician".equals(TextUtils.normalize(attacker.ability())) && move.power() <= 60) {
            abilityMultiplier *= 1.5D;
        }
        if ("toughclaws".equals(TextUtils.normalize(attacker.ability())) && move.isPhysical()) {
            abilityMultiplier *= 1.33D;
        }
        if ("strongjaw".equals(TextUtils.normalize(attacker.ability())) && isBiteMove(move.id())) {
            abilityMultiplier *= 1.5D;
        }
        if ("ironfist".equals(TextUtils.normalize(attacker.ability())) && isPunchMove(move.id())) {
            abilityMultiplier *= 1.2D;
        }
        if ("parentalbond".equals(TextUtils.normalize(attacker.ability()))) {
            // Gen 7+: the second Parental Bond hit uses 25% of the original roll.
            abilityMultiplier *= 1.75D;
        }

        double itemMultiplier = 1.0D;
        if (move.category() == MoveData.Category.PHYSICAL && ItemDatabase.is(attacker.itemId(), "choiceband")) {
            itemMultiplier *= 1.5D;
        }
        if (move.category() == MoveData.Category.SPECIAL && ItemDatabase.is(attacker.itemId(), "choicespecs")) {
            itemMultiplier *= 1.5D;
        }
        if (ItemDatabase.is(attacker.itemId(), "lifeorb")) {
            itemMultiplier *= 1.3D;
        }
        if (ItemDatabase.is(attacker.itemId(), "expertbelt") && effectiveness > 1.0D) {
            itemMultiplier *= 1.2D;
        }

        double screenMultiplier = 1.0D;
        boolean screen = attackerIsPlayer
            ? (move.isPhysical() ? field.reflectOnOpponent() : field.lightScreenOnOpponent())
            : (move.isPhysical() ? field.reflectOnPlayer() : field.lightScreenOnPlayer());
        if (screen && !"infiltrator".equals(TextUtils.normalize(attacker.ability()))) {
            screenMultiplier = 0.5D;
        }

        double weatherMultiplier = weatherMultiplier(field.weather(), move.type());
        double terrainMultiplier = terrainMultiplier(field.terrain(), move, attacker, defender);

        double defenderAbilityMultiplier = 1.0D;
        if ("multiscale".equals(TextUtils.normalize(defender.ability())) && defender.hpPercent() >= 0.99D) {
            defenderAbilityMultiplier *= 0.5D;
        }
        if (("filter".equals(TextUtils.normalize(defender.ability()))
            || "solidrock".equals(TextUtils.normalize(defender.ability())))
            && effectiveness > 1.0D) {
            defenderAbilityMultiplier *= 0.75D;
        }
        if ("thickfat".equals(TextUtils.normalize(defender.ability()))
            && (move.type() == PokemonType.FIRE || move.type() == PokemonType.ICE)) {
            defenderAbilityMultiplier *= 0.5D;
        }
        if ("fluffy".equals(TextUtils.normalize(defender.ability()))) {
            if (move.type() == PokemonType.FIRE) {
                defenderAbilityMultiplier *= 2.0D;
            } else if (move.isPhysical()) {
                defenderAbilityMultiplier *= 0.5D;
            }
        }

        double common = base * stab * effectiveness * weatherMultiplier * screenMultiplier
            * itemMultiplier * abilityMultiplier * defenderAbilityMultiplier * terrainMultiplier;
        int minDamage = Math.max(1, (int) Math.floor(common * 0.85D));
        int maxDamage = Math.max(1, (int) Math.floor(common));
        return new DamageRoll(effectiveness, minDamage, maxDamage);
    }

    public static SpeedMatchup compareSpeed(PokemonView player, PokemonView opponent, PokemonCompetitiveData opponentSet) {
        return compareSpeed(player, opponent, opponentSet, BattleConditions.CLEAR);
    }

    public static SpeedMatchup compareSpeed(
        PokemonView player,
        PokemonView opponent,
        PokemonCompetitiveData opponentSet,
        BattleConditions conditions
    ) {
        if (player == null || opponent == null) {
            return new SpeedMatchup(0, 0, 0, 0, SpeedVerdict.TIE_OR_SCARF);
        }
        BattleConditions field = conditions == null ? BattleConditions.CLEAR : conditions;
        PokemonCompetitiveData set = opponentSet == null ? PokemonCompetitiveData.fallbackFor(opponent) : opponentSet;
        int level = Math.max(1, opponent.level());
        int playerSpeed = applyTailwind(player.speedWithModifiers(), field.tailwind(true));
        int currentOpponentSpeed = applyTailwind(opponent.speedWithModifiers(), field.tailwind(false));
        int opponentMax = Math.max(applyTailwind(set.getMaxSpeedAtLevel(level), field.tailwind(false)), currentOpponentSpeed);
        int opponentNeutral = Math.max(applyTailwind(set.getNeutralMaxSpeedAtLevel(level), field.tailwind(false)), currentOpponentSpeed);
        int opponentScarf = Math.max(applyTailwind(set.getScarfSpeedAtLevel(level), field.tailwind(false)), currentOpponentSpeed);
        if (!ItemDatabase.is(opponent.itemId(), "choicescarf")) {
            opponentScarf = Math.max(opponentScarf, (int) Math.floor(opponentMax * 1.5D));
        }

        SpeedVerdict verdict;
        if (playerSpeed > opponentScarf + 2) {
            verdict = SpeedVerdict.FASTER;
        } else if (playerSpeed > opponentMax + 2) {
            verdict = SpeedVerdict.TIE_OR_SCARF;
        } else if (Math.abs(playerSpeed - opponentMax) <= 5 || Math.abs(playerSpeed - opponentNeutral) <= 5) {
            verdict = SpeedVerdict.TIE_OR_SCARF;
        } else {
            verdict = SpeedVerdict.SLOWER;
        }
        if (field.trickRoom()) {
            verdict = switch (verdict) {
                case FASTER -> SpeedVerdict.SLOWER;
                case SLOWER -> SpeedVerdict.FASTER;
                case TIE_OR_SCARF -> SpeedVerdict.TIE_OR_SCARF;
            };
        }
        return new SpeedMatchup(playerSpeed, opponentMax, opponentNeutral, opponentScarf, verdict, field.trickRoom());
    }

    private static int applyTailwind(int speed, boolean tailwind) {
        return tailwind ? Math.max(1, (int) Math.floor(speed * 2.0D)) : speed;
    }

    public static SwitchRecommendation evaluateBestSwitch(
        PokemonView playerActive,
        List<PokemonView> bench,
        PokemonView opponent,
        OpponentMemory memory,
        BattleConditions conditions
    ) {
        if (opponent == null || bench == null || bench.isEmpty()) {
            return null;
        }
        BattleConditions field = conditions == null ? BattleConditions.CLEAR : conditions;
        List<ThreatType> threats = threatTypes(opponent, memory);
        SwitchRecommendation best = null;
        for (PokemonView candidate : bench) {
            if (candidate == null || !candidate.alive()) {
                continue;
            }
            if (playerActive != null && candidate.speciesId().equals(playerActive.speciesId()) && candidate.currentHp() == playerActive.currentHp()) {
                continue;
            }
            double score = 0.0D;
            StringBuilder reason = new StringBuilder();

            double hazardPercent = incomingHazardPercent(candidate, field);
            if (hazardPercent > 0.0D) {
                score -= hazardPercent / 10.0D;
                appendReason(reason, "entra con " + Math.round(hazardPercent) + "% de daño");
            }

            for (ThreatType threat : threats) {
                double effectiveness = candidate.effectivenessOf(threat.type());
                double weight = threat.revealed() ? 1.2D : 1.0D;
                if (effectiveness <= 0.0D) {
                    score += 4.0D * weight;
                    appendReason(reason, "inmune a " + threat.type().getDisplayNameEs());
                } else if (effectiveness <= 0.25D) {
                    score += 3.0D * weight;
                    appendReason(reason, "resiste " + threat.type().getDisplayNameEs());
                } else if (effectiveness <= 0.5D) {
                    score += 2.0D * weight;
                } else if (effectiveness >= 4.0D) {
                    score -= 4.0D * weight;
                    appendReason(reason, "débil x4 a " + threat.type().getDisplayNameEs());
                } else if (effectiveness >= 2.0D) {
                    score -= 3.0D * weight;
                    appendReason(reason, "débil a " + threat.type().getDisplayNameEs());
                }
            }

            MoveAnalysis bestOffensive = bestMoveAgainst(candidate, opponent, field);
            if (bestOffensive != null) {
                double effectiveness = bestOffensive.effectiveness();
                if (effectiveness >= 4.0D) {
                    score += 4.0D;
                } else if (effectiveness >= 2.0D) {
                    score += 3.0D;
                }
                if (effectiveness >= 2.0D
                    && bestOffensive.move().hasKnownType()
                    && candidate.types().contains(bestOffensive.move().type())) {
                    score += 0.5D;
                }
                score += Math.min(5.0D, bestOffensive.averagePercent() / 20.0D);
                if (bestOffensive.guaranteedOhko()) {
                    score += 5.0D;
                } else if (bestOffensive.possibleOhko()) {
                    score += 2.0D;
                } else if (bestOffensive.guaranteed2Hko()) {
                    score += 2.0D;
                } else if (bestOffensive.possible2Hko()) {
                    score += 1.0D;
                }
                appendReason(reason, bestOffensive.move().displayNameEs()
                    + " " + bestOffensive.effectivenessLabel()
                    + " ~" + formatPercent(bestOffensive.averagePercent()));
            } else if (!candidate.moves().isEmpty()) {
                score -= 1.0D;
            }

            MoveAnalysis incoming = bestMoveAgainst(opponent, candidate, field);
            if (incoming != null) {
                score -= Math.min(4.0D, incoming.averagePercent() / 30.0D);
                if (incoming.guaranteedOhko()) {
                    score -= 10.0D;
                    appendReason(reason, "OHKO seguro al entrar");
                } else if (incoming.possibleOhko()) {
                    score -= 6.0D;
                    appendReason(reason, "riesgo OHKO al entrar");
                } else {
                    if (incoming.maxPercent() >= 70.0D) {
                        score -= 2.0D;
                    }
                    appendReason(reason, "recibe ~" + formatPercent(incoming.averagePercent()) + " al entrar");
                }
            }
            int hazardDamage = (int) Math.floor(candidate.maxHp() * hazardPercent / 100.0D);
            boolean entryFaints = hazardDamage >= candidate.currentHp()
                || (incoming != null && incoming.minDamage() + hazardDamage >= candidate.currentHp());
            if (entryFaints) {
                score -= 20.0D;
                appendReason(reason, "caería al entrar");
            }

            score += (candidate.hpPercent() - 0.5D) * 2.0D;
            int candidateSpeed = applyTailwind(candidate.speedWithModifiers(), field.tailwind(true));
            int opponentSpeed = applyTailwind(opponent.speedWithModifiers(), field.tailwind(false));
            boolean movesFirst = field.trickRoom()
                ? candidateSpeed < opponentSpeed
                : candidateSpeed > opponentSpeed;
            if (movesFirst) {
                score += 1.0D;
            }
            if (field.stickyWeb(true) && grounded(candidate)) {
                score -= 1.0D;
                appendReason(reason, "Red Viscosa le baja la Vel.");
            }
            if (ItemDatabase.is(candidate.itemId(), "choicescarf") && bestOffensive != null && bestOffensive.effectiveness() < 1.0D) {
                score -= 0.75D;
            }

            if (best == null || score > best.score()) {
                String reasonText = reason.isEmpty()
                    ? "Mejor perfil defensivo disponible"
                    : reason.toString();
                best = new SwitchRecommendation(
                    candidate,
                    score,
                    reasonText,
                    bestOffensive,
                    incoming,
                    estimatedTurnsToKo(bestOffensive, 1),
                    entryFaints
                );
            }
        }
        return best;
    }

    private static double stayScore(
        PokemonView player,
        PokemonView opponent,
        MoveAnalysis bestMove,
        SpeedMatchup speed,
        OpponentMemory memory,
        BattleConditions conditions
    ) {
        double score = 0.0D;
        if (hasPositiveDamage(bestMove)) {
            score += Math.min(4.0D, bestMove.effectiveness());
            score += Math.min(5.0D, bestMove.averagePercent() / 20.0D);
            if (bestMove.guaranteedOhko()) {
                score += 3.0D;
            } else if (bestMove.possibleOhko()) {
                score += 1.0D;
            } else if (bestMove.guaranteed2Hko()) {
                score += 2.0D;
            } else if (bestMove.possible2Hko()) {
                score += 1.0D;
            }
            if (bestMove.maxPercent() >= 50.0D) {
                score += 0.5D;
            }
        } else {
            score -= 2.0D;
        }

        for (ThreatType threat : threatTypes(opponent, memory)) {
            double effectiveness = player.effectivenessOf(threat.type());
            if (effectiveness <= 0.0D) {
                score += 2.0D;
            } else if (effectiveness <= 0.5D) {
                score += 1.0D;
            } else if (effectiveness >= 4.0D) {
                score -= 3.0D;
            } else if (effectiveness >= 2.0D) {
                score -= 2.0D;
            }
        }

        if (speed.verdict() == SpeedVerdict.FASTER) {
            score += 1.0D;
        }
        if (bestMove != null && bestMove.priority() > 0) {
            score += 0.5D;
            if (speed.verdict() != SpeedVerdict.FASTER) {
                score += 1.0D;
            }
            if (bestMove.possibleOhko()) {
                score += 3.0D;
            }
        }
        if (speed.verdict() == SpeedVerdict.SLOWER
            && opponentThreatensOhko(opponent, player, conditions)) {
            score -= 3.0D;
        }
        MoveAnalysis incoming = bestMoveAgainst(opponent, player, conditions);
        if (incoming != null) {
            score -= Math.min(4.0D, incoming.averagePercent() / 30.0D);
            if (incoming.guaranteedOhko()) {
                score -= 5.0D;
            } else if (incoming.possibleOhko()) {
                score -= 3.0D;
            }
        }
        score += (player.hpPercent() - 0.5D) * 2.0D;
        return score;
    }

    private static int estimatedTurnsToKo(MoveAnalysis attack, int additionalTurns) {
        if (!hasPositiveDamage(attack) || attack.averagePercent() <= 0.0D) {
            return Integer.MAX_VALUE;
        }
        int attackingTurns = Math.max(1, (int) Math.ceil(100.0D / attack.averagePercent()));
        if (attackingTurns > 100) {
            return Integer.MAX_VALUE;
        }
        return attackingTurns + Math.max(0, additionalTurns);
    }

    /**
     * Most likely next opponent action from the information available to the
     * client. This is an estimate, never a claim about hidden server-side AI.
     */
    private static String predictOpponentPlan(
        PokemonView opponent,
        PokemonView player,
        OpponentMemory memory,
        BattleConditions conditions
    ) {
        if (opponent == null || opponent.moves().isEmpty()) {
            return "";
        }
        String lastMove = memory == null ? "" : memory.getLastMove(opponent.speciesId());
        boolean choiceLocked = ItemDatabase.isChoiceItem(opponent.itemId()) && !lastMove.isEmpty();
        MoveAnalysis best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (MoveData move : opponent.moves()) {
            if (move == null || !move.isUsable() || (choiceLocked && !move.id().equals(lastMove))) {
                continue;
            }
            MoveAnalysis analysis = analyzeMove(opponent, player, move, conditions);
            double score;
            if (!analysis.isDamaging()) {
                score = -100.0D;
            } else if (analysis.effectiveness() <= 0.0D || analysis.maxDamage() <= 0) {
                // An immune attack is never a sensible predicted action while
                // the opponent has a status move or another usable option.
                continue;
            } else {
                score = analysis.averagePercent();
                if (analysis.guaranteedOhko()) {
                    score += 500.0D;
                } else if (analysis.possibleOhko()) {
                    score += 200.0D;
                }
                if (move.accuracy() > 0) {
                    score *= move.accuracy() / 100.0D;
                }
                score += Math.max(0, move.priority()) * 4.0D;
            }
            score += LearningStore.getInstance().movePredictionBonus(opponent.speciesId(), move.id());
            if (move.id().equals(lastMove)) {
                score += 5.0D;
            }
            if (best == null || score > bestScore) {
                best = analysis;
                bestScore = score;
            }
        }
        if (best == null || best.move() == null) {
            return "";
        }
        String learned = LearningStore.getInstance().hasSpeciesData(opponent.speciesId()) ? " · local" : "";
        if (!best.isDamaging()) {
            return best.move().displayNameEs() + " · estado" + learned;
        }
        return (choiceLocked ? "repite " : "")
            + best.move().displayNameEs()
            + " ~" + formatPercent(best.minPercent()) + "-" + formatPercent(best.maxPercent())
            + (choiceLocked ? " · Elección" : "") + learned;
    }

    /**
     * Conservative switch hint based only on the opponent roster synchronized
     * to the client. It identifies a sensible resistance, never a server choice.
     */
    private static String predictOpponentSwitch(
        PokemonView player,
        PokemonView opponent,
        List<PokemonView> opponentBench,
        BattleConditions conditions
    ) {
        if (opponentBench == null || opponentBench.isEmpty()) {
            return "";
        }
        MoveAnalysis pressure = bestMoveAgainst(player, opponent, conditions);
        if (!hasPositiveDamage(pressure)) {
            return "";
        }
        boolean underPressure = pressure.effectiveness() >= 2.0D
            || pressure.possibleOhko()
            || pressure.guaranteed2Hko();
        if (!underPressure) {
            return "";
        }

        PokemonView best = null;
        double bestEffectiveness = 1.0D;
        double bestScore = 1.0D;
        for (PokemonView candidate : opponentBench) {
            if (candidate == null || !candidate.alive()) {
                continue;
            }
            if (candidate.speciesId().equals(opponent.speciesId())
                && candidate.currentHp() == opponent.currentHp()) {
                continue;
            }
            double effectiveness = candidate.effectivenessOf(pressure.move().type());
            if (effectiveness >= pressure.effectiveness()) {
                continue;
            }
            double score = (pressure.effectiveness() - effectiveness) * 3.0D;
            if (effectiveness <= 0.0D) {
                score += 2.0D;
            }
            MoveAnalysis incoming = bestMoveAgainst(player, candidate, conditions);
            if (incoming != null) {
                if (incoming.guaranteedOhko()) {
                    score -= 8.0D;
                } else if (incoming.possibleOhko()) {
                    score -= 4.0D;
                }
            }
            MoveAnalysis counter = bestMoveAgainst(candidate, player, conditions);
            if (counter != null) {
                score += Math.min(2.0D, counter.averagePercent() / 50.0D);
            }
            score += LearningStore.getInstance().switchPredictionBonus(opponent.speciesId(), candidate.speciesId());
            score += candidate.hpPercent();
            if (score > bestScore) {
                best = candidate;
                bestEffectiveness = effectiveness;
                bestScore = score;
            }
        }
        return best == null
            ? ""
            : best.name() + " · " + PokemonType.formatMultiplier(bestEffectiveness)
                + " a " + pressure.move().type().getDisplayNameEs();
    }

    private static boolean opponentThreatensOhko(PokemonView opponent, PokemonView player, BattleConditions conditions) {
        for (MoveData move : opponent.moves()) {
            if (move == null || !move.isUsable() || !move.isDamaging()) {
                continue;
            }
            MoveAnalysis analysis = analyzeMove(opponent, player, move, conditions);
            if (analysis.possibleOhko()) {
                return true;
            }
        }
        return false;
    }

    private static boolean opponentHasTypeAdvantage(PokemonView opponent, PokemonView player, OpponentMemory memory) {
        for (ThreatType threat : threatTypes(opponent, memory)) {
            if (player.effectivenessOf(threat.type()) >= 2.0D) {
                return true;
            }
        }
        return false;
    }

    private static List<ThreatType> threatTypes(PokemonView opponent, OpponentMemory memory) {
        List<ThreatType> threats = new ArrayList<>();
        for (PokemonType type : opponent.types()) {
            threats.add(new ThreatType(type, false));
        }
        if (memory != null) {
            for (String rawMove : memory.getMoves(opponent.speciesId())) {
                MoveData move = MoveResolver.resolve(rawMove);
                // A revealed status move is not an offensive threat of its type.
                // Hypnosis is Psychic, but it does not make a Fighting-type weak
                // to Psychic in the way a real Psychic attack would.
                if (move != null && move.hasKnownType() && move.isDamaging()) {
                    threats.add(new ThreatType(move.type(), true));
                }
            }
        }
        return threats;
    }

    private static MoveAnalysis bestMoveAgainst(PokemonView attacker, PokemonView defender, BattleConditions conditions) {
        MoveAnalysis best = null;
        for (MoveData move : attacker.moves()) {
            if (!move.isDamaging() || !move.isUsable()) {
                continue;
            }
            MoveAnalysis analysis = analyzeMove(attacker, defender, move, conditions);
            if (!hasPositiveDamage(analysis)) {
                continue;
            }
            if (best == null || moveScore(analysis) > moveScore(best)) {
                best = analysis;
            }
        }
        return best;
    }

    private static MoveAnalysis pickBestMove(List<MoveAnalysis> analyses) {
        MoveAnalysis best = null;
        for (MoveAnalysis analysis : analyses) {
            if (!hasPositiveDamage(analysis)) {
                continue;
            }
            if (best == null || moveScore(analysis) > moveScore(best)) {
                best = analysis;
            }
        }
        if (best != null) {
            return best;
        }
        // Preserve a usable status move for Choice-lock/display purposes, but
        // never fall back to an attack that deals zero damage by immunity.
        for (MoveAnalysis analysis : analyses) {
            if (analysis.move() != null && analysis.move().isUsable() && !analysis.isDamaging()) {
                return analysis;
            }
        }
        return null;
    }

    private static boolean hasPositiveDamage(MoveAnalysis analysis) {
        return analysis != null
            && analysis.isDamaging()
            && analysis.move() != null
            && analysis.move().isUsable()
            && analysis.effectiveness() > 0.0D
            && analysis.maxDamage() > 0;
    }

    private static double moveScore(MoveAnalysis analysis) {
        if (!analysis.isDamaging()) {
            return -1.0D;
        }
        if (analysis.move() != null && !analysis.move().isUsable()) {
            return -10_000.0D;
        }
        double score = analysis.averagePercent();
        if (analysis.guaranteedOhko()) {
            score += 250.0D;
        } else if (analysis.possibleOhko()) {
            score += 90.0D;
        } else if (analysis.guaranteed2Hko()) {
            score += 35.0D;
        }
        if (analysis.move().accuracy() > 0) {
            score *= analysis.move().accuracy() / 100.0D;
        }
        return score;
    }

    private static double terrainMultiplier(
        BattleConditions.Terrain terrain,
        MoveData move,
        PokemonView attacker,
        PokemonView defender
    ) {
        if (terrain == null || terrain == BattleConditions.Terrain.NONE || move == null || !move.hasKnownType()) {
            return 1.0D;
        }
        boolean attackerGrounded = grounded(attacker);
        boolean defenderGrounded = grounded(defender);
        return switch (terrain) {
            case ELECTRIC -> attackerGrounded && move.type() == PokemonType.ELECTRIC ? 1.3D : 1.0D;
            case GRASSY -> {
                if (isGroundMove(move.id()) && defenderGrounded) {
                    yield 0.5D;
                }
                yield attackerGrounded && move.type() == PokemonType.GRASS ? 1.3D : 1.0D;
            }
            case PSYCHIC -> attackerGrounded && move.type() == PokemonType.PSYCHIC ? 1.3D : 1.0D;
            case MISTY -> defenderGrounded && move.type() == PokemonType.DRAGON ? 0.5D : 1.0D;
            default -> 1.0D;
        };
    }

    private static boolean grounded(PokemonView pokemon) {
        if (pokemon == null) {
            return false;
        }
        if (pokemon.types().contains(PokemonType.FLYING)) {
            return false;
        }
        if ("levitate".equals(TextUtils.normalize(pokemon.ability()))) {
            return false;
        }
        return !ItemDatabase.is(pokemon.itemId(), "airballoon");
    }

    private static boolean isGroundMove(String id) {
        String key = TextUtils.normalize(id);
        return key.equals("earthquake") || key.equals("bulldoze") || key.equals("magnitude");
    }

    /**
     * Expected percentage of max HP lost when this Pokémon switches into the
     * hazards currently set on the player's side.
     */
    static double incomingHazardPercent(PokemonView candidate, BattleConditions conditions) {
        if (candidate == null || conditions == null) {
            return 0.0D;
        }
        double percent = 0.0D;
        if (conditions.stealthRock(true) > 0) {
            percent += 12.5D * candidate.effectivenessOf(PokemonType.ROCK);
        }
        if (conditions.spikes(true) > 0 && grounded(candidate)) {
            percent += switch (conditions.spikes(true)) {
                case 1 -> 12.5D;
                case 2 -> 16.7D;
                default -> 25.0D;
            };
        }
        return Math.min(75.0D, percent);
    }

    private static double weatherMultiplier(BattleConditions.Weather weather, PokemonType moveType) {
        if (weather == null) {
            return 1.0D;
        }
        return switch (weather) {
            case SUN -> moveType == PokemonType.FIRE ? 1.5D : moveType == PokemonType.WATER ? 0.5D : 1.0D;
            case RAIN -> moveType == PokemonType.WATER ? 1.5D : moveType == PokemonType.FIRE ? 0.5D : 1.0D;
            default -> 1.0D;
        };
    }

    private static boolean ignoresDefenderAbility(String ability) {
        return switch (TextUtils.normalize(ability)) {
            case "moldbreaker", "turboblaze", "teravolt" -> true;
            default -> false;
        };
    }

    private static boolean abilityBlocksMove(String ability, MoveData move) {
        String key = TextUtils.normalize(ability);
        return switch (key) {
            case "levitate" -> move.type() == PokemonType.GROUND;
            case "flashfire" -> move.type() == PokemonType.FIRE;
            case "waterabsorb", "stormdrain", "dryskin" -> move.type() == PokemonType.WATER;
            case "voltabsorb", "lightningrod", "motordrive" -> move.type() == PokemonType.ELECTRIC;
            case "sapsipper" -> move.type() == PokemonType.GRASS;
            case "bulletproof" -> isBallisticMove(move.id());
            case "soundproof" -> isSoundMove(move.id());
            default -> false;
        };
    }

    private static boolean isBiteMove(String id) {
        String key = TextUtils.normalize(id);
        return key.contains("bite") || key.contains("fang") || key.contains("crunch");
    }

    private static boolean isPunchMove(String id) {
        String key = TextUtils.normalize(id);
        return key.contains("punch") || key.contains("fist");
    }

    private static boolean isBallisticMove(String id) {
        String key = TextUtils.normalize(id);
        return key.contains("ball") || key.contains("bomb") || key.contains("shot");
    }

    private static boolean isSoundMove(String id) {
        String key = TextUtils.normalize(id);
        return key.contains("sound") || key.contains("voice") || key.contains("song") || key.contains("pulse");
    }

    private static void appendReason(StringBuilder builder, String text) {
        if (builder.indexOf(text) >= 0) {
            return;
        }
        if (!builder.isEmpty()) {
            builder.append(" · ");
        }
        builder.append(text);
        if (builder.length() > 72) {
            builder.setLength(72);
            builder.append("…");
        }
    }

    public static String formatPercent(double value) {
        if (value >= 999.0D) {
            return "999%+";
        }
        return String.format(Locale.ROOT, "%.0f%%", value);
    }

    private record ThreatType(PokemonType type, boolean revealed) {
    }

    /** Returns the best damaging move for the HUD summary without recalculating the whole battle. */
    public static MoveAnalysis bestMove(PokemonView attacker, PokemonView defender, BattleConditions conditions) {
        return bestMoveAgainst(attacker, defender, conditions);
    }

    /** Damage helpers exposed for tests. */
    public static double typeEffectiveness(PokemonType attack, List<PokemonType> defense) {
        return PokemonType.effectivenessAgainst(attack, defense);
    }

    public static MoveData moveFor(String id) {
        return MoveDatabase.get(id);
    }

    public static Map<String, Integer> emptyBoosts() {
        return Map.of();
    }

    public static Comparator<MoveAnalysis> byTacticalValue() {
        return (left, right) -> Double.compare(moveScore(right), moveScore(left));
    }
}
