package dev.pulsarclient.mods;

import com.mojang.blaze3d.platform.InputConstants;
import dev.pulsarclient.Teclas;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.TeclaDoJogo;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Propulsão: correr fica ligado sem segurar a tecla. Equivale ao Toggle Sprint. */
public class Propulsao extends HudMod {
    public final KeyMapping key = Teclas.nova("propulsao", GLFW.GLFW_KEY_R);
    private final TeclaDoJogo modeKey = add(new TeclaDoJogo("tecla_correr", "Tecla do correr fixo", key));
    private final BoolSetting semZoom = add(new BoolSetting("sem_zoom", "Tirar o zoom da tela ao correr", false));
    private boolean active = true;

    public Propulsao() {
        super("propulsao", "Propulsão", "Correr fica ligado sem segurar a tecla", Category.COMBATE, 5, 142);
    }

    public void toggleActive() {
        active = !active;
        if (!active) release();
    }

    @Override protected void onDisable() { release(); }
    @Override public void onBroken() { release(); }

    @Override
    public void tick() {
        while (key.consumeClick()) if (isEnabled()) toggleActive();
        if (!isEnabled() || !active || mc.player == null) return;
        mc.options.keySprint.setDown(true);
    }

    /** Devolve à tecla de correr o estado real dela, para não ficar presa. */
    private void release() {
        KeyMapping sprint = mc.options.keySprint;
        InputConstants.Key k = InputConstants.getKey(sprint.saveString());
        boolean real = k.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), k.getValue());
        sprint.setDown(real);
    }

    /** Fator de FOV quando "sem zoom" está ligado: só o zoom do arco continua (o mesmo cálculo do jogo). */
    public float fovSemCorrida(float original) {
        if (!isEnabled() || !semZoom.get() || mc.player == null) return original;
        float fov = 1.0f;
        if (mc.player.isUsingItem() && mc.player.getUseItem().getItem() == Items.BOW) {
            float puxado = mc.player.getTicksUsingItem() / 20.0f;
            puxado = puxado > 1.0f ? 1.0f : puxado * puxado;
            fov *= 1.0f - puxado * 0.15f;
        }
        return fov;
    }

    private String text() { return active ? "[Correndo (fixo)]" : "[Correr: manual]"; }

    @Override public int width() { return font().width(text()); }
    @Override public int height() { return 8; }
    @Override public void render(GuiGraphicsExtractor g, boolean preview) { drawLabel(g, "", text()); }
}
