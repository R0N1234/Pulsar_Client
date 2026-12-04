package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.OrbitaLivre;
import dev.pulsarclient.mods.Telescopio;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void pulsar$zoom(float partial, CallbackInfoReturnable<Float> cir) {
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        Telescopio t = p.mod(Telescopio.class);
        if (t != null && !p.quebrado(t)) cir.setReturnValue(t.fov(cir.getReturnValue()));
    }

    @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float pulsar$orbitaYaw(Entity e, float partial) {
        OrbitaLivre o = orbita(e);
        return o != null ? o.yaw() : e.getViewYRot(partial);
    }

    @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float pulsar$orbitaPitch(Entity e, float partial) {
        OrbitaLivre o = orbita(e);
        return o != null ? o.pitch() : e.getViewXRot(partial);
    }

    private static OrbitaLivre orbita(Entity e) {
        PulsarClient p = PulsarClient.get();
        if (p == null || e != Minecraft.getInstance().player) return null;
        OrbitaLivre o = p.mod(OrbitaLivre.class);
        return o != null && o.active() ? o : null;
    }
}
