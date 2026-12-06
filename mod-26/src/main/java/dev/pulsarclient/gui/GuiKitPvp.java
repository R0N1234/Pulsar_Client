package dev.pulsarclient.gui;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.mods.KitPvp;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Layout do Kit PvP: à esquerda o inventário (3 fileiras e a barra embaixo), à direita os itens de PvP.
 * Clique num item da direita e depois nos espaços onde ele vai (dá para pôr em vários). Clicando num espaço
 * com item, ele sai do lugar e vai para o mouse; botão direito apaga o espaço ou solta o item do mouse.
 */
public class GuiKitPvp extends TelaPulsar {
    private static final int CEL = 18;

    private final KitPvp mod;
    private final List<ItemStack> paleta = KitPvp.paleta();
    private ItemStack[] layout;
    private ItemStack mao;
    private int px, py, pw, ph, gx, gy, ax, colunas, linhasVisiveis, rolagem;

    public GuiKitPvp(Screen parent, KitPvp mod) {
        super("Kit PvP", parent);
        this.mod = mod;
    }

    @Override
    protected void montar() {
        pw = Math.min(410, width - 16);
        ph = Math.min(236, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        gx = px + 10;
        gy = py + 34;
        ax = gx + 9 * CEL + 14;
        colunas = Math.max(1, (px + pw - 10 - ax) / CEL);
        linhasVisiveis = Math.max(1, (py + ph - 40 - gy) / CEL);
        rolagem = Math.max(0, Math.min(rolagem, maxRolagem()));
        layout = mod.layout(mod.kitAtual()).clone();

        for (int k = 0; k < 3; k++) {
            final int kit = k;
            botao(px + pw - 10 - (3 - k) * 52 + 4, py + 6, 48, 16, "Kit " + (k + 1), () -> {
                mod.usarKit(kit);
                PulsarClient.get().save();
                remontar();
            }).ativo = k != mod.kitAtual();
        }
        int by = gy + 4 * CEL + 10;
        botao(gx, by, 9 * CEL, 18, "Copiar do meu inventário", () -> {
            if (minecraft.player == null) return;
            for (int i = 0; i < KitPvp.ESPACOS; i++) layout[i] = KitPvp.modelo(minecraft.player.getInventory().getItem(i));
            salvar();
        }).ativo = minecraft.player != null;
        botao(gx, by + 22, 9 * CEL / 2 - 2, 18, "Limpar", () -> {
            layout = new ItemStack[KitPvp.ESPACOS];
            salvar();
        });
        botao(gx + 9 * CEL / 2 + 2, by + 22, 9 * CEL / 2 - 2, 18, "Fechar", this::onClose);
    }

    private int maxRolagem() {
        int linhas = (paleta.size() + colunas - 1) / colunas;
        return Math.max(0, linhas - linhasVisiveis);
    }

    private void salvar() {
        mod.salvar(mod.kitAtual(), layout);
    }

    // ---------- posições ----------

    /** Espaço do inventário (0 a 35) na posição, ou -1. A barra (0 a 8) fica embaixo, separada. */
    private int espacoEm(double mx, double my) {
        if (mx < gx || mx >= gx + 9 * CEL) return -1;
        int col = (int) (mx - gx) / CEL;
        if (my >= gy && my < gy + 3 * CEL) return 9 + (int) (my - gy) / CEL * 9 + col;
        int barra = gy + 3 * CEL + 4;
        if (my >= barra && my < barra + CEL) return col;
        return -1;
    }

    private int xEspaco(int i) { return gx + (i % 9) * CEL; }

    private int yEspaco(int i) { return i < 9 ? gy + 3 * CEL + 4 : gy + (i / 9 - 1) * CEL; }

    private int paletaEm(double mx, double my) {
        if (mx < ax || mx >= ax + colunas * CEL || my < gy || my >= gy + linhasVisiveis * CEL) return -1;
        int i = ((int) (my - gy) / CEL + rolagem) * colunas + (int) (mx - ax) / CEL;
        return i < paleta.size() ? i : -1;
    }

    // ---------- mouse e teclado ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (cliqueBotoes(e)) return true;
        int botao = e.button();
        int p = paletaEm(e.x(), e.y());
        if (p >= 0 && botao == 0) {
            mao = paleta.get(p).copy();
            return true;
        }
        int s = espacoEm(e.x(), e.y());
        if (s >= 0) {
            if (botao == 1) layout[s] = null;
            else if (mao != null) layout[s] = mao.copy();
            else if (layout[s] != null) {
                mao = layout[s];
                layout[s] = null;
            }
            salvar();
            return true;
        }
        if (botao == 1) mao = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) rolagem = Math.max(0, Math.min(maxRolagem(), rolagem + (sy > 0 ? -1 : 1)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.isEscape() && mao != null) {
            mao = null;
            return true;
        }
        return super.keyPressed(e);
    }

    // ---------- desenho ----------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        Desenho.caixaBorda(g, px, py, px + pw, py + ph, Desenho.BG, Desenho.BORDA, 6);
        g.text(font, "Kit PvP", px + 10, py + 10, Desenho.BEAM, true);
        g.text(font, "Inventário", gx, gy - 11, Desenho.MUTED, false);
        g.text(font, "Itens de PvP", ax, gy - 11, Desenho.MUTED, false);

        ItemStack sobMouse = null;
        int e = espacoEm(mx, my);
        for (int i = 0; i < KitPvp.ESPACOS; i++) {
            int x = xEspaco(i), y = yEspaco(i);
            boolean em = i == e;
            g.fill(x, y, x + CEL - 1, y + CEL - 1, em ? 0xC0142540 : 0xA0060A16);
            Desenho.borda(g, x, y, x + CEL - 1, y + CEL - 1, em ? Desenho.BEAM : 0xFF1A2B48);
            if (em) sobMouse = layout[i];
        }
        int p = paletaEm(mx, my);
        for (int k = 0; k < linhasVisiveis * colunas; k++) {
            int i = rolagem * colunas + k;
            if (i >= paleta.size()) break;
            int x = ax + (k % colunas) * CEL, y = gy + (k / colunas) * CEL;
            if (i == p) {
                g.fill(x, y, x + CEL - 1, y + CEL - 1, 0xC0142540);
                sobMouse = paleta.get(i);
            }
        }
        if (maxRolagem() > 0) {
            int alto = linhasVisiveis * CEL, barra = Math.max(10, alto * linhasVisiveis / (linhasVisiveis + maxRolagem()));
            int y = gy + (alto - barra) * rolagem / maxRolagem();
            g.fill(px + pw - 6, y, px + pw - 4, y + barra, Desenho.BEAM);
        }

        for (int i = 0; i < KitPvp.ESPACOS; i++) if (layout[i] != null) g.fakeItem(layout[i], xEspaco(i) + 1, yEspaco(i) + 1);
        for (int k = 0; k < linhasVisiveis * colunas; k++) {
            int i = rolagem * colunas + k;
            if (i >= paleta.size()) break;
            g.fakeItem(paleta.get(i), ax + (k % colunas) * CEL + 1, gy + (k / colunas) * CEL + 1);
        }

        int by = gy + 4 * CEL + 54;
        String[] dicas = {
                "Clique num item da direita e depois nos espaços.",
                "Botão direito apaga o espaço.",
                "No baú: Shift + botão direito no item.",
                "Vale o tipo e a poção, não o encantamento.",
        };
        for (int i = 0; i < dicas.length && by + i * 10 < py + ph - 4; i++) g.text(font, dicas[i], gx, by + i * 10, Desenho.MUTED, false);
        if (sobMouse != null) g.text(font, sobMouse.getHoverName().getString(), ax, py + ph - 16, Desenho.TEXT, true);

        desenharBotoes(g, mx, my);

        if (mao != null) {
            g.nextStratum();
            g.fakeItem(mao, mx - 8, my - 8);
        }
    }
}
