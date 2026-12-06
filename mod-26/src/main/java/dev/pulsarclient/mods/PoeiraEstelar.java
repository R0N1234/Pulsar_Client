package dev.pulsarclient.mods;

import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.SliderSetting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

/** Poeira Estelar: mais partículas de acerto a cada hit confirmado, para sentir melhor o combo. */
public class PoeiraEstelar extends PulsarMod {
    private final SliderSetting multiplier = add(new SliderSetting("vezes", "Partículas extras por hit", 2, 1, 5, 1, "x"));
    private final BoolSetting sharp = add(new BoolSetting("afiado", "Sempre mostrar as de encantamento", true));
    private final BoolSetting crit = add(new BoolSetting("critico", "Sempre mostrar as de crítico", true));

    public PoeiraEstelar() {
        super("poeira_estelar", "Poeira Estelar", "Multiplica as partículas de hit", Category.VISUAL, false);
        CombatTracker.instalar();
        CombatTracker.aoAcertar(this::onHit);
    }

    private void onHit(LivingEntity alvo) {
        if (!isEnabled() || mc.particleEngine == null) return;
        for (int i = 0; i < multiplier.getInt(); i++) {
            if (crit.get()) mc.particleEngine.createTrackingEmitter(alvo, ParticleTypes.CRIT);
            if (sharp.get()) mc.particleEngine.createTrackingEmitter(alvo, ParticleTypes.ENCHANTED_HIT);
        }
    }
}
