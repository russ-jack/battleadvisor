package com.jackkai.battleadvisor;

import com.cobblemon.mod.common.api.abilities.AbilityTemplate;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Localized ability names used to remember abilities revealed in battle logs. */
public final class AbilityDatabase {
    public record AbilityInfo(String id, String displayEs, String displayEn) {
    }

    private static final Map<String, AbilityInfo> BY_ID = new LinkedHashMap<>();
    private static final List<AbilityInfo> BY_NAME_LENGTH = new ArrayList<>();
    private static volatile Map<String, AbilityInfo> dynamicById = Map.of();
    private static volatile List<AbilityInfo> dynamicByName = List.of();

    static {
        add("levitate", "Levitación", "Levitate");
        add("moldbreaker", "Rompemoldes", "Mold Breaker");
        add("turboblaze", "Turbofuego", "Turboblaze");
        add("teravolt", "Terravoltaje", "Teravolt");
        add("swiftswim", "Nado Rápido", "Swift Swim");
        add("sandrush", "Impulso Arena", "Sand Rush");
        add("sandstream", "Chorro Arena", "Sand Stream");
        add("drizzle", "Llovizna", "Drizzle");
        add("drought", "Sequía", "Drought");
        add("snowwarning", "Nevasca", "Snow Warning");
        add("intimidate", "Intimidación", "Intimidate");
        add("prankster", "Bromista", "Prankster");
        add("technician", "Experto", "Technician");
        add("guts", "Agallas", "Guts");
        add("adaptability", "Adaptabilidad", "Adaptability");
        add("multiscale", "Multiescamas", "Multiscale");
        add("static", "Estática", "Static");
        add("flamebody", "Cuerpo Llama", "Flame Body");
        add("flashfire", "Absorbe Fuego", "Flash Fire");
        add("waterabsorb", "Absorbe Agua", "Water Absorb");
        add("voltabsorb", "Absorbe Electricidad", "Volt Absorb");
        add("stormdrain", "Colector", "Storm Drain");
        add("lightningrod", "Pararrayos", "Lightning Rod");
        add("sapsipper", "Herbívoro", "Sap Sipper");
        add("thickfat", "Sebo", "Thick Fat");
        add("filter", "Filtro", "Filter");
        add("solidrock", "Roca Sólida", "Solid Rock");
        add("wonderguard", "Superguarda", "Wonder Guard");
        add("sturdy", "Robustez", "Sturdy");
        add("clearbody", "Cuerpo Puro", "Clear Body");
        add("infiltrator", "Allanador", "Infiltrator");
        add("cursedbody", "Cuerpo Maldito", "Cursed Body");
        add("shadowtag", "Sombra Trampa", "Shadow Tag");
        add("aerilate", "Piel Celeste", "Aerilate");
        add("toughclaws", "Garras Duras", "Tough Claws");
        add("strongjaw", "Mandíbula Fuerte", "Strong Jaw");
        add("ironfist", "Puño Férreo", "Iron Fist");
        add("supremeoverlord", "General Supremo", "Supreme Overlord");
        add("protosynthesis", "Paleosíntesis", "Protosynthesis");
        add("orichalcumpulse", "Pulso de Oricalco", "Orichalcum Pulse");
        add("hadronengine", "Motor de Hadrones", "Hadron Engine");
        add("deltastream", "Corriente Delta", "Delta Stream");
        add("unseenfist", "Puño Invisible", "Unseen Fist");
        add("purifyingsalt", "Sal Purificadora", "Purifying Salt");
        add("intrepidsword", "Espada Intrépida", "Intrepid Sword");
        add("moxie", "Autoestima", "Moxie");
        add("defiant", "Desafiante", "Defiant");
        add("regenerator", "Regeneración", "Regenerator");
        add("naturalcure", "Cura Natural", "Natural Cure");
        add("magicguard", "Muro Mágico", "Magic Guard");
        add("unaware", "Despiste", "Unaware");
        add("contrary", "Respondón", "Contrary");
        add("serenegrace", "Gracia Serena", "Serene Grace");
        add("poisonheal", "Antídoto", "Poison Heal");
        add("immunity", "Inmunidad", "Immunity");
        add("owntempo", "Ritmo Propio", "Own Tempo");
        add("synchronize", "Sincronía", "Synchronize");
        add("trace", "Rastro", "Trace");
        add("download", "Descarga", "Download");
        add("analytic", "Cálculo Final", "Analytic");
        add("beastboost", "Impulso Ultra", "Beast Boost");
        BY_NAME_LENGTH.sort(Comparator.comparingInt((AbilityInfo info) -> info.displayEs().length() + info.displayEn().length()).reversed());
    }

    private AbilityDatabase() {
    }

    /**
     * Indexes every ability known by Cobblemon, including addon/datapack
     * abilities. Called when a battle starts; the curated table above remains
     * as an offline/unit-test fallback.
     */
    public static void refresh() {
        try {
            List<AbilityTemplate> all = CobblemonCompat.allAbilities();
            if (all == null || all.isEmpty()) {
                return;
            }
            Map<String, AbilityInfo> byId = new LinkedHashMap<>();
            List<AbilityInfo> byName = new ArrayList<>(all.size());
            for (AbilityTemplate template : all) {
                if (template == null || TextUtils.nullOrBlank(template.getName())) {
                    continue;
                }
                String id = TextUtils.normalize(template.getName());
                String rawDisplay = TextUtils.defaultIfBlank(template.getDisplayName(), template.getName());
                String display = rawDisplay.contains(".ability.")
                    ? Component.translatable(rawDisplay).getString()
                    : rawDisplay;
                AbilityInfo info = new AbilityInfo(id, display, template.getName());
                byId.put(id, info);
                byName.add(info);
            }
            byName.sort(Comparator.comparingInt((AbilityInfo info) -> info.displayEs().length()).reversed());
            dynamicById = Map.copyOf(byId);
            dynamicByName = List.copyOf(byName);
        } catch (Throwable throwable) {
            // Registry may not be populated during early client startup. The
            // next battle retries; curated abilities remain available.
            dynamicById = Map.of();
            dynamicByName = List.of();
        }
    }

    private static void add(String id, String es, String en) {
        AbilityInfo info = new AbilityInfo(id, es, en);
        BY_ID.put(id, info);
        BY_NAME_LENGTH.add(info);
    }

    public static AbilityInfo get(String idOrName) {
        if (TextUtils.nullOrBlank(idOrName)) {
            return null;
        }
        String normalized = TextUtils.normalize(idOrName);
        AbilityInfo direct = BY_ID.get(normalized);
        if (direct == null) {
            direct = dynamicById.get(normalized);
        }
        if (direct != null) {
            return direct;
        }
        for (AbilityInfo info : dynamicByName) {
            if (normalized.equals(TextUtils.normalize(info.displayEs()))
                || normalized.equals(TextUtils.normalize(info.displayEn()))) {
                return info;
            }
        }
        for (AbilityInfo info : BY_NAME_LENGTH) {
            if (normalized.equals(TextUtils.normalize(info.displayEs()))
                || normalized.equals(TextUtils.normalize(info.displayEn()))) {
                return info;
            }
        }
        return null;
    }

    /** Finds an ability mentioned by name in a log line, longest names first. */
    public static AbilityInfo findInText(String text) {
        String normalized = TextUtils.normalize(text);
        if (normalized.isEmpty()) {
            return null;
        }
        for (AbilityInfo info : dynamicByName) {
            if (normalized.contains(TextUtils.normalize(info.displayEs()))
                || normalized.contains(TextUtils.normalize(info.displayEn()))
                || normalized.contains(info.id())) {
                return info;
            }
        }
        for (AbilityInfo info : BY_NAME_LENGTH) {
            if (normalized.contains(TextUtils.normalize(info.displayEs()))
                || normalized.contains(TextUtils.normalize(info.displayEn()))
                || normalized.contains(info.id())) {
                return info;
            }
        }
        return null;
    }

    public static String display(String idOrName) {
        AbilityInfo info = get(idOrName);
        return info == null ? TextUtils.defaultIfBlank(idOrName, "—") : info.displayEs();
    }
}
