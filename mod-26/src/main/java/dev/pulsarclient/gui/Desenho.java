package dev.pulsarclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Peças de desenho das telas do Pulsar na 26.2: caixas com cantos cortados, bordas e botões chapados (nada de shader). */
public final class Desenho {
    public static final int BG = 0xF20A0F1E;
    public static final int SIDEBAR = 0xF2060A14;
    public static final int CARD = 0xFF111A2D;
    public static final int CARD_HOVER = 0xFF182440;
    public static final int FIELD = 0xFF0B1222;
    public static final int BUTTON_OFF = 0xFF1C2540;
    public static final int LINE = 0x337FE7FF;
    public static final int BEAM = 0xFF7FE7FF;
    public static final int TEXT = 0xFFE6ECFF;
    public static final int MUTED = 0xFF8892B0;
    public static final int DIM = 0xFF4A5578;
    public static final int DARK = 0xFF0A1020;
    public static final int OFF = 0xFF353E5A;
    public static final int GOLD = 0xFFFFD84A;
    public static final int BORDA = 0xFF223A5E;

    private Desenho() {}

    public static Font font() { return Minecraft.getInstance().font; }

    /** Caixa com cantos levemente cortados (r = tamanho do corte, em pixels). */
    public static void caixa(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int cor, int r) {
        r = Math.max(0, Math.min(r, Math.min((x1 - x0) / 2, (y1 - y0) / 2)));
        for (int i = 0; i < r; i++) {
            int d = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            g.fill(x0 + d, y0 + i, x1 - d, y0 + i + 1, cor);
            g.fill(x0 + d, y1 - i - 1, x1 - d, y1 - i, cor);
        }
        g.fill(x0, y0 + r, x1, y1 - r, cor);
    }

    public static void borda(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int cor) {
        g.fill(x0, y0, x1, y0 + 1, cor);
        g.fill(x0, y1 - 1, x1, y1, cor);
        g.fill(x0, y0, x0 + 1, y1, cor);
        g.fill(x1 - 1, y0, x1, y1, cor);
    }

    public static void caixaBorda(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int fundo, int borda, int r) {
        caixa(g, x0, y0, x1, y1, borda, r);
        caixa(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, fundo, Math.max(0, r - 1));
    }

    /** Botão chapado; devolve true se o mouse está em cima. */
    public static boolean botao(GuiGraphicsExtractor g, int x, int y, int w, int h, String texto, int mx, int my, boolean ativo) {
        boolean em = ativo && dentro(mx, my, x, y, w, h);
        caixa(g, x, y, x + w, y + h, !ativo ? DARK : em ? 0xFF22365C : BUTTON_OFF, 3);
        if (em) borda(g, x + 1, y + 1, x + w - 1, y + h - 1, LINE);
        Font f = font();
        g.text(f, texto, x + (w - f.width(texto)) / 2, y + (h - 8) / 2, ativo ? TEXT : DIM, false);
        return em;
    }

    public static boolean dentro(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Corta o texto com "..." para caber na largura. */
    public static String cortar(String s, int largura) {
        Font f = font();
        if (f.width(s) <= largura) return s;
        return f.plainSubstrByWidth(s, Math.max(0, largura - f.width("..."))) + "...";
    }

    /** Chave de ligar e desligar (bolinha à direita = ligado). */
    public static void chave(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean ligado, boolean hover) {
        caixa(g, x, y, x + w, y + h, ligado ? BEAM : hover ? 0xFF46507A : OFF, h / 2);
        int k = ligado ? x + w - h + 1 : x + 1;
        caixa(g, k, y + 1, k + h - 2, y + h - 1, ligado ? DARK : TEXT, (h - 2) / 2);
    }
}
