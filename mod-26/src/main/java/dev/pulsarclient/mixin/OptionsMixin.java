package dev.pulsarclient.mixin;

import dev.pulsarclient.Teclas;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Põe as teclas do Pulsar em Opções > Controles antes do options.txt ser lido (assim elas ficam salvas lá). */
@Mixin(Options.class)
public class OptionsMixin {
    @Mutable @Final @Shadow public KeyMapping[] keyMappings;

    @Inject(method = "load", at = @At("HEAD"))
    private void pulsar$teclas(CallbackInfo ci) {
        keyMappings = Teclas.juntar(keyMappings);
    }
}
