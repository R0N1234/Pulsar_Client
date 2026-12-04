package dev.pulsarclient.mods;

import dev.pulsarclient.Jogo;
import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.Teclas;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.TeclaDoJogo;
import dev.pulsarclient.settings.TextSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.TreeSet;

/**
 * Inventário: trava itens para não dropar nem tirar do lugar sem querer (mouse no item e a tecla, L no começo)
 * e impede de dropar os tipos de item escolhidos. Tudo passa pelo slotClicked do jogo (InventoryScreenMixin),
 * o ponto por onde todo clique, tecla 1-9 e drop do inventário passa antes de ir para o servidor.
 */
public class Inventario extends PulsarMod implements PulsarClient.Desenhavel {
    private static final int LOCK_COLOR = 0xFFFF6B6B;
    private static final int FORA_DA_JANELA = -999;

    public final KeyMapping lockKey = Teclas.nova("travar_item", GLFW.GLFW_KEY_L);
    private final BoolSetting locking = add(new BoolSetting("travar", "Travar itens no inventário", true));
    private final TeclaDoJogo lockKeySetting = add(new TeclaDoJogo("tecla_travar", "Tecla para travar item", lockKey));
    private final BoolSetting hideEffects = add(new BoolSetting("sem_efeitos", "Esconder os efeitos ao lado do inventário", false));
    private final TextSetting lockedSlots = add(new TextSetting("slots", ""));

    private final BoolSetting swords = add(new BoolSetting("nao_dropar_espadas", "Não dropar espadas", true));
    private final BoolSetting bows = add(new BoolSetting("nao_dropar_arcos", "Não dropar arcos e bestas", false));
    private final BoolSetting rods = add(new BoolSetting("nao_dropar_varas", "Não dropar varas de pesca", false));
    private final BoolSetting axes = add(new BoolSetting("nao_dropar_machados", "Não dropar machados", false));
    private final BoolSetting pickaxes = add(new BoolSetting("nao_dropar_picaretas", "Não dropar picaretas", false));
    private final BoolSetting shovels = add(new BoolSetting("nao_dropar_pas", "Não dropar pás", false));
    private final BoolSetting hoes = add(new BoolSetting("nao_dropar_enxadas", "Não dropar enxadas", false));
    private final BoolSetting apples = add(new BoolSetting("nao_dropar_macas", "Não dropar maçãs douradas", false));
    private final BoolSetting pearls = add(new BoolSetting("nao_dropar_perolas", "Não dropar pérolas do fim", false));
    private final BoolSetting potions = add(new BoolSetting("nao_dropar_pocoes", "Não dropar poções", false));
    private final BoolSetting buckets = add(new BoolSetting("nao_dropar_baldes", "Não dropar baldes de água e lava", false));
    private final BoolSetting maces = add(new BoolSetting("nao_dropar_macas_armas", "Não dropar maças e tridentes", false));
    private final BoolSetting totems = add(new BoolSetting("nao_dropar_totens", "Não dropar totens", false));

    private final TreeSet<Integer> locked = new TreeSet<>();
    private String loadedFrom;
    private long warnUntil;

    public Inventario() {
        super("inventario", "Inventário", "Protege a espada e outros itens contra drop, trava slots e ajusta o inventário", Category.COMBATE, true);
    }

    private TreeSet<Integer> locked() {
        String raw = lockedSlots.get();
        if (!raw.equals(loadedFrom)) {
            loadedFrom = raw;
            locked.clear();
            for (String p : raw.split(",")) {
                try {
                    if (!p.trim().isEmpty()) locked.add(Integer.parseInt(p.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return locked;
    }

    public boolean isLocked(int inventoryIndex) {
        return isEnabled() && locking.get() && locked().contains(inventoryIndex);
    }

    public void toggleLock(int inventoryIndex) {
        TreeSet<Integer> set = locked();
        if (!set.remove(inventoryIndex)) set.add(inventoryIndex);
        StringBuilder sb = new StringBuilder();
        for (int i : set) sb.append(sb.isEmpty() ? "" : ",").append(i);
        lockedSlots.set(sb.toString());
        loadedFrom = lockedSlots.get();
        PulsarClient.get().save();
    }

    public boolean escondeEfeitos() { return isEnabled() && hideEffects.get(); }

    public boolean isProtectedType(ItemStack s) {
        if (!isEnabled() || s == null || s.isEmpty()) return false;
        if (s.is(ItemTags.SWORDS)) return swords.get();
        if (s.is(Items.BOW) || s.is(Items.CROSSBOW)) return bows.get();
        if (s.is(Items.FISHING_ROD)) return rods.get();
        if (s.is(ItemTags.AXES)) return axes.get();
        if (s.is(ItemTags.PICKAXES)) return pickaxes.get();
        if (s.is(ItemTags.SHOVELS)) return shovels.get();
        if (s.is(ItemTags.HOES)) return hoes.get();
        if (s.is(Items.POTION) || s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION)) return potions.get();
        if (s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)) return apples.get();
        if (s.is(Items.ENDER_PEARL)) return pearls.get();
        if (s.is(Items.WATER_BUCKET) || s.is(Items.LAVA_BUCKET)) return buckets.get();
        if (s.is(Items.MACE) || s.is(Items.TRIDENT)) return maces.get();
        if (s.is(Items.TOTEM_OF_UNDYING)) return totems.get();
        return false;
    }

    private boolean doJogador(Slot slot) {
        return slot != null && mc.player != null && slot.container == mc.player.getInventory();
    }

    private void warn(String message) {
        if (System.currentTimeMillis() < warnUntil) return;
        warnUntil = System.currentTimeMillis() + 1500;
        Jogo.avisoNaBarra(message);
    }

    private void warnLock() {
        String tecla = lockKeySetting.get() == 0 ? "a tecla de travar" : lockKeySetting.display();
        warn("Item travado (aperte " + tecla + " no inventário para destravar)");
    }

    /** true = o clique é barrado. Chamado no começo do slotClicked de toda tela de inventário (menos o criativo). */
    public boolean barrarClique(Slot slot, int slotId, int botao, ContainerInput input) {
        if (!isEnabled() || mc.player == null) return false;
        if (locking.get()) {
            if (doJogador(slot) && isLocked(slot.getContainerSlot())) {
                warnLock();
                return true;
            }
            if (input == ContainerInput.SWAP && (botao >= 0 && botao < 9 || botao == 40) && isLocked(botao)) {
                warnLock();
                return true;
            }
        }
        if (input == ContainerInput.THROW && slot != null && isProtectedType(slot.getItem())) {
            warn("Esse item está protegido contra drop (mude no painel do Pulsar)");
            return true;
        }
        if (slot == null && slotId == FORA_DA_JANELA && isProtectedType(mc.player.containerMenu.getCarried())) {
            warn("Esse item está protegido contra drop (mude no painel do Pulsar)");
            return true;
        }
        return false;
    }

    /** Tecla de travar com o mouse em cima de um item. true = tecla usada. */
    public boolean teclaNaTela(KeyEvent e, Slot hovered) {
        if (!isEnabled() || !locking.get() || lockKey.isUnbound() || !lockKey.matches(e)) return false;
        if (doJogador(hovered)) toggleLock(hovered.getContainerSlot());
        return true;
    }

    public void desenharTravas(GuiGraphicsExtractor g, Iterable<Slot> slots, int left, int top) {
        if (!isEnabled() || !locking.get()) return;
        for (Slot slot : slots) if (doJogador(slot) && isLocked(slot.getContainerSlot())) drawLock(g, left + slot.x, top + slot.y);
    }

    /** Drop pela tecla Q fora do inventário: consumido antes do jogo ler, com o item da mão protegido. */
    @Override
    public void tickInicio() {
        if (!isEnabled() || mc.player == null || mc.gui.screen() != null) return;
        int sel = mc.player.getInventory().getSelectedSlot();
        ItemStack held = mc.player.getInventory().getSelectedItem();
        if (held.isEmpty() || !(isLocked(sel) || isProtectedType(held))) return;
        boolean consumed = false;
        while (mc.options.keyDrop.consumeClick()) consumed = true;
        if (!consumed) return;
        if (isLocked(sel)) warnLock();
        else warn("Esse item está protegido contra drop (mude no painel do Pulsar)");
    }

    /** Cadeado nos espaços travados da barra de itens. */
    @Override
    public void desenhar(GuiGraphicsExtractor g) {
        if (!isEnabled() || !locking.get() || mc.player == null || mc.player.isSpectator()) return;
        int x0 = g.guiWidth() / 2 - 91 + 3;
        int y0 = g.guiHeight() - 19;
        for (int i = 0; i < 9; i++) if (isLocked(i)) drawLock(g, x0 + i * 20, y0);
    }

    private static void drawLock(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 16, y + 1, LOCK_COLOR);
        g.fill(x, y + 15, x + 16, y + 16, LOCK_COLOR);
        g.fill(x, y, x + 1, y + 16, LOCK_COLOR);
        g.fill(x + 15, y, x + 16, y + 16, LOCK_COLOR);
        g.fill(x + 10, y + 1, x + 14, y + 2, LOCK_COLOR);
        g.fill(x + 10, y + 1, x + 11, y + 4, LOCK_COLOR);
        g.fill(x + 13, y + 1, x + 14, y + 4, LOCK_COLOR);
        g.fill(x + 9, y + 4, x + 15, y + 8, LOCK_COLOR);
    }
}
