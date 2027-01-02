package ru.pirozhok.pv.systems.modules.modules.visual;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.BooleanSetting;
import ru.pirozhok.pv.systems.modules.settings.ModeSetting;
import ru.pirozhok.pv.systems.modules.settings.SliderSetting;
import ru.pirozhok.pv.utils.player.ServerUtil;

/**
 * Estimated timer until the next possible shulker spawn at the HolyWorld castle.
 * The spawn interval depends on online: more players -> shorter, fewer -> longer.
 *
 * interval = baseMinutes * clamp(referenceOnline / online, 0.25, 4) ^ onlineMultiplier
 *
 * The timer is an estimate (the real server rules are not public). Tune it in the module settings.
 * It restarts when you join a world, when it reaches zero (after a short "possible spawn" notice),
 * when the module is switched off and on again, and optionally on a chat message that contains "шалкер".
 */
@Register(name = "ShulkerTimer", id = "shulker_timer", description = "Таймер до возможного спавна шалкера на замке (зависит от онлайна)", category = Category.VISUAL)
public class ShulkerTimer extends Module {

    public final SliderSetting baseMinutes = add(new SliderSetting("Базовое время (мин)", "base_minutes",
            "Интервал спавна при опорном онлайне", 30.0, 1.0, 180.0, 1.0));
    public final SliderSetting onlineMultiplier = add(new SliderSetting("Множитель онлайна", "online_multiplier",
            "0 = онлайн не влияет, больше = сильнее влияет на время", 1.0, 0.0, 3.0, 0.1));
    public final SliderSetting referenceOnline = add(new SliderSetting("Опорный онлайн", "reference_online",
            "При каком онлайне интервал равен базовому времени", 100.0, 10.0, 1000.0, 10.0));
    public final SliderSetting manualOnline = add(new SliderSetting("Онлайн вручную", "manual_online",
            "0 = брать из списка игроков (таб), иначе это число", 0.0, 0.0, 1000.0, 10.0));
    public final BooleanSetting onlyHolyWorld = add(new BooleanSetting("Только на HolyWorld", "only_holyworld",
            "Показывать только на сервере HolyWorld", true));
    public final BooleanSetting resetOnChat = add(new BooleanSetting("Сброс по чату", "reset_on_chat",
            "Перезапускать таймер, если в чате есть слово «шалкер»", false));
    public final ModeSetting corner = add(new ModeSetting("Позиция", "corner", "Угол экрана",
            "Слева сверху", "Слева сверху", "Справа сверху", "Слева снизу", "Справа снизу"));

    private long cycleStart;
    private boolean active;
    private Object lastWorld;

    public ShulkerTimer() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> render(ctx));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && isEnabled() && resetOnChat.get()
                    && message.getString().toLowerCase().contains("шалкер")) {
                cycleStart = System.currentTimeMillis();
            }
        });
    }

    private int onlineCount(MinecraftClient mc) {
        int manual = (int) Math.round(manualOnline.get());
        if (manual > 0) return manual;
        return mc.getNetworkHandler() == null ? 0 : mc.getNetworkHandler().getPlayerList().size();
    }

    private double intervalSeconds(int online) {
        double ratio = referenceOnline.get() / Math.max(online, 1);
        double factor = Math.pow(Math.max(0.25, Math.min(4.0, ratio)), onlineMultiplier.get());
        return Math.max(60.0, baseMinutes.get() * 60.0 * factor);
    }

    private static String format(double seconds) {
        long total = Math.max(0L, (long) Math.ceil(seconds));
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d", m, s);
    }

    private void render(DrawContext ctx) {
        if (!isEnabled()) {
            active = false;
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.options.hudHidden) return;
        if (onlyHolyWorld.get() && !ServerUtil.isHolyWorldEventsServer()) return;

        long now = System.currentTimeMillis();
        if (!active || mc.world != lastWorld) {
            active = true;
            lastWorld = mc.world;
            cycleStart = now;
        }

        int online = onlineCount(mc);
        double interval = intervalSeconds(online);
        double remaining = interval - (now - cycleStart) / 1000.0;
        if (remaining < -10.0) {
            cycleStart = now;
            remaining = interval;
        }

        String line1 = "Шалкер: " + (remaining <= 0 ? "возможен спавн!" : format(remaining));
        String line2 = "Онлайн: " + online + "  интервал: " + Math.round(interval / 60.0) + " мин";
        int w = Math.max(mc.textRenderer.getWidth(line1), mc.textRenderer.getWidth(line2)) + 8;
        int h = 2 * mc.textRenderer.fontHeight + 8;

        int margin = 6;
        boolean right = corner.is("Справа сверху") || corner.is("Справа снизу");
        boolean bottom = corner.is("Слева снизу") || corner.is("Справа снизу");
        int x = right ? ctx.getScaledWindowWidth() - w - margin : margin;
        int y = bottom ? ctx.getScaledWindowHeight() - h - margin - 30 : margin + 30;

        ctx.fill(x, y, x + w, y + h, 0xA0101010);
        int color = remaining <= 0 ? 0xFF5CFF7A : (remaining < 60 ? 0xFFFFC857 : 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, line1, x + 4, y + 4, color);
        ctx.drawTextWithShadow(mc.textRenderer, line2, x + 4, y + 5 + mc.textRenderer.fontHeight, 0xFFB0B0B0);
    }
}
