package me.armorhud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Меню на правый Shift: разделы слева, поиск сверху, карточки с прокруткой.
 * Переключатель — add(...) с onOff(...), ползунок — slider(...).
 */
public class MenuScreen extends Screen {
    private record Slider(int min, int max, int step, IntSupplier get, IntConsumer set, String suffix) {}
    private record Module(String tab, String name, String info, Supplier<String> value, IntConsumer click,
            Slider slider) {}

    private static final String[] TABS = {"Визуалы", "Небо", "HUD", "Инфо", "Прицел", "Меч", "Анимации", "Мир", "Цель", "Утилиты", "Паки"};
    private static final int SIDEBAR = 90;
    private static final int CARD = 22;
    private static final int ROW = CARD + 4;
    private static String tab = TABS[0];
    public static boolean blur = true;

    private final List<Module> modules = new ArrayList<>();
    private TextFieldWidget search;
    private int scroll;
    private Module dragged;
    private final Map<String, String[]> options = new HashMap<>();
    private Module popup;
    private long popupAt;
    private long popupClosing;
    private long openedAt = System.currentTimeMillis();
    private long closingAt;
    private long tabAt = openedAt;
    private long frameAt = System.nanoTime();
    private float frameK;
    private float scrollShown;
    private float tabY = -1;
    private final Map<String, Float> hovers = new HashMap<>();
    private final Map<String, Float> knobs = new HashMap<>();

    public MenuScreen() {
        super(Text.literal("Armor HUD"));
        add("Небо", "Небо", "ЛКМ дальше, ПКМ назад", () -> Sky.NAMES[Sky.preset],
            d -> Sky.changePreset(d));
        slider("Небо", "Яркость неба", 20, 200, 10, () -> Math.round(Sky.brightness * 100),
            v -> Sky.brightness = v / 100f, "%");
        slider("Небо", "Звёзды", 0, 100, 10, () -> Math.round(Sky.stars * 100),
            v -> Sky.stars = v / 100f, "%");
        add("Визуалы", "Частицы удара", "Эффект при атаке", () -> onOff(Config.particles),
            d -> Config.particles = !Config.particles);
        add("Утилиты", "Бег без удержания", "Та же настройка, что в управлении игры",
            () -> onOff(client.options.getSprintToggled().getValue()),
            d -> {
                client.options.getSprintToggled().setValue(!client.options.getSprintToggled().getValue());
                client.options.write();
            });
        add("Визуалы", "Вид частиц", "ЛКМ дальше, ПКМ назад", () -> HitSparks.STYLES[HitSparks.style],
            d -> HitSparks.style = Math.floorMod(HitSparks.style + d, HitSparks.STYLES.length));
        add("Визуалы", "Свечение рук и меча", "От первого лица", () -> onOff(HandGlow.enabled),
            d -> HandGlow.enabled = !HandGlow.enabled);
        add("Визуалы", "След меча", "Дуга при взмахе", () -> onOff(SwordTrail.enabled),
            d -> SwordTrail.enabled = !SwordTrail.enabled);
        add("Визуалы", "Стиль следа", "ЛКМ дальше, ПКМ назад", () -> SwordTrail.STYLE_NAMES[SwordTrail.style],
            d -> SwordTrail.style = Math.floorMod(SwordTrail.style + d, SwordTrail.STYLE_NAMES.length));
        add("Визуалы", "Цвет частиц", "Цвет эффекта", () -> HitParticles.COLOR_NAMES[Config.particleColor],
            d -> Config.particleColor = Math.floorMod(Config.particleColor + d, HitParticles.COLOR_NAMES.length));
        add("Визуалы", "Bloom", "Свечение ярких мест", () -> onOff(Bloom.enabled),
            d -> Bloom.enabled = !Bloom.enabled);
        slider("Визуалы", "Радиус Bloom", 1, 5, 1, () -> Bloom.radius, v -> Bloom.radius = v, "");
        slider("Визуалы", "Сила Bloom", 1, 5, 1, () -> Bloom.intensity, v -> Bloom.intensity = v, "");
        slider("Визуалы", "Порог Bloom", 1, 5, 1, () -> Bloom.threshold, v -> Bloom.threshold = v, "");
        add("Визуалы", "Туман", "Цвет атмосферного тумана", () -> Fog.NAMES[Fog.preset],
            d -> Fog.preset = Math.floorMod(Fog.preset + d, Fog.NAMES.length));
        slider("Визуалы", "Начало тумана", 0, 128, 4, () -> Fog.start, v -> Fog.start = v, "");
        slider("Визуалы", "Конец тумана", 16, 256, 8, () -> Fog.end, v -> Fog.end = v, "");
        slider("Визуалы", "Плотность тумана", 1, 10, 1, () -> Fog.level, v -> Fog.level = v, "");
        slider("Визуалы", "Оттенок тумана", 0, 360, 5, () -> Fog.hue, v -> Fog.hue = v, "");
        slider("Визуалы", "Насыщенность тумана", 0, 100, 5, () -> Fog.saturation, v -> Fog.saturation = v, "%");
        slider("Визуалы", "Яркость тумана", 0, 100, 5, () -> Fog.value, v -> Fog.value = v, "%");
        add("Меч", "Настройка меча", "Вкл или выкл", () -> onOff(Sword.enabled),
            d -> Sword.enabled = !Sword.enabled);
        slider("Меч", "Влево-вправо", -20, 20, 1, () -> Sword.x,
            v -> Sword.x = v, "");
        slider("Меч", "Вверх-вниз", -20, 20, 1, () -> Sword.y,
            v -> Sword.y = v, "");
        slider("Меч", "Ближе-дальше", -20, 20, 1, () -> Sword.z,
            v -> Sword.z = v, "");
        slider("Меч", "Размер", 50, 200, 5, () -> Sword.size,
            v -> Sword.size = v, "%");
        slider("Меч", "Наклон вперёд-назад", -180, 180, 5, () -> Sword.rotX,
            v -> Sword.rotX = v, "°");
        slider("Меч", "Поворот влево-вправо", -180, 180, 5, () -> Sword.rotY,
            v -> Sword.rotY = v, "°");
        slider("Меч", "Наклон под углом", -180, 180, 5, () -> Sword.rotZ,
            v -> Sword.rotZ = v, "°");
        // Один список для меча: сначала модели по материалу, потом PvP-мечи.
        add("Меч", "Модель: Меч", "ЛКМ дальше, ПКМ назад", MenuScreen::swordName, MenuScreen::nextSword);
        for (int i = 1; i < Models.KINDS.length; i++) {
            int kind = i;
            add("Меч", "Модель: " + Models.KINDS[kind], "ЛКМ дальше, ПКМ назад",
                () -> Models.NAMES[kind][Models.chosen[kind]],
                d -> Models.chosen[kind] = Math.floorMod(Models.chosen[kind] + d, Models.NAMES[kind].length));
        }
        add("Меч", "Расцветка оружия", "Для PvP-мечей не нужна", () -> Models.SKIN_NAMES[Models.skin],
            d -> Models.skin = Math.floorMod(Models.skin + d, Models.SKIN_NAMES.length));
        add("Меч", "Поза", "Готовые положения", () -> Sword.poseName(), d -> Sword.pose(d));
        for (int i = 0; i < ToolAnim.KINDS.length; i++) {
            int kind = i;
            add("Анимации", ToolAnim.KINDS[kind] + ": удар", "ЛКМ дальше, ПКМ назад",
                () -> ToolAnim.SWING_NAMES[ToolAnim.swing[kind]],
                d -> ToolAnim.swing[kind] = Math.floorMod(ToolAnim.swing[kind] + d, ToolAnim.SWING_NAMES.length));
        }
        slider("Анимации", "Размах удара", 30, 200, 10, () -> ToolAnim.strength,
            v -> ToolAnim.strength = v, "%");
        slider("Анимации", "Скорость удара", 100, 250, 10, () -> ToolAnim.speed, v -> ToolAnim.speed = v, "%");
        slider("Анимации", "Мягкость удара", 50, 200, 10, () -> ToolAnim.curve, v -> ToolAnim.curve = v, "%");
        slider("Анимации", "Выпад вперёд", 0, 250, 10, () -> ToolAnim.lunge, v -> ToolAnim.lunge = v, "%");
        slider("Анимации", "Доворот клинка", -45, 45, 5, () -> ToolAnim.twist, v -> ToolAnim.twist = v, "°");
        add("Визуалы", "Full Bright", "Всё видно в темноте", () -> onOff(Fullbright.enabled),
            d -> Fullbright.enabled = !Fullbright.enabled);
        add("Утилиты", "Музыка", "Свои треки и поиск", () -> "ОТКРЫТЬ",
            d -> client.setScreen(new MusicScreen(this)));
        add("Визуалы", "Мягкое свечение", "Сияющие частицы и аура", () -> onOff(Glow.enabled),
            d -> Glow.enabled = !Glow.enabled);
        add("Небо", "Вид неба", "ЛКМ дальше, ПКМ назад", () -> SunsetSky.NAMES[SunsetSky.kind],
            d -> SunsetSky.kind = Math.floorMod(SunsetSky.kind + d, SunsetSky.NAMES.length));
        slider("Визуалы", "Яркость свечения", 40, 200, 10, () -> Glow.power, v -> Glow.power = v, "%");
        add("Визуалы", "След удара", "Светящаяся дуга", () -> onOff(SlashTrail.enabled),
            d -> SlashTrail.enabled = !SlashTrail.enabled);
        add("Меч", "Сброс", "Вернуть как было", () -> "СБРОС",
            d -> Sword.reset());
        add("Визуалы", "Звук удара", "Клик проигрывает", () -> Sounds.NAMES[Sounds.hit], d -> {
            Sounds.hit = Math.floorMod(Sounds.hit + d, Sounds.NAMES.length);
            Sounds.play(Sounds.hit);
        });
        add("Визуалы", "Звук убийства", "Клик проигрывает", () -> Sounds.NAMES[Sounds.kill], d -> {
            Sounds.kill = Math.floorMod(Sounds.kill + d, Sounds.NAMES.length);
            Sounds.play(Sounds.kill);
        });
        slider("Визуалы", "Громкость звуков", 10, 100, 5, () -> Sounds.volume,
            v -> Sounds.volume = v, "%");
        slider("Визуалы", "Тон (10 = обычный)", 5, 20, 1, () -> Sounds.pitch,
            v -> Sounds.pitch = v, "");
        add("HUD", "Здоровье у ников", "Над головой игроков", () -> HudTweaks.HEALTH_NAMES[HudTweaks.health],
            d -> HudTweaks.health = Math.floorMod(HudTweaks.health + d, HudTweaks.HEALTH_NAMES.length));
        add("HUD", "Скорборд", "Показывать", () -> onOff(HudTweaks.scoreboard),
            d -> HudTweaks.scoreboard = !HudTweaks.scoreboard);
        add("HUD", "Боссбар", "Показывать", () -> onOff(HudTweaks.bossbar),
            d -> HudTweaks.bossbar = !HudTweaks.bossbar);
        slider("HUD", "Скорборд: по X", -300, 100, 5, () -> HudTweaks.scoreX,
            v -> HudTweaks.scoreX = v, "");
        slider("HUD", "Скорборд: по Y", -150, 150, 5, () -> HudTweaks.scoreY,
            v -> HudTweaks.scoreY = v, "");
        slider("HUD", "Скорборд: размер", 50, 150, 5, () -> HudTweaks.scoreSize,
            v -> HudTweaks.scoreSize = v, "%");
        slider("HUD", "Боссбар: по Y", 0, 200, 5, () -> HudTweaks.bossY,
            v -> HudTweaks.bossY = v, "");
        slider("HUD", "Боссбар: размер", 50, 150, 5, () -> HudTweaks.bossSize,
            v -> HudTweaks.bossSize = v, "%");
        slider("HUD", "Чат: по X", 0, 300, 5, () -> HudTweaks.chatX,
            v -> HudTweaks.chatX = v, "");
        slider("HUD", "Чат: по Y", -200, 30, 5, () -> HudTweaks.chatY,
            v -> HudTweaks.chatY = v, "");
        slider("HUD", "Чат: прозрачность текста", 10, 100, 5,
            () -> (int) Math.round(net.minecraft.client.MinecraftClient.getInstance().options.getChatOpacity().getValue() * 100),
            v -> {
                var options = net.minecraft.client.MinecraftClient.getInstance().options;
                options.getChatOpacity().setValue(v / 100.0);
                options.write();
            }, "%");
        slider("HUD", "Чат: прозрачность фона", 0, 100, 5,
            () -> (int) Math.round(net.minecraft.client.MinecraftClient.getInstance().options.getTextBackgroundOpacity().getValue() * 100),
            v -> {
                var options = net.minecraft.client.MinecraftClient.getInstance().options;
                options.getTextBackgroundOpacity().setValue(v / 100.0);
                options.write();
            }, "%");
        add("HUD", "Хотбар: рисунок", "ЛКМ дальше, ПКМ назад", () -> HotbarArt.NAMES[Hotbar.style],
            d -> Hotbar.style = Math.floorMod(Hotbar.style + d, HotbarArt.NAMES.length));
        add("HUD", "Хотбар: цвет", "ЛКМ дальше, ПКМ назад", () -> Hotbar.COLOR_NAMES[Hotbar.color],
            d -> Hotbar.color = Math.floorMod(Hotbar.color + d, Hotbar.COLOR_NAMES.length));
        add("HUD", "Окно инвентаря", "Три ряда на экране", () -> onOff(InventoryPanel.enabled),
            d -> InventoryPanel.enabled = !InventoryPanel.enabled);
        slider("HUD", "Инвентарь: по X", 0, 100, 1, () -> InventoryPanel.x, v -> InventoryPanel.x = v, "%");
        slider("HUD", "Инвентарь: по Y", 0, 100, 1, () -> InventoryPanel.y, v -> InventoryPanel.y = v, "%");
        add("HUD", "Клавиши и CPS", "WASD и мышь", () -> onOff(Features.keystrokes),
            d -> Features.keystrokes = !Features.keystrokes);
        add("Инфо", "Счётчики", "Стрелы, тотемы, еда", () -> onOff(Features.counters),
            d -> Features.counters = !Features.counters);
        add("Инфо", "Время сессии", "Сколько играете", () -> onOff(Features.session),
            d -> Features.session = !Features.session);
        add("Инфо", "Точка смерти", "Где погибли", () -> onOff(Features.death),
            d -> Features.death = !Features.death);
        add("Цель", "Аура врага", "Только под прицелом", () -> Aura.NAMES[Aura.enemy],
            d -> Aura.enemy = Math.floorMod(Aura.enemy + d, Aura.NAMES.length));
        add("Цель", "Поток к врагу", "Лента от тебя к цели", () -> onOff(Aura.beam),
            d -> Aura.beam = !Aura.beam);
        add("Мир", "Моя аура", "Видна от 3-го лица (F5)", () -> Aura.NAMES[Aura.self],
            d -> Aura.self = Math.floorMod(Aura.self + d, Aura.NAMES.length));
        add("Мир", "Мой скин", "Виден только вам", () -> Skins.NAMES[Skins.skin], d -> {
            Skins.skin = Math.floorMod(Skins.skin + d, Skins.NAMES.length);
            Skins.reload(); // чтобы замененный файл перечитался
        });
        add("Мир", "Фигура", "Растянуть себя (F5)", () -> Skins.SHAPES[Skins.shape],
            d -> Skins.shape = Math.floorMod(Skins.shape + d, Skins.SHAPES.length));
        add("Мир", "Низкий огонь", "Не закрывает обзор", () -> onOff(Features.lowFire),
            d -> Features.lowFire = !Features.lowFire);
        add("Мир", "Низкий щит", "Не закрывает обзор", () -> onOff(Features.lowShield),
            d -> Features.lowShield = !Features.lowShield);
        add("Мир", "Без тряски", "При уроне", () -> onOff(Features.noHurtTilt),
            d -> Features.noHurtTilt = !Features.noHurtTilt);
        slider("HUD", "Масштаб HUD", 70, 150, 5, () -> Style.scale,
            v -> Style.scale = v, "%");
        add("HUD", "Цвет текста", "ЛКМ дальше, ПКМ назад", () -> Style.COLOR_NAMES[Style.textColor],
            d -> Style.textColor = Math.floorMod(Style.textColor + d, 6));
        add("Мир", "Цвет рамки", "Выделенный блок", () -> Style.COLOR_NAMES[Style.outlineColor],
            d -> Style.outlineColor = Math.floorMod(Style.outlineColor + d, 6));
        slider("Мир", "Толщина рамки", 1, 4, 1, () -> Style.outlineWidth,
            v -> Style.outlineWidth = v, "x");
        add("Мир", "Волна по блокам", "От прыжка и приземления", () -> onOff(JumpWave.enabled),
            d -> JumpWave.enabled = !JumpWave.enabled);
        add("Мир", "Волна прыжка", "ЛКМ дальше, ПКМ назад", () -> JumpWave.STYLES[JumpWave.style],
            d -> JumpWave.style = Math.floorMod(JumpWave.style + d, JumpWave.STYLES.length));
        slider("Мир", "Волна: радиус", 3, 10, 1, () -> JumpWave.radius, v -> JumpWave.radius = v, "");
        slider("Мир", "Волна: цвет", 0, 360, 5, () -> JumpWave.hue, v -> JumpWave.hue = v, "°");
        add("Мир", "Волна: цвет темы", "Вместо своего цвета", () -> onOff(JumpWave.themeColor),
            d -> JumpWave.themeColor = !JumpWave.themeColor);
        slider("Мир", "Волна: длительность", 500, 2000, 100, () -> JumpWave.duration,
            v -> JumpWave.duration = v, " мс");
        add("Мир", "Эффект прыжка", "ЛКМ дальше, ПКМ назад", () -> Movement.JUMP_NAMES[Movement.jumpEffect],
            d -> Movement.jumpEffect = Math.floorMod(Movement.jumpEffect + d, Movement.JUMP_NAMES.length));
        add("Мир", "След стрел", "Свои, гаснет за 10 с", () -> Lines.ARROW_NAMES[Lines.arrowMode],
            d -> Lines.arrowMode = Math.floorMod(Lines.arrowMode + d, 3));
        add("HUD", "Подложка", "Под инфо-строками", () -> onOff(Style.background),
            d -> Style.background = !Style.background);
        add("Прицел", "Красный на мобе", "Когда можно ударить", () -> onOff(Style.targetColor),
            d -> Style.targetColor = !Style.targetColor);
        add("Утилиты", "Профиль 1", "ЛКМ взять, ПКМ сохранить", () -> Profiles.status(1),
            d -> Profiles.click(1, d));
        add("Утилиты", "Профиль 2", "ЛКМ взять, ПКМ сохранить", () -> Profiles.status(2),
            d -> Profiles.click(2, d));
        add("Утилиты", "Профиль 3", "ЛКМ взять, ПКМ сохранить", () -> Profiles.status(3),
            d -> Profiles.click(3, d));
        add("Утилиты", "Тема", "ЛКМ дальше, ПКМ назад", () -> Theme.NAMES[Theme.current],
            d -> Theme.current = Math.floorMod(Theme.current + d, Theme.NAMES.length));
        add("Инфо", "Верхняя плашка", "Ник, FPS, время", () -> onOff(Plate.enabled),
            d -> Plate.enabled = !Plate.enabled);
        add("Инфо", "Статистика", "Время, удары, путь", () -> onOff(Session.enabled),
            d -> Session.enabled = !Session.enabled);
        add("Утилиты", "Уведомления", "При переключении", () -> onOff(Notifications.enabled),
            d -> Notifications.enabled = !Notifications.enabled);
        add("Мир", "Круг под ногами", "Вращающиеся кольца", () -> onOff(Effects.aura),
            d -> Effects.aura = !Effects.aura);
        add("Мир", "Шляпа", "Видна от 3-го лица (F5)", () -> onOff(Cosmetics.hat),
            d -> Cosmetics.hat = !Cosmetics.hat);
        add("Мир", "Шлейф: форма", "Виден от 3-го лица (F5)", () -> Trail.STYLES[Trail.style],
            d -> Trail.style = Math.floorMod(Trail.style + d, Trail.STYLES.length));
        add("Мир", "Шлейф: цвет", "ЛКМ дальше, ПКМ назад", () -> Trail.COLORS[Trail.color],
            d -> Trail.color = Math.floorMod(Trail.color + d, Trail.COLORS.length));
        slider("Мир", "Шлейф: оттенок 1", 0, 360, 5, () -> Trail.hue, v -> Trail.hue = v, "°");
        slider("Мир", "Шлейф: оттенок 2", 0, 360, 5, () -> Trail.hue2, v -> Trail.hue2 = v, "°");
        slider("Мир", "Шлейф: длина", 300, 2000, 100, () -> Trail.length, v -> Trail.length = v, " мс");
        slider("Мир", "Шлейф: толщина", 50, 200, 10, () -> Trail.width, v -> Trail.width = v, "%");
        slider("Мир", "Шлейф: анимация", 0, 200, 10, () -> Trail.speed, v -> Trail.speed = v, "%");
        add("Мир", "Эффект убийства", "ЛКМ дальше, ПКМ назад", () -> Cosmetics.KILL_NAMES[Cosmetics.killEffect],
            d -> Cosmetics.killEffect = Math.floorMod(Cosmetics.killEffect + d, Cosmetics.KILL_NAMES.length));
        add("Мир", "Вид нимба", "ЛКМ дальше, ПКМ назад", () -> Cosmetics.HALO_NAMES[Cosmetics.haloStyle],
            d -> Cosmetics.haloStyle = Math.floorMod(Cosmetics.haloStyle + d, Cosmetics.HALO_NAMES.length));
        add("Мир", "Вид шляпы", "ЛКМ дальше, ПКМ назад", () -> Cosmetics.HAT_NAMES[Cosmetics.hatStyle],
            d -> Cosmetics.hatStyle = Math.floorMod(Cosmetics.hatStyle + d, Cosmetics.HAT_NAMES.length));
        add("Мир", "Нимб", "Виден от 3-го лица (F5)", () -> onOff(Cosmetics.halo),
            d -> Cosmetics.halo = !Cosmetics.halo);
        add("Мир", "Круг приземления", "После падения", () -> onOff(Cosmetics.landing),
            d -> Cosmetics.landing = !Cosmetics.landing);
        add("Визуалы", "Частицы вокруг", "ЛКМ дальше, ПКМ назад", () -> Cosmetics.WEATHER_NAMES[Cosmetics.weather],
            d -> Cosmetics.weather = Math.floorMod(Cosmetics.weather + d, Cosmetics.WEATHER_NAMES.length));
        add("Прицел", "Хитмаркер", "Крестик при ударе", () -> onOff(Cosmetics.hitmarker),
            d -> Cosmetics.hitmarker = !Cosmetics.hitmarker);
        add("Визуалы", "Растяг: пресет", "ЛКМ дальше, ПКМ назад", () -> Polish.presetName(),
            d -> Polish.preset(d));
        slider("Визуалы", "Растяг по ширине", 100, 160, 1, () -> Polish.stretchX,
            v -> Polish.stretchX = v, "%");
        slider("Визуалы", "Растяг по высоте", 100, 160, 1, () -> Polish.stretchY,
            v -> Polish.stretchY = v, "%");
        add("HUD", "Компас", "Лента сверху экрана", () -> onOff(Polish.compass),
            d -> Polish.compass = !Polish.compass);
        add("HUD", "Мало здоровья", "Красные края экрана", () -> onOff(Polish.lowHealth),
            d -> Polish.lowHealth = !Polish.lowHealth);
        add("HUD", "Насыщение", "И сколько даст еда в руке", () -> onOff(HudExtras.saturation),
            d -> HudExtras.saturation = !HudExtras.saturation);
        add("HUD", "Лог предметов", "Что попало в инвентарь", () -> onOff(HudExtras.pickups),
            d -> HudExtras.pickups = !HudExtras.pickups);
        add("HUD", "Кулдауны", "Перл, щит, хорус и другие", () -> onOff(HudExtras.cooldowns),
            d -> HudExtras.cooldowns = !HudExtras.cooldowns);
        add("Утилиты", "Экспорт настроек", "Копирует в буфер", () -> SettingsShare.status(),
            d -> SettingsShare.copy(client));
        add("Утилиты", "Импорт настроек", "Берёт из буфера", () -> SettingsShare.status(),
            d -> SettingsShare.paste(client));
        add("Утилиты", "Буст FPS", "ЛКМ сильнее, ПКМ слабее", () -> Boost.NAMES[Boost.level()],
            d -> Boost.cycle(client, d));
        add("Утилиты", "Умный FPS", "Сам меняет дальность", () -> onOff(Boost.smart),
            d -> Boost.toggleSmart(client));
        slider("Утилиты", "Желаемый FPS", 30, 144, 1, () -> Boost.target, v -> Boost.target = v, "");
        add("Утилиты", "Лёгкие эффекты", "Без теней, меньше линий", () -> Polish.LITE_NAMES[Polish.liteMode],
            d -> Polish.liteMode = Math.floorMod(Polish.liteMode + d, 3));
        add("Мир", "Светящиеся кубики", "Всплывают вокруг вас", () -> onOff(Ambient.cubes),
            d -> Ambient.cubes = !Ambient.cubes);
        add("Мир", "Радужный круг", "Переливается", () -> onOff(Ambient.circle),
            d -> Ambient.circle = !Ambient.circle);
        add("Мир", "Плащ", "Виден только вам", () -> Capes.NAMES[Capes.cape],
            d -> Capes.cape = Math.floorMod(Capes.cape + d, Capes.NAMES.length));
        add("Мир", "Крылья", "Видны от 3-го лица (F5)", () -> Wings.STYLES[Wings.style],
            d -> Wings.style = Math.floorMod(Wings.style + d, Wings.STYLES.length));
        add("Мир", "Цвет крыльев", "Градиент", () -> Wings.COLOR_NAMES[Wings.color],
            d -> Wings.color = Math.floorMod(Wings.color + d, Wings.COLOR_NAMES.length));
        add("Мир", "Анимация крыльев", "ЛКМ дальше, ПКМ назад", () -> Wings.ANIMATIONS[Wings.animation],
            d -> Wings.animation = Math.floorMod(Wings.animation + d, Wings.ANIMATIONS.length));
        slider("Мир", "Размер крыльев", 60, 160, 5, () -> Wings.size,
            v -> Wings.size = v, "%");
        add("Мир", "Свечение крыльев", "Мягкий ореол", () -> onOff(Wings.glow),
            d -> Wings.glow = !Wings.glow);
        add("Визуалы", "Свечение игроков", "Не видно сквозь стены", () -> PlayerGlow.NAMES[PlayerGlow.mode],
            d -> PlayerGlow.mode = Math.floorMod(PlayerGlow.mode + d, PlayerGlow.NAMES.length));
        add("Мир", "Искры крыльев", "Сыплются с перьев", () -> onOff(Wings.sparks),
            d -> Wings.sparks = !Wings.sparks);
        add("Мир", "Пузырь удара", "ЛКМ дальше, ПКМ назад", () -> Bubbles.STYLES[Bubbles.style],
            d -> Bubbles.style = Math.floorMod(Bubbles.style + d, Bubbles.STYLES.length));
        slider("Мир", "Размер пузыря", 50, 200, 10, () -> Bubbles.size,
            v -> Bubbles.size = v, "%");
        add("Цель", "Метка цели", "ЛКМ дальше, ПКМ назад", () -> TargetMarker.STYLES[TargetMarker.style],
            d -> TargetMarker.style = Math.floorMod(TargetMarker.style + d, TargetMarker.STYLES.length));
        add("Цель", "Цвет метки", "ЛКМ дальше, ПКМ назад", () -> TargetMarker.COLOR_NAMES[TargetMarker.color],
            d -> TargetMarker.color = Math.floorMod(TargetMarker.color + d, TargetMarker.COLOR_NAMES.length));
        slider("Цель", "Скорость метки", 30, 250, 10, () -> TargetMarker.speed,
            v -> TargetMarker.speed = v, "%");
        slider("Цель", "Размер метки", 70, 160, 10, () -> TargetMarker.size,
            v -> TargetMarker.size = v, "%");
        add("Цель", "Реакция на удар", "Краснеет при уроне", () -> onOff(TargetMarker.hitFlash),
            d -> TargetMarker.hitFlash = !TargetMarker.hitFlash);
        add("Цель", "Окно цели", "Ник, броня, предметы", () -> onOff(TargetCard.enabled),
            d -> TargetCard.enabled = !TargetCard.enabled);
        add("Небо", "Глубокое небо", "Туманность и слои звёзд", () -> onOff(DeepSky.enabled),
            d -> DeepSky.enabled = !DeepSky.enabled);
        add("Небо", "Палитра глубины", "ЛКМ дальше, ПКМ назад", () -> DeepSky.NAMES[DeepSky.palette],
            d -> DeepSky.palette = Math.floorMod(DeepSky.palette + d, DeepSky.NAMES.length));
        slider("Небо", "Сила глубины", 20, 100, 10, () -> DeepSky.power, v -> DeepSky.power = v, "%");
        add("Небо", "Объёмные частицы", "Светятся вокруг тебя", () -> onOff(LightDust.enabled),
            d -> LightDust.enabled = !LightDust.enabled);
        add("Небо", "Вид частиц", "ЛКМ дальше, ПКМ назад", () -> LightDust.NAMES[LightDust.style],
            d -> LightDust.style = Math.floorMod(LightDust.style + d, LightDust.NAMES.length));
        slider("Небо", "Число частиц", 30, 180, 10, () -> LightDust.amount, v -> LightDust.amount = v, "");
        add("Небо", "Северное сияние", "Волны в небе", () -> onOff(Aurora.enabled),
            d -> Aurora.enabled = !Aurora.enabled);
        add("Небо", "Сияние ночью", "Только в тёмное время", () -> onOff(Aurora.onlyNight),
            d -> Aurora.onlyNight = !Aurora.onlyNight);
        add("Утилиты", "Liquid Glass", "Преломление стекла", () -> onOff(Liquid.enabled), d -> Liquid.enabled = !Liquid.enabled);
        add("Утилиты", "Размытие меню", "Матовый фон", () -> onOff(blur), d -> blur = !blur);
        add("Утилиты", "Своё меню", "На главном экране", () -> onOff(MainMenuScreen.enabled), d -> {
            MainMenuScreen.enabled = !MainMenuScreen.enabled;
            MainMenuScreen.useVanilla = false;
        });
        add("HUD", "Броня", "Прочность в углу", () -> onOff(Config.armor), d -> Config.armor = !Config.armor);
        add("HUD", "Здоровье", "HP цифрами", () -> onOff(Config.health), d -> Config.health = !Config.health);
        add("HUD", "Версия игры", "Маленькая надпись", () -> onOff(Config.version), d -> Config.version = !Config.version);
        add("HUD", "FPS", "Кадры в секунду", () -> onOff(Config.fps), d -> Config.fps = !Config.fps);
        add("HUD", "Положение HUD", "Перетаскивание", () -> "ОТКРЫТЬ",
            d -> {
                if (client.player != null) {
                    client.setScreen(new HudEditorScreen());
                }
            });
        add("HUD", "Поломка", "Предупреждать при 10%", () -> onOff(Config.warnings),
            d -> Config.warnings = !Config.warnings);
        add("Инфо", "Направление", "Куда смотрите", () -> onOff(Config.direction),
            d -> Config.direction = !Config.direction);
        add("Инфо", "Коорд. Ада", "Пересчёт 1 к 8", () -> onOff(Config.nether), d -> Config.nether = !Config.nether);
        add("Инфо", "Биом", "Где вы сейчас", () -> onOff(Config.biome), d -> Config.biome = !Config.biome);
        add("Инфо", "Игровое время", "День и часы", () -> onOff(Config.gameTime),
            d -> Config.gameTime = !Config.gameTime);
        add("Инфо", "Часы", "Реальное время", () -> onOff(Config.clock), d -> Config.clock = !Config.clock);
        add("Инфо", "Пинг", "Задержка сервера", () -> onOff(Config.ping), d -> Config.ping = !Config.ping);
        add("Инфо", "Память", "Занято игрой", () -> onOff(Config.memory), d -> Config.memory = !Config.memory);
        add("Инфо", "Координаты", "XYZ игрока", () -> onOff(Config.coords), d -> Config.coords = !Config.coords);
        add("HUD", "Эффекты", "Панель с таймерами", () -> onOff(Extras.effects), d -> Extras.effects = !Extras.effects);
        add("Прицел", "Свой прицел", "Вместо обычного", () -> onOff(Extras.crosshair), d -> Extras.crosshair = !Extras.crosshair);
        add("Прицел", "Перезарядка", "Полоска удара", () -> onOff(Extras.indicator),
            d -> Extras.indicator = !Extras.indicator);
        add("Прицел", "Заготовка", "ЛКМ дальше, ПКМ назад", () -> Crosshair.presetName(),
            d -> Crosshair.preset(d));
        add("Прицел", "Форма", "ЛКМ дальше, ПКМ назад", () -> Crosshair.SHAPES[Extras.shape],
            d -> Extras.shape = Math.floorMod(Extras.shape + d, Crosshair.SHAPES.length));
        add("Прицел", "Цвет", "ЛКМ дальше, ПКМ назад", () -> Crosshair.COLOR_NAMES[Extras.color],
            d -> Extras.color = Math.floorMod(Extras.color + d, Crosshair.COLOR_NAMES.length));
        slider("Прицел", "Размер", 1, 12, 1, () -> Extras.size,
            v -> Extras.size = v, "");
        slider("Прицел", "Отступ", 0, 8, 1, () -> Extras.gap,
            v -> Extras.gap = v, "");
        slider("Прицел", "Толщина", 1, 4, 1, () -> Extras.thickness,
            v -> Extras.thickness = v, "");
        add("Утилиты", "Плавный зум", "Колесо меняет силу", () -> onOff(Extras.smoothZoom),
            d -> Extras.smoothZoom = !Extras.smoothZoom);
        slider("Утилиты", "Сила зума", 2, 10, 1, () -> Extras.zoomPower,
            v -> Extras.zoomPower = v, "x");

        for (int i = 0; i < Packs.CATS.length; i++) {
            int cat = i;
            add("Паки", Packs.CATS[i], "", () -> Packs.name(cat), d -> Packs.cycle(cat, d));
            choice("Паки", Packs.CATS[i], Packs.options(cat));
        }
        add("Визуалы", "Готовые пресеты", "", () -> "Выбрать", Presets::apply);
        choice("Визуалы", "Готовые пресеты", Presets.NAMES);
        add("Небо", "Переливание неба", "Панорамы и цвета живут", () -> onOff(SunsetSky.shimmer),
            d -> SunsetSky.shimmer = !SunsetSky.shimmer);
        add("Визуалы", "Перелив свечения", "Частицы, кольца, крылья", () -> Glow.FLOW_NAMES[Glow.flow],
            d -> Glow.flow = Math.floorMod(Glow.flow + d, 3));
        choice("Небо", "Небо", Sky.NAMES);
        choice("Визуалы", "Стиль следа", SwordTrail.STYLE_NAMES);
        choice("Визуалы", "Цвет частиц", HitParticles.COLOR_NAMES);
        choice("Меч", "Расцветка оружия", Models.SKIN_NAMES);
        choice("Небо", "Вид неба", SunsetSky.NAMES);
        choice("Визуалы", "Звук удара", Sounds.NAMES);
        choice("Визуалы", "Звук убийства", Sounds.NAMES);
        choice("HUD", "Здоровье у ников", HudTweaks.HEALTH_NAMES);
        choice("HUD", "Хотбар: рисунок", HotbarArt.NAMES);
        choice("HUD", "Хотбар: цвет", Hotbar.COLOR_NAMES);
        choice("Цель", "Аура врага", Aura.NAMES);
        choice("Мир", "Моя аура", Aura.NAMES);
        choice("Мир", "Мой скин", Skins.NAMES);
        choice("HUD", "Цвет текста", Style.COLOR_NAMES);
        choice("Мир", "Цвет рамки", Style.COLOR_NAMES);
        choice("Мир", "Эффект прыжка", Movement.JUMP_NAMES);
        choice("Визуалы", "Вид частиц", HitSparks.STYLES);
        choice("Мир", "Фигура", Skins.SHAPES);
        choice("Мир", "Волна прыжка", JumpWave.STYLES);
        choice("Мир", "Шлейф: форма", Trail.STYLES);
        choice("Мир", "Шлейф: цвет", Trail.COLORS);
        choice("Мир", "Крылья", Wings.STYLES);
        choice("Мир", "Анимация крыльев", Wings.ANIMATIONS);
        choice("Мир", "Пузырь удара", Bubbles.STYLES);
        choice("Цель", "Метка цели", TargetMarker.STYLES);
        choice("Прицел", "Форма", Crosshair.SHAPES);
        choice("Мир", "След стрел", Lines.ARROW_NAMES);
        choice("Утилиты", "Тема", Theme.NAMES);
        choice("Мир", "Эффект убийства", Cosmetics.KILL_NAMES);
        choice("Мир", "Вид нимба", Cosmetics.HALO_NAMES);
        choice("Мир", "Вид шляпы", Cosmetics.HAT_NAMES);
        choice("Визуалы", "Частицы вокруг", Cosmetics.WEATHER_NAMES);
        choice("Утилиты", "Лёгкие эффекты", Polish.LITE_NAMES);
        choice("Мир", "Плащ", Capes.NAMES);
        choice("Мир", "Цвет крыльев", Wings.COLOR_NAMES);
        choice("Визуалы", "Свечение игроков", PlayerGlow.NAMES);
        choice("Цель", "Цвет метки", TargetMarker.COLOR_NAMES);
        choice("Небо", "Палитра глубины", DeepSky.NAMES);
        choice("Небо", "Вид частиц", LightDust.NAMES);
        choice("Прицел", "Цвет", Crosshair.COLOR_NAMES);
        choice("Визуалы", "Перелив свечения", Glow.FLOW_NAMES);
    }

    private void choice(String tab, String name, String[] names) {
        options.put(tab + "/" + name, names);
    }

    private int columns() {
        return options.get(popup.tab() + "/" + popup.name()).length > 8 ? 2 : 1;
    }

    private int popupWidth() {
        return columns() * 112 + 12;
    }

    private int popupHeight() {
        return (options.get(popup.tab() + "/" + popup.name()).length + columns() - 1) / columns() * 17 + 28;
    }

    private int optionX(int i) {
        return (width - popupWidth()) / 2 + 8 + i % columns() * 112;
    }

    private int optionY(int i) {
        return (height - popupHeight()) / 2 + 22 + i / columns() * 17;
    }

    /** Стеклянное окошко выбора: пружинит при открытии и быстро тает при закрытии. */
    private void drawPopup(DrawContext c, int mouseX, int mouseY) {
        if (popup == null) {
            return;
        }
        long now = System.currentTimeMillis();
        float in = Math.min(1f, (now - popupAt) / 260f);
        float out = popupClosing == 0 ? 0f : Math.min(1f, (now - popupClosing) / 110f);
        if (out >= 1f) {
            popup = null;
            return;
        }
        float spring = in >= 1f ? 1f : 1f - (float) (Math.exp(-7 * in) * Math.cos(8 * in));
        float scale = (0.85f + 0.15f * spring) * (1f - 0.12f * out);
        c.fill(0, 0, width, height, (int) (120 * in * (1f - out)) << 24);
        int w = popupWidth(), h = popupHeight(), x = (width - w) / 2, y = (height - h) / 2;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(width / 2f, height / 2f + (1f - in) * 8f + out * 10f);
        c.getMatrices().scale(scale, scale);
        c.getMatrices().translate(-width / 2f, -height / 2f);
        Ui.shadow(c, x, y, w, h, 12);
        Ui.round(c, x, y, w, h, 12, 0xD0202634);
        Ui.glass(c, x, y, w, h, 12, Theme.rgb(), 0.3f);
        c.drawCenteredTextWithShadow(textRenderer, popup.name(), width / 2, y + 8, 0xFFFFFFFF);
        String[] names = options.get(popup.tab() + "/" + popup.name());
        String selected = popup.value().get();
        for (int i = 0; i < names.length; i++) {
            int ox = optionX(i), oy = optionY(i);
            boolean hover = popupClosing == 0 && inside(mouseX, mouseY, ox, oy, 108, 15);
            boolean on = names[i].equals(selected);
            if (hover || on) {
                Ui.glass(c, ox, oy, 108, 15, 7, on ? Theme.rgb() : 0xFFFFFF, on ? 0.9f : 0.2f);
            }
            float fit = Math.min(0.8f, 100f / Math.max(1, textRenderer.getWidth(names[i])));
            small(c, names[i], ox + 6, oy + 4, fit, on ? 0xFFFFFFFF : 0xFFC8C4D4);
        }
        c.getMatrices().popMatrix();
    }

    private void closePopup() {
        if (popupClosing == 0) {
            popupClosing = System.currentTimeMillis();
        }
    }

    private void clickPopup(double mx, double my) {
        if (popupClosing != 0) {
            return;
        }
        String[] names = options.get(popup.tab() + "/" + popup.name());
        for (int i = 0; i < names.length; i++) {
            if (inside(mx, my, optionX(i), optionY(i), 108, 15)) {
                int current = java.util.Arrays.asList(names).indexOf(popup.value().get());
                popup.click().accept(i - Math.max(0, current));
                Config.save();
                closePopup();
                return;
            }
        }
        if (!inside(mx, my, (width - popupWidth()) / 2, (height - popupHeight()) / 2, popupWidth(), popupHeight())) {
            closePopup();
        }
    }

    private void add(String tab, String name, String info, Supplier<String> value, IntConsumer click) {
        modules.add(new Module(tab, name, info, value, click, null));
    }

    private void slider(String tab, String name, int min, int max, int step, IntSupplier get, IntConsumer set,
            String suffix) {
        modules.add(new Module(tab, name, "", null, null, new Slider(min, max, step, get, set, suffix)));
    }

    private static String onOff(boolean on) {
        return on ? "ВКЛ" : "ВЫКЛ";
    }

    // Размеры окна подстраиваются под маленький экран.
    private int windowWidth() {
        return Math.min(400, width - 12);
    }

    private int windowHeight() {
        return Math.min(232, height - 12);
    }

    private int left() {
        return (width - windowWidth()) / 2;
    }

    private int top() {
        return (height - windowHeight()) / 2;
    }

    // Область с карточками.
    private int listX() {
        return left() + SIDEBAR + 8;
    }

    private int listY() {
        return top() + 30;
    }

    private int listHeight() {
        return windowHeight() - 36;
    }

    private int cardWidth() {
        return (windowWidth() - SIDEBAR - 18) / 2;
    }

    private int cardX(int index) {
        return listX() + (index % 2) * (cardWidth() + 4);
    }

    private int cardY(int index) {
        return listY() + (index / 2) * ROW - Math.round(scrollShown);
    }

    private int maxScroll() {
        return Math.max(0, (visible().size() + 1) / 2 * ROW - 4 - listHeight());
    }

    @Override
    protected void init() {
        search = new TextFieldWidget(textRenderer, listX() + 6, top() + 11, windowWidth() - SIDEBAR - 26, 12,
            Text.literal("Поиск"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Поиск функции..."));
        search.setChangedListener(text -> {
            scroll = 0;
            scrollShown = 0;
            tabAt = System.currentTimeMillis();
        });
        addDrawableChild(search);
    }

    private List<Module> visible() {
        String query = search.getText().toLowerCase();
        return modules.stream()
            .filter(m -> query.isEmpty() ? m.tab().equals(tab) : m.name().toLowerCase().contains(query))
            .toList();
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        Ui.ensureBlur();
        if (client.world == null) {
            context.fillGradient(0, 0, width, height, 0xFF9DB2C9, 0xFF53667E);
            applyBlur(context);
            return;
        }
        if (blur) {
            applyBlur(context); // штатное размытие игры, сила — в настройках доступности
        }
        context.fill(0, 0, width, height, 0x26000010);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        int x = left();
        int y = top();
        long nano = System.nanoTime();
        frameK = Polish.ease((nano - frameAt) / 1_000_000_000f, 16f);
        frameAt = nano;
        scrollShown += (scroll - scrollShown) * frameK;

        // Окно «выпрыгивает» при открытии и сжимается при закрытии.
        long now = System.currentTimeMillis();
        float t = Math.min(1f, (now - openedAt) / 480f);
        // Пружина как в iOS: лёгкий перелёт и мягкая остановка.
        float spring = t >= 1f ? 1f : 1f - (float) (Math.exp(-7.0 * t) * Math.cos(10.0 * t));
        float out = closingAt == 0 ? 0 : Math.min(1f, (now - closingAt) / 130f);
        float scale = Math.max(0.01f, (0.6f + 0.4f * spring) * (1 - 0.35f * out * out));
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(width / 2f, height / 2f + (1 - t) * (1 - t) * 18 + out * out * 24);
        c.getMatrices().scale(scale, scale);
        c.getMatrices().translate(-width / 2f, -height / 2f);
        Ui.shadow(c, x, y, windowWidth(), windowHeight(), 12);
        Ui.round(c, x, y, windowWidth(), windowHeight(), 12, 0x3C303A4C); // подложка, чтобы белый текст читался
        Ui.glass(c, x, y, windowWidth(), windowHeight(), 12, Theme.rgb(), 0.35f);
        Ui.glass(c, x + 4, y + 4, SIDEBAR - 4, windowHeight() - 8, 9, Theme.rgb(), 0f);
        Ui.glass(c, listX(), y + 6, windowWidth() - SIDEBAR - 14, 19, 8, 0xFFFFFF, 0f);

        // Переливающаяся полоска по верхнему краю окна.
        int span = windowWidth() - 24;
        for (int i = 0; i < span; i += 8) {
            float light = (float) (0.5 + 0.5 * Math.sin(i / 28.0 - now / 450.0));
            c.fill(x + 12 + i, y + 1, x + 12 + Math.min(i + 8, span), y + 3,
                (int) (60 + 195 * light) << 24 | Theme.rgb());
        }
        c.drawTextWithShadow(textRenderer, "Lumen V43", x + 12, y + 12, 0xFFFFFFFF);
        drawTabs(c, mouseX, mouseY);
        drawCards(c, popup == null ? mouseX : -1, popup == null ? mouseY : -1);
        drawPreview(c);
        super.render(c, mouseX, mouseY, delta);
        c.getMatrices().popMatrix();
        drawPopup(c, mouseX, mouseY);
        Notifications.draw(c, client);
    }

    private static String swordName() {
        return Models.pvp > 0 ? "PvP: " + Models.PVP_NAMES[Models.pvp] : Models.NAMES[0][Models.chosen[0]];
    }

    private static void nextSword(int direction) {
        int plain = Models.NAMES[0].length;
        int total = plain + Models.PVP_NAMES.length - 1; // без пункта «Выкл»
        int now = Models.pvp > 0 ? plain + Models.pvp - 1 : Models.chosen[0];
        int next = Math.floorMod(now + direction, total);
        Models.pvp = next < plain ? 0 : next - plain + 1;
        Models.chosen[0] = next < plain ? next : 0;
    }

    private void drawTabs(DrawContext c, int mouseX, int mouseY) {
        // Подсветка раздела плавно переезжает на выбранный.
        if (search.getText().isEmpty()) {
            float goal = List.of(TABS).indexOf(tab) * 18;
            tabY = tabY < 0 ? goal : tabY + (goal - tabY) * frameK;
            c.getMatrices().pushMatrix();
            c.getMatrices().translate(0f, tabY); // дробный сдвиг: переезд без ступенек
            Ui.glass(c, left() + 8, top() + 28, SIDEBAR - 12, 17, 8, Theme.rgb(), 0.9f);
            c.getMatrices().popMatrix();
        }
        for (int i = 0; i < TABS.length; i++) {
            int x = left() + 8;
            int y = top() + 28 + i * 18;
            boolean selected = TABS[i].equals(tab) && search.getText().isEmpty();
            if (!selected && inside(mouseX, mouseY, x, y, SIDEBAR - 12, 17)) {
                Ui.glass(c, x, y, SIDEBAR - 12, 17, 9, 0xFFFFFF, 0.1f);
            }
            Icons.draw(c, TABS[i], "", x + 5, y + 2, 0.75f);
            c.drawTextWithShadow(textRenderer, TABS[i], x + 20, y + 5, selected ? 0xFFFFFFFF : 0xFFE8E6F0);
        }
    }

    private void drawCards(DrawContext c, int mouseX, int mouseY) {
        List<Module> list = visible();
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        long now = System.currentTimeMillis();
        int width = cardWidth();

        // Всё, что выходит за область списка, обрезается.
        c.enableScissor(listX(), listY(), left() + windowWidth(), listY() + listHeight());
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = cardX(i);
            int y = cardY(i);
            if (y + CARD < listY() - 4 || y > listY() + listHeight() + 4) {
                continue;
            }
            boolean hover = inside(mouseX, mouseY, x, y, width, CARD)
                && inside(mouseX, mouseY, listX(), listY(), windowWidth(), listHeight());
            float glow = hovers.getOrDefault(m.name(), 0f);
            glow += ((hover ? 1f : 0f) - glow) * frameK;
            hovers.put(m.name(), glow);

            // Карточки въезжают по очереди при смене раздела.
            float in = Math.max(0f, Math.min(1f, (now - tabAt - Math.min(i, 10) * 25L) / 200f));
            c.getMatrices().pushMatrix();
            c.getMatrices().translate((1 - in) * (1 - in) * (windowWidth() - SIDEBAR), -glow * 1.5f);
            float pop = 0.82f + 0.18f * (in >= 1f ? 1f : 1f - (float) (Math.exp(-6 * in) * Math.cos(9 * in)))
                + 0.015f * glow;
            c.getMatrices().translate(x + width / 2f, y + CARD / 2f);
            c.getMatrices().scale(pop, pop);
            c.getMatrices().translate(-(x + width / 2f), -(y + CARD / 2f));
            Ui.glass(c, x, y, width, CARD, 9, glow > 0.02f ? Theme.rgb() : 0xFFFFFF, glow);
            Icons.draw(c, m.tab(), m.name(), x + 5 - glow * 0.5f, y + 5 - glow * 0.5f, 0.7f + 0.08f * glow);

            if (m.slider() != null) {
                float fitName = Math.min(0.8f, (width - 56) / (float) Math.max(1, textRenderer.getWidth(m.name())));
                small(c, m.name(), x + 20, y + 4, fitName, 0xFFFFFFFF);
                drawSlider(c, m, x, y, width, glow);
                c.getMatrices().popMatrix();
                continue;
            }

            String value = m.value().get();
            boolean toggle = value.equals("ВКЛ") || value.equals("ВЫКЛ") && !options.containsKey(m.tab() + "/" + m.name());
            float valueScale = Math.min(0.7f, 58f / Math.max(1, textRenderer.getWidth(value)));
            int right = toggle ? 24 : (int) (textRenderer.getWidth(value) * valueScale) + 6;
            float fit = Math.min(0.85f, (width - 24 - right) / (float) Math.max(1, textRenderer.getWidth(m.name())));
            small(c, m.name(), x + 20, y + 8, fit, 0xFFFFFFFF);

            if (toggle) {
                float goal = value.equals("ВКЛ") ? 1f : 0f;
                float knob = knobs.getOrDefault(m.name(), goal);
                knob += (goal - knob) * frameK;
                knobs.put(m.name(), knob);
                drawSwitch(c, x + width - 24, y + 6, knob);
            } else {
                small(c, value, x + width - right, y + 8, valueScale, Theme.soft());
            }
            c.getMatrices().popMatrix();
        }
        c.disableScissor();

        // Полоса прокрутки.
        int max = maxScroll();
        if (max > 0) {
            int bar = Math.max(16, listHeight() * listHeight() / (listHeight() + max));
            int barY = listY() + (listHeight() - bar) * scroll / max;
            c.fill(left() + windowWidth() - 5, barY, left() + windowWidth() - 3, barY + bar, Theme.accent());
        }
    }

    private void small(DrawContext c, String text, int x, int y, float scale, int color) {
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(scale, scale);
        c.drawTextWithShadow(textRenderer, text, 0, 0, color);
        c.getMatrices().popMatrix();
    }

    private void drawSwitch(DrawContext c, int x, int y, float knob) {
        Ui.glass(c, x - 1, y - 1, 21, 12, 6, 0xFFFFFF, 0.1f);
        Ui.round(c, x - 1, y - 1, 21, 12, 6, (int) (knob * 180) << 24 | Theme.rgb());
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(knob * 9, 0f);
        Ui.round(c, x, y, 10, 10, 5, 0xF0FFFFFF);
        c.getMatrices().popMatrix();
    }

    private void drawSlider(DrawContext c, Module m, int x, int y, int width, float glow) {
        Slider s = m.slider();
        int value = s.get().getAsInt();
        String text = s.suffix().equals("x") ? "x" + value : value + s.suffix();
        small(c, text, x + width - 7 - (int) (textRenderer.getWidth(text) * 0.7f), y + 4, 0.7f, Theme.soft());

        int barWidth = width - 18;
        y -= 7; // компактная карточка: полоса выше
        float goal = Math.max(0, Math.min(value - s.min(), s.max() - s.min())) / (float) (s.max() - s.min());
        String key = m.tab() + m.name();
        float shown = knobs.getOrDefault(key, goal);
        // Бегунок догоняет значение: даже крупный шаг выглядит плавно.
        shown += (goal - shown) * (dragged == m ? Math.min(1f, frameK * 1.8f) : frameK);
        knobs.put(key, shown);
        float grow = dragged == m ? 1f : glow;

        Ui.round(c, x + 9, y + 21, barWidth, 4, 2, 0x50000000);
        c.fill(x + 10, y + 24, x + 8 + barWidth, y + 25, 0x30FFFFFF);
        int filled = Math.round(barWidth * shown);
        if (filled > 3) {
            Ui.round(c, x + 9, y + 21, filled, 4, 2, Theme.accent());
            c.fill(x + 11, y + 21, x + 7 + filled, y + 22, 0x70FFFFFF);
        }
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x + 9 + barWidth * shown, y + 23);
        c.getMatrices().scale(1f + 0.3f * grow, 1f + 0.3f * grow);
        Ui.round(c, -6, -4, 12, 8, 4, (int) (245 - 90 * grow) << 24 | 0xFFFFFF);
        Ui.glass(c, -6, -4, 12, 8, 4, 0xFFFFFF, grow);
        c.getMatrices().popMatrix();
    }

    /** Предпросмотр прицела внизу боковой панели. */
    private void drawPreview(DrawContext c) {
        if (!tab.equals("Прицел") || !search.getText().isEmpty() ) {
            return;
        }
        int centerX = Math.max(23, left() - 26); // слева от окна, чтобы не закрывать вкладки
        int centerY = top() + windowHeight() - 25;
        Ui.round(c, centerX - 21, centerY - 20, 42, 40, 6, 0xFF101014);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(centerX - width / 2, centerY - height / 2);
        Crosshair.draw(c);
        c.getMatrices().popMatrix();
    }

    /** Ставит ползунок по положению мыши, с округлением до шага. */
    private void moveSlider(Module module, double mouseX) {
        Slider s = module.slider();
        int index = visible().indexOf(module);
        if (index < 0) {
            return;
        }
        double part = Math.max(0, Math.min(1, (mouseX - cardX(index) - 9) / (cardWidth() - 18)));
        int steps = (int) Math.round(part * (s.max() - s.min()) / s.step());
        s.set().accept(s.min() + steps * s.step());
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closingAt != 0) {
            return true;
        }
        double mx = click.x();
        double my = click.y();
        if (popup != null) {
            clickPopup(mx, my);
            return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, left() + 8, top() + 28 + i * 18, SIDEBAR - 12, 17)) {
                tab = TABS[i];
                search.setText("");
                scroll = 0;
                scrollShown = 0;
                tabAt = System.currentTimeMillis();
                return true;
            }
        }
        if (inside(mx, my, listX(), listY(), windowWidth() - SIDEBAR - 8, listHeight())) {
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                if (inside(mx, my, cardX(i), cardY(i), cardWidth(), CARD)) {
                    Module m = list.get(i);
                    if (m.slider() != null) {
                        dragged = m;
                        moveSlider(m, mx);
                    } else if (click.button() == 0 && options.containsKey(m.tab() + "/" + m.name())) {
                        popup = m;
                        popupAt = System.currentTimeMillis();
                        popupClosing = 0;
                    } else {
                        String before = m.value().get();
                        m.click().accept(click.button() == 1 ? -1 : 1);
                        String after = m.value().get();
                        // Карточку показываем только для переключателей.
                        if (!after.equals(before) && (after.equals("ВКЛ") || after.equals("ВЫКЛ"))) {
                            Notifications.show(m.name(), after.equals("ВКЛ"));
                        }
                        Config.save();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragged != null) {
            moveSlider(dragged, click.x());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragged != null) {
            dragged = null;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (popup == null) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (vertical * 18)));
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (popup != null) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
                closePopup();
            }
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    // Сначала проигрываем анимацию, потом закрываемся по-настоящему.
    @Override
    public void close() {
        if (closingAt == 0) {
            closingAt = System.currentTimeMillis();
            Config.save();
        }
    }

    @Override
    public void tick() {
        if (closingAt != 0 && System.currentTimeMillis() - closingAt >= 130) {
            super.close();
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
