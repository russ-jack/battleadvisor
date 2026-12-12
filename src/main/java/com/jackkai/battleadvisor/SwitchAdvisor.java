package com.jackkai.battleadvisor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Real-time switch recommendations for regular battles (singles/doubles).
 * Uses the immutable battle-party snapshot, filters only alive Pokémon and
 * scores them against the current opponent and field conditions.
 */
public final class SwitchAdvisor {
    private static final Logger LOGGER = Logger.getLogger(SwitchAdvisor.class.getName());

    public record Candidate(
        PokemonView pokemon,
        List<MoveAnalysisView> moves,
        MoveAnalysisView bestMove,
        double score,
        String reasonEs,
        boolean pc
    ) {}

    /** Lightweight move result for the HUD without exposing engine internals. */
    public record MoveAnalysisView(
        MoveData move,
        double effectiveness,
        int minDamage,
        int maxDamage
    ) {
        public String effectivenessLabel() {
            if (move == null || !move.isDamaging()) {
                return "ESTADO";
            }
            if (effectiveness <= 0.0D) {
                return "INMUNE";
            }
            return PokemonType.formatMultiplier(effectiveness);
        }
    }

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "battleadvisor-switch");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile List<Candidate> cachedRecommendations = List.of();
    private static volatile String cacheKey = "";
    private static volatile long cacheAt;
    private static volatile boolean computing;

    private SwitchAdvisor() {}

    /**
     * Returns the top N switch candidates for the current battle. The original
     * entry point remains for callers that already obtain the active-opponent
     * count from the tracker on the client thread.
     */
    public static List<Candidate> recommendations(BattleSnapshot snapshot) {
        return recommendations(snapshot, BattleStateTracker.INSTANCE.getOpponentTargetCount());
    }

    /**
     * Singles return two candidates; doubles and multi battles return four.
     * Only immutable snapshot data is captured by the background task.
     */
    public static List<Candidate> recommendations(BattleSnapshot snapshot, int opponentActiveCount) {
        if (snapshot == null || !snapshot.valid() || snapshot.opponentActive() == null) {
            cachedRecommendations = List.of();
            cacheKey = "";
            cacheAt = 0L;
            return cachedRecommendations;
        }

        final int limit = recommendationLimit(opponentActiveCount);
        final String key = buildCacheKey(snapshot, opponentActiveCount);
        final List<PokemonView> battleBench = snapshot.playerBench();
        final PokemonView opponent = snapshot.opponentActive();
        final BattleConditions conditions = snapshot.conditions();
        final boolean allowFaintingEntries = !snapshot.playerActive().alive();

        long now = System.currentTimeMillis();
        if (key.equals(cacheKey) && (computing || now - cacheAt < 2000L)) {
            return cachedRecommendations;
        }
        if (computing) {
            // Never show candidates calculated for another active Pokémon,
            // opponent or field state while the newest request is waiting.
            return key.equals(cacheKey) ? cachedRecommendations : List.of();
        }

        cacheKey = key;
        cachedRecommendations = List.of();
        computing = true;

        IO.execute(() -> {
            try {
                List<Candidate> computed = computeRecommendations(
                    battleBench, opponent, conditions, limit, allowFaintingEntries);
                if (key.equals(cacheKey)) {
                    cachedRecommendations = List.copyOf(computed);
                    cacheAt = System.currentTimeMillis();
                }
            } catch (Exception exception) {
                LOGGER.log(Level.WARNING, "Could not compute switch recommendations", exception);
                if (key.equals(cacheKey)) {
                    cacheAt = 0L;
                }
            } finally {
                computing = false;
            }
        });

        return List.of();
    }

    static int recommendationLimit(int opponentActiveCount) {
        return opponentActiveCount > 1 ? 4 : 2;
    }

    /**
     * Pure calculation kept separate from Minecraft/Cobblemon state so it is
     * safe on the worker thread and deterministic in unit tests.
     */
    static List<Candidate> computeRecommendations(
        List<PokemonView> battleBench,
        PokemonView opponent,
        BattleConditions conditions,
        int limit,
        boolean allowFaintingEntries
    ) {
        if (battleBench == null || battleBench.isEmpty() || opponent == null || limit <= 0) {
            return List.of();
        }

        BattleConditions field = conditions == null ? BattleConditions.CLEAR : conditions;
        List<Candidate> result = new ArrayList<>();

        for (PokemonView candidate : battleBench) {
            if (candidate == null || !candidate.alive()) {
                continue;
            }

            List<DamageAndMatchupEngine.MoveAnalysis> analyses = analyseMoves(candidate, opponent, field);
            DamageAndMatchupEngine.MoveAnalysis best = bestDamagingMove(analyses);
            List<MoveAnalysisView> moves = new ArrayList<>();
            for (DamageAndMatchupEngine.MoveAnalysis analysis : analyses) {
                moves.add(new MoveAnalysisView(
                    analysis.move(), analysis.effectiveness(), analysis.minDamage(), analysis.maxDamage()));
            }
            moves.sort(Comparator.comparingInt((MoveAnalysisView view) -> view.maxDamage()).reversed());
            MoveAnalysisView bestView = best == null ? null : new MoveAnalysisView(
                best.move(), best.effectiveness(), best.minDamage(), best.maxDamage());

            double defensive = 0.0D;
            for (PokemonType opponentType : opponent.types()) {
                double effectiveness = candidate.effectivenessOf(opponentType);
                if (effectiveness <= 0.0D) defensive += 4.0D;
                else if (effectiveness <= 0.25D) defensive += 3.0D;
                else if (effectiveness <= 0.5D) defensive += 2.0D;
                else if (effectiveness >= 4.0D) defensive -= 4.0D;
                else if (effectiveness >= 2.0D) defensive -= 2.0D;
            }

            DamageAndMatchupEngine.MoveAnalysis incoming = bestMoveAgainst(opponent, candidate, field);
            if (incoming != null) {
                if (incoming.effectiveness() <= 0.0D) defensive += 3.0D;
                else if (incoming.effectiveness() <= 0.5D) defensive += 2.0D;
                else if (incoming.effectiveness() >= 4.0D) defensive -= 3.0D;
                else if (incoming.effectiveness() >= 2.0D) defensive -= 2.0D;
            }

            double score = defensive + (candidate.hpPercent() - 0.5D) * 2.0D;
            if (best == null) {
                score -= 100.0D;
            } else {
                if (best.effectiveness() >= 4.0D) score += 4.0D;
                else if (best.effectiveness() >= 2.0D) score += 3.0D;
                score += Math.min(5.0D, best.averagePercent() / 20.0D);
                if (best.guaranteedOhko()) score += 5.0D;
                else if (best.possibleOhko()) score += 2.0D;
                else if (best.guaranteed2Hko()) score += 2.0D;
                else if (best.possible2Hko()) score += 1.0D;
            }

            if (incoming != null) {
                score -= Math.min(4.0D, incoming.averagePercent() / 30.0D);
                if (incoming.guaranteedOhko()) score -= 10.0D;
                else if (incoming.possibleOhko()) score -= 6.0D;
                else if (incoming.maxPercent() >= 70.0D) score -= 2.0D;
            }

            double hazardPercent = DamageAndMatchupEngine.incomingHazardPercent(candidate, field);
            if (hazardPercent > 0.0D) {
                score -= hazardPercent / 10.0D;
            }
            int hazardDamage = (int) Math.floor(candidate.maxHp() * hazardPercent / 100.0D);
            boolean entryFaints = hazardDamage >= candidate.currentHp()
                || (incoming != null && incoming.minDamage() + hazardDamage >= candidate.currentHp());

            // A living active Pokémon must not be replaced by a candidate that
            // faints on entry. After a faint, all living replacements remain
            // available because the player is forced to choose one.
            if (entryFaints && !allowFaintingEntries) {
                continue;
            }
            if (entryFaints) {
                score -= 20.0D;
            }

            String reason;
            if (best == null) {
                reason = "Sin ataque dañino usable";
            } else {
                reason = PokemonType.formatMultiplier(best.effectiveness())
                    + " · " + best.minDamage() + "-" + best.maxDamage() + " daño";
                if (incoming != null && incoming.effectiveness() <= 0.5D) {
                    reason += " · resiste al rival";
                }
            }
            if (entryFaints) {
                reason += " · caería al entrar";
            } else if (incoming != null && incoming.guaranteedOhko()) {
                reason += " · riesgo OHKO";
            }

            result.add(new Candidate(
                candidate,
                List.copyOf(moves),
                bestView,
                score,
                reason,
                false
            ));
        }

        result.sort(Comparator.comparingDouble(Candidate::score).reversed());
        return result.size() > limit ? List.copyOf(result.subList(0, limit)) : List.copyOf(result);
    }

    private static List<DamageAndMatchupEngine.MoveAnalysis> analyseMoves(
        PokemonView attacker,
        PokemonView defender,
        BattleConditions conditions
    ) {
        List<DamageAndMatchupEngine.MoveAnalysis> analyses = new ArrayList<>();
        for (MoveData move : attacker.moves()) {
            if (move != null && move.isUsable()) {
                analyses.add(DamageAndMatchupEngine.analyzeMove(attacker, defender, move, conditions));
            }
        }
        return analyses;
    }

    private static DamageAndMatchupEngine.MoveAnalysis bestDamagingMove(
        List<DamageAndMatchupEngine.MoveAnalysis> analyses
    ) {
        DamageAndMatchupEngine.MoveAnalysis best = null;
        for (DamageAndMatchupEngine.MoveAnalysis analysis : analyses) {
            if (!analysis.isDamaging() || analysis.maxDamage() <= 0 || analysis.effectiveness() <= 0.0D) {
                continue;
            }
            if (best == null || analysis.averagePercent() > best.averagePercent()) {
                best = analysis;
            }
        }
        return best;
    }

    public static DamageAndMatchupEngine.MoveAnalysis bestMoveAgainst(
        PokemonView attacker,
        PokemonView defender,
        BattleConditions conditions
    ) {
        return bestDamagingMove(analyseMoves(attacker, defender, conditions));
    }

    /** Includes every input that can change candidates, ranking or HUD text. */
    static String buildCacheKey(BattleSnapshot snapshot, int opponentActiveCount) {
        StringBuilder key = new StringBuilder(512);
        key.append("limit=").append(recommendationLimit(opponentActiveCount))
            .append(";turn=").append(snapshot.turn())
            .append(";conditions=").append(snapshot.conditions());
        appendPokemonKey(key, "active", snapshot.playerActive());
        appendPokemonKey(key, "opponent", snapshot.opponentActive());
        List<PokemonView> bench = snapshot.playerBench();
        for (int index = 0; index < bench.size(); index++) {
            appendPokemonKey(key, "bench" + index, bench.get(index));
        }
        return key.toString();
    }

    private static void appendPokemonKey(StringBuilder key, String role, PokemonView pokemon) {
        key.append(';').append(role).append('=');
        if (pokemon == null) {
            key.append("null");
            return;
        }
        key.append(pokemon.name()).append('|')
            .append(pokemon.speciesId()).append('|')
            .append(pokemon.form()).append('|')
            .append(pokemon.storageLocation()).append('|')
            .append(pokemon.types()).append('|')
            .append(pokemon.level()).append('|')
            .append(pokemon.currentHp()).append('/').append(pokemon.maxHp()).append('|')
            .append(pokemon.attack()).append(',').append(pokemon.defence()).append(',')
            .append(pokemon.specialAttack()).append(',').append(pokemon.specialDefence()).append(',')
            .append(pokemon.speed()).append('|')
            .append(pokemon.status()).append('|')
            .append(pokemon.itemId()).append('|')
            .append(pokemon.ability()).append('|');
        pokemon.boosts().entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> key.append(entry.getKey()).append(':').append(entry.getValue()).append(','));
        key.append('|');
        for (MoveData move : pokemon.moves()) {
            if (move == null) {
                key.append("null;");
                continue;
            }
            key.append(move.id()).append(':')
                .append(move.type()).append(':')
                .append(move.category()).append(':')
                .append(move.power()).append(':')
                .append(move.accuracy()).append(':')
                .append(move.priority()).append(':')
                .append(move.estimated()).append(':')
                .append(move.currentPp()).append('/').append(move.maxPp()).append(';');
        }
    }
}
