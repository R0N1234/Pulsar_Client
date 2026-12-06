package dev.pulsarclient.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Base das telas do Pulsar na 26.2: botões chapados desenhados com {@link Desenho} e Esc voltando para a tela anterior. */
public abstract class TelaPulsar extends Screen {
    protected final Screen parent;
    protected final List<Botao> botoes = new ArrayList<>();

    public static final class Botao {
        public final int x, y, w, h;
        public String texto;
        public boolean ativo = true;
        public final Runnable acao;

        Botao(int x, int y, int w, int h, String texto, Runnable acao) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.texto = texto; this.acao = acao;
        }
    }

    protected TelaPulsar(String titulo, Screen parent) {
        super(Component.literal(titulo));
        this.parent = parent;
    }

    protected Botao botao(int x, int y, int w, int h, String texto, Runnable acao) {
        Botao b = new Botao(x, y, w, h, texto, acao);
        botoes.add(b);
        return b;
    }

    @Override
    protected void init() {
        botoes.clear();
        montar();
    }

    /** Monta os botões (chamado no init e quando a tela muda de tamanho). */
    protected abstract void montar();

    protected void remontar() {
        botoes.clear();
        montar();
    }

    protected void desenharBotoes(GuiGraphicsExtractor g, int mx, int my) {
        for (Botao b : botoes) Desenho.botao(g, b.x, b.y, b.w, b.h, b.texto, mx, my, b.ativo);
    }

    /** Clique num botão do Pulsar: true se algum pegou o clique. */
    protected boolean cliqueBotoes(MouseButtonEvent e) {
        if (e.button() != 0) return false;
        for (Botao b : new ArrayList<>(botoes)) {
            if (b.ativo && Desenho.dentro(e.x(), e.y(), b.x, b.y, b.w, b.h)) {
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
                b.acao.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.isEscape()) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
