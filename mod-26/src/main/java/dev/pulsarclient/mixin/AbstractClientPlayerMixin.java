package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.Propulsao;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Propulsão com "sem zoom": a tela não aproxima ao correr (nem com Velocidade); o zoom do arco continua. */
@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void pulsar$fov(boolean primeiraPessoa, float escala, CallbackInfoReturnable<Float> cir) {
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        Propulsao prop = p.mod(Propulsao.class);
        if (prop != null && !p.quebrado(prop)) cir.setReturnValue(prop.fovSemCorrida(cir.getReturnValue()));
    }
}
