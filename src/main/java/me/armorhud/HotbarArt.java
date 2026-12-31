package me.armorhud;

/** Рисунки хотбара 182x22. Только фигуры, без кода игры. */
public class HotbarArt {
    public interface Canvas {
        void fill(int x1, int y1, int x2, int y2, int argb);
    }

    public static final String[] NAMES = {"Ванильный", "Паутина", "Стекло", "Неон", "Пиксели", "Галактика",
        "Пламя", "Лёд", "Сакура", "Руны", "Кристаллы", "Волны", "Минимал"};
    private static final int[] OWN = {0, 0xE8ECF5, 0xFFFFFF, 0x00E5FF, 0x8BD450, 0xA77BFF,
        0xFF7A1A, 0x8FE3FF, 0xFF9CC7, 0x52F5C8, 0xC65CFF, 0x3DA8FF, 0xFFFFFF};

    public static int ownColor(int style) {
        return OWN[style];
    }

    private static int a(int alpha, int rgb) {
        return alpha << 24 | (rgb & 0xFFFFFF);
    }

    private static int mix(int from, int to, double t) {
        int result = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int x = (from >> shift) & 255, y = (to >> shift) & 255;
            result |= (int) (x + (y - x) * t) << shift;
        }
        return result;
    }

    /** Прямоугольник со срезанными углами. */
    private static void box(Canvas c, int x, int y, int w, int h, int cut, int argb) {
        for (int row = 0; row < h; row++) {
            int edge = Math.min(row, h - 1 - row);
            int inset = Math.max(0, cut - edge);
            if (inset == 0) {
                // Прямую середину рисуем одним прямоугольником вместо строки на каждый пиксель.
                int end = h - Math.max(0, cut);
                c.fill(x, y + row, x + w, y + end, argb);
                row = end - 1;
                continue;
            }
            c.fill(x + inset, y + row, x + w - inset, y + row + 1, argb);
        }
    }

    private static void frame(Canvas c, int x, int y, int w, int h, int argb) {
        c.fill(x, y, x + w, y + 1, argb);
        c.fill(x, y + h - 1, x + w, y + h, argb);
        c.fill(x, y + 1, x + 1, y + h - 1, argb);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
    }

    private static void line(Canvas c, double x1, double y1, double x2, double y2, int argb) {
        int steps = (int) Math.max(1, Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)));
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(x1 + (x2 - x1) * i / steps), y = (int) Math.round(y1 + (y2 - y1) * i / steps);
            c.fill(x, y, x + 1, y + 1, argb);
        }
    }

    /** Паутинка из угла: лучи и провисающие нити. dx, dy задают направление. */
    private static void web(Canvas c, int x, int y, int dx, int dy, int size, int rgb) {
        double[] angles = {0, 0.4, 0.79, 1.17, 1.57};
        for (double a : angles) {
            line(c, x, y, x + dx * Math.cos(a) * size, y + dy * Math.sin(a) * size, a(150, rgb));
        }
        for (double r = size * 0.35; r <= size; r += size * 0.3) {
            for (int i = 0; i < angles.length - 1; i++) {
                double mid = (angles[i] + angles[i + 1]) / 2;
                double x0 = x + dx * Math.cos(angles[i]) * r, y0 = y + dy * Math.sin(angles[i]) * r;
                double xm = x + dx * Math.cos(mid) * r * 0.86, ym = y + dy * Math.sin(mid) * r * 0.86;
                double x1 = x + dx * Math.cos(angles[i + 1]) * r, y1 = y + dy * Math.sin(angles[i + 1]) * r;
                line(c, x0, y0, xm, ym, a(120, rgb));
                line(c, xm, ym, x1, y1, a(120, rgb));
            }
        }
    }

    private static void diamond(Canvas c, int cx, int cy, int rx, int ry, int argb) {
        for (int row = -ry; row <= ry; row++) {
            int half = rx - Math.abs(row) * rx / Math.max(1, ry);
            c.fill(cx - half, cy + row, cx + half + 1, cy + row + 1, argb);
        }
    }

    /** Фон всей панели. time в секундах. */
    public static void back(Canvas c, int style, int x, int y, int rgb, double time) {
        switch (style) {
            case 1 -> {
                box(c, x, y, 182, 22, 3, 0xD80C0C12);
                for (int i = 1; i < 9; i++) {
                    c.fill(x + 1 + i * 20, y + 4, x + 2 + i * 20, y + 18, a(45, rgb));
                }
                web(c, x + 1, y + 1, 1, 1, 19, rgb);
                web(c, x + 180, y + 1, -1, 1, 19, rgb);
                web(c, x + 91, y + 20, 1, -1, 13, rgb);
                web(c, x + 91, y + 20, -1, -1, 13, rgb);
                // Паучок спускается на нити.
                int drop = 3 + (int) Math.round(3 * (1 + Math.sin(time * 1.3)));
                c.fill(x + 61, y, x + 62, y + drop, a(150, rgb));
                c.fill(x + 60, y + drop, x + 63, y + drop + 3, 0xFF050508);
                c.fill(x + 60, y + drop + 1, x + 61, y + drop + 2, 0xFFFF3040);
                c.fill(x + 62, y + drop + 1, x + 63, y + drop + 2, 0xFFFF3040);
            }
            case 2 -> {
                box(c, x, y, 182, 22, 6, 0x50FFFFFF);
                box(c, x + 1, y + 1, 180, 20, 5, a(120, mix(0x20242E, rgb, 0.12)));
                c.fill(x + 7, y + 2, x + 175, y + 3, a(110, rgb));
                // Отдельное стёклышко под каждую ячейку.
                for (int i = 0; i < 9; i++) {
                    int cell = x + 2 + i * 20;
                    box(c, cell, y + 3, 18, 16, 3, 0x26FFFFFF);
                    c.fill(cell + 3, y + 3, cell + 15, y + 4, 0x50FFFFFF);
                    c.fill(cell + 3, y + 18, cell + 15, y + 19, a(90, rgb));
                }
                int shine = (int) ((time * 45) % 260) - 40;
                for (int row = 0; row < 18; row++) {
                    int sx = shine + 9 - row / 2;
                    if (sx > 4 && sx < 172) {
                        c.fill(x + sx, y + 2 + row, x + sx + 7, y + 3 + row, 0x22FFFFFF);
                    }
                }
            }
            case 3 -> {
                box(c, x, y, 182, 22, 3, 0xE006060C);
                double pulse = 0.7 + 0.3 * Math.sin(time * 3);
                frame(c, x + 2, y, 178, 22, a((int) (230 * pulse), rgb));
                frame(c, x + 1, y - 1, 180, 24, a((int) (80 * pulse), rgb));
                frame(c, x, y - 2, 182, 26, a((int) (35 * pulse), rgb));
                for (int i = 1; i < 9; i++) {
                    c.fill(x + 1 + i * 20, y + 3, x + 2 + i * 20, y + 7, a(160, rgb));
                    c.fill(x + 1 + i * 20, y + 15, x + 2 + i * 20, y + 19, a(160, rgb));
                }
            }
            case 4 -> {
                for (int px = 0; px < 182; px += 4) {
                    for (int py = 0; py < 22; py += 4) {
                        int noise = ((px * 7 + py * 13) / 4) % 5;
                        int base = py == 0 ? mix(rgb, 0x000000, 0.1 + noise * 0.06)
                            : py == 4 && noise > 2 ? mix(rgb, 0x000000, 0.35) : mix(0x4A3426, 0x000000, noise * 0.11);
                        c.fill(x + px, y + py, x + Math.min(182, px + 4), y + Math.min(22, py + 4), a(235, base));
                    }
                }
                for (int i = 0; i < 9; i++) {
                    c.fill(x + 3 + i * 20, y + 3, x + 19 + i * 20, y + 19, 0x66000000);
                }
            }
            case 5 -> {
                for (int px = 0; px < 182; px++) {
                    double t = 0.5 + 0.5 * Math.sin(px / 34.0 + time * 0.6);
                    c.fill(x + px, y, x + px + 1, y + 22, a(225, mix(0x0A0620, mix(rgb, 0x000030, 0.45), t)));
                }
                for (int i = 0; i < 46; i++) {
                    int sx = (i * 67 + 11) % 180 + 1, sy = (i * 29 + 5) % 20 + 1;
                    double blink = 0.5 + 0.5 * Math.sin(time * 2.5 + i);
                    c.fill(x + sx, y + sy, x + sx + 1, y + sy + 1, a((int) (60 + 195 * blink), 0xFFFFFF));
                }
                frame(c, x, y, 182, 22, a(120, rgb));
            }
            case 6 -> {
                box(c, x, y, 182, 22, 3, 0xE0180806);
                for (int px = 1; px < 181; px++) {
                    int h = (int) (8 + 4 * Math.sin(px * 0.21 + time * 6) + 3 * Math.sin(px * 0.57 - time * 9));
                    for (int k = 0; k < h; k++) {
                        double t = k / (double) h;
                        c.fill(x + px, y + 21 - k, x + px + 1, y + 22 - k,
                            a((int) (190 * (1 - t)), mix(0xFFE060, rgb, Math.min(1, t * 1.8))));
                    }
                }
            }
            case 7 -> {
                box(c, x, y, 182, 22, 3, 0xD00E2438);
                c.fill(x + 3, y, x + 179, y + 2, a(235, mix(rgb, 0xFFFFFF, 0.6)));
                for (int i = 0; i < 24; i++) {
                    int px = x + 4 + i * 7 + i * i % 4, h = 3 + (i * 5) % 7;
                    for (int k = 0; k < h; k++) {
                        c.fill(px, y + 2 + k, px + (k < h / 2 ? 2 : 1), y + 3 + k, a(215 - k * 18, rgb));
                    }
                }
                for (int i = 0; i < 16; i++) {
                    int sx = (i * 41 + 7) % 178 + 2, sy = (int) ((i * 13 + time * 5) % 17) + 3;
                    c.fill(x + sx, y + sy, x + sx + 1, y + sy + 1, 0xC0FFFFFF);
                }
            }
            case 8 -> {
                box(c, x, y, 182, 22, 5, 0xD82A1226);
                line(c, x + 2, y + 3, x + 40, y + 1, 0xFF6B3A34);
                line(c, x + 180, y + 4, x + 140, y + 1, 0xFF6B3A34);
                int[][] flowers = {{8, 3}, {24, 2}, {38, 2}, {146, 2}, {162, 3}, {175, 4}};
                for (int[] f : flowers) {
                    c.fill(x + f[0] - 2, y + f[1] - 1, x + f[0] + 3, y + f[1] + 2, a(255, rgb));
                    c.fill(x + f[0] - 1, y + f[1] - 2, x + f[0] + 2, y + f[1] + 3, a(255, rgb));
                    c.fill(x + f[0], y + f[1], x + f[0] + 1, y + f[1] + 1, 0xFFFFE070);
                }
                for (int i = 0; i < 14; i++) {
                    int sx = (int) ((i * 37 + time * 9) % 176) + 2, sy = (int) ((i * 11 + time * 6) % 19) + 1;
                    c.fill(x + sx, y + sy, x + sx + 2, y + sy + 1, a(150, rgb));
                }
            }
            case 9 -> {
                box(c, x, y, 182, 22, 2, 0xE61A1C22);
                frame(c, x + 1, y + 1, 180, 20, 0xFF3A3F4A);
                String[] runes = {"101110101100101", "111010010111010", "100110101100100", "010101111101010",
                    "110101110100100"};
                for (int i = 0; i < 8; i++) {
                    double glow = 0.35 + 0.65 * Math.max(0, Math.sin(time * 2 - i * 0.7));
                    String rune = runes[i % runes.length];
                    for (int p = 0; p < 15; p++) {
                        if (rune.charAt(p) == '1') {
                            int px = x + 20 + i * 20 + p % 3, py = y + 8 + p / 3;
                            c.fill(px, py, px + 1, py + 1, a((int) (255 * glow), rgb));
                        }
                    }
                }
            }
            case 10 -> {
                box(c, x, y, 182, 22, 8, 0xE0140A22);
                for (int i = 0; i < 10; i++) {
                    int cx = x + 1 + i * 20;
                    cx = Math.max(x + 4, Math.min(x + 177, cx));
                    double t = 0.5 + 0.5 * Math.sin(time * 2 + i * 0.9);
                    diamond(c, cx, y + 11, 4, 11, a(135, mix(rgb, 0xFFFFFF, t * 0.45)));
                    diamond(c, cx - 1, y + 9, 1, 5, 0x60FFFFFF);
                }
                c.fill(x + 8, y, x + 174, y + 1, a(200, rgb));
                c.fill(x + 8, y + 21, x + 174, y + 22, a(200, rgb));
            }
            case 11 -> {
                box(c, x, y, 182, 22, 5, 0xD8071626);
                for (int px = 2; px < 180; px++) {
                    for (int w = 0; w < 3; w++) {
                        int top = (int) (10 + w * 3 + 3 * Math.sin(px * 0.09 + time * (2 + w) + w * 2));
                        c.fill(x + px, y + top, x + px + 1, y + 21, a(55, rgb));
                        c.fill(x + px, y + top, x + px + 1, y + top + 1, a(150 - w * 30, mix(rgb, 0xFFFFFF, 0.4)));
                    }
                }
            }
            default -> {
                box(c, x, y, 182, 22, 6, 0x80000000);
                for (int i = 0; i < 9; i++) {
                    c.fill(x + 9 + i * 20, y + 19, x + 13 + i * 20, y + 20, a(70, rgb));
                }
            }
        }
    }

    /** Рамка выбранной ячейки; x — левый край ячейки 22x22. */
    public static void selection(Canvas c, int style, int x, int y, int rgb, double time) {
        switch (style) {
            case 1 -> {
                box(c, x + 1, y + 1, 20, 20, 3, a(45, rgb));
                frame(c, x, y, 22, 22, a(230, rgb));
                web(c, x + 1, y + 1, 1, 1, 9, rgb);
                web(c, x + 20, y + 20, -1, -1, 9, rgb);
            }
            case 4 -> {
                frame(c, x - 1, y - 1, 24, 24, 0xFF101010);
                frame(c, x, y, 22, 22, a(255, mix(rgb, 0xFFFFFF, 0.5)));
                frame(c, x + 1, y + 1, 20, 20, a(255, rgb));
            }
            case 10 -> {
                diamond(c, x + 11, y + 11, 13, 13, a(90, rgb));
                frame(c, x, y, 22, 22, a(255, mix(rgb, 0xFFFFFF, 0.3)));
            }
            case 12 -> {
                box(c, x + 1, y + 1, 20, 20, 5, a(50, rgb));
                c.fill(x + 5, y + 19, x + 17, y + 21, a(255, rgb));
            }
            default -> {
                double pulse = 0.75 + 0.25 * Math.sin(time * 4);
                box(c, x + 1, y + 1, 20, 20, 4, a((int) (75 * pulse), rgb));
                frame(c, x, y, 22, 22, a(245, mix(rgb, 0xFFFFFF, 0.2)));
                frame(c, x - 1, y - 1, 24, 24, a((int) (90 * pulse), rgb));
            }
        }
    }
}
