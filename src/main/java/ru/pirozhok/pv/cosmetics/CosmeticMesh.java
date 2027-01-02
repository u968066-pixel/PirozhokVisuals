package ru.pirozhok.pv.cosmetics;

/** Цветные квады одной модели в «пиксельных» координатах: Y вверх, лицо смотрит в +Z, верх головы на y=16. */
public final class CosmeticMesh {
    public float[] xyz = new float[3072];
    public int[] colors = new int[256];
    public int quads;

    private static final double LX = 0.33, LY = 0.67, LZ = 0.66;

    private void quad(int color, boolean glow, float[] a, float[] b, float[] c, float[] d) {
        if (quads == colors.length) {
            colors = java.util.Arrays.copyOf(colors, quads * 2);
            xyz = java.util.Arrays.copyOf(xyz, quads * 24);
        }
        float light = 1f;
        if (!glow) {
            double ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
            double vx = d[0] - b[0], vy = d[1] - b[1], vz = d[2] - b[2];
            double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1e-9) light = (float) (0.55 + 0.45 * Math.abs(nx * LX + ny * LY + nz * LZ) / len);
        }
        int r = (int) (((color >> 16) & 255) * light), g = (int) (((color >> 8) & 255) * light), bl = (int) ((color & 255) * light);
        colors[quads] = 0xFF000000 | r << 16 | g << 8 | bl;
        float[][] v = {a, b, c, d};
        for (int i = 0; i < 4; i++) System.arraycopy(v[i], 0, xyz, quads * 12 + i * 3, 3);
        quads++;
    }

    private static float[] p(double x, double y, double z) {
        return new float[]{(float) x, (float) y, (float) z};
    }

    public CosmeticMesh ball(int color, boolean glow, double x, double y, double z, double rx, double ry, double rz) {
        int lon = 12, lat = 8;
        for (int j = 0; j < lat; j++) {
            double a = Math.PI * j / lat - Math.PI / 2, b = Math.PI * (j + 1) / lat - Math.PI / 2;
            for (int i = 0; i < lon; i++) {
                double s = 2 * Math.PI * i / lon, t = 2 * Math.PI * (i + 1) / lon;
                quad(color, glow,
                        p(x + rx * Math.cos(a) * Math.cos(s), y + ry * Math.sin(a), z + rz * Math.cos(a) * Math.sin(s)),
                        p(x + rx * Math.cos(a) * Math.cos(t), y + ry * Math.sin(a), z + rz * Math.cos(a) * Math.sin(t)),
                        p(x + rx * Math.cos(b) * Math.cos(t), y + ry * Math.sin(b), z + rz * Math.cos(b) * Math.sin(t)),
                        p(x + rx * Math.cos(b) * Math.cos(s), y + ry * Math.sin(b), z + rz * Math.cos(b) * Math.sin(s)));
            }
        }
        return this;
    }

    /** Усечённый конус между двумя точками: цилиндр, конус или кусок трубки. */
    public CosmeticMesh rod(int color, boolean glow, double[] a, double[] b, double ra, double rb) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return this;
        dx /= len; dy /= len; dz /= len;
        double hx = Math.abs(dy) < 0.9 ? 0 : 1, hy = Math.abs(dy) < 0.9 ? 1 : 0;
        double ux = -dz * hy, uy = dz * hx, uz = dx * hy - dy * hx;
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        int sides = 8;
        for (int i = 0; i < sides; i++) {
            double s = 2 * Math.PI * i / sides, t = 2 * Math.PI * (i + 1) / sides;
            double sx = ux * Math.cos(s) + vx * Math.sin(s), sy = uy * Math.cos(s) + vy * Math.sin(s), sz = uz * Math.cos(s) + vz * Math.sin(s);
            double tx = ux * Math.cos(t) + vx * Math.sin(t), ty = uy * Math.cos(t) + vy * Math.sin(t), tz = uz * Math.cos(t) + vz * Math.sin(t);
            quad(color, glow, p(a[0] + sx * ra, a[1] + sy * ra, a[2] + sz * ra), p(a[0] + tx * ra, a[1] + ty * ra, a[2] + tz * ra),
                    p(b[0] + tx * rb, b[1] + ty * rb, b[2] + tz * rb), p(b[0] + sx * rb, b[1] + sy * rb, b[2] + sz * rb));
        }
        return this;
    }

    public CosmeticMesh path(int color, boolean glow, double r, double[]... pts) {
        for (int i = 1; i < pts.length; i++) rod(color, glow, pts[i - 1], pts[i], r, r);
        return this;
    }

    /** Горизонтальное кольцо. */
    public CosmeticMesh ring(int color, boolean glow, double y, double radius, double thick) {
        int n = 24;
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n, b = 2 * Math.PI * (i + 1) / n;
            rod(color, glow, new double[]{Math.cos(a) * radius, y, Math.sin(a) * radius},
                    new double[]{Math.cos(b) * radius, y, Math.sin(b) * radius}, thick, thick);
        }
        return this;
    }

    public CosmeticMesh octa(int color, boolean glow, double x, double y, double z, double sx, double sy, double sz) {
        for (int i : new int[]{-1, 1}) for (int j : new int[]{-1, 1}) for (int k : new int[]{-1, 1}) {
            float[] a = p(x + i * sx, y, z), b = p(x, y + j * sy, z), c = p(x, y, z + k * sz);
            quad(color, glow, a, b, c, c);
        }
        return this;
    }

    public CosmeticMesh box(int color, boolean glow, double x, double y, double z, double w, double h, double d) {
        float[][] c = new float[8][];
        for (int i = 0; i < 8; i++) c[i] = p(x + ((i & 1) == 0 ? -w : w) / 2, y + ((i & 2) == 0 ? -h : h) / 2, z + ((i & 4) == 0 ? -d : d) / 2);
        int[][] f = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        for (int[] q : f) quad(color, glow, c[q[0]], c[q[1]], c[q[2]], c[q[3]]);
        return this;
    }

    /** Плоская фигура с толщиной. Точка {x,y} — отрезок, {cx,cy,x,y} — плавная кривая. */
    public CosmeticMesh prism(int color, boolean glow, double z, double depth, double[][] outline) {
        java.util.List<double[]> pts = new java.util.ArrayList<>();
        for (double[] o : outline) {
            if (o.length == 2) pts.add(o);
            else {
                double[] s = pts.get(pts.size() - 1);
                for (int i = 1; i <= 8; i++) {
                    double t = i / 8.0, u = 1 - t;
                    pts.add(new double[]{u * u * s[0] + 2 * u * t * o[0] + t * t * o[2], u * u * s[1] + 2 * u * t * o[1] + t * t * o[3]});
                }
            }
        }
        for (int i = pts.size() - 1; i > 0; i--) {
            if (Math.hypot(pts.get(i)[0] - pts.get(i - 1)[0], pts.get(i)[1] - pts.get(i - 1)[1]) < 1e-6) pts.remove(i);
        }
        if (pts.size() > 1 && Math.hypot(pts.get(0)[0] - pts.get(pts.size() - 1)[0], pts.get(0)[1] - pts.get(pts.size() - 1)[1]) < 1e-6) {
            pts.remove(pts.size() - 1);
        }
        double area = 0;
        for (int i = 0; i < pts.size(); i++) {
            double[] a = pts.get(i), b = pts.get((i + 1) % pts.size());
            area += a[0] * b[1] - b[0] * a[1];
            quad(color, glow, p(a[0], a[1], z - depth / 2), p(b[0], b[1], z - depth / 2), p(b[0], b[1], z + depth / 2), p(a[0], a[1], z + depth / 2));
        }
        if (area < 0) java.util.Collections.reverse(pts);
        // триангуляция отрезанием «ушей»
        int guard = 2000;
        while (pts.size() >= 3 && guard-- > 0) {
            int n = pts.size(), ear = -1;
            for (int i = 0; i < n && ear < 0; i++) {
                double[] a = pts.get((i + n - 1) % n), b = pts.get(i), c = pts.get((i + 1) % n);
                if (cross(a, b, c) <= 1e-9) continue;
                boolean free = true;
                for (double[] q : pts) {
                    if (q != a && q != b && q != c && cross(a, b, q) >= 0 && cross(b, c, q) >= 0 && cross(c, a, q) >= 0) { free = false; break; }
                }
                if (free) ear = i;
            }
            if (ear < 0) ear = 0;
            double[] a = pts.get((ear + n - 1) % n), b = pts.get(ear), c = pts.get((ear + 1) % n);
            for (double side : new double[]{z - depth / 2, z + depth / 2}) {
                quad(color, glow, p(a[0], a[1], side), p(b[0], b[1], side), p(c[0], c[1], side), p(c[0], c[1], side));
            }
            pts.remove(ear);
        }
        return this;
    }

    private static double cross(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }
}
