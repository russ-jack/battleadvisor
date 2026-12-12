package com.jackkai.battleadvisor;

import java.util.*;

/**
 * Database of egg moves and breeding information.
 * Includes egg groups, egg moves, and inheritance chains.
 */
public final class EggMoveDatabase {
    private EggMoveDatabase() {}

    public record EggMoveInfo(
        String move,
        String category,     // "physical", "special", "status"
        String type,
        String description,
        List<String> fathers // Pokemon that can pass this move
    ) {}

    public record BreedingInfo(
        String species,
        List<String> eggGroups,
        List<EggMoveInfo> eggMoves,
        String hiddenAbility,
        List<String> recommendedEggMoves,
        String notes
    ) {}

    private static final Map<String, BreedingInfo> DATABASE = new HashMap<>();

    static {
        // ===== GARCHOMP LINE =====
        add("gible", new BreedingInfo(
            "gible",
            List.of("Monster", "Dragon"),
            List.of(
                new EggMoveInfo("Outrage", "physical", "Dragon",
                    "120 BP, 2-3 turnos, confunde al final",
                    List.of("dratini", "dragonair", "dragonite", "axew", "fraxure", "haxorus")),
                new EggMoveInfo("Iron Head", "physical", "Steel",
                    "80 BP, 30% flinch. Cubre Hada",
                    List.of("aron", "lairon", "aggron", "shieldon", "bastiodon")),
                new EggMoveInfo("Double-Edge", "physical", "Normal",
                    "120 BP, 1/3 retroceso",
                    List.of("aron", "lairon", "aggron"))
            ),
            "Rough Skin",
            List.of("Outrage", "Iron Head"),
            "Outrage es mejor que Dragon Claw para daño máximo. Iron Head cubre Hada."
        ));

        // ===== DRAGAPULT LINE =====
        add("dreepy", new BreedingInfo(
            "dreepy",
            List.of("Amorphous", "Dragon"),
            List.of(
                new EggMoveInfo("Dragon Dance", "status", "Dragon",
                    "+1 Atk, +1 Spe. Setup sweeper",
                    List.of("dratini", "dragonair", "dragonite", "gible", "gabite", "garchomp")),
                new EggMoveInfo("Disable", "status", "Normal",
                    "Bloquea el último movimiento del rival",
                    List.of("gastly", "haunter", "gengar")),
                new EggMoveInfo("Curse", "status", "Ghost",
                    "+1 Atk/Def, -1 Spe (no Fantasma) o sacrificio (Fantasma)",
                    List.of("gastly", "haunter", "gengar"))
            ),
            "Cursed Body",
            List.of("Dragon Dance"),
            "Dragon Dance lo convierte en sweeper físico viable."
        ));

        // ===== VOLCARONA LINE =====
        add("larvesta", new BreedingInfo(
            "larvesta",
            List.of("Bug"),
            List.of(
                new EggMoveInfo("Morning Sun", "status", "Normal",
                    "Cura 50% HP (más bajo sol)",
                    List.of("venonat", "venomoth")),
                new EggMoveInfo("Endure", "status", "Normal",
                    "Sobrevive con 1 HP",
                    List.of("heracross", "pinsir")),
                new EggMoveInfo("Harden", "status", "Normal",
                    "+1 Def",
                    List.of("metapod", "kakuna", "cascoon", "silcoon"))
            ),
            "Swarm",
            List.of("Morning Sun"),
            "Morning Sun da sustain. Flame Body es mejor que Swarm."
        ));

        // ===== CONKELDURR LINE =====
        add("timburr", new BreedingInfo(
            "timburr",
            List.of("Human-Like"),
            List.of(
                new EggMoveInfo("Mach Punch", "physical", "Fighting",
                    "40 BP, +1 priority. STAB",
                    List.of("hitmonchan", "hitmonlee", "hitmontop")),
                new EggMoveInfo("Drain Punch", "physical", "Fighting",
                    "75 BP, cura 50% del daño. STAB",
                    List.of("hitmonchan")),
                new EggMoveInfo("Wide Guard", "status", "Rock",
                    "Protege de movimientos multi-target",
                    List.of("hitmonlee", "hitmontop")),
                new EggMoveInfo("Detect", "status", "Fighting",
                    "Protect alternativo (no sube contador)",
                    List.of("hitmonchan", "hitmonlee"))
            ),
            "Iron Fist",
            List.of("Mach Punch", "Drain Punch"),
            "Mach Punch es esencial para priority. Iron Fist boost puños."
        ));

        // ===== EXCADRILL LINE =====
        add("drilbur", new BreedingInfo(
            "drilbur",
            List.of("Field"),
            List.of(
                new EggMoveInfo("Rapid Spin", "physical", "Normal",
                    "50 BP, +1 Spe, quita hazards",
                    List.of("sandshrew", "sandslash", "donphan")),
                new EggMoveInfo("Iron Defense", "status", "Steel",
                    "+2 Def",
                    List.of("sandshrew", "sandslash")),
                new EggMoveInfo("Metal Sound", "status", "Steel",
                    "-2 SpD al rival",
                    List.of("aron", "lairon", "aggron"))
            ),
            "Mold Breaker",
            List.of("Rapid Spin"),
            "Rapid Spin es útil para hazard removal. Mold Breaker para Levitate."
        ));

        // ===== RILLABOOM LINE =====
        add("grookey", new BreedingInfo(
            "grookey",
            List.of("Field", "Grass"),
            List.of(
                new EggMoveInfo("Grassy Glide", "physical", "Grass",
                    "55 BP, +1 priority en Grassy Terrain. STAB",
                    List.of("bulbasaur", "ivysaur", "venusaur")),
                new EggMoveInfo("Leech Seed", "status", "Grass",
                    "Drena 1/8 HP por turno",
                    List.of("bulbasaur", "ivysaur", "venusaur")),
                new EggMoveInfo("Fake Out", "physical", "Normal",
                    "40 BP, +3 priority, flinch. Solo primer turno",
                    List.of("meowth", "persian", "liepard"))
            ),
            "Grassy Surge",
            List.of("Grassy Glide", "Fake Out"),
            "Grassy Glide es su mejor movimiento. Grassy Surge es habilidad oculta."
        ));

        // ===== TOXAPEX LINE =====
        add("mareanie", new BreedingInfo(
            "mareanie",
            List.of("Water 1"),
            List.of(
                new EggMoveInfo("Haze", "status", "Ice",
                    "Resetea todos los boosts del campo",
                    List.of("tentacool", "tentacruel", "seel", "dewgong")),
                new EggMoveInfo("Stockpile", "status", "Normal",
                    "+1 Def/SpD (máx 3)",
                    List.of("tentacool", "tentacruel")),
                new EggMoveInfo("Spit Up", "special", "Normal",
                    "Daño según Stockpile",
                    List.of("tentacool", "tentacruel"))
            ),
            "Regenerator",
            List.of("Haze"),
            "Haze es esencial para parar setup sweepers. Regenerator es clave."
        ));

        // ===== CORVIKNIGHT LINE =====
        add("rookidee", new BreedingInfo(
            "rookidee",
            List.of("Flying"),
            List.of(
                new EggMoveInfo("Roost", "status", "Flying",
                    "Cura 50% HP, pierde tipo Volador ese turno",
                    List.of("pidgey", "pidgeotto", "pidgeot", "fletchling")),
                new EggMoveInfo("Defog", "status", "Flying",
                    "Quita hazards y baja evasión",
                    List.of("pidgey", "pidgeotto", "pidgeot", "fletchling")),
                new EggMoveInfo("Tailwind", "status", "Flying",
                    "Duplica velocidad del equipo por 4 turnos",
                    List.of("pidgey", "pidgeotto", "pidgeot", "fletchling"))
            ),
            "Mirror Armor",
            List.of("Roost", "Defog", "Tailwind"),
            "Roost y Defog son esenciales. Mirror Armor refleja debuffs."
        ));

        // ===== AMOONGUSS LINE =====
        add("foongus", new BreedingInfo(
            "foongus",
            List.of("Grass"),
            List.of(
                new EggMoveInfo("Spore", "status", "Grass",
                    "100% sleep. El mejor status del juego",
                    List.of("shroomish", "breloom", "paras", "parasect")),
                new EggMoveInfo("Rage Powder", "status", "Bug",
                    "Redirect: obliga a atacar a este Pokémon",
                    List.of("paras", "parasect", "volbeat")),
                new EggMoveInfo("Stun Spore", "status", "Grass",
                    "75% parálisis",
                    List.of("bulbasaur", "ivysaur", "venusaur", "shroomish"))
            ),
            "Regenerator",
            List.of("Spore", "Rage Powder"),
            "Spore + Rage Powder = mejor support VGC. Regenerator cura al cambiar."
        ));

        // ===== INCINEROAR LINE =====
        add("litten", new BreedingInfo(
            "litten",
            List.of("Field"),
            List.of(
                new EggMoveInfo("Fake Out", "physical", "Normal",
                    "40 BP, +3 priority, flinch. Solo primer turno",
                    List.of("meowth", "persian", "liepard", "litten", "torracat")),
                new EggMoveInfo("Parting Shot", "status", "Dark",
                    "-1 Atk/SpA al rival y cambia. Utility",
                    List.of("liepard", "pangoro")),
                new EggMoveInfo("Crunch", "physical", "Dark",
                    "80 BP, 20% -1 Def",
                    List.of("growlithe", "arcanine", "houndour", "houndoom"))
            ),
            "Intimidate",
            List.of("Fake Out", "Parting Shot"),
            "Fake Out + Parting Shot + Intimidate = mejor support físico VGC."
        ));

        // ===== KINGDRA LINE =====
        add("horsea", new BreedingInfo(
            "horsea",
            List.of("Water 1", "Dragon"),
            List.of(
                new EggMoveInfo("Dragon Breath", "special", "Dragon",
                    "60 BP, 30% parálisis",
                    List.of("dratini", "dragonair", "dragonite")),
                new EggMoveInfo("Aurora Beam", "special", "Ice",
                    "65 BP, 10% -1 Atk",
                    List.of("seel", "dewgong", "remoraid", "octillery")),
                new EggMoveInfo("Clear Smog", "special", "Poison",
                    "50 BP, resetea boosts del rival",
                    List.of("tentacool", "tentacruel"))
            ),
            "Damp",
            List.of("Dragon Breath"),
            "Swift Swim es mejor que Damp. Dragon Breath para parálisis."
        ));

        // ===== REUNICLUS LINE =====
        add("solosis", new BreedingInfo(
            "solosis",
            List.of("Amorphous"),
            List.of(
                new EggMoveInfo("Trick", "status", "Psychic",
                    "Intercambia items con el rival",
                    List.of("gastly", "haunter", "gengar", "dusclops")),
                new EggMoveInfo("Confuse Ray", "status", "Ghost",
                    "100% confusión",
                    List.of("gastly", "haunter", "gengar")),
                new EggMoveInfo("Imprison", "status", "Psychic",
                    "Bloquea movimientos que tú también tengas",
                    List.of("gastly", "haunter", "gengar"))
            ),
            "Regenerator",
            List.of("Trick"),
            "Magic Guard es mejor que Regenerator para TR. Trick para Choice."
        ));
    }

    private static void add(String species, BreedingInfo info) {
        DATABASE.put(species, info);
    }

    /**
     * Get breeding info for a species.
     */
    public static BreedingInfo getInfo(String speciesId) {
        return DATABASE.get(speciesId.toLowerCase());
    }

    /**
     * Get recommended egg moves for a species.
     */
    public static List<String> getRecommendedEggMoves(String speciesId) {
        BreedingInfo info = getInfo(speciesId);
        return info != null ? info.recommendedEggMoves() : List.of();
    }

    /**
     * Check if a move is an egg move for a species.
     */
    public static boolean isEggMove(String speciesId, String moveName) {
        BreedingInfo info = getInfo(speciesId);
        if (info == null) return false;
        return info.eggMoves().stream()
            .anyMatch(m -> m.move().equalsIgnoreCase(moveName));
    }

    /**
     * Get potential fathers for an egg move.
     */
    public static List<String> getFathersForMove(String speciesId, String moveName) {
        BreedingInfo info = getInfo(speciesId);
        if (info == null) return List.of();
        return info.eggMoves().stream()
            .filter(m -> m.move().equalsIgnoreCase(moveName))
            .findFirst()
            .map(EggMoveInfo::fathers)
            .orElse(List.of());
    }

    /**
     * Get alternative moves if the ideal one is unavailable.
     */
    public static List<String> getAlternatives(String speciesId, String moveName) {
        // Common alternatives for competitive moves
        return switch (moveName.toLowerCase()) {
            case "outrage" -> List.of("Dragon Claw", "Dragon Rush");
            case "draco meteor" -> List.of("Dragon Pulse", "Dragon Breath");
            case "hydro pump" -> List.of("Surf", "Scald", "Liquidation");
            case "flamethrower" -> List.of("Fire Blast", "Heat Wave", "Flame Charge");
            case "thunderbolt" -> List.of("Thunder", "Discharge", "Volt Switch");
            case "ice beam" -> List.of("Blizzard", "Ice Punch", "Icicle Crash");
            case "earthquake" -> List.of("Earth Power", "High Horsepower", "Stomping Tantrum");
            case "close combat" -> List.of("Drain Punch", "Superpower", "Brick Break");
            case "brave bird" -> List.of("Drill Peck", "Aerial Ace", "Acrobatics");
            case "stone edge" -> List.of("Rock Slide", "Rock Tomb", "Power Gem");
            case "iron head" -> List.of("Flash Cannon", "Steel Wing", "Metal Claw");
            case "knock off" -> List.of("Crunch", "Dark Pulse", "Night Slash");
            case "u-turn" -> List.of("Volt Switch", "Flip Turn", "Parting Shot");
            case "spore" -> List.of("Sleep Powder", "Hypnosis", "Yawn");
            case "recover" -> List.of("Roost", "Soft-Boiled", "Moonlight", "Morning Sun");
            case "defog" -> List.of("Rapid Spin", "Court Change");
            case "stealth rock" -> List.of("Spikes", "Toxic Spikes", "Sticky Web");
            case "will-o-wisp" -> List.of("Toxic", "Thunder Wave", "Glare");
            default -> List.of();
        };
    }

    /**
     * Get all species with breeding info.
     */
    public static Set<String> getAllSpecies() {
        return DATABASE.keySet();
    }
}
