package com.jackkai.battleadvisor;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Detects opponent's likely set based on revealed moves, ability, and item.
 * This is what professional players do mentally - now automated.
 */
public final class OpponentSetDetector {
    private OpponentSetDetector() {}

    public record SetPrediction(
        String setName,
        double probability,      // 0.0 - 1.0
        List<String> expectedMoves,
        String expectedItem,
        String expectedAbility,
        String expectedNature,
        String threat,           // What this set does
        String counter           // How to counter it
    ) {}

    /**
     * Predict opponent's set based on revealed information.
     */
    public static List<SetPrediction> predict(String speciesId, Set<String> revealedMoves,
                                               String revealedItem, String revealedAbility) {
        List<SetPrediction> predictions = new ArrayList<>();

        // Get all known sets for this species
        List<VGCSetDatabase.VGCSet> vgcSets = VGCSetDatabase.getSets(speciesId);
        List<CompetitiveSetDatabase.IdealSet> singlesSets = CompetitiveSetDatabase.getSets(speciesId);

        // Score each set based on matching moves
        for (var set : vgcSets) {
            double score = scoreSet(set.moves(), revealedMoves, set.item(), revealedItem,
                                   set.ability(), revealedAbility);
            if (score > 0.1) {
                predictions.add(new SetPrediction(
                    set.setName(),
                    score,
                    set.moves(),
                    set.item(),
                    set.ability(),
                    set.nature(),
                    set.notes(),
                    generateCounterAdvice(set)
                ));
            }
        }

        for (var set : singlesSets) {
            double score = scoreSet(set.moves(), revealedMoves, set.item(), revealedItem,
                                   set.ability(), revealedAbility);
            if (score > 0.1) {
                predictions.add(new SetPrediction(
                    set.setName(),
                    score,
                    set.moves(),
                    set.item(),
                    set.ability(),
                    set.nature(),
                    set.notes(),
                    generateCounterAdvice(set)
                ));
            }
        }

        // Sort by probability
        predictions.sort(Comparator.comparingDouble(SetPrediction::probability).reversed());

        // Normalize probabilities
        double total = predictions.stream().mapToDouble(SetPrediction::probability).sum();
        if (total > 0) {
            final double t = total;
            return predictions.stream()
                .map(p -> new SetPrediction(p.setName(), p.probability() / t,
                    p.expectedMoves(), p.expectedItem(), p.expectedAbility(),
                    p.expectedNature(), p.threat(), p.counter()))
                .collect(Collectors.toList());
        }

        return predictions;
    }

    private static double scoreSet(List<String> setMoves, Set<String> revealedMoves,
                                   String setItem, String revealedItem,
                                   String setAbility, String revealedAbility) {
        double score = 0.0;

        // Move matching (most important)
        int matchedMoves = 0;
        for (String move : revealedMoves) {
            for (String setMove : setMoves) {
                if (normalize(move).equals(normalize(setMove))) {
                    matchedMoves++;
                    break;
                }
            }
        }

        // Base score from move matches
        if (revealedMoves.size() > 0) {
            score += (double) matchedMoves / revealedMoves.size() * 0.6;
        }

        // Bonus for matching multiple moves
        if (matchedMoves >= 2) score += 0.2;
        if (matchedMoves >= 3) score += 0.15;

        // Item matching
        if (revealedItem != null && !revealedItem.isEmpty()) {
            if (normalize(setItem).equals(normalize(revealedItem))) {
                score += 0.15;
            } else {
                score -= 0.1; // Penalty for wrong item
            }
        }

        // Ability matching
        if (revealedAbility != null && !revealedAbility.isEmpty()) {
            if (normalize(setAbility).equals(normalize(revealedAbility))) {
                score += 0.1;
            } else {
                score -= 0.05; // Small penalty for wrong ability
            }
        }

        return Math.max(0, Math.min(1, score));
    }

    private static String normalize(String s) {
        if (s == null) return "";
        return s.toLowerCase().replace(' ', '_').replace('-', '_').trim();
    }

    private static String generateCounterAdvice(VGCSetDatabase.VGCSet set) {
        StringBuilder sb = new StringBuilder();

        if (set.hasFakeOut()) {
            sb.append("⚠️ Tiene Fake Out - considera Inner Focus o Protect. ");
        }
        if (set.hasSpeedControl()) {
            sb.append("⚡ Tiene speed control - Taunt o tu propio speed control. ");
        }
        if (set.hasRedirect()) {
            sb.append("🎯 Tiene redirect - ataca al otro slot o usa spread moves. ");
        }
        if (set.archetype().equals("trick_room")) {
            sb.append("🐌 Trick Room - Taunt al setter o usa tu propio TR. ");
        }
        if (set.archetype().equals("rain")) {
            sb.append("🌧️ Rain team - cambia el clima o usa Grass/Electric. ");
        }
        if (set.archetype().equals("sun")) {
            sb.append("☀️ Sun team - cambia el clima o usa Water/Rock. ");
        }

        if (sb.isEmpty()) {
            sb.append("Analiza sus movimientos y adapta tu estrategia.");
        }

        return sb.toString();
    }

    private static String generateCounterAdvice(CompetitiveSetDatabase.IdealSet set) {
        StringBuilder sb = new StringBuilder();

        if (set.archetype().equals("trick_room")) {
            sb.append("🐌 Trick Room - Taunt al setter o usa tu propio TR. ");
        }
        if (set.archetype().equals("rain")) {
            sb.append("🌧️ Rain team - cambia el clima o usa Grass/Electric. ");
        }
        if (set.archetype().equals("sun")) {
            sb.append("☀️ Sun team - cambia el clima o usa Water/Rock. ");
        }
        if (set.archetype().equals("sand")) {
            sb.append("🏜️ Sand team - cambia el clima o usa Water/Grass. ");
        }

        if (set.role().equals("Setup Sweeper")) {
            sb.append("⚠️ Setup sweeper - no le des turnos gratis. ");
        }
        if (set.role().equals("Wall")) {
            sb.append("🧱 Wall - usa taunt o atacantes específicos. ");
        }

        if (sb.isEmpty()) {
            sb.append("Analiza sus movimientos y adapta tu estrategia.");
        }

        return sb.toString();
    }

    /**
     * Get threat assessment for opponent's team using REAL Smogon data.
     */
    public static String assessThreat(List<SetPrediction> predictions) {
        if (predictions.isEmpty()) {
            return "❓ Set desconocido - juega con cautela";
        }

        SetPrediction top = predictions.get(0);
        double confidence = top.probability();

        if (confidence >= 0.8) {
            return "🎯 " + top.setName() + " (" + (int)(confidence * 100) + "% seguro) - " + top.counter();
        } else if (confidence >= 0.5) {
            return "⚠️ Probablemente " + top.setName() + " (" + (int)(confidence * 100) + "%) - " + top.counter();
        } else {
            return "❓ Set incierto - posibilidades: " +
                   predictions.stream().limit(2).map(p -> p.setName()).collect(Collectors.joining(" o "));
        }
    }

    /**
     * Get threat assessment using Smogon usage data (MORE ACCURATE).
     */
    public static String assessThreatWithSmogon(String speciesId, Set<String> revealedMoves,
                                                 String revealedItem, String format) {
        // Get usage-based predictions
        List<String> predictedMoves = SmogonDataProvider.getPredictedMoves(speciesId, format, 4);
        String likelySet = SmogonDataProvider.getMostLikelySet(speciesId, format);

        if (predictedMoves.isEmpty()) {
            return assessThreat(predict(speciesId, revealedMoves, revealedItem, null));
        }

        StringBuilder sb = new StringBuilder();
        sb.append("📊 ").append(likelySet).append(" (basado en datos de Smogon)\n");

        // Check which predicted moves match revealed
        List<String> confirmedMoves = new ArrayList<>();
        for (String move : predictedMoves) {
            for (String revealed : revealedMoves) {
                if (normalize(move).equals(normalize(revealed))) {
                    confirmedMoves.add(move);
                    break;
                }
            }
        }

        if (!confirmedMoves.isEmpty()) {
            sb.append("✅ Confirmados: ").append(String.join(", ", confirmedMoves)).append("\n");
        }

        // Predict remaining moves
        List<String> remaining = predictedMoves.stream()
            .filter(m -> !confirmedMoves.contains(m))
            .toList();
        if (!remaining.isEmpty()) {
            sb.append("🔮 Probables: ").append(String.join(", ", remaining));
        }

        return sb.toString();
    }

    /**
     * Get recommended action based on predictions.
     */
    public static String getRecommendedAction(List<SetPrediction> predictions, PokemonView myPokemon) {
        if (predictions.isEmpty()) {
            return "Sin información suficiente. Observa sus movimientos.";
        }

        SetPrediction top = predictions.get(0);

        // Check if we can counter
        for (String move : top.expectedMoves()) {
            // Check if opponent has SE against us
            // This is simplified - would need type data
        }

        return "Contra " + top.setName() + ": " + top.counter();
    }
}
