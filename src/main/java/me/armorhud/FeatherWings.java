package me.armorhud;

/** Крылья из настоящих перьев. Только геометрия: точки (u, v, depth) и цвет. */
public class FeatherWings {
    public interface Canvas {
        void quad(double[] a, double[] b, double[] c, double[] d, int rgb);
    }

    public static final String[] NAMES = {"Серафим", "Морфо", "Виверна", "Костяные", "Клинки", "Пиксельные",
        "Стрекоза", "Механические", "Феникс", "Щупальца", "Молнии", "Лунные"};

    private static final int[] SERAPH = {0xFFFFFF, 0xFFE7AE, 0xFFC845};

    record Quad(double[] a, double[] b, double[] c, double[] d, int rgb) {}

    private static final java.util.ArrayList<Quad> MESH = new java.util.ArrayList<>();
    private static int meshLook = -1;
    private static long meshFrame;

    /** Готовая сетка крыла. Неподвижные виды строятся один раз, живые — до 60 раз в секунду. */
    static java.util.List<Quad> mesh(int look, double time) {
        boolean still = look == 2 || look == 3 || look == 5;
        long frame = still ? 0 : (long) (time * 60);
        if (look != meshLook || frame != meshFrame) {
            meshLook = look;
            meshFrame = frame;
            MESH.clear();
            build(look, time, (a, b, c, d, rgb) -> MESH.add(new Quad(a, b, c, d, rgb)));
        }
        return MESH;
    }

    public static void build(int look, double time, Canvas canvas) {
        switch (look) {
            case 0 -> wing(canvas, SERAPH, time, 1.0, 0.0, 0.0);
            case 1 -> morpho(canvas, time);
            case 2 -> wyvern(canvas);
            case 3 -> bones(canvas);
            case 4 -> blades(canvas, time);
            case 5 -> pixel(canvas);
            case 6 -> dragonfly(canvas, time);
            case 7 -> mecha(canvas, time);
            case 8 -> phoenix(canvas, time);
            case 9 -> tentacles(canvas, time);
            case 10 -> lightning(canvas, time);
            default -> moons(canvas, time);
        }
    }

    /** Бабочка: полупрозрачные доли с тёмной кромкой и прожилками. */
    private static void morpho(Canvas c, double time) {
        double[][] upper = {{0.04, 0.08}, {0.2, 0.55}, {0.55, 0.9}, {0.98, 1.02}, {1.25, 0.9}, {1.22, 0.6},
            {0.98, 0.3}, {0.6, 0.1}, {0.3, 0.02}};
        double[][] lower = {{0.04, -0.02}, {0.35, -0.02}, {0.7, -0.14}, {0.9, -0.4}, {0.86, -0.66}, {0.64, -0.8},
            {0.4, -0.72}, {0.2, -0.45}, {0.08, -0.2}};
        for (double[][] lobe : new double[][][] {smooth(upper), smooth(lower)}) {
            double[] root = lobe[0];
            for (int i = 1; i < lobe.length - 1; i++) {
                double[] a = lobe[i], b = lobe[i + 1];
                double[] ia = toward(root, a, 0.55), ib = toward(root, b, 0.55);
                tri(c, root, ia, ib, 0, 0xC8000000 | 0x9B86FF);
                quad(c, ia, a, b, ib, 0, 0xB4000000 | ((i / 3) % 2 == 0 ? 0x46D6FF : 0x5CC4FF));
                stroke(c, a, b, 0.03, 0.03, 0.004, 0xFF14163A);
            }
            for (int i = 3; i < lobe.length; i += 6) {
                stroke(c, root, toward(root, lobe[i], 0.93), 0.018, 0.005, 0.006, 0xFF232A66);
            }
            stroke(c, root, lobe[1], 0.035, 0.025, 0.006, 0xFF14163A);
        }
    }

    /** Скругляет контур: между соседними точками добавляет ещё две по плавной кривой. */
    private static double[][] smooth(double[][] p) {
        double[][] result = new double[(p.length - 1) * 3 + 1][];
        for (int i = 0; i < result.length; i++) {
            int k = Math.min(i / 3, p.length - 2);
            double t = (i - k * 3) / 3.0;
            double[] a = p[Math.max(0, k - 1)], b = p[k], c = p[k + 1], d = p[Math.min(p.length - 1, k + 2)];
            double[] point = new double[2];
            for (int n = 0; n < 2; n++) {
                point[n] = 0.5 * (2 * b[n] + (c[n] - a[n]) * t + (2 * a[n] - 5 * b[n] + 4 * c[n] - d[n]) * t * t
                    + (3 * b[n] - a[n] - 3 * c[n] + d[n]) * t * t * t);
            }
            result[i] = point;
        }
        return result;
    }

    /** Дракон: кости-пальцы и перепонка с глубокими вырезами. */
    private static void wyvern(Canvas c) {
        double[] root = {0.05, 0.05}, elbow = {0.45, 0.6}, claw = {0.55, 0.88};
        double[][] tips = {{1.45, 0.45}, {1.25, -0.12}, {0.85, -0.45}, {0.42, -0.55}, {0.06, -0.3}};
        for (int i = 0; i < tips.length - 1; i++) {
            double[] previous = tips[i];
            for (int k = 1; k <= 8; k++) {
                double t = k / 8.0;
                double[] next = toward(tips[i], tips[i + 1], t);
                next = toward(next, elbow, 0.3 * Math.sin(Math.PI * t));
                tri(c, elbow, previous, next, 0, i % 2 == 0 ? 0xF01B0F28 : 0xF0241436);
                stroke(c, previous, next, 0.02, 0.02, 0.003, 0xFF6E2A9E);
                previous = next;
            }
        }
        tri(c, root, elbow, tips[4], 0, 0xF01B0F28);
        stroke(c, root, elbow, 0.1, 0.075, 0.01, 0xFF3A2450);
        for (double[] tip : tips) {
            stroke(c, elbow, tip, 0.055, 0.006, 0.012, 0xFFA93CFF);
        }
        stroke(c, elbow, claw, 0.06, 0.004, 0.014, 0xFFE8D8FF);
    }

    /** Скелет: дуга-хребет и ломаные рёбра-шипы, без перепонки. */
    private static void bones(Canvas c) {
        double[][] spine = {{0.05, 0.05}, {0.28, 0.42}, {0.55, 0.62}, {0.85, 0.7}, {1.12, 0.62}};
        for (int i = 0; i < spine.length - 1; i++) {
            stroke(c, spine[i], spine[i + 1], 0.09 - i * 0.015, 0.075 - i * 0.015, 0.012, 0xFFD3122B);
        }
        for (int i = 1; i < spine.length; i++) {
            double[] from = spine[i];
            double length = 0.45 + 0.14 * i;
            double[] knee = {from[0] + length * 0.45, from[1] - length * 0.25};
            double[] back = {from[0] + length * 0.25, from[1] - length * 0.55};
            double[] end = {from[0] + length * 0.62, from[1] - length * 0.95};
            stroke(c, from, knee, 0.06, 0.05, 0.004, 0xFFFF2E44);
            stroke(c, knee, back, 0.05, 0.04, 0.006, 0xFF9C0A1E);
            stroke(c, back, end, 0.04, 0.002, 0.008, 0xFFFF2E44);
            stroke(c, knee, new double[] {knee[0] + 0.2, knee[1] + 0.02}, 0.03, 0.002, 0.008, 0xFFFF6070);
        }
    }

    /** Клинки: отдельные ледяные лезвия, которые парят веером. */
    private static void blades(Canvas c, double time) {
        double[] angles = {1.0, 0.55, 0.12, -0.32, -0.78};
        double[] lengths = {0.7, 1.0, 1.15, 0.9, 0.65};
        for (int i = 0; i < angles.length; i++) {
            double a = angles[i];
            double gap = 0.22 + 0.04 * Math.sin(time * 2.4 + i * 1.3);
            double du = Math.cos(a), dv = Math.sin(a);
            double[] base = {0.08 + du * gap, 0.1 + dv * gap};
            double[] tip = {base[0] + du * lengths[i], base[1] + dv * lengths[i]};
            double[] mid = toward(base, tip, 0.28);
            double[] up = {mid[0] - dv * 0.085, mid[1] + du * 0.085};
            double[] down = {mid[0] + dv * 0.085, mid[1] - du * 0.085};
            quad(c, base, up, tip, mid, 0.006, 0xE6BFF6FF);
            quad(c, base, mid, tip, down, 0.006, 0xE63A8CFF);
            stroke(c, base, tip, 0.012, 0.002, 0.01, 0xFFFFFFFF);
            stroke(c, new double[] {base[0] - dv * 0.1, base[1] + du * 0.1},
                new double[] {base[0] + dv * 0.1, base[1] - du * 0.1}, 0.035, 0.035, 0.012, 0xFFFFD45A);
        }
    }

    private static final String[] PIXELS = {
        ".........GGGGG.",
        "......GGGkkkkkG",
        "...GGGkkkkkkGG.",
        ".GGkkkkkkGGG...",
        "GkkkkkGGkkkkGG.",
        "kkkGGkkkkkGG...",
        "kkkkkkkGGG.....",
        "kkGGkkkkkGG....",
        ".kkkkGGG.......",
        "..kkkkkGG......",
        "...GGG........."};

    /** Пиксельные: из квадратиков, как модель из блоков. */
    private static void pixel(Canvas c) {
        double size = 0.085;
        for (int row = 0; row < PIXELS.length; row++) {
            for (int col = 0; col < PIXELS[row].length(); col++) {
                char mark = PIXELS[row].charAt(col);
                if (mark == '.') {
                    continue;
                }
                double u = 0.05 + col * size, v = 0.55 - row * size;
                // Заливка плавно переходит от фиолетового у спины к бирюзовому у кончика.
                int fill = 0xFF000000 | mix(0x6A2BD9, 0x22D3EE, col / 14.0);
                int colour = mark == 'G' ? 0xFFFFE27A : (row + col) % 2 == 0 ? fill : 0xFF000000 | mix(fill, 0, 0.22);
                quad(c, new double[] {u, v}, new double[] {u + size, v}, new double[] {u + size, v - size},
                    new double[] {u, v - size}, 0, colour);
            }
        }
    }

    /** Стрекоза: четыре узких прозрачных крылышка с жилками. */
    private static void dragonfly(Canvas c, double time) {
        double[][] set = {{0.55, 1.35, 0.11}, {-0.08, 1.2, 0.1}};
        for (int n = 0; n < 2; n++) {
            double a = set[n][0] + 0.06 * Math.sin(time * 9 + n * 2), length = set[n][1], half = set[n][2];
            double du = Math.cos(a), dv = Math.sin(a);
            double[] root = {0.05, 0.08 - n * 0.1};
            double[] previousTop = root, previousLow = root;
            for (int i = 1; i <= 14; i++) {
                double t = i / 14.0;
                double w = half * Math.sqrt(Math.max(0, Math.sin(Math.PI * Math.pow(t, 1.3))));
                double u = root[0] + du * length * t, v = root[1] + dv * length * t;
                double[] top = {u - dv * w, v + du * w}, low = {u + dv * w, v - du * w};
                int tint = mix(0x35F0D0, 0xB46CFF, t);
                quad(c, previousTop, top, low, previousLow, 0, 0xA0000000 | (i % 2 == 0 ? tint : mix(tint, 0xFFFFFF, 0.25)));
                if (i == 11) {
                    stroke(c, top, toward(top, low, 0.45), 0.05, 0.05, 0.007, 0xFF2A1E5C);
                }
                if (i % 2 == 0 && i < 14) {
                    stroke(c, previousTop, low, 0.005, 0.005, 0.005, 0x90FFFFFF);
                }
                stroke(c, previousTop, top, 0.016, 0.016, 0.004, 0xFF6FE6FF);
                stroke(c, previousLow, low, 0.012, 0.012, 0.004, 0xFF9C8CFF);
                if (i % 3 == 0) {
                    stroke(c, top, low, 0.006, 0.006, 0.005, 0xC0E8FFFF);
                }
                previousTop = top;
                previousLow = low;
            }
            stroke(c, root, previousTop, 0.014, 0.004, 0.006, 0xFFFFFFFF);
        }
    }

    /** Механические: стальные пластины на балке, под каждой горящая кромка. */
    private static void mecha(Canvas c, double time) {
        double[] root = {0.06, 0.1}, joint = {0.55, 0.55}, end = {1.2, 0.62};
        for (int i = 6; i >= 0; i--) {
            double t = i / 6.0;
            double[] at = i < 3 ? toward(root, joint, i / 3.0) : toward(joint, end, (i - 3) / 3.0);
            double a = -1.5 + 1.2 * t * t, length = 0.45 + 0.6 * t, w = 0.075;
            double du = Math.cos(a), dv = Math.sin(a);
            double[] left = {at[0] - dv * w, at[1] + du * w}, right = {at[0] + dv * w, at[1] - du * w};
            double[] farL = {left[0] + du * length, left[1] + dv * length};
            double[] farR = {right[0] + du * length * 0.75, right[1] + dv * length * 0.75};
            double depth = 0.001 * (7 - i);
            quad(c, left, farL, farR, right, depth, i % 2 == 0 ? 0xFF8A93A6 : 0xFF666E82);
            double glow = 0.5 + 0.5 * Math.sin(time * 4 - i * 0.7);
            stroke(c, farL, farR, 0.035, 0.035, depth + 0.001, 0xFF000000 | mix(0x136B8A, 0x52F5FF, glow));
            stroke(c, left, farL, 0.014, 0.014, depth + 0.001, 0xFFD5DCEA);
        }
        stroke(c, root, joint, 0.13, 0.11, 0.02, 0xFF2E3342);
        stroke(c, joint, end, 0.11, 0.05, 0.02, 0xFF2E3342);
        for (double[] hub : new double[][] {root, joint}) {
            quad(c, new double[] {hub[0] - 0.07, hub[1]}, new double[] {hub[0], hub[1] + 0.07},
                new double[] {hub[0] + 0.07, hub[1]}, new double[] {hub[0], hub[1] - 0.07}, 0.025, 0xFF52F5FF);
        }
    }

    /** Феникс: живые языки огня. */
    private static void phoenix(Canvas c, double time) {
        for (int i = 0; i < 9; i++) {
            double t = i / 8.0;
            double a = -1.15 + 1.75 * t;
            double length = 0.6 + 0.75 * Math.sin(Math.PI * (0.2 + 0.7 * t));
            flame(c, time, i, a, length, 0.14, 0.001 * i, 0xD81F0A, 0xFF5A14);
            flame(c, time, i, a, length * 0.65, 0.085, 0.015 + 0.001 * i, 0xFF9A1F, 0xFFE24A);
        }
    }

    private static void flame(Canvas c, double time, int i, double a, double length, double half,
            double depth, int from, int to) {
        double du = Math.cos(a), dv = Math.sin(a);
        double[] previousTop = {0.06, 0.12}, previousLow = {0.06, 0.02};
        for (int k = 1; k <= 8; k++) {
            double t = k / 8.0;
            double wave = 0.09 * t * Math.sin(time * 7 - t * 6 + i * 1.7);
            double u = 0.06 + du * length * t - dv * wave, v = 0.07 + dv * length * t + du * wave + 0.28 * t * t;
            double w = half * (1 - t) * (0.8 + 0.2 * Math.sin(time * 9 + i + k));
            double[] top = {u - dv * w, v + du * w}, low = {u + dv * w, v - du * w};
            quad(c, previousTop, top, low, previousLow, depth, 0xFF000000 | mix(from, to, t));
            previousTop = top;
            previousLow = low;
        }
    }

    /** Щупальца тьмы: извиваются, кончики светятся. */
    private static void tentacles(Canvas c, double time) {
        for (int i = 0; i < 4; i++) {
            double a = 0.85 - i * 0.55, length = 1.25 - Math.abs(i - 1) * 0.15;
            double du = Math.cos(a), dv = Math.sin(a);
            double[] previous = {0.05, 0.1 - i * 0.05};
            for (int k = 1; k <= 16; k++) {
                double t = k / 16.0;
                double wave = 0.17 * t * Math.sin(time * 2.6 - t * 7 + i * 1.9);
                double[] next = {0.05 + du * length * t - dv * wave, 0.1 - i * 0.05 + dv * length * t + du * wave};
                stroke(c, previous, next, 0.13 * (1 - t) + 0.02, 0.13 * (1 - t - 1.0 / 16) + 0.015, 0.001 * i,
                    0xFF000000 | mix(0x140A1F, 0xB23CFF, t * t));
                previous = next;
            }
        }
    }

    /** Молнии: ветвистые разряды, форма меняется несколько раз в секунду. */
    private static void lightning(Canvas c, double time) {
        long frame = (long) (time * 9);
        double[] angles = {0.75, 0.2, -0.35};
        for (int i = 0; i < angles.length; i++) {
            java.util.Random random = new java.util.Random(frame * 31 + i);
            double du = Math.cos(angles[i]), dv = Math.sin(angles[i]);
            double length = 1.3 - i * 0.18;
            double[] previous = {0.05, 0.08};
            for (int k = 1; k <= 7; k++) {
                double t = k / 7.0, jag = (random.nextDouble() - 0.5) * 0.28;
                double[] next = {0.05 + du * length * t - dv * jag, 0.08 + dv * length * t + du * jag};
                stroke(c, previous, next, 0.09 * (1 - t) + 0.03, 0.09 * (1 - t) + 0.02, 0, 0x6E3A7BFF);
                stroke(c, previous, next, 0.028, 0.02, 0.006, 0xFFEAF6FF);
                if (k % 2 == 0 && k < 7) {
                    double[] branch = {next[0] + du * 0.14 + dv * 0.16, next[1] + dv * 0.14 - du * 0.16};
                    stroke(c, next, branch, 0.02, 0.003, 0.004, 0xFF7FD0FF);
                }
                previous = next;
            }
        }
    }

    /** Лунные: три полумесяца один в другом и звёздочки. */
    private static void moons(Canvas c, double time) {
        for (int n = 0; n < 3; n++) {
            double r = 1.15 - n * 0.3;
            double[] previousOut = null, previousIn = null;
            for (int i = 0; i <= 20; i++) {
                double t = i / 20.0;
                double a = -1.0 + 2.1 * t;
                double w = (0.2 - n * 0.045) * Math.sin(Math.PI * t);
                double[] out = {0.04 + r * Math.cos(a), 0.05 + r * 0.8 * Math.sin(a)};
                double[] in = {0.04 + (r - w) * Math.cos(a), 0.05 + (r - w) * 0.8 * Math.sin(a)};
                if (previousOut != null) {
                    quad(c, previousOut, out, in, previousIn, 0.001 * n,
                        0xFF000000 | mix(0x8FA8FF, 0xFFF4C4, t));
                }
                previousOut = out;
                previousIn = in;
            }
        }
        for (int i = 0; i < 5; i++) {
            double a = -0.8 + i * 0.42, r = 1.32;
            double u = 0.04 + r * Math.cos(a), v = 0.05 + r * 0.8 * Math.sin(a);
            double k = 0.03 + 0.025 * Math.abs(Math.sin(time * 3 + i * 2));
            quad(c, new double[] {u - k, v}, new double[] {u, v + k * 1.8}, new double[] {u + k, v},
                new double[] {u, v - k * 1.8}, 0.005, 0xFFFFFFFF);
        }
    }

    private static double[] toward(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
    }

    private static void quad(Canvas c, double[] a, double[] b, double[] d, double[] e, double depth, int argb) {
        c.quad(new double[] {a[0], a[1], depth}, new double[] {b[0], b[1], depth},
            new double[] {d[0], d[1], depth}, new double[] {e[0], e[1], depth}, argb);
    }

    private static void tri(Canvas c, double[] a, double[] b, double[] d, double depth, int argb) {
        quad(c, a, b, d, d, depth, argb);
    }

    /** Толстая сужающаяся полоса между двумя точками. */
    private static void stroke(Canvas c, double[] a, double[] b, double wa, double wb, double depth, int argb) {
        double du = b[0] - a[0], dv = b[1] - a[1];
        double length = Math.max(1e-6, Math.hypot(du, dv));
        double nu = -dv / length / 2, nv = du / length / 2;
        quad(c, new double[] {a[0] + nu * wa, a[1] + nv * wa}, new double[] {b[0] + nu * wb, b[1] + nv * wb},
            new double[] {b[0] - nu * wb, b[1] - nv * wb}, new double[] {a[0] - nu * wa, a[1] - nv * wa}, depth, argb);
    }

    /** Одно крыло: кость идёт от спины к изгибу и дальше к кончику. */
    private static void wing(Canvas canvas, int[] p, double time, double scale, double lift, double turn) {
        // Маховые перья на внешней части: веер от «вниз» до «в сторону».
        for (int i = 11; i >= 0; i--) {
            double t = i / 11.0;
            double angle = -1.5 + 1.75 * t * t + 0.025 * Math.sin(time * 3 + i * 0.6);
            feather(canvas, p, bone(0.5 + 0.5 * t), angle, 0.72 + 0.42 * Math.sin(Math.PI * t * 0.8), 0.062,
                0.000 + i * 0.0006, scale, lift, turn);
        }
        // Второй ряд ближе к спине.
        for (int i = 9; i >= 0; i--) {
            double t = i / 9.0;
            double angle = -1.62 + 0.2 * t + 0.02 * Math.sin(time * 3 + i);
            feather(canvas, p, bone(0.06 + 0.46 * t), angle, 0.42 + 0.3 * t, 0.062, 0.012 + i * 0.0006,
                scale, lift, turn);
        }
        // Два ряда коротких кроющих перьев поверх.
        for (int row = 0; row < 2; row++) {
            for (int i = 14; i >= 0; i--) {
                double t = i / 14.0;
                double angle = -1.6 + 1.15 * t * t;
                feather(canvas, p, bone(0.03 + 0.93 * t), angle, (row == 0 ? 0.36 : 0.2) + 0.06 * Math.sin(Math.PI * t),
                    0.05, 0.028 + row * 0.014 + i * 0.0004, scale, lift, turn);
            }
        }
    }

    private static double[] bone(double t) {
        double u = 0.07 + 1.08 * t;
        double v = 0.05 + 1.35 * t - 0.95 * t * t;
        return new double[] {u, v};
    }

    private static void feather(Canvas canvas, int[] p, double[] from, double angle, double length, double half,
            double depth, double scale, double lift, double turn) {
        // Поворот и размер всего крыла (для шести крыльев).
        double cos = Math.cos(turn), sin = Math.sin(turn);
        double u0 = (from[0] * cos - from[1] * sin) * scale + 0.04;
        double v0 = (from[0] * sin + from[1] * cos) * scale + lift;
        double a = angle + turn;
        double du = Math.cos(a), dv = Math.sin(a);
        length *= scale;
        half *= scale;

        double[][] left = new double[7][];
        double[][] mid = new double[7][];
        double[][] right = new double[7][];
        for (int i = 0; i <= 6; i++) {
            double s = i / 6.0;
            // Узкое основание, широкая середина, скруглённый кончик.
            double[] shape = {0.45, 0.8, 0.98, 1.0, 0.82, 0.5, 0.06};
            double w = half * shape[i];
            double bend = 0.05 * length * s * s;
            double u = u0 + du * length * s - dv * bend;
            double v = v0 + dv * length * s + du * bend;
            left[i] = new double[] {Math.max(0.02, u - dv * w), v + du * w, depth};
            mid[i] = new double[] {Math.max(0.02, u), v, depth + 0.002};
            right[i] = new double[] {Math.max(0.02, u + dv * w), v - du * w, depth};
        }
        for (int i = 0; i < 6; i++) {
            int colour = mix(p[0], p[1], Math.pow((i + 0.5) / 6.0, 1.6));
            if (i >= 4) {
                colour = mix(colour, p[2], i == 4 ? 0.35 : 0.8);
            }
            // Половины пера разной яркости и светлая кромка на кончике.
            canvas.quad(left[i], left[i + 1], mid[i + 1], mid[i], 0xFF000000 | colour);
            canvas.quad(mid[i], mid[i + 1], right[i + 1], right[i], 0xFF000000 | mix(colour, 0x000000, 0.24));
        }
    }

    static int mix(int from, int to, double t) {
        int result = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int x = (from >> shift) & 255, y = (to >> shift) & 255;
            result |= (int) (x + (y - x) * t) << shift;
        }
        return result;
    }
}
