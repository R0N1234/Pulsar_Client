package dev.pulsarclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Ajudas pequenas para mexer nas teclas do jogo como a pessoa faria, sem deixar nada preso. */
public final class Jogo {
    private Jogo() {}

    /** A tecla está fisicamente apertada agora (teclado ou mouse), independente do que o jogo acha. */
    public static boolean fisica(KeyMapping k) {
        Minecraft mc = Minecraft.getInstance();
        if (k.isUnbound()) return false;
        InputConstants.Key key = InputConstants.getKey(k.saveString());
        long janela = mc.getWindow().handle();
        if (key.getType() == InputConstants.Type.MOUSE) return GLFW.glfwGetMouseButton(janela, key.getValue()) == GLFW.GLFW_PRESS;
        if (key.getType() == InputConstants.Type.KEYSYM) return InputConstants.isKeyDown(mc.getWindow(), key.getValue());
        return false;
    }

    /** Segura a tecla e conta um clique (o jogo age no mesmo tick, como um clique de verdade). */
    public static void clicar(KeyMapping k) {
        k.setDown(true);
        KeyMapping.click(InputConstants.getKey(k.saveString()));
    }

    /** Devolve à tecla o estado real dela. */
    public static void soltar(KeyMapping k) {
        k.setDown(fisica(k));
    }

    public static void avisoNaBarra(String texto) {
        Minecraft.getInstance().gui.hud.setOverlayMessage(Component.literal(texto), false);
    }

    public static void chat(String texto) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.gui.hud.getChat().addClientSystemMessage(Component.literal(texto));
    }
}
