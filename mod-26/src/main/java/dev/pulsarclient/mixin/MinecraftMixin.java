package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void pulsar$tickInicio(CallbackInfo ci) {
        PulsarClient p = PulsarClient.get();
        if (p != null) p.tickInicio();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void pulsar$tick(CallbackInfo ci) {
        PulsarClient p = PulsarClient.get();
        if (p != null) p.tick();
    }
}
