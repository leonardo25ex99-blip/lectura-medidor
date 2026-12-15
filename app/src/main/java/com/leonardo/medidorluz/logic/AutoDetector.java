package com.leonardo.medidorluz.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

/**
 * Detección automática de un medidor de 5 carátulas, sin dependencias.
 * 1) Busca manchas oscuras (manecillas) del mismo tamaño alineadas en fila.
 * 2) En cada una ajusta un círculo (RANSAC) al anillo de números: ese es el centro real.
 * 3) Lee la manecilla: eje principal de la mancha y la punta es el lado más largo.
 * Trabaja sobre una imagen ARGB reducida (~1000 px de lado mayor).
 */
public final class AutoDetector {

    public static final class Result {
        public final int n;
        public final float[] cx, cy, angle;
        public float ring; // radio del anillo de números
        public int found;  // carátulas con anillo confirmado
        Result(int n) { this.n = n; cx = new float[n]; cy = new float[n]; angle = new float[n]; }
    }

    /** Detecta automáticamente si el medidor tiene 5 o 4 carátulas. */
    public static Result detectAny(int[] argb, int w, int h) {
        Result r5 = detect(argb, w, h, 5);
        if (r5 != null && r5.found >= 4) return r5;
        Result r4 = detect(argb, w, h, 4);
        if (r4 != null && (r5 == null || r4.found > r5.found)) return r4;
        return r5;
    }

    private static final class Comp {
        int area; double sx, sy; int minX, minY, maxX, maxY; boolean border;
        double x() { return sx / area; }
        double y() { return sy / area; }
        int len() { return Math.max(maxX - minX + 1, maxY - minY + 1); }
    }

    // ---------- API ----------

    public static Result detect(int[] argb, int w, int h, int N) {
        float[] g = gray(argb);
        int m = Math.min(w, h);
        boolean[] dark = darkMask(g, w, h, (int) (m * 0.08f) | 1, 12f);
        List<Comp> comps = components(dark, w, h);
        List<Comp> all = new ArrayList<>();
        for (Comp c : comps) if (!c.border) all.add(c);
        List<Comp> nd = new ArrayList<>();
        double minA = Math.pow(m * 0.012, 2);
        for (Comp c : all) if (c.area > minA && c.len() < m * 0.3) nd.add(c);
        if (nd.size() > 400) return null;

        List<int[]> chains = chains(nd, N);
        int bestOk = -1, bestTot = -1;
        double[][] bestFits = null; double bestGm = 0;
        for (int[] ch : chains) {
            double gm = 0;
            for (int k = 0; k < N - 1; k++) gm += dist(nd.get(ch[k]), nd.get(ch[k + 1]));
            gm /= (N - 1);
            double[][] fits = new double[N][];
            int ok = 0, tot = 0;
            for (int k = 0; k < N; k++) {
                double[] f = ring(nd.get(ch[k]), all, gm);
                if (f != null) { tot += (int) f[3]; if (f[3] >= 5) { fits[k] = f; ok++; } }
            }
            if (ok >= 2) {
                // coherencia: anillos del mismo tamaño y separación acorde al tamaño
                double mr = 0; int c = 0;
                for (double[] f : fits) if (f != null) { mr += f[2]; c++; }
                mr /= c;
                double var = 0;
                for (double[] f : fits) if (f != null) var += (f[2] - mr) * (f[2] - mr);
                double cv = Math.sqrt(var / c) / mr;
                double ratio = gm / mr;
                if (cv > 0.2 || ratio < 2.0 || ratio > 4.5) continue;
            }
            if (ok > bestOk || (ok == bestOk && tot > bestTot)) {
                bestOk = ok; bestTot = tot; bestFits = fits; bestGm = gm;
            }
        }
        if (bestFits == null || bestOk < Math.min(3, N - 1)) return null;

        // radio = mediana de los anillos encontrados
        List<Double> rs = new ArrayList<>();
        for (double[] f : bestFits) if (f != null) rs.add(f[2]);
        double[] rArr = new double[rs.size()];
        for (int i = 0; i < rArr.length; i++) rArr[i] = rs.get(i);
        Arrays.sort(rArr);
        double rr = rArr[rArr.length / 2];

        Result res = new Result(N);
        res.ring = (float) rr;
        res.found = bestOk;
        // centros faltantes: recta por los conocidos
        double sj = 0, sx = 0, sy = 0, sjj = 0, sjx = 0, sjy = 0; int n = 0;
        for (int k = 0; k < N; k++) if (bestFits[k] != null) {
            sj += k; sx += bestFits[k][0]; sy += bestFits[k][1];
            sjj += k * k; sjx += k * bestFits[k][0]; sjy += k * bestFits[k][1]; n++;
        }
        double den = n * sjj - sj * sj;
        for (int k = 0; k < N; k++) {
            if (bestFits[k] != null) {
                res.cx[k] = (float) bestFits[k][0];
                res.cy[k] = (float) bestFits[k][1];
            } else {
                double bx = (n * sjx - sj * sx) / den, ax = (sx - bx * sj) / n;
                double by = (n * sjy - sj * sy) / den, ay = (sy - by * sj) / n;
                res.cx[k] = (float) (ax + bx * k);
                res.cy[k] = (float) (ay + by * k);
            }
            res.angle[k] = needleAngle(g, w, h, res.cx[k], res.cy[k], res.ring);
        }
        return res;
    }

    /** Ángulo (grados desde las 12, horario) de la manecilla dado el centro y el radio del anillo. */
    public static float needleAngle(int[] argb, int w, int h, float cx, float cy, float ring) {
        return needleAngle(gray(argb), w, h, cx, cy, ring);
    }

    // ---------- Manecilla ----------

    static float needleAngle(float[] g, int w, int h, float cx, float cy, float ring) {
        int R = (int) (ring * 0.9f);
        int x0 = Math.max(0, (int) (cx - R)), y0 = Math.max(0, (int) (cy - R));
        int x1 = Math.min(w - 1, (int) (cx + R)), y1 = Math.min(h - 1, (int) (cy + R));
        int sw = x1 - x0 + 1, sh = y1 - y0 + 1;
        if (sw < 5 || sh < 5) return rayAngle(g, w, h, cx, cy, ring);
        float lim = ring * 0.85f;
        float[] vals = new float[sw * sh]; int nv = 0;
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            if (Math.hypot(x - cx, y - cy) < lim) vals[nv++] = g[y * w + x];
        }
        if (nv < 20) return rayAngle(g, w, h, cx, cy, ring);
        float[] v2 = Arrays.copyOf(vals, nv); Arrays.sort(v2);
        float thr = v2[nv / 2] * 0.6f;
        boolean[] dk = new boolean[sw * sh];
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            dk[(y - y0) * sw + (x - x0)] = Math.hypot(x - cx, y - cy) < lim && g[y * w + x] < thr;
        }
        // componente más grande que llegue cerca del centro
        int[] lab = new int[sw * sh];
        int[] stack = new int[sw * sh];
        int bestLab = 0, bestArea = 0, cur = 0;
        for (int i = 0; i < sw * sh; i++) {
            if (!dk[i] || lab[i] != 0) continue;
            cur++; int sp = 0, area = 0; double dmin = 1e9;
            stack[sp++] = i; lab[i] = cur;
            while (sp > 0) {
                int p = stack[--sp]; area++;
                int px = p % sw, py = p / sw;
                double d = Math.hypot(px + x0 - cx, py + y0 - cy);
                if (d < dmin) dmin = d;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int qx = px + dx, qy = py + dy;
                    if (qx < 0 || qy < 0 || qx >= sw || qy >= sh) continue;
                    int q = qy * sw + qx;
                    if (dk[q] && lab[q] == 0) { lab[q] = cur; stack[sp++] = q; }
                }
            }
            if (dmin < ring * 0.25 && area > bestArea) { bestArea = area; bestLab = cur; }
        }
        if (bestArea < 15) return rayAngle(g, w, h, cx, cy, ring);
        double[] X = new double[bestArea], Y = new double[bestArea]; int k = 0;
        double mx = 0, my = 0;
        for (int i = 0; i < sw * sh; i++) if (lab[i] == bestLab) {
            X[k] = (i % sw) + x0 - cx; Y[k] = (i / sw) + y0 - cy; mx += X[k]; my += Y[k]; k++;
        }
        mx /= k; my /= k;
        double sxx = 0, syy = 0, sxy = 0;
        for (int i = 0; i < k; i++) {
            double a = X[i] - mx, b = Y[i] - my; sxx += a * a; syy += b * b; sxy += a * b;
        }
        double th = 0.5 * Math.atan2(2 * sxy, sxx - syy);
        double ax = Math.cos(th), ay = Math.sin(th);
        double[] p = new double[k];
        for (int i = 0; i < k; i++) p[i] = X[i] * ax + Y[i] * ay;
        double[] ps = Arrays.copyOf(p, k); Arrays.sort(ps);
        double hi = ps[Math.min(k - 1, (int) (k * 0.99))];
        double lo = -ps[(int) (k * 0.01)];
        int sgn = hi >= lo ? 1 : -1;
        double ext = Math.max(hi, lo);
        double tx = 0, ty = 0; int nt = 0;
        for (int i = 0; i < k; i++) if (p[i] * sgn > 0.75 * ext) { tx += X[i]; ty += Y[i]; nt++; }
        if (nt == 0) return rayAngle(g, w, h, cx, cy, ring);
        tx /= nt; ty /= nt;
        double deg = Math.toDegrees(Math.atan2(tx, -ty));
        return (float) ((deg + 360) % 360);
    }

    /** Respaldo: rayo más oscuro. */
    static float rayAngle(float[] g, int w, int h, float cx, float cy, float ring) {
        int steps = 180; float[] sc = new float[steps];
        for (int s = 0; s < steps; s++) {
            double a = Math.toRadians(s * 2.0);
            double dx = Math.sin(a), dy = -Math.cos(a); float sum = 0; int n = 0;
            for (int j = 0; j < 32; j++) {
                double r = ring * (0.15 + 0.7 * j / 31.0);
                int x = (int) (cx + dx * r), y = (int) (cy + dy * r);
                if (x >= 0 && y >= 0 && x < w && y < h) { sum += 255f - g[y * w + x]; n++; }
            }
            sc[s] = n > 0 ? sum / n : 0;
        }
        int best = 0; float bv = -1;
        for (int s = 0; s < steps; s++) {
            float v = sc[(s + steps - 1) % steps] * 0.25f + sc[s] * 0.5f + sc[(s + 1) % steps] * 0.25f;
            if (v > bv) { bv = v; best = s; }
        }
        return best * 2f;
    }

    // ---------- Búsqueda de la fila ----------

    private static double dist(Comp a, Comp b) { return Math.hypot(b.x() - a.x(), b.y() - a.y()); }

    private static List<int[]> chains(List<Comp> nd, int L) {
        List<int[]> out = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        int N = nd.size();
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) {
            Comp A = nd.get(a), B = nd.get(b);
            if (B.x() <= A.x()) continue;
            if (Math.max(A.area, B.area) > 2.5 * Math.min(A.area, B.area)) continue;
            double d = dist(A, B), Lm = (A.len() + B.len()) / 2.0;
            if (!(d > Lm && d < 4.5 * Lm) || Math.abs(B.y() - A.y()) > 0.4 * d) continue;
            int[] ch = new int[L]; ch[0] = a; ch[1] = b; int len = 2;
            while (len < L) {
                Comp Q = nd.get(ch[len - 1]), F = nd.get(ch[0]);
                double vx = (Q.x() - F.x()) / (len - 1), vy = (Q.y() - F.y()) / (len - 1);
                double dd = Math.hypot(vx, vy);
                int bk = -1; double be = 1e18;
                for (int k = 0; k < N; k++) {
                    boolean used = false;
                    for (int t = 0; t < len; t++) if (ch[t] == k) { used = true; break; }
                    if (used) continue;
                    Comp K = nd.get(k);
                    if (Math.max(K.area, A.area) > 3.0 * Math.min(K.area, A.area)) continue;
                    double e = Math.hypot(K.x() - Q.x() - vx, K.y() - Q.y() - vy);
                    if (e < 0.45 * dd && e < be) { be = e; bk = k; }
                }
                if (bk < 0) break;
                ch[len++] = bk;
            }
            if (len == L) {
                String key = Arrays.toString(ch);
                if (seen.add(key)) out.add(ch);
            }
        }
        return out;
    }

    /** Ajuste RANSAC del anillo de números alrededor de una manecilla: {cx, cy, r, inliers}. */
    private static double[] ring(Comp c, List<Comp> all, double gm) {
        List<double[]> pts = new ArrayList<>();
        for (Comp d : all) {
            if (d.area > c.area * 0.015 && d.area < c.area * 0.45) {
                double dd = Math.hypot(d.x() - c.x(), d.y() - c.y());
                if (dd > 3 && dd < 0.7 * gm) pts.add(new double[]{d.x(), d.y()});
            }
        }
        int n = pts.size();
        if (n < 5) return null;
        Random rnd = new Random(1);
        int bestIn = 0; boolean[] bestMask = null;
        for (int it = 0; it < 300; it++) {
            int i = rnd.nextInt(n), j = rnd.nextInt(n), k = rnd.nextInt(n);
            if (i == j || j == k || i == k) continue;
            double[] cc = circ3(pts.get(i), pts.get(j), pts.get(k));
            if (cc == null) continue;
            if (!(cc[2] > 0.2 * gm && cc[2] < 0.55 * gm)) continue;
            if (Math.hypot(cc[0] - c.x(), cc[1] - c.y()) > 0.4 * gm) continue;
            boolean[] mask = new boolean[n]; int in = 0;
            for (int t = 0; t < n; t++) {
                double e = Math.abs(Math.hypot(pts.get(t)[0] - cc[0], pts.get(t)[1] - cc[1]) - cc[2]);
                if (e < 0.045 * gm) { mask[t] = true; in++; }
            }
            if (in > bestIn) { bestIn = in; bestMask = mask; }
        }
        if (bestIn < 5) return new double[]{0, 0, 0, bestIn};
        double[] f = lsq(pts, bestMask);
        if (f == null) return null;
        return new double[]{f[0], f[1], f[2], bestIn};
    }

    private static double[] circ3(double[] a, double[] b, double[] c) {
        double x1 = a[0], y1 = a[1], x2 = b[0], y2 = b[1], x3 = c[0], y3 = c[1];
        double d = 2 * (x1 * (y2 - y3) + x2 * (y3 - y1) + x3 * (y1 - y2));
        if (Math.abs(d) < 1e-6) return null;
        double s1 = x1 * x1 + y1 * y1, s2 = x2 * x2 + y2 * y2, s3 = x3 * x3 + y3 * y3;
        double ux = (s1 * (y2 - y3) + s2 * (y3 - y1) + s3 * (y1 - y2)) / d;
        double uy = (s1 * (x3 - x2) + s2 * (x1 - x3) + s3 * (x2 - x1)) / d;
        return new double[]{ux, uy, Math.hypot(x1 - ux, y1 - uy)};
    }

    /** Círculo por mínimos cuadrados (Kasa). */
    private static double[] lsq(List<double[]> pts, boolean[] mask) {
        double[][] M = new double[3][4];
        for (int i = 0; i < pts.size(); i++) {
            if (!mask[i]) continue;
            double x = pts.get(i)[0], y = pts.get(i)[1];
            double[] row = {2 * x, 2 * y, 1};
            double b = x * x + y * y;
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) M[r][c] += row[r] * row[c];
                M[r][3] += row[r] * b;
            }
        }
        for (int col = 0; col < 3; col++) {
            int piv = col;
            for (int r = col + 1; r < 3; r++) if (Math.abs(M[r][col]) > Math.abs(M[piv][col])) piv = r;
            double[] t = M[col]; M[col] = M[piv]; M[piv] = t;
            if (Math.abs(M[col][col]) < 1e-9) return null;
            for (int r = 0; r < 3; r++) {
                if (r == col) continue;
                double f = M[r][col] / M[col][col];
                for (int c = col; c < 4; c++) M[r][c] -= f * M[col][c];
            }
        }
        double cx = M[0][3] / M[0][0], cy = M[1][3] / M[1][1], cc = M[2][3] / M[2][2];
        double r2 = cc + cx * cx + cy * cy;
        if (r2 <= 0) return null;
        return new double[]{cx, cy, Math.sqrt(r2)};
    }

    // ---------- Imagen ----------

    static float[] gray(int[] argb) {
        float[] g = new float[argb.length];
        for (int i = 0; i < argb.length; i++) {
            int p = argb[i];
            g[i] = 0.299f * ((p >> 16) & 0xff) + 0.587f * ((p >> 8) & 0xff) + 0.114f * (p & 0xff);
        }
        return g;
    }

    static boolean[] darkMask(float[] g, int w, int h, int bs, float c) {
        double[] in = new double[(w + 1) * (h + 1)];
        for (int y = 0; y < h; y++) {
            double row = 0;
            for (int x = 0; x < w; x++) {
                row += g[y * w + x];
                in[(y + 1) * (w + 1) + x + 1] = in[y * (w + 1) + x + 1] + row;
            }
        }
        int r = bs / 2;
        boolean[] out = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            int ya = Math.max(0, y - r), yb = Math.min(h, y + r + 1);
            for (int x = 0; x < w; x++) {
                int xa = Math.max(0, x - r), xb = Math.min(w, x + r + 1);
                double s = in[yb * (w + 1) + xb] - in[ya * (w + 1) + xb] - in[yb * (w + 1) + xa] + in[ya * (w + 1) + xa];
                double mean = s / ((xb - xa) * (yb - ya));
                out[y * w + x] = g[y * w + x] < mean - c;
            }
        }
        return out;
    }

    static List<Comp> components(boolean[] mask, int w, int h) {
        int[] lab = new int[w * h];
        int[] stack = new int[w * h];
        List<Comp> out = new ArrayList<>();
        int cur = 0;
        for (int i = 0; i < w * h; i++) {
            if (!mask[i] || lab[i] != 0) continue;
            cur++;
            Comp c = new Comp();
            c.minX = Integer.MAX_VALUE; c.minY = Integer.MAX_VALUE;
            int sp = 0; stack[sp++] = i; lab[i] = cur;
            while (sp > 0) {
                int p = stack[--sp];
                int px = p % w, py = p / w;
                c.area++; c.sx += px; c.sy += py;
                if (px < c.minX) c.minX = px; if (px > c.maxX) c.maxX = px;
                if (py < c.minY) c.minY = py; if (py > c.maxY) c.maxY = py;
                if (px == 0 || py == 0 || px == w - 1 || py == h - 1) c.border = true;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int qx = px + dx, qy = py + dy;
                    if (qx < 0 || qy < 0 || qx >= w || qy >= h) continue;
                    int q = qy * w + qx;
                    if (mask[q] && lab[q] == 0) { lab[q] = cur; stack[sp++] = q; }
                }
            }
            out.add(c);
        }
        return out;
    }
}
