package me.armorhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

/**
 * Точка входа мода. Здесь только подключаются части мода,
 * вся логика лежит в отдельных файлах.
 */
public class ArmorHud implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Сначала читаем сохранённые настройки.
        Config.load();
        me.armorhud.core.VisualCore.init();

        // Папка музыки создаётся при запуске игры.
        Music.init();

        // Клавиши и частицы при ударе.
        KeyBinds.register();
        HitParticles.register();
        Lines.register();
        HudTweaks.register();
        Hotbar.register();
        GlassBars.register();
        Packs.register();

        // Заменяем ванильный прицел своим (если он включён в меню).
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, counter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            boolean firstPerson = client.options.getPerspective().isFirstPerson();

            if (Extras.crosshair && firstPerson) {
                if (!client.options.hudHidden) {
                    Crosshair.draw(context);
                    Crosshair.drawCooldown(context, client);
                }
            } else {
                vanilla.render(context, counter);
            }
        });

        // Наш HUD рисуется поверх остальных элементов.
        HudElementRegistry.addLast(Identifier.of("armorhud", "target_esp"), TargetMarker::hud);
        HudElementRegistry.addLast(Identifier.of("armorhud", "damage_numbers"), DamageNumbers::hud);
        HudElementRegistry.addLast(Identifier.of("armorhud", "armor"), HudRenderer::render);
        HudElementRegistry.addLast(Identifier.of("armorhud", "inventory"), InventoryPanel::render);
    }
}
