package dev.pulsarclient.mods;

import dev.pulsarclient.mixin.OverlayTextureAccessor;
import dev.pulsarclient.settings.ColorSetting;
import dev.pulsarclient.settings.SliderSetting;
import net.minecraft.client.renderer.texture.DynamicTexture;

/**
 * Impacto: escolhe a cor e a força do brilho de quando um jogador ou mob leva dano (no jogo é vermelho).
 * Na 26.2 a cor do dano vem de uma textura pequena do jogo (OverlayTexture, linhas de cima): o mod pinta essas linhas.
 * Essa textura é uma só para todas as entidades, então a opção "Só em jogadores" da 1.8.9 não existe aqui.
 */
public class Impacto extends PulsarMod {
    /** O vermelho que o jogo põe (ARGB 0xB2FF0000, lido do construtor da OverlayTexture na 26.2). */
    private static final int ORIGINAL = 0xB2FF0000;
    private final ColorSetting cor = add(new ColorSetting("cor", "Cor do dano", 0x9B5CFF));
    private final SliderSetting forca = add(new SliderSetting("intensidade", "Intensidade", 30, 10, 70, 5, "%"));
    private int aplicada = ORIGINAL;

    public Impacto() {
        super("impacto", "Impacto", "Muda a cor do inimigo quando ele leva dano", Category.COMBATE, false);
    }

    private int desejada() {
        if (!isEnabled()) return ORIGINAL;
        int a = (int) Math.round(forca.get() / 100.0 * 255);
        return (Math.max(0, Math.min(255, a)) << 24) | cor.rgb();
    }

    @Override
    public void tick() {
        int quero = desejada();
        if (quero != aplicada) pintar(quero);
    }

    @Override
    public void onBroken() {
        pintar(ORIGINAL);
    }

    private void pintar(int argb) {
        if (mc.gameRenderer == null) return;
        DynamicTexture t = ((OverlayTextureAccessor) mc.gameRenderer.overlayTexture()).pulsar$texture();
        if (t == null || t.getPixels() == null) return;
        for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) t.getPixels().setPixel(x, y, argb);
        t.upload();
        aplicada = argb;
    }
}
