package dev.pulsarclient.mods;

import dev.pulsarclient.PulsarClient;

/** Meu Nick: mostra o seu próprio nome em cima do personagem no F5 e na Órbita Livre. */
public class MeuNick extends PulsarMod implements PulsarClient.NoMundo {
    public MeuNick() {
        super("meu_nick", "Meu Nick", "Mostra o seu nick em cima do personagem no F5", Category.VISUAL, true);
    }

    @Override
    public void noMundo(float partial) {
        if (mc.options.getCameraType().isFirstPerson() || mc.gui.hud.isHidden() || mc.player.isInvisible()) return;
        NoMundo3D.texto(mc.player.getDisplayName().getString(), NoMundo3D.emCima(mc.player, partial, 0.5), 0xFFFFFFFF, 0.32f, false);
    }
}
