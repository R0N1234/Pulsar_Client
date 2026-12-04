package dev.pulsarclient.mixin;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.Inventario;
import dev.pulsarclient.mods.KitPvp;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inventário (travas e proteção contra drop) e Kit PvP dentro das telas de inventário e baú. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
    @Shadow protected Slot hoveredSlot;
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow @Final protected AbstractContainerMenu menu;

    private boolean pulsar$criativo() {
        return (Object) this instanceof CreativeModeInventoryScreen;
    }

    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void pulsar$clique(Slot slot, int slotId, int botao, ContainerInput input, CallbackInfo ci) {
        if (pulsar$criativo()) return;
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        Inventario inv = p.mod(Inventario.class);
        if (inv != null && !p.quebrado(inv) && inv.barrarClique(slot, slotId, botao, input)) ci.cancel();
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void pulsar$tecla(KeyEvent e, CallbackInfoReturnable<Boolean> cir) {
        if (pulsar$criativo()) return;
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        Inventario inv = p.mod(Inventario.class);
        if (inv != null && !p.quebrado(inv) && inv.teclaNaTela(e, hoveredSlot)) cir.setReturnValue(true);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void pulsar$kitClique(MouseButtonEvent e, boolean duplo, CallbackInfoReturnable<Boolean> cir) {
        if (pulsar$criativo() || e.button() != 1) return;
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        KitPvp kit = p.mod(KitPvp.class);
        if (kit != null && !p.quebrado(kit) && kit.apertou((AbstractContainerScreen<?>) (Object) this, hoveredSlot)) cir.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void pulsar$kitSoltou(MouseButtonEvent e, CallbackInfoReturnable<Boolean> cir) {
        if (pulsar$criativo() || e.button() != 1) return;
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        KitPvp kit = p.mod(KitPvp.class);
        if (kit != null && kit.soltou()) cir.setReturnValue(true);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void pulsar$desenho(GuiGraphicsExtractor g, int mx, int my, float partial, CallbackInfo ci) {
        if (pulsar$criativo()) return;
        PulsarClient p = PulsarClient.get();
        if (p == null) return;
        Inventario inv = p.mod(Inventario.class);
        if (inv != null && !p.quebrado(inv)) inv.desenharTravas(g, menu.slots, leftPos, topPos);
        KitPvp kit = p.mod(KitPvp.class);
        if (kit != null && !p.quebrado(kit)) kit.desenharNaTela((AbstractContainerScreen<?>) (Object) this, g, leftPos, topPos);
    }
}
