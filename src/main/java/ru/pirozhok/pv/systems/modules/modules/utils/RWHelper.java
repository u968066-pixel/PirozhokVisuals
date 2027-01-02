package ru.pirozhok.pv.systems.modules.modules.utils;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.BooleanSetting;
import ru.pirozhok.pv.systems.modules.settings.SliderSetting;
import ru.pirozhok.pv.systems.modules.settings.StringSetting;
import ru.pirozhok.pv.utils.player.ServerUtil;

import java.util.Locale;
import java.util.regex.Pattern;

/** Informational ReallyWorld helpers. Does not place, throw, attack or use items automatically. */
@Register(name = "RW Helper", id = "rw_helper",
        description = "Подсказки и фильтры для ReallyWorld без автоматизации действий", category = Category.UTILS)
public final class RWHelper extends Module {
    public static RWHelper INSTANCE;

    public final BooleanSetting trapDistance = add(new BooleanSetting(
            "Дистанция трапки", "trap_distance", "Показывать расстояние до ближайшего игрока", true));
    public final BooleanSetting enderTrap = add(new BooleanSetting(
            "Эндер-трапка", "ender_trap", "Подсказка при удержании предмета эндер-трапки", true));
    public final BooleanSetting customItem = add(new BooleanSetting(
            "Кастомные предметы", "custom_item", "Показывать название удерживаемого кастомного предмета", true));
    public final BooleanSetting chatFilter = add(new BooleanSetting(
            "Фильтр чата", "chat_filter", "Скрывать сообщения с указанными словами", false));
    public final BooleanSetting nickMention = add(new BooleanSetting(
            "Упоминание ника", "nick_mention", "Показывать уведомление, когда в чате упомянули ваш ник", true));
    public final StringSetting blockedPhrases = add(new StringSetting(
            "Слова фильтра", "blocked_phrases", "Слова через запятую, которые нужно скрывать из чата", ""));
    public final SliderSetting hintRadius = add(new SliderSetting(
            "Радиус подсказки", "hint_radius", "Дистанция поиска ближайшего игрока в блоках", 5.0, 1.0, 12.0, 0.5));

    private long lastHintAt;
    private long lastMentionAt;
    private String lastHeldItem = "";

    public RWHelper() { INSTANCE = this; }

    public boolean shouldHideMessage(String message) {
        if (!isEnabled() || !chatFilter.get() || message == null || message.isBlank()) return false;
        String configured = blockedPhrases.get();
        if (configured == null || configured.isBlank()) return false;
        String lower = message.toLowerCase(Locale.ROOT);
        for (String phrase : configured.split(",")) {
            String needle = phrase.trim().toLowerCase(Locale.ROOT);
            if (!needle.isEmpty() && lower.contains(needle)) return true;
        }
        return false;
    }

    public boolean isNickMention(String message) {
        if (!isEnabled() || !nickMention.get() || message == null || mc == null || mc.getSession() == null) return false;
        String nick = mc.getSession().getUsername();
        if (nick == null || nick.isBlank()) return false;
        return Pattern.compile("(?i)(?<![\\p{L}\\p{N}_])" + Pattern.quote(nick)
                + "(?![\\p{L}\\p{N}_])").matcher(message).find();
    }

    /** Called for server chat only; rate-limited to avoid notification spam. */
    public void onIncomingChat(String message) {
        if (!isNickMention(message)) return;
        long now = System.currentTimeMillis();
        if (now - lastMentionAt < 1_500L || mc.player == null) return;
        lastMentionAt = now;
        mc.player.sendMessage(Text.literal("Ваш ник упомянули в чате").formatted(Formatting.GOLD), true);
    }

    @Override
    public void onTick() {
        if (!isEnabled() || !isInGame() || !ServerUtil.isReallyWorldServer()) return;
        long now = System.currentTimeMillis();
        if (now - lastHintAt < 650L) return;
        lastHintAt = now;

        ItemStack held = mc.player.getMainHandStack();
        String itemName = held.isEmpty() ? "" : held.getName().getString();
        String lower = itemName.toLowerCase(Locale.ROOT);

        if (enderTrap.get() && !itemName.isBlank() && (lower.contains("эндер") || lower.contains("ender"))) {
            PlayerEntity nearest = nearestPlayer();
            if (nearest != null) {
                mc.player.sendMessage(Text.literal("Эндер-подсказка: " + nearest.getName().getString()
                        + " · " + String.format(Locale.ROOT, "%.1f", mc.player.distanceTo(nearest)) + " блоков")
                        .formatted(Formatting.AQUA), true);
                return;
            }
        }

        if (customItem.get() && !itemName.isBlank() && !itemName.equals(lastHeldItem)) {
            lastHeldItem = itemName;
            if (itemName.length() > 2) {
                mc.player.sendMessage(Text.literal("Предмет: " + itemName).formatted(Formatting.GRAY), true);
                return;
            }
        }
        if (itemName.isBlank()) lastHeldItem = "";

        if (trapDistance.get()) {
            PlayerEntity nearest = nearestPlayer();
            if (nearest != null && mc.player.distanceTo(nearest) <= hintRadius.get()) {
                mc.player.sendMessage(Text.literal("Ближайший игрок: " + nearest.getName().getString()
                        + " · " + String.format(Locale.ROOT, "%.1f", mc.player.distanceTo(nearest)) + " блоков")
                        .formatted(Formatting.YELLOW), true);
            }
        }
    }

    private PlayerEntity nearestPlayer() {
        PlayerEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player || player.isSpectator()) continue;
            double distance = mc.player.squaredDistanceTo(player);
            if (distance < best) { best = distance; nearest = player; }
        }
        return nearest;
    }
}
