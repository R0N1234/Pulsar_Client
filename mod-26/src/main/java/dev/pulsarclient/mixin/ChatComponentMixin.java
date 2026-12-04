package dev.pulsarclient.mixin;

import dev.pulsarclient.Entrada;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cada mensagem que entra no chat (do servidor, de jogadores e do próprio cliente) vai para os mods que leem o chat. */
@Mixin(ChatComponent.class)
public class ChatComponentMixin {
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V", at = @At("HEAD"))
    private void pulsar$chat(Component texto, MessageSignature assinatura, GuiMessageSource fonte, GuiMessageTag tag, CallbackInfo ci) {
        if (texto != null && fonte != GuiMessageSource.SYSTEM_CLIENT) Entrada.chat(texto.getString());
    }
}
