package dev.pulsarclient.mods;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.gui.Desenho;
import dev.pulsarclient.mixin.BossHealthOverlayAccessor;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ColorSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;

import java.util.Map;
import java.util.UUID;

/**
 * Barra de Chefe: a barra de vida do chefe (e os avisos que os servidores colocam nela) vira um HUD:
 * dá para mover, mudar o tamanho, a cor, esconder o texto ou só a barra. Com o mod ligado, a barra do jogo não aparece.
 * Mostra a primeira barra da lista (a de cima, igual ao jogo).
 */
public class BarraChefe extends HudMod {
    private static final int W = 182;
    private final BoolSetting texto = add(new BoolSetting("texto", "Mostrar o texto", true));
    private final BoolSetting barra = add(new BoolSetting("barra", "Mostrar a barra", true));
    private final BoolSetting porcentagem = add(new BoolSetting("porcentagem", "Porcentagem da vida", false));
    private final ColorSetting corBarra = add(new ColorSetting("cor_barra", "Cor da barra", 0xFF7AB6));

    public BarraChefe() {
        super("barra_chefe", "Barra de Chefe", "Move, muda o tamanho e a cor da barra de boss", Category.HUD, CENTRO, 22, false);
    }

    /** Ligada: a barra do jogo não aparece. */
    public static boolean ativa() {
        return PulsarClient.ativo(BarraChefe.class);
    }

    private LerpingBossEvent chefe() {
        Map<UUID, LerpingBossEvent> ev = ((BossHealthOverlayAccessor) mc.gui.hud.getBossOverlay()).pulsar$events();
        return ev.isEmpty() ? null : ev.values().iterator().next();
    }

    @Override public int width() { return W; }
    @Override public int height() { return (texto.get() ? 10 : 0) + (barra.get() ? 5 : 0); }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        LerpingBossEvent c = chefe();
        if (c == null && !preview) return;
        String nome = c != null ? c.getName().getString() : "Barra de Chefe";
        float vida = c != null ? c.getProgress() : 0.75f;
        int ty = y;
        if (texto.get()) {
            String t = porcentagem.get() ? nome + " §7" + Math.round(vida * 100) + "%" : nome;
            g.text(font(), t, x + (W - font().width(t)) / 2, ty, WHITE, true);
            ty += 10;
        }
        if (barra.get()) {
            Desenho.caixa(g, x, ty, x + W, ty + 5, 0xAA000000, 2);
            int fill = Math.round(W * Math.max(0f, Math.min(1f, vida)));
            if (fill > 0) Desenho.caixa(g, x, ty, x + fill, ty + 5, corBarra.argb(0xFF), 2);
        }
    }
}
