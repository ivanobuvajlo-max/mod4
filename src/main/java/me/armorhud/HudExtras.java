package me.armorhud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Насыщение, лог подобранных предметов и кулдауны. */
public class HudExtras {
    public static boolean saturation = false;
    public static boolean pickups = false;
    public static boolean cooldowns = false;

    private static final long LOG_LIFE = 3_000;
    private static final int LOG_MAX = 5;

    private static final class Entry {
        final String name;
        int count;
        long time;
        int shown = -1;
        String text;

        Entry(String name) {
            this.name = name;
        }
    }

    private static final List<Entry> LOG = new ArrayList<>();
    private static Map<Item, Integer> last;
    private static Map<Item, Integer> spare = new HashMap<>();
    private static Object lastWorld;

    /** Раз в тик: сравнивает инвентарь с прошлым. */
    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null || client.player.isDead() || !pickups) {
            last = null;
            LOG.clear();
            return;
        }
        Map<Item, Integer> now = spare;
        now.clear();
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                now.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }
        // С открытым окном предметы перекладывают, это не подбор.
        if (last != null && lastWorld == client.world && client.currentScreen == null) {
            now.forEach((item, count) -> {
                int added = count - last.getOrDefault(item, 0);
                if (added > 0) {
                    add(item.getName().getString(), added);
                }
            });
        }
        spare = last != null ? last : new HashMap<>();
        last = now;
        lastWorld = client.world;
    }

    private static void add(String name, int count) {
        long now = System.currentTimeMillis();
        LOG.removeIf(entry -> now - entry.time > LOG_LIFE);
        Entry found = null;
        for (Entry entry : LOG) {
            if (entry.name.equals(name)) {
                found = entry;
                break;
            }
        }
        if (found == null) {
            found = new Entry(name);
        } else {
            LOG.remove(found);
        }
        found.count += count;
        found.time = now;
        LOG.add(found);
        if (LOG.size() > LOG_MAX) {
            LOG.remove(0);
        }
    }

    public static void draw(DrawContext context, MinecraftClient client) {
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        if (saturation) {
            drawSaturation(context, client, width, height);
        }
        if (pickups) {
            long now = System.currentTimeMillis();
            LOG.removeIf(entry -> now - entry.time > LOG_LIFE);
            int y = height / 2 - 10;
            for (Entry entry : LOG) {
                if (entry.shown != entry.count) {
                    entry.shown = entry.count;
                    entry.text = "+" + entry.count + " " + entry.name;
                }
                String text = entry.text;
                Txt.draw(context, Fonts.of(context), text,
                    width - Txt.width(Fonts.get(), text) - 6, y, 0xFF9DFFCB);
                y += 11;
            }
        }
        if (cooldowns) {
            drawCooldowns(context, client, width, height);
        }
    }

    private static final Memo SATURATION = new Memo();

    /** Строка справа над полоской голода. */
    private static void drawSaturation(DrawContext context, MinecraftClient client, int width, int height) {
        int level = Math.round(client.player.getHungerManager().getSaturationLevel() * 10);
        FoodComponent food = client.player.getMainHandStack().get(DataComponentTypes.FOOD);
        if (food == null) {
            food = client.player.getOffHandStack().get(DataComponentTypes.FOOD);
        }
        long meal = food == null ? -1 : (long) food.nutrition() << 32 | Math.round(food.saturation() * 10);
        if (SATURATION.stale(level, meal)) {
            SATURATION.text = "Насыщ. " + level / 10f;
            if (food != null) {
                SATURATION.text += " | еда: +" + food.nutrition() + " / +" + Math.round(food.saturation() * 10) / 10f;
            }
        }
        String text = SATURATION.text;
        Txt.draw(context, Fonts.of(context), text,
            width / 2 + 91 - Txt.width(Fonts.get(), text), height - 60, 0xFFFFCC33);
    }

    private static final Item[] ITEMS = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.SHIELD, Items.WIND_CHARGE, Items.GOAT_HORN};
    private static final ItemStack[] STACKS = new ItemStack[5];
    private static final List<ItemStack> ACTIVE = new ArrayList<>(5);
    private static final int[] LEFT = new int[5];
    private static final Memo[] PERCENT = {new Memo(), new Memo(), new Memo(), new Memo(), new Memo()};

    private static void drawCooldowns(DrawContext context, MinecraftClient client, int width, int height) {
        Item[] items = ITEMS;
        ACTIVE.clear();
        for (int i = 0; i < items.length; i++) {
            if (STACKS[i] == null) {
                STACKS[i] = new ItemStack(items[i]);
            }
            float progress = client.player.getItemCooldownManager().getCooldownProgress(STACKS[i], 0f);
            if (progress > 0f) {
                LEFT[ACTIVE.size()] = (int) Math.ceil(progress * 100);
                ACTIVE.add(STACKS[i]);
            }
        }
        int x = width / 2 - ACTIVE.size() * 12;
        if (TargetCard.enabled) { // справа внизу от прицела стоит карточка цели
            x = Math.min(x, width / 2 + 22 - ACTIVE.size() * 24);
        }
        int y = height / 2 + 22;
        for (int i = 0; i < ACTIVE.size(); i++) {
            context.drawItem(ACTIVE.get(i), x + 4, y);
            if (PERCENT[i].stale(LEFT[i])) {
                PERCENT[i].text = LEFT[i] + "%";
            }
            String text = PERCENT[i].text;
            Txt.draw(context, Fonts.of(context), text,
                x + 12 - Txt.width(Fonts.get(), text) / 2, y + 18, 0xFFFFFFFF);
            x += 24;
        }
    }

    static void forgetWorld() {
        lastWorld = null;
        last = null;
        LOG.clear();
    }
}
