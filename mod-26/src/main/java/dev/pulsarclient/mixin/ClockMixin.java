package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.VisuaisSimples;
import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Atmosfera: hora do dia fixa no relógio do mundo normal, só no cliente. */
@Mixin(ClientClockManager.class)
public class ClockMixin {
    @Inject(method = "getTotalTicks", at = @At("RETURN"), cancellable = true)
    private void pulsar$hora(Holder<WorldClock> clock, CallbackInfoReturnable<Long> cir) {
        if (!PulsarClient.ativo(VisuaisSimples.Atmosfera.class) || !clock.is(WorldClocks.OVERWORLD)) return;
        long hora = PulsarClient.get().mod(VisuaisSimples.Atmosfera.class).hora();
        if (hora < 0) return;
        long total = cir.getReturnValue();
        cir.setReturnValue(Math.floorDiv(total, 24000L) * 24000L + hora);
    }
}
