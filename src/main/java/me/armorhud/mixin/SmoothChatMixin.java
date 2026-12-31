package me.armorhud.mixin;

import me.armorhud.SmoothUi;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Плавный выезд новых сообщений и инерционная прокрутка чата. */
@Mixin(ChatHud.class)
public abstract class SmoothChatMixin {
    @Shadow
    private int scrolledLines;

    @Shadow
    private int getLineHeight() {
        throw new AssertionError();
    }

    @Shadow
    public abstract double getChatScale();

    private static final String ADD = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V";
    private static final String RENDER = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V";

    @org.spongepowered.asm.mixin.Unique
    private int armorhud$before;

    @Inject(method = ADD, at = @At("HEAD"))
    private void armorhud$addStart(Text message, MessageSignatureData signature, MessageIndicator indicator, CallbackInfo ci) {
        SmoothUi.messageStart();
    }

    @ModifyArg(method = "addVisibleMessage", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/hud/ChatHudLine$Visible;<init>(ILnet/minecraft/text/OrderedText;Lnet/minecraft/client/gui/hud/MessageIndicator;Z)V"))
    private OrderedText armorhud$line(OrderedText text) {
        SmoothUi.line(text);
        return text;
    }

    @Inject(method = ADD, at = @At("TAIL"))
    private void armorhud$addEnd(Text message, MessageSignatureData signature, MessageIndicator indicator, CallbackInfo ci) {
        SmoothUi.messageEnd(scrolledLines == 0, (float) (getLineHeight() * getChatScale()));
    }

    @Inject(method = "scroll", at = @At("HEAD"))
    private void armorhud$scrollStart(int lines, CallbackInfo ci) {
        armorhud$before = scrolledLines;
    }

    @Inject(method = "scroll", at = @At("TAIL"))
    private void armorhud$scrollEnd(int lines, CallbackInfo ci) {
        if (!SmoothUi.collecting && SmoothUi.chat) {
            SmoothUi.slide((float) ((armorhud$before - scrolledLines) * getLineHeight() * getChatScale()));
        }
    }

    @Inject(method = RENDER, at = @At("HEAD"))
    private void armorhud$renderStart(DrawContext context, TextRenderer font, int ticks, int mouseX, int mouseY,
            boolean focused, boolean interactable, CallbackInfo ci) {
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(0f, SmoothUi.chatOffset());
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void armorhud$renderEnd(DrawContext context, TextRenderer font, int ticks, int mouseX, int mouseY,
            boolean focused, boolean interactable, CallbackInfo ci) {
        context.getMatrices().popMatrix();
    }
}
