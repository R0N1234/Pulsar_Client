package dev.pulsarclient.mods;

import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ModeSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Blindagem: armadura e item na mão com a durabilidade de cada um. Equivale ao Armor Status. */
public class Blindagem extends HudMod {
    private static final int ROW = 17;
    private static final EquipmentSlot[] ARMADURA = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final BoolSetting held = add(new BoolSetting("mao", "Mostrar item na mão", true));
    private final ModeSetting mode = add(new ModeSetting("modo", "Durabilidade", 0, "Restante", "Porcentagem", "Restante/Total"));
    private ItemStack[] preview;

    public Blindagem() {
        super("blindagem", "Blindagem", "Durabilidade da armadura e do item na mão", Category.COMBATE, 10000, 5, false);
    }

    private ItemStack[] exemplo() {
        if (preview == null) preview = new ItemStack[] {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS), new ItemStack(Items.DIAMOND_SWORD)};
        return preview;
    }

    private List<ItemStack> items(boolean preview) {
        List<ItemStack> out = new ArrayList<>();
        if (mc.player == null) {
            if (!preview) return out;
            ItemStack[] ex = exemplo();
            for (int i = 0; i < ex.length; i++) if (i < 4 || held.get()) out.add(ex[i]);
            return out;
        }
        for (EquipmentSlot slot : ARMADURA) {
            ItemStack s = mc.player.getItemBySlot(slot);
            if (!s.isEmpty()) out.add(s);
        }
        ItemStack hand = mc.player.getMainHandItem();
        if (held.get() && !hand.isEmpty()) out.add(hand);
        if (out.isEmpty() && preview) for (int i = 0; i < 4; i++) out.add(exemplo()[i]);
        return out;
    }

    private String text(ItemStack s) {
        if (!s.isDamageableItem()) return s.getCount() > 1 ? String.valueOf(s.getCount()) : "";
        int max = s.getMaxDamage();
        int left = max - s.getDamageValue();
        if (mode.index() == 1) return (left * 100 / Math.max(1, max)) + "%";
        if (mode.index() == 2) return left + "/" + max;
        return String.valueOf(left);
    }

    private int textColor(ItemStack s) {
        if (!s.isDamageableItem()) return WHITE;
        float f = 1f - (float) s.getDamageValue() / Math.max(1, s.getMaxDamage());
        if (f > 0.5f) return accent();
        return f > 0.2f ? 0xFFFFD84A : 0xFFFF5A5A;
    }

    @Override
    public int width() {
        int w = 0;
        for (ItemStack s : items(true)) w = Math.max(w, font().width(text(s)));
        return 18 + Math.max(w, font().width("000"));
    }

    @Override public int height() { return Math.max(ROW, items(true).size() * ROW) - 1; }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        List<ItemStack> list = items(preview);
        if (list.isEmpty()) return;
        if (background.get()) g.fill(x - 2, y - 2, x + width() + 2, y + height() + 2, BACKGROUND);
        int ry = y;
        for (ItemStack s : list) {
            g.item(s, x, ry);
            g.text(font(), text(s), x + 18, ry + 4, textColor(s), true);
            ry += ROW;
        }
    }
}
