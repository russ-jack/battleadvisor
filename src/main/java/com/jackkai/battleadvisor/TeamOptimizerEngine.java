package com.jackkai.battleadvisor;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Generates optimal competitive teams from player's Pokemon collection.
 * Uses backtracking with pruning to find best synergistic teams.
 */
public final class TeamOptimizerEngine {
    private TeamOptimizerEngine() {}

    public enum Format {
        SINGLES("Singles (3)", 3),
        DOUBLES("Doubles (4)", 4);

        private final String label;
        private final int teamSize;

        Format(String label, int teamSize) {
            this.label = label;
            this.teamSize = teamSize;
        }

        public String getLabel() { return label; }
        public int getTeamSize() { return teamSize; }
    }

    public enum Meta {
        OU("OU (Smogon)"),
        VGC("VGC 2024"),
        UU("UU"),
        MONOTYPE("Monotype"),
        NATIONAL_DEX("National Dex");

        private final String label;
        Meta(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum Role {
        WALLBREAKER("Wallbreaker"),
        WALL("Wall"),
        CLEANER("Cleaner"),
        PIVOT("Pivot"),
        ATTACKER("Attacker"),
        SUPPORT("Support"),
        SPEED_CONTROL("Speed Control"),
        TRICK_ROOM("Trick Room"),
        HAZARD_CONTROL("Hazard Control");

        private final String label;
        Role(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    // MoveSlot needs to be at top level for OptimizedTeam to access it
    public record MoveSlot(String name, PokemonType type, MoveData.Category category,
                          int power, int accuracy, int priority) {}

    public static final class OptimalSet {
        public final PokemonView pokemon;
        public final String speciesId;
        public final String item;
        public final String ability;
        public final String nature;
        public final Map<String, Integer> evs;
        public final Map<String, Integer> ivs;
        public final List<MoveSlot> moves;
        public final Role role;
        public final String description;
        public final double metaWinrate;
        public final boolean hasSpeedControl;
        public final boolean hasFakeOut;
        public final boolean hasRedirect;
        public final boolean hasHazardControl;
        public final boolean hasPriority;
        public final boolean hasIcyWind;
        public final boolean hasTrickRoom;
        public final boolean hasRapidSpin;
        public final boolean hasCourtChange;
        public final boolean hasMagicBounce;

        public OptimalSet(PokemonView pokemon, Format format) {
            this.pokemon = pokemon;
            this.speciesId = pokemon.speciesId();

            // ===== USE COMPETITIVE DATABASE IF AVAILABLE (JSON first, then hardcoded) =====
            String dbNature = null, dbAbility = null, dbItem = null;
            Map<String, Integer> dbEvs = null;

            if (format == Format.DOUBLES) {
                var vgcSets = JsonSetLoader.getVgcSets(speciesId);
                if (!vgcSets.isEmpty()) {
                    var set = vgcSets.get(0);
                    dbNature = set.nature();
                    dbAbility = set.ability();
                    dbItem = set.item();
                    dbEvs = set.evs();
                }
            } else {
                var singlesSets = JsonSetLoader.getSinglesSets(speciesId);
                if (!singlesSets.isEmpty()) {
                    var set = singlesSets.get(0);
                    dbNature = set.nature();
                    dbAbility = set.ability();
                    dbItem = set.item();
                    dbEvs = set.evs();
                }
            }

            // Use database values if available, otherwise use Pokemon's actual values
            this.item = dbItem != null ? dbItem :
                (pokemon.itemName().isEmpty() ? "leftovers" : pokemon.itemId());
            this.ability = dbAbility != null ? dbAbility : pokemon.ability();
            this.nature = dbNature != null ? dbNature : getNature(pokemon);
            this.evs = dbEvs != null ? dbEvs :
                (pokemon.evs().isEmpty()
                    ? Map.of("hp", 0, "atk", 252, "def", 4, "spa", 0, "spd", 0, "spe", 252)
                    : pokemon.evs());
            this.ivs = getIvs(pokemon);

            // Include ALL usable moves (not just damaging) for detection
            this.moves = pokemon.moves().stream()
                .filter(m -> m != null && m.isUsable())
                .limit(4)
                .map(m -> new MoveSlot(m.displayNameEs(), m.type(), m.category(), m.power(), m.accuracy(), m.priority()))
                .collect(Collectors.toList());

            // ===== REAL DETECTION from moves and ability =====
            String abilityLower = ability.toLowerCase().replace(' ', '_');
            List<String> moveNames = moves.stream()
                .map(m -> m.name().toLowerCase()).collect(Collectors.toList());

            this.hasSpeedControl = moveNames.stream().anyMatch(m ->
                m.contains("tailwind") || m.contains("viento afín") ||
                m.contains("trick room") || m.contains("espacio raro") ||
                m.contains("icy wind") || m.contains("viento hielo") ||
                m.contains("electroweb") || m.contains("electrotela") ||
                m.contains("thunder wave") || m.contains("onda trueno") ||
                m.contains("glare") || m.contains("deslumbrar"));

            this.hasFakeOut = moveNames.stream().anyMatch(m ->
                m.contains("fake out") || m.contains("sorpresa"));

            this.hasRedirect = moveNames.stream().anyMatch(m ->
                m.contains("follow me") || m.contains("sígueme") ||
                m.contains("rage powder") || m.contains("polvo ira") ||
                m.contains("ally switch") || m.contains("cambio de banda"));

            this.hasHazardControl = moveNames.stream().anyMatch(m ->
                m.contains("defog") || m.contains("despejar") ||
                m.contains("rapid spin") || m.contains("giro rápido") ||
                m.contains("court change") || m.contains("cambio de cancha") ||
                m.contains("mortal spin") || m.contains("giro mortal") ||
                m.contains("tidy up") || m.contains("limpieza"));

            this.hasPriority = moveNames.stream().anyMatch(m ->
                m.contains("extreme speed") || m.contains("velocidad extrema") ||
                m.contains("aqua jet") || m.contains("acua jet") ||
                m.contains("mach punch") || m.contains("puño certero") ||
                m.contains("bullet punch") || m.contains("puño bala") ||
                m.contains("ice shard") || m.contains("esquirla helada") ||
                m.contains("shadow sneak") || m.contains("sombra vil") ||
                m.contains("sucker punch") || m.contains("golpe bajo") ||
                m.contains("grassy glide") || m.contains("deslizamiento herbal") ||
                m.contains("quick attack") || m.contains("ataque rápido") ||
                m.contains("accelerock") || m.contains("roca veloz") ||
                m.contains("vacuum wave") || m.contains("onda vacío") ||
                m.contains("water shuriken") || m.contains("shuriken de agua"));

            this.hasIcyWind = moveNames.stream().anyMatch(m ->
                m.contains("icy wind") || m.contains("viento hielo"));

            this.hasTrickRoom = moveNames.stream().anyMatch(m ->
                m.contains("trick room") || m.contains("espacio raro"));

            this.hasRapidSpin = moveNames.stream().anyMatch(m ->
                m.contains("rapid spin") || m.contains("giro rápido"));

            this.hasCourtChange = moveNames.stream().anyMatch(m ->
                m.contains("court change") || m.contains("cambio de cancha"));

            this.hasMagicBounce = abilityLower.contains("magic_bounce") ||
                abilityLower.contains("magic bounce") || abilityLower.contains("espejo mágico");

            // ===== DYNAMIC ROLE ASSIGNMENT =====
            this.role = detectRole(pokemon, moveNames, abilityLower, format);
            this.description = buildDescription(role, hasSpeedControl, hasFakeOut, hasRedirect);
            this.metaWinrate = estimateWinrate(pokemon, role);
        }

        private static Role detectRole(PokemonView p, List<String> moveNames, String ability, Format format) {
            // Check for setup moves
            boolean hasSetup = moveNames.stream().anyMatch(m ->
                m.contains("swords dance") || m.contains("dragon dance") ||
                m.contains("nasty plot") || m.contains("quiver dance") ||
                m.contains("calm mind") || m.contains("bulk up") ||
                m.contains("shell smash") || m.contains("belly drum") ||
                m.contains("danza espada") || m.contains("danza dragón") ||
                m.contains("maquinación") || m.contains("danza pluma") ||
                m.contains("paz mental") || m.contains("corpulencia"));

            // Check for recovery
            boolean hasRecovery = moveNames.stream().anyMatch(m ->
                m.contains("recover") || m.contains("roost") || m.contains("soft-boiled") ||
                m.contains("moonlight") || m.contains("morning sun") || m.contains("synthesis") ||
                m.contains("slack off") || m.contains("shore up") || m.contains("strength sap") ||
                m.contains("recuperación") || m.contains("respiro") || m.contains("huevos suaves"));

            // Check for status moves
            boolean hasStatus = moveNames.stream().anyMatch(m ->
                m.contains("will-o-wisp") || m.contains("thunder wave") || m.contains("toxic") ||
                m.contains("spore") || m.contains("sleep powder") || m.contains("hypnosis") ||
                m.contains("fuego fatuo") || m.contains("onda trueno") || m.contains("tóxico") ||
                m.contains("espora") || m.contains("somnífero") || m.contains("hipnosis"));

            // Check for pivot moves
            boolean hasPivot = moveNames.stream().anyMatch(m ->
                m.contains("u-turn") || m.contains("volt switch") || m.contains("flip turn") ||
                m.contains("parting shot") || m.contains("baton pass") ||
                m.contains("ida y vuelta") || m.contains("voltiocambio") || m.contains("girataque"));

            // Stats analysis
            int atk = p.attack();
            int spa = p.specialAttack();
            int def = p.defence();
            int spd = p.specialDefence();
            int spe = p.speed();
            int hp = p.maxHp();

            int offense = Math.max(atk, spa);
            int defense = (def + spd) / 2;
            int bulk = (hp + def + spd) / 3;

            // Support abilities
            boolean supportAbility = ability.contains("intimidate") || ability.contains("prankster") ||
                ability.contains("regenerator") || ability.contains("friend_guard") ||
                ability.contains("intimidación") || ability.contains("bromista") || ability.contains("regeneración");

            // Speed control
            boolean hasSpeedCtrl = moveNames.stream().anyMatch(m ->
                m.contains("tailwind") || m.contains("trick room") || m.contains("icy wind") ||
                m.contains("thunder wave") || m.contains("electroweb"));
            boolean hasTrickRoomMove = moveNames.stream().anyMatch(m ->
                m.contains("trick room") || m.contains("espacio raro"));

            // Fake Out / Redirect
            boolean hasFakeOutMove = moveNames.stream().anyMatch(m -> m.contains("fake out") || m.contains("sorpresa"));
            boolean hasRedirectMove = moveNames.stream().anyMatch(m ->
                m.contains("follow me") || m.contains("rage powder") || m.contains("sígueme") || m.contains("polvo ira"));

            // Decision logic
            if (hasRedirectMove || (hasFakeOutMove && supportAbility)) {
                return Role.SUPPORT;
            }
            // Trick Room alone is enough for SPEED_CONTROL
            if (hasTrickRoomMove || (hasSpeedCtrl && (supportAbility || hasStatus))) {
                return Role.SPEED_CONTROL;
            }
            if (hasPivot && !hasSetup) {
                return Role.PIVOT;
            }
            if (hasRecovery && (bulk > 250 || hasStatus) && offense < 110) {
                return Role.WALL;
            }
            if (hasSetup && offense > 100) {
                return spe > 90 ? Role.CLEANER : Role.WALLBREAKER;
            }
            if (hasRecovery || hasStatus) {
                return Role.SUPPORT;
            }
            if (offense > 120) {
                return Role.WALLBREAKER;
            }
            if (bulk > 280) {
                return Role.WALL;
            }
            return Role.ATTACKER;
        }

        private static String buildDescription(Role role, boolean speedCtrl, boolean fakeOut, boolean redirect) {
            StringBuilder sb = new StringBuilder(role.getLabel());
            if (fakeOut) sb.append(" + Fake Out");
            if (redirect) sb.append(" + Redirect");
            if (speedCtrl) sb.append(" + Speed Control");
            return sb.toString();
        }

        private static double estimateWinrate(PokemonView p, Role role) {
            // NO MORE FAKE WINRATES - use qualitative scoring instead
            // This is a TEAM SYNERGY score, not a fake winrate
            double score = 0.50;

            // Stats contribution (normalized)
            int totalStats = p.attack() + p.defence() + p.specialAttack() +
                           p.specialDefence() + p.speed() + p.maxHp();
            score += Math.min(0.10, Math.max(0, (totalStats - 300) / 3000.0));

            // IV contribution
            score += p.ivPercent() * 0.05;

            // Role synergy bonus
            score += switch (role) {
                case SPEED_CONTROL -> 0.08; // Speed control is valuable
                case SUPPORT -> 0.06;
                case WALL -> 0.05;
                case PIVOT -> 0.04;
                case WALLBREAKER -> 0.04;
                case CLEANER -> 0.03;
                default -> 0.02;
            };

            // Move coverage bonus
            long damagingMoves = p.moves().stream()
                .filter(m -> m != null && m.isUsable() && m.isDamaging()).count();
            score += Math.min(0.05, damagingMoves * 0.0125);

            return Math.min(0.80, Math.max(0.40, score));
        }

        public void adjustToRealStats(PokemonView realPokemon) {
            // IVs are not available from PokemonView, use defaults
            this.ivs.replaceAll((k, v) -> Math.min(v, 31));
            int totalEvs = this.evs.values().stream().mapToInt(Integer::intValue).sum();
            if (totalEvs > 510) {
                double ratio = 510.0 / totalEvs;
                this.evs.replaceAll((k, v) -> (int) Math.round(v * ratio));
            }
        }

        public Map<String, Integer> ivs() {
            return ivs;
        }

        public double getTypeEffectiveness(PokemonType attackType) {
            if (pokemon == null) return 1.0;
            return pokemon.effectivenessOf(attackType);
        }
    }

    public static final class OptimizedTeam {
        public final List<OptimalSet> members;
        public final Format format;
        public final Meta meta;
        public double estimatedWinrate;
        public final String id;

        public OptimizedTeam(List<OptimalSet> members, Format format, Meta meta) {
            this.members = members;
            this.format = format;
            this.meta = meta;
            this.id = UUID.randomUUID().toString().substring(0, 8);
        }

        public double estimatedWinrate() { return estimatedWinrate; }

        public double typeCoverageScore() {
            Set<PokemonType> resisted = new HashSet<>();
            Set<PokemonType> immune = new HashSet<>();
            Map<PokemonType, Integer> weaknesses = new HashMap<>();

            for (OptimalSet member : members) {
                for (PokemonType type : PokemonType.values()) {
                    double eff = member.getTypeEffectiveness(type);
                    if (eff <= 0.5) resisted.add(type);
                    if (eff <= 0.0) immune.add(type);
                    if (eff >= 2.0) weaknesses.merge(type, 1, Integer::sum);
                }
            }

            double weaknessPenalty = weaknesses.values().stream()
                .filter(c -> c > 1)
                .mapToDouble(c -> (c - 1) * 0.1)
                .sum();

            return Math.max(0, (resisted.size() * 0.1 + immune.size() * 0.15) - weaknessPenalty);
        }

        public double speedControlScore() {
            long tailwind = members.stream().filter(m -> m.hasSpeedControl).count();
            long icyWind = members.stream().filter(m -> m.hasIcyWind).count();
            long trickRoom = members.stream().filter(m -> m.hasTrickRoom).count();
            long priority = members.stream().filter(m -> m.hasPriority).count();

            return Math.min(1.0, (tailwind * 0.4 + icyWind * 0.3 + trickRoom * 0.3 + priority * 0.1));
        }

        public double hazardControlScore() {
            long defog = members.stream().filter(m -> m.hasHazardControl).count();
            long rapidSpin = members.stream().filter(m -> m.hasRapidSpin).count();
            long courtChange = members.stream().filter(m -> m.hasCourtChange).count();
            long magicBounce = members.stream().filter(m -> m.hasMagicBounce).count();

            return Math.min(1.0, (defog + rapidSpin) * 0.4 + courtChange * 0.3 + magicBounce * 0.3);
        }

        public double metaWinrateScore() {
            return members.stream().mapToDouble(m -> m.metaWinrate).average().orElse(0.5);
        }

        public double synergyScore() {
            boolean hasGrassySurge = members.stream().anyMatch(m -> 
                m.ability.equalsIgnoreCase("grassy_surge"));
            boolean hasElectricSurge = members.stream().anyMatch(m -> 
                m.ability.equalsIgnoreCase("electric_surge"));
            boolean hasMistySurge = members.stream().anyMatch(m -> 
                m.ability.equalsIgnoreCase("misty_surge"));
            boolean hasPsychicSurge = members.stream().anyMatch(m -> 
                m.ability.equalsIgnoreCase("psychic_surge"));
            boolean hasDrought = members.stream().anyMatch(m -> 
                m.ability.equalsIgnoreCase("drought"));
            boolean hasDrizzle = members.stream().anyMatch(m -> 
                m.ability.equalsIgnoreCase("drizzle"));
            boolean hasSandStream = members.stream().anyMatch(m -> 
                m.ability.equalsIgnoreCase("sand_stream"));
            boolean hasSnowWarning = members.stream().anyMatch(m -> 
                m.ability.equalsIgnoreCase("snow_warning"));

            boolean hasGrassTypes = members.stream().anyMatch(m -> 
                m.pokemon.types().contains(PokemonType.GRASS));
            boolean hasElectricTypes = members.stream().anyMatch(m -> 
                m.pokemon.types().contains(PokemonType.ELECTRIC));
            boolean hasFireTypes = members.stream().anyMatch(m -> 
                m.pokemon.types().contains(PokemonType.FIRE));
            boolean hasWaterTypes = members.stream().anyMatch(m -> 
                m.pokemon.types().contains(PokemonType.WATER));
            boolean hasGroundTypes = members.stream().anyMatch(m -> 
                m.pokemon.types().contains(PokemonType.GROUND));
            boolean hasSteelTypes = members.stream().anyMatch(m -> 
                m.pokemon.types().contains(PokemonType.STEEL));

            double score = 0;
            if (hasGrassySurge && hasGrassTypes) score += 0.3;
            if (hasElectricSurge && hasElectricTypes) score += 0.3;
            if (hasMistySurge) score += 0.2;
            if (hasPsychicSurge) score += 0.2;
            if (hasDrought && hasFireTypes) score += 0.3;
            if (hasDrizzle && hasWaterTypes) score += 0.3;
            if (hasSandStream && hasGroundTypes) score += 0.2;
            if (hasSnowWarning) score += 0.2;

            long speedControl = members.stream().filter(m -> m.hasSpeedControl).count();
            if (speedControl >= 1) score += 0.2;

            long fakeOut = members.stream().filter(m -> m.hasFakeOut).count();
            long redirect = members.stream().filter(m -> m.hasRedirect).count();
            if (fakeOut >= 1 && redirect >= 1) score += 0.3;

            return Math.min(1.0, score);
        }

        public double flexibilityScore() {
            Set<Role> roles = members.stream().map(m -> m.role).collect(Collectors.toSet());
            double roleVariety = roles.size() / 4.0;

            Set<PokemonType> moveTypes = new HashSet<>();
            for (OptimalSet m : members) {
                for (MoveSlot move : m.moves) {
                    if (move.category() != MoveData.Category.STATUS) {
                        moveTypes.add(move.type());
                    }
                }
            }
            double typeVariety = moveTypes.size() / 10.0;

            return (roleVariety + typeVariety) / 2.0;
        }

        public String toShowdownFormat() {
            StringBuilder sb = new StringBuilder();
            sb.append("===").append(format.getLabel()).append(" Team===\n\n");
            for (int i = 0; i < members.size(); i++) {
                OptimalSet m = members.get(i);
                sb.append(m.pokemon.name()).append(" @ ").append(capitalize(m.item)).append("\n");
                sb.append("Ability: ").append(capitalize(m.ability)).append("\n");
                sb.append("EVs: ").append(formatEvs(m.evs)).append("\n");
                sb.append(capitalize(m.nature)).append(" Nature\n");
                sb.append("IVs: ").append(formatIvs(m.ivs)).append("\n");
                for (MoveSlot move : m.moves) {
                    sb.append("- ").append(capitalize(move.name())).append("\n");
                }
                if (i < members.size() - 1) sb.append("\n");
            }
            return sb.toString();
        }

        private String capitalize(String s) {
            if (s == null || s.isEmpty()) return s;
            return s.substring(0, 1).toUpperCase() + s.substring(1).replace('_', ' ');
        }

        private String formatEvs(Map<String, Integer> evs) {
            List<String> parts = new ArrayList<>();
            String[] order = {"hp", "atk", "def", "spa", "spd", "spe"};
            String[] labels = {"HP", "Atk", "Def", "SpA", "SpD", "Spe"};
            for (int i = 0; i < order.length; i++) {
                int val = evs.getOrDefault(order[i], 0);
                if (val > 0) parts.add(val + " " + labels[i]);
            }
            return String.join(" / ", parts);
        }

        private String formatIvs(Map<String, Integer> ivs) {
            String[] order = {"hp", "atk", "def", "spa", "spd", "spe"};
            String[] labels = {"HP", "Atk", "Def", "SpA", "SpD", "Spe"};
            List<String> parts = new ArrayList<>();
            for (int i = 0; i < order.length; i++) {
                parts.add(labels[i] + ": " + ivs.getOrDefault(order[i], 31));
            }
            return String.join(" / ", parts);
        }
    }

    // Max combinations to evaluate (prevents freeze)
    private static final int MAX_COMBINATIONS = 5000;
    private static final int MAX_VIABLE_POKEMON = 15; // Limit pool for performance

    public static List<OptimizedTeam> generateTeams(
            List<PokemonView> playerPokemon,
            Format format,
            Meta meta,
            int maxTeams) {

        if (playerPokemon.isEmpty()) return List.of();

        // Filter viable Pokemon - SMART filter that accepts TR Pokemon
        List<PokemonView> viable = playerPokemon.stream()
            .filter(p -> p.alive() || p.currentHp() == 0) // Include fainted for team building
            .filter(TeamOptimizerEngine::isViableForCompetitive)
            .collect(Collectors.toList());

        if (viable.size() < format.teamSize) {
            return List.of();
        }

        // Score and sort viable Pokemon by individual strength
        viable.sort(Comparator.comparingDouble(TeamOptimizerEngine::scoreIndividual).reversed());

        // Limit pool size for performance (take best N)
        if (viable.size() > MAX_VIABLE_POKEMON) {
            viable = viable.subList(0, MAX_VIABLE_POKEMON);
        }

        // Build optimal sets
        Map<String, OptimalSet> bestSets = new HashMap<>();
        for (PokemonView p : viable) {
            OptimalSet set = new OptimalSet(p, format);
            bestSets.put(p.speciesId() + "_" + p.name(), set); // Unique key per individual
        }

        List<OptimizedTeam> teams = new ArrayList<>();
        List<String> speciesIds = new ArrayList<>(bestSets.keySet());

        // Backtrack with combination limit
        int[] counter = {0};
        backtrack(teams, bestSets, new ArrayList<>(), speciesIds, 0, format.teamSize, format, meta, counter);

        teams.forEach(TeamOptimizerEngine::calculateScore);
        teams.sort(Comparator.comparingDouble(OptimizedTeam::estimatedWinrate).reversed());

        return teams.stream().limit(maxTeams).collect(Collectors.toList());
    }

    /**
     * Smart viability check - accepts TR Pokemon with 0 Spe!
     */
    private static boolean isViableForCompetitive(PokemonView p) {
        // Must have at least one usable damaging move
        boolean hasDamaging = p.moves().stream()
            .anyMatch(m -> m != null && m.isUsable() && m.isDamaging());
        if (!hasDamaging) return false;

        // Check IVs - but be smart about it
        Map<String, Integer> ivs = p.ivs();
        if (ivs.isEmpty()) return true; // No IV data = assume OK

        // Check if Pokemon is Trick Room oriented (slow + has TR or benefits from it)
        boolean isTrickRoom = p.moves().stream().anyMatch(m ->
            m.displayNameEs().toLowerCase().contains("espacio raro") ||
            m.displayNameEs().toLowerCase().contains("trick room"));
        boolean isSlow = p.speed() < 60;
        boolean hasSlowNature = p.nature().toLowerCase().matches(".*brave|quiet|relaxed|sassy.*");

        // For TR Pokemon, we WANT 0 Spe - don't penalize low Spe IV
        if (isTrickRoom || (isSlow && hasSlowNature)) {
            // Only check other IVs (not speed)
            int goodIvs = 0;
            for (var entry : ivs.entrySet()) {
                if (!entry.getKey().equals("spe") && entry.getValue() >= 20) {
                    goodIvs++;
                }
            }
            return goodIvs >= 3; // At least 3 good non-speed IVs
        }

        // For normal Pokemon, check overall IV quality
        double ivPct = p.ivPercent();
        if (ivPct >= 0.80) return true; // 80%+ is fine

        // Accept if has good nature and ability even with lower IVs
        boolean goodNature = isCompetitiveNature(p.nature());
        boolean goodAbility = hasCompetitiveAbility(p);
        return goodNature && goodAbility && ivPct >= 0.60;
    }

    /**
     * Score individual Pokemon strength for pool ranking.
     */
    private static double scoreIndividual(PokemonView p) {
        double score = 0;

        // Stats contribution
        int totalStats = p.attack() + p.defence() + p.specialAttack() +
                        p.specialDefence() + p.speed() + p.maxHp();
        score += Math.min(0.3, totalStats / 2000.0);

        // IV contribution
        score += p.ivPercent() * 0.2;

        // Nature contribution
        if (isCompetitiveNature(p.nature())) score += 0.15;

        // Ability contribution
        if (hasCompetitiveAbility(p)) score += 0.15;

        // Moves contribution
        long damagingMoves = p.moves().stream()
            .filter(m -> m != null && m.isUsable() && m.isDamaging()).count();
        score += Math.min(0.2, damagingMoves * 0.05);

        return score;
    }

    private static void backtrack(
            List<OptimizedTeam> teams,
            Map<String, OptimalSet> bestSets,
            List<OptimalSet> current,
            List<String> remaining,
            int start,
            int teamSize,
            Format format,
            Meta meta,
            int[] counter) {

        if (current.size() == teamSize) {
            counter[0]++;
            if (counter[0] <= MAX_COMBINATIONS) {
                teams.add(new OptimizedTeam(new ArrayList<>(current), format, meta));
            }
            return;
        }

        // Early exit if we have too many combinations
        if (counter[0] > MAX_COMBINATIONS * 3) return;

        for (int i = start; i < remaining.size(); i++) {
            OptimalSet set = bestSets.get(remaining.get(i));
            if (set == null) continue;

            if (!isViableAddition(current, set, format, meta)) continue;

            current.add(set);
            backtrack(teams, bestSets, current, remaining, i + 1, teamSize, format, meta, counter);
            current.remove(current.size() - 1);
        }
    }

    private static boolean isViableAddition(List<OptimalSet> current, OptimalSet candidate, Format format, Meta meta) {
        int sharedWeaknesses = 0;
        for (OptimalSet existing : current) {
            sharedWeaknesses += countSharedWeaknesses(existing, candidate);
        }
        if (sharedWeaknesses > 2) return false;

        if (format == Format.SINGLES) {
            long wallbreakers = current.stream().filter(s -> s.role == Role.WALLBREAKER).count();
            long walls = current.stream().filter(s -> s.role == Role.WALL).count();
            long cleaners = current.stream().filter(s -> s.role == Role.CLEANER).count();
            long pivots = current.stream().filter(s -> s.role == Role.PIVOT).count();

            if (candidate.role == Role.WALLBREAKER && wallbreakers >= 2) return false;
            if (candidate.role == Role.WALL && walls >= 2) return false;
            if (candidate.role == Role.CLEANER && cleaners >= 2) return false;
            if (candidate.role == Role.PIVOT && pivots >= 1) return false;
        } else {
            long supporters = current.stream().filter(s -> s.role == Role.SUPPORT).count();
            long attackers = current.stream().filter(s -> s.role == Role.ATTACKER).count();
            long speedControl = current.stream().filter(s -> s.hasSpeedControl).count();
            long fakeOut = current.stream().filter(s -> s.hasFakeOut).count();
            long redirect = current.stream().filter(s -> s.hasRedirect).count();

            if (candidate.role == Role.SUPPORT && supporters >= 2) return false;
            if (candidate.role == Role.ATTACKER && attackers >= 3) return false;
            if (candidate.hasSpeedControl && speedControl >= 1) return false;
            if (candidate.hasFakeOut && fakeOut >= 1) return false;
            if (candidate.hasRedirect && redirect >= 1) return false;
        }

        return true;
    }

    private static int countSharedWeaknesses(OptimalSet a, OptimalSet b) {
        int shared = 0;
        for (PokemonType type : PokemonType.values()) {
            double effA = a.getTypeEffectiveness(type);
            double effB = b.getTypeEffectiveness(type);
            if (effA >= 2.0 && effB >= 2.0) shared++;
        }
        return shared;
    }

    static void calculateScore(OptimizedTeam team) {
        double score = 0.0;

        score += team.typeCoverageScore() * 0.25;
        score += team.speedControlScore() * 0.20;
        score += team.hazardControlScore() * 0.15;
        score += team.metaWinrateScore() * 0.20;
        score += team.synergyScore() * 0.10;
        score += team.flexibilityScore() * 0.10;

        team.estimatedWinrate = Math.min(0.95, Math.max(0.35, score));
    }

    private static OptimalSet findOptimalSet(PokemonView pokemon, Format format) {
        return new OptimalSet(pokemon, format);
    }

    // Helper methods for PokemonView - NOW USES REAL DATA!
    private static Map<String, Integer> getIvs(PokemonView p) {
        return p.ivs().isEmpty() 
            ? Map.of("hp", 31, "atk", 31, "def", 31, "spa", 31, "spd", 31, "spe", 31)
            : p.ivs();
    }

    private static double ivPercent(PokemonView p) {
        return p.ivPercent() * 100.0; // Returns 0-100
    }

    private static String getNature(PokemonView p) {
        return p.nature();
    }

    private static boolean isCompetitiveNature(String nature) {
        if (nature == null) return false;
        return switch (nature.toLowerCase()) {
            // Standard offensive
            case "adamant", "jolly", "timid", "modest", "hasty", "naive",
            // Defensive
                 "bold", "impish", "careful", "calm",
            // Trick Room (speed reducing)
                 "brave", "quiet", "relaxed", "sassy",
            // Neutral but usable
                 "mild", "rash", "lonely", "naughty" -> true;
            default -> false;
        };
    }

    private static boolean hasCompetitiveAbility(PokemonView p) {
        String ability = p.ability().toLowerCase();
        return switch (ability) {
            case "intimidate", "levitate", "regenerator", "magic_bounce",
                 "unaware", "multiscale", "protean", "libero", "huge_power",
                 "pure_power", "speed_boost", "contrary", "technician",
                 "adaptability", "sheer_force", "magic_guard", "poison_heal",
                 "toxic_boost", "flare_boost", "guts", "quick_feet",
                 "sand_rush", "swift_swim", "chlorophyll", "solar_power",
                 "protosynthesis", "quark_drive", "hadron_engine", "orichalcum_pulse",
                 "supreme_overlord", "costar", "commander", "zerotohero" -> true;
            default -> false;
        };
    }

    private static boolean hasViableMoveset(PokemonView p) {
        return p.moves().stream().anyMatch(m -> m != null && m.isUsable() && m.isDamaging());
    }

    static double clampScale(double scale) {
        return Math.max(0.4, Math.min(2.5, scale));
    }
}