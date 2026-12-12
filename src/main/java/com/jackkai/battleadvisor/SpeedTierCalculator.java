package com.jackkai.battleadvisor;

import java.util.*;

/**
 * Dynamic speed tier calculator for professional play.
 * Calculates ACTUAL speed with all modifiers: items, abilities, field, boosts, status.
 * This is what separates tournament players from casuals.
 */
public final class SpeedTierCalculator {
    private SpeedTierCalculator() {}

    public record SpeedInfo(
        int baseSpeed,
        int withScarf,
        int withTailwind,
        int withScarfAndTailwind,
        int withBoost1,
        int withBoost2,
        int withBoost3,
        int withParalysis,
        int underTrickRoom,
        String tierName,
        List<String> outspeedGuaranteed,
        List<String> outspeedWithScarf,
        List<String> outspeedWithTailwind,
        List<String> outspeedWithBoost1,
        List<String> outspeedWithBoost2,
        List<String> outspedByBase,
        List<String> outspedByScarf,
        String recommendation
    ) {}

    // Base speed tiers for common Pokemon (level 100, 31 IV, 0 EV, neutral nature)
    private static final Map<String, Integer> BASE_SPEEDS = new HashMap<>();
    static {
        // Format: species -> base speed stat
        BASE_SPEEDS.put("dragapult", 142);
        BASE_SPEEDS.put("weavile", 125);
        BASE_SPEEDS.put("meowscarada", 123);
        BASE_SPEEDS.put("kartana", 109);
        BASE_SPEEDS.put("pheromosa", 151);
        BASE_SPEEDS.put("garchomp", 102);
        BASE_SPEEDS.put("salamence", 100);
        BASE_SPEEDS.put("volcarona", 100);
        BASE_SPEEDS.put("charizard", 100);
        BASE_SPEEDS.put("hydreigon", 98);
        BASE_SPEEDS.put("infernape", 108);
        BASE_SPEEDS.put("gengar", 110);
        BASE_SPEEDS.put("lucario", 90);
        BASE_SPEEDS.put("dragonite", 80);
        BASE_SPEEDS.put("mamoswine", 80);
        BASE_SPEEDS.put("gyarados", 81);
        BASE_SPEEDS.put("heatran", 77);
        BASE_SPEEDS.put("bisharp", 70);
        BASE_SPEEDS.put("tyranitar", 61);
        BASE_SPEEDS.put("breloom", 70);
        BASE_SPEEDS.put("scizor", 65);
        BASE_SPEEDS.put("incineroar", 60);
        BASE_SPEEDS.put("rillaboom", 85);
        BASE_SPEEDS.put("swampert", 60);
        BASE_SPEEDS.put("amoonguss", 30);
        BASE_SPEEDS.put("dusclops", 25);
        BASE_SPEEDS.put("slowbro", 30);
        BASE_SPEEDS.put("torkoal", 20);
        BASE_SPEEDS.put("ferrothorn", 20);
        BASE_SPEEDS.put("conkeldurr", 45);
        BASE_SPEEDS.put("dusknoir", 45);
        BASE_SPEEDS.put("cofagrigus", 30);
        BASE_SPEEDS.put("shuckle", 5);
        BASE_SPEEDS.put("munchlax", 5);
        BASE_SPEEDS.put("snorlax", 30);
        BASE_SPEEDS.put("kingdra", 85);
        BASE_SPEEDS.put("ludicolo", 70);
        BASE_SPEEDS.put("venusaur", 80);
        BASE_SPEEDS.put("excadrill", 88);
        BASE_SPEEDS.put("sandslash-alola", 65);
        BASE_SPEEDS.put("ninetales-alola", 109);
        BASE_SPEEDS.put("pelipper", 65);
        BASE_SPEEDS.put("whimsicott", 116);
        BASE_SPEEDS.put("tornadus", 111);
        BASE_SPEEDS.put("tornadus-therian", 121);
        BASE_SPEEDS.put("thundurus", 111);
        BASE_SPEEDS.put("thundurus-therian", 101);
        BASE_SPEEDS.put("landorus", 101);
        BASE_SPEEDS.put("landorus-therian", 91);
        BASE_SPEEDS.put("enamorus", 106);
        BASE_SPEEDS.put("enamorus-therian", 46);
        BASE_SPEEDS.put("tapu-koko", 130);
        BASE_SPEEDS.put("tapu-lele", 95);
        BASE_SPEEDS.put("tapu-fini", 85);
        BASE_SPEEDS.put("tapu-bulu", 75);
        BASE_SPEEDS.put("flutter-mane", 135);
        BASE_SPEEDS.put("iron-hands", 50);
        BASE_SPEEDS.put("iron-bundle", 136);
        BASE_SPEEDS.put("iron-valiant", 116);
        BASE_SPEEDS.put("roaring-moon", 119);
        BASE_SPEEDS.put("great-tusk", 87);
        BASE_SPEEDS.put("chi-yu", 100);
        BASE_SPEEDS.put("chien-pao", 120);
        BASE_SPEEDS.put("ting-lu", 45);
        BASE_SPEEDS.put("wo-chien", 70);
        BASE_SPEEDS.put("urshifu-rapid", 97);
        BASE_SPEEDS.put("urshifu-single", 97);
        BASE_SPEEDS.put("calyrex-ice", 50);
        BASE_SPEEDS.put("calyrex-shadow", 150);
        BASE_SPEEDS.put("zacian", 138);
        BASE_SPEEDS.put("zamazenta", 128);
        BASE_SPEEDS.put("eternatus", 130);
        BASE_SPEEDS.put("kyogre", 90);
        BASE_SPEEDS.put("groudon", 90);
        BASE_SPEEDS.put("rayquaza", 95);
        BASE_SPEEDS.put("dialga", 90);
        BASE_SPEEDS.put("palkia", 100);
        BASE_SPEEDS.put("giratina-origin", 90);
        BASE_SPEEDS.put("reshiram", 90);
        BASE_SPEEDS.put("zekrom", 90);
        BASE_SPEEDS.put("kyurem-white", 95);
        BASE_SPEEDS.put("kyurem-black", 95);
        BASE_SPEEDS.put("xerneas", 99);
        BASE_SPEEDS.put("yveltal", 99);
        BASE_SPEEDS.put("zygarde", 85);
        BASE_SPEEDS.put("necrozma-dusk", 79);
        BASE_SPEEDS.put("necrozma-dawn", 79);
        BASE_SPEEDS.put("solgaleo", 97);
        BASE_SPEEDS.put("lunala", 97);
        BASE_SPEEDS.put("nihilego", 103);
        BASE_SPEEDS.put("buzzwole", 79);
        BASE_SPEEDS.put("xurkitree", 83);
        BASE_SPEEDS.put("celesteela", 61);
        BASE_SPEEDS.put("guzzlord", 43);
        BASE_SPEEDS.put("naganadel", 121);
        BASE_SPEEDS.put("kingambit", 50);
        BASE_SPEEDS.put("annihilape", 90);
        BASE_SPEEDS.put("maushold", 111);
        BASE_SPEEDS.put("garganacl", 35);
        BASE_SPEEDS.put("dondozo", 35);
        BASE_SPEEDS.put("tatsugiri", 82);
        BASE_SPEEDS.put("baxcalibur", 87);
        BASE_SPEEDS.put("skeledirge", 66);
        BASE_SPEEDS.put("quaquaval", 85);
        BASE_SPEEDS.put("palafin", 100);
        BASE_SPEEDS.put("goldengo", 84);
        BASE_SPEEDS.put("mimikyu", 96);
        BASE_SPEEDS.put("ceruledge", 85);
        BASE_SPEEDS.put("rotom-wash", 86);
        BASE_SPEEDS.put("kommo-o", 85);
        BASE_SPEEDS.put("corviknight", 67);
        BASE_SPEEDS.put("toxapex", 35);
        BASE_SPEEDS.put("blissey", 55);
        BASE_SPEEDS.put("porygon2", 60);
        BASE_SPEEDS.put("cresselia", 85);
        BASE_SPEEDS.put("rhyperior", 40);
        BASE_SPEEDS.put("escavalier", 20);
        BASE_SPEEDS.put("reuniclus", 30);
        BASE_SPEEDS.put("clefairy", 35);
        BASE_SPEEDS.put("togekiss", 80);
        BASE_SPEEDS.put("talonflame", 126);
        BASE_SPEEDS.put("indeedee-f", 65);
        BASE_SPEEDS.put("indeedee", 85);
        BASE_SPEEDS.put("farigiraf", 60);
        BASE_SPEEDS.put("glimmora", 86);
        BASE_SPEEDS.put("gastrodon", 39);
        BASE_SPEEDS.put("sableye", 50);
        BASE_SPEEDS.put("grimmsnarl", 60);
        BASE_SPEEDS.put("hitmontop", 70);
        BASE_SPEEDS.put("slowking-galar", 30);
    }

    /**
     * Calculate complete speed information for a Pokemon.
     */
    public static SpeedInfo calculate(PokemonView pokemon) {
        return calculate(pokemon, null);
    }

    /**
     * Calculate speed info with battle conditions.
     */
    public static SpeedInfo calculate(PokemonView pokemon, BattleConditions conditions) {
        int baseSpeed = pokemon.speed();

        // Apply item modifiers
        boolean hasScarf = ItemDatabase.is(pokemon.itemId(), "choicescarf");
        int withScarf = hasScarf ? (int) (baseSpeed * 1.5) : baseSpeed;

        // Apply ability modifiers
        String ability = pokemon.ability().toLowerCase().replace(' ', '_');
        boolean swiftSwim = ability.contains("swift_swim");
        boolean chlorophyll = ability.contains("chlorophyll");
        boolean sandRush = ability.contains("sand_rush");
        boolean slushRush = ability.contains("slush_rush");
        boolean protosynthesis = ability.contains("protosynthesis");
        boolean quarkDrive = ability.contains("quark_drive");

        // Weather speed boost
        boolean rainActive = conditions != null && conditions.weather() == BattleConditions.Weather.RAIN;
        boolean sunActive = conditions != null && conditions.weather() == BattleConditions.Weather.SUN;
        boolean sandActive = conditions != null && conditions.weather() == BattleConditions.Weather.SAND;
        boolean snowActive = conditions != null && conditions.weather() == BattleConditions.Weather.SNOW;

        int withAbility = baseSpeed;
        if ((swiftSwim && rainActive) || (chlorophyll && sunActive) ||
            (sandRush && sandActive) || (slushRush && snowActive)) {
            withAbility = baseSpeed * 2;
        }

        // Tailwind
        boolean tailwindActive = conditions != null && conditions.tailwindOnPlayer();
        int withTailwind = tailwindActive ? withAbility * 2 : withAbility;

        // Boosts
        int speBoost = pokemon.boosts().getOrDefault("spe", 0);
        int withBoost1 = (int) (baseSpeed * 1.5);
        int withBoost2 = baseSpeed * 2;
        int withBoost3 = (int) (baseSpeed * 2.5);

        // Paralysis
        boolean paralyzed = "par".equals(pokemon.status()) || "paralysis".equals(pokemon.status());
        int withParalysis = paralyzed ? baseSpeed / 2 : baseSpeed;

        // Trick Room
        boolean trickRoomActive = conditions != null && conditions.trickRoom();
        int underTrickRoom = trickRoomActive ? 1 : baseSpeed; // In TR, slower = better

        // Calculate outspeed lists
        List<String> outspeedBase = new ArrayList<>();
        List<String> outspeedScarf = new ArrayList<>();
        List<String> outspeedTailwind = new ArrayList<>();
        List<String> outspeedBoost1 = new ArrayList<>();
        List<String> outspeedBoost2 = new ArrayList<>();
        List<String> outspedByBase = new ArrayList<>();
        List<String> outspedByScarf = new ArrayList<>();

        for (var entry : BASE_SPEEDS.entrySet()) {
            String species = entry.getKey();
            int theirBase = entry.getValue();
            int theirScarf = (int) (theirBase * 1.5);

            if (baseSpeed > theirBase) outspeedBase.add(species);
            else outspedByBase.add(species);

            if (withScarf > theirBase) outspeedScarf.add(species);
            if (withTailwind > theirBase) outspeedTailwind.add(species);
            if (withBoost1 > theirBase) outspeedBoost1.add(species);
            if (withBoost2 > theirBase) outspeedBoost2.add(species);

            if (baseSpeed < theirScarf) outspedByScarf.add(species);
        }

        // Generate recommendation
        String recommendation = generateRecommendation(pokemon, baseSpeed, hasScarf,
            tailwindActive, trickRoomActive, speBoost, outspeedBase.size(), outspedByBase.size());

        // Tier name
        String tierName = getTierName(baseSpeed);

        return new SpeedInfo(
            baseSpeed,
            withScarf,
            withTailwind,
            hasScarf && tailwindActive ? withScarf * 2 : withScarf,
            withBoost1,
            withBoost2,
            withBoost3,
            withParalysis,
            underTrickRoom,
            tierName,
            outspeedBase,
            outspeedScarf,
            outspeedTailwind,
            outspeedBoost1,
            outspeedBoost2,
            outspedByBase,
            outspedByScarf,
            recommendation
        );
    }

    private static String getTierName(int speed) {
        if (speed >= 140) return "Tier S+ (Extremadamente rápido)";
        if (speed >= 120) return "Tier S (Muy rápido)";
        if (speed >= 100) return "Tier A (Rápido)";
        if (speed >= 80) return "Tier B (Promedio)";
        if (speed >= 60) return "Tier C (Lento)";
        if (speed >= 40) return "Tier D (Muy lento - TR)";
        return "Tier E (Mínimo - TR ideal)";
    }

    private static String generateRecommendation(PokemonView pokemon, int speed, boolean hasScarf,
                                                  boolean tailwind, boolean trickRoom, int boost,
                                                  int outspeedCount, int outspedByCount) {
        if (trickRoom) {
            if (speed <= 60) {
                return "✅ TR activo: Actúas PRIMERO contra casi todo. Aprovecha para atacar.";
            } else {
                return "⚠️ TR activo: Eres rápido para TR. Considera cambiar a un Pokémon más lento.";
            }
        }

        if (tailwind) {
            return "✅ Tailwind activo: Velocidad x2 = " + (speed * 2) + ". Outspeed a casi todo el meta.";
        }

        if (hasScarf) {
            return "✅ Scarf equipado: Velocidad = " + (int)(speed * 1.5) + ". " +
                   "Outspeed a base " + (int)(speed * 1.5 / 1.5) + " sin boosts.";
        }

        if (speed >= 130) {
            return "✅ Velocidad natural excelente. No necesitas speed control adicional.";
        } else if (speed >= 100) {
            return "💡 Velocidad buena. Con +1 o Tailwind outspeed a casi todo.";
        } else if (speed >= 80) {
            return "💡 Velocidad promedio. Considera Scarf o Tailwind para matchups rápidos.";
        } else if (speed >= 60) {
            return "⚠️ Velocidad baja. Necesitas Scarf, Tailwind, o Trick Room.";
        } else {
            return "🎯 Ideal para Trick Room. 0 Spe IV + naturaleza -Spe recomendado.";
        }
    }

    /**
     * Get speed tier comparison against a specific opponent.
     */
    public static String compareSpeed(PokemonView player, PokemonView opponent, BattleConditions conditions) {
        int playerSpeed = player.speedWithModifiers();
        int opponentSpeed = opponent.speedWithModifiers();

        // Apply field conditions
        if (conditions != null) {
            if (conditions.trickRoom()) {
                return playerSpeed < opponentSpeed ?
                    "✅ Actúas PRIMERO (TR)" : "❌ Actúas ÚLTIMO (TR)";
            }
            if (conditions.tailwindOnPlayer()) playerSpeed *= 2;
            if (conditions.tailwindOnOpponent()) opponentSpeed *= 2;
        }

        if (playerSpeed > opponentSpeed) {
            return "✅ Eres más rápido (" + playerSpeed + " vs " + opponentSpeed + ")";
        } else if (playerSpeed < opponentSpeed) {
            return "❌ Eres más lento (" + playerSpeed + " vs " + opponentSpeed + ")";
        } else {
            return "⚖️ Speed tie (" + playerSpeed + " vs " + opponentSpeed + ")";
        }
    }

    /**
     * Get required speed to outspeed a target.
     */
    public static String getRequiredSpeed(String targetSpecies, String modifier) {
        Integer baseSpeed = BASE_SPEEDS.get(targetSpecies.toLowerCase());
        if (baseSpeed == null) return "Velocidad desconocida para " + targetSpecies;

        int required = switch (modifier.toLowerCase()) {
            case "scarf" -> (int) (baseSpeed * 1.5) + 1;
            case "+1" -> (int) (baseSpeed * 1.5) + 1;
            case "+2" -> baseSpeed * 2 + 1;
            case "tailwind" -> baseSpeed * 2 + 1;
            case "scarf+tailwind" -> baseSpeed * 3 + 1;
            default -> baseSpeed + 1;
        };

        return "Necesitas " + required + " Spe para outspeed a " + targetSpecies + " " + modifier;
    }

    /**
     * Get all Pokemon at a specific speed tier.
     */
    public static List<String> getPokemonAtTier(int minSpeed, int maxSpeed) {
        List<String> result = new ArrayList<>();
        for (var entry : BASE_SPEEDS.entrySet()) {
            if (entry.getValue() >= minSpeed && entry.getValue() <= maxSpeed) {
                result.add(entry.getKey() + " (" + entry.getValue() + ")");
            }
        }
        result.sort(Comparator.comparing(s -> s));
        return result;
    }
}
