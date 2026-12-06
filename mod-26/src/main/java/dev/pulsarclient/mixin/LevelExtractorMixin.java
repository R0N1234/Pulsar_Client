package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.Contorno;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Contorno ligado: o contorno preto do jogo sai e fica só o do Pulsar (desenhado pelo mod com a cor escolhida). */
@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {
    @Inject(method = "extractBlockOutline", at = @At("HEAD"), cancellable = true)
    private void pulsar$contorno(Camera camera, LevelRenderState state, CallbackInfo ci) {
        if (PulsarClient.ativo(Contorno.class)) ci.cancel();
    }
}
