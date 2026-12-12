package com.jackkai.battleadvisor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Human-readable offensive matchups against one or two defending types. */
public final class TypeMatchupGuide {
    private TypeMatchupGuide() {
    }

    public record Entry(PokemonType attack, double effectiveness) {
    }

    public record Summary(
        List<Entry> effectiveAttacks,
        List<Entry> resistedAttacks,
        List<Entry> immuneAttacks
    ) {
        public Summary {
            effectiveAttacks = List.copyOf(effectiveAttacks);
            resistedAttacks = List.copyOf(resistedAttacks);
            immuneAttacks = List.copyOf(immuneAttacks);
        }

        public boolean isEmpty() {
            return effectiveAttacks.isEmpty() && resistedAttacks.isEmpty() && immuneAttacks.isEmpty();
        }
    }

    public static Summary against(List<PokemonType> defendingTypes) {
        if (defendingTypes == null || defendingTypes.isEmpty()) {
            return new Summary(List.of(), List.of(), List.of());
        }
        List<Entry> effective = new ArrayList<>();
        List<Entry> resisted = new ArrayList<>();
        List<Entry> immune = new ArrayList<>();
        for (PokemonType attack : PokemonType.values()) {
            double multiplier = PokemonType.effectivenessAgainst(attack, defendingTypes);
            if (multiplier > 1.0D) {
                effective.add(new Entry(attack, multiplier));
            } else if (multiplier <= 0.0D) {
                immune.add(new Entry(attack, multiplier));
            } else if (multiplier < 1.0D) {
                resisted.add(new Entry(attack, multiplier));
            }
        }
        effective.sort(Comparator.comparingDouble(Entry::effectiveness).reversed());
        resisted.sort(Comparator.comparingDouble(Entry::effectiveness));
        return new Summary(effective, resisted, immune);
    }

    /** Compact Spanish labels such as "Acero 2x · Veneno 2x". */
    public static String format(List<Entry> entries, int limit) {
        if (entries == null || entries.isEmpty() || limit <= 0) {
            return "—";
        }
        return entries.stream()
            .limit(limit)
            .map(entry -> entry.attack().getDisplayNameEs() + " "
                + PokemonType.formatMultiplier(entry.effectiveness()))
            .reduce((left, right) -> left + " · " + right)
            .orElse("—");
    }
}
