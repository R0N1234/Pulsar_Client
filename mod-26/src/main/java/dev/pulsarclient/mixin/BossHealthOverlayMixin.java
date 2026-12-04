package dev.pulsarclient.mixin;

import dev.pulsarclient.mods.BarraChefe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Barra de Chefe ligada: a barra do jogo não é desenhada (o HUD do Pulsar desenha no lugar escolhido). */
@Mixin(BossHealthOverlay.class)
public class BossHealthOverlayMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void pulsar$esconder(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (BarraChefe.ativa()) ci.cancel();
    }
}
