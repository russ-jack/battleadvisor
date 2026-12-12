package com.jackkai.battleadvisor;

import java.util.*;

/**
 * VGC/Doubles specific competitive sets.
 * Completely different from Singles: Protect, Fake Out, redirection, spread moves.
 */
public final class VGCSetDatabase {
    private VGCSetDatabase() {}

    public record VGCSet(
        String species,
        String setName,
        String nature,
        String ability,
        String item,
        Map<String, Integer> ivs,
        Map<String, Integer> evs,
        List<String> moves,
        String role,           // "Support", "Redirector", "Speed Control", "Sweeper", "Wall", "Attacker"
        String archetype,      // "trick_room", "tailwind", "rain", "sun", "sand", "snow", "psy_spam", "standard"
        boolean hasProtect,    // Almost mandatory in VGC
        boolean hasFakeOut,
        boolean hasRedirect,
        boolean hasSpeedControl,
        boolean hasWideGuard,
        String teraType,       // Recommended Tera type
        String partner,        // Good partner Pokemon
        String notes
    ) {}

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

    private static Map<String, Integer> perfect() { return ivs(31, 31, 31, 31, 31, 31); }
    private static Map<String, Integer> noAtk() { return ivs(31, 0, 31, 31, 31, 31); }
    private static Map<String, Integer> trPhysical() { return ivs(31, 31, 31, 31, 31, 0); }
    private static Map<String, Integer> trSpecial() { return ivs(31, 0, 31, 31, 31, 0); }

    private static final Map<String, List<VGCSet>> DATABASE = new HashMap<>();

    static {
        // ============================================================
        // SUPPORT / INTIMIDATE / FAKE OUT
        // ============================================================

        add("incineroar", new VGCSet(
            "incineroar", "VGC Support",
            "Careful", "Intimidate", "Sitrus Berry",
            perfect(), evs(252, 0, 4, 0, 252, 0),
            List.of("Fake Out", "Parting Shot", "Knock Off", "Flare Blitz"),
            "Support", "standard",
            false, true, false, false, false,
            "Grass", "Rillaboom",
            "EL MEJOR SUPPORT DE VGC. Intimidate + Fake Out + Parting Shot. Sitrus para sustain."
        ));

        add("incineroar", new VGCSet(
            "incineroar", "VGC Safety Goggles",
            "Careful", "Intimidate", "Safety Goggles",
            perfect(), evs(252, 0, 4, 0, 252, 0),
            List.of("Fake Out", "Parting Shot", "Knock Off", "Flare Blitz"),
            "Support", "standard",
            false, true, false, false, false,
            "Grass", "Rillaboom",
            "Safety Goggles ignora Spore/Rage Powder. Counter a Amoonguss."
        ));

        add("hitmontop", new VGCSet(
            "hitmontop", "Intimidate Support",
            "Adamant", "Intimidate", "Sitrus Berry",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Fake Out", "Close Combat", "Wide Guard", "Feint"),
            "Support", "standard",
            false, true, false, false, true,
            "Steel", "Garchomp",
            "Intimidate + Fake Out + Wide Guard. Feint rompe Protect."
        ));

        add("gyarados", new VGCSet(
            "gyarados", "Intimidate Attacker",
            "Adamant", "Intimidate", "Sitrus Berry",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Waterfall", "Dragon Dance", "Protect", "Ice Fang"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ground", "Rillaboom",
            "Intimidate + DD. Tera Ground para STAB Earthquake y evitar Electric."
        ));

        // ============================================================
        // REDIRECTION (Follow Me / Rage Powder)
        // ============================================================

        add("amoonguss", new VGCSet(
            "amoonguss", "VGC Support",
            "Sassy", "Regenerator", "Rocky Helmet",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Spore", "Rage Powder", "Giga Drain", "Protect"),
            "Redirector", "trick_room",
            true, false, true, false, false,
            "Water", "Torkoal",
            "0 Spe para TR. Spore 100% sleep. Rage Powder redirect. Regenerator = inmortal."
        ));

        add("amoonguss", new VGCSet(
            "amoonguss", "VGC Mental Herb",
            "Sassy", "Regenerator", "Mental Herb",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Spore", "Rage Powder", "Giga Drain", "Protect"),
            "Redirector", "trick_room",
            true, false, true, false, false,
            "Water", "Torkoal",
            "Mental Herb cura Taunt/Encore una vez. Para equipos con mucho Taunt."
        ));

        add("indeedee-f", new VGCSet(
            "indeedee-f", "Psychic Surge Support",
            "Sassy", "Psychic Surge", "Psychic Seed",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Follow Me", "Psychic", "Helping Hand", "Protect"),
            "Redirector", "psy_spam",
            true, false, true, false, false,
            "Water", "Armarouge",
            "Psychic Surge bloquea priority rival. Follow Me + Helping Hand."
        ));

        add("clefairy", new VGCSet(
            "clefairy", "Friend Guard Support",
            "Sassy", "Friend Guard", "Eviolite",
            trSpecial(), evs(252, 0, 252, 0, 4, 0),
            List.of("Follow Me", "Helping Hand", "Moonblast", "Protect"),
            "Redirector", "trick_room",
            true, false, true, false, false,
            "Steel", "Garchomp",
            "Friend Guard reduce daño al aliado 25%. Eviolite = muy bulky."
        ));

        add("togekiss", new VGCSet(
            "togekiss", "Follow Me Support",
            "Calm", "Super Luck", "Sitrus Berry",
            noAtk(), evs(252, 0, 4, 0, 252, 0),
            List.of("Follow Me", "Air Slash", "Dazzling Gleam", "Protect"),
            "Redirector", "standard",
            true, false, true, false, false,
            "Steel", "Garchomp",
            "Super Luck + Scope Lens = críticos. Follow Me redirect."
        ));

        // ============================================================
        // SPEED CONTROL (Tailwind / Trick Room / Icy Wind)
        // ============================================================

        add("whimsicott", new VGCSet(
            "whimsicott", "Prankster Support",
            "Timid", "Prankster", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Tailwind", "Moonblast", "Encore", "Protect"),
            "Speed Control", "tailwind",
            true, false, false, true, false,
            "Steel", "Garchomp",
            "Prankster Tailwind = siempre primero. Encore bloquea setup."
        ));

        add("whimsicott", new VGCSet(
            "whimsicott", "Prankster Trick Room",
            "Timid", "Prankster", "Mental Herb",
            noAtk(), evs(252, 0, 0, 0, 252, 4),
            List.of("Trick Room", "Taunt", "Helping Hand", "Protect"),
            "Speed Control", "trick_room",
            true, false, false, true, false,
            "Steel", "Torkoal",
            "Prankster TR para equipos TR. Mental Herb anti-Taunt."
        ));

        add("tornadus", new VGCSet(
            "tornadus", "Prankster Tailwind",
            "Timid", "Prankster", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Tailwind", "Bleakwind Storm", "Taunt", "Protect"),
            "Speed Control", "tailwind",
            true, false, false, true, false,
            "Electric", "Garchomp",
            "Prankster Tailwind + Bleakwind Storm. Taunt para TR."
        ));

        add("porygon2", new VGCSet(
            "porygon2", "TR Setter",
            "Sassy", "Download", "Eviolite",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Trick Room", "Recover", "Ice Beam", "Protect"),
            "Speed Control", "trick_room",
            true, false, false, true, false,
            "Ghost", "Torkoal",
            "0 Spe IV. Eviolite = tanque. Download boost SpA gratis."
        ));

        add("dusclops", new VGCSet(
            "dusclops", "TR Setter Wall",
            "Sassy", "Pressure", "Eviolite",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Trick Room", "Will-O-Wisp", "Night Shade", "Protect"),
            "Speed Control", "trick_room",
            true, false, false, true, false,
            "Normal", "Torkoal",
            "0 Spe IV. WoW para físicos. Night Shade daño fijo. Inmune a Fake Out."
        ));

        add("talonflame", new VGCSet(
            "talonflame", "Gale Wings Tailwind",
            "Jolly", "Gale Wings", "Focus Sash",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Tailwind", "Brave Bird", "Flare Blitz", "Protect"),
            "Speed Control", "tailwind",
            true, false, false, true, false,
            "Grass", "Garchomp",
            "Gale Wings = Tailwind priority +1. Brave Bird STAB fuerte."
        ));

        // ============================================================
        // WEATHER SETTERS
        // ============================================================

        add("torkoal", new VGCSet(
            "torkoal", "Sun Setter Sweeper",
            "Quiet", "Drought", "Charcoal",
            trSpecial(), evs(252, 0, 0, 252, 4, 0),
            List.of("Eruption", "Heat Wave", "Solar Beam", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Fire", "Lilligant",
            "0 Spe para TR. Eruption 150 BP con HP alto. Drought activa Chlorophyll."
        ));

        add("pelipper", new VGCSet(
            "pelipper", "Rain Setter",
            "Modest", "Drizzle", "Damp Rock",
            noAtk(), evs(252, 0, 0, 252, 4, 0),
            List.of("Hurricane", "Hydro Pump", "Tailwind", "Protect"),
            "Speed Control", "rain",
            true, false, false, true, false,
            "Ground", "Kingdra",
            "Drizzle activa Swift Swim. Tailwind + lluvia = velocidad x4."
        ));

        add("tyranitar", new VGCSet(
            "tyranitar", "Sand Setter",
            "Adamant", "Sand Stream", "Assault Vest",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Rock Slide", "Crunch", "Low Kick", "Protect"),
            "Attacker", "sand",
            true, false, false, false, false,
            "Flying", "Excadrill",
            "Sand Stream activa Sand Rush. Assault Vest = bulky. Rock Slide spread."
        ));

        add("ninetales-alola", new VGCSet(
            "ninetales-alola", "Snow Setter",
            "Timid", "Snow Warning", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Blizzard", "Aurora Veil", "Moonblast", "Protect"),
            "Support", "snow",
            true, false, false, false, false,
            "Fire", "Sandslash-Alola",
            "Snow Warning + Aurora Veil = equipo tanque. Blizzard 100% en nieve."
        ));

        // ============================================================
        // TERRAIN SETTERS
        // ============================================================

        add("rillaboom", new VGCSet(
            "rillaboom", "Grassy Surge",
            "Adamant", "Grassy Surge", "Miracle Seed",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Grassy Glide", "Fake Out", "Knock Off", "Protect"),
            "Attacker", "standard",
            true, true, false, false, false,
            "Fire", "Incineroar",
            "Grassy Surge + Glide = priority STAB. Fake Out + Knock Off utility."
        ));

        add("indeedee", new VGCSet(
            "indeedee", "Psychic Surge Male",
            "Timid", "Psychic Surge", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Expanding Force", "Imprison", "Trick Room", "Protect"),
            "Speed Control", "psy_spam",
            true, false, false, true, false,
            "Ghost", "Armarouge",
            "Imprison + TR = bloquea TR rival. Expanding Force en campo = spread."
        ));

        // ============================================================
        // SWEEPERS / ATTACKERS
        // ============================================================

        add("garchomp", new VGCSet(
            "garchomp", "VGC Attacker",
            "Jolly", "Rough Skin", "Life Orb",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Earthquake", "Dragon Claw", "Rock Slide", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Steel", "Whimsicott",
            "EQ spread + Dragon Claw. Tera Steel para resistir Hada/Hielo."
        ));

        add("garchomp", new VGCSet(
            "garchomp", "VGC Scarf",
            "Jolly", "Rough Skin", "Choice Scarf",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Earthquake", "Dragon Claw", "Rock Slide", "Poison Jab"),
            "Attacker", "standard",
            false, false, false, false, false,
            "Steel", "Whimsicott",
            "Scarf para outspeed. Poison Jab para Hada."
        ));

        add("dragapult", new VGCSet(
            "dragapult", "VGC Special",
            "Timid", "Infiltrator", "Choice Specs",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Draco Meteor", "Shadow Ball", "Flamethrower", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ghost", "Whimsicott",
            "Specs Draco Meteor = nuke. Infiltrator ignora Substitute/Screens."
        ));

        add("dragapult", new VGCSet(
            "dragapult", "VGC Physical",
            "Jolly", "Clear Body", "Life Orb",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Dragon Darts", "Phantom Force", "Dragon Dance", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ghost", "Whimsicott",
            "Dragon Darts pega 2 veces (spread). Clear Body ignora Intimidate."
        ));

        add("flutter-mane", new VGCSet(
            "flutter-mane", "VGC Booster Energy",
            "Timid", "Protosynthesis", "Booster Energy",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Moonblast", "Shadow Ball", "Mystical Fire", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Fairy", "Torkoal",
            "Booster Energy activa Protosynthesis. Moonblast + Shadow Ball = cobertura perfecta."
        ));

        add("iron-hands", new VGCSet(
            "iron-hands", "VGC TR Attacker",
            "Brave", "Quark Drive", "Assault Vest",
            trPhysical(), evs(252, 252, 0, 0, 4, 0),
            List.of("Drain Punch", "Thunder Punch", "Ice Punch", "Fake Out"),
            "Attacker", "trick_room",
            false, true, false, false, false,
            "Flying", "Porygon2",
            "0 Spe para TR. Drain Punch cura. Quark Drive boost en Electric Terrain."
        ));

        add("urshifu-rapid", new VGCSet(
            "urshifu-rapid", "VGC Attacker",
            "Adamant", "Unseen Fist", "Punching Glove",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Surging Strikes", "Close Combat", "Aqua Jet", "Protect"),
            "Attacker", "rain",
            true, false, false, false, false,
            "Water", "Pelipper",
            "Surging Strikes = 3 hits críticos. Unseen Fist ignora Protect."
        ));

        add("urshifu-single", new VGCSet(
            "urshifu-single", "VGC Attacker",
            "Adamant", "Unseen Fist", "Choice Band",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Wicked Blow", "Close Combat", "Sucker Punch", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Dark", "Whimsicott",
            "Wicked Blow = siempre crítico. Choice Band = daño masivo."
        ));

        add("chi-yu", new VGCSet(
            "chi-yu", "VGC Special Sweeper",
            "Timid", "Beads of Ruin", "Choice Scarf",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Heat Wave", "Dark Pulse", "Overheat", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Fire", "Torkoal",
            "Beads of Ruin -SpD a todos. Heat Wave spread + Scarf = sweeper."
        ));

        add("chien-pao", new VGCSet(
            "chien-pao", "VGC Physical Sweeper",
            "Jolly", "Sword of Ruin", "Focus Sash",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Icicle Crash", "Crunch", "Sacred Sword", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Dark", "Whimsicott",
            "Sword of Ruin -Def a todos. Icicle Crash + Crunch STAB."
        ));

        add("ting-lu", new VGCSet(
            "ting-lu", "VGC Wall",
            "Careful", "Vessel of Ruin", "Leftovers",
            perfect(), evs(252, 0, 4, 0, 252, 0),
            List.of("Earthquake", "Ruination", "Stomping Tantrum", "Protect"),
            "Wall", "sand",
            true, false, false, false, false,
            "Grass", "Tyranitar",
            "Vessel of Ruin -SpA a todos. Ruination = 50% HP fijo. Muy bulky."
        ));

        add("wo-chien", new VGCSet(
            "wo-chien", "VGC Wall",
            "Calm", "Tablets of Ruin", "Leftovers",
            noAtk(), evs(252, 0, 4, 0, 252, 0),
            List.of("Giga Drain", "Foul Play", "Leech Seed", "Protect"),
            "Wall", "standard",
            true, false, false, false, false,
            "Fire", "Torkoal",
            "Tablets of Ruin -Atk a todos. Leech Seed + Giga Drain = sustain."
        ));

        // ============================================================
        // PARADOX / SPECIAL
        // ============================================================

        add("iron-bundle", new VGCSet(
            "iron-bundle", "VGC Speed Control",
            "Timid", "Quark Drive", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Hydro Pump", "Freeze-Dry", "Icy Wind", "Protect"),
            "Speed Control", "snow",
            true, false, false, true, false,
            "Electric", "Ninetales-Alola",
            "Icy Wind baja velocidad a ambos. Freeze-Dry super efectivo a Agua."
        ));

        add("iron-valiant", new VGCSet(
            "iron-valiant", "VGC Mixed",
            "Naive", "Quark Drive", "Booster Energy",
            perfect(), evs(0, 252, 0, 4, 0, 252),
            List.of("Close Combat", "Moonblast", "Knock Off", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Fairy", "Indeedee",
            "Mixed attacker. CC físico + Moonblast especial. Booster Energy boost."
        ));

        add("great-tusk", new VGCSet(
            "great-tusk", "VGC Spinner",
            "Jolly", "Protosynthesis", "Leftovers",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Earthquake", "Rapid Spin", "Knock Off", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Steel", "Torkoal",
            "Rapid Spin + EQ. Protosynthesis boost bajo sol."
        ));

        add("roaring-moon", new VGCSet(
            "roaring-moon", "VGC DD Sweeper",
            "Jolly", "Protosynthesis", "Booster Energy",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Dragon Dance", "Crunch", "Acrobatics", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Flying", "Torkoal",
            "DD + Acrobatics (sin item tras Booster) = sweeper. Protosynthesis."
        ));

        // ============================================================
        // UTILITY / TECH
        // ============================================================

        add("sableye", new VGCSet(
            "sableye", "Prankster Utility",
            "Careful", "Prankster", "Lag Tail",
            noAtk(), evs(252, 0, 4, 0, 252, 0),
            List.of("Quash", "Will-O-Wisp", "Fake Out", "Protect"),
            "Support", "trick_room",
            true, true, false, false, false,
            "Ghost", "Torkoal",
            "Quash = rival actúa último. Lag Tail = tú último. WoW para físicos."
        ));

        add("grimmsnarl", new VGCSet(
            "grimmsnarl", "Prankster Screens",
            "Careful", "Prankster", "Light Clay",
            perfect(), evs(252, 0, 4, 0, 252, 0),
            List.of("Reflect", "Light Screen", "Thunder Wave", "Spirit Break"),
            "Support", "standard",
            false, false, false, false, false,
            "Steel", "Garchomp",
            "Prankster Screens + Light Clay = 8 turnos. TW para speed control."
        ));

        add("gastrodon", new VGCSet(
            "gastrodon", "Storm Drain Wall",
            "Sassy", "Storm Drain", "Leftovers",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Scald", "Earth Power", "Recover", "Protect"),
            "Wall", "rain",
            true, false, false, false, false,
            "Grass", "Pelipper",
            "Storm Drain redirige Agua y boost SpA. Counter a rain teams."
        ));

        add("maushold", new VGCSet(
            "maushold", "Friend Guard Support",
            "Jolly", "Friend Guard", "Focus Sash",
            perfect(), evs(252, 0, 0, 0, 4, 252),
            List.of("Follow Me", "Population Bomb", "Beat Up", "Protect"),
            "Redirector", "standard",
            true, false, true, false, false,
            "Ghost", "Annihilape",
            "Beat Up + Annihilape = Rage Fist boost. Population Bomb 10 hits."
        ));

        add("annihilape", new VGCSet(
            "annihilape", "Rage Fist Sweeper",
            "Jolly", "Defiant", "Punching Glove",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Rage Fist", "Drain Punch", "Bulk Up", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ghost", "Maushold",
            "Rage Fist sube daño al recibir golpes. Beat Up lo activa x6. Defiant anti-Intimidate."
        ));

        add("kingambit", new VGCSet(
            "kingambit", "Supreme Overlord",
            "Adamant", "Supreme Overlord", "Black Glasses",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Kowtow Cleave", "Sucker Punch", "Iron Head", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Flying", "Whimsicott",
            "Supreme Overlord boost por aliados caídos. Sucker Punch priority."
        ));

        add("glimmora", new VGCSet(
            "glimmora", "Toxic Debris",
            "Timid", "Toxic Debris", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Power Gem", "Sludge Wave", "Mortal Spin", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Grass", "Garchomp",
            "Toxic Debris = Toxic Spikes al recibir daño. Mortal Spin removal."
        ));

        add("dragonite", new VGCSet(
            "dragonite", "VGC Multiscale",
            "Adamant", "Multiscale", "Loaded Dice",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Scale Shot", "Extreme Speed", "Dragon Dance", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Normal", "Whimsicott",
            "Scale Shot + Loaded Dice = 4-5 hits + speed boost. Tera Normal ES."
        ));

        add("salamence", new VGCSet(
            "salamence", "VGC Intimidate",
            "Timid", "Intimidate", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Draco Meteor", "Hyper Voice", "Tailwind", "Protect"),
            "Speed Control", "tailwind",
            true, false, false, true, false,
            "Steel", "Garchomp",
            "Intimidate + Tailwind. Hyper Voice spread STAB."
        ));

        add("landorus-therian", new VGCSet(
            "landorus-therian", "VGC Intimidate",
            "Adamant", "Intimidate", "Choice Scarf",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Earthquake", "Rock Slide", "U-turn", "Stomping Tantrum"),
            "Attacker", "standard",
            false, false, false, false, false,
            "Flying", "Whimsicott",
            "Intimidate + Scarf EQ. U-turn para momentum."
        ));

        // ===== MÁS POKÉMON META VGC =====

        add("armarouge", new VGCSet(
            "armarouge", "TR Expanding Force",
            "Quiet", "Flash Fire", "Life Orb",
            trSpecial(), evs(252, 0, 0, 252, 4, 0),
            List.of("Expanding Force", "Armor Cannon", "Aura Sphere", "Protect"),
            "Attacker", "psy_spam",
            true, false, false, false, false,
            "Fairy", "Indeedee-F",
            "0 Spe para TR. Expanding Force en Psychic Terrain = spread devastador."
        ));

        add("farigiraf", new VGCSet(
            "farigiraf", "TR Support",
            "Sassy", "Armor Tail", "Sitrus Berry",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Trick Room", "Hyper Voice", "Helping Hand", "Protect"),
            "Speed Control", "trick_room",
            true, false, false, true, false,
            "Fairy", "Torkoal",
            "Armor Tail bloquea priority. TR + Helping Hand support."
        ));

        add("garganacl", new VGCSet(
            "garganacl", "Purifying Salt Wall",
            "Careful", "Purifying Salt", "Leftovers",
            perfect(), evs(252, 0, 4, 0, 252, 0),
            List.of("Salt Cure", "Recover", "Body Press", "Protect"),
            "Wall", "standard",
            true, false, false, false, false,
            "Ghost", "Garchomp",
            "Purifying Salt = inmune a status. Salt Cure = daño continuo."
        ));

        add("dondozo", new VGCSet(
            "dondozo", "Unaware Wall",
            "Careful", "Unaware", "Leftovers",
            perfect(), evs(252, 0, 4, 0, 252, 0),
            List.of("Wave Crash", "Order Up", "Rest", "Protect"),
            "Wall", "standard",
            true, false, false, false, false,
            "Grass", "Tatsugiri",
            "Unaware ignora boosts. Order Up + Tatsugiri = boost gratis."
        ));

        add("tatsugiri", new VGCSet(
            "tatsugiri", "Commander Support",
            "Timid", "Commander", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Draco Meteor", "Muddy Water", "Helping Hand", "Protect"),
            "Support", "standard",
            true, false, false, false, false,
            "Steel", "Dondozo",
            "Commander entra en Dondozo y da boosts. Draco Meteor nuke."
        ));

        add("baxcalibur", new VGCSet(
            "baxcalibur", "Thermal Exchange",
            "Adamant", "Thermal Exchange", "Loaded Dice",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Icicle Spear", "Glaive Rush", "Dragon Dance", "Protect"),
            "Attacker", "snow",
            true, false, false, false, false,
            "Ground", "Ninetales-Alola",
            "Thermal Exchange = +Atk con fuego. Loaded Dice + Icicle Spear."
        ));

        add("meowscarada", new VGCSet(
            "meowscarada", "Protean Attacker",
            "Jolly", "Protean", "Focus Sash",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Flower Trick", "Knock Off", "U-turn", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Grass", "Whimsicott",
            "Protean = cambia tipo con cada movimiento. Flower Trick siempre crítico."
        ));

        add("skeledirge", new VGCSet(
            "skeledirge", "Unaware Special",
            "Modest", "Unaware", "Throat Spray",
            noAtk(), evs(252, 0, 0, 252, 4, 0),
            List.of("Torch Song", "Shadow Ball", "Earth Power", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Fairy", "Whimsicott",
            "Torch Song + Throat Spray = +2 SpA por turno. Unaware anti-setup."
        ));

        add("quaquaval", new VGCSet(
            "quaquaval", "Moxie Dancer",
            "Jolly", "Moxie", "Focus Sash",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Aqua Step", "Close Combat", "Brave Bird", "Protect"),
            "Attacker", "rain",
            true, false, false, false, false,
            "Flying", "Pelipper",
            "Aqua Step = +1 Spe por uso. Moxie = +Atk por KO."
        ));

        add("palafin", new VGCSet(
            "palafin", "Zero to Hero",
            "Adamant", "Zero to Hero", "Mystic Water",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Jet Punch", "Wave Crash", "Close Combat", "Protect"),
            "Attacker", "rain",
            true, false, false, false, false,
            "Flying", "Pelipper",
            "Zero to Hero = forma Hero al cambiar. Jet Punch priority +1."
        ));

        add("goldengo", new VGCSet(
            "goldengo", "Good as Gold",
            "Timid", "Good as Gold", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Make It Rain", "Shadow Ball", "Thunderbolt", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Steel", "Whimsicott",
            "Good as Gold = inmune a status. Make It Rain = spread + dinero."
        ));

        add("kingdra", new VGCSet(
            "kingdra", "Rain Sweeper",
            "Modest", "Swift Swim", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Hydro Pump", "Draco Meteor", "Hurricane", "Protect"),
            "Attacker", "rain",
            true, false, false, false, false,
            "Steel", "Pelipper",
            "Swift Swim = x2 Spe bajo lluvia. Hurricane 100% en lluvia."
        ));

        add("ludicolo", new VGCSet(
            "ludicolo", "Rain Fake Out",
            "Modest", "Swift Swim", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Hydro Pump", "Giga Drain", "Fake Out", "Protect"),
            "Attacker", "rain",
            true, true, false, false, false,
            "Steel", "Pelipper",
            "Swift Swim + Fake Out = priority bajo lluvia. Giga Drain sustain."
        ));

        add("venusaur", new VGCSet(
            "venusaur", "Sun Chlorophyll",
            "Modest", "Chlorophyll", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Solar Beam", "Sludge Bomb", "Sleep Powder", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Fire", "Torkoal",
            "Chlorophyll = x2 Spe bajo sol. Solar Beam sin carga. Sleep Powder."
        ));

        add("lilligant", new VGCSet(
            "lilligant", "Sun Chlorophyll",
            "Modest", "Chlorophyll", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Solar Beam", "Sleep Powder", "After You", "Protect"),
            "Support", "sun",
            true, false, false, false, false,
            "Fire", "Torkoal",
            "After You = Torkoal Eruption primero. Sleep Powder + Chlorophyll."
        ));

        add("excadrill", new VGCSet(
            "excadrill", "Sand Rush",
            "Jolly", "Sand Rush", "Life Orb",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Earthquake", "Iron Head", "Rock Slide", "Protect"),
            "Attacker", "sand",
            true, false, false, false, false,
            "Flying", "Tyranitar",
            "Sand Rush = x2 Spe bajo arena. EQ + Iron Head STAB."
        ));

        add("sandslash-alola", new VGCSet(
            "sandslash-alola", "Slush Rush",
            "Adamant", "Slush Rush", "Life Orb",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Icicle Crash", "Iron Head", "Earthquake", "Protect"),
            "Attacker", "snow",
            true, false, false, false, false,
            "Fire", "Ninetales-Alola",
            "Slush Rush = x2 Spe bajo nieve. Icicle Crash + Iron Head."
        ));

        add("slowbro", new VGCSet(
            "slowbro", "TR Regenerator",
            "Sassy", "Regenerator", "Leftovers",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Trick Room", "Scald", "Psychic", "Protect"),
            "Speed Control", "trick_room",
            true, false, false, true, false,
            "Electric", "Torkoal",
            "0 Spe para TR. Regenerator = sustain. Scald quema."
        ));

        add("slowking-galar", new VGCSet(
            "slowking-galar", "TR Curious Medicine",
            "Sassy", "Curious Medicine", "Leftovers",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Trick Room", "Sludge Bomb", "Psychic", "Protect"),
            "Speed Control", "trick_room",
            true, false, false, true, false,
            "Water", "Torkoal",
            "Curious Medicine = resetea stats al entrar. TR setter."
        ));

        add("mimikyu", new VGCSet(
            "mimikyu", "Disguise TR",
            "Brave", "Disguise", "Life Orb",
            trPhysical(), evs(252, 252, 0, 0, 4, 0),
            List.of("Play Rough", "Shadow Claw", "Trick Room", "Protect"),
            "Attacker", "trick_room",
            true, false, false, true, false,
            "Ghost", "Torkoal",
            "Disguise = sobrevive un golpe gratis. TR + Play Rough."
        ));

        add("ceruledge", new VGCSet(
            "ceruledge", "Weak Armor",
            "Adamant", "Weak Armor", "Life Orb",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Bitter Blade", "Shadow Sneak", "Close Combat", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Grass", "Whimsicott",
            "Bitter Blade cura 50% daño. Weak Armor = +Spe al recibir físico."
        ));

        add("volcarona", new VGCSet(
            "volcarona", "Quiver Dance",
            "Timid", "Flame Body", "Heavy-Duty Boots",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Quiver Dance", "Heat Wave", "Giga Drain", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Grass", "Torkoal",
            "QD + Heat Wave spread. Boots obligatorio (4x Rocas)."
        ));

        add("rotom-wash", new VGCSet(
            "rotom-wash", "Bulky Pivot",
            "Calm", "Levitate", "Sitrus Berry",
            noAtk(), evs(252, 0, 0, 0, 252, 4),
            List.of("Hydro Pump", "Volt Switch", "Will-O-Wisp", "Protect"),
            "Support", "standard",
            true, false, false, false, false,
            "Grass", "Garchomp",
            "Levitate = inmune Ground. Volt Switch pivot. WoW para físicos."
        ));

        add("heatran", new VGCSet(
            "heatran", "Flash Fire",
            "Calm", "Flash Fire", "Leftovers",
            noAtk(), evs(252, 0, 0, 0, 252, 4),
            List.of("Heat Wave", "Earth Power", "Flash Cannon", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Grass", "Torkoal",
            "Flash Fire = inmune Fuego + boost. Heat Wave spread."
        ));

        add("ferrothorn", new VGCSet(
            "ferrothorn", "Iron Barbs Wall",
            "Sassy", "Iron Barbs", "Leftovers",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Power Whip", "Gyro Ball", "Leech Seed", "Protect"),
            "Wall", "trick_room",
            true, false, false, false, false,
            "Fire", "Torkoal",
            "0 Spe para Gyro Ball máximo daño. Iron Barbs castiga contacto."
        ));

        add("weavile", new VGCSet(
            "weavile", "Pressure Attacker",
            "Jolly", "Pressure", "Focus Sash",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Icicle Crash", "Knock Off", "Ice Shard", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Dark", "Whimsicott",
            "Ice Shard priority. Knock Off utility. Muy rápido."
        ));

        add("mamoswine", new VGCSet(
            "mamoswine", "Thick Fat",
            "Adamant", "Thick Fat", "Life Orb",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Icicle Crash", "Earthquake", "Ice Shard", "Protect"),
            "Attacker", "snow",
            true, false, false, false, false,
            "Fire", "Ninetales-Alola",
            "Thick Fat reduce Fuego/Hielo. EQ + Icicle Crash cobertura."
        ));

        add("kommo-o", new VGCSet(
            "kommo-o", "Clangorous Soul",
            "Timid", "Bulletproof", "Throat Spray",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Clanging Scales", "Clangorous Soul", "Flamethrower", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Steel", "Whimsicott",
            "Clangorous Soul = +1 a todo. Clanging Scales spread STAB."
        ));

        // ============================================================
        // LEGENDARIOS Y TOP-TIER
        // ============================================================

        add("landorus", new VGCSet(
            "landorus", "Sheer Force Life Orb",
            "Timid", "Sheer Force", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Earth Power", "Sludge Bomb", "Psychic", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Flying", "Whimsicott",
            "Sheer Force + Life Orb = daño masivo sin retroceso. Earth Power STAB."
        ));

        add("thundurus", new VGCSet(
            "thundurus", "Prankster Support",
            "Timid", "Prankster", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Thunderbolt", "Thunder Wave", "Taunt", "Protect"),
            "Speed Control", "standard",
            true, false, false, true, false,
            "Ground", "Garchomp",
            "Prankster TW = speed control garantizado. Taunt para TR."
        ));

        add("thundurus-therian", new VGCSet(
            "thundurus-therian", "Volt Absorb Attacker",
            "Timid", "Volt Absorb", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Thunderbolt", "Sludge Bomb", "Psychic", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ground", "Whimsicott",
            "Volt Absorb cura con Electric. Thunderbolt + Sludge Bomb cobertura."
        ));

        add("tornadus-therian", new VGCSet(
            "tornadus-therian", "Regenerator Tailwind",
            "Timid", "Regenerator", "Covert Cloak",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Bleakwind Storm", "Tailwind", "Taunt", "Protect"),
            "Speed Control", "tailwind",
            true, false, false, true, false,
            "Ground", "Garchomp",
            "Regenerator = sustain. Covert Cloak ignora flinch de Fake Out."
        ));

        add("enamorus", new VGCSet(
            "enamorus", "Cute Charm Support",
            "Timid", "Cute Charm", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Moonblast", "Earth Power", "Springtide Storm", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Steel", "Whimsicott",
            "Cute Charm = infatua al contacto. Moonblast + Earth Power cobertura."
        ));

        add("enamorus-therian", new VGCSet(
            "enamorus-therian", "Overcoat Support",
            "Timid", "Overcoat", "Focus Sash",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Moonblast", "Springtide Storm", "Tailwind", "Protect"),
            "Speed Control", "tailwind",
            true, false, false, true, false,
            "Steel", "Garchomp",
            "Overcoat ignora powder moves y clima. Tailwind + Moonblast."
        ));

        add("tapu-koko", new VGCSet(
            "tapu-koko", "Electric Surge",
            "Timid", "Electric Surge", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Thunderbolt", "Dazzling Gleam", "Volt Switch", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ground", "Garchomp",
            "Electric Surge = terrain. Thunderbolt boost. Volt Switch pivot."
        ));

        add("tapu-lele", new VGCSet(
            "tapu-lele", "Psychic Surge",
            "Timid", "Psychic Surge", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Psychic", "Moonblast", "Psyshock", "Protect"),
            "Attacker", "psy_spam",
            true, false, false, false, false,
            "Ghost", "Armarouge",
            "Psychic Surge = terrain. Psychic/Moonblast STAB. Psyshock para Blissey."
        ));

        add("tapu-fini", new VGCSet(
            "tapu-fini", "Misty Surge",
            "Calm", "Misty Surge", "Leftovers",
            noAtk(), evs(252, 0, 0, 0, 252, 4),
            List.of("Moonblast", "Scald", "Haze", "Protect"),
            "Support", "standard",
            true, false, false, false, false,
            "Electric", "Garchomp",
            "Misty Surge = inmune a status en campo. Haze anti-setup. Scald quema."
        ));

        add("tapu-bulu", new VGCSet(
            "tapu-bulu", "Grassy Surge",
            "Adamant", "Grassy Surge", "Miracle Seed",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Wood Hammer", "Play Rough", "Horn Leech", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Fire", "Rillaboom",
            "Grassy Surge = terrain. Wood Hammer STAB. Horn Leech cura."
        ));

        add("kartana", new VGCSet(
            "kartana", "Beast Boost",
            "Jolly", "Beast Boost", "Focus Sash",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Leaf Blade", "Smart Strike", "Sacred Sword", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Fire", "Torkoal",
            "Beast Boost = +Atk por KO. Leaf Blade + Smart Strike STAB."
        ));

        add("nihilego", new VGCSet(
            "nihilego", "Beast Boost",
            "Timid", "Beast Boost", "Power Herb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Power Gem", "Sludge Bomb", "Meteor Beam", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Grass", "Whimsicott",
            "Meteor Beam + Power Herb = +SpA inmediato. Beast Boost snowball."
        ));

        add("buzzwole", new VGCSet(
            "buzzwole", "Beast Boost Physical",
            "Adamant", "Beast Boost", "Assault Vest",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Close Combat", "Leech Life", "Ice Punch", "Thunder Punch"),
            "Attacker", "standard",
            false, false, false, false, false,
            "Flying", "Whimsicott",
            "Beast Boost = +Atk por KO. CC + Leech Life STAB. Assault Vest bulky."
        ));

        add("pheromosa", new VGCSet(
            "pheromosa", "Beast Boost Speed",
            "Naive", "Beast Boost", "Life Orb",
            perfect(), evs(0, 252, 0, 4, 0, 252),
            List.of("Close Combat", "U-turn", "Ice Beam", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Fire", "Whimsicott",
            "Beast Boost = +Spe por KO. CC + U-turn + Ice Beam cobertura."
        ));

        add("xurkitree", new VGCSet(
            "xurkitree", "Beast Boost Special",
            "Timid", "Beast Boost", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Thunderbolt", "Energy Ball", "Dazzling Gleam", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ground", "Whimsicott",
            "Beast Boost = +SpA por KO. Thunderbolt + Energy Ball cobertura."
        ));

        add("celesteela", new VGCSet(
            "celesteela", "Beast Boost Wall",
            "Careful", "Beast Boost", "Leftovers",
            perfect(), evs(252, 0, 4, 0, 252, 0),
            List.of("Heavy Slam", "Flamethrower", "Leech Seed", "Protect"),
            "Wall", "standard",
            true, false, false, false, false,
            "Electric", "Garchomp",
            "Beast Boost = +Def por KO. Heavy Slam STAB. Leech Seed sustain."
        ));

        add("guzzlord", new VGCSet(
            "guzzlord", "Beast Boost HP",
            "Brave", "Beast Boost", "Assault Vest",
            trPhysical(), evs(252, 252, 0, 0, 4, 0),
            List.of("Crunch", "Dragon Claw", "Heavy Slam", "Fire Blast"),
            "Attacker", "trick_room",
            false, false, false, false, false,
            "Fairy", "Porygon2",
            "0 Spe para TR. Beast Boost = +HP por KO. Crunch + Dragon Claw STAB."
        ));

        add("naganadel", new VGCSet(
            "naganadel", "Beast Boost Sweeper",
            "Timid", "Beast Boost", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Sludge Bomb", "Dragon Pulse", "Nasty Plot", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ground", "Whimsicott",
            "Beast Boost = +SpA por KO. Nasty Plot + Beast Boost = snowball."
        ));

        add("zacian", new VGCSet(
            "zacian", "Intrepid Sword",
            "Jolly", "Intrepid Sword", "Rusted Sword",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Behemoth Blade", "Play Rough", "Close Combat", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Fairy", "Whimsicott",
            "Intrepid Sword = +Atk al entrar. Behemoth Blade = daño x2 a Dynamax."
        ));

        add("zamazenta", new VGCSet(
            "zamazenta", "Dauntless Shield",
            "Jolly", "Dauntless Shield", "Rusted Shield",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Behemoth Bash", "Close Combat", "Crunch", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Fighting", "Whimsicott",
            "Dauntless Shield = +Def al entrar. Behemoth Bash = daño x2 a Dynamax."
        ));

        add("eternatus", new VGCSet(
            "eternatus", "Pressure Special",
            "Timid", "Pressure", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Dynamax Cannon", "Sludge Bomb", "Flamethrower", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ground", "Whimsicott",
            "Dynamax Cannon = daño x2 a Dynamax. Sludge Bomb + Flamethrower cobertura."
        ));

        add("calyrex-ice", new VGCSet(
            "calyrex-ice", "TR As One",
            "Brave", "As One", "Weakness Policy",
            trPhysical(), evs(252, 252, 0, 0, 4, 0),
            List.of("Glacial Lance", "High Horsepower", "Trick Room", "Protect"),
            "Attacker", "trick_room",
            true, false, false, true, false,
            "Steel", "Porygon2",
            "0 Spe para TR. As One = Unnerve + Chilling Neigh. Glacial Lance spread."
        ));

        add("calyrex-shadow", new VGCSet(
            "calyrex-shadow", "As One Special",
            "Timid", "As One", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Astral Barrage", "Psychic", "Nasty Plot", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ghost", "Whimsicott",
            "As One = Unnerve + Grim Neigh. Astral Barrage spread. Nasty Plot setup."
        ));

        add("kyogre", new VGCSet(
            "kyogre", "Drizzle Special",
            "Modest", "Drizzle", "Mystic Water",
            noAtk(), evs(252, 0, 0, 252, 4, 0),
            List.of("Water Spout", "Origin Pulse", "Ice Beam", "Protect"),
            "Attacker", "rain",
            true, false, false, false, false,
            "Electric", "Kingdra",
            "Drizzle = lluvia permanente. Water Spout 150 BP con HP alto."
        ));

        add("groudon", new VGCSet(
            "groudon", "Drought Physical",
            "Adamant", "Drought", "Life Orb",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Precipice Blades", "Fire Punch", "Rock Slide", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Grass", "Venusaur",
            "Drought = sol permanente. Precipice Blades spread. Fire Punch boost."
        ));

        add("rayquaza", new VGCSet(
            "rayquaza", "Air Lock Mixed",
            "Naive", "Air Lock", "Life Orb",
            perfect(), evs(0, 252, 0, 4, 0, 252),
            List.of("Dragon Ascent", "Draco Meteor", "Extreme Speed", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Flying", "Whimsicott",
            "Air Lock = ignora clima. Dragon Ascent + Draco Meteor = mixed nuke."
        ));

        add("dialga", new VGCSet(
            "dialga", "Pressure Special",
            "Modest", "Pressure", "Adamant Orb",
            noAtk(), evs(252, 0, 0, 252, 4, 0),
            List.of("Draco Meteor", "Flash Cannon", "Thunderbolt", "Protect"),
            "Attacker", "trick_room",
            true, false, false, false, false,
            "Fairy", "Porygon2",
            "Pressure drena PP. Draco Meteor + Flash Cannon STAB. Adamant Orb boost."
        ));

        add("palkia", new VGCSet(
            "palkia", "Pressure Special",
            "Timid", "Pressure", "Lustrous Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Spacial Rend", "Hydro Pump", "Thunderbolt", "Protect"),
            "Attacker", "rain",
            true, false, false, false, false,
            "Electric", "Pelipper",
            "Spacial Rend + Hydro Pump STAB. Lustrous Orb boost."
        ));

        add("giratina-origin", new VGCSet(
            "giratina-origin", "Levitate Wall",
            "Sassy", "Levitate", "Griseous Orb",
            trSpecial(), evs(252, 0, 4, 0, 252, 0),
            List.of("Shadow Force", "Dragon Pulse", "Will-O-Wisp", "Protect"),
            "Wall", "trick_room",
            true, false, false, false, false,
            "Fairy", "Porygon2",
            "0 Spe para TR. Levitate = inmune Ground. Shadow Force ignora Protect."
        ));

        add("reshiram", new VGCSet(
            "reshiram", "Turboblaze Special",
            "Modest", "Turboblaze", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Blue Flare", "Draco Meteor", "Earth Power", "Protect"),
            "Attacker", "sun",
            true, false, false, false, false,
            "Ground", "Torkoal",
            "Turboblaze = ignora habilidades. Blue Flare 130 BP STAB."
        ));

        add("zekrom", new VGCSet(
            "zekrom", "Teravolt Physical",
            "Adamant", "Teravolt", "Life Orb",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Bolt Strike", "Dragon Claw", "Crunch", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Ground", "Whimsicott",
            "Teravolt = ignora habilidades. Bolt Strike 130 BP STAB."
        ));

        add("kyurem-white", new VGCSet(
            "kyurem-white", "Turboblaze Special",
            "Modest", "Turboblaze", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Ice Burn", "Draco Meteor", "Earth Power", "Protect"),
            "Attacker", "snow",
            true, false, false, false, false,
            "Fire", "Ninetales-Alola",
            "Turboblaze = ignora habilidades. Ice Burn 140 BP STAB."
        ));

        add("kyurem-black", new VGCSet(
            "kyurem-black", "Teravolt Physical",
            "Adamant", "Teravolt", "Life Orb",
            perfect(), evs(0, 252, 0, 0, 4, 252),
            List.of("Freeze Shock", "Dragon Claw", "Fusion Bolt", "Protect"),
            "Attacker", "snow",
            true, false, false, false, false,
            "Fire", "Ninetales-Alola",
            "Teravolt = ignora habilidades. Freeze Shock 140 BP STAB."
        ));

        add("xerneas", new VGCSet(
            "xerneas", "Fairy Aura Geomancy",
            "Timid", "Fairy Aura", "Power Herb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Moonblast", "Geomancy", "Dazzling Gleam", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Steel", "Whimsicott",
            "Geomancy + Power Herb = +2 SpA/SpD/Spe inmediato. Moonblast nuke."
        ));

        add("yveltal", new VGCSet(
            "yveltal", "Dark Aura Special",
            "Timid", "Dark Aura", "Life Orb",
            noAtk(), evs(0, 0, 0, 252, 4, 252),
            List.of("Dark Pulse", "Oblivion Wing", "Hurricane", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Fairy", "Whimsicott",
            "Dark Aura = boost Dark. Oblivion Wing cura 75% daño. Hurricane STAB."
        ));

        add("zygarde", new VGCSet(
            "zygarde", "Power Construct",
            "Adamant", "Power Construct", "Leftovers",
            perfect(), evs(252, 252, 0, 0, 4, 0),
            List.of("Thousand Arrows", "Dragon Dance", "Extreme Speed", "Protect"),
            "Attacker", "standard",
            true, false, false, false, false,
            "Fairy", "Whimsicott",
            "Power Construct = forma Complete con HP bajo. Thousand Arrows pega aéreos."
        ));

        add("necrozma-dusk", new VGCSet(
            "necrozma-dusk", "Prism Armor",
            "Brave", "Prism Armor", "Weakness Policy",
            trPhysical(), evs(252, 252, 0, 0, 4, 0),
            List.of("Sunsteel Strike", "Photon Geyser", "Trick Room", "Protect"),
            "Attacker", "trick_room",
            true, false, false, true, false,
            "Ghost", "Porygon2",
            "0 Spe para TR. Prism Armor reduce daño SE. Sunsteel Strike ignora habilidades."
        ));

        add("necrozma-dawn", new VGCSet(
            "necrozma-dawn", "Prism Armor Special",
            "Quiet", "Prism Armor", "Life Orb",
            trSpecial(), evs(252, 0, 0, 252, 4, 0),
            List.of("Moongeist Beam", "Photon Geyser", "Trick Room", "Protect"),
            "Attacker", "trick_room",
            true, false, false, true, false,
            "Dark", "Porygon2",
            "0 Spe para TR. Moongeist Beam ignora habilidades. Photon Geyser adaptativo."
        ));

        add("solgaleo", new VGCSet(
            "solgaleo", "Full Metal Body",
            "Brave", "Full Metal Body", "Life Orb",
            trPhysical(), evs(252, 252, 0, 0, 4, 0),
            List.of("Sunsteel Strike", "Zen Headbutt", "Flare Blitz", "Protect"),
            "Attacker", "trick_room",
            true, false, false, false, false,
            "Fire", "Porygon2",
            "0 Spe para TR. Full Metal Body = inmune a stat drops. Sunsteel Strike."
        ));

        add("lunala", new VGCSet(
            "lunala", "Shadow Shield",
            "Quiet", "Shadow Shield", "Life Orb",
            trSpecial(), evs(252, 0, 0, 252, 4, 0),
            List.of("Moongeist Beam", "Psychic", "Trick Room", "Protect"),
            "Attacker", "trick_room",
            true, false, false, true, false,
            "Dark", "Porygon2",
            "0 Spe para TR. Shadow Shield = Multiscale. Moongeist Beam STAB."
        ));
    }

    private static void add(String species, VGCSet set) {
        DATABASE.computeIfAbsent(species, k -> new ArrayList<>()).add(set);
    }

    /**
     * Get all VGC sets for a species.
     */
    public static List<VGCSet> getSets(String speciesId) {
        return DATABASE.getOrDefault(speciesId.toLowerCase(), List.of());
    }

    /**
     * Get sets by role.
     */
    public static List<VGCSet> getSetsByRole(String role) {
        List<VGCSet> result = new ArrayList<>();
        for (List<VGCSet> sets : DATABASE.values()) {
            for (VGCSet set : sets) {
                if (set.role().equals(role)) result.add(set);
            }
        }
        return result;
    }

    /**
     * Get sets by archetype.
     */
    public static List<VGCSet> getSetsByArchetype(String archetype) {
        List<VGCSet> result = new ArrayList<>();
        for (List<VGCSet> sets : DATABASE.values()) {
            for (VGCSet set : sets) {
                if (set.archetype().equals(archetype)) result.add(set);
            }
        }
        return result;
    }

    /**
     * Get recommended partners for a species.
     */
    public static List<String> getPartners(String speciesId) {
        return getSets(speciesId).stream()
            .map(VGCSet::partner)
            .filter(p -> p != null && !p.isEmpty())
            .distinct()
            .toList();
    }

    /**
     * Check if species has VGC sets.
     */
    public static boolean hasSets(String speciesId) {
        return DATABASE.containsKey(speciesId.toLowerCase());
    }

    /**
     * Get all species.
     */
    public static Set<String> getAllSpecies() {
        return DATABASE.keySet();
    }

    /**
     * Get all roles.
     */
    public static List<String> getAllRoles() {
        return List.of("Support", "Redirector", "Speed Control", "Attacker", "Wall");
    }

    /**
     * Get all archetypes.
     */
    public static List<String> getAllArchetypes() {
        return List.of("standard", "trick_room", "tailwind", "rain", "sun", "sand", "snow", "psy_spam");
    }
}
