package dev.pulsarclient.mods;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ColorSetting;
import dev.pulsarclient.settings.SliderSetting;
import net.minecraft.client.player.AbstractClientPlayer;

/** Campo de Colisão: caixa em volta de cada jogador, do tamanho da área de acerto (só jogadores). */
public class CampoColisao extends PulsarMod implements PulsarClient.NoMundo {
    private static final double RANGE = 64;
    private final ColorSetting cor = add(new ColorSetting("cor", "Cor da caixa", ColorSetting.CIANO));
    private final SliderSetting espessura = add(new SliderSetting("espessura", "Espessura da linha", 2, 1, 6, 0.5, ""));
    private final SliderSetting tamanho = add(new SliderSetting("tamanho", "Tamanho da caixa", 100, 50, 200, 5, "%"));
    private final SliderSetting opacidade = add(new SliderSetting("opacidade", "Opacidade", 100, 20, 100, 5, "%"));
    private final BoolSetting preencher = add(new BoolSetting("preencher", "Preencher a caixa", false));
    private final BoolSetting proprio = add(new BoolSetting("proprio", "Mostrar em mim (3ª pessoa)", false));

    public CampoColisao() {
        super("campo_colisao", "Campo de Colisão", "Caixa de acerto em volta dos jogadores", Category.COMBATE, false);
    }

    @Override
    public void noMundo(float partial) {
        int alfa = (int) Math.round(opacidade.get() / 100.0 * 255);
        int linha = cor.argb(alfa);
        int fundo = preencher.get() ? cor.argb(alfa / 5) : 0;
        boolean primeiraPessoa = mc.options.getCameraType().isFirstPerson();
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p == mc.player && (!proprio.get() || primeiraPessoa)) continue;
            if (p != mc.player && (p.isInvisibleTo(mc.player) || p.distanceToSqr(mc.player) > RANGE * RANGE)) continue;
            NoMundo3D.contorno(NoMundo3D.caixa(p, partial, tamanho.get() / 100.0, 0), linha, (float) espessura.get(), fundo, false);
        }
    }
}
