package dev.pulsarclient.mods;

import dev.pulsarclient.Teclas;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ModeSetting;
import dev.pulsarclient.settings.TeclaDoJogo;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * Órbita Livre (o "Perspective Mod"): segurando a tecla, a câmera vai para a terceira pessoa e gira 360° em volta
 * do personagem com o mouse, sem virar o personagem. Ao soltar, volta para a visão de antes.
 * O mouse é desviado do personagem para a câmera no EntityMixin (turn), e a câmera usa esse ângulo no CameraMixin.
 */
public class OrbitaLivre extends PulsarMod {
    public final KeyMapping key = Teclas.nova("orbita_livre", GLFW.GLFW_KEY_LEFT_ALT);
    private final TeclaDoJogo orbitKey = add(new TeclaDoJogo("tecla_orbita", "Tecla da órbita", key));
    private final ModeSetting mode = add(new ModeSetting("modo", "Jeito da tecla", 0, "Segurar", "Apertar liga e desliga"));
    private final BoolSetting invert = add(new BoolSetting("inverter", "Inverter o mouse para cima e para baixo", false));
    private final BoolSetting front = add(new BoolSetting("frente", "Começar olhando de frente", false));

    private boolean active;
    private boolean toggled;
    private CameraType savedView;
    private float camYaw;
    private float camPitch;

    public OrbitaLivre() {
        super("orbita_livre", "Órbita Livre", "Gira a câmera 360° em volta do personagem com uma tecla", Category.VISUAL, true);
    }

    public boolean active() { return active; }
    public float yaw() { return camYaw; }
    public float pitch() { return camPitch; }

    @Override
    public void tick() {
        while (key.consumeClick()) if (isEnabled() && mode.index() == 1) toggled = !toggled;
        if (mc.player == null) {
            if (active) stop();
            return;
        }
        boolean want = isEnabled() && (mode.index() == 0 ? mc.gui.screen() == null && key.isDown() : toggled);
        if (want && !active) start();
        else if (!want && active) stop();
    }

    private void start() {
        active = true;
        savedView = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        camYaw = mc.player.getYRot() + (front.get() ? 180f : 0f);
        camPitch = mc.player.getXRot();
    }

    private void stop() {
        active = false;
        if (savedView != null) mc.options.setCameraType(savedView);
    }

    /** O mouse mexeu: vai para a câmera, não para o personagem (mesma escala do Entity.turn do jogo). */
    public void girar(double dx, double dy) {
        camYaw += (float) dx * 0.15f;
        camPitch = Mth.clamp(camPitch + (float) (invert.get() ? -dy : dy) * 0.15f, -90f, 90f);
    }

    @Override
    protected void onDisable() {
        if (active) stop();
        toggled = false;
    }

    @Override public void onBroken() { onDisable(); }
}
