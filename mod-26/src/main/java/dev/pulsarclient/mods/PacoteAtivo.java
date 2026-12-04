package dev.pulsarclient.mods;

import dev.pulsarclient.settings.BoolSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.packs.repository.Pack;

import java.util.ArrayList;
import java.util.List;

/** Pacote Ativo: mostra o pacote de texturas em uso (o de cima da lista). Na 26.2 sem o ícone do pacote. */
public class PacoteAtivo extends HudMod {
    private final BoolSetting todos = add(new BoolSetting("todos", "Mostrar quantos pacotes estão ligados", false));

    public PacoteAtivo() {
        super("pacote_ativo", "Pacote Ativo", "Mostra o resource pack em uso", Category.HUD, 5, 184, false);
    }

    /** Os pacotes escolhidos pela pessoa (sem o padrão do jogo e os embutidos obrigatórios). */
    private List<Pack> escolhidos() {
        List<Pack> out = new ArrayList<>();
        for (Pack p : mc.getResourcePackRepository().getSelectedPacks()) {
            if (p.isRequired() || "vanilla".equals(p.getId())) continue;
            out.add(p);
        }
        return out;
    }

    private String nome() {
        List<Pack> l = escolhidos();
        String n = l.isEmpty() ? "Padrão" : l.get(l.size() - 1).getTitle().getString().replaceAll("§.", "");
        if (n.toLowerCase().endsWith(".zip")) n = n.substring(0, n.length() - 4);
        if (todos.get()) n += " (" + l.size() + ")";
        return font().plainSubstrByWidth(n, 150);
    }

    @Override public int width() { return font().width(nome()); }
    @Override public int height() { return 9; }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        if (background.get()) g.fill(x - 2, y - 2, x + width() + 2, y + height() + 2, BACKGROUND);
        g.text(font(), nome(), x, y, accent(), true);
    }
}
