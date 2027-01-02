package ru.pirozhok.pv.systems.hud;

/**
 * Tracks how far down the vanilla HUD occupies the top-centre strip.
 *
 * <p>Boss bars and the player list both live there, and so do our own widgets.
 * Vanilla draws them during {@code InGameHud.render}, while client widgets draw
 * at its tail, so a value reported this frame is always ready before anything
 * needs to read it.
 */
public final class HudTopInset {

    private static float bossBarBottom;
    private static float lastBossBarBottom;
    private static float playerListBottom;
    private static float playerListOriginY;
    private static float playerListScale = 1f;

    private HudTopInset() {}

    /** Области надписей по центру экрана: {left, top, right, bottom}. */
    private static final java.util.List<float[]> messages = new java.util.ArrayList<>();

    public static void reportMessage(float left, float top, float right, float bottom) {
        messages.add(new float[]{left, top, right, bottom});
    }

    /** Нижняя граница всего, что перекрывает прямоугольник виджета, или 0. */
    public static float obstacleBottom(float left, float top, float width, float height, float screenWidth) {
        float result = 0f;
        float center = screenWidth * 0.5f;
        float boss = Math.max(bossBarBottom, lastBossBarBottom);
        if (boss > top && left < center + 95f && left + width > center - 95f) result = boss;
        // ширина списка игроков заранее неизвестна, берём центральную половину экрана
        if (playerListBottom > top && left < center * 1.5f && left + width > center * 0.5f) {
            result = Math.max(result, playerListBottom);
        }
        for (float[] m : messages) {
            if (left < m[2] && left + width > m[0] && top < m[3] && top + height > m[1]) {
                result = Math.max(result, m[3]);
            }
        }
        return result;
    }

    public static void beginFrame() {
        lastBossBarBottom = bossBarBottom;
        bossBarBottom = 0f;
        playerListBottom = 0f;
        messages.clear();
    }

    public static void reportBossBarBottom(float bottom) {
        bossBarBottom = Math.max(bossBarBottom, bottom);
    }

    /**
     * Declares the transform applied around the player list, so its own
     * reported bounds can be mapped onto the screen. Must be paired with
     * {@link #clearPlayerListTransform()}.
     */
    public static void setPlayerListTransform(float originY, float scale) {
        playerListOriginY = originY;
        playerListScale = scale;
    }

    public static void clearPlayerListTransform() {
        playerListOriginY = 0f;
        playerListScale = 1f;
    }

    /** Takes the player list bottom in its own coordinate space. */
    public static void reportPlayerListBottom(float bottomInListSpace) {
        float screenBottom = playerListOriginY + bottomInListSpace * playerListScale;
        playerListBottom = Math.max(playerListBottom, screenBottom);
    }

    /** Lowest point the vanilla top-centre HUD reached this frame. */
    public static float occupiedBottom() {
        return Math.max(Math.max(bossBarBottom, lastBossBarBottom), playerListBottom);
    }
}
