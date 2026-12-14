package net.tearpelato.craftcorelib.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.tearpelato.craftcorelib.api.event.screen.ScreenRenderEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(AbstractContainerScreen.class)
public class ScreenMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;disableDepthTest()V", ordinal = 0), locals = LocalCapture.CAPTURE_FAILHARD)
    private void craftcorelib$afterDrawBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci, int i, int j) {
        ScreenRenderEvent.AFTER_RENDER_BACKGROUND.post().render((AbstractContainerScreen<?>) (Object) this,guiGraphics,mouseX,mouseY);
    }
}
