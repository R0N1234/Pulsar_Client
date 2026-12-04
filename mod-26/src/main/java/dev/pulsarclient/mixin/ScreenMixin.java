package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.Inventario;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inventário com "esconder os efeitos": a lista de efeitos ao lado do inventário some. */
@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "showsActiveEffects", at = @At("HEAD"), cancellable = true)
    private void pulsar$semEfeitos(CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof AbstractContainerScreen<?>)) return;
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        Inventario inv = p.mod(Inventario.class);
        if (inv != null && inv.escondeEfeitos()) cir.setReturnValue(false);
    }
}
