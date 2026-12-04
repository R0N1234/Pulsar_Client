package dev.pulsarclient.gui;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.hud.GuiHudEditor;
import dev.pulsarclient.mods.Category;
import dev.pulsarclient.mods.PulsarMod;
import dev.pulsarclient.settings.ActionSetting;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ColorSetting;
import dev.pulsarclient.settings.KeySetting;
import dev.pulsarclient.settings.ModeSetting;
import dev.pulsarclient.settings.Setting;
import dev.pulsarclient.settings.SliderSetting;
import dev.pulsarclient.settings.TeclaDoJogo;
import dev.pulsarclient.settings.TextSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Painel do Pulsar (Shift direito) na 26.2: categorias à esquerda, mods em cartões e as opções de cada mod.
 * Mesmo layout da 1.8.9, desenhado com caixas e texto do GuiGraphicsExtractor (os ícones viraram letras e símbolos).
 */
public class GuiPulsarPanel extends TelaPulsar {
    private static final int BG = Desenho.BG, SIDEBAR = Desenho.SIDEBAR, CARD = Desenho.CARD, CARD_HOVER = Desenho.CARD_HOVER;
    private static final int FIELD = Desenho.FIELD, BUTTON_OFF = Desenho.BUTTON_OFF, LINE = Desenho.LINE, BEAM = Desenho.BEAM;
    private static final int TEXT = Desenho.TEXT, MUTED = Desenho.MUTED, DIM = Desenho.DIM, DARK = Desenho.DARK, OFF = Desenho.OFF;
    private static final int AMBER = 0xFFFFB347, GOLD = Desenho.GOLD;
    private static final int CARD_H = 74, CARD_MIN_W = 92, ROW_H = 24, GAP = 6;

    private Category category;
    private boolean favorites;
    private PulsarMod open;
    private String busca = "";
    private boolean buscando;
    private int scroll;
    private int barraAgarrada = -1;
    private int ultimoMouseX, ultimoMouseY;
    private int contentHeight;
    private SliderSetting dragging;
    private int dragX, dragW;
    private ActionSetting flashed;
    private long flashUntil;
    private KeySetting listening;
    private TextSetting editing;
    private String digitando = "";
    private ColorSetting picking;
    private float pickH, pickS, pickB;
    private int pickDrag;
    private boolean direct;

    private int px, py, pw, ph, sideW;
    private int mx, mw, top, bottom;

    public GuiPulsarPanel(Screen parent) {
        this(parent, null, null);
    }

    public GuiPulsarPanel(Screen parent, Category category, PulsarMod open) {
        super("Pulsar", parent);
        this.category = category;
        this.open = open;
    }

    /** Só as opções de um mod; "Voltar" e Esc voltam para a tela de antes. */
    public static GuiPulsarPanel options(Screen parent, PulsarMod mod) {
        GuiPulsarPanel p = new GuiPulsarPanel(parent, mod.category(), mod);
        p.direct = true;
        return p;
    }

    @Override
    protected void montar() {
        pw = Math.min(540, width - 16);
        ph = Math.min(320, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        sideW = pw >= 400 ? 104 : 90;
        mx = px + sideW + 10;
        mw = pw - sideW - 22;
        layout();
    }

    private void layout() {
        top = open == null ? py + 32 : py + 46;
        bottom = open == null ? py + ph - 22 : py + ph - 8;
    }

    // ---------- desenho ----------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        ultimoMouseX = mouseX;
        ultimoMouseY = mouseY;
        layout();
        Desenho.caixaBorda(g, px, py, px + pw, py + ph, BG, LINE, 8);
        drawSidebar(g, mouseX, mouseY);
        if (open == null) drawGrid(g, mouseX, mouseY);
        else drawSettings(g, mouseX, mouseY);
        if (picking != null) {
            g.nextStratum();
            drawPicker(g);
        }
        letreiros.keySet().retainAll(letreirosNoQuadro);
        letreirosNoQuadro.clear();
    }

    private void drawSidebar(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Desenho.caixa(g, px + 4, py + 4, px + sideW, py + ph - 4, SIDEBAR, 6);
        Desenho.caixaBorda(g, px + 9, py + 8, px + 33, py + 32, 0xFF0B1630, BEAM, 12);
        g.centeredText(font, "P", px + 21, py + 16, BEAM);
        g.text(font, "Pulsar", px + 38, py + 11, TEXT, false);
        g.text(font, "client " + PulsarClient.MC, px + 38, py + 21, MUTED, false);

        boolean naLista = open == null;
        int y = py + 42;
        y = sideItem(g, "Todos", "▦", naLista && category == null && !favorites, y, mouseX, mouseY);
        y = sideItem(g, "Favoritos", "★", naLista && favorites, y, mouseX, mouseY);
        for (Category c : Category.values()) {
            if (vazia(c)) continue;
            y = sideItem(g, c.label, c.label.substring(0, 1), naLista && !favorites && category == c, y, mouseX, mouseY);
        }
        int by = py + ph - 26;
        if (y + 2 <= by - 12) {
            int on = 0;
            for (PulsarMod m : PulsarClient.get().mods()) if (m.isEnabled()) on++;
            g.centeredText(font, on + " ligados", px + 4 + (sideW - 4) / 2, by - 12, MUTED);
        }
        boolean hover = inside(mouseX, mouseY, px + 10, by, px + sideW - 6, by + 17);
        Desenho.caixaBorda(g, px + 10, by, px + sideW - 6, by + 17, hover ? 0xFF1C2A48 : CARD, hover ? BEAM : LINE, 4);
        g.centeredText(font, "Editar HUD", px + 2 + sideW / 2, by + 5, TEXT);
    }

    /** Categoria sem nenhum mod na 26.2 (o Motor Pulsar da 1.8.9 não veio): não aparece na barra. */
    private static boolean vazia(Category c) {
        for (PulsarMod m : PulsarClient.get().mods()) if (m.category() == c) return false;
        return true;
    }

    private int sideStep() {
        return ph >= 270 ? 17 : 15;
    }

    private int sideItem(GuiGraphicsExtractor g, String label, String icone, boolean selected, int y, int mouseX, int mouseY) {
        int h = sideStep() - 2;
        boolean hover = inside(mouseX, mouseY, px + 8, y, px + sideW - 4, y + h);
        if (selected) Desenho.caixa(g, px + 8, y, px + sideW - 4, y + h, 0x2E7FE7FF, 4);
        else if (hover) Desenho.caixa(g, px + 8, y, px + sideW - 4, y + h, 0x14FFFFFF, 4);
        int c = selected ? BEAM : hover ? TEXT : MUTED;
        g.text(font, icone, px + 13, y + (h - 8) / 2 + 1, c, false);
        g.text(font, Desenho.cortar(label, sideW - 32), px + 27, y + (h - 8) / 2 + 1, c, false);
        return y + sideStep();
    }

    private List<PulsarMod> visibleMods() {
        String q = busca.trim().toLowerCase();
        List<PulsarMod> fav = new ArrayList<>();
        List<PulsarMod> out = new ArrayList<>();
        for (PulsarMod m : PulsarClient.get().mods()) {
            if (favorites && !m.favorite()) continue;
            if (!favorites && category != null && m.category() != category) continue;
            if (!q.isEmpty() && !(m.name() + " " + m.description()).toLowerCase().contains(q)) continue;
            (m.favorite() ? fav : out).add(m);
        }
        fav.addAll(out);
        return fav;
    }

    private int columns() {
        return Math.max(2, Math.min(5, (mw + GAP) / (CARD_MIN_W + GAP)));
    }

    private int cardWidth() {
        return (mw - GAP * (columns() - 1)) / columns();
    }

    private String gridTitle() {
        return favorites ? "Favoritos" : category == null ? "Todos os mods" : category.label;
    }

    private void drawGrid(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, gridTitle(), mx, py + 12, TEXT, false);
        int sx = px + pw - 150;
        Desenho.caixaBorda(g, sx, py + 8, px + pw - 12, py + 24, FIELD, buscando ? BEAM : LINE, 5);
        g.text(font, "⌕", sx + 5, py + 12, buscando ? BEAM : MUTED, false);
        if (busca.isEmpty() && !buscando) g.text(font, "Buscar mod...", sx + 16, py + 12, MUTED, false);
        else g.text(font, fimQueCabe(busca, 118) + (buscando && cursorPisca() ? "_" : ""), sx + 16, py + 12, TEXT, false);

        List<PulsarMod> mods = visibleMods();
        int cols = columns();
        int cw = cardWidth();
        int rows = (mods.size() + cols - 1) / cols;
        contentHeight = rows * (CARD_H + GAP) - GAP;
        clampScroll();

        PulsarMod hovered = null;
        if (mods.isEmpty()) {
            String vazio = favorites ? "Nenhum favorito ainda: clique na estrela de um mod" : "Nenhum mod encontrado";
            g.centeredText(font, vazio, mx + mw / 2, top + 30, MUTED);
        } else {
            boolean inView = mouseY >= top && mouseY < bottom;
            g.enableScissor(mx, top, mx + mw, bottom);
            for (int i = 0; i < mods.size(); i++) {
                int x = mx + (i % cols) * (cw + GAP);
                int y = top + (i / cols) * (CARD_H + GAP) - scroll;
                if (y + CARD_H < top || y > bottom) continue;
                boolean hover = inView && inside(mouseX, mouseY, x, y, x + cw, y + CARD_H);
                if (hover) hovered = mods.get(i);
                drawCard(g, mods.get(i), x, y, cw, hover, mouseX, mouseY);
            }
            g.disableScissor();
            drawScrollbar(g);
        }
        String rodape;
        if (hovered != null) {
            rodape = hovered.description();
        } else {
            int on = 0;
            for (PulsarMod m : mods) if (m.isEnabled()) on++;
            rodape = on + " de " + mods.size() + " ligados  ·  botão direito ou engrenagem abre as opções";
        }
        g.fill(mx, py + ph - 20, mx + mw, py + ph - 19, LINE);
        g.text(font, letreiro(rodape, mw, hovered != null), mx, py + ph - 14, hovered != null ? TEXT : MUTED, false);
    }

    private void drawCard(GuiGraphicsExtractor g, PulsarMod mod, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
        boolean on = mod.isEnabled();
        if (on) Desenho.caixaBorda(g, x, y, x + w, y + CARD_H, hover ? CARD_HOVER : CARD, 0x557FE7FF, 5);
        else Desenho.caixa(g, x, y, x + w, y + CARD_H, hover ? CARD_HOVER : CARD, 5);
        boolean star = hover && inside(mouseX, mouseY, x, y, x + 18, y + 18);
        g.text(font, mod.favorite() ? "★" : "☆", x + 5, y + 5, mod.favorite() ? GOLD : star ? TEXT : hover ? MUTED : DIM, false);
        boolean gear = hover && inside(mouseX, mouseY, x + w - 18, y, x + w, y + 18);
        g.text(font, "⚙", x + w - 13, y + 5, gear ? BEAM : hover ? MUTED : DIM, false);
        int cor = on ? categoryColor(mod.category()) : MUTED;
        int cx = x + w / 2;
        Desenho.caixaBorda(g, cx - 11, y + 8, cx + 11, y + 30, 0xFF0B1222, cor, 11);
        g.centeredText(font, mod.name().substring(0, 1).toUpperCase(), cx, y + 15, cor);
        String nome = letreiro(mod.name(), w - 8, hover);
        g.text(font, nome, x + (w - font.width(nome)) / 2, y + 36, on ? TEXT : MUTED, false);
        if (PulsarClient.get().quebrado(mod)) g.centeredText(font, "com erro", cx, y + 46, AMBER);
        int by = y + CARD_H - 21;
        boolean bh = hover && inside(mouseX, mouseY, x + 5, by, x + w - 5, by + 15);
        Desenho.caixa(g, x + 5, by, x + w - 5, by + 15, on ? (bh ? 0xFFA6F0FF : BEAM) : bh ? 0xFF26304F : BUTTON_OFF, 4);
        String t = on ? "Ligado" : "Desligado";
        g.text(font, t, x + (w - font.width(t)) / 2, by + 4, on ? DARK : MUTED, false);
    }

    private List<Setting> rows() {
        List<Setting> out = new ArrayList<>();
        for (Setting s : open.panelSettings()) if (s != open.toggleKey()) out.add(s);
        return out;
    }

    private boolean wide(Setting s) {
        return s instanceof SliderSetting || s instanceof TextSetting || s instanceof ActionSetting || mw < 360;
    }

    private String headerNote() {
        if (listening == open.toggleKey()) return "Aperte a tecla para ligar e desligar. Esc cancela, Backspace deixa sem tecla";
        String other = conflict(open.toggleKey());
        return other == null ? open.aviso() : "A tecla de ligar e desligar já é usada em: " + other;
    }

    private List<int[]> rowRects(List<Setting> list) {
        List<int[]> out = new ArrayList<>();
        int half = (mw - GAP) / 2;
        int y = headerNote() != null ? 14 : 0;
        int col = 0;
        for (Setting s : list) {
            if (wide(s)) {
                if (col == 1) {
                    y += ROW_H + GAP;
                    col = 0;
                }
                out.add(new int[]{0, y, mw});
                y += ROW_H + GAP;
            } else {
                out.add(new int[]{col * (half + GAP), y, half});
                if (col == 1) {
                    col = 0;
                    y += ROW_H + GAP;
                } else {
                    col = 1;
                }
            }
        }
        if (col == 1) y += ROW_H + GAP;
        contentHeight = Math.max(0, y - GAP);
        return out;
    }

    private void drawSettings(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        boolean backHover = inside(mouseX, mouseY, mx, py + 10, mx + 20, py + 30);
        Desenho.caixa(g, mx, py + 10, mx + 20, py + 30, backHover ? CARD_HOVER : CARD, 5);
        g.text(font, "<", mx + 8, py + 16, backHover ? BEAM : TEXT, false);
        Desenho.caixa(g, mx + 26, py + 8, mx + 50, py + 32, CARD, 5);
        g.centeredText(font, open.name().substring(0, 1).toUpperCase(), mx + 38, py + 16, categoryColor(open.category()));
        int kx = mx + mw - 138;
        boolean headHover = inside(mouseX, mouseY, mx + 50, py + 6, kx - 4, py + 34);
        g.text(font, letreiro(open.name(), kx - mx - 60, headHover), mx + 56, py + 10, TEXT, false);
        g.text(font, letreiro(open.description(), kx - mx - 60, headHover), mx + 56, py + 22, MUTED, false);

        KeySetting tecla = open.toggleKey();
        boolean waiting = listening == tecla;
        boolean keyHover = inside(mouseX, mouseY, kx, py + 11, kx + 62, py + 29);
        Desenho.caixaBorda(g, kx, py + 11, kx + 62, py + 29, keyHover ? CARD_HOVER : FIELD, waiting ? GOLD : conflict(tecla) != null ? AMBER : keyHover ? BEAM : LINE, 5);
        String kt = waiting ? "..." : tecla.get() == 0 ? "NENHUMA" : tecla.display().toUpperCase();
        kt = Desenho.cortar(kt, 56);
        g.text(font, kt, kx + 31 - font.width(kt) / 2, py + 16, waiting ? GOLD : tecla.get() == 0 ? MUTED : BEAM, false);
        int ex = mx + mw - 70;
        boolean on = open.isEnabled();
        boolean enHover = inside(mouseX, mouseY, ex, py + 11, ex + 70, py + 29);
        Desenho.caixa(g, ex, py + 11, ex + 70, py + 29, on ? (enHover ? 0xFFA6F0FF : BEAM) : enHover ? 0xFF26304F : BUTTON_OFF, 5);
        String et = on ? "Ligado" : "Desligado";
        g.text(font, et, ex + 35 - font.width(et) / 2, py + 16, on ? DARK : MUTED, false);
        g.fill(mx, py + 38, mx + mw, py + 39, LINE);

        List<Setting> settings = rows();
        List<int[]> rects = rowRects(settings);
        clampScroll();
        g.enableScissor(mx, top, mx + mw, bottom);
        String note = headerNote();
        if (note != null) g.text(font, Desenho.cortar(note, mw), mx, top - scroll + 2, waiting ? GOLD : AMBER, false);
        if (settings.isEmpty()) {
            g.text(font, "Este mod não tem outras opções.", mx, top - scroll + (note != null ? 20 : 6), MUTED, false);
            g.text(font, "Use os botões acima para ligar, desligar ou escolher uma tecla.", mx, top - scroll + (note != null ? 32 : 18), MUTED, false);
        }
        for (int i = 0; i < settings.size(); i++) {
            int[] r = rects.get(i);
            int y = top - scroll + r[1];
            if (y + ROW_H < top || y > bottom) continue;
            drawRow(g, settings.get(i), mx + r[0], y, r[2], mouseX, mouseY);
        }
        g.disableScissor();
        drawScrollbar(g);
    }

    private int sliderX(int x, int w) { return x + Math.max(90, w * 2 / 5); }
    private int sliderW(int x, int w) { return x + w - 54 - sliderX(x, w); }

    private void drawRow(GuiGraphicsExtractor g, Setting s, int x, int y, int w, int mouseX, int mouseY) {
        boolean hover = mouseY >= top && mouseY < bottom && inside(mouseX, mouseY, x, y, x + w, y + ROW_H);
        int cy = y + 8;
        if (s instanceof ActionSetting) {
            boolean done = flashed == s && System.currentTimeMillis() < flashUntil;
            Desenho.caixaBorda(g, x, y, x + w, y + ROW_H, hover ? CARD_HOVER : CARD, hover ? BEAM : LINE, 5);
            g.centeredText(font, done ? "Feito!" : s.label(), x + w / 2, cy, done ? BEAM : TEXT);
            return;
        }
        Desenho.caixa(g, x, y, x + w, y + ROW_H, hover ? CARD_HOVER : CARD, 5);
        int room = s instanceof BoolSetting ? w - 42 : s instanceof TextSetting ? w - Math.min(180, w / 2) - 16
                : s instanceof KeySetting ? w - 76 : s instanceof ColorSetting ? w - 44
                : s instanceof SliderSetting ? sliderX(x, w) - x - 14 : w - Math.min(100, w / 2) - 14;
        String note = null;
        int noteColor = MUTED;
        if (listening == s) {
            note = "Esc cancela, Backspace limpa";
        } else if (s instanceof KeySetting k) {
            String other = conflict(k);
            if (other != null) {
                note = "Já usada em: " + other;
                noteColor = AMBER;
            }
        }
        if (note != null) {
            g.text(font, letreiro(s.label(), room, hover), x + 8, y + 3, TEXT, false);
            g.text(font, letreiro(note, room, hover), x + 8, y + 13, noteColor, false);
        } else if (font.width(s.label()) <= room) {
            g.text(font, s.label(), x + 8, cy, TEXT, false);
        } else if (hover) {
            g.text(font, letreiro(s.label(), room, true), x + 8, cy, TEXT, false);
        } else {
            String primeira = font.plainSubstrByWidth(s.label(), room);
            int corte = primeira.lastIndexOf(' ');
            if (corte > 0 && corte < s.label().length() - 1) primeira = primeira.substring(0, corte);
            g.text(font, primeira, x + 8, y + 3, TEXT, false);
            String resto = s.label().substring(Math.min(s.label().length(), primeira.length())).trim();
            g.text(font, Desenho.cortar(resto, room), x + 8, y + 13, TEXT, false);
        }
        if (s instanceof BoolSetting b) {
            Desenho.chave(g, x + w - 30, y + 7, 22, 10, b.get(), hover);
        } else if (s instanceof SliderSetting sl) {
            int tx = sliderX(x, w);
            int tw = sliderW(x, w);
            Desenho.caixa(g, tx, y + 11, tx + tw, y + 13, OFF, 1);
            int kx = tx + (int) Math.round(sl.fraction() * tw);
            Desenho.caixa(g, tx, y + 11, kx, y + 13, BEAM, 1);
            Desenho.caixa(g, kx - 4, y + 8, kx + 4, y + 16, TEXT, 4);
            int vx = x + w - 46;
            Desenho.caixa(g, vx, y + 5, vx + 40, y + ROW_H - 5, FIELD, 4);
            String v = Desenho.cortar(sl.display(), 38);
            g.text(font, v, vx + 20 - font.width(v) / 2, cy, BEAM, false);
        } else if (s instanceof ColorSetting c) {
            int sx = x + w - 36;
            Desenho.caixa(g, sx, y + 6, sx + 28, y + ROW_H - 6, picking == s ? BEAM : FIELD, 3);
            Desenho.caixa(g, sx + 2, y + 8, sx + 26, y + ROW_H - 8, c.argb(0xFF), 2);
        } else if (s instanceof ModeSetting m) {
            int bw = Math.min(100, w / 2);
            int bx = x + w - 6 - bw;
            Desenho.caixa(g, bx, y + 4, bx + bw, y + ROW_H - 4, FIELD, 4);
            String v = letreiro(m.get(), bw - 20, hover);
            g.centeredText(font, v, bx + bw / 2, cy, BEAM);
            g.text(font, "<", bx + 4, cy, MUTED, false);
            g.text(font, ">", bx + bw - 9, cy, MUTED, false);
        } else if (s instanceof KeySetting k) {
            boolean waiting = listening == s;
            int kx = x + w - 66;
            if (waiting) Desenho.caixaBorda(g, kx, y + 4, kx + 60, y + ROW_H - 4, FIELD, GOLD, 4);
            else Desenho.caixa(g, kx, y + 4, kx + 60, y + ROW_H - 4, FIELD, 4);
            String kt = Desenho.cortar(waiting ? "..." : k.display(), 56);
            g.centeredText(font, kt, kx + 30, cy, waiting ? GOLD : BEAM);
        } else if (s instanceof TextSetting t) {
            int fw = Math.min(180, w / 2);
            int fx = x + w - 6 - fw;
            Desenho.caixaBorda(g, fx, y + 4, fx + fw, y + ROW_H - 4, FIELD, editing == s ? BEAM : LINE, 4);
            if (editing == s) {
                g.text(font, fimQueCabe(digitando, fw - 14) + (cursorPisca() ? "_" : ""), fx + 4, cy, TEXT, false);
            } else if (t.get().isEmpty()) {
                g.text(font, Desenho.cortar("Clique para escrever", fw - 8), fx + 4, cy, MUTED, false);
            } else {
                g.text(font, font.plainSubstrByWidth(t.get(), fw - 8), fx + 4, cy, TEXT, false);
            }
        }
    }

    /** Onde mais a tecla é usada (nos controles do jogo ou em outro mod do Pulsar), ou null. */
    private String conflict(KeySetting k) {
        int code = k.get();
        if (code == 0) return null;
        KeyMapping own = k instanceof TeclaDoJogo t ? t.bind() : null;
        for (KeyMapping kb : minecraft.options.keyMappings) {
            if (kb == own || TeclaDoJogo.codigo(kb) != code) continue;
            return Component.translatable(kb.getName()).getString();
        }
        for (PulsarMod m : PulsarClient.get().mods()) {
            for (Setting s : m.panelSettings()) {
                if (s == k || !(s instanceof KeySetting ks) || s instanceof TeclaDoJogo || ks.get() != code) continue;
                return s == m.toggleKey() && m.panelSettings().contains(k) ? "ligar e desligar" : m.name();
            }
        }
        return null;
    }

    // ---------- paleta de cores ----------

    private static final int PICK_W = 184, PICK_H = 122, SQ_W = 120, SQ_H = 64;

    private int pickX() { return mx + (mw - PICK_W) / 2; }
    private int pickY() { return Math.max(top, top + (bottom - top - PICK_H) / 2); }

    private void openPicker(ColorSetting c) {
        picking = c;
        float[] hsb = ColorSetting.hsb(c.rgb());
        pickH = hsb[0];
        pickS = hsb[1];
        pickB = hsb[2];
    }

    private void drawPicker(GuiGraphicsExtractor g) {
        int x = pickX(), y = pickY();
        Desenho.caixaBorda(g, x, y, x + PICK_W, y + PICK_H, 0xFA0B1222, BEAM, 6);
        g.text(font, Desenho.cortar(picking.label(), PICK_W - 60), x + 8, y + 7, TEXT, false);
        g.text(font, picking.hex(), x + PICK_W - 8 - font.width(picking.hex()), y + 7, BEAM, false);

        // Quadrado: cada coluna vai da cor (saturação da coluna, brilho cheio) em cima até o preto embaixo.
        int sx = x + 8, sy = y + 20;
        for (int i = 0; i < SQ_W; i++) {
            int cor = 0xFF000000 | ColorSetting.hsb(pickH, i / (float) (SQ_W - 1), 1f);
            g.fillGradient(sx + i, sy, sx + i + 1, sy + SQ_H, cor, 0xFF000000);
        }
        int kx = sx + Math.round(pickS * SQ_W), ky = sy + Math.round((1 - pickB) * SQ_H);
        Desenho.borda(g, kx - 2, ky - 2, kx + 3, ky + 3, pickB > 0.6f ? 0xFF000000 : 0xFFFFFFFF);

        int bx = sx + SQ_W + 6;
        for (int i = 0; i < 6; i++) {
            int a = 0xFF000000 | ColorSetting.hsb(i / 6f, 1f, 1f);
            int b = 0xFF000000 | ColorSetting.hsb((i + 1) / 6f, 1f, 1f);
            g.fillGradient(bx, sy + i * SQ_H / 6, bx + 10, sy + (i + 1) * SQ_H / 6, a, b);
        }
        int hy = sy + Math.round(pickH * SQ_H);
        g.fill(bx - 1, hy - 1, bx + 11, hy + 1, 0xFFFFFFFF);

        int px0 = bx + 16;
        g.fill(px0, sy, x + PICK_W - 8, sy + SQ_H, 0xFF000000 | picking.rgb());
        Desenho.borda(g, px0, sy, x + PICK_W - 8, sy + SQ_H, LINE);

        int ry = sy + SQ_H + 8;
        for (int i = 0; i < ColorSetting.PRONTAS.length; i++) {
            int cx0 = sx + i * 11;
            g.fill(cx0, ry, cx0 + 9, ry + 9, 0xFF000000 | ColorSetting.PRONTAS[i]);
            if (ColorSetting.PRONTAS[i] == picking.rgb()) Desenho.borda(g, cx0 - 1, ry - 1, cx0 + 10, ry + 10, 0xFFFFFFFF);
        }
        g.text(font, "Clique fora da paleta para fechar", sx, ry + 15, MUTED, false);
    }

    private boolean clickPicker(double mouseX, double mouseY) {
        int x = pickX(), y = pickY();
        if (!inside(mouseX, mouseY, x, y, x + PICK_W, y + PICK_H)) return false;
        int sx = x + 8, sy = y + 20, bx = sx + SQ_W + 6;
        if (inside(mouseX, mouseY, sx, sy, sx + SQ_W + 1, sy + SQ_H + 1)) pickDrag = 1;
        else if (inside(mouseX, mouseY, bx - 2, sy, bx + 12, sy + SQ_H + 1)) pickDrag = 2;
        else {
            int ry = sy + SQ_H + 8;
            for (int i = 0; i < ColorSetting.PRONTAS.length; i++) {
                int cx0 = sx + i * 11;
                if (!inside(mouseX, mouseY, cx0, ry, cx0 + 10, ry + 10)) continue;
                picking.set(ColorSetting.PRONTAS[i]);
                openPicker(picking);
            }
            return true;
        }
        dragPicker(mouseX, mouseY);
        return true;
    }

    private void dragPicker(double mouseX, double mouseY) {
        int sx = pickX() + 8, sy = pickY() + 20;
        float fy = Math.max(0f, Math.min(1f, (float) (mouseY - sy) / SQ_H));
        if (pickDrag == 1) {
            pickS = Math.max(0f, Math.min(1f, (float) (mouseX - sx) / SQ_W));
            pickB = 1 - fy;
        } else if (pickDrag == 2) {
            pickH = Math.min(0.999f, fy);
        } else {
            return;
        }
        picking.set(ColorSetting.hsb(pickH, pickS, pickB));
    }

    // ---------- barra de rolagem ----------

    private int barraAltura() {
        int view = bottom - top;
        return Math.max(16, view * view / Math.max(1, contentHeight));
    }

    private int barraTopo() {
        int view = bottom - top;
        return top + (view - barraAltura()) * scroll / Math.max(1, contentHeight - view);
    }

    private boolean naBarra(double mouseX, double mouseY) {
        return contentHeight > bottom - top && mouseX >= px + pw - 10 && mouseX < px + pw && mouseY >= top && mouseY < bottom;
    }

    private void drawScrollbar(GuiGraphicsExtractor g) {
        int view = bottom - top;
        if (contentHeight <= view) return;
        int bh = barraAltura();
        int by = barraTopo();
        boolean sobre = barraAgarrada >= 0 || naBarra(ultimoMouseX, ultimoMouseY);
        Desenho.caixa(g, px + pw - 8, top, px + pw - 4, bottom, sobre ? 0x227FE7FF : 0x117FE7FF, 2);
        Desenho.caixa(g, px + pw - 8, by, px + pw - 4, by + bh, barraAgarrada >= 0 ? 0xFF7FE7FF : sobre ? 0xCC7FE7FF : 0x887FE7FF, 2);
    }

    private void arrastarBarra(double mouseY) {
        int view = bottom - top;
        int livre = view - barraAltura();
        if (livre <= 0) return;
        double novoTopo = mouseY - barraAgarrada - top;
        scroll = (int) Math.round(novoTopo * (contentHeight - view) / livre);
        clampScroll();
    }

    private static int categoryColor(Category c) {
        return switch (c) {
            case COMBATE -> 0xFFFF8A3D;
            case VISUAL -> 0xFF9B7CFF;
            case MOTOR -> 0xFFE8C547;
            case SERVIDORES -> 0xFF6EE7A8;
            case SOCIAL -> 0xFFFF7AB6;
            default -> BEAM;
        };
    }

    // ---------- entrada ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        double mouseX = e.x(), mouseY = e.y();
        int button = e.button();
        if (picking != null) {
            if (!clickPicker(mouseX, mouseY)) picking = null;
            return true;
        }
        if (listening != null) {
            // Botão do meio ou laterais do mouse viram a tecla; clique esquerdo ou direito cancela.
            if (button >= 2) listening.set(button - 100);
            listening = null;
            return true;
        }
        if (editing != null) commitText();
        layout();
        if (button == 0 && naBarra(mouseX, mouseY)) {
            int by = barraTopo();
            barraAgarrada = mouseY >= by && mouseY < by + barraAltura() ? (int) (mouseY - by) : barraAltura() / 2;
            arrastarBarra(mouseY);
            return true;
        }
        if (open == null) buscando = inside(mouseX, mouseY, px + pw - 150, py + 8, px + pw - 12, py + 24);
        if (clickSidebar(mouseX, mouseY)) return true;
        if (mouseY < top) {
            if (open != null && button == 0) {
                int kx = mx + mw - 138, ex = mx + mw - 70;
                if (inside(mouseX, mouseY, mx, py + 8, mx + 22, py + 32)) back();
                else if (inside(mouseX, mouseY, kx, py + 11, kx + 62, py + 29)) listening = open.toggleKey();
                else if (inside(mouseX, mouseY, ex, py + 11, ex + 70, py + 29)) open.toggle();
            }
            return true;
        }
        if (mouseY >= bottom || mouseX < mx || mouseX >= mx + mw) return true;
        if (open == null) clickGrid(mouseX, mouseY, button);
        else clickSettings(mouseX, mouseY, button);
        return true;
    }

    private boolean clickSidebar(double mouseX, double mouseY) {
        if (mouseX < px || mouseX >= px + sideW || mouseY < py || mouseY >= py + ph) return false;
        int y = py + 42;
        int step = sideStep();
        if (mouseY >= y && mouseY < y + step) { select(null, false); return true; }
        y += step;
        if (mouseY >= y && mouseY < y + step) { select(null, true); return true; }
        for (Category c : Category.values()) {
            if (vazia(c)) continue;
            y += step;
            if (mouseY >= y && mouseY < y + step) { select(c, false); return true; }
        }
        int by = py + ph - 26;
        if (inside(mouseX, mouseY, px + 10, by, px + sideW - 6, by + 17)) {
            commitText();
            minecraft.gui.setScreen(new GuiHudEditor(this));
        }
        return true;
    }

    private void select(Category c, boolean fav) {
        commitText();
        favorites = fav;
        listening = null;
        picking = null;
        direct = false;
        category = c;
        open = null;
        scroll = 0;
    }

    private void clickGrid(double mouseX, double mouseY, int button) {
        List<PulsarMod> mods = visibleMods();
        int cols = columns();
        int cw = cardWidth();
        for (int i = 0; i < mods.size(); i++) {
            int x = mx + (i % cols) * (cw + GAP);
            int y = top + (i / cols) * (CARD_H + GAP) - scroll;
            if (!inside(mouseX, mouseY, x, y, x + cw, y + CARD_H)) continue;
            PulsarMod mod = mods.get(i);
            if (button == 0 && inside(mouseX, mouseY, x, y, x + 18, y + 18)) {
                mod.toggleFavorite();
            } else if (button == 1 || inside(mouseX, mouseY, x + cw - 18, y, x + cw, y + 18)) {
                open = mod;
                scroll = 0;
                layout();
            } else if (button == 0) {
                mod.toggle();
            }
            return;
        }
    }

    private void clickSettings(double mouseX, double mouseY, int button) {
        List<Setting> settings = rows();
        List<int[]> rects = rowRects(settings);
        for (int i = 0; i < settings.size(); i++) {
            int[] r = rects.get(i);
            int x = mx + r[0], y = top - scroll + r[1];
            if (!inside(mouseX, mouseY, x, y, x + r[2], y + ROW_H)) continue;
            dragX = sliderX(x, r[2]);
            dragW = sliderW(x, r[2]);
            clickSetting(settings.get(i), mouseX, button);
            return;
        }
    }

    private void clickSetting(Setting s, double mouseX, int button) {
        if (s instanceof BoolSetting b) {
            b.toggle();
        } else if (s instanceof ModeSetting m) {
            if (button == 1) m.previous();
            else m.next();
        } else if (s instanceof ActionSetting a) {
            flashed = a;
            flashUntil = System.currentTimeMillis() + 1500;
            a.run();
        } else if (s instanceof SliderSetting sl) {
            dragging = sl;
            drag(mouseX);
        } else if (s instanceof KeySetting k) {
            listening = k;
        } else if (s instanceof ColorSetting c) {
            openPicker(c);
        } else if (s instanceof TextSetting t) {
            editing = t;
            digitando = t.get();
        }
    }

    private void commitText() {
        if (editing != null) editing.set(digitando);
        editing = null;
    }

    private void drag(double mouseX) {
        dragging.setFraction(Math.max(0, Math.min(1, (mouseX - dragX) / Math.max(1, dragW))));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (barraAgarrada >= 0) {
            arrastarBarra(e.y());
            return true;
        }
        if (dragging != null) drag(e.x());
        if (picking != null) dragPicker(e.x(), e.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        barraAgarrada = -1;
        dragging = null;
        pickDrag = 0;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double sx, double sy) {
        if (sy != 0) {
            scroll += sy > 0 ? -24 : 24;
            clampScroll();
        }
        return true;
    }

    private void clampScroll() {
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - (bottom - top))));
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (picking != null) {
            if (e.isEscape() || key == GLFW.GLFW_KEY_ENTER) picking = null;
            return true;
        }
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) listening.set(0);
            else if (!e.isEscape() && key > 0) listening.set(key);
            listening = null;
            return true;
        }
        if (editing != null) {
            if (e.isEscape()) editing = null;
            else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) commitText();
            else if (key == GLFW.GLFW_KEY_BACKSPACE && !digitando.isEmpty()) digitando = digitando.substring(0, digitando.length() - 1);
            else if (e.isPaste()) colar(true);
            return true;
        }
        if (e.isEscape()) {
            if (buscando) buscando = false;
            else if (open != null) back();
            else onClose();
            return true;
        }
        if (open == null && buscando) {
            if (key == GLFW.GLFW_KEY_BACKSPACE && !busca.isEmpty()) busca = busca.substring(0, busca.length() - 1);
            else if (e.isPaste()) colar(false);
            scroll = 0;
            return true;
        }
        if (PulsarClient.get().keyPanel.matches(e)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    private void colar(boolean noCampo) {
        String c = minecraft.keyboardHandler.getClipboard().replaceAll("[\\r\\n\\t]", " ");
        if (noCampo) digitando = limitar(digitando + c, editing.maxLength());
        else busca = limitar(busca + c, 24);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (!e.isAllowedChatCharacter()) return false;
        if (editing != null) {
            digitando = limitar(digitando + e.codepointAsString(), editing.maxLength());
            return true;
        }
        if (open == null && buscando) {
            busca = limitar(busca + e.codepointAsString(), 24);
            scroll = 0;
            return true;
        }
        return false;
    }

    private static String limitar(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }

    private void back() {
        commitText();
        listening = null;
        picking = null;
        if (direct) {
            onClose();
            return;
        }
        open = null;
        scroll = 0;
        layout();
    }

    @Override
    public void removed() {
        commitText();
        PulsarClient.get().save();
    }

    // ---------- utilidades ----------

    private boolean cursorPisca() {
        return System.currentTimeMillis() / 500 % 2 == 0;
    }

    /** O fim do texto que cabe na largura (para o campo de texto mostrar o que está sendo digitado). */
    private String fimQueCabe(String s, int w) {
        while (!s.isEmpty() && font.width(s) > w) s = s.substring(1);
        return s;
    }

    private final Map<String, Long> letreiros = new HashMap<>();
    private final Set<String> letreirosNoQuadro = new HashSet<>();

    /** Texto que não cabe: sem o mouse termina com "..."; com o mouse em cima ele vai passando. */
    private String letreiro(String s, int w, boolean hover) {
        if (font.width(s) <= w) return s;
        if (!hover) return Desenho.cortar(s, w);
        long agora = System.currentTimeMillis();
        Long desde = letreiros.computeIfAbsent(s, k -> agora);
        letreirosNoQuadro.add(s);
        String volta = s + "     ";
        long t = agora - desde;
        int passo = t < 600 ? 0 : (int) ((t - 600) / 80 % volta.length());
        return font.plainSubstrByWidth(volta.substring(passo) + volta.substring(0, passo), w);
    }

    private static boolean inside(double mouseX, double mouseY, int l, int t, int r, int b) {
        return mouseX >= l && mouseX < r && mouseY >= t && mouseY < b;
    }
}
