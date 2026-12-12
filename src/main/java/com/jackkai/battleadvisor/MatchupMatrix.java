package com.jackkai.battleadvisor;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Real matchup analysis against meta archetypes.
 * Not just "good/bad" but specific threats and how to handle them.
 */
public final class MatchupMatrix {
    private MatchupMatrix() {}

    public record ArchetypeMatchup(
        String archetype,
        String rating,           // "FAVORABLE", "NEUTRO", "DESFAVORABLE", "MUY MALO"
        int score,               // -100 to +100
        List<String> threats,    // Specific threats from this archetype
        List<String> answers,    // How to handle each threat
        String gameplan          // Specific gameplan against this archetype
    ) {}

    // Meta archetypes with their key Pokemon and strategies
    private static final Map<String, ArchetypeInfo> ARCHETYPES = new HashMap<>();

    record ArchetypeInfo(
        String name,
        List<String> keyPokemon,
        List<String> commonMoves,
        String strategy,
        List<String> weaknesses   // Types that counter this archetype
    ) {}

    static {
        ARCHETYPES.put("rain", new ArchetypeInfo(
            "Rain Offense",
            List.of("Pelipper", "Kingdra", "Ludicolo", "Barraskewda", "Urshifu-Rapid"),
            List.of("Hydro Pump", "Hurricane", "Draco Meteor", "Surging Strikes"),
            "Swift Swim + lluvia = velocidad x2 y daño Water x1.5",
            List.of("Electric", "Grass", "Water Absorb", "Storm Drain", "Cloud Nine")
        ));

        ARCHETYPES.put("sun", new ArchetypeInfo(
            "Sun Offense",
            List.of("Torkoal", "Venusaur", "Lilligant", "Charizard", "Flutter Mane"),
            List.of("Eruption", "Solar Beam", "Heat Wave", "Moonblast"),
            "Drought + Chlorophyll = velocidad x2 y daño Fire x1.5",
            List.of("Water", "Rock", "Fire Resist", "Cloud Nine", "Air Lock")
        ));

        ARCHETYPES.put("sand", new ArchetypeInfo(
            "Sand Offense",
            List.of("Tyranitar", "Excadrill", "Garchomp", "Landorus-Therian"),
            List.of("Earthquake", "Rock Slide", "Iron Head", "Stone Edge"),
            "Sand Stream + Sand Rush = velocidad x2 y SpD Rock x1.5",
            List.of("Water", "Grass", "Fighting", "Ground", "Steel")
        ));

        ARCHETYPES.put("snow", new ArchetypeInfo(
            "Snow Offense",
            List.of("Ninetales-Alola", "Sandslash-Alola", "Baxcalibur", "Mamoswine"),
            List.of("Blizzard", "Aurora Veil", "Icicle Crash", "Ice Shard"),
            "Snow Warning + Slush Rush = velocidad x2 y Def Ice x1.5",
            List.of("Fire", "Fighting", "Rock", "Steel")
        ));

        ARCHETYPES.put("trick_room", new ArchetypeInfo(
            "Trick Room",
            List.of("Porygon2", "Dusclops", "Torkoal", "Conkeldurr", "Escavalier", "Rhyperior"),
            List.of("Trick Room", "Eruption", "Drain Punch", "Megahorn", "Earthquake"),
            "TR invierte velocidades - sus lentos ahora son rápidos",
            List.of("Taunt", "Fast Pokemon", "Priority", "Own TR", "Imprison")
        ));

        ARCHETYPES.put("tailwind", new ArchetypeInfo(
            "Tailwind Offense",
            List.of("Whimsicott", "Tornadus", "Talonflame", "Salamence"),
            List.of("Tailwind", "Moonblast", "Brave Bird", "Draco Meteor"),
            "Tailwind duplica velocidad del equipo por 4 turnos",
            List.of("Trick Room", "Priority", "Thunder Wave", "Speed Control")
        ));

        ARCHETYPES.put("psy_spam", new ArchetypeInfo(
            "Psychic Spam",
            List.of("Indeedee-F", "Indeedee", "Armarouge", "Tapu Lele"),
            List.of("Expanding Force", "Psychic", "Psyshock", "Moonblast"),
            "Psychic Terrain + Expanding Force = spread devastador",
            List.of("Dark", "Steel", "Psychic Immunity", "Wide Guard")
        ));

        ARCHETYPES.put("grassy", new ArchetypeInfo(
            "Grassy Offense",
            List.of("Rillaboom", "Tapu Bulu", "Tsareena", "Kartana"),
            List.of("Grassy Glide", "Wood Hammer", "Play Rough", "Leaf Blade"),
            "Grassy Terrain + Grassy Glide = priority STAB",
            List.of("Fire", "Flying", "Poison", "Bug", "Ice")
        ));

        ARCHETYPES.put("balance", new ArchetypeInfo(
            "Balance",
            List.of("Incineroar", "Rillaboom", "Garchomp", "Dragapult", "Amoonguss"),
            List.of("Fake Out", "Knock Off", "Earthquake", "Shadow Ball", "Spore"),
            "Equipo balanceado con buenos matchups generales",
            List.of("Depends on composition")
        ));

        ARCHETYPES.put("stall", new ArchetypeInfo(
            "Stall",
            List.of("Blissey", "Toxapex", "Corviknight", "Ferrothorn", "Garganacl"),
            List.of("Recover", "Toxic", "Leech Seed", "Salt Cure", "Haze"),
            "Desgaste con recovery y status - no te deja hacer KO",
            List.of("Taunt", "Setup Sweepers", "Strong Wallbreakers", "Trick")
        ));
    }

    /**
     * Analyze team against all meta archetypes.
     */
    public static List<ArchetypeMatchup> analyzeTeam(TeamOptimizerEngine.OptimizedTeam team) {
        List<ArchetypeMatchup> matchups = new ArrayList<>();

        for (var entry : ARCHETYPES.entrySet()) {
            ArchetypeInfo archetype = entry.getValue();
            ArchetypeMatchup matchup = analyzeAgainstArchetype(team, archetype);
            matchups.add(matchup);
        }

        // Sort by score (worst matchups first - need attention)
        matchups.sort(Comparator.comparingInt(ArchetypeMatchup::score));
        return matchups;
    }

    private static ArchetypeMatchup analyzeAgainstArchetype(TeamOptimizerEngine.OptimizedTeam team, ArchetypeInfo archetype) {
        int score = 0;
        List<String> threats = new ArrayList<>();
        List<String> answers = new ArrayList<>();

        // Check coverage against archetype's key Pokemon
        for (String threatSpecies : archetype.keyPokemon()) {
            boolean hasAnswer = false;
            String bestAnswer = null;

            for (var member : team.members) {
                // Check if we have super effective against this threat
                for (var move : member.moves) {
                    if (move.category() != MoveData.Category.STATUS) {
                        // Simplified: check type effectiveness
                        // In real implementation, would look up threat's types
                        double eff = estimateEffectiveness(move.type(), threatSpecies);
                        if (eff >= 2.0) {
                            hasAnswer = true;
                            bestAnswer = member.pokemon.name() + " (" + move.name() + ")";
                            break;
                        }
                    }
                }
                if (hasAnswer) break;
            }

            if (hasAnswer) {
                score += 10;
                answers.add("✅ " + bestAnswer + " cubre a " + threatSpecies);
            } else {
                score -= 15;
                threats.add("❌ Sin respuesta clara para " + threatSpecies);
            }
        }

        // Check speed control matchup
        boolean hasSpeedControl = team.members.stream().anyMatch(m -> m.hasSpeedControl);
        boolean hasTrickRoom = team.members.stream().anyMatch(m -> m.hasTrickRoom);
        boolean hasTaunt = team.members.stream().anyMatch(m ->
            m.moves.stream().anyMatch(move -> move.name().toLowerCase().contains("taunt")));

        if (archetype.name().contains("Trick Room")) {
            if (hasTaunt) {
                score += 20;
                answers.add("✅ Taunt para parar TR");
            } else if (hasTrickRoom) {
                score += 10;
                answers.add("✅ Tu propio TR para counter");
            } else {
                score -= 20;
                threats.add("❌ Sin forma de parar TR");
            }
        }

        if (archetype.name().contains("Tailwind") || archetype.name().contains("Swift Swim") ||
            archetype.name().contains("Chlorophyll") || archetype.name().contains("Sand Rush")) {
            if (hasTrickRoom) {
                score += 15;
                answers.add("✅ TR para counter velocidad");
            } else if (hasSpeedControl) {
                score += 10;
                answers.add("✅ Tu speed control para competir");
            } else {
                score -= 15;
                threats.add("❌ Sin speed control contra equipo rápido");
            }
        }

        // Check for priority
        boolean hasPriority = team.members.stream().anyMatch(m -> m.hasPriority);
        if (hasPriority && (archetype.name().contains("Tailwind") || archetype.name().contains("Swift"))) {
            score += 10;
            answers.add("✅ Priority para ignorar velocidad");
        }

        // Determine rating
        String rating;
        if (score >= 30) rating = "✅ FAVORABLE";
        else if (score >= 0) rating = "⚖️ NEUTRO";
        else if (score >= -30) rating = "⚠️ DESFAVORABLE";
        else rating = "❌ MUY MALO";

        // Generate gameplan
        String gameplan = generateGameplan(team, archetype, rating);

        return new ArchetypeMatchup(
            archetype.name(),
            rating,
            score,
            threats,
            answers,
            gameplan
        );
    }

    private static double estimateEffectiveness(PokemonType attackType, String defenderSpecies) {
        // Simplified effectiveness estimation
        // In real implementation, would look up species types from database
        return switch (defenderSpecies.toLowerCase()) {
            case "kingdra", "ludicolo", "pelipper" -> attackType == PokemonType.ELECTRIC || attackType == PokemonType.GRASS ? 2.0 : 1.0;
            case "torkoal", "charizard" -> attackType == PokemonType.WATER || attackType == PokemonType.ROCK ? 2.0 : 1.0;
            case "venusaur", "lilligant" -> attackType == PokemonType.FIRE || attackType == PokemonType.ICE ? 2.0 : 1.0;
            case "tyranitar" -> attackType == PokemonType.FIGHTING || attackType == PokemonType.GROUND ? 2.0 : 1.0;
            case "excadrill" -> attackType == PokemonType.FIRE || attackType == PokemonType.FIGHTING ? 2.0 : 1.0;
            case "garchomp" -> attackType == PokemonType.ICE || attackType == PokemonType.FAIRY ? 2.0 : 1.0;
            case "porygon2", "dusclops" -> attackType == PokemonType.FIGHTING || attackType == PokemonType.GHOST ? 2.0 : 1.0;
            case "conkeldurr" -> attackType == PokemonType.PSYCHIC || attackType == PokemonType.FAIRY ? 2.0 : 1.0;
            case "escavalier" -> attackType == PokemonType.FIRE ? 4.0 : 1.0;
            case "rhyperior" -> attackType == PokemonType.WATER || attackType == PokemonType.GRASS ? 4.0 : 1.0;
            case "whimsicott" -> attackType == PokemonType.FIRE || attackType == PokemonType.POISON ? 2.0 : 1.0;
            case "tornadus" -> attackType == PokemonType.ELECTRIC || attackType == PokemonType.ICE ? 2.0 : 1.0;
            case "talonflame" -> attackType == PokemonType.ROCK || attackType == PokemonType.WATER ? 2.0 : 1.0;
            case "salamence" -> attackType == PokemonType.ICE || attackType == PokemonType.FAIRY ? 2.0 : 1.0;
            case "indeedee-f", "indeedee" -> attackType == PokemonType.DARK || attackType == PokemonType.BUG ? 2.0 : 1.0;
            case "armarouge" -> attackType == PokemonType.DARK || attackType == PokemonType.GHOST ? 2.0 : 1.0;
            case "tapu-lele" -> attackType == PokemonType.POISON || attackType == PokemonType.STEEL ? 2.0 : 1.0;
            case "rillaboom" -> attackType == PokemonType.FIRE || attackType == PokemonType.ICE ? 2.0 : 1.0;
            case "tapu-bulu" -> attackType == PokemonType.POISON || attackType == PokemonType.STEEL ? 2.0 : 1.0;
            case "incineroar" -> attackType == PokemonType.WATER || attackType == PokemonType.FIGHTING ? 2.0 : 1.0;
            case "dragapult" -> attackType == PokemonType.ICE || attackType == PokemonType.FAIRY ? 2.0 : 1.0;
            case "amoonguss" -> attackType == PokemonType.FIRE || attackType == PokemonType.PSYCHIC ? 2.0 : 1.0;
            case "blissey" -> attackType == PokemonType.FIGHTING ? 2.0 : 1.0;
            case "toxapex" -> attackType == PokemonType.ELECTRIC || attackType == PokemonType.PSYCHIC ? 2.0 : 1.0;
            case "corviknight" -> attackType == PokemonType.ELECTRIC || attackType == PokemonType.FIRE ? 2.0 : 1.0;
            case "ferrothorn" -> attackType == PokemonType.FIRE ? 4.0 : 1.0;
            case "garganacl" -> attackType == PokemonType.FIGHTING || attackType == PokemonType.GROUND ? 2.0 : 1.0;
            default -> 1.0;
        };
    }

    private static String generateGameplan(TeamOptimizerEngine.OptimizedTeam team, ArchetypeInfo archetype, String rating) {
        StringBuilder sb = new StringBuilder();

        if (rating.contains("MUY MALO")) {
            sb.append("🚨 MATCHUP CRÍTICO: ");
            sb.append("Necesitas cambiar tu equipo o estrategia. ");
            sb.append("Considera añadir counters específicos para ").append(archetype.name()).append(".");
        } else if (rating.contains("DESFAVORABLE")) {
            sb.append("⚠️ MATCHUP DIFÍCIL: ");
            sb.append("Juega conservador. ");
            sb.append("Busca el momento para tu win condition sin arriesgar.");
        } else if (rating.contains("NEUTRO")) {
            sb.append("⚖️ MATCHUP PAREJO: ");
            sb.append("Depende de la ejecución. ");
            sb.append("Sigue tu gameplan estándar y adapta según el campo.");
        } else {
            sb.append("✅ MATCHUP FAVORABLE: ");
            sb.append("Presiona tu ventaja. ");
            sb.append("Fuerza intercambios que te beneficien.");
        }

        return sb.toString();
    }

    /**
     * Get worst matchups (need immediate attention).
     */
    public static List<ArchetypeMatchup> getWorstMatchups(TeamOptimizerEngine.OptimizedTeam team, int count) {
        return analyzeTeam(team).stream()
            .filter(m -> m.score() < 0)
            .limit(count)
            .collect(Collectors.toList());
    }

    /**
     * Get best matchups (can be aggressive).
     */
    public static List<ArchetypeMatchup> getBestMatchups(TeamOptimizerEngine.OptimizedTeam team, int count) {
        return analyzeTeam(team).stream()
            .filter(m -> m.score() >= 0)
            .sorted(Comparator.comparingInt(ArchetypeMatchup::score).reversed())
            .limit(count)
            .collect(Collectors.toList());
    }
}
