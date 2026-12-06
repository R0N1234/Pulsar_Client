package dev.pulsarclient.hud;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.gui.Desenho;
import dev.pulsarclient.gui.GuiPulsarPanel;
import dev.pulsarclient.gui.TelaPulsar;
import dev.pulsarclient.mods.HudMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Editor de HUD, aberto pelo painel do Pulsar. Só aparecem os mods de HUD ligados (liga e desliga no painel).
 * Arraste para mover, roda do mouse muda o tamanho e o botão direito abre as opções do mod.
 * A cruz no meio da tela divide os 4 cantos e puxa o HUD como um ímã para alinhar no centro.
 */
public class GuiHudEditor extends TelaPulsar {
    private static final int OUTLINE = 0x887FE7FF;
    private static final int CROSS = 0x307FE7FF;
    private static final int CROSS_ON = 0xD07FE7FF;
    private static final int SNAP = 4;

    private HudMod dragging;
    private double offsetX, offsetY;
    private boolean snappedX, snappedY;

    public GuiHudEditor(Screen parent) {
        super("Editor de HUD", parent);
    }

    @Override
    protected void montar() {}

    private List<HudMod> visible() {
        List<HudMod> out = new ArrayList<>();
        for (HudMod mod : PulsarClient.get().hudMods()) if (mod.isEnabled() && !PulsarClient.get().quebrado(mod)) out.add(mod);
        return out;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
        if (minecraft.level == null) super.extractBackground(g, mx, my, partial);
        else g.fill(0, 0, width, height, 0x55000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        int cx = width / 2, cy = height / 2;
        g.fill(cx, 0, cx + 1, height, dragging != null && snappedX ? CROSS_ON : CROSS);
        g.fill(0, cy, width, cy + 1, dragging != null && snappedY ? CROSS_ON : CROSS);
        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, CROSS_ON);
        if (dragging == null) {
            String ajuda = "Arraste para mover. Roda do mouse muda o tamanho. Botão direito abre as opções.";
            int w = font.width(ajuda) / 2 + 8;
            int y = height - 96;
            g.fill(cx - w, y - 4, cx + w, y + 22, 0x99070B18);
            g.centeredText(font, "Pulsar · Editor de HUD", cx, y, Desenho.BEAM);
            g.centeredText(font, ajuda, cx, y + 11, 0xFFB0BCD8);
        }
        List<HudMod> mods = visible();
        if (mods.isEmpty()) g.centeredText(font, "Nenhum HUD ligado. Ligue os mods de HUD no painel (Shift direito).", cx, cy + 14, 0xFFB0BCD8);
        HudMod hovered = dragging != null ? dragging : modAt(mx, my);
        for (HudMod mod : mods) {
            try {
                PulsarClient.keepOnScreen(mod, width, height);
                Desenho.borda(g, mod.x - 3, mod.y - 3, mod.x + mod.boxWidth() + 3, mod.y + mod.boxHeight() + 3, mod == hovered ? Desenho.BEAM : OUTLINE);
                mod.draw(g, true);
            } catch (Throwable t) {
                PulsarClient.get().fail(mod, t);
            }
        }
        if (hovered != null) {
            String info = hovered.name() + " · " + hovered.sizeText();
            int ty = hovered.y - 13 < 2 ? hovered.y + hovered.boxHeight() + 5 : hovered.y - 13;
            g.text(font, info, hovered.x, ty, 0xFFFFFFFF, true);
        }
    }

    private HudMod modAt(double mx, double my) {
        List<HudMod> mods = visible();
        for (int i = mods.size() - 1; i >= 0; i--) if (mods.get(i).contains(mx, my)) return mods.get(i);
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        HudMod mod = modAt(e.x(), e.y());
        if (mod == null) return false;
        if (e.button() == 1) {
            minecraft.gui.setScreen(GuiPulsarPanel.options(this, mod));
        } else if (e.button() == 0) {
            dragging = mod;
            offsetX = e.x() - mod.x;
            offsetY = e.y() - mod.y;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return false;
        int w = dragging.boxWidth(), h = dragging.boxHeight();
        int cx = width / 2, cy = height / 2;
        int x = (int) Math.round(e.x() - offsetX);
        int y = (int) Math.round(e.y() - offsetY);
        int sx = snap(x, cx - w / 2, cx, cx - w);
        int sy = snap(y, cy - h / 2, cy, cy - h);
        snappedX = sx != Integer.MIN_VALUE;
        snappedY = sy != Integer.MIN_VALUE;
        dragging.x = clamp(snappedX ? sx : x, 2, width - w - 2);
        dragging.y = clamp(snappedY ? sy : y, 2, height - h - 2);
        return true;
    }

    private static int snap(int v, int... targets) {
        for (int t : targets) if (Math.abs(v - t) <= SNAP) return t;
        return Integer.MIN_VALUE;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        snappedX = false;
        snappedY = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy == 0) return false;
        HudMod mod = dragging != null ? dragging : modAt(mx, my);
        if (mod != null) mod.resize(sy > 0 ? 1 : -1);
        return true;
    }

    @Override
    public void removed() {
        PulsarClient.get().save();
    }
}
