package com.jackkai.battleadvisor;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Intelligent breeding advisor that recommends:
 * - Ideal IVs (0 Spe for TR, 0 Atk for special attackers)
 * - Best natures for the role
 * - Egg moves and inheritance paths
 * - Alternative moves when ideal ones unavailable
 * - EV spreads optimized for the role
 */
public final class BreedingAdvisor {
    private BreedingAdvisor() {}

    public record BreedingRecommendation(
        String species,
        String targetSet,           // e.g. "TR Sweeper", "VGC Support"
        String idealNature,
        List<String> alternativeNatures,
        Map<String, Integer> idealIvs,
        String ivNotes,             // Why these IVs
        Map<String, Integer> recommendedEvs,
        String evNotes,
        String idealAbility,
        String abilityNotes,
        String idealItem,
        List<String> idealMoves,
        List<String> eggMovesNeeded,
        Map<String, List<String>> eggMoveFathers,  // move -> possible fathers
        Map<String, List<String>> moveAlternatives, // move -> alternatives
        List<String> warnings,       // Things to watch out for
        String strategy              // How to use this Pokemon
    ) {}

    /**
     * Generate a breeding recommendation for a species.
     */
    public static BreedingRecommendation recommend(String speciesId, String format, String archetype) {
        speciesId = speciesId.toLowerCase();

        // Try VGC sets first if format is doubles
        if ("doubles".equalsIgnoreCase(format) || "vgc".equalsIgnoreCase(format)) {
            var vgcSets = VGCSetDatabase.getSets(speciesId);
            if (!vgcSets.isEmpty()) {
                VGCSetDatabase.VGCSet set = archetype != null ?
                    vgcSets.stream().filter(s -> s.archetype().equals(archetype)).findFirst().orElse(vgcSets.get(0)) :
                    vgcSets.get(0);
                return fromVGCSet(speciesId, set);
            }
        }

        // Try singles sets
        var singlesSets = CompetitiveSetDatabase.getSets(speciesId);
        if (!singlesSets.isEmpty()) {
            CompetitiveSetDatabase.IdealSet set = archetype != null ?
                singlesSets.stream().filter(s -> s.archetype().equals(archetype)).findFirst().orElse(singlesSets.get(0)) :
                singlesSets.get(0);
            return fromSinglesSet(speciesId, set);
        }

        // Fallback: generate generic recommendation based on species stats
        return genericRecommendation(speciesId, format, archetype);
    }

    private static BreedingRecommendation fromVGCSet(String speciesId, VGCSetDatabase.VGCSet set) {
        List<String> warnings = new ArrayList<>();
        Map<String, List<String>> eggFathers = new HashMap<>();
        Map<String, List<String>> alternatives = new HashMap<>();

        // Check for egg moves
        var breedingInfo = EggMoveDatabase.getInfo(speciesId);
        List<String> eggMovesNeeded = new ArrayList<>();

        if (breedingInfo != null) {
            for (String move : set.moves()) {
                if (EggMoveDatabase.isEggMove(speciesId, move)) {
                    eggMovesNeeded.add(move);
                    eggFathers.put(move, EggMoveDatabase.getFathersForMove(speciesId, move));
                }
            }
        }

        // Generate alternatives for each move
        for (String move : set.moves()) {
            List<String> alts = EggMoveDatabase.getAlternatives(speciesId, move);
            if (!alts.isEmpty()) {
                alternatives.put(move, alts);
            }
        }

        // Warnings
        if (set.ivs().getOrDefault("spe", 31) == 0) {
            warnings.add("⚠️ Necesitas 0 Spe IV - usa un padre con 0 Spe o Destiny Knot con 0 Spe");
        }
        if (set.ivs().getOrDefault("atk", 31) == 0) {
            warnings.add("⚠️ Necesitas 0 Atk IV - minimiza daño de Foul Play y confusión");
        }
        if (set.hasProtect() && !set.moves().contains("Protect")) {
            warnings.add("⚠️ En VGC casi siempre necesitas Protect");
        }
        if (breedingInfo != null && breedingInfo.hiddenAbility() != null &&
            set.ability().equalsIgnoreCase(breedingInfo.hiddenAbility())) {
            warnings.add("⚠️ " + set.ability() + " es habilidad OCULTA - necesitas Ability Patch o criar con HA");
        }

        // IV notes
        StringBuilder ivNotes = new StringBuilder();
        if (set.ivs().getOrDefault("spe", 31) == 0) {
            ivNotes.append("0 Spe para Trick Room. ");
        }
        if (set.ivs().getOrDefault("atk", 31) == 0) {
            ivNotes.append("0 Atk para reducir daño de Foul Play/confusión. ");
        }
        if (ivNotes.isEmpty()) {
            ivNotes.append("IVs perfectos (31) en todo.");
        }

        // EV notes
        String evNotes = buildEvNotes(set.evs(), set.role());

        return new BreedingRecommendation(
            speciesId,
            set.setName(),
            set.nature(),
            getAlternativeNatures(set.nature(), set.role()),
            set.ivs(),
            ivNotes.toString(),
            set.evs(),
            evNotes,
            set.ability(),
            getAbilityNotes(set.ability()),
            set.item(),
            set.moves(),
            eggMovesNeeded,
            eggFathers,
            alternatives,
            warnings,
            set.notes()
        );
    }

    private static BreedingRecommendation fromSinglesSet(String speciesId, CompetitiveSetDatabase.IdealSet set) {
        List<String> warnings = new ArrayList<>();
        Map<String, List<String>> eggFathers = new HashMap<>();
        Map<String, List<String>> alternatives = new HashMap<>();

        var breedingInfo = EggMoveDatabase.getInfo(speciesId);
        List<String> eggMovesNeeded = new ArrayList<>();

        if (breedingInfo != null) {
            for (String move : set.moves()) {
                if (EggMoveDatabase.isEggMove(speciesId, move)) {
                    eggMovesNeeded.add(move);
                    eggFathers.put(move, EggMoveDatabase.getFathersForMove(speciesId, move));
                }
            }
        }

        for (String move : set.moves()) {
            List<String> alts = EggMoveDatabase.getAlternatives(speciesId, move);
            if (!alts.isEmpty()) {
                alternatives.put(move, alts);
            }
        }

        if (set.ivs().getOrDefault("spe", 31) == 0) {
            warnings.add("⚠️ Necesitas 0 Spe IV para Trick Room");
        }
        if (set.ivs().getOrDefault("atk", 31) == 0) {
            warnings.add("⚠️ Necesitas 0 Atk IV para minimizar Foul Play");
        }

        StringBuilder ivNotes = new StringBuilder();
        if (set.ivs().getOrDefault("spe", 31) == 0) {
            ivNotes.append("0 Spe para Trick Room. ");
        }
        if (set.ivs().getOrDefault("atk", 31) == 0) {
            ivNotes.append("0 Atk para reducir Foul Play/confusión. ");
        }
        if (ivNotes.isEmpty()) {
            ivNotes.append("IVs perfectos (31) en todo.");
        }

        return new BreedingRecommendation(
            speciesId,
            set.setName(),
            set.nature(),
            getAlternativeNatures(set.nature(), set.role()),
            set.ivs(),
            ivNotes.toString(),
            set.evs(),
            buildEvNotes(set.evs(), set.role()),
            set.ability(),
            getAbilityNotes(set.ability()),
            set.item(),
            set.moves(),
            eggMovesNeeded,
            eggFathers,
            alternatives,
            warnings,
            set.notes()
        );
    }

    private static BreedingRecommendation genericRecommendation(String speciesId, String format, String archetype) {
        // Generic recommendation when no set data exists
        boolean isTrickRoom = "trick_room".equals(archetype);
        boolean isDoubles = "doubles".equalsIgnoreCase(format) || "vgc".equalsIgnoreCase(format);

        Map<String, Integer> ivs = new LinkedHashMap<>();
        ivs.put("hp", 31);
        ivs.put("atk", 31);
        ivs.put("def", 31);
        ivs.put("spa", 31);
        ivs.put("spd", 31);
        ivs.put("spe", isTrickRoom ? 0 : 31);

        Map<String, Integer> evs = new LinkedHashMap<>();
        evs.put("hp", 252);
        evs.put("atk", 252);
        evs.put("spe", 4);

        List<String> warnings = new ArrayList<>();
        warnings.add("⚠️ No hay set específico para " + speciesId + " - usando recomendación genérica");
        if (isTrickRoom) {
            warnings.add("💡 Para Trick Room: 0 Spe IV + naturaleza que baje velocidad");
        }
        if (isDoubles) {
            warnings.add("💡 En VGC considera añadir Protect al set");
        }

        return new BreedingRecommendation(
            speciesId,
            isTrickRoom ? "TR Genérico" : "Genérico",
            isTrickRoom ? "Brave" : "Adamant",
            isTrickRoom ? List.of("Quiet", "Relaxed", "Sassy") : List.of("Jolly", "Modest", "Timid"),
            ivs,
            isTrickRoom ? "0 Spe para Trick Room. Resto 31." : "IVs perfectos.",
            evs,
            "Spread genérico. Ajusta según el rol.",
            "Desconocida",
            "Verifica la mejor habilidad para tu formato",
            "Leftovers",
            List.of(),
            List.of(),
            Map.of(),
            Map.of(),
            warnings,
            "Sin datos específicos. Consulta Smogon para sets actualizados."
        );
    }

    private static List<String> getAlternativeNatures(String primary, String role) {
        // Return alternative natures that work for the same role
        return switch (primary.toLowerCase()) {
            case "jolly" -> List.of("Adamant", "Hasty", "Naive");
            case "adamant" -> List.of("Jolly", "Brave", "Naughty");
            case "timid" -> List.of("Modest", "Hasty", "Naive");
            case "modest" -> List.of("Timid", "Quiet", "Mild");
            case "brave" -> List.of("Adamant", "Relaxed", "Naughty");
            case "quiet" -> List.of("Modest", "Sassy", "Mild");
            case "bold" -> List.of("Impish", "Calm", "Relaxed");
            case "impish" -> List.of("Bold", "Careful", "Relaxed");
            case "calm" -> List.of("Bold", "Careful", "Sassy");
            case "careful" -> List.of("Impish", "Calm", "Sassy");
            case "relaxed" -> List.of("Bold", "Impish", "Brave");
            case "sassy" -> List.of("Calm", "Careful", "Quiet");
            default -> List.of("Jolly", "Timid", "Adamant", "Modest");
        };
    }

    private static String getAbilityNotes(String ability) {
        return switch (ability.toLowerCase().replace(' ', '_')) {
            case "intimidate" -> "Reduce Atk de ambos rivales al entrar. Esencial en VGC.";
            case "prankster" -> "+1 priority a movimientos de estado. Tailwind/Trick Room primero.";
            case "regenerator" -> "Cura 1/3 HP al cambiar. Sustain increíble.";
            case "grassy_surge" -> "Activa Grassy Terrain. Boost Grass + cura gradual.";
            case "psychic_surge" -> "Activa Psychic Terrain. Bloquea priority rival.";
            case "drought" -> "Activa sol. Boost Fire + activa Chlorophyll/Solar Beam.";
            case "drizzle" -> "Activa lluvia. Boost Water + activa Swift Swim.";
            case "sand_stream" -> "Activa arena. Boost SpD Rock + activa Sand Rush.";
            case "snow_warning" -> "Activa nieve. Boost Def Ice + activa Slush Rush.";
            case "multiscale" -> "Reduce daño 50% con HP completo. Necesita HP alto.";
            case "magic_guard" -> "Inmune a daño indirecto (LO, hazards, clima, status).";
            case "guts" -> "+50% Atk con status. Combina con Flame/Toxic Orb.";
            case "swift_swim" -> "x2 velocidad bajo lluvia.";
            case "chlorophyll" -> "x2 velocidad bajo sol.";
            case "sand_rush" -> "x2 velocidad bajo arena.";
            case "slush_rush" -> "x2 velocidad bajo nieve.";
            case "protosynthesis" -> "Boost stat más alto bajo sol o Booster Energy.";
            case "quark_drive" -> "Boost stat más alto en Electric Terrain o Booster Energy.";
            case "supreme_overlord" -> "+10% Atk/SpA por cada aliado caído.";
            case "unseen_fist" -> "Movimientos de contacto ignoran Protect.";
            case "friend_guard" -> "Reduce daño al aliado 25%.";
            case "storm_drain" -> "Redirige movimientos Agua y boost SpA.";
            case "lightning_rod" -> "Redirige movimientos Eléctrico y boost SpA.";
            case "defiant" -> "+2 Atk cuando le bajan un stat. Anti-Intimidate.";
            case "competitive" -> "+2 SpA cuando le bajan un stat. Anti-Intimidate.";
            case "clear_body" -> "Inmune a stat drops. Anti-Intimidate.";
            case "inner_focus" -> "Inmune a flinch. Anti-Fake Out.";
            case "rough_skin" -> "Daño al contacto. Castiga físicos.";
            case "flame_body" -> "30% quemar al contacto. Castiga físicos.";
            case "pressure" -> "Drena PP extra. Para stall.";
            case "levitate" -> "Inmune a Ground. Quita debilidad.";
            case "magic_bounce" -> "Refleja movimientos de estado. Anti-hazards.";
            case "mold_breaker" -> "Ignora habilidades defensivas (Levitate, etc).";
            case "infiltrator" -> "Ignora Substitute y Screens.";
            case "download" -> "+1 Atk o SpA según defensa rival.";
            default -> "Verifica si esta habilidad es óptima para tu formato.";
        };
    }

    private static String buildEvNotes(Map<String, Integer> evs, String role) {
        StringBuilder sb = new StringBuilder();
        int total = evs.values().stream().mapToInt(Integer::intValue).sum();

        if (evs.getOrDefault("hp", 0) >= 200) {
            sb.append("Alto HP para bulk. ");
        }
        if (evs.getOrDefault("atk", 0) >= 200) {
            sb.append("Max Atk para daño físico. ");
        }
        if (evs.getOrDefault("spa", 0) >= 200) {
            sb.append("Max SpA para daño especial. ");
        }
        if (evs.getOrDefault("spe", 0) >= 200) {
            sb.append("Max Spe para outspeed. ");
        }
        if (evs.getOrDefault("spe", 0) == 0 && role.contains("TR")) {
            sb.append("Sin EVs en Spe para TR. ");
        }
        if (evs.getOrDefault("def", 0) >= 100 || evs.getOrDefault("spd", 0) >= 100) {
            sb.append("Inversión defensiva para tanquear. ");
        }

        if (sb.isEmpty()) {
            sb.append("Spread personalizado. Total: ").append(total).append("/510.");
        }

        return sb.toString();
    }

    /**
     * Get all available archetypes for a species.
     */
    public static List<String> getAvailableArchetypes(String speciesId) {
        Set<String> archetypes = new HashSet<>();

        for (var set : VGCSetDatabase.getSets(speciesId)) {
            archetypes.add(set.archetype());
        }
        for (var set : CompetitiveSetDatabase.getSets(speciesId)) {
            archetypes.add(set.archetype());
        }

        return archetypes.isEmpty() ? List.of("standard") : new ArrayList<>(archetypes);
    }

    /**
     * Check if a species has breeding data.
     */
    public static boolean hasBreedingData(String speciesId) {
        return VGCSetDatabase.hasSets(speciesId) ||
               CompetitiveSetDatabase.hasSets(speciesId) ||
               EggMoveDatabase.getInfo(speciesId) != null;
    }
}
