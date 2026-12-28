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

    private static List<String> cached = List.of();
    private static long cachedAt;

    /** Строки обновляются 10 раз в секунду: обходить инвентарь каждый кадр незачем. */
    public static List<String> lines(MinecraftClient client) {
        long now = System.currentTimeMillis();
        if (now - cachedAt >= 100) {
            cached = build(client);
            cachedAt = now;
        }
        return cached;
    }

    private static List<String> build(MinecraftClient client) {
        List<String> lines = new ArrayList<>();
        BlockPos pos = client.player.getBlockPos();

        if (Config.coords) {
            lines.add("XYZ " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
        }
        if (Config.nether) {
            // Один блок в Аду равен восьми в обычном мире. В Энде строки нет.
            if (client.world.getRegistryKey() == World.OVERWORLD) {
                lines.add("Ад: " + Math.floorDiv(pos.getX(), 8) + " " + Math.floorDiv(pos.getZ(), 8));
            } else if (client.world.getRegistryKey() == World.NETHER) {
                lines.add("Обычный мир: " + pos.getX() * 8 + " " + pos.getZ() * 8);
            }
        }
        if (Config.direction) {
            lines.add("Взгляд: " + switch (client.player.getHorizontalFacing()) {
                case NORTH -> "север (-Z)";
                case SOUTH -> "юг (+Z)";
                case WEST -> "запад (-X)";
                case EAST -> "восток (+X)";
                default -> "?";
            });
        }
        if (Config.biome) {
            client.world.getBiome(pos).getKey().ifPresent(key -> {
                String id = key.getValue().getNamespace() + "." + key.getValue().getPath();
                lines.add("Биом: " + Text.translatable("biome." + id).getString());
            });
        }
        if (Config.gameTime) {
            long time = client.world.getTimeOfDay();
            long day = time / 24000 + 1;
            // Нулевой тик суток — это 6 утра.
            long hours = (time / 1000 + 6) % 24;
            long minutes = (time % 1000) * 60 / 1000;
            lines.add(String.format("День %d, %02d:%02d", day, hours, minutes));
        }
        if (Config.clock) {
            lines.add("Часы: " + LocalTime.now().format(CLOCK));
        }
        if (Config.ping && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) {
                lines.add("Пинг: " + entry.getLatency() + " мс");
            }
        }
        if (Config.memory) {
            Runtime runtime = Runtime.getRuntime();
            long used = (runtime.totalMemory() - runtime.freeMemory()) >> 20;
            lines.add("Память: " + used + " / " + (runtime.maxMemory() >> 20) + " МБ");
        }
        Tracker.addLines(client, lines);
        return lines;
    }

    /** Одна общая карточка: подписи слева бледнее, значения белые. */
    public static void draw(DrawContext context, MinecraftClient client, int y) {
        List<String> list = lines(client);
        if (list.isEmpty()) {
            return;
        }
        int width = 90;
        for (String line : list) {
            width = Math.max(width, client.textRenderer.getWidth(line) + 14);
        }
        if (Style.background) {
            Ui.shadow(context, 4, y - 1, width, list.size() * 11 + 7, 8);
            Ui.panel(context, 4, y - 1, width, list.size() * 11 + 7, 8, Theme.rgb(), 0.05f);
        }
        y += 3;
        for (String line : list) {
            int cut = line.indexOf(": ");
            cut = cut >= 0 ? cut + 2 : line.indexOf(' ') + 1;
            String label = line.substring(0, cut);
            context.drawTextWithShadow(client.textRenderer, label, 10, y, 0xFFBFD0E6);
            context.drawTextWithShadow(client.textRenderer, line.substring(cut),
                10 + client.textRenderer.getWidth(label), y, Style.text(0xFFFFFFFF));
            y += 11;
        }
    }
}
