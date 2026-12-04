package dev.pulsarclient.mods;

import dev.pulsarclient.Entrada;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Conta os hits que você realmente acertou, para o Combo, o Alcance, a Poeira Estelar e o Focar Jogador.
 * Um ataque só vira hit quando o servidor confirma: o alvo pisca de dano (hurtTime sobe) logo depois do clique.
 */
public final class CombatTracker {
    private static final int CONFIRM_TICKS = 8;
    private static final int COMBO_TIMEOUT = 40;
    private static final int REACH_TIMEOUT = 60;

    private static int ticks;
    private static LivingEntity target;
    private static int attackTick;
    private static double pendingReach;
    private static int targetHurt;
    private static int selfHurt;
    private static int combo;
    private static int lastHitTick = -1000;
    private static double reach = -1;
    private static final List<Consumer<LivingEntity>> ON_HIT = new ArrayList<>();
    private static boolean instalado;

    private CombatTracker() {}

    public static void aoAcertar(Consumer<LivingEntity> c) { ON_HIT.add(c); }

    public static int combo() { return ticks - lastHitTick > COMBO_TIMEOUT ? 0 : combo; }
    public static double reach() { return ticks - lastHitTick > REACH_TIMEOUT ? -1 : reach; }

    public static void instalar() {
        if (instalado) return;
        instalado = true;
        Entrada.aoAtacar(CombatTracker::onAttack);
    }

    private static void onAttack(Entity alvo) {
        if (!(alvo instanceof LivingEntity living)) return;
        Minecraft mc = Minecraft.getInstance();
        target = living;
        targetHurt = living.hurtTime;
        attackTick = ticks;
        HitResult hit = mc.hitResult;
        Entity eye = mc.getCameraEntity();
        pendingReach = hit != null && hit.getType() == HitResult.Type.ENTITY && eye != null ? eye.getEyePosition(1f).distanceTo(hit.getLocation()) : -1;
    }

    /** Chamado no fim de cada tick (pelo mod Combo, que existe sempre). */
    public static void tick() {
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            target = null;
            combo = 0;
            return;
        }
        if (mc.player.hurtTime > selfHurt) combo = 0;
        selfHurt = mc.player.hurtTime;
        if (target == null) return;
        if (target.hurtTime > targetHurt && ticks - attackTick <= CONFIRM_TICKS) {
            combo = ticks - lastHitTick > COMBO_TIMEOUT ? 1 : combo + 1;
            lastHitTick = ticks;
            if (pendingReach > 0) reach = pendingReach;
            LivingEntity t = target;
            target = null;
            for (Consumer<LivingEntity> c : ON_HIT) c.accept(t);
            return;
        }
        targetHurt = target.hurtTime;
        if (ticks - attackTick > CONFIRM_TICKS) target = null;
    }
}
