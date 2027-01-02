package ru.pirozhok.pv.systems.modules.modules.utils;

import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;
import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.BindSetting;
import ru.pirozhok.pv.utils.player.ServerUtil;

/** По кнопке бросает эндер-жемчуг туда, куда смотрит прицел, и возвращает прежний слот. */
@Register(name = "Click Pearl", id = "click_pearl",
        description = "Бросает эндер-перл по кнопке и возвращает слот", category = Category.UTILS)
public class ClickPearl extends Module {
    public final BindSetting key = add(new BindSetting("Кнопка", "key", "Кнопка броска перла", -1));

    private boolean held;
    private int returnSlot = -1;
    private int delay;

    @Override
    public void onTick() {
        if (mc.player == null || mc.interactionManager == null) {
            returnSlot = -1;
            return;
        }
        if (returnSlot >= 0 && --delay <= 0) {
            mc.player.getInventory().selectedSlot = returnSlot;
            returnSlot = -1;
        }
        boolean pressed = mc.currentScreen == null && isPressed();
        if (pressed && !held && returnSlot < 0) throwPearl();
        held = pressed;
    }

    private boolean isPressed() {
        if (!key.isBound()) return false;
        long window = mc.getWindow().getHandle();
        int code = key.get();
        return code >= 1000
                ? GLFW.glfwGetMouseButton(window, code - 1000) == GLFW.GLFW_PRESS
                : GLFW.glfwGetKey(window, code) == GLFW.GLFW_PRESS;
    }

    private void throwPearl() {
        if (ServerUtil.isHolyWorldServer()) return;
        if (mc.player.getOffHandStack().isOf(Items.ENDER_PEARL)) {
            mc.interactionManager.interactItem(mc.player, Hand.OFF_HAND);
            return;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (!mc.player.getInventory().getStack(slot).isOf(Items.ENDER_PEARL)) continue;
            int previous = mc.player.getInventory().selectedSlot;
            mc.player.getInventory().selectedSlot = slot;
            // interactItem сам отправляет серверу новый слот перед броском
            mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
            if (slot != previous) {
                returnSlot = previous;
                delay = 2;
            }
            return;
        }
        mc.player.sendMessage(Text.literal("Перла нет на панели быстрого доступа"), true);
    }

    @Override
    protected void onDisable() {
        if (returnSlot >= 0 && mc.player != null) mc.player.getInventory().selectedSlot = returnSlot;
        returnSlot = -1;
        held = false;
    }
}
