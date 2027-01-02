package ru.pirozhok.pv.systems.modules.modules.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.BooleanSetting;
import ru.pirozhok.pv.systems.modules.settings.ModeSetting;
import ru.pirozhok.pv.systems.modules.settings.SliderSetting;
import ru.pirozhok.pv.systems.modules.settings.StringSetting;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Manual schematic guide. Reads a simple JSON block list and never places blocks. */
@Register(name = "Schematic Builder", id = "schematic_builder", description = "Импорт схемы, голограмма и ручная помощь при строительстве", category = Category.UTILS)
public final class SchematicBuilder extends Module {
    private static final String FROM_FILE = "Из файла";
    private static final String CACTUS = "Ферма кактусов";
    private static final String CANE = "Ферма тростника";

    public final ModeSetting preset = add(new ModeSetting("Что строить", "preset", "Своя схема или готовая ферма", FROM_FILE, FROM_FILE, CACTUS, CANE));
    public final StringSetting filePath = add(new StringSetting("Файл схемы", "file_path", "Путь к JSON-схеме относительно папки .minecraft", "example.json", 240, "example.json"));
    public final BooleanSetting showPreview = add(new BooleanSetting("Голограмма", "show_preview", "Показывать точки блоков схемы", true));
    public final BooleanSetting showProgress = add(new BooleanSetting("Прогресс", "show_progress", "Показывать число совпавших блоков", true));
    public final SliderSetting previewRadius = add(new SliderSetting("Радиус превью", "preview_radius", "Максимальная дистанция от игрока", 24.0, 4.0, 64.0, 1.0));

    private final List<Entry> entries = new ArrayList<>();
    private String loadedPath = "";
    private String loadError = "";
    private int matched;
    private long lastScan;
    private long lastPreview;
    private BlockPos origin = BlockPos.ORIGIN;
    private boolean callbacksRegistered;

    public SchematicBuilder() {
        Path dir = mc.runDirectory.toPath().resolve("schematics");
        try {
            Files.createDirectories(dir);
            Path example = dir.resolve("example.json");
            if (!Files.exists(example)) Files.writeString(example,
                    "{\n  \"format\": \"pirozhok-schematic-v1\",\n  \"blocks\": [\n" +
                    "    {\"x\":0,\"y\":0,\"z\":0,\"block\":\"block.minecraft.stone\"},\n" +
                    "    {\"x\":1,\"y\":0,\"z\":0,\"block\":\"block.minecraft.stone\"},\n" +
                    "    {\"x\":0,\"y\":0,\"z\":1,\"block\":\"block.minecraft.stone\"},\n" +
                    "    {\"x\":1,\"y\":0,\"z\":1,\"block\":\"block.minecraft.stone\"}\n  ]\n}\n");
        } catch (Exception ignored) { }
    }

    @Override protected void onEnable() {
        registerCallbacks();
        if (mc.player != null) origin = mc.player.getBlockPos();
        loadIfNeeded(true);
    }

    @Override public void onTick() {
        if (!isEnabled() || !isInGame()) return;
        loadIfNeeded(false);
        long now = System.currentTimeMillis();
        if (now - lastScan < 500L) return;
        lastScan = now;
        matched = 0;
        for (Entry e : entries) {
            BlockPos pos = origin.add(e.x, e.y, e.z);
            if (mc.world.getBlockState(pos).getBlock().getTranslationKey().equals(e.blockKey)) matched++;
        }
    }

    private void registerCallbacks() {
        if (callbacksRegistered) return;
        callbacksRegistered = true;
        WorldRenderEvents.LAST.register(this::renderPreview);
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            if (!isEnabled() || !showProgress.get() || !isInGame()) return;
            ctx.drawText(mc.textRenderer, Text.literal("Schematic: " + matched + "/" + entries.size() + " блоков" + (loadError.isEmpty() ? "" : " · ошибка загрузки"))
                    .formatted(loadError.isEmpty() ? Formatting.AQUA : Formatting.RED), 8, 8, 0xFFFFFFFF, true);
            int line = 20;
            for (Text text : layerHint()) {
                ctx.drawText(mc.textRenderer, text, 8, line, 0xFFFFFFFF, true);
                line += 11;
            }
        });
    }

    private void loadIfNeeded(boolean force) {
        String path = filePath.get().trim();
        String selected = preset.get();
        String source = selected + "|" + path;
        if (!force && source.equals(loadedPath)) return;
        loadedPath = source;
        entries.clear(); matched = 0; loadError = ""; lastScan = 0L;
        if (!FROM_FILE.equals(selected)) {
            for (FarmSchematics.Block b : CACTUS.equals(selected) ? FarmSchematics.cactus() : FarmSchematics.sugarCane()) {
                entries.add(new Entry(b.x(), b.y(), b.z(), b.key()));
            }
            return;
        }
        try {
            Path root = mc.runDirectory.toPath().resolve("schematics").normalize();
            Path file = root.resolve(path).normalize();
            if (!file.startsWith(root)) throw new IllegalArgumentException("Путь должен быть внутри .minecraft/schematics");
            if (!Files.isRegularFile(file)) throw new IllegalArgumentException("Файл не найден: " + file.getFileName());
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray blocks = json.getAsJsonArray("blocks");
            if (blocks == null) throw new IllegalArgumentException("В JSON нет массива blocks");
            for (JsonElement element : blocks) {
                JsonObject b = element.getAsJsonObject();
                int x = b.get("x").getAsInt(), y = b.get("y").getAsInt(), z = b.get("z").getAsInt();
                String block = b.get("block").getAsString();
                if (entries.size() >= 12000) break;
                entries.add(new Entry(x, y, z, block));
            }
            if (entries.isEmpty()) throw new IllegalArgumentException("Схема пустая");
        } catch (Exception ex) { loadError = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage(); }
    }

    /** Самый нижний незаконченный слой и сколько каких блоков в нём не хватает. */
    private List<Text> layerHint() {
        List<Text> lines = new ArrayList<>();
        int layer = Integer.MAX_VALUE;
        for (Entry e : entries) if (e.y < layer && !placed(e)) layer = e.y;
        if (layer == Integer.MAX_VALUE) return lines;
        java.util.Map<String, Integer> missing = new java.util.LinkedHashMap<>();
        for (Entry e : entries) if (e.y == layer && !placed(e)) missing.merge(e.blockKey, 1, Integer::sum);
        lines.add(Text.literal("Слой " + (layer + 1) + ":"));
        missing.forEach((key, count) -> lines.add(Text.translatable(key).append(Text.literal(" × " + count))));
        if (CACTUS.equals(preset.get())) lines.add(Text.literal("Воронки направьте в сундуки"));
        if (CANE.equals(preset.get())) lines.add(Text.literal("Поршни и наблюдатели лицом к тростнику, воронка в сундук"));
        return lines;
    }

    private boolean placed(Entry e) {
        return mc.world.getBlockState(origin.add(e.x, e.y, e.z)).getBlock().getTranslationKey().equals(e.blockKey);
    }

    private void renderPreview(WorldRenderContext context) {
        if (!isEnabled() || !showPreview.get() || entries.isEmpty() || !isInGame()) return;
        MatrixStack matrices = context.matrixStack();
        if (matrices == null || context.consumers() == null || context.camera() == null) return;

        Vec3d camera = context.camera().getPos();
        double radiusSq = previewRadius.get() * previewRadius.get();
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        matrices.push();
        try {
            matrices.translate(-camera.x, -camera.y, -camera.z);
            int rendered = 0;
            for (Entry e : entries) {
                if (rendered >= 256) break;
                BlockPos pos = origin.add(e.x, e.y, e.z);
                if (mc.player.squaredDistanceTo(pos.toCenterPos()) > radiusSq) continue;
                if (placed(e)) continue;

                // Air targets are cyan; occupied wrong blocks are amber.
                boolean occupied = !mc.world.getBlockState(pos).isAir();
                int red = occupied ? 255 : 65;
                int green = occupied ? 170 : 225;
                int blue = occupied ? 55 : 255;
                float alpha = 0.22f;
                drawPreviewCube(matrices, out, pos, red, green, blue, alpha);
                rendered++;
            }
        } finally {
            matrices.pop();
        }
    }

    /** Six translucent faces make the exact target block volume visible in 3D. */
    private static void drawPreviewCube(MatrixStack matrices, VertexConsumer out,
                                        BlockPos pos, int r, int g, int b, float alpha) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        float x = pos.getX(), y = pos.getY(), z = pos.getZ();
        float x1 = x + 1f, y1 = y + 1f, z1 = z + 1f;
        float[][] faces = {
                {x,y,z, x1,y,z, x1,y1,z, x,y1,z},
                {x,y,z1, x,y1,z1, x1,y1,z1, x1,y,z1},
                {x,y,z, x,y1,z, x,y1,z1, x,y,z1},
                {x1,y,z, x1,y,z1, x1,y1,z1, x1,y1,z},
                {x,y1,z, x1,y1,z, x1,y1,z1, x,y1,z1},
                {x,y,z, x,y,z1, x1,y,z1, x1,y,z}
        };
        for (float[] face : faces) {
            for (int i = 0; i < face.length; i += 3) {
                out.vertex(matrix, face[i], face[i + 1], face[i + 2])
                        .color(r, g, b, (int) (alpha * 255f));
            }
        }
    }

    private record Entry(int x, int y, int z, String blockKey) { }
}
