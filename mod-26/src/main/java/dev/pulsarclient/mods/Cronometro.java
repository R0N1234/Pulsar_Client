package dev.pulsarclient.mods;

import dev.pulsarclient.Teclas;
import dev.pulsarclient.settings.ActionSetting;
import dev.pulsarclient.settings.TeclaDoJogo;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.lwjgl.glfw.GLFW;

/** Cronômetro: uma tecla (P no começo) inicia e pausa; zere pelo painel. */
public class Cronometro extends HudMod {
    public final KeyMapping key = Teclas.nova("cronometro", GLFW.GLFW_KEY_P);
    private final TeclaDoJogo startKey = add(new TeclaDoJogo("tecla_iniciar", "Tecla para iniciar e pausar", key));
    private final ActionSetting reset = add(new ActionSetting("zerar", "Zerar o cronômetro", this::zerar));

    private long startedAt;
    private long accumulated;
    private boolean running;

    public Cronometro() {
        super("cronometro", "Cronômetro", "Marca tempo de partidas e treinos", Category.HUD, 5, 226, false);
    }

    private void zerar() {
        running = false;
        accumulated = 0;
    }

    @Override
    public void tick() {
        while (key.consumeClick()) {
            if (!isEnabled()) continue;
            long now = System.currentTimeMillis();
            if (running) accumulated += now - startedAt;
            else startedAt = now;
            running = !running;
        }
    }

    private String value() {
        long ms = accumulated + (running ? System.currentTimeMillis() - startedAt : 0);
        long tenths = ms / 100;
        return String.format("%02d:%02d.%d", tenths / 600, tenths / 10 % 60, tenths % 10) + (running ? "" : " (pausado)");
    }

    @Override public int width() { return labelWidth("Tempo", "00:00.0 (pausado)"); }
    @Override public int height() { return 8; }
    @Override public void render(GuiGraphicsExtractor g, boolean preview) { drawLabel(g, "Tempo", value()); }
}
