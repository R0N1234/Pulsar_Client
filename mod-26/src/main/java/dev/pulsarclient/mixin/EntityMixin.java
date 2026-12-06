package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.OrbitaLivre;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Órbita Livre: o mouse gira a câmera e o personagem fica parado (para o servidor ele nunca virou). */
@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void pulsar$orbita(double dx, double dy, CallbackInfo ci) {
        if ((Object) this != Minecraft.getInstance().player) return;
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        OrbitaLivre o = p.mod(OrbitaLivre.class);
        if (o == null || !o.active()) return;
        o.girar(dx, dy);
        ci.cancel();
    }
}
