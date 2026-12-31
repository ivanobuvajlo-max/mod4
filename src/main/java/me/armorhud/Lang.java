package me.armorhud;

import java.util.Map;

/**
 * Единый слой локализации меню: значения опций хранятся в модулях как есть,
 * а на экран выводятся по-английски (PvP-стандарт). Неизвестные строки проходят без изменений.
 */
public final class Lang {
    private Lang() {
    }

    private static final Map<String, String> EN = Map.ofEntries(
        Map.entry("Выкл", "Off"), Map.entry("Рассвет", "Dawn"), Map.entry("День", "Day"),
        Map.entry("Вечер", "Evening"), Map.entry("Ночь", "Night"), Map.entry("ВЫКЛ", "OFF"), Map.entry("ВКЛ", "ON"),
        Map.entry("АВТО", "AUTO"), Map.entry("Свой", "Custom"), Map.entry("Как тема", "Theme"), Map.entry("Палитра", "Palette"),
        Map.entry("Обычное", "Vanilla"), Map.entry("Обычный", "Vanilla"), Map.entry("Обычная", "Vanilla"),
        Map.entry("Розовый закат", "Pink Sunset"), Map.entry("Фиолетовая ночь", "Violet Night"),
        Map.entry("Галактика Андромеды", "Andromeda Galaxy"), Map.entry("Космическая туманность", "Cosmic Nebula"),
        Map.entry("Чёрная дыра", "Black Hole"), Map.entry("Полночный обсидиан", "Midnight Obsidian"),
        Map.entry("Аметистовая бездна", "Amethyst Abyss"), Map.entry("Кровавое затмение", "Blood Eclipse"),
        Map.entry("Северное сияние", "Northern Lights"), Map.entry("Киберпанк неон", "Cyberpunk Neon"),
        Map.entry("Арктический лёд", "Arctic Ice"), Map.entry("Лазурный день", "Azure Day"),
        Map.entry("Свой градиент", "Custom Gradient"),
        Map.entry("Неон", "Neon"), Map.entry("Кровавое", "Blood"), Map.entry("Космос", "Cosmos"),
        Map.entry("Дымка", "Haze"), Map.entry("Бирюзовое сияние", "Teal Aurora"),
        Map.entry("Фиолетовая галактика", "Violet Galaxy"), Map.entry("Синяя галактика", "Blue Galaxy"),
        Map.entry("Красная туманность", "Red Nebula"), Map.entry("Зелёное сияние", "Green Aurora"),
        Map.entry("Розовое сияние", "Pink Aurora"), Map.entry("Золотой рассвет", "Golden Dawn"),
        Map.entry("Огненный закат", "Fire Sunset"), Map.entry("Ясный день", "Clear Day"),
        Map.entry("Лунная ночь", "Moon Night"), Map.entry("Кровавая луна", "Blood Moon"),
        Map.entry("Сакура", "Sakura"), Map.entry("Изумруд", "Emerald"), Map.entry("Закат", "Sunset"),
        Map.entry("Тёплая дымка", "Warm Haze"), Map.entry("Розовый", "Pink"), Map.entry("Фиолетовый", "Purple"),
        Map.entry("Голубой", "Light Blue"), Map.entry("Белый", "White"), Map.entry("Переливы", "Shifting"),
        Map.entry("По времени", "By Time"), Map.entry("Пепел", "Ash"), Map.entry("Светлячки", "Fireflies"),
        Map.entry("Снежинки", "Snowflakes"), Map.entry("Души", "Souls"),
        Map.entry("Звёздная пыль", "Stardust"), Map.entry("Лепестки", "Petals"),
        Map.entry("Снежное боке", "Snow Bokeh"), Map.entry("Сияние", "Radiance"),
        Map.entry("Всё вместе", "Mixed"), Map.entry("Искры", "Sparks"), Map.entry("Звёзды", "Stars"),
        Map.entry("Сердечки", "Hearts"), Map.entry("Простая пыль", "Simple Dust"),
        Map.entry("Фиолетовые", "Purple"), Map.entry("Розовые", "Pink"), Map.entry("Голубые", "Cyan"),
        Map.entry("Золотые", "Gold"), Map.entry("Тонкий", "Thin"), Map.entry("Широкий", "Wide"),
        Map.entry("Двойной", "Double"), Map.entry("Комета", "Comet"),
        Map.entry("Меч", "Sword"), Map.entry("Кирка", "Pickaxe"), Map.entry("Топор", "Axe"),
        Map.entry("Булава", "Mace"), Map.entry("Плавная", "Smooth"), Map.entry("Слайд", "Slide"),
        Map.entry("Тычок", "Stab"), Map.entry("Авто", "Auto"), Map.entry("Лаванда", "Lavender"), Map.entry("Холод", "Cool"), Map.entry("Роза", "Rose"), Map.entry("Разворот", "Spin"), Map.entry("Мельница", "Windmill"),
        Map.entry("Диагональ", "Diagonal"), Map.entry("Прыгающий", "Bounce"), Map.entry("Рубящий", "Chop"), Map.entry("Выпад", "Lunge"),
        Map.entry("Опыт", "XP"), Map.entry("Колокол", "Bell"), Map.entry("Пинг", "Ping"),
        Map.entry("Аметист", "Amethyst"),
        Map.entry("Удар: Щелчок", "Hit: Click"), Map.entry("Удар: Мягкий", "Hit: Soft"),
        Map.entry("Удар: Дзынь", "Hit: Ding"), Map.entry("Удар: Глухой", "Hit: Thud"),
        Map.entry("Удар: Хруст", "Hit: Crunch"), Map.entry("Удар: Капля", "Hit: Drop"),
        Map.entry("Удар: Клинок", "Hit: Blade"), Map.entry("Удар: Дерево", "Hit: Wood"),
        Map.entry("Удар: Пиксель", "Hit: Pixel"), Map.entry("Удар: Стекло", "Hit: Glass"),
        Map.entry("Удар: Панч", "Hit: Punch"), Map.entry("Удар: Сталь+", "Hit: Steel+"),
        Map.entry("Удар: Поп", "Hit: Pop"), Map.entry("Удар: Тяжёлый", "Hit: Heavy"),
        Map.entry("Удар: Крит", "Hit: Crit"),
        Map.entry("Убийство: Победа", "Kill: Victory"), Map.entry("Убийство: Колокол", "Kill: Bell"),
        Map.entry("Убийство: Монета", "Kill: Coin"), Map.entry("Убийство: Кристалл", "Kill: Crystal"),
        Map.entry("Убийство: Бас", "Kill: Bass"), Map.entry("Убийство: Уровень", "Kill: Level"),
        Map.entry("Убийство: Взрыв", "Kill: Blast"), Map.entry("Убийство: Аркада", "Kill: Arcade"),
        Map.entry("Убийство: Аккорд", "Kill: Chord"), Map.entry("Убийство: Сталь", "Kill: Steel"),
        Map.entry("Убийство: Арфа", "Kill: Harp"), Map.entry("Убийство: Гром", "Kill: Thunder"),
        Map.entry("Убийство: Триумф", "Kill: Triumph"), Map.entry("Убийство: Искры", "Kill: Sparks"),
        Map.entry("Убийство: Ретро", "Kill: Retro"),
        Map.entry("Нож", "Knife"), Map.entry("Мачете", "Machete"), Map.entry("Катана", "Katana"),
        Map.entry("Коготь", "Claw"), Map.entry("Молот", "Hammer"), Map.entry("Тесак", "Cleaver"),
        Map.entry("Секира", "Battleaxe"), Map.entry("Дубина", "Club"),
        Map.entry("По материалу", "By Material"), Map.entry("Обсидиан", "Obsidian"),
        Map.entry("Кровь", "Blood"), Map.entry("Мороз", "Frost"), Map.entry("Тень", "Shadow"),
        Map.entry("Тёмно-красный", "Dark Red"), Map.entry("Огненный", "Fire"), Map.entry("Рубиновый", "Ruby"),
        Map.entry("Ночной", "Night"), Map.entry("Призрак", "Ghost"), Map.entry("Кровавый", "Blood"),
        Map.entry("Бездна", "Abyss"), Map.entry("Морская волна", "Sea Wave"),
        Map.entry("Неоновый робот", "Neon Robot"), Map.entry("Лавовый голем", "Lava Golem"),
        Map.entry("Из файла", "From File"), Map.entry("Растянутая", "Wide"), Map.entry("Длинная", "Tall"),
        Map.entry("Малыш", "Tiny"), Map.entry("Плоская", "Flat"),
        Map.entry("Око", "Eye"), Map.entry("Руны", "Runes"), Map.entry("Портал", "Portal"),
        Map.entry("Затмение", "Eclipse"), Map.entry("Глаз дракона", "Dragon Eye"),
        Map.entry("Ночной лес", "Night Forest"), Map.entry("Печать", "Sigil"),
        Map.entry("Ангел", "Angel"), Map.entry("Демон", "Demon"), Map.entry("Бабочка", "Butterfly"),
        Map.entry("Фея", "Fairy"), Map.entry("Кристалл", "Crystal"), Map.entry("Пламя", "Flame"),
        Map.entry("Серафим", "Seraph"), Map.entry("Морфо", "Morpho"), Map.entry("Виверна", "Wyvern"),
        Map.entry("Костяные", "Bone"), Map.entry("Клинки", "Blades"), Map.entry("Пиксельные", "Pixel"),
        Map.entry("Стрекоза", "Dragonfly"), Map.entry("Механические", "Mech"), Map.entry("Феникс", "Phoenix"),
        Map.entry("Щупальца", "Tendrils"), Map.entry("Молнии", "Lightning"), Map.entry("Лунные", "Lunar"),
        Map.entry("Ангельский", "Angelic"), Map.entry("Радуга", "Rainbow"), Map.entry("Огонь", "Fire"),
        Map.entry("Лёд", "Ice"), Map.entry("Тьма", "Dark"),
        Map.entry("Плавный взмах", "Smooth Flap"), Map.entry("Быстрый трепет", "Fast Flutter"),
        Map.entry("Дыхание", "Breathing"), Map.entry("Замерли", "Still"),
        Map.entry("Лента", "Ribbon"), Map.entry("Двойная", "Double"), Map.entry("Волна", "Wave"),
        Map.entry("ДНК", "DNA"), Map.entry("Молния", "Lightning"), Map.entry("Кометы", "Comets"),
        Map.entry("Тройная", "Triple"), Map.entry("Пунктир", "Dashed"), Map.entry("Фантомы", "Phantoms"),
        Map.entry("Сферы", "Orbs"), Map.entry("Энерголиния", "Energy Line"), Map.entry("Градиент", "Gradient"),
        Map.entry("Сфера", "Sphere"), Map.entry("Орбиты", "Orbits"), Map.entry("Вспышка", "Flash"),
        Map.entry("Спираль", "Spiral"), Map.entry("Взрыв", "Blast"), Map.entry("Разлом", "Rift"), Map.entry("Шторм", "Storm"),
        Map.entry("Вихрь душ", "Soul Vortex"), Map.entry("Снег", "Snow"),
        Map.entry("Корона света", "Crown of Light"), Map.entry("Орбита", "Orbit"),
        Map.entry("Коническая", "Conical"), Map.entry("Ведьмина", "Witch"), Map.entry("Корона", "Crown"),
        Map.entry("Классика", "Classic"), Map.entry("Точка", "Dot"), Map.entry("Снайпер", "Sniper"),
        Map.entry("Кольцо", "Ring"), Map.entry("Крупный", "Large"), Map.entry("Крест", "Cross"),
        Map.entry("Круг", "Circle"), Map.entry("Крест+точка", "Cross+Dot"),
        Map.entry("Зелёный", "Green"), Map.entry("Красный", "Red"),
        Map.entry("Свой у рисунка", "Art Default"), Map.entry("Оранжевый", "Orange"),
        Map.entry("Золото", "Gold"), Map.entry("Синий", "Blue"),
        Map.entry("Ванильный", "Vanilla"), Map.entry("Паутина", "Web"), Map.entry("Стекло", "Glass"),
        Map.entry("Пиксели", "Pixels"), Map.entry("Галактика", "Galaxy"), Map.entry("Кристаллы", "Crystals"),
        Map.entry("Волны", "Waves"), Map.entry("Минимал", "Minimal"),
        Map.entry("Число", "Number"), Map.entry("Полоска", "Bar"),
        Map.entry("Стандарт", "Default"),
        Map.entry("Белое стекло", "White Glass"), Map.entry("Ледяное озеро", "Ice Lake"),
        Map.entry("Дымчатый синий", "Smoky Blue"), Map.entry("Сиреневый туман", "Lilac Mist"),
        Map.entry("Зимний закат", "Winter Sunset"), Map.entry("Аквамарин", "Aquamarine"),
        Map.entry("Вишнёвый сад", "Cherry Blossom"), Map.entry("Мята", "Mint"),
        Map.entry("Средний", "Medium"), Map.entry("Сильный", "Strong"), Map.entry("Максимум", "Maximum"),
        Map.entry("Красиво", "Beautiful"), Map.entry("Эстетик", "Aesthetic"), Map.entry("Лаванда и лёд", "Lavender Ice"), Map.entry("PvP / Дуэли", "PvP / Duels"), Map.entry("Слабый ПК", "Low-end PC"),
        Map.entry("Двойная волна", "Double Wave"), Map.entry("Линия", "Line"), Map.entry("Частицы", "Particles"),
        Map.entry("Кольца", "Rings"), Map.entry("Фонтан искр", "Spark Fountain"), Map.entry("Мягкий", "Soft"),
        Map.entry("ЕСТЬ", "SAVED"), Map.entry("ПУСТО", "EMPTY"), Map.entry("ЛКМ", "CLICK"),
        Map.entry("СКОПИРОВАНО", "COPIED"), Map.entry("ОШИБКА", "ERROR"),
        Map.entry("НЕ НАСТРОЙКИ", "NOT SETTINGS"), Map.entry("ЗАГРУЖЕНО", "LOADED"),
        Map.entry("Латы", "Plate"), Map.entry("Ламелляр", "Lamellar"), Map.entry("Кольчуга", "Chainmail"),
        Map.entry("Чешуя", "Scale"), Map.entry("Легионер", "Legion"), Map.entry("Кираса", "Cuirass"),
        Map.entry("Мечи", "Swords"), Map.entry("Броня", "Armor"), Map.entry("Предметы", "Items"),
        Map.entry("Блоки", "Blocks"), Map.entry("Худ", "HUD"), Map.entry("Инвентари", "Inventories"),
        Map.entry("Тотем", "Totem"), Map.entry("Звуки", "Sounds"),
        Map.entry("Выбрать", "Select"), Map.entry("ОТКРЫТЬ", "OPEN"), Map.entry("СБРОС", "RESET"),
        Map.entry("Ледяной неон", "Ice Neon"), Map.entry("Рубин", "Ruby"),
        Map.entry("Золотой закат", "Golden Sunset"), Map.entry("Белый призрак", "White Ghost"),
        Map.entry("Киберпанк", "Cyberpunk"), Map.entry("Радужный перелив", "Rainbow Flow"),
        Map.entry("Неоновая бирюза", "Neon Turquoise"), Map.entry("Кровавая сталь", "Blood Steel"));

    public static boolean russian = true;

    private static Map<String, String[]> texts;

    private static String[] text(String key) {
        if (texts == null) {
            texts = new java.util.HashMap<>();
            try (java.io.InputStream in = Lang.class.getResourceAsStream("/assets/armorhud/texts_ru.txt")) {
                if (in != null) {
                    for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                        String[] part = line.split("\\|", -1);
                        if (!line.startsWith("#") && part.length == 4) {
                            texts.put(part[0], part);
                        }
                    }
                }
            } catch (java.io.IOException e) {
                e.printStackTrace();
            }
        }
        return texts.get(key);
    }

    /** Английское имя для ключей модулей: не зависит от выбранного языка. */
    public static String en(String value) {
        return EN.getOrDefault(value, value);
    }

    /** Строка для экрана на выбранном языке. */
    public static String tr(String value) {
        if (!russian) {
            return EN.getOrDefault(value, value);
        }
        String[] found = text(value);
        if (found != null) {
            return found[1];
        }
        if (value.startsWith("Model: ")) {
            return "Модель: " + tr(value.substring(7));
        }
        if (value.startsWith("SwingAnimation: ")) {
            return "Взмах: " + tr(value.substring(16));
        }
        if (value.endsWith(" Pack")) {
            return "Пак " + value.substring(0, value.length() - 5);
        }
        if (value.endsWith(" blocks")) {
            return value.substring(0, value.length() - 7) + " бл.";
        }
        if (value.endsWith(" ms")) {
            return value.substring(0, value.length() - 3) + " мс";
        }
        return value;
    }

    /** Подсказка при наведении; info — английская подпись модуля. */
    public static String tip(String name, String info) {
        String[] found = text(name);
        if (found == null) {
            return russian ? "" : info;
        }
        if (russian) {
            return found[2];
        }
        return found[3].isEmpty() ? info : found[3];
    }
}
