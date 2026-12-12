package com.jackkai.battleadvisor;

import java.util.*;

/**
 * Database of competitive sets with ideal IVs, EVs, natures, and moves.
 * Includes Trick Room sets, speed control, and specialized builds.
 */
public final class CompetitiveSetDatabase {
    private CompetitiveSetDatabase() {}

    public record IdealSet(
        String species,
        String setName,
        String nature,
        String ability,
        String item,
        Map<String, Integer> ivs,      // Ideal IVs (may include 0s)
        Map<String, Integer> evs,      // EV spread
        List<String> moves,
        String role,
        String archetype,              // "trick_room", "swift_swim", "standard", etc.
        String notes                   // Strategy notes
    ) {}

    // Stat keys
    private static Map<String, Integer> ivs(int hp, int atk, int def, int spa, int spd, int spe) {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("hp", hp); map.put("atk", atk); map.put("def", def);
        map.put("spa", spa); map.put("spd", spd); map.put("spe", spe);
        return map;
    }

    private static Map<String, Integer> evs(int hp, int atk, int def, int spa, int spd, int spe) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (hp > 0) map.put("hp", hp);
        if (atk > 0) map.put("atk", atk);
        if (def > 0) map.put("def", def);
        if (spa > 0) map.put("spa", spa);
        if (spd > 0) map.put("spd", spd);
        if (spe > 0) map.put("spe", spe);
        return map;
    }

    // Perfect IVs except specified
    private static Map<String, Integer> perfectIvs() {
        return ivs(31, 31, 31, 31, 31, 31);
    }

    // 0 Attack for special attackers (minimize Foul Play/confusion damage)
    private static Map<String, Integer> specialAttackerIvs() {
        return ivs(31, 0, 31, 31, 31, 31);
    }

    // 0 Speed for Trick Room
    private static Map<String, Integer> trickRoomIvs(boolean physical) {
        return physical ? ivs(31, 31, 31, 31, 31, 0) : ivs(31, 0, 31, 31, 31, 0);
    }

    // 0 Atk + 0 Spe for special Trick Room
    private static Map<String, Integer> trickRoomSpecialIvs() {
        return ivs(31, 0, 31, 31, 31, 0);
    }

    private static final Map<String, List<IdealSet>> DATABASE = new HashMap<>();

    static {
        // ===== TRICK ROOM SETTERS =====
        addSet("porygon2", new IdealSet(
            "porygon2", "Trick Room Support",
            "Relaxed", // +Def, -Spe
            "Download",
            "Eviolite",
            trickRoomSpecialIvs(),
            evs(252, 0, 252, 0, 4, 0),
            List.of("Trick Room", "Recover", "Ice Beam", "Thunderbolt"),
            "Support",
            "trick_room",
            "0 Spe IV para máxima lentitud bajo TR. Eviolite lo hace muy bulky."
        ));

        addSet("dusclops", new IdealSet(
            "dusclops", "Trick Room Wall",
            "Relaxed",
            "Pressure",
            "Eviolite",
            trickRoomSpecialIvs(),
            evs(252, 0, 252, 0, 4, 0),
            List.of("Trick Room", "Will-O-Wisp", "Night Shade", "Pain Split"),
            "Wall",
            "trick_room",
            "0 Spe IV. Will-O-Wisp para físicos. Night Shade daño consistente."
        ));

        addSet("cresselia", new IdealSet(
            "cresselia", "Trick Room Support",
            "Sassy", // +SpD, -Spe
            "Levitate",
            "Leftovers",
            trickRoomSpecialIvs(),
            evs(252, 0, 4, 0, 252, 0),
            List.of("Trick Room", "Lunar Dance", "Psychic", "Moonlight"),
            "Support",
            "trick_room",
            "0 Spe IV. Lunar Dance para sacrificio y curar al compañero."
        ));

        // ===== TRICK ROOM SWEEPERS =====
        addSet("conkeldurr", new IdealSet(
            "conkeldurr", "TR Sweeper",
            "Brave", // +Atk, -Spe
            "Guts",
            "Flame Orb",
            trickRoomIvs(true),
            evs(252, 252, 0, 0, 4, 0),
            List.of("Drain Punch", "Mach Punch", "Ice Punch", "Thunder Punch"),
            "Wallbreaker",
            "trick_room",
            "0 Spe IV + Brave = más lento posible. Guts + Flame Orb = 1.5x Atk."
        ));

        addSet("rhyperior", new IdealSet(
            "rhyperior", "TR Sweeper",
            "Brave",
            "Solid Rock",
            "Leftovers",
            trickRoomIvs(true),
            evs(252, 252, 0, 0, 4, 0),
            List.of("Earthquake", "Stone Edge", "Ice Punch", "Megahorn"),
            "Wallbreaker",
            "trick_room",
            "0 Spe IV. Solid Rock reduce daño SE. Cobertura excelente."
        ));

        addSet("escavalier", new IdealSet(
            "escavalier", "TR Sweeper",
            "Brave",
            "Overcoat",
            "Leftovers",
            trickRoomIvs(true),
            evs(252, 252, 0, 0, 4, 0),
            List.of("Megahorn", "Iron Head", "Knock Off", "Swords Dance"),
            "Wallbreaker",
            "trick_room",
            "0 Spe IV. Megahorn STAB 120 BP. Solo 1 debilidad (Fuego x4)."
        ));

        addSet("reuniclus", new IdealSet(
            "reuniclus", "TR Special Sweeper",
            "Quiet", // +SpA, -Spe
            "Magic Guard",
            "Life Orb",
            trickRoomSpecialIvs(),
            evs(252, 0, 0, 252, 4, 0),
            List.of("Psychic", "Psyshock", "Focus Blast", "Shadow Ball"),
            "Wallbreaker",
            "trick_room",
            "0 Atk + 0 Spe IV. Magic Guard evita daño de LO y hazards."
        ));

        // ===== SWIFT SWIM / RAIN =====
        addSet("kingdra", new IdealSet(
            "kingdra", "Rain Sweeper",
            "Modest", // +SpA, -Atk
            "Swift Swim",
            "Life Orb",
            specialAttackerIvs(),
            evs(0, 0, 0, 252, 4, 252),
            List.of("Hydro Pump", "Draco Meteor", "Ice Beam", "Hurricane"),
            "Special Attacker",
            "rain",
            "0 Atk IV. Swift Swim duplica velocidad bajo lluvia."
        ));

        addSet("ludicolo", new IdealSet(
            "ludicolo", "Rain Sweeper",
            "Modest",
            "Swift Swim",
            "Life Orb",
            specialAttackerIvs(),
            evs(0, 0, 0, 252, 4, 252),
            List.of("Hydro Pump", "Giga Drain", "Ice Beam", "Fake Out"),
            "Special Attacker",
            "rain",
            "0 Atk IV. Fake Out para VGC. Giga Drain para sustain."
        ));

        addSet("barraskewda", new IdealSet(
            "barraskewda", "Rain Physical Sweeper",
            "Adamant", // +Atk, -SpA
            "Swift Swim",
            "Choice Band",
            perfectIvs(),
            evs(0, 252, 0, 0, 4, 252),
            List.of("Liquidation", "Close Combat", "Psychic Fangs", "Aqua Jet"),
            "Physical Attacker",
            "rain",
            "IVs perfectos. Aqua Jet para priority fuera de lluvia."
        ));

        // ===== CHLOROPHYLL / SUN =====
        addSet("venusaur", new IdealSet(
            "venusaur", "Sun Sweeper",
            "Modest",
            "Chlorophyll",
            "Life Orb",
            specialAttackerIvs(),
            evs(0, 0, 0, 252, 4, 252),
            List.of("Solar Beam", "Sludge Bomb", "Earth Power", "Sleep Powder"),
            "Special Attacker",
            "sun",
            "0 Atk IV. Solar Beam sin carga bajo sol. Sleep Powder utility."
        ));

        // ===== SAND RUSH =====
        addSet("excadrill", new IdealSet(
            "excadrill", "Sand Sweeper",
            "Jolly", // +Spe, -SpA
            "Sand Rush",
            "Leftovers",
            perfectIvs(),
            evs(0, 252, 0, 0, 4, 252),
            List.of("Earthquake", "Iron Head", "Rock Slide", "Swords Dance"),
            "Physical Attacker",
            "sand",
            "IVs perfectos. SD + Sand Rush = sweep. Rapid Spin opcional."
        ));

        // ===== STANDARD SWEEPERS =====
        addSet("garchomp", new IdealSet(
            "garchomp", "SD Sweeper",
            "Jolly",
            "Rough Skin",
            "Lum Berry",
            perfectIvs(),
            evs(0, 252, 0, 0, 4, 252),
            List.of("Earthquake", "Dragon Claw", "Swords Dance", "Stone Edge"),
            "Physical Attacker",
            "standard",
            "IVs perfectos. Lum Berry evita status una vez. SD + EQ = sweep."
        ));

        addSet("dragapult", new IdealSet(
            "dragapult", "Special Attacker",
            "Timid", // +Spe, -Atk
            "Infiltrator",
            "Choice Specs",
            specialAttackerIvs(),
            evs(0, 0, 0, 252, 4, 252),
            List.of("Draco Meteor", "Shadow Ball", "Flamethrower", "Thunderbolt"),
            "Special Attacker",
            "standard",
            "0 Atk IV. Specs Draco Meteor = nuke. Muy rápido naturalmente."
        ));

        addSet("volcarona", new IdealSet(
            "volcarona", "Quiver Dance Sweeper",
            "Timid",
            "Flame Body",
            "Heavy-Duty Boots",
            specialAttackerIvs(),
            evs(0, 0, 0, 252, 4, 252),
            List.of("Quiver Dance", "Flamethrower", "Bug Buzz", "Giga Drain"),
            "Setup Sweeper",
            "standard",
            "0 Atk IV. Boots obligatorio (4x débil Rocas). QD + Fiery Dance."
        ));

        // ===== WALLS / SUPPORT =====
        addSet("corviknight", new IdealSet(
            "corviknight", "Defensive Wall",
            "Impish", // +Def, -SpA
            "Pressure",
            "Leftovers",
            specialAttackerIvs(), // 0 Atk no importa, pero bueno para Foul Play
            evs(252, 0, 252, 0, 4, 0),
            List.of("Roost", "Defog", "Brave Bird", "U-turn"),
            "Wall",
            "standard",
            "IVs defensivos perfectos. Defog removal. U-turn para momentum."
        ));

        addSet("toxapex", new IdealSet(
            "toxapex", "Wall",
            "Calm", // +SpD, -Atk
            "Regenerator",
            "Black Sludge",
            specialAttackerIvs(),
            evs(252, 0, 4, 0, 252, 0),
            List.of("Recover", "Scald", "Toxic", "Haze"),
            "Wall",
            "standard",
            "0 Atk IV. Regenerator + Black Sludge = mucho sustain. Haze anti-setup."
        ));

        addSet("blissey", new IdealSet(
            "blissey", "Special Wall",
            "Bold", // +Def, -Atk
            "Natural Cure",
            "Leftovers",
            specialAttackerIvs(),
            evs(252, 0, 252, 0, 4, 0),
            List.of("Soft-Boiled", "Seismic Toss", "Toxic", "Stealth Rock"),
            "Wall",
            "standard",
            "0 Atk IV. HP masivo. Seismic Toss daño fijo. SR support."
        ));

        // ===== PRIORITY / SPEED CONTROL =====
        addSet("rillaboom", new IdealSet(
            "rillaboom", "Grassy Surge",
            "Adamant",
            "Grassy Surge",
            "Miracle Seed",
            perfectIvs(),
            evs(252, 252, 0, 0, 4, 0),
            List.of("Grassy Glide", "Wood Hammer", "Knock Off", "U-turn"),
            "Physical Attacker",
            "standard",
            "IVs perfectos. Grassy Glide priority en campo. Terrain setter."
        ));

        addSet("dragonite", new IdealSet(
            "dragonite", "DD Sweeper",
            "Adamant",
            "Multiscale",
            "Heavy-Duty Boots",
            perfectIvs(),
            evs(0, 252, 0, 0, 4, 252),
            List.of("Dragon Dance", "Outrage", "Extreme Speed", "Earthquake"),
            "Setup Sweeper",
            "standard",
            "IVs perfectos. Multiscale + Boots = setup gratis. ES priority +2."
        ));

        // ===== VGC DOUBLES =====
        addSet("incineroar", new IdealSet(
            "incineroar", "VGC Support",
            "Careful", // +SpD, -SpA
            "Intimidate",
            "Sitrus Berry",
            perfectIvs(),
            evs(252, 0, 4, 0, 252, 0),
            List.of("Fake Out", "Parting Shot", "Knock Off", "Flare Blitz"),
            "Support",
            "vgc",
            "IVs perfectos. Fake Out + Intimidate + Parting Shot = utility máxima."
        ));

        addSet("amoonguss", new IdealSet(
            "amoonguss", "VGC Support",
            "Sassy",
            "Regenerator",
            "Rocky Helmet",
            trickRoomSpecialIvs(), // 0 Spe para TR
            evs(252, 0, 4, 0, 252, 0),
            List.of("Spore", "Rage Powder", "Giga Drain", "Protect"),
            "Support",
            "vgc",
            "0 Spe IV para TR. Spore 100% sleep. Rage Powder redirect."
        ));
    }

    private static void addSet(String species, IdealSet set) {
        DATABASE.computeIfAbsent(species, k -> new ArrayList<>()).add(set);
    }

    /**
     * Get all competitive sets for a species.
     */
    public static List<IdealSet> getSets(String speciesId) {
        return DATABASE.getOrDefault(speciesId.toLowerCase(), List.of());
    }

    /**
     * Get the recommended set for a species based on archetype.
     */
    public static IdealSet getRecommendedSet(String speciesId, String archetype) {
        List<IdealSet> sets = getSets(speciesId);
        if (archetype != null) {
            for (IdealSet set : sets) {
                if (set.archetype().equals(archetype)) return set;
            }
        }
        return sets.isEmpty() ? null : sets.get(0);
    }

    /**
     * Get all sets for an archetype (e.g. "trick_room", "rain", "sun").
     */
    public static List<IdealSet> getSetsByArchetype(String archetype) {
        List<IdealSet> result = new ArrayList<>();
        for (List<IdealSet> sets : DATABASE.values()) {
            for (IdealSet set : sets) {
                if (set.archetype().equals(archetype)) {
                    result.add(set);
                }
            }
        }
        return result;
    }

    /**
     * Get ideal IVs for a specific role/archetype.
     */
    public static Map<String, Integer> getIdealIvs(String archetype, boolean isPhysical) {
        return switch (archetype) {
            case "trick_room" -> isPhysical ? trickRoomIvs(true) : trickRoomSpecialIvs();
            case "rain", "sun", "standard" -> isPhysical ? perfectIvs() : specialAttackerIvs();
            default -> perfectIvs();
        };
    }

    /**
     * Get recommended nature for a role.
     */
    public static List<String> getRecommendedNatures(String role, String archetype) {
        if ("trick_room".equals(archetype)) {
            return switch (role) {
                case "Physical Attacker", "Wallbreaker" -> List.of("Brave");
                case "Special Attacker" -> List.of("Quiet");
                case "Wall" -> List.of("Relaxed", "Sassy");
                default -> List.of("Relaxed", "Sassy", "Brave", "Quiet");
            };
        }
        return switch (role) {
            case "Physical Attacker", "Wallbreaker" -> List.of("Jolly", "Adamant");
            case "Special Attacker" -> List.of("Timid", "Modest");
            case "Wall" -> List.of("Bold", "Impish", "Calm", "Careful");
            case "Support" -> List.of("Bold", "Calm", "Careful", "Impish");
            case "Setup Sweeper" -> List.of("Jolly", "Adamant", "Timid", "Modest");
            default -> List.of("Jolly", "Timid", "Adamant", "Modest");
        };
    }

    /**
     * Check if a species has any competitive sets.
     */
    public static boolean hasSets(String speciesId) {
        return DATABASE.containsKey(speciesId.toLowerCase());
    }

    /**
     * Get all species with sets.
     */
    public static Set<String> getAllSpecies() {
        return DATABASE.keySet();
    }
}
