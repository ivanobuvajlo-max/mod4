package me.armorhud.mixin;

import me.armorhud.FriendsScreen;
import me.armorhud.MainMenuScreen;
import me.armorhud.MenuScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Пружинное открытие у обычных меню (пауза, настройки, выбор мира). */
@Mixin(Screen.class)
public class OpenAnimMixin {
    @Unique private long armorhud$openedAt;

    @Unique private boolean armorhud$skip() {
        Object screen = this;
        return screen instanceof MenuScreen || screen instanceof MainMenuScreen
            || screen instanceof FriendsScreen
            || screen instanceof net.minecraft.client.gui.screen.ChatScreen || screen instanceof HandledScreen<?>;
    }

    @Inject(method = "renderWithTooltip", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screen/Screen;render(Lnet/minecraft/client/gui/DrawContext;IIF)V"))
    private void armorhud$push(DrawContext c, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (armorhud$skip()) return;
        if (armorhud$openedAt == 0) armorhud$openedAt = System.currentTimeMillis();
        float t = Math.min(1f, (System.currentTimeMillis() - armorhud$openedAt) / 420f);
        float spring = t >= 1f ? 1f : 1f - (float) (Math.exp(-7.0 * t) * Math.cos(10.0 * t));
        float scale = 0.85f + 0.15f * spring;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(w / 2f, h / 2f);
        c.getMatrices().scale(scale, scale);
        c.getMatrices().translate(-w / 2f, -h / 2f);
    }

    @Inject(method = "renderWithTooltip", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screen/Screen;render(Lnet/minecraft/client/gui/DrawContext;IIF)V",
        shift = At.Shift.AFTER))
    private void armorhud$pop(DrawContext c, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!armorhud$skip()) c.getMatrices().popMatrix();
    }
}
