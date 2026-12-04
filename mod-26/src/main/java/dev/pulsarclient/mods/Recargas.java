package dev.pulsarclient.mods;

import dev.pulsarclient.settings.BoolSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Recargas: na 26.2 o próprio jogo tem tempo de espera de verdade (pérola, carga de vento, escudo, totem...),
 * mandado pelo servidor. O mod mostra quanto falta de cada um, lido direto das esperas do jogo.
 */
public class Recargas extends HudMod {
    private static final Item[] ITENS = {Items.ENDER_PEARL, Items.WIND_CHARGE, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.SHIELD, Items.MACE};
    private static final int ROW = 17;
    private final BoolSetting som = add(new BoolSetting("som", "Tocar um som quando a espera acabar", true));
    private final boolean[] antes = new boolean[ITENS.length];
    private ItemStack[] icones;

    public Recargas() {
        super("recargas", "Recargas", "Tempo de espera da pérola, carga de vento, maçãs e escudo", Category.COMBATE, 10000, 140, false);
    }

    private ItemStack[] icones() {
        if (icones == null) {
            icones = new ItemStack[ITENS.length];
            for (int i = 0; i < ITENS.length; i++) icones[i] = new ItemStack(ITENS[i]);
        }
        return icones;
    }

    private float falta(int i) {
        return mc.player == null ? 0f : mc.player.getCooldowns().getCooldownPercent(icones()[i], 0f);
    }

    @Override
    public void tick() {
        if (mc.player == null) return;
        for (int i = 0; i < ITENS.length; i++) {
            boolean agora = falta(i) > 0f;
            if (antes[i] && !agora && isEnabled() && som.get()) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f));
            antes[i] = agora;
        }
    }

    private int linhas(boolean preview) {
        if (preview) return 2;
        int n = 0;
        for (int i = 0; i < ITENS.length; i++) if (falta(i) > 0f) n++;
        return n;
    }

    @Override public int width() { return 18 + font().width("100%") + 24; }
    @Override public int height() { return Math.max(1, linhas(true)) * ROW - 1; }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        int n = linhas(preview);
        if (n == 0) return;
        if (background.get()) g.fill(x - 2, y - 2, x + width() + 2, y + n * ROW + 1, BACKGROUND);
        int ry = y;
        int mostrados = 0;
        for (int i = 0; i < ITENS.length && mostrados < n; i++) {
            float f = preview && falta(i) <= 0f ? 0.6f - mostrados * 0.3f : falta(i);
            if (f <= 0f) continue;
            mostrados++;
            g.item(icones()[i], x, ry);
            g.text(font(), Math.round(f * 100) + "%", x + 18, ry + 2, accent(), true);
            int bw = width() - 18;
            g.fill(x + 18, ry + 12, x + 18 + bw, ry + 13, 0x55FFFFFF);
            g.fill(x + 18, ry + 12, x + 18 + Math.round(bw * Math.min(1f, f)), ry + 13, accent());
            ry += ROW;
        }
    }
}
