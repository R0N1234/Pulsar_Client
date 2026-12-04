package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void pulsar$hud(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        PulsarClient p = PulsarClient.get();
        if (p != null) p.hud(g);
    }
}
