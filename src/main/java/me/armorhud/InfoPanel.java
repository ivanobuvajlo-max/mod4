package me.armorhud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Строки с информацией под бронёй. */
public class InfoPanel {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private static final List<String> cached = new ArrayList<>();
    private static final Memo XYZ = new Memo(), NETHER = new Memo(), DAY = new Memo(), TIME = new Memo(),
        PING = new Memo(), MEMORY = new Memo();
    private static Object biomeKey;
    private static String biomeText;
    // Разбор строк и ширины: пересчитываются только для изменившихся строк.
    private static final List<String> SPLIT_OF = new ArrayList<>(), LABELS = new ArrayList<>(), VALUES = new ArrayList<>();
    private static int[] labelWidth = new int[24];
    private static int boxWidth = 90;
    private static Object font;
    private static int[] lineWidth = new int[24];
    private static long cachedAt;

    /** Строки обновляются 10 раз в секунду: обходить инвентарь каждый кадр незачем. */
    public static List<String> lines(MinecraftClient client) {
        long now = System.currentTimeMillis();
        if (now - cachedAt >= 100) {
            build(client);
            cachedAt = now;
        }
        return cached;
    }

    private static void build(MinecraftClient client) {
        List<String> lines = cached;
        lines.clear();
        BlockPos pos = client.player.getBlockPos();

        if (Config.coords) {
            if (XYZ.stale(pos.asLong())) {
                XYZ.text = "XYZ " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
            }
            lines.add(XYZ.text);
        }
        if (Config.nether) {
            // Один блок в Аду равен восьми в обычном мире. В Энде строки нет.
            boolean over = client.world.getRegistryKey() == World.OVERWORLD;
            if (over || client.world.getRegistryKey() == World.NETHER) {
                int x = over ? Math.floorDiv(pos.getX(), 8) : pos.getX() * 8;
                int z = over ? Math.floorDiv(pos.getZ(), 8) : pos.getZ() * 8;
                if (NETHER.stale((long) x << 32 | z & 0xFFFFFFFFL, over ? 1 : 0)) {
                    NETHER.text = (over ? "Ад: " : "Обычный мир: ") + x + " " + z;
                }
                lines.add(NETHER.text);
            }
        }
        if (Config.direction) {
            lines.add(switch (client.player.getHorizontalFacing()) {
                case NORTH -> "Взгляд: север (-Z)";
                case SOUTH -> "Взгляд: юг (+Z)";
                case WEST -> "Взгляд: запад (-X)";
                case EAST -> "Взгляд: восток (+X)";
                default -> "Взгляд: ?";
            });
        }
        if (Config.biome) {
            var key = client.world.getBiome(pos).getKey().orElse(null);
            if (key != null) {
                if (key != biomeKey) {
                    biomeKey = key;
                    String id = key.getValue().getNamespace() + "." + key.getValue().getPath();
                    biomeText = "Биом: " + Text.translatable("biome." + id).getString();
                }
                lines.add(biomeText);
            }
        }
        if (Config.gameTime) {
            long time = TimeChanger.real(client.world.getTimeOfDay()); // не подменённое
            long day = time / 24000 + 1;
            // Нулевой тик суток — это 6 утра.
            long hours = (time / 1000 + 6) % 24;
            long minutes = (time % 1000) * 60 / 1000;
            if (DAY.stale(day, hours * 60 + minutes)) {
                DAY.text = "День " + day + ", " + two(hours) + ":" + two(minutes);
            }
            lines.add(DAY.text);
        }
        if (Config.clock) {
            if (TIME.stale(System.currentTimeMillis() / 1000)) {
                TIME.text = "Часы: " + LocalTime.now().format(CLOCK);
            }
            lines.add(TIME.text);
        }
        if (Config.ping && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) {
                if (PING.stale(entry.getLatency())) {
                    PING.text = "Пинг: " + entry.getLatency() + " мс";
                }
                lines.add(PING.text);
            }
        }
        if (Config.memory) {
            Runtime runtime = Runtime.getRuntime();
            long used = (runtime.totalMemory() - runtime.freeMemory()) >> 20;
            if (MEMORY.stale(used, runtime.maxMemory())) {
                MEMORY.text = "Память: " + used + " / " + (runtime.maxMemory() >> 20) + " МБ";
            }
            lines.add(MEMORY.text);
        }
        Tracker.addLines(client, lines);
    }

    /** Делит строки на подпись и значение и меряет их; повторно — только то, что изменилось. */
    private static void measure(List<String> list) {
        var renderer = Fonts.get();
        boolean fontChanged = renderer != font;
        if (labelWidth.length < list.size()) {
            labelWidth = new int[list.size() * 2];
            lineWidth = new int[list.size() * 2];
            font = null;
        }
        fontChanged |= font == null;
        font = renderer;
        boxWidth = 90;
        for (int i = 0; i < list.size(); i++) {
            String line = list.get(i);
            boolean fresh = i >= SPLIT_OF.size();
            if (fresh) {
                SPLIT_OF.add(null);
                LABELS.add(null);
                VALUES.add(null);
            }
            if (fontChanged || SPLIT_OF.get(i) != line) {
                int cut = line.indexOf(": ");
                cut = cut >= 0 ? cut + 2 : line.indexOf(' ') + 1;
                SPLIT_OF.set(i, line);
                LABELS.set(i, line.substring(0, cut));
                VALUES.set(i, line.substring(cut));
                labelWidth[i] = renderer.getWidth(LABELS.get(i));
                lineWidth[i] = renderer.getWidth(line) + 14;
            }
            boxWidth = Math.max(boxWidth, lineWidth[i]);
        }
    }

    /** Одна общая карточка: подписи слева бледнее, значения белые. */
    public static void draw(DrawContext context, MinecraftClient client, int y) {
        List<String> list = lines(client);
        if (list.isEmpty()) {
            return;
        }
        measure(list);
        int width = boxWidth;
        if (Style.background) {
            Ui.panel(context, 4, y - 1, width, list.size() * 11 + 7, 8, Theme.rgb(), 0.05f);
        }
        y += 3;
        for (int i = 0; i < list.size(); i++) {
            Txt.draw(context, Fonts.of(context), LABELS.get(i), 10, y, 0xFFBFD0E6);
            Txt.draw(context, Fonts.of(context), VALUES.get(i), 10 + labelWidth[i], y, Style.text(0xFFFFFFFF));
            y += 11;
        }
    }

    /** Ширина карточки по последней отрисовке. */
    static int width() {
        return boxWidth;
    }

    static String two(long value) {
        return value < 10 ? "0" + value : Long.toString(value);
    }

}
