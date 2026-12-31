package me.armorhud;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;

/**
 * Буст FPS: три уровня и «умный» режим, который сам меняет дальность прорисовки.
 * Прежние настройки игры лежат в файле, пока буст включён.
 */
public class Boost {
    public static final String[] NAMES = {"ВЫКЛ", "Средний", "Сильный", "Максимум"};
    private static final int MIN_VIEW = 5;

    public static boolean smart = false;
    public static int target = 60;
    public static int ceiling = 0; // дальность игрока, выше неё «умный» режим не поднимает

    private static int level = -1;
    private static int lastSet = -1;
    private static int lowTicks;
    private static int highTicks;

    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("armorhud-boost.properties");
    }

    /** Текущий уровень. Файл читается один раз, дальше значение в памяти. */
    public static int level() {
        if (level < 0) {
            level = 0;
            Properties saved = read();
            if (saved != null) {
                try {
                    level = Math.max(1, Math.min(3, Integer.parseInt(saved.getProperty("level", "2"))));
                } catch (NumberFormatException e) {
                    level = 2;
                }
            }
        }
        return level;
    }

    /** ЛКМ — следующий уровень, ПКМ — предыдущий. */
    public static void cycle(MinecraftClient client, int direction) {
        set(client.options, Math.floorMod(level() + direction, NAMES.length));
    }

    static void set(GameOptions options, int next) {
        stopSmart(options);
        Properties old = read();
        if (old == null) {
            if (next == 0) {
                level = 0;
                return;
            }
            old = snapshot(options);
            // Буст только что включили: запоминаем ускорители и включаем их.
            old.setProperty("fx.glint", String.valueOf(RenderBoost.noGlint));
            old.setProperty("fx.particles", String.valueOf(RenderBoost.noParticles));
            old.setProperty("fx.fire", String.valueOf(RenderBoost.simpleFire));
            RenderBoost.noGlint = RenderBoost.noParticles = RenderBoost.simpleFire = true;
        }
        // Каждый уровень считается от настроек игрока, а не от прошлого уровня.
        restore(options, old);
        if (next == 0) {
            // Возвращаем ускорители в прежнее состояние (в старом файле буста этих ключей нет).
            if (old.containsKey("fx.glint")) {
                RenderBoost.noGlint = Boolean.parseBoolean(old.getProperty("fx.glint"));
                RenderBoost.noParticles = Boolean.parseBoolean(old.getProperty("fx.particles"));
                RenderBoost.simpleFire = Boolean.parseBoolean(old.getProperty("fx.fire"));
            }
            try {
                Files.deleteIfExists(file());
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            old.setProperty("level", String.valueOf(next));
            // Сначала сохраняем прежние значения: если не вышло, ничего не снижаем.
            try (Writer writer = Files.newBufferedWriter(file())) {
                old.store(writer, "Armor HUD boost");
            } catch (IOException e) {
                e.printStackTrace();
                return;
            }
            apply(options, next);
        }
        level = next;
        options.write();
    }

    private static Properties read() {
        if (!Files.exists(file())) {
            return null;
        }
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(file())) {
            p.load(reader);
            return p;
        } catch (IOException | IllegalArgumentException e) {
            e.printStackTrace();
            return null;
        }
    }

    private static Properties snapshot(GameOptions options) {
        Properties p = new Properties();
        p.setProperty("view", String.valueOf(options.getViewDistance().getValue()));
        p.setProperty("simulation", String.valueOf(options.getSimulationDistance().getValue()));
        p.setProperty("shadows",
            String.valueOf(EntityBoost.restoreShadows || options.getEntityShadows().getValue()));
        p.setProperty("clouds", options.getCloudRenderMode().getValue().name());
        p.setProperty("particles", options.getParticles().getValue().name());
        p.setProperty("blend", String.valueOf(options.getBiomeBlendRadius().getValue()));
        p.setProperty("entities", String.valueOf(options.getEntityDistanceScaling().getValue()));
        p.setProperty("smoothLight", String.valueOf(Perf.restoreAo || options.getAo().getValue()));
        p.setProperty("vsync", String.valueOf(options.getEnableVsync().getValue()));
        return p;
    }

    private static void apply(GameOptions o, int next) {
        int view = next == 1 ? 12 : next == 2 ? 8 : MIN_VIEW;
        o.getViewDistance().setValue(Math.min(o.getViewDistance().getValue(), view));
        int simulation = next == 1 ? 8 : next == 2 ? 6 : 5;
        o.getSimulationDistance().setValue(Math.min(o.getSimulationDistance().getValue(), simulation));
        choose(o.getCloudRenderMode(), "OFF");
        String particles = o.getParticles().getValue().name();
        if (next == 3) {
            choose(o.getParticles(), "MINIMAL");
        } else if (particles.equals("ALL")) {
            choose(o.getParticles(), "DECREASED");
        }
        o.getBiomeBlendRadius().setValue(Math.min(o.getBiomeBlendRadius().getValue(), next == 1 ? 2 : 0));
        if (next >= 2) {
            o.getEntityShadows().setValue(false);
            o.getEntityDistanceScaling().setValue(
                Math.min(o.getEntityDistanceScaling().getValue(), next == 2 ? 0.75 : 0.5));
            o.getEnableVsync().setValue(false);
        }
        if (next == 3) {
            o.getAo().setValue(false);
        }
    }

    /** Ставит пункт списка по имени, не завися от того, в каком пакете лежит сам список. */
    private static <E extends Enum<E>> void choose(SimpleOption<E> option, String name) {
        option.setValue(Enum.valueOf(option.getValue().getDeclaringClass(), name));
    }

    private static void restore(GameOptions o, Properties p) {
        try {
            o.getViewDistance().setValue(Integer.parseInt(p.getProperty("view")));
            o.getSimulationDistance().setValue(Integer.parseInt(p.getProperty("simulation")));
            o.getEntityShadows().setValue(Boolean.parseBoolean(p.getProperty("shadows")));
            choose(o.getCloudRenderMode(), p.getProperty("clouds"));
            choose(o.getParticles(), p.getProperty("particles"));
            o.getBiomeBlendRadius().setValue(Integer.parseInt(p.getProperty("blend")));
            o.getEntityDistanceScaling().setValue(Double.parseDouble(p.getProperty("entities")));
            o.getAo().setValue(Boolean.parseBoolean(p.getProperty("smoothLight")));
            o.getEnableVsync().setValue(Boolean.parseBoolean(p.getProperty("vsync")));
        } catch (RuntimeException e) {
            e.printStackTrace(); // испорченный файл не должен ронять игру
        }
    }

    public static void toggleSmart(MinecraftClient client) {
        if (smart) {
            stopSmart(client.options);
            smart = false;
        } else {
            smart = true;
            ceiling = client.options.getViewDistance().getValue();
            lastSet = ceiling;
        }
        lowTicks = highTicks = 0;
    }

    /** Возвращает дальность игрока, если «умный» режим её снижал. */
    private static void stopSmart(GameOptions options) {
        if (smart && ceiling >= MIN_VIEW) {
            options.getViewDistance().setValue(ceiling);
        }
        lastSet = -1; // следующее значение запомним заново
        if (smart) {
            ceiling = 0; // потолок возьмём из того, что будет установлено дальше
        }
    }

    /** Раз в тик. Считаем только во время игры: в меню и свёрнутом окне FPS другой. */
    public static void tick(MinecraftClient client) {
        if (!smart || client.world == null || client.currentScreen != null || !client.isWindowFocused()) {
            lowTicks = highTicks = 0;
            return;
        }
        step(client.options, client.getCurrentFps());
    }

    static void step(GameOptions options, int fps) {
        int view = options.getViewDistance().getValue();
        // Игрок сам поменял дальность: это новый потолок.
        if (ceiling < MIN_VIEW || lastSet >= 0 && view != lastSet) {
            ceiling = view;
        }
        lastSet = view;
        // Цель не может быть выше ограничения FPS в настройках игры.
        int goal = Math.min(target, options.getMaxFps().getValue());
        lowTicks = fps < goal - 8 ? lowTicks + 1 : 0;
        highTicks = fps >= goal - 2 ? highTicks + 1 : 0;

        // Снижаем быстро (3 с), поднимаем осторожно (15 с), чтобы дальность не прыгала.
        if (lowTicks >= 60 && view > MIN_VIEW) {
            lastSet = view - 1;
            options.getViewDistance().setValue(lastSet);
            lowTicks = 0;
        } else if (highTicks >= 300 && view < ceiling) {
            lastSet = view + 1;
            options.getViewDistance().setValue(lastSet);
            highTicks = 0;
        }
    }
}
