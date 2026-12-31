package me.armorhud;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.BlockPos;

/** Счётчики предметов, время сессии и место последней смерти. */
public class Tracker {
    private static final long START = System.currentTimeMillis();

    private static BlockPos deathPos;
    private static String deathWorld;
    private static boolean wasDead;
    public static final int MAX_MARKS = 8;
    private static final List<Mark> MARKS = new ArrayList<>();

    /** Метка игрока: где стоит, в каком измерении и как называется. */
    public static final class Mark {
        public final BlockPos pos;
        public final String world;
        public String name;

        Mark(BlockPos pos, String world, String name) {
            this.pos = pos;
            this.world = world;
            this.name = name;
        }
    }
    private static String place; // мир или сервер, чьи точки сейчас в памяти

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            // Вышли из мира: точки остаются в файле, из памяти убираем.
            if (client.world == null) {
                place = null;
                deathPos = null;
                MARKS.clear();
                wasDead = false;
            }
            return;
        }
        if (place == null) {
            load(client);
        }
        boolean dead = client.player.isDead();
        if (dead && !wasDead) {
            deathPos = client.player.getBlockPos();
            deathWorld = dimension(client);
            save();
        }
        wasDead = dead;
    }

    /** Ставит новую метку; в приседе убирает ближайшую в этом измерении. */
    public static String mark(MinecraftClient client) {
        if (place == null) {
            load(client);
        }
        BlockPos here = client.player.getBlockPos();
        if (client.player.isSneaking()) {
            Mark nearest = null;
            for (Mark mark : MARKS) {
                if (mark.world.equals(dimension(client)) && (nearest == null
                        || mark.pos.getSquaredDistance(here) < nearest.pos.getSquaredDistance(here))) {
                    nearest = mark;
                }
            }
            if (nearest == null) {
                return "Здесь нет меток";
            }
            MARKS.remove(nearest);
            save();
            return "Убрана: " + nearest.name;
        }
        if (MARKS.size() >= MAX_MARKS) {
            return "Меток уже " + MAX_MARKS + ", удалите лишнюю";
        }
        int number = 1;
        while (taken("Метка " + number)) {
            number++;
        }
        MARKS.add(new Mark(here, dimension(client), "Метка " + number));
        save();
        return "Поставлена: Метка " + number;
    }

    private static boolean taken(String name) {
        return MARKS.stream().anyMatch(mark -> mark.name.equals(name));
    }

    public static List<Mark> marks() {
        return MARKS;
    }

    public static void remove(Mark mark) {
        MARKS.remove(mark);
        save();
    }

    /** Точка смерти в этом измерении или null. */
    static BlockPos death(MinecraftClient client) {
        return deathPos != null && dimension(client).equals(deathWorld) ? deathPos : null;
    }

    static String dimensionOf(MinecraftClient client) {
        return dimension(client);
    }

    private static Object dimensionKey;
    private static String dimensionName;

    private static String dimension(MinecraftClient client) {
        Object key = client.world.getRegistryKey();
        if (key != dimensionKey) {
            dimensionKey = key;
            dimensionName = client.world.getRegistryKey().getValue().toString();
        }
        return dimensionName;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("armorhud-points.properties");
    }

    private static Properties read() {
        Properties p = new Properties();
        if (Files.exists(file())) {
            try (Reader reader = Files.newBufferedReader(file())) {
                p.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                e.printStackTrace();
            }
        }
        return p;
    }

    private static void load(MinecraftClient client) {
        if (client.getServer() != null) {
            place = "world:" + client.getServer().getSaveProperties().getLevelName();
        } else if (client.getCurrentServerEntry() != null) {
            place = "server:" + client.getCurrentServerEntry().address;
        } else {
            place = "other";
        }
        Properties p = read();
        String[] death = p.getProperty(place + "|death", "").split(" ");
        deathPos = parse(death);
        deathWorld = deathPos == null ? null : death[3];
        MARKS.clear();
        // Единственная метка из прошлой версии переносится в список.
        String old = p.getProperty(place + "|mark");
        if (old != null) {
            addSaved(old + " Метка 1");
        }
        for (int i = 0; i < MAX_MARKS; i++) {
            addSaved(p.getProperty(place + "|marks." + i, ""));
        }
    }

    private static void addSaved(String line) {
        String[] part = line.split(" ", 5);
        if (part.length == 5 && MARKS.size() < MAX_MARKS) {
            BlockPos pos = parse(new String[] {part[0], part[1], part[2], part[3]});
            if (pos != null) {
                MARKS.add(new Mark(pos, part[3], part[4]));
            }
        }
    }

    private static BlockPos parse(String[] part) {
        if (part.length != 4) {
            return null;
        }
        try {
            return new BlockPos(Integer.parseInt(part[0]), Integer.parseInt(part[1]), Integer.parseInt(part[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static void save() {
        if (place == null) {
            return; // уже вышли из мира: пустой список не должен затереть файл
        }
        Properties p = read();
        put(p, place + "|death", deathPos, deathWorld);
        p.remove(place + "|mark");
        for (int i = 0; i < MAX_MARKS; i++) {
            if (i < MARKS.size()) {
                Mark mark = MARKS.get(i);
                put(p, place + "|marks." + i, mark.pos, mark.world + " " + mark.name);
            } else {
                p.remove(place + "|marks." + i);
            }
        }
        try (Writer writer = Files.newBufferedWriter(file())) {
            p.store(writer, "Armor HUD points");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void put(Properties p, String key, BlockPos pos, String world) {
        if (pos == null) {
            p.remove(key);
        } else {
            p.setProperty(key, pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + world);
        }
    }

    private static String describe(MinecraftClient client, String name, BlockPos pos, String world) {
        String text = name + ": " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
        if (dimension(client).equals(world)) {
            int distance = (int) Math.sqrt(pos.getSquaredDistance(client.player.getBlockPos()));
            return text + " (" + distance + " м)";
        }
        return text + (world.equals("minecraft:the_nether") ? " (Ад)"
            : world.equals("minecraft:the_end") ? " (Энд)" : " (обычный мир)");
    }

    private static final Memo SUPPLIES = new Memo(), PLAYED = new Memo();

    public static void addLines(MinecraftClient client, List<String> lines) {
        if (Features.counters) {
            int arrows = 0;
            int totems = 0;
            int food = 0;
            for (int i = 0; i < client.player.getInventory().size(); i++) {
                ItemStack stack = client.player.getInventory().getStack(i);
                if (stack.isIn(ItemTags.ARROWS)) {
                    arrows += stack.getCount();
                }
                if (stack.isOf(Items.TOTEM_OF_UNDYING)) {
                    totems += stack.getCount();
                }
                if (stack.contains(DataComponentTypes.FOOD)) {
                    food += stack.getCount();
                }
            }
            if (SUPPLIES.stale((long) arrows << 32 | totems, food)) {
                SUPPLIES.text = "Стрелы " + arrows + " | Тотемы " + totems + " | Еда " + food;
            }
            lines.add(SUPPLIES.text);
        }
        if (Features.session) {
            long seconds = (System.currentTimeMillis() - START) / 1000;
            if (PLAYED.stale(seconds)) {
                PLAYED.text = "В игре: " + seconds / 3600 + ":" + InfoPanel.two(seconds / 60 % 60) + ":" + InfoPanel.two(seconds % 60);
            }
            lines.add(PLAYED.text);
        }
        if (Features.death && deathPos != null) {
            lines.add(describe(client, "Смерть", deathPos, deathWorld));
        }
        for (Mark mark : MARKS) {
            lines.add(describe(client, mark.name, mark.pos, mark.world));
        }
    }
}
