package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.VisuaisSimples;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Supernova: o mapa de luz sai como se você tivesse visão noturna e brilho no máximo. */
@Mixin(LightmapRenderStateExtractor.class)
public class LightmapMixin {
    @Inject(method = "extract", at = @At("TAIL"))
    private void pulsar$supernova(LightmapRenderState state, float partial, CallbackInfo ci) {
        if (!PulsarClient.ativo(VisuaisSimples.Supernova.class)) return;
        state.nightVisionEffectIntensity = 1f;
        state.nightVisionColor = LightmapRenderStateExtractor.WHITE;
        state.brightness = 1f;
        state.darknessEffectScale = 0f;
        state.needsUpdate = true;
    }
}
