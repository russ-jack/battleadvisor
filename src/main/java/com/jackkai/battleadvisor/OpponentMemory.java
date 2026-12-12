package com.jackkai.battleadvisor;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-battle memory of what the opponent has revealed. It survives switches
 * (keyed by species) and also keeps global sets for the HUD.
 *
 * <p>Cobblemon sends already-localized battle messages, so the parser accepts
 * the English and Spanish formats used by the mod and keeps the raw move name
 * when no translation is available. Display and stat resolution happens later
 * through {@link MoveResolver}.</p>
 */
public final class OpponentMemory {
    private final Map<String, Set<String>> movesBySpecies = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Integer>> moveUsesBySpecies = new ConcurrentHashMap<>();
    private final Map<String, String> lastMoveBySpecies = new ConcurrentHashMap<>();
    private final Map<String, String> itemBySpecies = new ConcurrentHashMap<>();
    private final Map<String, String> abilityBySpecies = new ConcurrentHashMap<>();
    private final Set<String> globalMoves = ConcurrentHashMap.newKeySet();
    private final Set<String> globalItems = ConcurrentHashMap.newKeySet();

    public void recordMove(String speciesKey, String rawMoveName) {
        String move = BattleLogParser.cleanMoveName(rawMoveName);
        if (move.isEmpty()) {
            return;
        }
        globalMoves.add(move);
        if (!TextUtils.nullOrBlank(speciesKey)) {
            String species = TextUtils.normalize(speciesKey);
            movesBySpecies.computeIfAbsent(species, key -> ConcurrentHashMap.newKeySet()).add(move);
            MoveData resolved = MoveResolver.resolve(move);
            String moveKey = resolved == null ? TextUtils.normalize(move) : resolved.id();
            moveUsesBySpecies.computeIfAbsent(species, key -> new ConcurrentHashMap<>())
                .merge(moveKey, 1, Integer::sum);
            lastMoveBySpecies.put(species, moveKey);
        }
    }

    /** Internal id of the last move used by this species, or an empty string. */
    public String getLastMove(String speciesKey) {
        return lastMoveBySpecies.getOrDefault(TextUtils.normalize(speciesKey), "");
    }

    /** Number of times the opponent used this move during the current battle. */
    public int getMoveUses(String speciesKey, String rawMoveName) {
        if (TextUtils.nullOrBlank(speciesKey) || TextUtils.nullOrBlank(rawMoveName)) {
            return 0;
        }
        Map<String, Integer> uses = moveUsesBySpecies.get(TextUtils.normalize(speciesKey));
        if (uses == null) {
            return 0;
        }
        MoveData resolved = MoveResolver.resolve(rawMoveName);
        String moveKey = resolved == null ? TextUtils.normalize(rawMoveName) : resolved.id();
        return uses.getOrDefault(moveKey, 0);
    }

    public void recordItem(String speciesKey, String rawItemName) {
        if (TextUtils.nullOrBlank(rawItemName)) {
            return;
        }
        String itemId = ItemDatabase.canonicalId(rawItemName);
        globalItems.add(itemId);
        if (!TextUtils.nullOrBlank(speciesKey)) {
            itemBySpecies.put(TextUtils.normalize(speciesKey), itemId);
        }
    }

    /**
     * Parses a battle-log line and updates the memory when it contains a move
     * or an item reveal. Safe to call with null/blank lines.
     */
    public void parseLine(String line, String speciesKey, boolean opponentLine) {
        if (TextUtils.nullOrBlank(line)) {
            return;
        }

        if (!opponentLine) {
            return;
        }

        BattleLogParser.MoveUse use = BattleLogParser.parseMoveUse(line);
        if (use != null) {
            recordMove(speciesKey, use.moveName());
        }

        ItemDatabase.ItemInfo item = ItemDatabase.findInText(line);
        if (item != null) {
            recordItem(speciesKey, item.id());
        }
    }

    public Set<String> getMoves(String speciesKey) {
        if (!TextUtils.nullOrBlank(speciesKey)) {
            Set<String> moves = movesBySpecies.get(TextUtils.normalize(speciesKey));
            return moves == null || moves.isEmpty() ? Set.of() : Set.copyOf(moves);
        }
        return Set.copyOf(globalMoves);
    }

    public Set<String> getGlobalMoves() {
        return Set.copyOf(globalMoves);
    }

    public void recordAbility(String speciesKey, String abilityId) {
        if (!TextUtils.nullOrBlank(speciesKey) && !TextUtils.nullOrBlank(abilityId)) {
            abilityBySpecies.put(TextUtils.normalize(speciesKey), TextUtils.normalize(abilityId));
        }
    }

    /** Revealed ability, or empty when only a species assumption is available. */
    public String getAbility(String speciesKey) {
        return abilityBySpecies.getOrDefault(TextUtils.normalize(speciesKey), "");
    }

    public String getItem(String speciesKey) {
        if (!TextUtils.nullOrBlank(speciesKey)) {
            return itemBySpecies.getOrDefault(TextUtils.normalize(speciesKey), "");
        }
        return globalItems.stream().findFirst().orElse("");
    }

    public Set<String> getGlobalItems() {
        return Set.copyOf(globalItems);
    }

    public boolean hasItem(String itemId) {
        return globalItems.contains(ItemDatabase.canonicalId(itemId));
    }

    public void clear() {
        movesBySpecies.clear();
        moveUsesBySpecies.clear();
        lastMoveBySpecies.clear();
        itemBySpecies.clear();
        abilityBySpecies.clear();
        globalMoves.clear();
        globalItems.clear();
    }

}
