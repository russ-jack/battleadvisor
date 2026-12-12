package com.jackkai.battleadvisor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ranks party/PC Pokémon against one or two raid/boss types. */
public final class TeamAdvisorEngine {
    private TeamAdvisorEngine() {
    }

    public record Candidate(
        PokemonView pokemon,
        List<MoveAnalysisView> moves,
        MoveAnalysisView bestMove,
        double score,
        String reasonEs
    ) {
    }

    /** Lightweight move result used by the screen without exposing engine internals. */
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

    public static List<Candidate> recommend(
        List<PokemonView> pokemon,
        List<PokemonType> bossTypes,
        int limit
    ) {
        if (pokemon == null || pokemon.isEmpty()) {
            return List.of();
        }
        List<PokemonType> types = bossTypes == null || bossTypes.isEmpty()
            ? List.of(PokemonType.NORMAL)
            : List.copyOf(bossTypes);
        PokemonView boss = PokemonView.builder()
            .name("Jefe")
            .speciesId("raidboss")
            .types(types)
            .level(100)
            .currentHp(100_000)
            .maxHp(100_000)
            .attack(200)
            .defence(200)
            .specialAttack(200)
            .specialDefence(200)
            .speed(200)
            .playerSide(false)
            .build();

        List<Candidate> result = new ArrayList<>();
        for (PokemonView candidate : pokemon) {
            if (candidate == null || !candidate.alive()) {
                continue;
            }
            List<MoveAnalysisView> moves = new ArrayList<>();
            for (MoveData move : candidate.moves()) {
                if (move == null || !move.isUsable()) {
                    continue;
                }
                DamageAndMatchupEngine.MoveAnalysis analysis = DamageAndMatchupEngine.analyzeMove(
                    candidate, boss, move, BattleConditions.CLEAR);
                moves.add(new MoveAnalysisView(
                    move, analysis.effectiveness(), analysis.minDamage(), analysis.maxDamage()));
            }
            moves.sort(Comparator.comparingInt((MoveAnalysisView view) -> view.maxDamage()).reversed());

            MoveAnalysisView best = moves.stream()
                .filter(view -> view.move() != null && view.move().isDamaging() && view.effectiveness() > 0.0D)
                .max(Comparator.comparingDouble(view -> (view.minDamage() + view.maxDamage()) / 2.0D))
                .orElse(null);

            double defensive = 0.0D;
            for (PokemonType bossType : types) {
                double effectiveness = candidate.effectivenessOf(bossType);
                if (effectiveness <= 0.0D) {
                    defensive += 4.0D;
                } else if (effectiveness <= 0.25D) {
                    defensive += 3.0D;
                } else if (effectiveness <= 0.5D) {
                    defensive += 2.0D;
                } else if (effectiveness >= 4.0D) {
                    defensive -= 4.0D;
                } else if (effectiveness >= 2.0D) {
                    defensive -= 2.0D;
                }
            }

            double averageDamage = best == null ? 0.0D : (best.minDamage() + best.maxDamage()) / 2.0D;
            double score = averageDamage / 8.0D + defensive + candidate.hpPercent() * 2.0D;
            if (best == null) {
                score -= 100.0D;
            }
            String reason = best == null
                ? "Sin ataque dañino usable"
                : PokemonType.formatMultiplier(best.effectiveness())
                    + " · " + best.minDamage() + "-" + best.maxDamage() + " daño";
            result.add(new Candidate(candidate, List.copyOf(moves), best, score, reason));
        }
        result.sort(Comparator.comparingDouble(Candidate::score).reversed());
        return result.size() > limit ? List.copyOf(result.subList(0, Math.max(0, limit))) : result;
    }
}
