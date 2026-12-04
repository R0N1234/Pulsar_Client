package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Desenho no mundo (caixas, nomes, contagem da TNT): na 26.2 isso vai pelos "gizmos" do jogo, coletados a cada quadro
 * enquanto o mundo é montado. O DebugRenderer.emitGizmos roda sempre nessa hora (com ou sem F3), então os mods
 * do Pulsar entram logo depois dele.
 */
@Mixin(DebugRenderer.class)
public class DebugRendererMixin {
    @Inject(method = "emitGizmos", at = @At("TAIL"))
    private void pulsar$mundo(Frustum frustum, double x, double y, double z, float partial, CallbackInfo ci) {
        PulsarClient p = PulsarClient.get();
        if (p != null) p.mundo(partial);
    }
}
