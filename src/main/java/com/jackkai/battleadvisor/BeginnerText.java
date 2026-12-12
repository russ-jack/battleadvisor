package com.jackkai.battleadvisor;

/** Short Spanish explanations for players who do not know competitive jargon. */
public final class BeginnerText {
    private BeginnerText() {
    }

    public static String effectiveness(double multiplier) {
        if (multiplier <= 0.0D) {
            return "no afecta";
        }
        if (multiplier >= 4.0D) {
            return "es doble súper eficaz";
        }
        if (multiplier >= 2.0D) {
            return "es súper eficaz";
        }
        if (multiplier < 1.0D) {
            return "es poco eficaz";
        }
        return "tiene daño normal";
    }

    /** E2 -> Equipo 2; C5-H28 -> Caja 5, hueco 28. */
    public static String location(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Ubicación desconocida";
        }
        String value = raw.trim().toUpperCase();
        if (value.matches("E\\d+")) {
            return "Equipo " + value.substring(1);
        }
        if (value.matches("C\\d+-H\\d+")) {
            int separator = value.indexOf("-H");
            return "Caja " + value.substring(1, separator) + " · Hueco " + value.substring(separator + 2);
        }
        return value;
    }

    public static String recommendationReason(DamageAndMatchupEngine.BattleAnalysis analysis) {
        if (analysis == null) {
            return "";
        }
        if (analysis.shouldSwitch() && analysis.switchRecommendation() != null) {
            DamageAndMatchupEngine.SwitchRecommendation change = analysis.switchRecommendation();
            return "Cambia a " + change.pokemon().name() + ": ofrece una jugada más segura o termina antes el combate.";
        }
        DamageAndMatchupEngine.MoveAnalysis move = analysis.bestMove();
        if (move != null && move.isDamaging() && move.maxDamage() > 0) {
            return "Usa " + move.move().displayNameEs() + ": " + effectiveness(move.effectiveness())
                + " y quita aproximadamente " + Math.round(move.averagePercent()) + "% de sus PS.";
        }
        return analysis.reasonEs();
    }
}
