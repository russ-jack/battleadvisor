package com.jackkai.battleadvisor;

import java.util.*;

/**
 * Professional damage calculator with ALL modifiers.
 * Includes: items, abilities, field effects, STAB, effectiveness, crits, berries.
 * This is what tournament players actually need.
 */
public final class DamageCalculator {
    private DamageCalculator() {}

    public record DamageResult(
        int minDamage,
        int maxDamage,
        double minPercent,
        double maxPercent,
        String koInfo,           // "OHKO", "2HKO", "3HKO", etc.
        boolean canOhko,
        boolean guaranteedOhko,
        List<String> modifiers,  // List of applied modifiers for transparency
        String detailedCalc      // Full calculation breakdown
    ) {}

    /**
     * Calculate damage with ALL modifiers.
     */
    public static DamageResult calculate(
            PokemonView attacker,
            PokemonView defender,
            MoveData move,
            BattleConditions conditions) {

        List<String> modifiers = new ArrayList<>();

        // ===== BASE DAMAGE =====
        int level = attacker.level();
        int power = move.power();
        boolean isPhysical = move.category() == MoveData.Category.PHYSICAL;

        // Attack stat
        int attackStat = isPhysical ? attacker.attack() : attacker.specialAttack();
        int defenseStat = isPhysical ? defender.defence() : defender.specialDefence();

        // ===== ATTACK MODIFIERS =====
        double attackMultiplier = 1.0;

        // Boosts
        String atkStat = isPhysical ? "atk" : "spa";
        int boost = attacker.boosts().getOrDefault(atkStat, 0);
        if (boost != 0) {
            double boostMult = boost >= 0 ? (2.0 + boost) / 2.0 : 2.0 / (2.0 - boost);
            attackMultiplier *= boostMult;
            modifiers.add((boost > 0 ? "+" : "") + boost + " " + atkStat.toUpperCase() + " (x" + String.format("%.2f", boostMult) + ")");
        }

        // Burn (physical only)
        if (isPhysical && ("brn".equals(attacker.status()) || "burn".equals(attacker.status()))) {
            attackMultiplier *= 0.5;
            modifiers.add("Quemado (x0.5)");
        }

        // ===== ATTACK ITEM MODIFIERS =====
        String item = attacker.itemId().toLowerCase();

        if (item.contains("lifeorb") || item.contains("life_orb")) {
            attackMultiplier *= 1.3;
            modifiers.add("Life Orb (x1.3)");
        }
        if (item.contains("choiceband") && isPhysical) {
            attackMultiplier *= 1.5;
            modifiers.add("Choice Band (x1.5)");
        }
        if (item.contains("choicespecs") && !isPhysical) {
            attackMultiplier *= 1.5;
            modifiers.add("Choice Specs (x1.5)");
        }
        if (item.contains("expertbelt") || item.contains("expert_belt")) {
            // Applied later if super effective
        }
        if (item.contains("muscleband") && isPhysical) {
            attackMultiplier *= 1.1;
            modifiers.add("Muscle Band (x1.1)");
        }
        if (item.contains("wiseglasses") && !isPhysical) {
            attackMultiplier *= 1.1;
            modifiers.add("Wise Glasses (x1.1)");
        }

        // Type-boosting items
        if (item.contains("charcoal") && move.type() == PokemonType.FIRE) {
            attackMultiplier *= 1.2;
            modifiers.add("Charcoal (x1.2 Fire)");
        }
        if (item.contains("mysticwater") && move.type() == PokemonType.WATER) {
            attackMultiplier *= 1.2;
            modifiers.add("Mystic Water (x1.2 Water)");
        }
        if (item.contains("miracleseed") && move.type() == PokemonType.GRASS) {
            attackMultiplier *= 1.2;
            modifiers.add("Miracle Seed (x1.2 Grass)");
        }
        if (item.contains("magnet") && move.type() == PokemonType.ELECTRIC) {
            attackMultiplier *= 1.2;
            modifiers.add("Magnet (x1.2 Electric)");
        }

        // ===== ATTACK ABILITY MODIFIERS =====
        String atkAbility = attacker.ability().toLowerCase().replace(' ', '_');

        if (atkAbility.contains("guts") && !attacker.status().isEmpty()) {
            attackMultiplier *= 1.5;
            modifiers.add("Guts (x1.5)");
        }
        if (atkAbility.contains("huge_power") || atkAbility.contains("pure_power")) {
            attackMultiplier *= 2.0;
            modifiers.add("Huge Power (x2)");
        }
        if (atkAbility.contains("technician") && power <= 60) {
            attackMultiplier *= 1.5;
            modifiers.add("Technician (x1.5)");
        }
        if (atkAbility.contains("adaptability")) {
            // Applied in STAB section
        }
        if (atkAbility.contains("sheer_force") && move.power() > 0) {
            attackMultiplier *= 1.3;
            modifiers.add("Sheer Force (x1.3)");
        }
        if (atkAbility.contains("tough_claws") && isPhysical) {
            attackMultiplier *= 1.3;
            modifiers.add("Tough Claws (x1.3)");
        }
        if (atkAbility.contains("iron_fist") && isPunchMove(move)) {
            attackMultiplier *= 1.2;
            modifiers.add("Iron Fist (x1.2)");
        }
        if (atkAbility.contains("strong_jaw") && isBiteMove(move)) {
            attackMultiplier *= 1.5;
            modifiers.add("Strong Jaw (x1.5)");
        }
        if (atkAbility.contains("mega_launcher") && isPulseMove(move)) {
            attackMultiplier *= 1.5;
            modifiers.add("Mega Launcher (x1.5)");
        }
        if (atkAbility.contains("pixilate") && move.type() == PokemonType.NORMAL) {
            attackMultiplier *= 1.2;
            modifiers.add("Pixilate (x1.2)");
        }
        if (atkAbility.contains("aerilate") && move.type() == PokemonType.NORMAL) {
            attackMultiplier *= 1.2;
            modifiers.add("Aerilate (x1.2)");
        }
        if (atkAbility.contains("refrigerate") && move.type() == PokemonType.NORMAL) {
            attackMultiplier *= 1.2;
            modifiers.add("Refrigerate (x1.2)");
        }
        if (atkAbility.contains("galvanize") && move.type() == PokemonType.NORMAL) {
            attackMultiplier *= 1.2;
            modifiers.add("Galvanize (x1.2)");
        }

        // Protosynthesis / Quark Drive
        if ((atkAbility.contains("protosynthesis") || atkAbility.contains("quark_drive"))) {
            // Boost highest stat - simplified
            attackMultiplier *= 1.3;
            modifiers.add("Protosynthesis/Quark Drive (x1.3)");
        }

        // Ruin abilities
        if (atkAbility.contains("sword_of_ruin") && isPhysical) {
            attackMultiplier *= 1.25;
            modifiers.add("Sword of Ruin (x1.25)");
        }
        if (atkAbility.contains("beads_of_ruin") && !isPhysical) {
            attackMultiplier *= 1.25;
            modifiers.add("Beads of Ruin (x1.25)");
        }

        // ===== DEFENSE MODIFIERS =====
        double defenseMultiplier = 1.0;

        // Boosts
        String defStat = isPhysical ? "def" : "spd";
        int defBoost = defender.boosts().getOrDefault(defStat, 0);
        if (defBoost != 0) {
            double boostMult = defBoost >= 0 ? (2.0 + defBoost) / 2.0 : 2.0 / (2.0 - defBoost);
            defenseMultiplier *= boostMult;
            modifiers.add("Rival " + (defBoost > 0 ? "+" : "") + defBoost + " " + defStat.toUpperCase());
        }

        // Defense items
        String defItem = defender.itemId().toLowerCase();
        if (defItem.contains("assaultvest") && !isPhysical) {
            defenseMultiplier *= 1.5;
            modifiers.add("Assault Vest (x1.5 SpD)");
        }
        if (defItem.contains("eviolite")) {
            defenseMultiplier *= 1.5;
            modifiers.add("Eviolite (x1.5)");
        }

        // Defense abilities
        String defAbility = defender.ability().toLowerCase().replace(' ', '_');
        if (defAbility.contains("fur_coat") && isPhysical) {
            defenseMultiplier *= 2.0;
            modifiers.add("Fur Coat (x2 Def)");
        }
        if (defAbility.contains("multiscale") || defAbility.contains("shadow_shield")) {
            if (defender.hpPercent() >= 1.0) {
                defenseMultiplier *= 2.0;
                modifiers.add("Multiscale (x2 con HP completo)");
            }
        }
        if (defAbility.contains("filter") || defAbility.contains("solid_rock") || defAbility.contains("prism_armor")) {
            // Applied in effectiveness section
        }

        // ===== FIELD EFFECTS =====
        if (conditions != null) {
            // Reflect / Light Screen
            if (isPhysical && conditions.reflectOnOpponent()) {
                defenseMultiplier *= 2.0;
                modifiers.add("Reflect (x0.5 daño físico)");
            }
            if (!isPhysical && conditions.lightScreenOnOpponent()) {
                defenseMultiplier *= 2.0;
                modifiers.add("Light Screen (x0.5 daño especial)");
            }

            // Weather
            if (conditions.weather() == BattleConditions.Weather.RAIN) {
                if (move.type() == PokemonType.WATER) {
                    attackMultiplier *= 1.5;
                    modifiers.add("Lluvia (x1.5 Water)");
                } else if (move.type() == PokemonType.FIRE) {
                    attackMultiplier *= 0.5;
                    modifiers.add("Lluvia (x0.5 Fire)");
                }
            }
            if (conditions.weather() == BattleConditions.Weather.SUN) {
                if (move.type() == PokemonType.FIRE) {
                    attackMultiplier *= 1.5;
                    modifiers.add("Sol (x1.5 Fire)");
                } else if (move.type() == PokemonType.WATER) {
                    attackMultiplier *= 0.5;
                    modifiers.add("Sol (x0.5 Water)");
                }
            }

            // Terrain
            if (conditions.terrain() == BattleConditions.Terrain.GRASSY) {
                if (move.type() == PokemonType.GRASS) {
                    attackMultiplier *= 1.3;
                    modifiers.add("Grassy Terrain (x1.3 Grass)");
                }
                if (move.type() == PokemonType.GROUND && move.id().contains("earthquake")) {
                    attackMultiplier *= 0.5;
                    modifiers.add("Grassy Terrain (x0.5 EQ)");
                }
            }
            if (conditions.terrain() == BattleConditions.Terrain.ELECTRIC) {
                if (move.type() == PokemonType.ELECTRIC) {
                    attackMultiplier *= 1.3;
                    modifiers.add("Electric Terrain (x1.3 Electric)");
                }
            }
            if (conditions.terrain() == BattleConditions.Terrain.PSYCHIC) {
                if (move.type() == PokemonType.PSYCHIC) {
                    attackMultiplier *= 1.3;
                    modifiers.add("Psychic Terrain (x1.3 Psychic)");
                }
            }
            if (conditions.terrain() == BattleConditions.Terrain.MISTY) {
                if (move.type() == PokemonType.DRAGON) {
                    attackMultiplier *= 0.5;
                    modifiers.add("Misty Terrain (x0.5 Dragon)");
                }
            }
        }

        // ===== BASE DAMAGE FORMULA =====
        double baseDamage = ((2.0 * level / 5 + 2) * power * attackStat * attackMultiplier / defenseStat / defenseMultiplier) / 50 + 2;

        // ===== STAB =====
        double stab = 1.0;
        if (attacker.types().contains(move.type())) {
            if (atkAbility.contains("adaptability")) {
                stab = 2.0;
                modifiers.add("STAB Adaptability (x2)");
            } else {
                stab = 1.5;
                modifiers.add("STAB (x1.5)");
            }
        }

        // ===== TYPE EFFECTIVENESS =====
        double effectiveness = PokemonType.effectivenessAgainst(move.type(), defender.types());
        if (effectiveness >= 2.0) {
            modifiers.add("Super efectivo (x" + effectiveness + ")");
        } else if (effectiveness > 0 && effectiveness < 1.0) {
            modifiers.add("Poco efectivo (x" + effectiveness + ")");
        } else if (effectiveness == 0) {
            modifiers.add("INMUNE (x0)");
        }

        // Filter/Solid Rock/Prism Armor
        if ((defAbility.contains("filter") || defAbility.contains("solid_rock") || defAbility.contains("prism_armor"))
            && effectiveness >= 2.0) {
            effectiveness *= 0.75;
            modifiers.add("Filter/Solid Rock (x0.75 a SE)");
        }

        // ===== DEFENSIVE BERRIES =====
        if (effectiveness >= 2.0) {
            String berryType = getBerryForType(move.type());
            if (defItem.contains(berryType)) {
                effectiveness *= 0.5;
                modifiers.add(capitalize(berryType) + " Berry (x0.5)");
            }
        }

        // ===== EXPERT BELT =====
        if ((item.contains("expertbelt") || item.contains("expert_belt")) && effectiveness >= 2.0) {
            attackMultiplier *= 1.2;
            modifiers.add("Expert Belt (x1.2)");
        }

        // ===== FINAL DAMAGE =====
        double finalDamage = baseDamage * stab * effectiveness;

        // Random factor (0.85 - 1.0)
        int minDamage = (int) Math.floor(finalDamage * 0.85);
        int maxDamage = (int) Math.floor(finalDamage);

        // Critical hit
        double critDamage = finalDamage * 1.5;
        int minCrit = (int) Math.floor(critDamage * 0.85);
        int maxCrit = (int) Math.floor(critDamage);

        // ===== KO CALCULATION =====
        int defenderHp = defender.maxHp();
        double minPercent = (double) minDamage / defenderHp * 100;
        double maxPercent = (double) maxDamage / defenderHp * 100;

        String koInfo;
        boolean canOhko = maxDamage >= defenderHp;
        boolean guaranteedOhko = minDamage >= defenderHp;

        if (guaranteedOhko) {
            koInfo = "OHKO garantizado";
        } else if (canOhko) {
            koInfo = "OHKO posible";
        } else if (maxDamage >= defenderHp / 2) {
            koInfo = "2HKO";
        } else if (maxDamage >= defenderHp / 3) {
            koInfo = "3HKO";
        } else if (maxDamage >= defenderHp / 4) {
            koInfo = "4HKO";
        } else {
            koInfo = "5HKO+";
        }

        // ===== DETAILED CALC STRING =====
        StringBuilder calc = new StringBuilder();
        calc.append(move.displayNameEs()).append(" (").append(power).append(" BP)\n");
        calc.append("Atk: ").append(attackStat);
        if (attackMultiplier != 1.0) calc.append(" x").append(String.format("%.2f", attackMultiplier));
        calc.append(" | Def: ").append(defenseStat);
        if (defenseMultiplier != 1.0) calc.append(" x").append(String.format("%.2f", defenseMultiplier));
        calc.append("\n");
        if (stab != 1.0) calc.append("STAB x").append(stab).append(" ");
        if (effectiveness != 1.0) calc.append("Eff x").append(effectiveness).append(" ");
        calc.append("\n");
        calc.append("Daño: ").append(minDamage).append("-").append(maxDamage);
        calc.append(" (").append(String.format("%.1f", minPercent)).append("% - ");
        calc.append(String.format("%.1f", maxPercent)).append("%)");
        calc.append("\nCrit: ").append(minCrit).append("-").append(maxCrit);

        return new DamageResult(
            minDamage, maxDamage, minPercent, maxPercent,
            koInfo, canOhko, guaranteedOhko,
            modifiers, calc.toString()
        );
    }

    private static boolean isPunchMove(MoveData move) {
        String name = move.id().toLowerCase();
        return name.contains("punch") || name.contains("puño") ||
               name.contains("drainpunch") || name.contains("machpunch") ||
               name.contains("bulletpunch") || name.contains("icepunch") ||
               name.contains("firepunch") || name.contains("thunderpunch") ||
               name.contains("shadowpunch") || name.contains("dynamicpunch") ||
               name.contains("hammerarm") || name.contains("meteor") ||
               name.contains("dizzypunch") || name.contains("skyuppercut");
    }

    private static boolean isBiteMove(MoveData move) {
        String name = move.id().toLowerCase();
        return name.contains("bite") || name.contains("mordisco") ||
               name.contains("crunch") || name.contains("triturar") ||
               name.contains("firefang") || name.contains("icefang") ||
               name.contains("thunderfang") || name.contains("poisonfang") ||
               name.contains("psychicfangs") || name.contains("hyperfang");
    }

    private static boolean isPulseMove(MoveData move) {
        String name = move.id().toLowerCase();
        return name.contains("pulse") || name.contains("pulso") ||
               name.contains("aurasphere") || name.contains("esfera aural") ||
               name.contains("darkpulse") || name.contains("pulso umbrío") ||
               name.contains("dragonpulse") || name.contains("pulso dragón") ||
               name.contains("waterpulse") || name.contains("hidropulso") ||
               name.contains("terrainpulse");
    }

    private static String getBerryForType(PokemonType type) {
        return switch (type) {
            case FIRE -> "occaberry";
            case WATER -> "passhoberry";
            case ELECTRIC -> "wacanberry";
            case GRASS -> "rindoberry";
            case ICE -> "yacheberry";
            case FIGHTING -> "chopleberry";
            case POISON -> "kebiaberry";
            case GROUND -> "shucaberry";
            case FLYING -> "cobaberry";
            case PSYCHIC -> "payapaberry";
            case BUG -> "tangaberry";
            case ROCK -> "chartiberry";
            case GHOST -> "kasibberry";
            case DRAGON -> "habanberry";
            case DARK -> "colburberry";
            case STEEL -> "babiriberry";
            case FAIRY -> "roseliberry";
            default -> "noberry";
        };
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    /**
     * Calculate damage against common defensive benchmarks with full modifiers.
     */
    public static List<DamageResult> calculateBenchmarks(PokemonView attacker, MoveData move, BattleConditions conditions) {
        List<DamageResult> results = new ArrayList<>();

        // Common defensive benchmarks
        record Benchmark(String name, int hp, int def, int spd, List<PokemonType> types, String item, String ability) {}
        List<Benchmark> benchmarks = List.of(
            new Benchmark("Blissey", 650, 50, 135, List.of(PokemonType.NORMAL), "leftovers", "natural_cure"),
            new Benchmark("Corviknight", 350, 140, 85, List.of(PokemonType.FLYING, PokemonType.STEEL), "leftovers", "pressure"),
            new Benchmark("Toxapex", 300, 152, 142, List.of(PokemonType.POISON, PokemonType.WATER), "blacksludge", "regenerator"),
            new Benchmark("Garchomp", 357, 95, 85, List.of(PokemonType.DRAGON, PokemonType.GROUND), "yacheberry", "rough_skin"),
            new Benchmark("Incineroar", 365, 90, 90, List.of(PokemonType.FIRE, PokemonType.DARK), "sitrusberry", "intimidate"),
            new Benchmark("Amoonguss", 380, 70, 80, List.of(PokemonType.GRASS, PokemonType.POISON), "rockyhelmet", "regenerator"),
            new Benchmark("Ferrothorn", 320, 131, 116, List.of(PokemonType.GRASS, PokemonType.STEEL), "leftovers", "iron_barbs"),
            new Benchmark("Rotom-Wash", 280, 107, 107, List.of(PokemonType.ELECTRIC, PokemonType.WATER), "sitrusberry", "levitate")
        );

        for (Benchmark target : benchmarks) {
            PokemonView defender = PokemonView.builder()
                .name(target.name())
                .speciesId(target.name().toLowerCase())
                .types(target.types())
                .level(100)
                .currentHp(target.hp())
                .maxHp(target.hp())
                .attack(100)
                .defence(target.def())
                .specialAttack(100)
                .specialDefence(target.spd())
                .speed(80)
                .itemId(target.item())
                .ability(target.ability())
                .build();

            DamageResult result = calculate(attacker, defender, move, conditions);
            results.add(result);
        }

        return results;
    }
}
