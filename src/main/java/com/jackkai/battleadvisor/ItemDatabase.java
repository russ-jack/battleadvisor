package com.jackkai.battleadvisor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Competitive item aliases (English + Spanish) used for battle-log parsing and
 * for the HUD. Registry ids are normalized to a plain lowercase key.
 */
public final class ItemDatabase {
    private static final Map<String, ItemInfo> BY_ID = new LinkedHashMap<>();
    private static final List<AliasEntry> ALIASES = new ArrayList<>();

    static {
        add("leftovers", "Leftovers", "Restos");
        add("lifeorb", "Life Orb", "Vidasfera");
        add("choicescarf", "Choice Scarf", "Pañuelo Elegido");
        add("choiceband", "Choice Band", "Cinta Elegida");
        add("choicespecs", "Choice Specs", "Gafas Elegidas");
        add("focussash", "Focus Sash", "Banda Focus");
        add("focusband", "Focus Band", "Cinta Focus");
        add("assaultvest", "Assault Vest", "Chaleco Asalto");
        add("rockyhelmet", "Rocky Helmet", "Casco Dentado");
        add("heavydutyboots", "Heavy-Duty Boots", "Botas Gruesas");
        add("blacksludge", "Black Sludge", "Lodo Negro");
        add("sitrusberry", "Sitrus Berry", "Baya Sistra");
        add("lumberry", "Lum Berry", "Baya Ziuela");
        add("mentalherb", "Mental Herb", "Hierba Mental");
        add("whiteherb", "White Herb", "Hierba Blanca");
        add("powerherb", "Power Herb", "Hierba Poder");
        add("eviolite", "Eviolite", "Mineral Evolutivo");
        add("toxicorb", "Toxic Orb", "Toxisfera");
        add("flameorb", "Flame Orb", "Llamasfera");
        add("airballoon", "Air Balloon", "Globo Helio");
        add("redcard", "Red Card", "Tarjeta Roja");
        add("ejectbutton", "Eject Button", "Botón Escape");
        add("ejectpack", "Eject Pack", "Mochila Escape");
        add("weaknesspolicy", "Weakness Policy", "Seguro Debilidad");
        add("expertbelt", "Expert Belt", "Cinta Experto");
        add("wiseglasses", "Wise Glasses", "Gafas Especiales");
        add("muscleband", "Muscle Band", "Banda Muscular");
        add("lightclay", "Light Clay", "Arcilla Ligera");
        add("damprock", "Damp Rock", "Roca Lluvia");
        add("heatrock", "Heat Rock", "Roca Ígnea");
        add("smoothrock", "Smooth Rock", "Roca Suave");
        add("icyrock", "Icy Rock", "Roca Helada");
        add("safetygoggles", "Safety Goggles", "Gafas Protectoras");
        add("covertcloak", "Covert Cloak", "Capa Furtiva");
        add("clearamulet", "Clear Amulet", "Amuleto Claro");
        add("boosterenergy", "Booster Energy", "Energía Potenciadora");
        add("punchingglove", "Punching Glove", "Guante de Boxeo");
        add("loadeddice", "Loaded Dice", "Dado Cargado");
        add("mirrorherb", "Mirror Herb", "Hierba Espejo");
        add("abilityshield", "Ability Shield", "Escudo Habilidad");
        add("throatspray", "Throat Spray", "Espray Faríngeo");
        add("adrenalineorb", "Adrenaline Orb", "Orbe Adrenalina");
        add("utilityumbrella", "Utility Umbrella", "Paraguas Utilidad");

        // Mega stones commonly seen in Tower / Battle Tree style sets.
        add("salamencite", "Salamencite", "Salamencita");
        add("metagrossite", "Metagrossite", "Metagrossita");
        add("gengarite", "Gengarite", "Gengarita");
        add("kangaskhanite", "Kangaskhanite", "Kangaskhanita");
        add("gyaradosite", "Gyaradosite", "Gyaradosita");
        add("scizorite", "Scizorite", "Scizorita");
        add("tyranitarite", "Tyranitarite", "Tyranitarita");
        add("lucarionite", "Lucarionite", "Lucarionita");
        add("gardevoirite", "Gardevoirite", "Gardevoirita");
        add("galladite", "Galladite", "Galladita");
        add("charizarditex", "Charizardite X", "Charizardita X");
        add("charizarditey", "Charizardite Y", "Charizardita Y");
        add("venusaurite", "Venusaurite", "Venusaurita");
        add("blastoisinite", "Blastoisinite", "Blastoisita");
        add("aerodactylite", "Aerodactylite", "Aerodactylita");
        add("altarianite", "Altarianite", "Altarianita");
        add("ampharosite", "Ampharosite", "Ampharosita");
        add("absolite", "Absolite", "Absolita");
        add("banettite", "Banettite", "Banettita");
        add("beedrillite", "Beedrillite", "Beedrillita");
        add("cameruptite", "Cameruptite", "Cameruptita");
        add("diancite", "Diancite", "Diancita");
        add("glalitite", "Glalitite", "Glalita");
        add("heracronite", "Heracronite", "Heracronita");
        add("houndoominite", "Houndoominite", "Houndoomita");
        add("latiasite", "Latiasite", "Latiasita");
        add("latiosite", "Latiosite", "Latiosita");
        add("lopunnite", "Lopunnite", "Lopunnita");
        add("manectite", "Manectite", "Manectricita");
        add("mawilite", "Mawilite", "Mawilita");
        add("medichamite", "Medichamite", "Medichamita");
        add("pidgeotite", "Pidgeotite", "Pidgeotita");
        add("sablenite", "Sablenite", "Sableynita");
        add("sceptilite", "Sceptilite", "Sceptilita");
        add("sharpedonite", "Sharpedonite", "Sharpedonita");
        add("slowbronite", "Slowbronite", "Slowbronita");
        add("steelixite", "Steelixite", "Steelixita");
        add("swampertite", "Swampertite", "Swampertita");
        add("audinite", "Audinite", "Audinita");
    }

    private ItemDatabase() {
    }

    private static void add(String id, String en, String es, String... extraAliases) {
        String normalizedId = TextUtils.normalize(id);
        ItemInfo info = new ItemInfo(normalizedId, en, es);
        BY_ID.put(normalizedId, info);
        registerAlias(info, en);
        registerAlias(info, es);
        for (String alias : extraAliases) {
            registerAlias(info, alias);
        }
        ALIASES.sort(Comparator.comparingInt((AliasEntry entry) -> entry.key().length()).reversed());
    }

    private static void registerAlias(ItemInfo info, String alias) {
        String key = TextUtils.normalize(alias);
        if (key.length() >= 4) {
            ALIASES.add(new AliasEntry(info, key));
        }
    }

    public static ItemInfo get(String idOrName) {
        if (TextUtils.nullOrBlank(idOrName)) {
            return null;
        }
        String normalized = TextUtils.normalize(idOrName);
        ItemInfo direct = BY_ID.get(normalized);
        if (direct != null) {
            return direct;
        }
        for (ItemInfo info : BY_ID.values()) {
            if (normalized.endsWith(info.id())) {
                return info;
            }
        }
        return null;
    }

    public static String display(String idOrName) {
        ItemInfo info = get(idOrName);
        return info == null ? TextUtils.defaultIfBlank(idOrName, "—") : info.displayEs();
    }

    public static String canonicalId(String idOrName) {
        ItemInfo info = get(idOrName);
        return info == null ? TextUtils.normalize(idOrName) : info.id();
    }

    public static boolean is(String idOrName, String expectedId) {
        return canonicalId(idOrName).equals(TextUtils.normalize(expectedId));
    }

    /** True for Choice Band, Choice Specs and Choice Scarf. */
    public static boolean isChoiceItem(String idOrName) {
        return is(idOrName, "choiceband") || is(idOrName, "choicespecs") || is(idOrName, "choicescarf");
    }

    public static ItemInfo findInText(String text) {
        String normalized = TextUtils.normalize(text);
        if (normalized.isEmpty()) {
            return null;
        }
        for (AliasEntry entry : ALIASES) {
            if (normalized.contains(entry.key())) {
                return entry.info();
            }
        }
        return null;
    }

    public static List<ItemInfo> all() {
        return List.copyOf(BY_ID.values());
    }

    public record ItemInfo(String id, String displayEn, String displayEs) {
        public String display(boolean spanish) {
            return spanish ? displayEs : displayEn;
        }
    }

    private record AliasEntry(ItemInfo info, String key) {
    }

    /** Convenience for locale checks without depending on Minecraft classes. */
    public static boolean isSpanish(String languageCode) {
        return languageCode != null && languageCode.toLowerCase(Locale.ROOT).startsWith("es");
    }
}
