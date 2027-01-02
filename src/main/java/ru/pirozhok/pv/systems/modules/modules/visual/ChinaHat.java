package ru.pirozhok.pv.systems.modules.modules.visual;

import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;

@Register(name = "ChinaHat", id = "china_hat", description = "Шляпа мелстроя", category = Category.VISUAL)
public final class ChinaHat extends Module {
    private final ru.pirozhok.pv.port.ChinaHat renderer = new ru.pirozhok.pv.port.ChinaHat();

    public ChinaHat() {
        ru.pirozhok.pv.port.VisualPortRegistry.chinaHat = renderer;
    }

    @Override
    protected void onEnable() {
        renderer.enabled = true;
        renderer.onEnable();
    }

    @Override
    protected void onDisable() {
        renderer.onDisable();
        renderer.enabled = false;
    }

    public static void renderForPlayer(PlayerEntityRenderState state, PlayerEntityModel model,
                                       MatrixStack matrices, VertexConsumerProvider buffers, int light) {
        ru.pirozhok.pv.port.ChinaHat.renderForPlayer(state, model, matrices, buffers, light);
    }
}
