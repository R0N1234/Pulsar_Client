package dev.pulsarclient.mods;

import dev.pulsarclient.settings.BoolSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Efeitos: poções ativas com ícone e tempo restante.
 * Cada efeito de PvP tem uma opção para esconder; o id da opção é o mesmo da 1.8.9 (mostrar_<número antigo>).
 */
public class Efeitos extends HudMod {
    private static final int ROW = 20;
    private static final String[] ROMAN = {"", " II", " III", " IV", " V"};
    private final Map<Holder<MobEffect>, BoolSetting> mostrar = new LinkedHashMap<>();
    private final BoolSetting outros;

    public Efeitos() {
        super("efeitos", "Efeitos", "Poções ativas com tempo restante", Category.COMBATE, 5, 245, false);
        opcao(MobEffects.STRENGTH, 5, "Força");
        opcao(MobEffects.SPEED, 1, "Velocidade");
        opcao(MobEffects.REGENERATION, 10, "Regeneração");
        opcao(MobEffects.RESISTANCE, 11, "Resistência");
        opcao(MobEffects.FIRE_RESISTANCE, 12, "Resistência ao fogo");
        opcao(MobEffects.ABSORPTION, 22, "Absorção");
        opcao(MobEffects.HEALTH_BOOST, 21, "Vida extra");
        opcao(MobEffects.POISON, 19, "Veneno");
        opcao(MobEffects.WEAKNESS, 18, "Fraqueza");
        opcao(MobEffects.SLOWNESS, 2, "Lentidão");
        opcao(MobEffects.BLINDNESS, 15, "Cegueira");
        opcao(MobEffects.INVISIBILITY, 14, "Invisibilidade");
        opcao(MobEffects.JUMP_BOOST, 8, "Super pulo");
        opcao(MobEffects.WITHER, 20, "Wither");
        opcao(MobEffects.NAUSEA, 9, "Náusea");
        opcao(MobEffects.HUNGER, 17, "Fome");
        opcao(MobEffects.HASTE, 3, "Pressa");
        opcao(MobEffects.MINING_FATIGUE, 4, "Fadiga de mineração");
        opcao(MobEffects.NIGHT_VISION, 16, "Visão noturna");
        opcao(MobEffects.WATER_BREATHING, 13, "Respiração aquática");
        opcao(MobEffects.SATURATION, 23, "Saturação");
        opcao(MobEffects.SLOW_FALLING, 28, "Queda lenta");
        opcao(MobEffects.WIND_CHARGED, 0, "Carregado de vento");
        outros = add(new BoolSetting("mostrar_outros", "Mostrar outros efeitos", true));
    }

    private void opcao(Holder<MobEffect> efeito, int idAntigo, String nome) {
        String chave = idAntigo > 0 ? "mostrar_" + idAntigo : "mostrar_" + nome.toLowerCase().replace(' ', '_');
        mostrar.put(efeito, add(new BoolSetting(chave, "Mostrar " + nome, true)));
    }

    public boolean mostra(Holder<MobEffect> efeito) {
        BoolSetting s = mostrar.get(efeito);
        return s != null ? s.get() : outros.get();
    }

    private List<MobEffectInstance> effects(boolean preview) {
        List<MobEffectInstance> out = new ArrayList<>();
        if (mc.player != null) for (MobEffectInstance e : mc.player.getActiveEffects()) if (mostra(e.getEffect())) out.add(e);
        if (out.isEmpty() && preview) {
            for (Holder<MobEffect> h : mostrar.keySet()) {
                if (out.size() < 2 && mostra(h)) out.add(new MobEffectInstance(h, out.isEmpty() ? 1800 : 900, out.isEmpty() ? 1 : 0));
            }
        }
        return out;
    }

    private static String name(MobEffectInstance e) {
        int level = e.getAmplifier();
        String amp = level < 0 ? "" : level < ROMAN.length ? ROMAN[level] : " " + (level + 1);
        return e.getEffect().value().getDisplayName().getString() + amp;
    }

    private float tickrate() {
        return mc.level == null ? 20f : mc.level.tickRateManager().tickrate();
    }

    @Override
    public int width() {
        int w = 60;
        for (MobEffectInstance e : effects(true)) w = Math.max(w, font().width(name(e)));
        return 20 + w;
    }

    @Override public int height() { return Math.max(1, effects(true).size()) * ROW - 2; }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        List<MobEffectInstance> list = effects(preview);
        if (list.isEmpty()) return;
        if (background.get()) g.fill(x - 2, y - 2, x + width() + 2, y + list.size() * ROW, BACKGROUND);
        int ry = y;
        for (MobEffectInstance e : list) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(e.getEffect()), x, ry, 18, 18);
            g.text(font(), name(e), x + 20, ry + 1, WHITE, true);
            g.text(font(), MobEffectUtil.formatDuration(e, 1.0f, tickrate()), x + 20, ry + 10, accent(), true);
            ry += ROW;
        }
    }
}
