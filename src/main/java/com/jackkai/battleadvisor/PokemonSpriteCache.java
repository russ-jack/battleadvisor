package com.jackkai.battleadvisor;

import com.cobblemon.mod.common.pokemon.Species;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lazy PokeAPI sprite cache. Network IO happens on a daemon thread; textures
 * are always created on the render thread. Failures fall back to initials.
 */
public final class PokemonSpriteCache {
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir()
        .resolve("battleadvisor").resolve("sprites");
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "battleadvisor-sprites");
        thread.setDaemon(true);
        return thread;
    });
    private static final Map<String, ResourceLocation> LOADED = new ConcurrentHashMap<>();
    private static final Map<String, Path> READY = new ConcurrentHashMap<>();
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
    private static final Map<String, Long> FAILED = new ConcurrentHashMap<>();

    private PokemonSpriteCache() {
    }

    /** Returns a texture when ready, or null while it downloads/loads. */
    public static ResourceLocation get(String speciesId) {
        String key = TextUtils.normalize(speciesId);
        if (key.isEmpty()) {
            return null;
        }
        ResourceLocation loaded = LOADED.get(key);
        if (loaded != null) {
            return loaded;
        }
        Path ready = READY.remove(key);
        if (ready != null) {
            loadOnRenderThread(key, ready);
            return LOADED.get(key);
        }
        Long failedAt = FAILED.get(key);
        if (failedAt != null && System.currentTimeMillis() - failedAt < 300_000L) {
            return null;
        }
        if (!LOADING.add(key)) {
            return null;
        }
        int dex = nationalDex(key);
        if (dex <= 0) {
            LOADING.remove(key);
            FAILED.put(key, System.currentTimeMillis());
            return null;
        }
        IO.execute(() -> {
            try {
                Files.createDirectories(DIRECTORY);
                Path file = DIRECTORY.resolve(dex + ".png");
                if (!Files.isRegularFile(file)) {
                    download(dex, file);
                }
                READY.put(key, file);
            } catch (Exception exception) {
                ModLogger.network("download sprite", key, exception);
                FAILED.put(key, System.currentTimeMillis());
            } finally {
                LOADING.remove(key);
            }
        });
        return null;
    }

    private static int nationalDex(String speciesId) {
        try {
            Species species = CobblemonCompat.speciesByName(speciesId);
            return species == null ? -1 : species.getNationalPokedexNumber();
        } catch (Throwable throwable) {
            ModLogger.caught("Failed to get national dex for " + speciesId, new Exception(throwable));
            return -1;
        }
    }

    private static void loadOnRenderThread(String key, Path file) {
        try (InputStream input = Files.newInputStream(file)) {
            NativeImage image = NativeImage.read(input);
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
                BattleAdvisorClient.MOD_ID, "sprites/" + key);
            Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
            LOADED.put(key, location);
            FAILED.remove(key);
        } catch (Exception exception) {
            ModLogger.caught("Failed to load sprite texture for " + key, exception);
            FAILED.put(key, System.currentTimeMillis());
        }
    }

    private static void download(int dex, Path destination) throws IOException {
        URL url = URI.create("https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/" + dex + ".png").toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(8000);
        connection.setRequestProperty("User-Agent", "BattleAdvisor/1.2 (+https://github.com/PokeAPI/sprites)");
        connection.setInstanceFollowRedirects(true);
        try {
            if (connection.getResponseCode() != 200) {
                throw new IOException("Sprite HTTP " + connection.getResponseCode());
            }
            Path temporary = destination.resolveSibling(destination.getFileName() + ".download");
            try (InputStream input = connection.getInputStream()) {
                Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            connection.disconnect();
        }
    }
}
