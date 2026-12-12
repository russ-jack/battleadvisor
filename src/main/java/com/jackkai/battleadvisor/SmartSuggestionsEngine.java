package com.jackkai.battleadvisor;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Intelligent suggestions engine for team improvement.
 * Analyzes teams and provides actionable recommendations.
 */
public final class SmartSuggestionsEngine {
    private SmartSuggestionsEngine() {}

    public record Suggestion(String category, String text, int priority, String icon) {
        public static Suggestion of(String category, String text, int priority, String icon) {
            return new Suggestion(category, text, priority, icon);
        }
    }

    /**
     * Analyze a team and generate smart suggestions.
     */
    public static List<Suggestion> analyze(TeamOptimizerEngine.OptimizedTeam team) {
        List<Suggestion> suggestions = new ArrayList<>();

        checkTypeWeaknesses(team, suggestions);
        checkSpeedControl(team, suggestions);
        checkHazardControl(team, suggestions);
        checkRoleBalance(team, suggestions);
        checkWinConditions(team, suggestions);
        checkItemChoices(team, suggestions);
        checkMoveCoverage(team, suggestions);

        // Sort by priority (higher first)
        suggestions.sort(Comparator.comparingInt(Suggestion::priority).reversed());
        return suggestions;
    }

    private static void checkTypeWeaknesses(TeamOptimizerEngine.OptimizedTeam team, List<Suggestion> out) {
        Map<PokemonType, Integer> weaknesses = new HashMap<>();
        Map<PokemonType, Integer> resistances = new HashMap<>();

        for (var member : team.members) {
            for (PokemonType type : PokemonType.values()) {
                double eff = member.getTypeEffectiveness(type);
                if (eff >= 2.0) weaknesses.merge(type, 1, Integer::sum);
                if (eff <= 0.5) resistances.merge(type, 1, Integer::sum);
            }
        }

        // Find critical shared weaknesses
        for (var entry : weaknesses.entrySet()) {
            PokemonType type = entry.getKey();
            int count = entry.getValue();
            if (count >= 3) {
                out.add(Suggestion.of("CRÍTICO",
                    "⚠️ " + count + " Pokémon débiles a " + type.getDisplayNameEs() +
                    ". Añade resistencia " + type.getDisplayNameEs() + ".",
                    100, "🔴"));
            } else if (count == 2) {
                int resCount = resistances.getOrDefault(type, 0);
                if (resCount == 0) {
                    out.add(Suggestion.of("Cobertura",
                        "2 débiles a " + type.getDisplayNameEs() + " sin resistencias. " +
                        "Considera añadir un counter.",
                        80, "🟡"));
                }
            }
        }
    }

    private static void checkSpeedControl(TeamOptimizerEngine.OptimizedTeam team, List<Suggestion> out) {
        long speedControl = team.members.stream().filter(m -> m.hasSpeedControl).count();
        long trickRoom = team.members.stream().filter(m -> m.hasTrickRoom).count();
        long priority = team.members.stream().filter(m -> m.hasPriority).count();

        // Check average speed
        double avgSpeed = team.members.stream()
            .mapToInt(m -> m.pokemon.speed()).average().orElse(80);

        if (speedControl == 0 && trickRoom == 0) {
            if (avgSpeed < 85) {
                out.add(Suggestion.of("Velocidad",
                    "Equipo lento sin speed control. Añade Trick Room o Tailwind.",
                    90, "⚡"));
            } else if (avgSpeed < 100 && priority == 0) {
                out.add(Suggestion.of("Velocidad",
                    "Sin speed control ni priority. Considera Tailwind o movimientos +1.",
                    60, "⚡"));
            }
        }
    }

    private static void checkHazardControl(TeamOptimizerEngine.OptimizedTeam team, List<Suggestion> out) {
        long hazardControl = team.members.stream().filter(m -> m.hasHazardControl).count();
        long rapidSpin = team.members.stream().filter(m -> m.hasRapidSpin).count();
        long magicBounce = team.members.stream().filter(m -> m.hasMagicBounce).count();

        // Check Stealth Rock weakness
        long rockWeak = team.members.stream()
            .filter(m -> m.getTypeEffectiveness(PokemonType.ROCK) >= 2.0).count();

        if (hazardControl == 0 && rapidSpin == 0 && magicBounce == 0) {
            if (rockWeak >= 2) {
                out.add(Suggestion.of("Hazards",
                    rockWeak + " débiles a Rocas sin removal. Añade Rapid Spin/Defog.",
                    85, "🧹"));
            } else {
                out.add(Suggestion.of("Hazards",
                    "Sin hazard removal. Defog o Rapid Spin recomendado.",
                    50, "🧹"));
            }
        }
    }

    private static void checkRoleBalance(TeamOptimizerEngine.OptimizedTeam team, List<Suggestion> out) {
        Map<TeamOptimizerEngine.Role, Long> roles = team.members.stream()
            .collect(Collectors.groupingBy(m -> m.role, Collectors.counting()));

        long attackers = roles.getOrDefault(TeamOptimizerEngine.Role.ATTACKER, 0L) +
                        roles.getOrDefault(TeamOptimizerEngine.Role.WALLBREAKER, 0L);
        long defenders = roles.getOrDefault(TeamOptimizerEngine.Role.WALL, 0L) +
                        roles.getOrDefault(TeamOptimizerEngine.Role.SUPPORT, 0L);

        if (team.format == TeamOptimizerEngine.Format.SINGLES) {
            if (attackers >= 5) {
                out.add(Suggestion.of("Balance",
                    "Demasiados atacantes (" + attackers + "). Añade un Wall o Pivot.",
                    70, "⚖️"));
            } else if (defenders == 0) {
                out.add(Suggestion.of("Balance",
                    "Sin walls ni support. El equipo es frágil.",
                    65, "⚖️"));
            }

            long pivots = roles.getOrDefault(TeamOptimizerEngine.Role.PIVOT, 0L);
            if (pivots == 0) {
                out.add(Suggestion.of("Balance",
                    "Sin pivots. U-turn/Volt Switch ayuda a mantener momentum.",
                    45, "🔄"));
            }
        }
    }

    private static void checkWinConditions(TeamOptimizerEngine.OptimizedTeam team, List<Suggestion> out) {
        List<String> winConditions = new ArrayList<>();

        for (var member : team.members) {
            // Check for setup sweepers
            boolean hasSetup = member.moves.stream().anyMatch(m ->
                m.name().toLowerCase().contains("dance") ||
                m.name().toLowerCase().contains("nasty") ||
                m.name().toLowerCase().contains("bulk") ||
                m.name().toLowerCase().contains("calm") ||
                m.name().toLowerCase().contains("shell") ||
                m.name().toLowerCase().contains("shift")
            );

            if (hasSetup) {
                winConditions.add(member.pokemon.name() + " sweep");
            }

            // Check for late-game cleaners
            if (member.role == TeamOptimizerEngine.Role.CLEANER) {
                winConditions.add(member.pokemon.name() + " late-game");
            }
        }

        if (winConditions.isEmpty()) {
            out.add(Suggestion.of("Win Condition",
                "Sin win condition clara. Añade un setup sweeper (Dragon Dance, Nasty Plot).",
                75, "🎯"));
        } else if (winConditions.size() == 1) {
            out.add(Suggestion.of("Win Condition",
                "Solo 1 win condition (" + winConditions.get(0) + "). Añade plan B.",
                55, "🎯"));
        }
    }

    private static void checkItemChoices(TeamOptimizerEngine.OptimizedTeam team, List<Suggestion> out) {
        long choiceItems = team.members.stream()
            .filter(m -> m.item.toLowerCase().contains("choice")).count();

        long leftovers = team.members.stream()
            .filter(m -> m.item.equalsIgnoreCase("leftovers")).count();

        if (choiceItems >= 3) {
            out.add(Suggestion.of("Items",
                choiceItems + " Choice items. Demasiado locking, considera variar.",
                40, "🎒"));
        }

        if (leftovers >= 4) {
            out.add(Suggestion.of("Items",
                "Muchos Leftovers (" + leftovers + "). Diversifica items para más utility.",
                35, "🎒"));
        }

        // Check for missing boots on rock-weak Pokémon
        for (var member : team.members) {
            double rockEff = member.getTypeEffectiveness(PokemonType.ROCK);
            if (rockEff >= 2.0 && !member.item.toLowerCase().contains("boots")) {
                out.add(Suggestion.of("Items",
                    member.pokemon.name() + " débil a Rocas sin Heavy-Duty Boots.",
                    70, "🥾"));
            }
        }
    }

    private static void checkMoveCoverage(TeamOptimizerEngine.OptimizedTeam team, List<Suggestion> out) {
        Set<PokemonType> coverageTypes = new HashSet<>();

        for (var member : team.members) {
            for (var move : member.moves) {
                if (move.category() != MoveData.Category.STATUS) {
                    coverageTypes.add(move.type());
                }
            }
        }

        // Check for common coverage gaps
        List<String> gaps = new ArrayList<>();
        if (!coverageTypes.contains(PokemonType.ICE)) {
            gaps.add("Hielo (Dragón/Tierra)");
        }
        if (!coverageTypes.contains(PokemonType.FAIRY)) {
            gaps.add("Hada (Dragón/Lucha)");
        }
        if (!coverageTypes.contains(PokemonType.GROUND)) {
            gaps.add("Tierra (Acero/Eléctrico)");
        }

        if (!gaps.isEmpty() && gaps.size() <= 2) {
            out.add(Suggestion.of("Cobertura",
                "Falta cobertura: " + String.join(", ", gaps) + ".",
                50, "🎯"));
        }
    }

    /**
     * Generate win conditions summary for display.
     */
    public static List<String> detectWinConditions(TeamOptimizerEngine.OptimizedTeam team) {
        List<String> conditions = new ArrayList<>();

        for (var member : team.members) {
            for (var move : member.moves) {
                String name = move.name().toLowerCase();
                if (name.contains("dragon dance")) {
                    conditions.add("🐉 " + member.pokemon.name() + " DD sweep");
                } else if (name.contains("nasty plot")) {
                    conditions.add("🧠 " + member.pokemon.name() + " NP sweep");
                } else if (name.contains("swords dance")) {
                    conditions.add("⚔️ " + member.pokemon.name() + " SD sweep");
                } else if (name.contains("quiver dance")) {
                    conditions.add("🦋 " + member.pokemon.name() + " QD sweep");
                } else if (name.contains("shell smash")) {
                    conditions.add("🐚 " + member.pokemon.name() + " Smash sweep");
                } else if (name.contains("belly drum")) {
                    conditions.add("🥁 " + member.pokemon.name() + " Drum sweep");
                }
            }
        }

        if (conditions.isEmpty()) {
            conditions.add("⚠️ Sin setup sweepers - ganar por presión");
        }

        return conditions;
    }
}
