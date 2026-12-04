package dev.pulsarclient.mods;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.gui.GuiKitPvp;
import dev.pulsarclient.settings.ActionSetting;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ModeSetting;
import dev.pulsarclient.settings.TextSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Kit PvP: a pessoa monta no painel onde cada item de PvP fica no inventário. Com um baú (ou o inventário) aberto,
 * Shift + botão direito num item leva ele direto para o espaço dele; segurando e passando o mouse, cada item que o
 * mouse toca vai para o lugar. Um item por vez, sempre pela mão da pessoa (os mesmos cliques de pegar e soltar),
 * nunca esvaziando o baú sozinho. O item é reconhecido pelo tipo (e a poção pelo efeito), nunca pelo encantamento.
 */
public class KitPvp extends PulsarMod {
    public static final int ESPACOS = 36;
    private static final int SOMBRA = 0xA08B8B8B;

    private final ModeSetting kit = add(new ModeSetting("kit", "Kit em uso", 0, "Kit 1", "Kit 2", "Kit 3"));
    private final ActionSetting montar = add(new ActionSetting("montar", "Montar o layout do kit", this::abrirEditor));
    private final BoolSetting sombra = add(new BoolSetting("sombra", "Sombra do item nos espaços vazios", true));
    private final BoolSetting arrastar = add(new BoolSetting("arrastar", "Segurar e passar o mouse organiza vários", true));
    private final TextSetting[] kits = {add(new TextSetting("kit1", "")), add(new TextSetting("kit2", "")), add(new TextSetting("kit3", ""))};

    private final ItemStack[][] cache = new ItemStack[3][];
    private final String[] cacheDe = new String[3];
    private boolean segurando;
    private Slot ultimoSlot;

    public KitPvp() {
        super("kit_pvp", "Kit PvP", "Monte o inventário do PvP e pegue do baú com Shift + botão direito, cada item no seu lugar", Category.COMBATE, true);
    }

    private void abrirEditor() {
        if (!itensProntos()) {
            // Na 26.2 os componentes dos itens só existem depois de entrar num mundo ou servidor: criar um ItemStack
            // no menu dá "Components not bound yet".
            SystemToast.addOrUpdate(mc.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                    Component.literal("Kit PvP"), Component.literal("Entre num mundo ou servidor para montar o kit."));
            return;
        }
        mc.gui.setScreen(new GuiKitPvp(mc.gui.screen(), this));
    }

    /** Os itens do jogo já têm componentes (só depois de entrar num mundo ou servidor). */
    public static boolean itensProntos() {
        return Items.STONE.builtInRegistryHolder().areComponentsBound();
    }

    public int kitAtual() { return kit.index(); }
    public void usarKit(int i) { kit.set(i); }

    /** "minecraft:diamond_sword" ou "minecraft:splash_potion#minecraft:strong_strength". O encantamento não entra. */
    public static String chave(ItemStack s) {
        if (s == null || s.isEmpty()) return null;
        String base = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        if (pc != null && pc.potion().isPresent()) {
            String pocao = pc.potion().get().unwrapKey().map(k -> k.identifier().toString()).orElse("?");
            return base + "#" + pocao;
        }
        return base;
    }

    /** A mesma chave sem separar poção de beber, splash e prolongada (fica só o efeito). */
    private static String chaveSolta(String chave) {
        if (chave == null || !chave.contains("#")) return chave;
        return "pocao#" + chave.substring(chave.indexOf('#') + 1);
    }

    public static ItemStack deChave(String chave) {
        int h = chave.indexOf('#');
        Identifier id = Identifier.tryParse(h < 0 ? chave : chave.substring(0, h));
        if (id == null) return null;
        Item item = BuiltInRegistries.ITEM.getValue(id);
        if (item == null || item == Items.AIR) return null;
        if (h < 0) return new ItemStack(item);
        Identifier pid = Identifier.tryParse(chave.substring(h + 1));
        if (pid == null) return new ItemStack(item);
        return BuiltInRegistries.POTION.get(pid).<ItemStack>map(p -> PotionContents.createItemStack(item, p)).orElse(new ItemStack(item));
    }

    public static ItemStack modelo(ItemStack s) {
        String c = chave(s);
        return c == null ? null : deChave(c);
    }

    public ItemStack[] layout(int k) {
        String raw = kits[k].get();
        if (cache[k] == null || !raw.equals(cacheDe[k])) {
            ItemStack[] l = new ItemStack[ESPACOS];
            for (String parte : raw.split(";")) {
                int igual = parte.indexOf('=');
                if (igual < 0) continue;
                try {
                    int slot = Integer.parseInt(parte.substring(0, igual).trim());
                    ItemStack s = deChave(parte.substring(igual + 1).trim());
                    if (slot >= 0 && slot < ESPACOS && s != null) l[slot] = s;
                } catch (NumberFormatException ignored) {
                }
            }
            cache[k] = l;
            cacheDe[k] = raw;
        }
        return cache[k];
    }

    public ItemStack[] layout() { return layout(kitAtual()); }

    public void salvar(int k, ItemStack[] l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ESPACOS && i < l.length; i++) {
            String c = chave(l[i]);
            if (c == null) continue;
            sb.append(sb.isEmpty() ? "" : ";").append(i).append('=').append(c);
        }
        kits[k].set(sb.toString());
        cache[k] = null;
        PulsarClient.get().save();
    }

    public static List<ItemStack> paleta() {
        List<ItemStack> p = new ArrayList<>();
        Item[] itens = {
                Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS,
                Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS,
                Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS,
                Items.CHAINMAIL_HELMET, Items.GOLDEN_HELMET, Items.LEATHER_HELMET,
                Items.NETHERITE_SWORD, Items.DIAMOND_SWORD, Items.IRON_SWORD, Items.STONE_SWORD, Items.GOLDEN_SWORD, Items.WOODEN_SWORD,
                Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.MACE, Items.TRIDENT,
                Items.NETHERITE_PICKAXE, Items.DIAMOND_PICKAXE, Items.IRON_PICKAXE,
                Items.BOW, Items.CROSSBOW, Items.ARROW, Items.FISHING_ROD, Items.SHIELD, Items.TOTEM_OF_UNDYING,
                Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL, Items.WIND_CHARGE,
                Items.WATER_BUCKET, Items.LAVA_BUCKET, Items.FLINT_AND_STEEL, Items.EXPERIENCE_BOTTLE,
                Items.END_CRYSTAL, Items.OBSIDIAN, Items.RESPAWN_ANCHOR, Items.GLOWSTONE,
                Items.COOKED_BEEF, Items.GOLDEN_CARROT, Items.MUSHROOM_STEW, Items.SNOWBALL, Items.EGG,
                Items.COBBLESTONE, Items.OAK_PLANKS, Items.COBWEB, Items.TNT,
        };
        for (Item i : itens) p.add(new ItemStack(i));
        List<Holder<Potion>> pocoes = List.of(Potions.STRONG_STRENGTH, Potions.STRONG_SWIFTNESS, Potions.STRONG_HEALING,
                Potions.LONG_FIRE_RESISTANCE, Potions.STRONG_REGENERATION);
        for (Holder<Potion> h : pocoes) {
            p.add(PotionContents.createItemStack(Items.POTION, h));
            p.add(PotionContents.createItemStack(Items.SPLASH_POTION, h));
        }
        return Collections.unmodifiableList(p);
    }

    // ---------- levar o item para o lugar ----------

    private int espacoDe(Slot s) {
        if (s == null || mc.player == null || s.container != mc.player.getInventory()) return -1;
        int i = s.getContainerSlot();
        return i >= 0 && i < ESPACOS ? i : -1;
    }

    private Slot slotDoEspaco(AbstractContainerMenu menu, int espaco) {
        for (Slot s : menu.slots) if (espacoDe(s) == espaco) return s;
        return null;
    }

    private static boolean combina(String layout, String item, boolean solta) {
        if (layout == null || item == null) return false;
        return solta ? chaveSolta(layout).equals(chaveSolta(item)) : layout.equals(item);
    }

    private int destino(ItemStack pilha, int origem) {
        ItemStack[] l = layout();
        String c = chave(pilha);
        var inv = mc.player.getInventory();
        for (int passo = 0; passo < 2; passo++) {
            boolean solta = passo == 1;
            int juntar = -1;
            for (int i = 0; i < ESPACOS; i++) {
                if (i == origem || !combina(chave(l[i]), c, solta)) continue;
                ItemStack la = inv.getItem(i);
                if (la.isEmpty() || !combina(chave(l[i]), chave(la), solta)) return i;
                if (juntar < 0 && la.isStackable() && la.getCount() < la.getMaxStackSize() && ItemStack.isSameItemSameComponents(la, pilha)) juntar = i;
            }
            if (juntar >= 0) return juntar;
        }
        return -1;
    }

    private void clicar(AbstractContainerMenu menu, Slot s) {
        mc.gameMode.handleContainerInput(menu.containerId, s.index, 0, ContainerInput.PICKUP, mc.player);
    }

    public boolean levar(AbstractContainerMenu menu, Slot de) {
        if (mc.player == null || mc.gameMode == null || de == null || !de.hasItem() || !menu.getCarried().isEmpty()) return false;
        ItemStack pilha = de.getItem().copy();
        int origem = espacoDe(de);
        ItemStack[] l = layout();
        if (origem >= 0 && combina(chave(l[origem]), chave(pilha), true)) return true;
        int alvo = destino(pilha, origem);
        if (alvo < 0) return false;
        Slot para = slotDoEspaco(menu, alvo);
        if (para == null) return false;
        clicar(menu, de);
        clicar(menu, para);
        if (!menu.getCarried().isEmpty()) {
            Slot sobra = null;
            if (!ItemStack.isSameItem(menu.getCarried(), pilha)) {
                for (int i = ESPACOS - 1; i >= 0 && sobra == null; i--) {
                    if (l[i] != null || !mc.player.getInventory().getItem(i).isEmpty()) continue;
                    sobra = slotDoEspaco(menu, i);
                }
            }
            clicar(menu, sobra != null ? sobra : de);
        }
        return true;
    }

    // ---------- na tela do baú e do inventário (ContainerScreenMixin) ----------

    /** Shift + botão direito apertado num slot: true = o mod levou o item (o clique não vai para o jogo). */
    public boolean apertou(AbstractContainerScreen<?> tela, Slot s) {
        if (!isEnabled() || !mc.hasShiftDown()) return false;
        if (!levar(tela.getMenu(), s)) return false;
        segurando = true;
        ultimoSlot = s;
        return true;
    }

    /** Soltou o botão direito: o soltar do clique tratado pelo mod também não vai para o jogo. */
    public boolean soltou() {
        boolean era = segurando;
        segurando = false;
        ultimoSlot = null;
        return era;
    }

    public void desenharNaTela(AbstractContainerScreen<?> tela, GuiGraphicsExtractor g, int left, int top) {
        if (!isEnabled() || mc.player == null) return;
        if (segurando && arrastar.get()) {
            if (!mc.mouseHandler.isRightPressed() || !mc.hasShiftDown()) segurando = false;
            else {
                Slot s = slotNoMouse(tela, left, top);
                if (s != null && s != ultimoSlot && s.hasItem()) {
                    ultimoSlot = s;
                    levar(tela.getMenu(), s);
                }
            }
        }
        if (!sombra.get()) return;
        ItemStack[] l = layout();
        for (Slot s : tela.getMenu().slots) {
            int i = espacoDe(s);
            if (i < 0 || l[i] == null || s.hasItem()) continue;
            int x = left + s.x, y = top + s.y;
            g.fakeItem(l[i], x, y);
            g.fill(x, y, x + 16, y + 16, SOMBRA);
        }
    }

    private Slot slotNoMouse(AbstractContainerScreen<?> tela, int left, int top) {
        double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
        double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
        for (Slot s : tela.getMenu().slots) {
            if (mx >= left + s.x - 1 && mx < left + s.x + 17 && my >= top + s.y - 1 && my < top + s.y + 17) return s;
        }
        return null;
    }
}
