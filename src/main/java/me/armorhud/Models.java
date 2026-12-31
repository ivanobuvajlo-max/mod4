package me.armorhud;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

/** Свои модели оружия в руке от первого лица. Меняется только картинка у тебя, предмет тот же. */
public class Models {
    public static final String[] KINDS = {"Меч", "Кирка", "Топор", "Булава"};
    public static final String[][] NAMES = {
        {"Обычный", "Нож", "Мачете", "Катана"},
        {"Обычная", "Коготь", "Молот"},
        {"Обычный", "Тесак", "Секира"},
        {"Обычная", "Дубина", "Молот"}
    };
    private static final String[][] IDS = {
        {"", "knife", "machete", "katana"},
        {"", "claw", "hammer"},
        {"", "cleaver", "battleaxe"},
        {"", "club", "hammer"}
    };
    public static final int[] chosen = new int[KINDS.length];
    public static final String[] SKIN_NAMES = {"По материалу", "Обсидиан", "Кровь", "Мороз", "Тень"};
    private static final String[] SKINS = {"", "obsidian", "blood", "frost", "shadow"};
    public static int skin = 0;

    // PvP-мечи: порядок совпадает с файлами pvp_01..pvp_10.
    public static final String[] PVP_NAMES = {"Выкл", "Тёмно-красный", "Огненный", "Рубиновый", "Аметист", "Ночной", "Изумруд", "Призрак", "Кровавый", "Бездна", "Морская волна"};
    private static final int[] PVP_COLORS = {0, 0x8A0A14, 0xF07028, 0xC01C2C, 0x9050E0, 0x3860D8, 0x20B868, 0xC0D0F0, 0xE01830, 0xA040E8, 0x18C8C0};
    public static int pvp = 1;

    /** Цвет следа под выбранный PvP-меч, -1 если он выключен. */
    public static int pvpColor() {
        return pvp > 0 ? PVP_COLORS[pvp] : -1;
    }

    // Две записи: основная и вторая рука.
    private static final ItemStack[] SEEN = new ItemStack[2], MADE = new ItemStack[2];
    private static final int[] KEY = new int[2];
    private static int slot;

    /** Раньше каждый кадр копировал предмет и разбирал его имя; теперь только после изменения. */
    public static ItemStack apply(ItemStack stack) {
        if (stack.isEmpty()) {
            return stack;
        }
        int key = pvp + 16 * (skin + 8 * (chosen[0] + 8 * (chosen[1] + 8 * (chosen[2] + 8 * chosen[3]))));
        for (int i = 0; i < 2; i++) {
            if (SEEN[i] != null && KEY[i] == key && ItemStack.areEqual(SEEN[i], stack)) {
                return MADE[i];
            }
        }
        ItemStack made = build(stack);
        if (made != stack) {
            SEEN[slot] = stack.copy();
            MADE[slot] = made;
            KEY[slot] = key;
            slot ^= 1;
        }
        return made;
    }

    private static ItemStack build(ItemStack stack) {
        int kind;
        if (stack.isIn(ItemTags.SWORDS)) {
            kind = 0;
        } else if (stack.isIn(ItemTags.PICKAXES)) {
            kind = 1;
        } else if (stack.isIn(ItemTags.AXES)) {
            kind = 2;
        } else if (Registries.ITEM.getId(stack.getItem()).getPath().equals("mace")) {
            kind = 3;
        } else {
            return stack;
        }
        if (kind == 0 && pvp > 0) {
            ItemStack sword = stack.copy();
            sword.set(DataComponentTypes.ITEM_MODEL,
                Identifier.of("armorhud", (pvp < 10 ? "pvp_0" : "pvp_") + pvp));
            return sword;
        }
        if (chosen[kind] == 0) {
            return stack;
        }
        // Материал берём из названия: diamond_sword -> diamond.
        String material = Registries.ITEM.getId(stack.getItem()).getPath().split("_")[0];
        if (kind == 3) {
            material = "netherite";
        } else if (!"wooden stone copper iron golden diamond netherite".contains(material)) {
            return stack; // предметы из других модов не трогаем
        }
        if (skin > 0) {
            material = SKINS[skin];
        }
        ItemStack look = stack.copy();
        look.set(DataComponentTypes.ITEM_MODEL,
            Identifier.of("armorhud", IDS[kind][chosen[kind]] + "_" + material));
        return look;
    }
}
