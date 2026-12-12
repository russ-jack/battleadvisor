package com.jackkai.battleadvisor;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the localized lines that Cobblemon writes to its battle log.
 *
 * <p>The log can arrive both from {@code ClientBattle.getMessages()} and from
 * ordinary game chat, and its exact shape depends on the language and on the
 * server. This parser therefore accepts the English and Spanish forms, with or
 * without the {@code [Actor]} prefix, and with move names wrapped in brackets,
 * for example:</p>
 *
 * <pre>
 * [Crobat] ¡Crobat ha usado Tajo Aéreo en Tyranitar de Enoch!
 * [Barco... de Jack_kai ha usado [Roca Afilada] en Crobat!
 * The opposing Toxapex used Scald!
 * Toxapex revealed Black Sludge!
 * </pre>
 *
 * <p>It is deliberately free of Minecraft classes so the formats can be unit
 * tested without launching the game.</p>
 */
public final class BattleLogParser {
    private static final Pattern PREFIX = Pattern.compile("^\\s*\\[[^\\]]*\\]\\s*");
    private static final Pattern USED_ES = Pattern.compile(
        "(?iu)^\\s*¡?\\s*(.+?)\\s+(?:ha\\s+usado|us[óo])\\s+(?:el\\s+movimiento\\s+)?(.+?)(?:\\s+en\\s+(.+?))?\\s*[!.]?\\s*$"
    );
    private static final Pattern USED_EN = Pattern.compile(
        "(?iu)^\\s*(.+?)\\s+used\\s+(?:the\\s+move\\s+)?(.+?)(?:\\s+on\\s+(.+?))?\\s*[!.]?\\s*$"
    );
    private static final Pattern REVEAL_ES_ACTOR = Pattern.compile(
        "(?iu)^\\s*(.+?)\\s+(?:ha\\s+revelado|revel[óo])\\s+(?:el\\s+movimiento\\s+)?(.+?)\\s*[!.]?\\s*$"
    );
    private static final Pattern REVEAL_ES_IMPERSONAL = Pattern.compile(
        "(?iu)^\\s*(?:se\\s+ha\\s+revelado)\\s+(?:el\\s+movimiento\\s+)?(.+?)(?:\\s+de\\s+[^!]+?)?\\s*[!.]?\\s*$"
    );
    private static final Pattern REVEAL_EN_ACTOR = Pattern.compile(
        "(?iu)^\\s*(.+?)\\s+(?:revealed|has\\s+revealed)\\s+(?:the\\s+move\\s+)?(.+?)\\s*[!.]?\\s*$"
    );
    private static final Pattern REVEAL_EN_IMPERSONAL = Pattern.compile(
        "(?iu)^\\s*(?:the\\s+move\\s+)?(.+?)\\s+was\\s+revealed\\s*[!.]?\\s*$"
    );
    private static final Pattern TURN = Pattern.compile("(?iu)\\bturn(?:o)?\\s*(\\d{1,3})\\b");

    private BattleLogParser() {
    }

    /** One move mention extracted from a battle-log line. */
    public record MoveUse(String actor, String moveName, String target, boolean revealed) {
    }

    /**
     * Parses a line that says that somebody used or revealed a move.
     *
     * @return the parsed use, or {@code null} when the line is unrelated
     */
    public static MoveUse parseMoveUse(String rawLine) {
        if (TextUtils.nullOrBlank(rawLine)) {
            return null;
        }
        String line = cleanLine(rawLine);
        if (line.isEmpty()) {
            return null;
        }

        MoveUse use = match(USED_ES, line, false);
        if (use != null) {
            return use;
        }
        use = match(USED_EN, line, false);
        if (use != null) {
            return use;
        }
        // Check the impersonal forms first: "Se ha revelado X" also contains
        // "ha revelado", which the actor pattern would parse as actor "Se".
        Matcher impersonal = REVEAL_ES_IMPERSONAL.matcher(line);
        if (impersonal.matches()) {
            String move = stripImpersonalOwner(cleanMoveName(impersonal.group(1)));
            if (!move.isEmpty()) {
                return new MoveUse("", move, "", true);
            }
        }
        impersonal = REVEAL_EN_IMPERSONAL.matcher(line);
        if (impersonal.matches()) {
            String move = stripImpersonalOwner(cleanMoveName(impersonal.group(1)));
            if (!move.isEmpty()) {
                return new MoveUse("", move, "", true);
            }
        }

        use = match(REVEAL_ES_ACTOR, line, true);
        if (use != null) {
            return use;
        }
        use = match(REVEAL_EN_ACTOR, line, true);
        if (use != null) {
            return use;
        }
        return null;
    }

    /** Extracts the turn number from a "Turno 4" / "Turn 4" line, or -1. */
    public static int parseTurn(String line) {
        if (TextUtils.nullOrBlank(line)) {
            return -1;
        }
        Matcher matcher = TURN.matcher(line);
        if (!matcher.find()) {
            return -1;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    /** Removes log prefixes such as {@code [Crobat] } and normalizes spaces. */
    public static String cleanLine(String rawLine) {
        if (rawLine == null) {
            return "";
        }
        String value = rawLine.replace('\u00A0', ' ').trim();
        Matcher prefix = PREFIX.matcher(value);
        while (prefix.find()) {
            String tag = TextUtils.normalize(prefix.group());
            // A missing closing bracket can make the "tag" swallow the verb and
            // part of the message. In that case the message itself must be kept.
            if (tag.contains("hausado") || tag.contains("used") || tag.contains("revel")) {
                break;
            }
            value = value.substring(prefix.end()).trim();
            prefix = PREFIX.matcher(value);
        }
        // Some servers truncate the actor tag and leave a bare opening bracket.
        value = value.replaceAll("^\\s*\\[+", "");
        return value.replaceAll("\\s+", " ").trim();
    }

    /** Strips punctuation, quotes and brackets from a raw move name. */
    public static String cleanMoveName(String rawName) {
        if (TextUtils.nullOrBlank(rawName)) {
            return "";
        }
        String value = rawName.replace('\u00A0', ' ').trim();
        value = value.replaceAll("(?iu)^(?:the\\s+move|el\\s+movimiento)\\s+", "");
        // Strip brackets, quotes and sentence punctuation from both ends.
        value = value.replaceAll("^[\\[\\]\"'«»¡!.,;:]+", "");
        value = value.replaceAll("[\\[\\]\"'«»¡!.,;:]+$", "");
        return value.replaceAll("\\s+", " ").trim();
    }

    /**
     * Removes the trainer/possessive part of an actor name:
     * "Crobat de MrArs68" and "MrArs68's Crobat" both become "Crobat".
     */
    public static String cleanActor(String rawActor) {
        if (TextUtils.nullOrBlank(rawActor)) {
            return "";
        }
        String value = rawActor.replace('\u00A0', ' ').trim();
        value = value.replaceAll("^[\\[\\]]+", "");
        value = value.replaceAll("[\\[\\]]+$", "");
        value = value.replaceAll(
            "(?iu)^(?:the\\s+opposing|the\\s+wild|opposing|wild|el\\s+enemigo|la\\s+enemiga|el\\s+rival|la\\s+rival)\\s+",
            ""
        );
        value = value.replaceAll("(?iu)\\s+de\\s+[^\\s]+$", "");
        value = value.replaceAll("(?iu)^[^\\s]+['’]s\\s+", "");
        // Keep the ellipsis used for truncated names ("Barco..."), but remove
        // a single sentence-ending period.
        value = value.replaceAll("(?<!\\.)\\.$", "");
        value = value.replaceAll("[!,;:]+$", "");
        return value.replaceAll("\\s+", " ").trim();
    }

    /**
     * Normalized comparison key used by the tracker to decide whether a move
     * belongs to the opponent, the player, or an ally.
     */
    public static String actorKey(String rawActor) {
        return TextUtils.normalize(cleanActor(rawActor));
    }

    /**
     * "Se ha revelado Bola Sombra de Gengar" can leave the owner attached to
     * the move. Only strip a trailing " de <single word>" (a trainer name);
     * move names such as "Danza de Dragón" keep their second word because the
     * capture is already limited to the text before the owner when possible.
     */
    private static String stripImpersonalOwner(String move) {
        if (move == null) {
            return "";
        }
        String value = move.trim();
        int marker = value.lastIndexOf(" de ");
        if (marker > 0) {
            String owner = value.substring(marker + 4).trim();
            if (!owner.isEmpty() && owner.indexOf(' ') < 0) {
                String shorter = value.substring(0, marker).trim();
                // Prefer the full text when it is itself a move (for example
                // "Danza de Dragón"); otherwise drop the trailing trainer name.
                if (MoveDatabase.get(value) == null && MoveDatabase.get(shorter) != null) {
                    value = shorter;
                }
            }
        }
        return value;
    }

    private static MoveUse match(Pattern pattern, String line, boolean revealed) {
        Matcher matcher = pattern.matcher(line);
        if (!matcher.matches()) {
            return null;
        }
        String actor = cleanActor(matcher.group(1));
        String move = cleanMoveName(matcher.group(2));
        if (move.isEmpty()) {
            return null;
        }
        String target = matcher.groupCount() >= 3 ? cleanActor(matcher.group(3)) : "";
        return new MoveUse(actor, move, target, revealed);
    }

    /** Convenience for logging. */
    static String describe(MoveUse use) {
        if (use == null) {
            return "<none>";
        }
        return String.format(
            Locale.ROOT,
            "%s%s -> %s (%s)",
            use.revealed() ? "revealed " : "",
            use.actor().isEmpty() ? "?" : use.actor(),
            use.moveName(),
            use.target().isEmpty() ? "?" : use.target()
        );
    }
}
