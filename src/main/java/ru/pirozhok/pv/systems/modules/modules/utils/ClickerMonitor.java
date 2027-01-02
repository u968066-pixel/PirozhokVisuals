package ru.pirozhok.pv.systems.modules.modules.utils;

import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.BooleanSetting;

import java.util.ArrayDeque;

/** Counts physical mouse presses locally; never generates clicks. */
@Register(name = "Clicker Monitor", id = "clicker_monitor", description = "Счётчик CPS левой и правой кнопки мыши", category = Category.UTILS)
public final class ClickerMonitor extends Module {
    private static ClickerMonitor INSTANCE;
    public final BooleanSetting showActionbar = add(new BooleanSetting("Показывать CPS", "show_actionbar", true));
    private final ArrayDeque<Long> left = new ArrayDeque<>();
    private final ArrayDeque<Long> right = new ArrayDeque<>();
    private long lastDisplay;
    private int leftCps, rightCps;

    public ClickerMonitor() { INSTANCE = this; }
    public static void recordClick(int button) {
        ClickerMonitor m = INSTANCE;
        if (m == null || !m.isEnabled()) return;
        long now = System.currentTimeMillis();
        if (button == 0) m.left.addLast(now);
        else if (button == 1) m.right.addLast(now);
    }
    @Override public void onTick() {
        if (!isEnabled() || mc.player == null) return;
        long now = System.currentTimeMillis();
        trim(left, now); trim(right, now);
        leftCps = left.size(); rightCps = right.size();
        if (showActionbar.get() && now - lastDisplay >= 250L) {
            mc.player.sendMessage(Text.literal("LMB " + leftCps + " CPS  |  RMB " + rightCps + " CPS").formatted(Formatting.AQUA), true);
            lastDisplay = now;
        }
    }
    private static void trim(ArrayDeque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1_000L) clicks.removeFirst();
    }
    public int getLeftCps() { return leftCps; }
    public int getRightCps() { return rightCps; }
    @Override protected void onDisable() { left.clear(); right.clear(); leftCps = rightCps = 0; }
}
