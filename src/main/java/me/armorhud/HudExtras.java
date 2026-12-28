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

        Entry(String name) {
            this.name = name;
        }
    }

    private static final List<Entry> LOG = new ArrayList<>();
    private static Map<Item, Integer> last;
    private static Object lastWorld;

    /** Раз в тик: сравнивает инвентарь с прошлым. */
    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null || client.player.isDead() || !pickups) {
            last = null;
            LOG.clear();
            return;
        }
        Map<Item, Integer> now = new HashMap<>();
        Map<Item, String> names = new HashMap<>();
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                now.merge(stack.getItem(), stack.getCount(), Integer::sum);
                names.put(stack.getItem(), stack.getItem().getName().getString());
            }
        }
        // С открытым окном предметы перекладывают, это не подбор.
        if (last != null && lastWorld == client.world && client.currentScreen == null) {
            now.forEach((item, count) -> {
                int added = count - last.getOrDefault(item, 0);
                if (added > 0) {
                    add(names.get(item), added);
                }
            });
        }
        last = now;
        lastWorld = client.world;
    }

    private static void add(String name, int count) {
        long now = System.currentTimeMillis();
        LOG.removeIf(entry -> now - entry.time > LOG_LIFE);
        Entry found = LOG.stream().filter(entry -> entry.name.equals(name)).findFirst().orElse(null);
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
                String text = "+" + entry.count + " " + entry.name;
                context.drawTextWithShadow(client.textRenderer, text,
                    width - client.textRenderer.getWidth(text) - 6, y, 0xFF9DFFCB);
                y += 11;
            }
        }
        if (cooldowns) {
            drawCooldowns(context, client, width, height);
        }
    }

    /** Строка справа над полоской голода. */
    private static void drawSaturation(DrawContext context, MinecraftClient client, int width, int height) {
        String text = "Насыщ. " + Math.round(client.player.getHungerManager().getSaturationLevel() * 10) / 10f;
        FoodComponent food = client.player.getMainHandStack().get(DataComponentTypes.FOOD);
        if (food == null) {
            food = client.player.getOffHandStack().get(DataComponentTypes.FOOD);
        }
        if (food != null) {
            text += " | еда: +" + food.nutrition() + " / +" + Math.round(food.saturation() * 10) / 10f;
        }
        context.drawTextWithShadow(client.textRenderer, text,
            width / 2 + 91 - client.textRenderer.getWidth(text), height - 60, 0xFFFFCC33);
    }

    private static void drawCooldowns(DrawContext context, MinecraftClient client, int width, int height) {
        Item[] items = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.SHIELD, Items.WIND_CHARGE, Items.GOAT_HORN};
        List<ItemStack> active = new ArrayList<>();
        List<Float> left = new ArrayList<>();
        for (Item item : items) {
            ItemStack stack = new ItemStack(item);
            float progress = client.player.getItemCooldownManager().getCooldownProgress(stack, 0f);
            if (progress > 0f) {
                active.add(stack);
                left.add(progress);
            }
        }
        int x = width / 2 - active.size() * 12;
        int y = height / 2 + 22;
        for (int i = 0; i < active.size(); i++) {
            context.drawItem(active.get(i), x + 4, y);
            String text = (int) Math.ceil(left.get(i) * 100) + "%";
            context.drawTextWithShadow(client.textRenderer, text,
                x + 12 - client.textRenderer.getWidth(text) / 2, y + 18, 0xFFFFFFFF);
            x += 24;
        }
    }
}
