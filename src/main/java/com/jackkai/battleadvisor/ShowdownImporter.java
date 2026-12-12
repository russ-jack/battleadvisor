package com.jackkai.battleadvisor;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Import/export teams in Pokemon Showdown format.
 * Supports full paste parsing and generation.
 */
public final class ShowdownImporter {
    private ShowdownImporter() {}

    public record ImportedSet(
        String species,
        String nickname,
        String item,
        String ability,
        String nature,
        Map<String, Integer> evs,
        Map<String, Integer> ivs,
        List<String> moves,
        int level,
        boolean shiny
    ) {}

    /**
     * Parse a Showdown paste into sets.
     */
    public static List<ImportedSet> parse(String paste) {
        List<ImportedSet> sets = new ArrayList<>();
        String[] blocks = paste.split("\\n\\s*\\n");

        for (String block : blocks) {
            ImportedSet set = parseSet(block.trim());
            if (set != null) {
                sets.add(set);
            }
        }
        return sets;
    }

    private static ImportedSet parseSet(String block) {
        if (block.isEmpty()) return null;

        String[] lines = block.split("\\n");
        String species = "";
        String nickname = "";
        String item = "";
        String ability = "";
        String nature = "";
        Map<String, Integer> evs = new LinkedHashMap<>();
        Map<String, Integer> ivs = new LinkedHashMap<>();
        List<String> moves = new ArrayList<>();
        int level = 100;
        boolean shiny = false;

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            // First line: Name (Nickname) @ Item
            if (species.isEmpty() && !line.startsWith("-") && !line.contains(":")) {
                Pattern pattern = Pattern.compile("^(.+?)(?:\\s*\\((.+?)\\))?(?:\\s*@\\s*(.+))?$");
                Matcher m = pattern.matcher(line);
                if (m.matches()) {
                    species = m.group(1).trim();
                    if (m.group(2) != null) {
                        nickname = species;
                        species = m.group(2).trim();
                    }
                    if (m.group(3) != null) {
                        item = m.group(3).trim();
                    }
                }
                continue;
            }

            // Ability
            if (line.startsWith("Ability:")) {
                ability = line.substring(8).trim();
                continue;
            }

            // Level
            if (line.startsWith("Level:")) {
                try {
                    level = Integer.parseInt(line.substring(6).trim());
                } catch (NumberFormatException ignored) {}
                continue;
            }

            // Shiny
            if (line.equalsIgnoreCase("Shiny: Yes")) {
                shiny = true;
                continue;
            }

            // EVs
            if (line.startsWith("EVs:")) {
                evs = parseStats(line.substring(4).trim(), false);
                continue;
            }

            // IVs
            if (line.startsWith("IVs:")) {
                ivs = parseStats(line.substring(4).trim(), true);
                continue;
            }

            // Nature
            if (line.endsWith(" Nature")) {
                nature = line.replace(" Nature", "").trim();
                continue;
            }

            // Moves
            if (line.startsWith("-")) {
                moves.add(line.substring(1).trim());
            }
        }

        if (species.isEmpty()) return null;

        return new ImportedSet(species, nickname, item, ability, nature, evs, ivs, moves, level, shiny);
    }

    private static Map<String, Integer> parseStats(String text, boolean isIvs) {
        Map<String, Integer> stats = new LinkedHashMap<>();
        String[] parts = text.split("/");

        Map<String, String> labelMap = Map.of(
            "HP", "hp", "Atk", "atk", "Def", "def",
            "SpA", "spa", "SpD", "spd", "Spe", "spe",
            "SAtk", "spa", "SDef", "spd"
        );

        for (String part : parts) {
            part = part.trim();
            String[] tokens = part.split("\\s+");
            if (tokens.length >= 2) {
                try {
                    int value = Integer.parseInt(tokens[0]);
                    String label = tokens[1];
                    String key = labelMap.get(label);
                    if (key != null) {
                        stats.put(key, isIvs ? value : value);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        return stats;
    }

    /**
     * Export a team to Showdown format.
     */
    public static String export(TeamOptimizerEngine.OptimizedTeam team) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < team.members.size(); i++) {
            var member = team.members.get(i);
            sb.append(exportSet(member));
            if (i < team.members.size() - 1) {
                sb.append("\n\n");
            }
        }
        return sb.toString();
    }

    private static String exportSet(TeamOptimizerEngine.OptimalSet member) {
        StringBuilder sb = new StringBuilder();

        // Name @ Item
        sb.append(member.pokemon.name());
        if (member.item != null && !member.item.isEmpty()) {
            sb.append(" @ ").append(capitalize(member.item));
        }
        sb.append("\n");

        // Ability
        sb.append("Ability: ").append(capitalize(member.ability)).append("\n");

        // Level
        sb.append("Level: ").append(member.pokemon.level()).append("\n");

        // EVs
        if (!member.evs.isEmpty()) {
            sb.append("EVs: ").append(formatStats(member.evs, false)).append("\n");
        }

        // Nature
        sb.append(capitalize(member.nature)).append(" Nature\n");

        // IVs (only if not all 31)
        if (!member.ivs.isEmpty() && member.ivs.values().stream().anyMatch(v -> v < 31)) {
            sb.append("IVs: ").append(formatStats(member.ivs, true)).append("\n");
        }

        // Moves
        for (var move : member.moves) {
            sb.append("- ").append(capitalize(move.name())).append("\n");
        }

        return sb.toString().trim();
    }

    private static String formatStats(Map<String, Integer> stats, boolean isIvs) {
        String[] order = {"hp", "atk", "def", "spa", "spd", "spe"};
        String[] labels = {"HP", "Atk", "Def", "SpA", "SpD", "Spe"};
        List<String> parts = new ArrayList<>();

        for (int i = 0; i < order.length; i++) {
            String key = order[i];
            int value = stats.getOrDefault(key, isIvs ? 31 : 0);
            if (isIvs || value > 0) {
                if (isIvs && value == 31) continue; // Skip perfect IVs
                parts.add(value + " " + labels[i]);
            }
        }
        return String.join(" / ", parts);
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Arrays.stream(s.replace('_', ' ').split(" "))
            .map(word -> word.isEmpty() ? word :
                word.substring(0, 1).toUpperCase() + word.substring(1).toLowerCase())
            .reduce((a, b) -> a + " " + b)
            .orElse(s);
    }

    /**
     * Generate a shareable team code (Base64 encoded).
     */
    public static String generateShareCode(TeamOptimizerEngine.OptimizedTeam team) {
        String showdown = export(team);
        return Base64.getEncoder().encodeToString(showdown.getBytes());
    }

    /**
     * Import from a share code.
     */
    public static List<ImportedSet> importShareCode(String code) {
        try {
            String decoded = new String(Base64.getDecoder().decode(code));
            return parse(decoded);
        } catch (Exception e) {
            return List.of();
        }
    }
}
