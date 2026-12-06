package dev.pulsarclient.mods;

import dev.pulsarclient.Entrada;
import dev.pulsarclient.Jogo;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.SliderSetting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * W-Tap e Blockhit (na 1.8.9 era o mod Forge separado "Pulsar W-Tap"; na 26.2 veio para dentro do client).
 * A cada hit que você dá:
 * - W-Tap solta o correr por alguns ticks, para o servidor ver o "parou e voltou a correr" e o próximo hit sair com o
 *   knockback de corrida;
 * - Blockhit aperta o usar item por alguns ticks logo depois do hit. Na 26.2 a espada não bloqueia mais: o bloqueio só
 *   acontece com um item que bloqueia ataques (escudo) na mão principal ou na outra mão.
 * Tudo pelas teclas do próprio jogo (correr e usar item), então o cliente e o servidor ficam de acordo.
 */
public class WTap extends PulsarMod {
    private final BoolSetting wtap = add(new BoolSetting("wtap", "W-Tap: solta o correr a cada hit", true));
    private final SliderSetting wtapTicks = add(new SliderSetting("wtap_ticks", "Ticks sem correr depois do hit", 1, 1, 5, 1, ""));
    private final BoolSetting blockhit = add(new BoolSetting("blockhit", "Blockhit: bloqueia com o escudo a cada hit", false));
    private final SliderSetting blockTicks = add(new SliderSetting("blockhit_ticks", "Ticks bloqueando depois do hit", 1, 1, 5, 1, ""));
    private final BoolSetting soArma = add(new BoolSetting("so_espada", "Blockhit só com espada ou machado na mão", true));

    private int semCorrer = -1;
    private int bloqueando = -1;
    private boolean wtapPedido;
    private boolean blockPedido;

    public WTap() {
        super("wtap", "W-Tap e Blockhit", "Solta o correr a cada hit (mais knockback) e, com escudo, bloqueia logo depois do hit", Category.COMBATE, false);
        Entrada.aoAtacar(this::ataque);
    }

    @Override
    public String aviso() {
        return "Na 26.2 a espada não bloqueia: o Blockhit usa o escudo (ou outro item que bloqueia) em qualquer mão.";
    }

    private void ataque(Entity alvo) {
        if (!isEnabled() || mc.player == null) return;
        if (wtap.get() && mc.player.isSprinting()) wtapPedido = true;
        if (blockhit.get() && podeBloquear()) blockPedido = true;
    }

    private boolean podeBloquear() {
        ItemStack mao = mc.player.getMainHandItem();
        ItemStack outra = mc.player.getOffhandItem();
        if (soArma.get() && !(mao.is(ItemTags.SWORDS) || mao.is(ItemTags.AXES))) return false;
        return mao.has(DataComponents.BLOCKS_ATTACKS) || outra.has(DataComponents.BLOCKS_ATTACKS);
    }

    private int ticks(SliderSetting s) {
        return Math.max(1, Math.min(5, s.getInt()));
    }

    /** Começo do tick: antes do jogador se mover, que é quando o jogo decide correr e manda isso ao servidor. */
    @Override
    public void tickInicio() {
        if (mc.player == null || mc.level == null || !isEnabled()) {
            parar();
            return;
        }
        if (wtapPedido) {
            wtapPedido = false;
            semCorrer = ticks(wtapTicks);
        }
        if (semCorrer > 0) {
            semCorrer--;
            mc.options.keySprint.setDown(false);
            mc.player.setSprinting(false);
        } else if (semCorrer == 0) {
            semCorrer = -1;
            Jogo.soltar(mc.options.keySprint);
        }

        if (blockPedido) {
            blockPedido = false;
            if (podeBloquear()) {
                bloqueando = ticks(blockTicks);
                Jogo.clicar(mc.options.keyUse);
            }
        } else if (bloqueando > 0) {
            bloqueando--;
            if (bloqueando > 0) mc.options.keyUse.setDown(true);
        }
        if (bloqueando == 0) {
            bloqueando = -1;
            Jogo.soltar(mc.options.keyUse);
        }
    }

    private void parar() {
        wtapPedido = false;
        blockPedido = false;
        if (semCorrer >= 0) Jogo.soltar(mc.options.keySprint);
        if (bloqueando >= 0) Jogo.soltar(mc.options.keyUse);
        semCorrer = -1;
        bloqueando = -1;
    }

    @Override
    protected void onDisable() {
        if (mc.player != null) parar();
    }

    @Override
    public void onBroken() {
        if (mc.player != null) parar();
    }
}
