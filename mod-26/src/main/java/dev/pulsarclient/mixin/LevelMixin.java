package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.VisuaisSimples;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Atmosfera: sem chuva nem trovão no mundo do cliente (o servidor não fica sabendo). */
@Mixin(Level.class)
public abstract class LevelMixin {
    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
    private void pulsar$chuva(float partial, CallbackInfoReturnable<Float> cir) {
        if (semChuva()) cir.setReturnValue(0f);
    }

    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
    private void pulsar$trovao(float partial, CallbackInfoReturnable<Float> cir) {
        if (semChuva()) cir.setReturnValue(0f);
    }

    private boolean semChuva() {
        if (!((Level) (Object) this).isClientSide()) return false;
        PulsarClient p = PulsarClient.get();
        if (p == null || !PulsarClient.ativo(VisuaisSimples.Atmosfera.class)) return false;
        return p.mod(VisuaisSimples.Atmosfera.class).semChuva();
    }
}
