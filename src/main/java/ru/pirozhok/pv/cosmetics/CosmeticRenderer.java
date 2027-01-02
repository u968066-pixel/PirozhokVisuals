package ru.pirozhok.pv.cosmetics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Arm;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import ru.pirozhok.pv.systems.modules.modules.visual.PirozhokCosmetics;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Рисует выбранную косметику на своём персонаже в виде от третьего лица. */
public final class CosmeticRenderer {
    private static final Map<String, CosmeticMesh> CACHE = new HashMap<>();

    private static CosmeticMesh cached(String key, Supplier<CosmeticMesh> builder) {
        return CACHE.computeIfAbsent(key, k -> builder.get());
    }

    public static void render(PlayerEntityRenderState state, PlayerEntityModel model,
                              MatrixStack matrices, VertexConsumerProvider buffers) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || state.id != client.player.getId()) return;
        if (client.options.getPerspective() == Perspective.FIRST_PERSON) return;
        if (state.spectator || state.invisible) return;

        int sword = PirozhokCosmetics.Sword.selected();
        int wings = PirozhokCosmetics.Wings.selected();
        int pet = PirozhokCosmetics.Pet.selected();
        int aura = PirozhokCosmetics.Aura.selected();
        int hat = PirozhokCosmetics.Hat.selected();
        if (sword < 0 && wings < 0 && pet < 0 && aura < 0 && hat < 0) return;

        float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;
        VertexConsumer out = buffers.getBuffer(RenderLayer.getDebugQuads());

        if (hat >= 0) {
            begin(matrices, model.head);
            draw(matrices, out, cached("hat" + hat, () -> CosmeticModels.hat(hat)));
            matrices.pop();
        }
        if (wings >= 0) {
            CosmeticMesh mesh = cached("wing" + wings, () -> CosmeticModels.wing(wings));
            begin(matrices, model.body);
            for (int side : new int[]{-1, 1}) {
                matrices.push();
                matrices.translate(side * 1.5f, 3f, -3.2f);
                matrices.multiply(new Quaternionf().rotationY(side * (0.25f + (float) Math.sin(t * 2.6f) * 0.28f)));
                matrices.scale(side, 1f, 1f);
                draw(matrices, out, mesh);
                matrices.pop();
            }
            matrices.pop();
        }
        if (sword >= 0) {
            for (Arm arm : Arm.values()) {
                if (!replacesThirdPersonItem(state, arm)) continue;
                boolean right = arm == Arm.RIGHT;
                ModelPart part = right ? model.rightArm : model.leftArm;
                matrices.push();
                matrices.translate(part.pivotX * 0.0625f, part.pivotY * 0.0625f, part.pivotZ * 0.0625f);
                matrices.multiply(new Quaternionf().rotationZYX(part.roll, part.yaw, part.pitch));
                matrices.multiply(new Quaternionf().rotationX((float) -Math.PI / 2f));
                matrices.multiply(new Quaternionf().rotationY((float) Math.PI));
                matrices.translate((right ? 1 : -1) / 16f, 0.125f, -0.625f);
                drawInHand(sword, false, right ? 1 : -1, matrices, out);
                matrices.pop();
            }
        }
        if (pet >= 0) {
            begin(matrices, null);
            matrices.translate(-13f, 10f + (float) Math.sin(t * 2f), 2f);
            matrices.scale(0.8f, 0.8f, 0.8f);
            draw(matrices, out, cached("pet" + pet, () -> CosmeticModels.pet(pet)));
            matrices.pop();
        }
        if (aura >= 0) {
            begin(matrices, null);
            int[] colors = CosmeticModels.auraColors(aura);
            int count = aura == 3 || aura == 4 ? 60 : 44;
            for (int i = 0; i < count; i++) {
                int color = colors[i % colors.length];
                CosmeticMesh spark = cached("spark" + color, () -> new CosmeticMesh().octa(color, true, 0, 0, 0, .5, .65, .5));
                double q = i * 2.4, r = 9 + i % 5 * 1.3;
                double f = (i / (double) count + t * .18) % 1.0;
                double angle = aura == 0 || aura == 2 ? q + t : q + t * .4;
                double y = aura == 0 || aura == 2 ? -14 + i / (double) count * 32 + Math.sin(t * 2 + i)
                        : aura == 3 ? -16 + f * 33 : 19 - f * 35;
                matrices.push();
                matrices.translate((float) (Math.cos(angle) * r), (float) y, (float) (Math.sin(angle) * r));
                draw(matrices, out, spark);
                matrices.pop();
            }
            matrices.pop();
        }
    }


    /** Меч вместо ванильной модели от первого лица: вызывается из HeldItemRenderer, поэтому повторяет свинг. */
    public static boolean renderHeldSword(LivingEntity entity, ModelTransformationMode mode, boolean leftHanded,
                                          MatrixStack matrices, VertexConsumerProvider buffers) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || entity != client.player) return false;
        int selected = PirozhokCosmetics.Sword.selected();
        if (selected < 0) return false;
        boolean first = mode == ModelTransformationMode.FIRST_PERSON_RIGHT_HAND
                || mode == ModelTransformationMode.FIRST_PERSON_LEFT_HAND;
        boolean third = mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND
                || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND;
        if (!first && !third) return false;
        matrices.push();
        drawInHand(selected, first, leftHanded ? -1 : 1, matrices, buffers.getBuffer(RenderLayer.getDebugQuads()));
        matrices.pop();
        return true;
    }

    /** Нужно ли заменить меч в этой руке на своём персонаже в виде от третьего лица. */
    public static boolean replacesThirdPersonItem(Object state, Arm arm) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(state instanceof PlayerEntityRenderState player) || client.player == null) return false;
        if (player.id != client.player.getId()) return false;
        if (client.options.getPerspective() == Perspective.FIRST_PERSON) return false;
        if (player.spectator || player.invisible || PirozhokCosmetics.Sword.selected() < 0) return false;
        ItemStack stack = arm == client.player.getMainArm()
                ? client.player.getMainHandStack() : client.player.getOffHandStack();
        return stack.getItem() instanceof SwordItem;
    }

    /** Те же преобразования, что у ванильной модели предмета «handheld»: рукоять остаётся в кулаке. */
    private static void drawInHand(int selected, boolean first, int side, MatrixStack matrices, VertexConsumer out) {
        if (first) matrices.translate(side * 1.13f / 16f, 3.2f / 16f, 1.13f / 16f);
        else matrices.translate(0f, 4f / 16f, 0.5f / 16f);
        matrices.multiply(new Quaternionf().rotationXYZ(0f, (float) Math.toRadians(-90),
                (float) Math.toRadians(first ? 25 : 55)));
        float itemScale = first ? 0.68f : 0.85f;
        matrices.scale(itemScale, itemScale, itemScale);
        matrices.scale(1f / 16f, 1f / 16f, 1f / 16f);
        matrices.multiply(new Quaternionf().rotationZ((float) -Math.PI / 4f));
        matrices.translate(0f, -7.8f, 0f);
        matrices.scale(0.65f, 0.65f, 0.65f);
        matrices.translate(0f, 3.3f, 0f);
        draw(matrices, out, cached("sword" + selected, () -> CosmeticModels.sword(selected)));
    }

    /** Переход в координаты моделей: Y вверх, лицо в +Z. Вызывающий обязан сделать pop(). */
    private static void begin(MatrixStack matrices, ModelPart part) {
        matrices.push();
        if (part != null) {
            matrices.translate(part.pivotX * 0.0625f, part.pivotY * 0.0625f, part.pivotZ * 0.0625f);
            matrices.multiply(new Quaternionf().rotationZYX(part.roll, part.yaw, part.pitch));
        }
        matrices.translate(0f, 0.5f, 0f);
        matrices.scale(0.0625f, -0.0625f, -0.0625f);
    }

    private static void draw(MatrixStack matrices, VertexConsumer out, CosmeticMesh mesh) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        float[] p = mesh.xyz;
        for (int quad = 0; quad < mesh.quads; quad++) {
            int color = mesh.colors[quad];
            for (int i = quad * 12; i < quad * 12 + 12; i += 3) {
                out.vertex(matrix, p[i], p[i + 1], p[i + 2]).color(color);
            }
        }
    }

    private CosmeticRenderer() {
    }
}
