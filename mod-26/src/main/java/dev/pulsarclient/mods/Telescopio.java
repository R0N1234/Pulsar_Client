package dev.pulsarclient.mods;

import com.mojang.blaze3d.platform.InputConstants;
import dev.pulsarclient.Teclas;
import dev.pulsarclient.settings.SliderSetting;
import dev.pulsarclient.settings.TeclaDoJogo;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/**
 * Telescópio: zoom segurando a tecla (C no começo), com a câmera cinematográfica ligada só durante o zoom
 * para a mira ficar suave. A roda do mouse não mexe no zoom (fica para a barra de itens).
 */
public class Telescopio extends PulsarMod {
    public final KeyMapping key = Teclas.nova("telescopio", GLFW.GLFW_KEY_C);
    private final TeclaDoJogo zoomKey = add(new TeclaDoJogo("tecla_zoom", "Tecla do zoom (segurar)", key));
    private final SliderSetting aproxima = add(new SliderSetting("aproxima", "Aproximação", 4, 2, 10, 1, "x"));

    private boolean zooming;

    public Telescopio() {
        super("telescopio", "Telescópio", "Zoom igual ao do OptiFine, segurando uma tecla", Category.VISUAL, false);
    }

    public boolean zoomAtivo() { return zooming; }

    /** Lido direto do teclado a cada quadro (não só a cada tick), para o zoom entrar e sair na hora. */
    private boolean teclaSegurada() {
        if (key.isUnbound() || !mc.isWindowActive()) return false;
        InputConstants.Key k = InputConstants.getKey(key.saveString());
        if (k.getType() == InputConstants.Type.MOUSE) return key.isDown();
        return InputConstants.isKeyDown(mc.getWindow(), k.getValue());
    }

    /** Chamado pelo CameraMixin a cada quadro, no cálculo do campo de visão. */
    public float fov(float original) {
        boolean agora = isEnabled() && mc.gui.screen() == null && teclaSegurada();
        if (agora != zooming) {
            zooming = agora;
            mc.options.smoothCamera = agora;
        }
        return zooming ? original / (float) aproxima.get() : original;
    }

    @Override
    protected void onDisable() {
        if (zooming) mc.options.smoothCamera = false;
        zooming = false;
    }

    @Override public void onBroken() { onDisable(); }
}
