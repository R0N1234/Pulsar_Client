package dev.pulsarclient.core;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Tela cheia sem borda: no lugar de Minecraft.toggleFullscreen (veja {@link GanchosTransformer}).
 *
 * A tela cheia do jogo troca o modo de vídeo do monitor (tela cheia exclusiva). Em alguns drivers
 * (visto numa AMD RX 6600 no Windows 11) essa troca falha com "Failed to set display mode (-2)", o LWJGL
 * destrói a janela e o contexto do OpenGL junto, e o jogo fecha logo depois com
 * "No OpenGL context found in the current thread". Isso acontece já ao abrir, se o options.txt tiver fullscreen:true.
 *
 * Aqui a tela cheia vira uma janela sem borda do tamanho do monitor: o modo de vídeo nunca muda, então
 * não tem como falhar desse jeito, e o Alt+Tab fica instantâneo. Se algo der errado, a janela volta ao normal
 * e o jogo continua aberto.
 */
public final class TelaCheia {
    private static final String SEM_BORDA = "org.lwjgl.opengl.Window.undecorated";

    private static Field fullscreen, tempLargura, tempAltura;
    private static Method resize, framebuffer;
    private static boolean pronto, falhou;

    private TelaCheia() {}

    /** Chamado no começo de Minecraft.toggleFullscreen. true = o Pulsar fez a troca e o método original não roda. */
    public static boolean alternar(Minecraft mc) {
        if (!preparar()) return false;
        boolean cheia = false;
        try {
            cheia = !fullscreen.getBoolean(mc);
            aplicar(mc, cheia);
            System.out.println("[Pulsar] Tela cheia " + (cheia ? "ligada (sem borda, " + mc.displayWidth + "x" + mc.displayHeight + ")" : "desligada"));
        } catch (Throwable t) {
            System.err.println("[Pulsar] Não deu para " + (cheia ? "ligar" : "desligar") + " a tela cheia, o jogo segue em janela: " + t);
            try {
                aplicar(mc, false);
            } catch (Throwable t2) {
                System.err.println("[Pulsar] Não deu nem para voltar à janela: " + t2);
            }
        }
        return true;
    }

    private static void aplicar(Minecraft mc, boolean cheia) throws Exception {
        fullscreen.setBoolean(mc, cheia);
        mc.gameSettings.fullScreen = cheia;
        // Nunca tela cheia exclusiva (é ela que troca o modo de vídeo e pode derrubar o contexto do OpenGL).
        if (Display.isFullscreen()) Display.setFullscreen(false);

        int w, h;
        if (cheia) {
            DisplayMode monitor = Display.getDesktopDisplayMode();
            w = monitor.getWidth();
            h = monitor.getHeight();
        } else {
            w = Math.max(1, tempLargura.getInt(mc));
            h = Math.max(1, tempAltura.getInt(mc));
        }
        // A borda é decidida quando o LWJGL recria a janela, e ele só recria se o tamanho mudar.
        // Borda, posição e "dá para redimensionar" entram antes, para a janela nova já nascer certa.
        System.setProperty(SEM_BORDA, String.valueOf(cheia));
        Display.setResizable(!cheia);
        if (cheia) Display.setLocation(0, 0);
        else Display.setLocation(-1, -1); // centralizada
        DisplayMode atual = Display.getDisplayMode();
        if (atual != null && atual.getWidth() == w && atual.getHeight() == h) {
            Display.setDisplayMode(new DisplayMode(w, Math.max(1, h - 1)));
        }
        Display.setDisplayMode(new DisplayMode(w, h));

        mc.displayWidth = w;
        mc.displayHeight = h;
        if (mc.currentScreen != null) resize.invoke(mc, w, h);
        else framebuffer.invoke(mc);
        Display.setVSyncEnabled(mc.gameSettings.enableVsync);
        Display.update();
    }

    private static boolean preparar() {
        if (pronto) return true;
        if (falhou) return false;
        try {
            fullscreen = campo("fullscreen", "field_71431_Q");
            tempLargura = campo("tempDisplayWidth", "field_71436_X");
            tempAltura = campo("tempDisplayHeight", "field_71435_Y");
            resize = metodo("resize", "func_71370_a", int.class, int.class);
            framebuffer = metodo("updateFramebufferSize", "func_147119_ah");
            pronto = true;
        } catch (Throwable t) {
            falhou = true;
            System.err.println("[Pulsar] Tela cheia sem borda indisponível, fica a do jogo: " + t);
        }
        return pronto;
    }

    private static Field campo(String... nomes) throws NoSuchFieldException {
        for (String n : nomes) {
            try {
                Field f = Minecraft.class.getDeclaredField(n);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(nomes[0]);
    }

    private static Method metodo(String mcp, String srg, Class<?>... tipos) throws NoSuchMethodException {
        for (String n : new String[]{mcp, srg}) {
            try {
                Method m = Minecraft.class.getDeclaredMethod(n, tipos);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodException(mcp);
    }
}
