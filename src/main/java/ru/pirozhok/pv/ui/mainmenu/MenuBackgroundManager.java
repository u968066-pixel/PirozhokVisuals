package ru.pirozhok.pv.ui.mainmenu;

import com.mojang.blaze3d.systems.RenderSystem;
import ru.pirozhok.pv.utils.render.RenderUtil;
import ru.pirozhok.pv.utils.system.ClientLanguage;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;

/** Downloads menu backgrounds on demand and keeps them outside the mod jar. */
public final class MenuBackgroundManager {
    public static final Identifier DEFAULT_TEXTURE = Identifier.of("pv", "textures/mainmenu/bg"
            + new String[]{"", "2", "3", "4"}[java.util.concurrent.ThreadLocalRandom.current().nextInt(4)] + ".png");
    public static final Entry DEFAULT = new Entry("default", "Текущий фон", null);
    public static final List<Entry> ENTRIES = List.of(
            DEFAULT,
            entry("ancient-blue-hall"), entry("astral-forest"), entry("autumn-lake"),
            entry("blossom-city"), entry("blue-cavern"), entry("castle-garden"),
            entry("cave-lanterns"), entry("cavern-wheel"), entry("chain-cavern"),
            entry("cherry-village"), entry("crimson-arcade"), entry("crystal-tree"),
            entry("deep-cavern"), entry("ember-cavern"), entry("enchanted-lake"),
            entry("fire-temple"), entry("floating-islands"), entry("glowing-cavern"),
            entry("golden-street"), entry("lantern-gate"), entry("launcher-blue-cavern"),
            entry("market-arcade"), entry("modern-villa-day"), entry("modern-villa-rain"),
            entry("modern-villa-sunrise"), entry("moonlit-pavilion"), entry("mountain-lake"),
            entry("nether-portal-hall"), entry("riverside-house"), entry("sunrise-pagoda-lake"),
            entry("sunrise-pagoda"), entry("sunset-fantasy-village"), entry("sunset-ruins"),
            entry("village-workshop"), entry("white-city"), entry("winter-pagoda")
    );

    private static final String RAW_ROOT = "https://invalid.invalid/backgrounds/";
    private static final long MAX_DOWNLOAD_BYTES = 12L * 1024L * 1024L;
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final Map<String, Boolean> CACHED = new ConcurrentHashMap<>();

    private static Entry selected = DEFAULT;
    private static Identifier texture = DEFAULT_TEXTURE;
    private static int textureWidth = 1920;
    private static int textureHeight = 1080;
    private static volatile float progress;
    private static volatile String error;
    private static volatile boolean loading;
    private static volatile Entry pending;
    private static boolean initialized;

    private MenuBackgroundManager() {}

    public static void initialize(MinecraftClient client) {
        if (initialized) return;
        initialized = true;
        String id = readSelection(client);
        ENTRIES.stream().filter(e -> e.id().equals(id)).findFirst().ifPresent(e -> select(client, e));
    }

    public static void select(MinecraftClient client, Entry entry) {
        if (loading || client == null) return;
        error = null;
        if (entry == DEFAULT) {
            selected = DEFAULT;
            texture = DEFAULT_TEXTURE;
            textureWidth = 1920;
            textureHeight = 1080;
            saveSelection(client, DEFAULT.id());
            return;
        }

        loading = true;
        pending = entry;
        progress = 0.04f;
        // фоны лежат внутри мода, интернет не нужен
        CompletableFuture.runAsync(() -> {
            try (InputStream input = MenuBackgroundManager.class.getResourceAsStream(
                    "/assets/pv/textures/mainmenu/gallery/" + entry.id() + ".png")) {
                if (input == null) throw new IllegalStateException("No background " + entry.id());
                NativeImage image = NativeImage.read(input);
                client.execute(() -> register(client, entry, image));
            } catch (Exception ex) {
                loading = false;
                pending = null;
                progress = 0f;
                error = ClientLanguage.text("ui.background.open_failed", "Не удалось открыть фон");
            }
        });
    }

    private static void register(MinecraftClient client, Entry entry, NativeImage image) {
        try {
            Identifier id = Identifier.of("pv", "mainmenu/remote_" + entry.id().replace('-', '_'));
            NativeImageBackedTexture backed = new NativeImageBackedTexture(image);
            backed.setFilter(true, true);
            client.getTextureManager().registerTexture(id, backed);
            textureWidth = image.getWidth();
            textureHeight = image.getHeight();
            texture = id;
            selected = entry;
            saveSelection(client, entry.id());
            progress = 1f;
        } catch (Exception ex) {
            image.close();
            error = ClientLanguage.text("ui.background.open_failed", "Не удалось открыть фон");
        } finally {
            loading = false;
            pending = null;
        }
    }

    private static Path cacheDir(MinecraftClient client) {
        return client.runDirectory.toPath().resolve("pirozhokvisuals").resolve("backgrounds");
    }

    private static Path settingsFile(MinecraftClient client) {
        return cacheDir(client).resolve("selection.properties");
    }

    private static String readSelection(MinecraftClient client) {
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(settingsFile(client))) {
            properties.load(in);
            return properties.getProperty("selected", DEFAULT.id());
        } catch (Exception ignored) {
            return DEFAULT.id();
        }
    }

    private static void saveSelection(MinecraftClient client, String id) {
        try {
            Files.createDirectories(cacheDir(client));
            Properties properties = new Properties();
            properties.setProperty("selected", id);
            try (var out = Files.newOutputStream(settingsFile(client))) {
                properties.store(out, "PirozhokVisuals main menu");
            }
        } catch (Exception ignored) {}
    }

    private static Entry entry(String id) {
        String[] words = id.split("-");
        StringBuilder title = new StringBuilder();
        for (String word : words) {
            if (!title.isEmpty()) title.append(' ');
            title.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return new Entry(id, title.toString(), RAW_ROOT + id + ".png");
    }

    public static Entry selected() { return selected; }
    public static Identifier texture() { return texture; }
    public static int textureWidth() { return textureWidth; }
    public static int textureHeight() { return textureHeight; }
    public static boolean loading() { return loading; }
    public static float progress() { return progress; }
    public static Entry pending() { return pending; }
    public static String error() { return error; }

    /** Draws the same selected gallery image as the main menu, cropped to cover the screen. */
    public static void drawSelectedBackground(DrawContext context, int width, int height) {
        MinecraftClient client = MinecraftClient.getInstance();
        Identifier background = texture;
        try {
            AbstractTexture loaded = client.getTextureManager().getTexture(background);
            if (loaded != null) loaded.setFilter(true, true);
        } catch (Throwable ignored) {
        }

        int imageWidth = Math.max(1, textureWidth);
        int imageHeight = Math.max(1, textureHeight);
        float screenAspect = width / (float) Math.max(1, height);
        float textureAspect = imageWidth / (float) imageHeight;
        float sourceX = 0f;
        float sourceY = 0f;
        int sourceWidth = imageWidth;
        int sourceHeight = imageHeight;
        if (screenAspect > textureAspect) {
            sourceHeight = Math.round(imageWidth / screenAspect);
            sourceY = (imageHeight - sourceHeight) * 0.5f;
        } else if (screenAspect < textureAspect) {
            sourceWidth = Math.round(imageHeight * screenAspect);
            sourceX = (imageWidth - sourceWidth) * 0.5f;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, 0f, 0f, 1f);
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, 0.45f, 0f, 0.055f);
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, -0.45f, 0f, 0.055f);
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, 0f, 0.45f, 0.055f);
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, 0f, -0.45f, 0.055f);
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, 0.35f, 0.35f, 0.035f);
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, -0.35f, 0.35f, 0.035f);
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, 0.35f, -0.35f, 0.035f);
        drawBackgroundPass(context, background, width, height, sourceX, sourceY, sourceWidth, sourceHeight,
                imageWidth, imageHeight, -0.35f, -0.35f, 0.035f);
        context.draw();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
        drawBackgroundDim(context, width, height);
    }

    public static void drawBackgroundDim(DrawContext context, int width, int height) {
        RenderUtil.drawRect(context, 0f, 0f, width, height, 0x4A000000);
        RenderUtil.drawGradientRect(context, 0f, 0f, width, height * 0.30f,
                0x5C000000, 0x00000000);
        RenderUtil.drawGradientRect(context, 0f, height * 0.66f, width, height * 0.34f,
                0x00000000, 0x6A000000);
    }

    private static void drawBackgroundPass(DrawContext context, Identifier background, int width, int height,
                                           float sourceX, float sourceY, int sourceWidth, int sourceHeight,
                                           int imageWidth, int imageHeight, float offsetX, float offsetY, float alpha) {
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        context.getMatrices().push();
        context.getMatrices().translate(offsetX, offsetY, 0f);
        context.drawTexture(RenderLayer::getGuiTextured, background, 0, 0, sourceX, sourceY,
                width, height, sourceWidth, sourceHeight, imageWidth, imageHeight);
        context.getMatrices().pop();
    }

    public static boolean isCached(MinecraftClient client, Entry entry) {
        return true;
    }

    public record Entry(String id, String title, String url) {
        public String displayTitle() {
            if ("default".equals(id)) return ClientLanguage.text("ui.background.current", "Текущий фон");
            return ClientLanguage.text("ui.background.entry." + id, title);
        }
    }
}
