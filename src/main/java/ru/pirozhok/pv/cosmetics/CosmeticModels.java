package ru.pirozhok.pv.cosmetics;

/** Модели косметики. Порядок вариантов совпадает с порядком имён в настройках. */
public final class CosmeticModels {
    public static final String[] SWORDS = {"Леденец", "Ёлочный", "Золотая корона", "Сакура", "Ледяной разлом", "Пустота", "Пламя печи"};
    public static final String[] WINGS = {"Снежинки", "Ангел", "Феникс", "Дракон", "Бабочка"};
    public static final String[] PETS = {"Снеговик", "Пирожок-олень", "Пирожок", "Котопирожок", "Вишенка", "Моти"};
    public static final String[] AURAS = {"Гирлянда", "Сакура", "Звёзды", "Пламя", "Снег"};
    public static final String[] HATS = {"Шапка Санты", "Оленьи рога", "Колпак пекаря", "Корона", "Нимб-пончик"};

    private static double[] v(double x, double y, double z) {
        return new double[]{x, y, z};
    }

    private static double[] q(double... values) {
        return values;
    }

    public static CosmeticMesh sword(int i) {
        CosmeticMesh m = new CosmeticMesh();
        int[] blade = {0xfff4f4, 0x168a4a, 0xffd27a, 0xf4dbe6, 0x9fdcff, 0x4a2178, 0xff6a1f};
        int[] glow = {0x3dff7a, 0xffe45a, 0xfff0a0, 0xff4f95, 0x35e0ff, 0xc65cff, 0xffe04a};
        int[] gold = {0xd9a330, 0xc98a20, 0xc98a20, 0x3a2630, 0xc7d6e8, 0x6d5a86, 0x4a2a22};
        int[] grip = {0x156a3a, 0x6a3a1c, 0x6a1f30, 0x8a1f45, 0x1d3a66, 0x17101f, 0x2a1512};
        double[][] royal = {q(-1.3, 1), q(-1.7, 10, -1.2, 18), q(0, 23), q(1.2, 18), q(1.7, 10, 1.3, 1)};
        double[][] shape = switch (i) {
            case 1 -> new double[][]{q(-1, 1), q(-3.6, 3), q(-1.6, 5), q(-3, 9), q(-1.3, 11), q(-2.3, 15), q(-.9, 17), q(0, 24), q(.9, 17), q(2.3, 15), q(1.3, 11), q(3, 9), q(1.6, 5), q(3.6, 3), q(1, 1)};
            case 3 -> new double[][]{q(-.8, 1), q(-1.2, 14, 2.2, 24), q(3.4, 22), q(1.4, 13, .9, 1)};
            case 4 -> new double[][]{q(-1.4, 1), q(-2.8, 5), q(-1.5, 6), q(-2.3, 12), q(-1.2, 13), q(-1.6, 19), q(0, 25), q(1.6, 19), q(1.2, 13), q(2.3, 12), q(1.5, 6), q(2.8, 5), q(1.4, 1)};
            case 5 -> new double[][]{q(-1, 1), q(-3, 7, -1, 10), q(-3.2, 16, 0, 24), q(.4, 16), q(2.6, 14), q(.8, 10), q(2.8, 6), q(1, 1)};
            case 6 -> new double[][]{q(-1.2, 1), q(-2.6, 4, -1, 7), q(.4, 10, -1.2, 13), q(-2.4, 16, -.6, 19), q(0, 20, 0, 24), q(2, 19, .8, 16), q(-.2, 13, 1.4, 10), q(2.6, 7, 1, 4), q(.4, 2.5, 1.2, 1)};
            default -> royal;
        };
        m.prism(blade[i], false, 0, .8, shape);
        if (i == 0) {
            double[] prev = null;
            for (int s = 0; s <= 80; s++) {
                double a = s * .42, r = 1.45 * (1 - Math.pow(s / 80.0, 4));
                double[] next = v(Math.cos(a) * r, 1 + s * .25, Math.sin(a) * .75);
                if (prev != null) m.rod(0xe8142f, false, prev, next, .3, .3);
                prev = next;
            }
        } else {
            for (double z : new double[]{-.55, .55}) m.path(glow[i], true, .18, v(0, 2, z), v(0, 9, z), v(i == 3 ? .8 : 0, 16, z), v(i == 3 ? 2.3 : 0, 20, z));
        }
        if (i == 1) {
            for (int k = 0; k < 10; k++) m.ball(new int[]{0xff3b4a, 0xffd84a, 0x4ab8ff}[k % 3], true, (k % 2 == 0 ? -1 : 1) * (1.4 - k * .1), 3 + k * 1.7, .75, .45, .45, .45);
            m.octa(0xffe45a, true, 0, 25, 0, 1.4, 1.7, .6);
        }
        double[][] guard = i == 3
                ? new double[][]{q(-2.2, 0), q(0, 1.3, 2.2, 0), q(0, -1.3, -2.2, 0)}
                : new double[][]{q(-.9, -.8), q(-3, -1.6, -4.8, 1.8), q(-3, .8, -1.2, 1.2), q(1.2, 1.2), q(3, .8, 4.8, 1.8), q(3, -1.6, .9, -.8)};
        m.prism(gold[i], false, 0, 1.3, guard);
        m.octa(glow[i], true, 0, .2, .9, .8, 1, .5).octa(glow[i], true, 0, .2, -.9, .8, 1, .5);
        m.rod(grip[i], false, v(0, -6.2, 0), v(0, -.4, 0), .6, .6);
        for (int k = 0; k < 6; k++) m.rod(gold[i], false, v(0, -1.3 - k * .85, 0), v(0, -1.55 - k * .85, 0), .75, .75);
        m.ball(gold[i], false, 0, -6.6, 0, 1.05, .8, 1.05).octa(glow[i], true, 0, -7.6, 0, .7, 1, .7);
        return m;
    }

    private static final double[][] FEATHER = {q(0, 0), q(1.4, -3, .5, -8), q(0, -10, -.5, -8), q(-1.4, -3, 0, 0)};

    /** Правое крыло; левое получается отражением по X. */
    public static CosmeticMesh wing(int i) {
        CosmeticMesh m = new CosmeticMesh();
        if (i == 0) {
            for (double[] flake : new double[][]{q(9, 4, 8), q(6, -6, 4.5)}) {
                double x = flake[0], y = flake[1], r = flake[2];
                for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3, cos = Math.cos(a), sin = Math.sin(a);
                    m.rod(0xbdeeff, true, v(x, y, 0), v(x + cos * r, y + sin * r, 0), .28, .2);
                    for (double at : new double[]{.45, .72}) for (int side : new int[]{-1, 1}) {
                        double sx = x + cos * r * at, sy = y + sin * r * at, b = a + side * .85;
                        m.rod(0xbdeeff, true, v(sx, sy, 0), v(sx + Math.cos(b) * r * .28, sy + Math.sin(b) * r * .28, 0), .17, .12);
                    }
                    m.octa(0xe8f9ff, true, x + cos * r, y + sin * r, 0, .8, .8, .5);
                }
                m.octa(0xffffff, true, x, y, 0, 1.3, 1.3, 1.3);
            }
        } else if (i <= 2) {
            int[] cols = i == 1 ? new int[]{0xffffff, 0xf1ecff, 0xd9d2f2} : new int[]{0xff3d1f, 0xff8a1f, 0xffd23f};
            double[][] layers = {q(14, 1.25, 0), q(11, .85, .35), q(9, .55, .7)};
            for (int l = 0; l < 3; l++) {
                int n = (int) layers[l][0];
                for (int k = 0; k < n; k++) {
                    double t = k / (n - 1.0), angle = .1 + t * 1.15, scale = layers[l][1] * (.55 + t * .75);
                    double ox = t * 13, oy = Math.sin(t * 2.6) * 6;
                    double[][] shape = new double[FEATHER.length][];
                    for (int p = 0; p < FEATHER.length; p++) {
                        double[] src = FEATHER[p], out = new double[src.length];
                        for (int c = 0; c < src.length; c += 2) {
                            double x = src[c], y = src[c + 1] * scale;
                            out[c] = ox + x * Math.cos(angle) - y * Math.sin(angle);
                            out[c + 1] = oy + x * Math.sin(angle) + y * Math.cos(angle);
                        }
                        shape[p] = out;
                    }
                    m.prism(cols[l], i == 2, -layers[l][2] - k * .02, .25, shape);
                }
            }
            m.path(cols[2], false, .55, v(0, 0, -.6), v(4, 4.6, -.9), v(8.5, 6, -.9), v(13, 3.3, -.6));
        } else if (i == 3) {
            m.prism(0x5a1240, false, 0, .2, new double[][]{q(0, 0), q(5, 10), q(16, 9), q(13, 6, 14, -1), q(10, 3, 9, -5), q(6, 0, 4, -6), q(2, -2, 0, 0)});
            for (double[] e : new double[][]{q(16, 9), q(14, -1), q(9, -5), q(4, -6)}) {
                m.path(0xff5f9a, false, .3, v(0, 0, .2), v(5, 10, .3), v((5 + e[0]) / 2 + 1, (10 + e[1]) / 2, .3), v(e[0], e[1], .2));
            }
            m.octa(0xff5f9a, true, 5, 11, 0, .6, 1.6, .6);
        } else {
            double[][][] shapes = {
                    {q(0, 0), q(2, 11, 11, 10), q(16, 8, 11, 2), q(7, -1, 0, 0)},
                    {q(0, 0), q(10, 0, 9, -5), q(7, -11, 3, -7), q(0, -4, 0, 0)}};
            for (double[][] s : shapes) {
                m.prism(0x1c0f22, false, 0, .2, s);
                m.prism(0x3fd6ff, true, 0, .3, shrink(s, .82, .9, .3));
                m.prism(0xb45cff, true, 0, .4, shrink(s, .5, .8, .2));
            }
            for (double[] dot : new double[][]{q(10, 8), q(12, 6), q(7, -6)}) m.ball(0xffffff, true, dot[0], dot[1], .4, .45, .45, .45);
        }
        return m;
    }

    private static double[][] shrink(double[][] shape, double k, double dx, double dy) {
        double[][] out = new double[shape.length][];
        for (int i = 0; i < shape.length; i++) {
            out[i] = new double[shape[i].length];
            for (int c = 0; c < shape[i].length; c += 2) {
                out[i][c] = shape[i][c] * k + dx;
                out[i][c + 1] = shape[i][c + 1] * k + dy;
            }
        }
        return out;
    }

    private static void antlers(CosmeticMesh m, double y, double k) {
        for (int d : new int[]{-1, 1}) {
            m.path(0x8a5428, false, .45 * k, v(d * 2 * k, y, 0), v(d * 3.2 * k, y + 2.5 * k, 0), v(d * 4.6 * k, y + 4.5 * k, 0));
            m.path(0x8a5428, false, .3 * k, v(d * 3.2 * k, y + 2.5 * k, 0), v(d * 2.6 * k, y + 4.6 * k, 0));
            m.path(0x8a5428, false, .3 * k, v(d * 3.8 * k, y + 3.3 * k, 0), v(d * 5.6 * k, y + 3.4 * k, 0));
        }
    }

    public static CosmeticMesh pet(int i) {
        CosmeticMesh m = new CosmeticMesh();
        int dark = 0x22101a;
        if (i == 0) {
            int snow = 0xf7fbff, red = 0xd81e3a;
            m.ball(snow, false, 0, -2, 0, 3.6, 3.1, 3.2).ball(snow, false, 0, 2, 0, 2.6, 2.6, 2.6);
            for (double x : new double[]{-.9, .9}) m.ball(dark, true, x, 2.6, 2.4, .35, .35, .35);
            m.rod(0xff8a1f, false, v(0, 1.8, 2.3), v(0, 1.8, 4.5), .45, .01);
            m.ring(red, false, .3, 2.1, .55).box(red, false, 1.4, -1.2, 2.9, 1, 2.6, .4);
            m.rod(dark, false, v(0, 4.25, 0), v(0, 4.55, 0), 2.4, 2.4).rod(dark, false, v(0, 4.4, 0), v(0, 6.8, 0), 1.6, 1.6);
            m.ball(dark, false, 0, 6.8, 0, 1.6, .2, 1.6).rod(red, false, v(0, 4.6, 0), v(0, 5.2, 0), 1.66, 1.66);
            for (double y : new double[]{-1, -2.6}) m.ball(dark, false, 0, y, 3.15, .35, .35, .35);
            for (int d : new int[]{-1, 1}) m.path(0x6a3d1f, false, .22, v(d * 3, -1, 0), v(d * 5, .5, 0), v(d * 6, 2, 0));
            return m;
        }
        int crust = i == 5 ? 0xf6efe6 : i == 4 ? 0xd02a50 : 0xdd8a32;
        m.ball(crust, false, 0, 0, 0, 4.4, 3.5, 3);
        for (double x : new double[]{-1.5, 1.5}) {
            m.ball(dark, true, x, .3, 2.95, .72, .95, .4).ball(0xffffff, true, x - .22, .7, 3.33, .23, .23, .23);
            m.ball(0xff7f96, false, x * 1.75, -.7, 2.75, .65, .38, .25);
        }
        m.path(0x5a1f2b, true, .13, v(-.55, -.45, 3.15), v(-.3, -.85, 3.2), v(.3, -.85, 3.2), v(.55, -.45, 3.15));
        for (double x : new double[]{-2, 2}) m.ball(crust, false, x, -3.2, .8, 1.1, .8, 1.3);
        for (double x : new double[]{-4.3, 4.3}) m.ball(crust, false, x, -.8, .5, 1, .8, .9);
        if (i == 1 || i == 2) {
            for (int k = 0; k < 11; k++) {
                double a = k / 10.0 * Math.PI;
                m.ball(0xf6c36c, false, Math.cos(a) * 4, Math.sin(a) * 3.2, 0, .85, .85, .85);
            }
        }
        if (i == 1) {
            antlers(m, 3, 1);
            m.ball(0xff2038, true, 0, -.1, 3.2, .6, .6, .6);
        }
        if (i == 3) {
            for (int d : new int[]{-1, 1}) {
                m.rod(crust, false, v(d * 2.4, 2.4, 0), v(d * 2.9, 4.8, 0), 1.3, .01);
                m.rod(0xff9db0, false, v(d * 2.4, 2.6, .7), v(d * 2.85, 4.1, .7), .7, .01);
            }
            m.path(crust, false, .6, v(3, -2, -2), v(6, -1, -2), v(6.5, 2, -1), v(5.5, 4, -1));
        }
        if (i == 4 || i == 5) {
            m.path(0x4a7a2a, false, .25, v(0, 3, 0), v(.4, 5, 0), v(1.6, 5.8, 0));
            for (double x : new double[]{-1.2, 1.4}) m.ball(0x54b05a, false, x, 4.3, 0, 1.6, .35, .8);
        }
        return m;
    }

    public static CosmeticMesh hat(int i) {
        CosmeticMesh m = new CosmeticMesh();
        int gold = 0xffc84a, white = 0xfffaf0;
        if (i == 0) {
            int red = 0xd4142f;
            m.rod(red, false, v(0, 16, 0), v(0, 21.5, 0), 4.6, .8);
            m.path(red, false, .9, v(0, 20.5, 0), v(2, 22.4, 0), v(5, 21.8, 0), v(6.4, 19.5, 0));
            m.ball(white, false, 6.6, 18.8, 0, 1.5, 1.5, 1.5);
            for (int k = 0; k < 22; k++) {
                double a = k / 22.0 * 2 * Math.PI;
                m.ball(white, false, Math.cos(a) * 4.5, 16.3, Math.sin(a) * 4.5, 1, 1, 1);
            }
        } else if (i == 1) {
            antlers(m, 16, 1.3);
            m.path(0xd4142f, false, .35, v(-4.4, 12.5, 0), v(-4.4, 16.3, 0), v(4.4, 16.3, 0), v(4.4, 12.5, 0));
        } else if (i == 2) {
            m.rod(white, false, v(0, 15.7, 0), v(0, 18.3, 0), 4.4, 4.4).ring(gold, false, 16.2, 4.45, .3);
            for (int k = 0; k < 7; k++) {
                double a = k / 7.0 * 2 * Math.PI;
                m.ball(white, false, Math.cos(a) * 2.8, 20, Math.sin(a) * 2.8, 2.7, 2.7, 2.7);
            }
            m.ball(white, false, 0, 21, 0, 3.4, 3.4, 3.4);
        } else if (i == 3) {
            m.ring(gold, false, 16.5, 4.5, .5).ring(gold, false, 17.6, 4.55, .4);
            for (int k = 0; k < 8; k++) {
                double a = k / 8.0 * 2 * Math.PI, x = Math.cos(a) * 4.5, z = Math.sin(a) * 4.5;
                m.rod(gold, false, v(x, 17.4, z), v(x, k % 2 == 0 ? 21 : 19.8, z), .8, .01);
                m.octa(k % 2 == 0 ? 0xff3f6c : 0x4fd8ff, true, x * 1.1, 17, z * 1.1, .6, .8, .6);
            }
        } else {
            m.ring(0xd9964e, false, 20, 4, 1.2).ring(0xff6fa8, true, 20.5, 4, 1.05);
            for (int k = 0; k < 30; k++) {
                double a = k * 2.4, r = 3.4 + (k % 5) * .3;
                m.box(new int[]{0xffffff, 0x6ff0ff, 0xffe45a}[k % 3], true, Math.cos(a) * r, 21.6, Math.sin(a) * r, .4, .2, .4);
            }
        }
        return m;
    }

    public static int[] auraColors(int i) {
        return switch (i) {
            case 0 -> new int[]{0xff3b4a, 0x3dff7a, 0xffd84a, 0x4ab8ff};
            case 1 -> new int[]{0xff6fae, 0xffc2dd};
            case 2 -> new int[]{0xffd84a, 0xffffff};
            case 3 -> new int[]{0xff5a1f, 0xffc23f};
            default -> new int[]{0x9fe4ff, 0xffffff};
        };
    }

    private CosmeticModels() {
    }
}
