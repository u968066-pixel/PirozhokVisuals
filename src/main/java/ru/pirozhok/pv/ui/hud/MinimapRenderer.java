package ru.pirozhok.pv.ui.hud;

import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import ru.pirozhok.pv.systems.friends.FriendRepo;
import ru.pirozhok.pv.systems.modules.modules.visual.Minimap;

/**
 * Lightweight 2D minimap. The map is drawn into a 64x64 texture (2 blocks per pixel,
 * radius 64 blocks) at most once per second or when the player moves 10+ blocks.
 * Between updates the cached texture is just drawn as one quad.
 */
public final class MinimapRenderer {

    private static final int TEX = 64;
    private static final int BLOCKS_PER_PIXEL = 2;
    private static final Identifier TEXTURE_ID = Identifier.of("pv", "minimap_dynamic");

    private static NativeImageBackedTexture texture;
    private static long lastUpdate;
    private static int lastX = Integer.MIN_VALUE;
    private static int lastZ = Integer.MIN_VALUE;

    private MinimapRenderer() {
    }

    public static void render(DrawContext ctx) {
        Minimap module = Minimap.getInstance();
        if (module == null || !module.isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.options.hudHidden) return;

        updateIfNeeded(mc);
        if (texture == null) return;

        int size = module.size.is("128") ? 128 : 64;
        int margin = 6;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        boolean right = module.corner.is("Справа сверху") || module.corner.is("Справа снизу");
        boolean bottom = module.corner.is("Справа снизу") || module.corner.is("Слева снизу");
        int x = right ? sw - size - margin : margin;
        int y = bottom ? sh - size - margin : margin;

        int alpha = (int) Math.round(module.opacity.get() / 100.0 * 255.0);
        int color = (alpha << 24) | 0xFFFFFF;

        ctx.fill(x - 1, y - 1, x + size + 1, y + size + 1, (alpha << 24));
        ctx.drawTexture(RenderLayer::getGuiTextured, TEXTURE_ID, x, y, 0f, 0f, size, size, TEX, TEX, TEX, TEX, color);

        PlayerEntity self = mc.player;
        double scale = size / (double) (TEX * BLOCKS_PER_PIXEL);

        if (module.players.get()) {
            for (PlayerEntity other : mc.world.getPlayers()) {
                if (other == self) continue;
                double dx = (other.getX() - self.getX()) * scale;
                double dz = (other.getZ() - self.getZ()) * scale;
                if (Math.abs(dx) >= size / 2.0 - 2 || Math.abs(dz) >= size / 2.0 - 2) continue;
                int cx = x + size / 2 + (int) dx;
                int cy = y + size / 2 + (int) dz;
                int dot = FriendRepo.isFriend(other.getGameProfile().getName()) ? 0xFF3CD65A : 0xFFFF3B3B;
                ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, dot);
            }
        }

        // self: white dot with a short direction tick
        int cx = x + size / 2;
        int cy = y + size / 2;
        double yaw = Math.toRadians(self.getYaw());
        int tx = cx + (int) Math.round(-Math.sin(yaw) * 5);
        int ty = cy + (int) Math.round(Math.cos(yaw) * 5);
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        ctx.fill(tx, ty, tx + 2, ty + 2, 0xFFFFFFFF);
    }

    private static void updateIfNeeded(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        int px = mc.player.getBlockX();
        int pz = mc.player.getBlockZ();
        boolean moved = Math.abs(px - lastX) >= 10 || Math.abs(pz - lastZ) >= 10;
        if (texture != null && !moved && now - lastUpdate < 1000L) return;

        if (texture == null) {
            texture = new NativeImageBackedTexture(new NativeImage(NativeImage.Format.RGBA, TEX, TEX, false));
            mc.getTextureManager().registerTexture(TEXTURE_ID, texture);
        }
        NativeImage image = texture.getImage();
        if (image == null) return;

        World world = mc.world;
        int py = mc.player.getBlockY();
        for (int ix = 0; ix < TEX; ix++) {
            for (int iz = 0; iz < TEX; iz++) {
                int wx = px + (ix - TEX / 2) * BLOCKS_PER_PIXEL;
                int wz = pz + (iz - TEX / 2) * BLOCKS_PER_PIXEL;
                image.setColorArgb(ix, iz, sample(world, wx, wz, py));
            }
        }
        texture.upload();
        lastUpdate = now;
        lastX = px;
        lastZ = pz;
    }

    private static int sample(World world, int wx, int wz, int py) {
        if (!world.getChunkManager().isChunkLoaded(wx >> 4, wz >> 4)) return 0xFF101010;
        int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, wx, wz) - 1;
        int bottom = world.getBottomY();
        BlockPos.Mutable pos = new BlockPos.Mutable(wx, y, wz);
        BlockState state = world.getBlockState(pos);
        int guard = 0;
        while (state.isAir() && y > bottom && guard++ < 8) {
            pos.setY(--y);
            state = world.getBlockState(pos);
        }
        int rgb;
        if (state.getFluidState().isIn(FluidTags.LAVA)) {
            rgb = 0xE8730C;
        } else if (state.getFluidState().isIn(FluidTags.WATER)) {
            rgb = 0x3F76E4;
        } else {
            int mc = state.getMapColor(world, pos).color;
            rgb = mc == 0 ? 0x303030 : mc;
        }
        double shade = 1.0 + Math.max(-0.25, Math.min(0.25, (y - py) / 80.0));
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * shade));
        int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * shade));
        int b = Math.min(255, (int) ((rgb & 0xFF) * shade));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
