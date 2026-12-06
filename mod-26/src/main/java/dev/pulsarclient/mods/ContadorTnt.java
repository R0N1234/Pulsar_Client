package dev.pulsarclient.mods;

import dev.pulsarclient.PulsarClient;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;

/** Contador TNT: mostra em cima da TNT acesa quantos segundos faltam para explodir. */
public class ContadorTnt extends PulsarMod implements PulsarClient.NoMundo {
    private static final double RANGE = 48;

    public ContadorTnt() {
        super("contador_tnt", "Contador TNT", "Tempo até a TNT explodir", Category.COMBATE, false);
    }

    @Override
    public void noMundo(float partial) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof PrimedTnt tnt) || e.distanceToSqr(mc.player) > RANGE * RANGE) continue;
            double seconds = Math.max(0, (tnt.getFuse() - partial) / 20.0);
            int color = seconds > 2 ? 0xFF6EE7A8 : seconds > 1 ? 0xFFFFD84A : 0xFFFF5A5A;
            NoMundo3D.texto(String.format("%.1fs", seconds), NoMundo3D.emCima(e, partial, 0.5), color, 0.4f, true);
        }
    }
}
