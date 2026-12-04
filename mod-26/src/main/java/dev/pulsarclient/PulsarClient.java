package dev.pulsarclient;

import dev.pulsarclient.config.PulsarConfig;
import dev.pulsarclient.gui.GuiPulsarPanel;
import dev.pulsarclient.hud.GuiHudEditor;
import dev.pulsarclient.mods.HudMod;
import dev.pulsarclient.mods.PulsarMod;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pulsar Client para Minecraft 26.2 (Fabric Loader, sem a Fabric API).
 * Os mods são os mesmos da 1.8.9, com os mesmos ids, reescritos para o jogo novo; os ganchos no jogo ficam em dev.pulsarclient.mixin.
 */
public class PulsarClient implements ClientModInitializer {
    public static final String VERSION = "1.0.2";
    public static final String MC = "26.2";
    private static PulsarClient instance;

    private final List<PulsarMod> mods = new ArrayList<>();
    private final List<HudMod> hudMods = new ArrayList<>();
    private final Set<PulsarMod> broken = new HashSet<>();
    private PulsarConfig config;
    private static long desenhosHud;

    /** Quantas vezes a HUD do Pulsar foi desenhada (teste automático). */
    static long desenhosHud() { return desenhosHud; }
    public final KeyMapping keyPanel = Teclas.nova("painel", GLFW.GLFW_KEY_RIGHT_SHIFT);

    public static PulsarClient get() { return instance; }

    @Override
    public void onInitializeClient() {
        instance = this;
        Registro.todos(this::add);
        Minecraft mc = Minecraft.getInstance();
        config = new PulsarConfig(mc.gameDirectory);
        config.load(mods);
        System.out.println("[Pulsar] Pulsar Client " + VERSION + " (Minecraft " + MC + ") iniciado com " + mods.size() + " mods");
    }

    private void add(PulsarMod mod) {
        mods.add(mod);
        if (mod instanceof HudMod h) hudMods.add(h);
    }

    public List<PulsarMod> mods() { return Collections.unmodifiableList(mods); }
    public List<HudMod> hudMods() { return Collections.unmodifiableList(hudMods); }

    public PulsarMod mod(String id) {
        for (PulsarMod m : mods) if (m.id().equals(id)) return m;
        return null;
    }

    @SuppressWarnings("unchecked")
    public <T extends PulsarMod> T mod(Class<T> tipo) {
        for (PulsarMod m : mods) if (tipo.isInstance(m)) return (T) m;
        return null;
    }

    /** O mod está ligado e não deu erro (para os ganchos no jogo perguntarem antes de mexer em algo). */
    public static boolean ativo(Class<? extends PulsarMod> tipo) {
        PulsarClient p = instance;
        if (p == null) return false;
        PulsarMod m = p.mod(tipo);
        return m != null && m.isEnabled() && !p.broken.contains(m);
    }

    public void save() { config.save(mods); }

    public boolean quebrado(PulsarMod mod) { return broken.contains(mod); }

    /** Um erro num mod nunca pode fechar o jogo: o mod para até reiniciar o jogo e o erro vai para o log. */
    public void fail(PulsarMod mod, Throwable t) {
        if (!broken.add(mod)) return;
        System.err.println("[Pulsar] O mod " + mod.name() + " deu erro e foi pausado até reiniciar o jogo:");
        t.printStackTrace();
        try {
            mod.onBroken();
        } catch (Throwable ignored) {
        }
    }

    // ---- Ganchos chamados pelos mixins ----

    public void tickInicio() {
        for (PulsarMod mod : mods) {
            if (broken.contains(mod)) continue;
            try {
                mod.tickInicio();
            } catch (Throwable t) {
                fail(mod, t);
            }
        }
    }

    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        while (keyPanel.consumeClick()) {
            if (mc.gui.screen() == null) mc.gui.setScreen(new GuiPulsarPanel(null));
        }
        for (PulsarMod mod : mods) {
            if (broken.contains(mod)) continue;
            try {
                mod.tick();
            } catch (Throwable t) {
                fail(mod, t);
            }
        }
        Autoteste.tick(this);
    }

    /** HUD: fim do desenho da HUD do jogo. */
    public void hud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.hud.isHidden() || mc.getDebugOverlay().showDebugScreen() || mc.gui.screen() instanceof GuiHudEditor) return;
        desenhosHud++;
        for (HudMod mod : hudMods) {
            if (!mod.isEnabled() || broken.contains(mod)) continue;
            int savedX = mod.x;
            int savedY = mod.y;
            try {
                keepOnScreen(mod, g.guiWidth(), g.guiHeight());
                mod.draw(g, false);
            } catch (Throwable t) {
                fail(mod, t);
            } finally {
                mod.x = savedX;
                mod.y = savedY;
            }
        }
        for (PulsarMod mod : mods) {
            if (!(mod instanceof Desenhavel d) || broken.contains(mod)) continue;
            try {
                d.desenhar(g);
            } catch (Throwable t) {
                fail(mod, t);
            }
        }
    }

    /** Mundo: os mods que desenham caixas e nomes no mundo (pelos gizmos do jogo). */
    public void mundo(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        for (PulsarMod mod : mods) {
            if (!(mod instanceof NoMundo n) || !mod.isEnabled() || broken.contains(mod)) continue;
            try {
                n.noMundo(partial);
            } catch (Throwable t) {
                fail(mod, t);
            }
        }
    }

    public static void keepOnScreen(HudMod mod, int w, int h) {
        if (mod.x == HudMod.CENTRO) mod.x = (w - mod.boxWidth()) / 2;
        mod.x = Math.max(2, Math.min(mod.x, w - mod.boxWidth() - 2));
        mod.y = Math.max(2, Math.min(mod.y, h - mod.boxHeight() - 2));
    }

    /** Tecla de ligar e desligar escolhida no painel de cada mod (código GLFW; mouse = botão - 100). */
    public void pressToggleKey(int code) {
        Minecraft mc = Minecraft.getInstance();
        if (code == 0 || mc.gui.screen() != null || mc.player == null) return;
        for (PulsarMod mod : mods) {
            if (broken.contains(mod)) continue;
            try {
                mod.teclaApertada(code);
            } catch (Throwable t) {
                fail(mod, t);
            }
        }
        StringBuilder shown = new StringBuilder();
        for (PulsarMod mod : mods) {
            if (mod.toggleKey().get() != code || broken.contains(mod)) continue;
            try {
                mod.toggle();
            } catch (Throwable t) {
                fail(mod, t);
                continue;
            }
            if (!shown.isEmpty()) shown.append("§7, ");
            shown.append("§f").append(mod.name()).append(mod.isEnabled() ? " §aligado" : " §cdesligado");
        }
        if (shown.isEmpty()) return;
        mc.gui.hud.setOverlayMessage(Component.literal(shown.toString()), false);
        save();
    }

    /** Mods que desenham no mundo 3D (caixas, nomes): chamados uma vez por quadro com os gizmos do jogo abertos. */
    public interface NoMundo {
        void noMundo(float partial);
    }

    /** Mods que desenham algo na tela além de uma caixa de HUD (etiquetas no mundo, avisos no meio da tela). */
    public interface Desenhavel {
        void desenhar(GuiGraphicsExtractor g);
    }
}
