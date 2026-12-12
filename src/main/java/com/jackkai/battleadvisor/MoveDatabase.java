package com.jackkai.battleadvisor;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Small local move dictionary used for the tactical engine and for resolving
 * moves that appear as already-translated text in Cobblemon's battle log.
 *
 * <p>Player moves are normally read from Cobblemon directly, so this table only
 * needs to be complete enough for the bundled competitive sets and for common
 * battle-log messages. New entries can be appended without touching the
 * engine.</p>
 */
public final class MoveDatabase {
    private static final Map<String, MoveData> BY_ID = new LinkedHashMap<>();
    private static final List<MoveData> ALL = new ArrayList<>();
    private static final List<AliasEntry> ALIASES = new ArrayList<>();

    static {
        // Fairy
        add(MoveData.special("moonblast", "Moonblast", "Fuerza Lunar", PokemonType.FAIRY, 95, 100, 0));
        add(MoveData.special("dazzlinggleam", "Dazzling Gleam", "Brillo Mágico", PokemonType.FAIRY, 80, 100, 0));
        add(MoveData.physical("playrough", "Play Rough", "Carantoña", PokemonType.FAIRY, 90, 90, 0));
        add(MoveData.status("geomancy", "Geomancy", "Geocontrol", PokemonType.FAIRY));

        // Normal / utility
        add(MoveData.status("encore", "Encore", "Otra Vez", PokemonType.NORMAL));
        add(MoveData.status("substitute", "Substitute", "Sustituto", PokemonType.NORMAL));
        add(MoveData.status("swordsdance", "Swords Dance", "Danza Espada", PokemonType.NORMAL));
        add(MoveData.status("dragondance", "Dragon Dance", "Danza Dragón", PokemonType.DRAGON));
        add(MoveData.status("curse", "Curse", "Maldición", PokemonType.GHOST));
        add(MoveData.status("rest", "Rest", "Descanso", PokemonType.PSYCHIC));
        add(MoveData.status("calmmind", "Calm Mind", "Paz Mental", PokemonType.PSYCHIC));
        add(MoveData.status("nastyplot", "Nasty Plot", "Maquinación", PokemonType.DARK));
        add(MoveData.status("recover", "Recover", "Recuperación", PokemonType.NORMAL));
        add(MoveData.status("softboiled", "Soft-Boiled", "Amortiguador", PokemonType.NORMAL));
        add(MoveData.status("roost", "Roost", "Respiro", PokemonType.FLYING));
        add(MoveData.status("slackoff", "Slack Off", "Pereza", PokemonType.NORMAL));
        add(MoveData.status("wish", "Wish", "Deseo", PokemonType.NORMAL));
        add(MoveData.status("protect", "Protect", "Protección", PokemonType.NORMAL));
        add(MoveData.status("taunt", "Taunt", "Mofa", PokemonType.DARK));
        add(MoveData.status("haze", "Haze", "Niebla", PokemonType.ICE));
        add(MoveData.status("defog", "Defog", "Despejar", PokemonType.FLYING));
        add(MoveData.status("reflect", "Reflect", "Reflejo", PokemonType.PSYCHIC));
        add(MoveData.status("lightscreen", "Light Screen", "Pantalla de Luz", PokemonType.PSYCHIC));
        add(MoveData.status("auroraveil", "Aurora Veil", "Velo Aurora", PokemonType.ICE));
        add(MoveData.status("tailwind", "Tailwind", "Viento Afín", PokemonType.FLYING));
        add(MoveData.status("trickroom", "Trick Room", "Espacio Raro", PokemonType.PSYCHIC));
        add(MoveData.status("raindance", "Rain Dance", "Danza Lluvia", PokemonType.WATER));
        add(MoveData.status("sunnyday", "Sunny Day", "Día Soleado", PokemonType.FIRE));
        add(MoveData.status("sandstorm", "Sandstorm", "Tormenta Arena", PokemonType.ROCK));
        add(MoveData.status("snowscape", "Snowscape", "Nevada", PokemonType.ICE));
        add(MoveData.status("whirlwind", "Whirlwind", "Remolino", PokemonType.NORMAL));
        add(MoveData.status("roar", "Roar", "Rugido", PokemonType.NORMAL));
        add(MoveData.status("moonlight", "Moonlight", "Luz Lunar", PokemonType.FAIRY));
        add(MoveData.status("synthesis", "Synthesis", "Síntesis", PokemonType.GRASS));
        add(MoveData.status("morningsun", "Morning Sun", "Sol Matinal", PokemonType.NORMAL));
        add(MoveData.status("irondefense", "Iron Defense", "Defensa Férrea", PokemonType.STEEL));
        add(MoveData.status("bulkup", "Bulk Up", "Corpulencia", PokemonType.FIGHTING));
        add(MoveData.physical("rapidspin", "Rapid Spin", "Giro Rápido", PokemonType.NORMAL, 50, 100, 0));
        add(MoveData.physical("doubleedge", "Double-Edge", "Doble Filo", PokemonType.NORMAL, 120, 100, 0));
        add(MoveData.physical("extremespeed", "Extreme Speed", "Velocidad Extrema", PokemonType.NORMAL, 80, 100, 2));
        add(MoveData.physical("fakeout", "Fake Out", "Sorpresa", PokemonType.NORMAL, 40, 100, 3));
        add(MoveData.physical("facade", "Facade", "Fachada", PokemonType.NORMAL, 70, 100, 0));
        add(MoveData.physical("bodyslam", "Body Slam", "Golpe Cuerpo", PokemonType.NORMAL, 85, 100, 0));
        add(MoveData.physical("seismictoss", "Seismic Toss", "Golpe Sísmico", PokemonType.NORMAL, 100, 100, 0));
        add(MoveData.physical("bodypress", "Body Press", "Plancha Corporal", PokemonType.FIGHTING, 80, 100, 0));

        // Dragon
        add(MoveData.physical("dragonclaw", "Dragon Claw", "Garra Dragón", PokemonType.DRAGON, 80, 100, 0));
        add(MoveData.physical("outrage", "Outrage", "Enfado", PokemonType.DRAGON, 120, 100, 0));
        add(MoveData.physical("dragontail", "Dragon Tail", "Cola Dragón", PokemonType.DRAGON, 60, 90, -6));
        add(MoveData.physical("dragondarts", "Dragon Darts", "Dardos Dragón", PokemonType.DRAGON, 50, 100, 0));
        add(MoveData.physical("scaleshot", "Scale Shot", "Ráfaga Escamas", PokemonType.DRAGON, 25, 90, 0));
        add(MoveData.special("dracometeor", "Draco Meteor", "Cometa Draco", PokemonType.DRAGON, 130, 90, 0));
        add(MoveData.special("dynamaxcannon", "Dynamax Cannon", "Cañón Dinamax", PokemonType.DRAGON, 100, 100, 0));

        // Ground / Rock / Steel
        add(MoveData.physical("earthquake", "Earthquake", "Terremoto", PokemonType.GROUND, 100, 100, 0));
        add(MoveData.special("earthpower", "Earth Power", "Tierra Viva", PokemonType.GROUND, 90, 100, 0));
        add(MoveData.physical("precipiceblades", "Precipice Blades", "Filo del Abismo", PokemonType.GROUND, 120, 85, 0));
        add(MoveData.status("spikes", "Spikes", "Púas", PokemonType.GROUND));
        add(MoveData.status("stealthrock", "Stealth Rock", "Trampa Rocas", PokemonType.ROCK));
        add(MoveData.status("saltcure", "Salt Cure", "Salazón", PokemonType.ROCK));
        add(MoveData.physical("rockslide", "Rock Slide", "Avalancha", PokemonType.ROCK, 75, 90, 0));
        add(MoveData.physical("stoneedge", "Stone Edge", "Roca Afilada", PokemonType.ROCK, 100, 80, 0));
        add(MoveData.special("powergem", "Power Gem", "Joya de Luz", PokemonType.ROCK, 80, 100, 0));
        add(MoveData.special("meteorbeam", "Meteor Beam", "Rayo Meteoro", PokemonType.ROCK, 120, 90, 0));
        add(MoveData.physical("ironhead", "Iron Head", "Cabeza de Hierro", PokemonType.STEEL, 80, 100, 0));
        add(MoveData.physical("bulletpunch", "Bullet Punch", "Puño Bala", PokemonType.STEEL, 40, 100, 1));
        add(MoveData.physical("gyroball", "Gyro Ball", "Bola Giro", PokemonType.STEEL, 80, 100, 0));
        add(MoveData.physical("smartstrike", "Smart Strike", "Ferropuya", PokemonType.STEEL, 70, 100, 0));
        add(MoveData.special("flashcannon", "Flash Cannon", "Cañón Resplandor", PokemonType.STEEL, 80, 100, 0));
        add(MoveData.special("makeitrain", "Make It Rain", "Fiebre Dorada", PokemonType.STEEL, 120, 100, 0));
        add(MoveData.physical("gigatonhammer", "Gigaton Hammer", "Martillo Colosal", PokemonType.STEEL, 160, 100, 0));
        add(MoveData.physical("behemothblade", "Behemoth Blade", "Filo Supremo", PokemonType.STEEL, 100, 100, 0));

        // Fire
        add(MoveData.special("flamethrower", "Flamethrower", "Lanzallamas", PokemonType.FIRE, 90, 100, 0));
        add(MoveData.special("fireblast", "Fire Blast", "Llamarada", PokemonType.FIRE, 110, 85, 0));
        add(MoveData.physical("firepunch", "Fire Punch", "Puño Fuego", PokemonType.FIRE, 75, 100, 0));
        add(MoveData.physical("firefang", "Fire Fang", "Colmillo Ígneo", PokemonType.FIRE, 65, 95, 0));
        add(MoveData.physical("flareblitz", "Flare Blitz", "Envite Ígneo", PokemonType.FIRE, 120, 100, 0));
        add(MoveData.status("willowisp", "Will-O-Wisp", "Fuego Fatuo", PokemonType.FIRE));

        // Water / Ice
        add(MoveData.special("scald", "Scald", "Escaldar", PokemonType.WATER, 80, 100, 0));
        add(MoveData.special("surf", "Surf", "Surf", PokemonType.WATER, 90, 100, 0));
        add(MoveData.special("hydropump", "Hydro Pump", "Hidrobomba", PokemonType.WATER, 110, 80, 0));
        add(MoveData.special("originpulse", "Origin Pulse", "Pulso Primigenio", PokemonType.WATER, 110, 85, 0));
        add(MoveData.special("waterspout", "Water Spout", "Salpicar", PokemonType.WATER, 150, 100, 0));
        add(MoveData.physical("flipturn", "Flip Turn", "Viraje", PokemonType.WATER, 60, 100, 0));
        add(MoveData.physical("aquajet", "Aqua Jet", "Acua Jet", PokemonType.WATER, 40, 100, 1));
        add(MoveData.special("icebeam", "Ice Beam", "Rayo Hielo", PokemonType.ICE, 90, 100, 0));
        add(MoveData.physical("icepunch", "Ice Punch", "Puño Hielo", PokemonType.ICE, 75, 100, 0));
        add(MoveData.physical("iceshard", "Ice Shard", "Esquirla Helada", PokemonType.ICE, 40, 100, 1));
        add(MoveData.physical("icespinner", "Ice Spinner", "Pirueta Helada", PokemonType.ICE, 80, 100, 0));
        add(MoveData.special("freezedry", "Freeze-Dry", "Liofilización", PokemonType.ICE, 70, 100, 0));

        // Electric / Grass
        add(MoveData.special("thunderbolt", "Thunderbolt", "Rayo", PokemonType.ELECTRIC, 90, 100, 0));
        add(MoveData.special("thunder", "Thunder", "Trueno", PokemonType.ELECTRIC, 110, 70, 0));
        add(MoveData.special("voltswitch", "Volt Switch", "Voltiocambio", PokemonType.ELECTRIC, 70, 100, 0));
        add(MoveData.physical("thunderpunch", "Thunder Punch", "Puño Trueno", PokemonType.ELECTRIC, 75, 100, 0));
        add(MoveData.special("thunderclap", "Thunderclap", "Fulgurapodo", PokemonType.ELECTRIC, 85, 100, 1));
        add(MoveData.special("electrodrift", "Electro Drift", "Electroderrape", PokemonType.ELECTRIC, 100, 100, 0));
        add(MoveData.status("thunderwave", "Thunder Wave", "Onda Trueno", PokemonType.ELECTRIC));
        add(MoveData.status("hypnosis", "Hypnosis", "Hipnosis", PokemonType.PSYCHIC));
        add(MoveData.special("solarbeam", "Solar Beam", "Rayo Solar", PokemonType.GRASS, 120, 100, 0));
        add(MoveData.status("sleeppowder", "Sleep Powder", "Somnífero", PokemonType.GRASS));
        add(MoveData.status("spore", "Spore", "Espora", PokemonType.GRASS));
        add(MoveData.status("leechseed", "Leech Seed", "Drenadoras", PokemonType.GRASS));
        add(MoveData.status("stunspore", "Stun Spore", "Paralizador", PokemonType.GRASS));
        add(MoveData.status("aromatherapy", "Aromatherapy", "Aromaterapia", PokemonType.GRASS));
        add(MoveData.physical("leafblade", "Leaf Blade", "Hoja Afilada", PokemonType.GRASS, 90, 100, 0));
        add(MoveData.physical("powerwhip", "Power Whip", "Latigazo", PokemonType.GRASS, 120, 85, 0));
        add(MoveData.special("leafstorm", "Leaf Storm", "Lluevehojas", PokemonType.GRASS, 130, 90, 0));
        add(MoveData.special("energyball", "Energy Ball", "Energibola", PokemonType.GRASS, 90, 100, 0));
        add(MoveData.special("gigadrain", "Giga Drain", "Gigadrenado", PokemonType.GRASS, 75, 100, 0));
        add(MoveData.special("pollenpuff", "Pollen Puff", "Bola de Polen", PokemonType.BUG, 90, 100, 0));
        add(MoveData.status("ragepowder", "Rage Powder", "Polvo Ira", PokemonType.BUG));

        // Fighting / Poison / Bug / Ghost / Dark / Psychic
        add(MoveData.physical("closecombat", "Close Combat", "Combate Cercano", PokemonType.FIGHTING, 120, 100, 0));
        add(MoveData.physical("machpunch", "Mach Punch", "Ultrapuño", PokemonType.FIGHTING, 40, 100, 1));
        add(MoveData.physical("sacredsword", "Sacred Sword", "Espada Santa", PokemonType.FIGHTING, 90, 100, 0));
        add(MoveData.special("focusblast", "Focus Blast", "Onda Certera", PokemonType.FIGHTING, 120, 70, 0));
        add(MoveData.special("aurasphere", "Aura Sphere", "Esfera Aural", PokemonType.FIGHTING, 80, 100, 0));
        add(MoveData.status("toxicspikes", "Toxic Spikes", "Púas Tóxicas", PokemonType.POISON));
        add(MoveData.status("toxic", "Toxic", "Tóxico", PokemonType.POISON));
        add(MoveData.special("sludgebomb", "Sludge Bomb", "Bomba Lodo", PokemonType.POISON, 90, 100, 0));
        add(MoveData.special("clearsmog", "Clear Smog", "Humo Claro", PokemonType.POISON, 50, 100, 0));
        add(MoveData.physical("uturn", "U-turn", "Ida y Vuelta", PokemonType.BUG, 70, 100, 0));
        add(MoveData.status("partingshot", "Parting Shot", "Última Palabra", PokemonType.DARK));
        add(MoveData.physical("knockoff", "Knock Off", "Desarme", PokemonType.DARK, 65, 100, 0));
        add(MoveData.physical("suckerpunch", "Sucker Punch", "Golpe Bajo", PokemonType.DARK, 70, 100, 1));
        add(MoveData.physical("crunch", "Crunch", "Triturar", PokemonType.DARK, 80, 100, 0));
        add(MoveData.physical("wickedblow", "Wicked Blow", "Golpe Oscuro", PokemonType.DARK, 80, 100, 0));
        add(MoveData.special("darkpulse", "Dark Pulse", "Pulso Umbrío", PokemonType.DARK, 80, 100, 0));
        add(MoveData.physical("shadowsneak", "Shadow Sneak", "Sombra Vil", PokemonType.GHOST, 40, 100, 1));
        add(MoveData.physical("shadowclaw", "Shadow Claw", "Garra Umbría", PokemonType.GHOST, 70, 100, 0));
        add(MoveData.special("shadowball", "Shadow Ball", "Bola Sombra", PokemonType.GHOST, 80, 100, 0));
        add(MoveData.special("psychic", "Psychic", "Psíquico", PokemonType.PSYCHIC, 90, 100, 0));
        add(MoveData.special("psyshock", "Psyshock", "Psicocarga", PokemonType.PSYCHIC, 80, 100, 0));

        // Flying
        add(MoveData.physical("dragonascent", "Dragon Ascent", "Ascenso Draco", PokemonType.FLYING, 120, 100, 0));
        add(MoveData.physical("bravebird", "Brave Bird", "Pájaro Osado", PokemonType.FLYING, 120, 100, 0));
        add(MoveData.special("hurricane", "Hurricane", "Vendaval", PokemonType.FLYING, 110, 70, 0));
        add(MoveData.special("airslash", "Air Slash", "Tajo Aéreo", PokemonType.FLYING, 75, 95, 0));

        // Tera
        add(MoveData.special("terablast", "Tera Blast", "Teraexplosión", PokemonType.NORMAL, 80, 100, 0));

        ALL.sort(Comparator.comparingInt((MoveData move) -> move.displayName().length()).reversed());
        loadGenerated();
    }

    private static void loadGenerated() {
        try (InputStream input = MoveDatabase.class.getResourceAsStream("/assets/battleadvisor/data/move_data.json")) {
            if (input == null) {
                return;
            }
            JsonArray generated = new Gson().fromJson(
                new InputStreamReader(input, StandardCharsets.UTF_8), JsonArray.class);
            for (JsonElement element : generated) {
                JsonObject json = element.getAsJsonObject();
                String id = json.get("id").getAsString();
                if (BY_ID.containsKey(id)) {
                    continue;
                }
                String display = json.get("displayName").getAsString();
                String displayEs = json.has("displayNameEs") ? json.get("displayNameEs").getAsString() : display;
                PokemonType type = PokemonType.fromId(json.get("type").getAsString());
                MoveData.Category category = MoveData.Category.valueOf(json.get("category").getAsString());
                add(new MoveData(
                    id,
                    display,
                    displayEs,
                    type,
                    category,
                    json.get("power").getAsInt(),
                    json.get("accuracy").getAsInt(),
                    json.get("priority").getAsInt(),
                    List.of(display)
                ));
            }
        } catch (Exception ignored) {
            // The hand-written fallback remains available if optional data is corrupt.
        }
    }

    private MoveDatabase() {
    }

    private static void add(MoveData move) {
        BY_ID.put(move.id(), move);
        ALL.add(move);
        ALIASES.add(new AliasEntry(move, TextUtils.normalize(move.displayName())));
        ALIASES.add(new AliasEntry(move, TextUtils.normalize(move.displayNameEs())));
        ALIASES.add(new AliasEntry(move, move.id()));
        for (String alias : move.aliases()) {
            ALIASES.add(new AliasEntry(move, TextUtils.normalize(alias)));
        }
        ALIASES.sort(Comparator.comparingInt((AliasEntry entry) -> entry.key().length()).reversed());
    }

    public static MoveData get(String id) {
        if (id == null) {
            return null;
        }
        String key = TextUtils.normalize(id);
        if (key.isEmpty()) {
            return null;
        }
        MoveData direct = BY_ID.get(key);
        if (direct != null) {
            return direct;
        }
        // Exact localized alias: "Tajo Aéreo" -> Air Slash. This is deliberately
        // an equality check; findInText() is the substring-based fallback.
        for (AliasEntry entry : ALIASES) {
            if (entry.key().equals(key)) {
                return entry.move();
            }
        }
        return null;
    }

    /**
     * Finds a move whose localized name occurs inside the given text. The
     * longest alias wins, so "Rayo Hielo" is preferred over "Rayo".
     */
    public static MoveData findInText(String text) {
        String normalized = TextUtils.normalize(text);
        if (normalized.isEmpty()) {
            return null;
        }
        for (AliasEntry entry : ALIASES) {
            if (entry.key().length() >= 4 && normalized.contains(entry.key())) {
                return entry.move();
            }
        }
        return null;
    }

    public static List<MoveData> all() {
        return List.copyOf(ALL);
    }

    private record AliasEntry(MoveData move, String key) {
    }
}
