package ru.pirozhok.pv.ui.mainmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Small, lazy thumbnails. Full-resolution files are never fetched here. */
public final class MenuBackgroundPreviewCache {
    public static final int WIDTH = 360;
    public static final int HEIGHT = 203;
    private static final int MAX_BYTES = 512 * 1024;
    private static final String RESIZER = "https://wsrv.nl/?w=" + WIDTH + "&h=" + HEIGHT
            + "&fit=cover&output=png&q=78&url=";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final Map<MenuBackgroundManager.Entry, Identifier> TEXTURES = new ConcurrentHashMap<>();
    private static final Set<MenuBackgroundManager.Entry> REQUESTED = ConcurrentHashMap.newKeySet();
    private static final Map<MenuBackgroundManager.Entry, Long> RETRY_AFTER = new ConcurrentHashMap<>();

    private MenuBackgroundPreviewCache() {}

    public static Identifier texture(MenuBackgroundManager.Entry entry) {
        if (entry == MenuBackgroundManager.DEFAULT) return MenuBackgroundManager.DEFAULT_TEXTURE;
        return TEXTURES.get(entry);
    }

    public static void request(MinecraftClient client, MenuBackgroundManager.Entry entry) {
        if (client == null || entry == MenuBackgroundManager.DEFAULT) return;
        if (System.currentTimeMillis() < RETRY_AFTER.getOrDefault(entry, 0L) || !REQUESTED.add(entry)) return;
        CompletableFuture.runAsync(() -> load(client, entry));
    }

    private static void load(MinecraftClient client, MenuBackgroundManager.Entry entry) {
        try (java.io.InputStream input = MenuBackgroundPreviewCache.class.getResourceAsStream(
                "/assets/pv/textures/mainmenu/gallery/preview/" + entry.id() + ".png")) {
            if (input == null) return;
            NativeImage image = NativeImage.read(input);
            client.execute(() -> register(client, entry, image));
        } catch (Exception ignored) {
            REQUESTED.remove(entry);
            RETRY_AFTER.put(entry, System.currentTimeMillis() + 15_000L);
        }
    }

    private static void register(MinecraftClient client, MenuBackgroundManager.Entry entry, NativeImage image) {
        try {
            Identifier id = Identifier.of("pv", "mainmenu/preview_" + entry.id().replace('-', '_'));
            NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
            texture.setFilter(true, true);
            client.getTextureManager().registerTexture(id, texture);
            TEXTURES.put(entry, id);
            RETRY_AFTER.remove(entry);
        } catch (Exception ex) {
            image.close();
        }
    }
}
