package com.jackkai.battleadvisor;

import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.api.types.ElementalType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Resolves move names found in the battle log into data the engine can use.
 *
 * <p>The hand-written {@link MoveDatabase} only contains the moves that the
 * bundled competitive sets and the tests need. Cobblemon itself knows every
 * move in the game, including its localized name, type, category and power, so
 * the live {@link Moves#all()} registry is the primary source and the local
 * table is only an offline/unit-test fallback. This also respects moves changed
 * or added by DiosesMon, datapacks and other mods.</p>
 *
 * <p>If both sources fail, {@link MoveData#unknown(String)} returns a neutral
 * estimate marked as such, so the move still appears in the revealed list and
 * in the threat analysis instead of silently disappearing.</p>
 */
public final class MoveResolver {
    private static final Logger LOGGER = Logger.getLogger(MoveResolver.class.getName());
    private static volatile Map<String, MoveTemplate> index = Map.of();

    private MoveResolver() {
    }

    /** Rebuilds the localized index; call when a battle starts or the language changes. */
    public static void refresh() {
        index = Map.of();
        buildIndex();
    }

    /**
     * Resolves a raw name from the log. Never returns {@code null} for a
     * non-blank name; unknown names produce a marked estimate.
     */
    public static MoveData resolve(String rawName) {
        String cleaned = BattleLogParser.cleanMoveName(rawName);
        if (cleaned.isEmpty()) {
            return null;
        }

        MoveTemplate template = lookup(cleaned);
        if (template != null) {
            // The live registry wins over the hand-written table: DiosesMon,
            // datapacks and addons can change power, category, priority or PP.
            return fromTemplate(template);
        }

        MoveData curated = MoveDatabase.get(cleaned);
        if (curated != null) {
            return curated;
        }

        // Do not use a substring match here: a custom move such as
        // "Rayo Inventado" must not silently resolve to "Rayo".
        return MoveData.unknown(cleaned);
    }

    /** Converts a Cobblemon move template into the engine's immutable data. */
    public static MoveData fromTemplate(MoveTemplate template) {
        if (template == null) {
            return null;
        }
        ElementalType elementalType = template.getElementalType();
        PokemonType type = elementalType == null ? null : PokemonType.fromId(elementalType.getName());

        String categoryName = template.getDamageCategory() == null
            ? ""
            : template.getDamageCategory().getName();
        MoveData.Category category = MoveData.Category.fromId(categoryName);

        int power = (int) Math.round(template.getPower());
        int accuracy = (int) Math.round(template.getAccuracy());
        String english = TextUtils.defaultIfBlank(template.getName(), "");
        String localized;
        try {
            localized = TextUtils.defaultIfBlank(template.getDisplayName().getString(), english);
        } catch (Exception exception) {
            localized = english;
        }
        if (TextUtils.nullOrBlank(english)) {
            english = localized;
        }

        return new MoveData(
            english,
            english,
            localized,
            type,
            category,
            power,
            accuracy,
            template.getPriority(),
            List.of(localized)
        ).withPp(template.getMaxPp(), template.getMaxPp());
    }

    private static MoveTemplate lookup(String name) {
        Map<String, MoveTemplate> current = index;
        if (current.isEmpty()) {
            current = buildIndex();
        }

        MoveTemplate match = current.get(TextUtils.normalize(name));
        if (match != null) {
            return match;
        }

        // English/showdown ids are indexed directly by Cobblemon.
        try {
            return CobblemonCompat.moveByName(name);
        } catch (Exception exception) {
            LOGGER.log(Level.FINE, "Cobblemon could not resolve move '" + name + "'", exception);
            return null;
        }
    }

    private static Map<String, MoveTemplate> buildIndex() {
        List<MoveTemplate> all;
        try {
            all = CobblemonCompat.allMoves();
        } catch (Throwable throwable) {
            // The registry is populated by a resource reload. Before that call
            // it may be empty; retrying on the next lookup is harmless.
            LOGGER.log(Level.FINE, "Cobblemon move registry is not ready yet", throwable);
            return Map.of();
        }
        if (all == null || all.isEmpty()) {
            return Map.of();
        }

        Map<String, MoveTemplate> built = new HashMap<>(all.size() * 3);
        for (MoveTemplate template : all) {
            if (template == null) {
                continue;
            }
            put(built, template.getName(), template);
            if (template.getName() != null) {
                put(built, template.getName().replace(" ", ""), template);
            }
            try {
                put(built, template.getDisplayName().getString(), template);
            } catch (Exception exception) {
                LOGGER.log(Level.FINE, "Could not read localized move name", exception);
            }
        }
        index = built;
        return built;
    }

    private static void put(Map<String, MoveTemplate> map, String name, MoveTemplate template) {
        String key = TextUtils.normalize(name);
        if (key.length() >= 3) {
            map.putIfAbsent(key, template);
        }
    }
}
