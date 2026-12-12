package com.jackkai.battleadvisor;

import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Species;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Reverse-engineered, reflection-only bridge to DiosesMon's raid and battle tower client state. */
public final class RaidAdvisor {
    public record RaidInfo(
        String speciesId,
        String displayName,
        List<String> aspects,
        List<PokemonType> types,
        int stars,
        String role,
        String strategy,
        String source
    ) {
    }

    public record RaidRecommendation(TeamAdvisorEngine.Candidate candidate, boolean pc) {
    }

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "battleadvisor-raid");
        thread.setDaemon(true);
        return thread;
    });

    // Raid reflection
    private static Method speciesMethod;
    private static Method aspectsMethod;
    private static Method starsMethod;
    private static boolean raidReflectionFailed;

    // Battle Tower reflection (pure reflection, no direct imports)
    private static Class<?> torreBatallaScreenClass;
    private static Class<?> torreBatallaPacketsAbrirClass;
    private static Field towerDatosField;
    private static Field towerModoField;
    private static Method abrirCasillasMethod;
    private static boolean towerReflectionFailed;

    private static String cacheKey = "";
    private static long cacheAt;
    private static boolean computing;
    private static volatile List<RaidRecommendation> recommendations = List.of();

    private RaidAdvisor() {}

    /** Check if screen is a Raid lobby/selection screen. */
    public static boolean isRaidScreen(Screen screen) {
        return screen != null && screen.getClass().getName().startsWith("net.diosesmon.client.raids.screen.");
    }

    /** Check if screen is a Battle Tower selection screen (NEW). */
    public static boolean isTowerScreen(Screen screen) {
        return screen != null && screen.getClass().getName().startsWith("net.diosesmon.client.torrebatalla.screen.");
    }

    /** Check if screen is any supported pre-battle screen. */
    public static boolean isSupportedPreBattleScreen(Screen screen) {
        return isRaidScreen(screen) || isTowerScreen(screen);
    }

    /** Get current raid info from RaidsClientState. */
    public static RaidInfo currentRaid(Screen screen) {
        if (!isRaidScreen(screen) || !initializeRaidReflection()) {
            return null;
        }
        try {
            String rawSpecies = (String) speciesMethod.invoke(null);
            if (TextUtils.nullOrBlank(rawSpecies)) {
                return null;
            }
            @SuppressWarnings("unchecked")
            List<String> aspects = (List<String>) aspectsMethod.invoke(null);
            int stars = (int) starsMethod.invoke(null);
            return createInfo(rawSpecies, aspects == null ? List.of() : aspects, stars);
        } catch (Exception exception) {
            return null;
        }
    }

    /** Get current Battle Tower info from TorreBatallaScreen.datos (NEW - pure reflection). */
    public static RaidInfo currentTower(Screen screen) {
        if (!isTowerScreen(screen) || !initializeTowerReflection()) {
            return null;
        }
        try {
            Object datos = towerDatosField.get(screen);
            if (datos == null) {
                return null;
            }
            // Get casillas via reflection
            List<?> casillas = (List<?>) abrirCasillasMethod.invoke(datos);
            if (casillas == null || casillas.isEmpty()) {
                return null;
            }
            String mode = getTowerMode(screen);
            List<PokemonType> types = getTypicalTowerTypes(mode);

            return new RaidInfo(
                "tower_boss_" + mode,
                "Jefe de Torre (" + (mode.equals("doubles") ? "Dobles" : "Individual") + ")",
                List.of(),
                types,
                0,
                "",
                "Selecciona tu equipo para la Torre de Batalla. El jefe se revelará al iniciar la batalla.",
                "Torre de Batalla"
            );
        } catch (Exception exception) {
            return null;
        }
    }

    /** Unified getter for any supported pre-battle screen. */
    public static RaidInfo currentPreBattle(Screen screen) {
        if (isRaidScreen(screen)) return currentRaid(screen);
        if (isTowerScreen(screen)) return currentTower(screen);
        return null;
    }

    private static String getTowerMode(Screen screen) {
        try {
            return (String) towerModoField.get(screen);
        } catch (Exception e) {
            return "singles";
        }
    }

    private static List<PokemonType> getTypicalTowerTypes(String mode) {
        return List.of(
            PokemonType.NORMAL, PokemonType.FIRE, PokemonType.WATER,
            PokemonType.GRASS, PokemonType.ELECTRIC, PokemonType.DRAGON
        );
    }

    /** Starts an async party/PC analysis and returns the last ready result. */
    public static List<RaidRecommendation> recommendations(RaidInfo info) {
        if (info == null) {
            recommendations = List.of();
            cacheKey = "";
            return recommendations;
        }
        String key = info.speciesId() + "|" + info.types().stream().map(PokemonType::getId).reduce((a, b) -> a + "," + b).orElse("");
        long now = System.currentTimeMillis();
        if (key.equals(cacheKey) && (computing || now - cacheAt < 10_000L)) {
            return recommendations;
        }
        if (computing) {
            return recommendations;
        }
        cacheKey = key;
        computing = true;
        List<PokemonView> party = BattleStateTracker.INSTANCE.getPartyViews();
        List<PokemonView> pc = BattleStateTracker.INSTANCE.getPcViews();
        List<PokemonView> pool = new ArrayList<>(party);
        pool.addAll(pc);
        Set<PokemonView> pcIdentities = Collections.newSetFromMap(new IdentityHashMap<>());
        pcIdentities.addAll(pc);
        IO.execute(() -> {
            try {
                List<TeamAdvisorEngine.Candidate> computed = TeamAdvisorEngine.recommend(pool, info.types(), 3);
                List<RaidRecommendation> result = new ArrayList<>();
                for (TeamAdvisorEngine.Candidate candidate : computed) {
                    result.add(new RaidRecommendation(candidate, pcIdentities.contains(candidate.pokemon())));
                }
                if (key.equals(cacheKey)) {
                    recommendations = List.copyOf(result);
                    cacheAt = System.currentTimeMillis();
                }
            } finally {
                computing = false;
            }
        });
        return recommendations;
    }

    private static RaidInfo createInfo(String rawSpecies, List<String> aspects, int stars) {
        String path = rawSpecies;
        if (path.contains(":")) {
            path = path.substring(path.indexOf(':') + 1);
        }
        Species species = null;
        try {
            species = CobblemonCompat.speciesByName(path);
        } catch (Exception ignored) {}
        if (species == null) {
            try {
                ResourceLocation identifier = ResourceLocation.tryParse(rawSpecies);
                if (identifier != null) {
                    species = CobblemonCompat.speciesByIdentifier(identifier);
                }
            } catch (Exception ignored) {}
        }

        PokemonCompetitiveData set = PokemonCompetitiveData.find(path, null);
        List<PokemonType> types = new ArrayList<>();
        if (set != null) {
            types.addAll(set.getTypeList());
        } else if (species != null) {
            for (ElementalType elemental : species.getStandardForm().getTypes()) {
                PokemonType type = PokemonType.fromId(elemental.getName());
                if (type != null) types.add(type);
            }
        }
        if (types.isEmpty()) return null;

        String speciesId = species == null ? TextUtils.normalize(path) : species.getResourceIdentifier().getPath();
        String display = species == null ? path : species.getTranslatedName().getString();
        return new RaidInfo(
            speciesId, display, List.copyOf(aspects), List.copyOf(types), stars,
            set == null ? "" : set.roleEs(),
            set == null ? "" : set.strategyEs(),
            set == null ? "" : set.sourceLabelEs()
        );
    }

    private static boolean initializeRaidReflection() {
        if (raidReflectionFailed) return false;
        if (speciesMethod != null) return true;
        try {
            Class<?> state = Class.forName("net.diosesmon.client.raids.RaidsClientState");
            speciesMethod = state.getMethod("species");
            aspectsMethod = state.getMethod("aspects");
            starsMethod = state.getMethod("stars");
            return true;
        } catch (Throwable throwable) {
            raidReflectionFailed = true;
            return false;
        }
    }

    private static boolean initializeTowerReflection() {
        if (towerReflectionFailed) return false;
        if (towerDatosField != null) return true;
        try {
            // Load classes via reflection
            torreBatallaScreenClass = Class.forName("net.diosesmon.client.torrebatalla.screen.TorreBatallaScreen");
            torreBatallaPacketsAbrirClass = Class.forName("net.diosesmon.torrebatalla.network.TorreBatallaPackets$Abrir");
            
            // Get the 'datos' field from TorreBatallaScreen
            towerDatosField = torreBatallaScreenClass.getDeclaredField("datos");
            towerDatosField.setAccessible(true);
            
            // Get the 'modo' field from TorreEquipoScreen (subclass)
            towerModoField = torreBatallaScreenClass.getDeclaredField("modo");
            towerModoField.setAccessible(true);
            
            // Get the 'casillas()' method from TorreBatallaPackets.Abrir
            abrirCasillasMethod = torreBatallaPacketsAbrirClass.getMethod("casillas");
            
            return true;
        } catch (Throwable throwable) {
            towerReflectionFailed = true;
            return false;
        }
    }
}