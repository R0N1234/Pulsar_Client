package dev.pulsarclient.mods;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Contador de Itens: flechas, pérolas, maçãs douradas, poções de arremesso e totens no inventário. */
public class ContadorItens extends HudMod {
    private static final int ROW = 17;
    private static final Item[] ITENS = {Items.ARROW, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.SPLASH_POTION, Items.TOTEM_OF_UNDYING};
    private ItemStack[] icones;

    public ContadorItens() {
        super("contador_itens", "Contador de Itens", "Flechas, pérolas, maçãs, poções e totens no inventário", Category.COMBATE, 10000, 10000, false);
    }

    private ItemStack[] icones() {
        if (icones == null) {
            icones = new ItemStack[ITENS.length];
            for (int i = 0; i < ITENS.length; i++) icones[i] = new ItemStack(ITENS[i]);
        }
        return icones;
    }

    private int[] counts() {
        int[] c = new int[ITENS.length];
        if (mc.player == null) return c;
        var inv = mc.player.getInventory();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack s = inv.getItem(slot);
            if (s.isEmpty()) continue;
            for (int i = 0; i < ITENS.length; i++) if (s.getItem() == ITENS[i]) c[i] += s.getCount();
        }
        return c;
    }

    @Override public int width() { return 18 + font().width("000"); }
    @Override public int height() { return ITENS.length * ROW - 1; }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        int[] c = counts();
        if (background.get()) g.fill(x - 2, y - 2, x + width() + 2, y + height() + 2, BACKGROUND);
        int ry = y;
        ItemStack[] ic = icones();
        for (int i = 0; i < ic.length; i++) {
            int n = preview && c[i] == 0 ? 16 : c[i];
            g.item(ic[i], x, ry);
            g.text(font(), String.valueOf(n), x + 18, ry + 4, n == 0 ? 0xFF6B7490 : accent(), true);
            ry += ROW;
        }
    }
}
