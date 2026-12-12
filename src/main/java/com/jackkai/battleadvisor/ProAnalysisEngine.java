package com.jackkai.battleadvisor;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Professional-level analysis engine.
 * Provides speed tiers, damage calculations, matchup analysis, and gameplan.
 * This is what separates novice from pro players.
 */
public final class ProAnalysisEngine {
    private ProAnalysisEngine() {}

    // ===== SPEED TIERS =====
    public record SpeedTier(int speed, String description, List<String> pokemonAtTier) {}

    private static final List<SpeedTier> SPEED_TIERS = List.of(
        new SpeedTier(200, "+2 Swift Swim/Chlorophyll", List.of("Kingdra", "Ludicolo", "Venusaur")),
        new SpeedTier(150, "Scarf base 100", List.of("Garchomp", "Salamence", "Hydreigon")),
        new SpeedTier(135, "Base 130+ (Jolly/Timid)", List.of("Dragapult", "Weavile", "Meowscarada")),
        new SpeedTier(120, "Base 110-120", List.of("Garchomp", "Kartana", "Pheromosa")),
        new SpeedTier(110, "Base 100-109", List.of("Charizard", "Salamence", "Volcarona")),
        new SpeedTier(100, "Base 90-99", List.of("Lucario", "Gengar", "Infernape")),
        new SpeedTier(90, "Base 80-89", List.of("Dragonite", "Mamoswine", "Gyarados")),
        new SpeedTier(80, "Base 70-79", List.of("Heatran", "Mamoswine", "Bisharp")),
        new SpeedTier(70, "Base 60-69", List.of("Tyranitar", "Breloom", "Scizor")),
        new SpeedTier(60, "Base 50-59", List.of("Incineroar", "Rillaboom", "Swampert")),
        new SpeedTier(50, "Base 40-49", List.of("Amoonguss", "Dusclops", "Slowbro")),
        new SpeedTier(40, "Base 30-39 (TR)", List.of("Torkoal", "Ferrothorn", "Conkeldurr")),
        new SpeedTier(30, "Base 20-29 (TR)", List.of("Dusknoir", "Cofagrigus")),
        new SpeedTier(20, "Minimum speed (0 IV, -Spe)", List.of("Shuckle", "Munchlax"))
    );

    /**
     * Analyze speed matchup against common threats.
     */
    public static List<String> analyzeSpeedMatchups(PokemonView pokemon) {
        List<String> analysis = new ArrayList<>();
        int speed = pokemon.speed();

        analysis.add("⚡ SPEED TIER: " + getSpeedTierDescription(speed));
        analysis.add("");

        // What you outspeed
        List<String> outspeed = new ArrayList<>();
        List<String> outspedBy = new ArrayList<>();

        for (SpeedTier tier : SPEED_TIERS) {
            if (speed > tier.speed()) {
                outspeed.addAll(tier.pokemonAtTier());
            } else if (speed < tier.speed()) {
                outspedBy.addAll(tier.pokemonAtTier());
            }
        }

        if (!outspeed.isEmpty()) {
            analysis.add("✅ OUTSPEED: " + String.join(", ", outspeed.stream().limit(5).collect(Collectors.toList())));
            if (outspeed.size() > 5) analysis.add("   y " + (outspeed.size() - 5) + " más...");
        }

        if (!outspedBy.isEmpty()) {
            analysis.add("❌ TE OUTSPEEDEAN: " + String.join(", ", outspedBy.stream().limit(3).collect(Collectors.toList())));
            if (outspedBy.size() > 3) analysis.add("   y " + (outspedBy.size() - 3) + " más...");
        }

        // Speed control recommendations
        analysis.add("");
        if (speed < 60) {
            analysis.add("💡 RECOMENDACIÓN: Trick Room te beneficia (eres lento)");
        } else if (speed < 90) {
            analysis.add("💡 RECOMENDACIÓN: Tailwind o Scarf para speed control");
        } else {
            analysis.add("💡 RECOMENDACIÓN: Velocidad natural suficiente");
        }

        return analysis;
    }

    private static String getSpeedTierDescription(int speed) {
        for (SpeedTier tier : SPEED_TIERS) {
            if (speed >= tier.speed()) {
                return speed + " (" + tier.description() + ")";
            }
        }
        return speed + " (Muy lento - TR ideal)";
    }

    // ===== DAMAGE CALCULATIONS =====
    public record DamageCalc(String move, String target, String result, String detail) {}

    /**
     * Calculate damage against common defensive benchmarks.
     */
    public static List<DamageCalc> calculateDamageBenchmarks(PokemonView attacker, MoveData move) {
        List<DamageCalc> calcs = new ArrayList<>();

        // Common defensive benchmarks
        record Benchmark(String name, int hp, int def, int spd, List<PokemonType> types) {}
        List<Benchmark> benchmarks = List.of(
            new Benchmark("Blissey", 650, 50, 135, List.of(PokemonType.NORMAL)),
            new Benchmark("Corviknight", 350, 140, 85, List.of(PokemonType.FLYING, PokemonType.STEEL)),
            new Benchmark("Toxapex", 300, 152, 142, List.of(PokemonType.POISON, PokemonType.WATER)),
            new Benchmark("Garchomp", 357, 95, 85, List.of(PokemonType.DRAGON, PokemonType.GROUND)),
            new Benchmark("Incineroar", 365, 90, 90, List.of(PokemonType.FIRE, PokemonType.DARK)),
            new Benchmark("Amoonguss", 380, 70, 80, List.of(PokemonType.GRASS, PokemonType.POISON))
        );

        for (Benchmark target : benchmarks) {
            double effectiveness = PokemonType.effectivenessAgainst(move.type(), target.types());
            boolean isPhysical = move.category() == MoveData.Category.PHYSICAL;

            int attackStat = isPhysical ? attacker.attack() : attacker.specialAttack();
            int defenseStat = isPhysical ? target.def() : target.spd();

            // Simplified damage formula
            double baseDamage = ((2.0 * attacker.level() / 5 + 2) * move.power() * attackStat / defenseStat) / 50 + 2;
            double stab = attacker.types().contains(move.type()) ? 1.5 : 1.0;
            double damage = baseDamage * stab * effectiveness;

            double percent = (damage / target.hp()) * 100;
            String result;
            if (percent >= 100) result = "OHKO";
            else if (percent >= 50) result = "2HKO";
            else if (percent >= 33) result = "3HKO";
            else if (percent >= 25) result = "4HKO";
            else result = "5HKO+";

            String detail = String.format("%.0f-%.0f%%", percent * 0.85, percent);
            if (effectiveness >= 2.0) detail += " SE";
            else if (effectiveness <= 0.5) detail += " NVE";
            else if (effectiveness == 0) detail += " INMUNE";

            calcs.add(new DamageCalc(move.displayNameEs(), target.name(), result, detail));
        }

        return calcs;
    }

    // ===== MATCHUP ANALYSIS =====
    public record MatchupInfo(String threat, String rating, String reason, String counter) {}

    /**
     * Analyze matchups against common meta threats.
     */
    public static List<MatchupInfo> analyzeMatchups(PokemonView pokemon) {
        List<MatchupInfo> matchups = new ArrayList<>();

        // Common meta threats
        record Threat(String name, List<PokemonType> types, String commonMoves, String role) {}
        List<Threat> threats = List.of(
            new Threat("Incineroar", List.of(PokemonType.FIRE, PokemonType.DARK),
                "Fake Out, Knock Off, Flare Blitz", "Support"),
            new Threat("Rillaboom", List.of(PokemonType.GRASS),
                "Grassy Glide, Knock Off, Wood Hammer", "Attacker"),
            new Threat("Garchomp", List.of(PokemonType.DRAGON, PokemonType.GROUND),
                "Earthquake, Dragon Claw, Rock Slide", "Attacker"),
            new Threat("Dragapult", List.of(PokemonType.DRAGON, PokemonType.GHOST),
                "Draco Meteor, Shadow Ball, Dragon Darts", "Attacker"),
            new Threat("Amoonguss", List.of(PokemonType.GRASS, PokemonType.POISON),
                "Spore, Rage Powder, Giga Drain", "Support"),
            new Threat("Whimsicott", List.of(PokemonType.GRASS, PokemonType.FAIRY),
                "Tailwind, Moonblast, Encore", "Speed Control"),
            new Threat("Flutter Mane", List.of(PokemonType.GHOST, PokemonType.FAIRY),
                "Moonblast, Shadow Ball, Mystical Fire", "Attacker"),
            new Threat("Iron Hands", List.of(PokemonType.FIGHTING, PokemonType.ELECTRIC),
                "Drain Punch, Thunder Punch, Ice Punch", "Attacker")
        );

        for (Threat threat : threats) {
            // Calculate defensive matchup
            double bestEffAgainst = 0;
            for (PokemonType type : pokemon.types()) {
                // How much do we resist their STAB?
            }

            // Calculate offensive matchup
            double ourBestEff = 0;
            for (MoveData move : pokemon.moves()) {
                if (move.isDamaging()) {
                    double eff = PokemonType.effectivenessAgainst(move.type(), threat.types());
                    ourBestEff = Math.max(ourBestEff, eff);
                }
            }

            String rating;
            String reason;
            String counter;

            if (ourBestEff >= 2.0) {
                rating = "✅ FAVORABLE";
                reason = "Tienes SE contra " + threat.name();
                counter = "Ataca con tu movimiento SE";
            } else if (ourBestEff >= 1.0) {
                rating = "⚖️ NEUTRO";
                reason = "Daño neutro contra " + threat.name();
                counter = "Depende de stats y velocidad";
            } else if (ourBestEff > 0) {
                rating = "⚠️ DESFAVORABLE";
                reason = "Poco daño contra " + threat.name();
                counter = "Considera cambiar o usar otro movimiento";
            } else {
                rating = "❌ MUY MALO";
                reason = "No puedes dañar a " + threat.name();
                counter = "CAMBIA inmediatamente";
            }

            matchups.add(new MatchupInfo(threat.name(), rating, reason, counter));
        }

        return matchups;
    }

    // ===== GAMEPLAN ANALYSIS =====
    public record GameplanStep(int turn, String action, String reason, String alternative) {}

    /**
     * Generate a gameplan for using this team.
     */
    public static List<GameplanStep> generateGameplan(TeamOptimizerEngine.OptimizedTeam team) {
        List<GameplanStep> gameplan = new ArrayList<>();

        // Analyze team composition
        boolean hasTrickRoom = team.members.stream().anyMatch(m -> m.hasTrickRoom);
        boolean hasTailwind = team.members.stream().anyMatch(m -> m.hasSpeedControl);
        boolean hasFakeOut = team.members.stream().anyMatch(m -> m.hasFakeOut);
        boolean hasSetup = team.members.stream().anyMatch(m ->
            m.moves.stream().anyMatch(move ->
                move.name().toLowerCase().contains("dance") ||
                move.name().toLowerCase().contains("nasty") ||
                move.name().toLowerCase().contains("bulk")));

        var lead = team.members.get(0);
        var sweeper = team.members.stream()
            .filter(m -> m.role == TeamOptimizerEngine.Role.CLEANER ||
                        m.role == TeamOptimizerEngine.Role.WALLBREAKER)
            .findFirst()
            .orElse(lead);

        // Turn 1: Lead
        if (hasFakeOut) {
            gameplan.add(new GameplanStep(1,
                "Lead con " + lead.pokemon.name() + " + Fake Out",
                "Fake Out da turno gratis para setup o posicionamiento",
                "Si no funciona, cambia a " + sweeper.pokemon.name()));
        } else if (hasTrickRoom) {
            gameplan.add(new GameplanStep(1,
                "Lead con " + lead.pokemon.name() + " → Trick Room",
                "TR invierte velocidades, tu equipo lento ahora es rápido",
                "Si te hacen Taunt, cambia a atacante"));
        } else if (hasTailwind) {
            gameplan.add(new GameplanStep(1,
                "Lead con " + lead.pokemon.name() + " → Tailwind",
                "Tailwind duplica velocidad del equipo por 4 turnos",
                "Si no necesitas velocidad, ataca directo"));
        } else {
            gameplan.add(new GameplanStep(1,
                "Lead con " + lead.pokemon.name() + " → Atacar/Posicionar",
                "Presiona desde el inicio con tu mejor matchup",
                "Evalúa el campo antes de comprometerte"));
        }

        // Turn 2-3: Mid game
        if (hasSetup) {
            gameplan.add(new GameplanStep(2,
                "Setup con " + sweeper.pokemon.name(),
                "Usa Swords Dance/Nasty Plot/Quiver Dance cuando sea seguro",
                "Si no es seguro, sigue atacando"));
        } else {
            gameplan.add(new GameplanStep(2,
                "Presiona con " + sweeper.pokemon.name(),
                "Mantén presión con ataques SE y buenos matchups",
                "Cambia si el matchup es malo"));
        }

        // Turn 4+: Late game
        gameplan.add(new GameplanStep(4,
            "Late game: Limpia con " + sweeper.pokemon.name(),
            "Con el equipo rival debilitado, tu sweeper limpia",
            "Si falla, usa tu win condition secundaria"));

        return gameplan;
    }

    // ===== COUNTERS AND CHECKS =====
    public record CounterInfo(String threat, List<String> counters, List<String> checks, String notes) {}

    /**
     * Find counters and checks for common threats.
     */
    public static List<CounterInfo> findCounters(List<PokemonView> availablePokemon) {
        List<CounterInfo> counters = new ArrayList<>();

        // Common threats to counter
        String[] threats = {"Incineroar", "Rillaboom", "Garchomp", "Dragapult", "Flutter Mane"};

        for (String threat : threats) {
            List<String> hardCounters = new ArrayList<>();
            List<String> softChecks = new ArrayList<>();

            for (PokemonView p : availablePokemon) {
                // Check if this Pokemon counters the threat
                double bestEff = 0;
                for (MoveData move : p.moves()) {
                    if (move.isDamaging()) {
                        // Simplified: check if we have SE against threat's types
                        // In real implementation, would look up threat's types
                        bestEff = Math.max(bestEff, 1.0); // Placeholder
                    }
                }

                if (bestEff >= 2.0 && p.speed() > 80) {
                    hardCounters.add(p.name());
                } else if (bestEff >= 1.0) {
                    softChecks.add(p.name());
                }
            }

            String notes = hardCounters.isEmpty() ?
                "⚠️ Sin counter directo - usa " + (softChecks.isEmpty() ? "cualquier SE" : softChecks.get(0)) :
                "✅ " + hardCounters.get(0) + " es tu mejor opción";

            counters.add(new CounterInfo(threat, hardCounters, softChecks, notes));
        }

        return counters;
    }

    // ===== TEAM ARCHETYPE DETECTION =====
    public record ArchetypeAnalysis(String archetype, String description, List<String> strengths, List<String> weaknesses) {}

    /**
     * Detect and analyze team archetype.
     */
    public static ArchetypeAnalysis analyzeArchetype(TeamOptimizerEngine.OptimizedTeam team) {
        long trCount = team.members.stream().filter(m -> m.hasTrickRoom).count();
        long twCount = team.members.stream().filter(m -> m.hasSpeedControl).count();
        long fakeOutCount = team.members.stream().filter(m -> m.hasFakeOut).count();
        long weatherCount = team.members.stream().filter(m ->
            m.ability.toLowerCase().contains("drought") ||
            m.ability.toLowerCase().contains("drizzle") ||
            m.ability.toLowerCase().contains("sand_stream") ||
            m.ability.toLowerCase().contains("snow_warning")).count();

        double avgSpeed = team.members.stream()
            .mapToInt(m -> m.pokemon.speed()).average().orElse(80);

        if (trCount >= 1 && avgSpeed < 70) {
            return new ArchetypeAnalysis(
                "TRICK ROOM",
                "Equipo lento que usa Trick Room para invertir velocidades",
                List.of("Sweepers lentos muy fuertes", "TR dura 5 turnos", "Difícil de parar si se setea"),
                List.of("Taunt lo para", "Solo 5 turnos", "Necesitas setter confiable")
            );
        } else if (twCount >= 1 && avgSpeed > 90) {
            return new ArchetypeAnalysis(
                "TAILWIND OFFENSE",
                "Equipo rápido que usa Tailwind para outspeed todo",
                List.of("Presión inmediata", "4 turnos de velocidad x2", "Flexible"),
                List.of("TR lo counter", "Priority lo ignora", "Solo 4 turnos")
            );
        } else if (weatherCount >= 1) {
            return new ArchetypeAnalysis(
                "WEATHER TEAM",
                "Equipo basado en clima (lluvia/sol/arena/nieve)",
                List.of("Boost de daño", "Speed abilities", "Sinergia fuerte"),
                List.of("Depende del setter", "Counter weather", "Predecible")
            );
        } else if (fakeOutCount >= 2) {
            return new ArchetypeAnalysis(
                "FAKE OUT CONTROL",
                "Control de campo con Fake Out y presión constante",
                List.of("Turnos gratis", "Control de momentum", "Frustrante para el rival"),
                List.of("Inner Focus lo ignora", "Protect lo para", "Predecible")
            );
        } else {
            return new ArchetypeAnalysis(
                "BALANCED",
                "Equipo balanceado sin arquetipo específico",
                List.of("Flexible", "Buenos matchups", "Adaptable"),
                List.of("Sin win condition clara", "Puede ser lento", "Falta identidad")
            );
        }
    }
}
