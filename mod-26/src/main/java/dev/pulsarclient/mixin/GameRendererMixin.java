package dev.pulsarclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.VisuaisSimples;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void pulsar$semTremor(CameraRenderState state, PoseStack pose, CallbackInfo ci) {
        if (PulsarClient.ativo(VisuaisSimples.TremorDano.class)) ci.cancel();
    }
}
