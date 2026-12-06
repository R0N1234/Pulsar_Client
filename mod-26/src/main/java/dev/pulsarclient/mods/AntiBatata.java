package dev.pulsarclient.mods;

import dev.pulsarclient.Entrada;
import dev.pulsarclient.Jogo;
import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.hud.GuiHudEditor;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ColorSetting;
import dev.pulsarclient.settings.ModeSetting;
import dev.pulsarclient.settings.SliderSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Anti-Batata: avisa quando a regeneração da maçã dourada vai acabar, com contagem (arrastável no editor de HUD)
 * e/ou a tela piscando. Comer sozinho (desligado de fábrica): faltando pouco, com espada na mão e batendo,
 * troca para a maçã da barra, come e volta para a espada. Uma vez por efeito.
 */
public class AntiBatata extends HudMod implements PulsarClient.Desenhavel {
    private static final int CONTAGEM = 0, PISCAR = 1, OS_DOIS = 2, NENHUM = 3;
    private static final int ACABOU_TICKS = 30;
    private static final int COMBATE_TICKS = 30;

    private final ModeSetting aviso = add(new ModeSetting("aviso", "Aviso quando a regeneração for acabar", OS_DOIS, "Contagem", "Piscar", "Os dois", "Nenhum"));
    private final SliderSetting antes = add(new SliderSetting("segundos", "Começar o aviso faltando", 3, 1, 10, 1, "s"));
    private final ModeSetting onde = add(new ModeSetting("onde_piscar", "Onde piscar", 0, "Tela toda", "Só as bordas"));
    private final ColorSetting corPisca = add(new ColorSetting("cor_piscar", "Cor do pisca", ColorSetting.VERMELHO));
    private final SliderSetting forca = add(new SliderSetting("forca_piscar", "Força do pisca", 30, 10, 80, 5, "%"));
    private final BoolSetting som = add(new BoolSetting("som", "Bipe a cada segundo da contagem", true));
    private final BoolSetting acabou = add(new BoolSetting("aviso_acabou", "Mostrar \"Acabou!\" quando a regeneração terminar", true));
    private final BoolSetting comer = add(new BoolSetting("comer_sozinho", "Comer a maçã sozinho com espada na mão e batendo (alguns servidores proíbem)", false));
    private final SliderSetting comerFaltando = add(new SliderSetting("comer_faltando", "Comer faltando", 1, 0.5, 3, 0.5, "s"));
    private final ModeSetting qualMaca = add(new ModeSetting("qual_maca", "Qual maçã comer", 0, "Dourada (encantada se acabar)", "Só a dourada", "Só a encantada"));

    private int ticks;
    private int restante = -1;
    private boolean tentou;
    private int acabouTicks;
    private int ultimoSegundo = -1;
    private int ultimoAtaque = -1000;
    private int comendo = -1;
    private int slotAntes = -1;
    private int slotMaca = -1;
    private int macasAntes;
    private ItemStack maca;

    public AntiBatata() {
        super("anti_batata", "Anti-Batata", "Avisa quando a regeneração da maçã dourada vai acabar (contagem ou tela piscando) e pode comer outra sozinho",
                Category.COMBATE, CENTRO, 70, false);
        Entrada.aoAtacar(alvo -> ultimoAtaque = ticks);
    }

    private int antesTicks() { return antes.getInt() * 20; }
    private boolean mostraContagem() { return aviso.index() == CONTAGEM || aviso.index() == OS_DOIS; }
    private boolean pisca() { return aviso.index() == PISCAR || aviso.index() == OS_DOIS; }
    private boolean avisando() { return restante > 0 && restante <= antesTicks(); }

    @Override
    public void tick() {
        ticks++;
        LocalPlayer p = mc.player;
        if (p == null || !isEnabled() || !p.isAlive()) {
            pararDeComer();
            restante = -1;
            tentou = false;
            acabouTicks = 0;
            ultimoSegundo = -1;
            return;
        }
        MobEffectInstance regen = p.getEffect(MobEffects.REGENERATION);
        int agora = regen == null ? -1 : regen.getDuration();
        if (agora < 0 && restante >= 0 && restante <= 10) acabouTicks = ACABOU_TICKS;
        if (agora > restante) tentou = false;
        restante = agora;
        if (acabouTicks > 0) acabouTicks--;

        if (avisando() && aviso.index() != NENHUM) {
            int segundo = (restante + 19) / 20;
            if (segundo != ultimoSegundo) {
                ultimoSegundo = segundo;
                if (som.get()) {
                    float tom = 0.8f + 0.4f * Math.max(0, antes.getInt() - segundo) / Math.max(1, antes.getInt());
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, tom));
                }
            }
        } else {
            ultimoSegundo = -1;
        }

        if (comendo >= 0) {
            continuarComendo(p);
            return;
        }
        if (comer.get() && !tentou && restante > 0 && restante <= Math.round(comerFaltando.get() * 20) && mc.gui.screen() == null && emCombate(p)) {
            tentou = true;
            comecarAComer(p);
        }
    }

    private boolean emCombate(LocalPlayer p) {
        if (!p.getMainHandItem().is(ItemTags.SWORDS)) return false;
        return mc.options.keyAttack.isDown() || ticks - ultimoAtaque <= COMBATE_TICKS;
    }

    private int acharMaca(LocalPlayer p) {
        int dourada = -1, encantada = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.GOLDEN_APPLE) && dourada < 0) dourada = i;
            if (s.is(Items.ENCHANTED_GOLDEN_APPLE) && encantada < 0) encantada = i;
        }
        return switch (qualMaca.index()) {
            case 1 -> dourada;
            case 2 -> encantada;
            default -> dourada >= 0 ? dourada : encantada;
        };
    }

    private void comecarAComer(LocalPlayer p) {
        int slot = acharMaca(p);
        if (slot < 0) return;
        slotAntes = p.getInventory().getSelectedSlot();
        slotMaca = slot;
        macasAntes = p.getInventory().getItem(slot).getCount();
        p.getInventory().setSelectedSlot(slot);
        Jogo.clicar(mc.options.keyUse);
        comendo = 0;
        System.out.println("[Pulsar] Anti-Batata: comendo a maçã do espaço " + (slot + 1) + " com " + restante + " ticks de regeneração");
    }

    private void continuarComendo(LocalPlayer p) {
        comendo++;
        ItemStack s = p.getInventory().getItem(slotMaca);
        boolean ehMaca = s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE);
        boolean comeu = !ehMaca || s.getCount() < macasAntes;
        boolean parou = comendo > 8 && !p.isUsingItem();
        if (comeu || parou || comendo > 60 || mc.gui.screen() != null || p.getInventory().getSelectedSlot() != slotMaca) {
            pararDeComer();
            return;
        }
        mc.options.keyUse.setDown(true);
    }

    private void pararDeComer() {
        if (comendo < 0) return;
        comendo = -1;
        Jogo.soltar(mc.options.keyUse);
        if (mc.player != null && mc.player.getInventory().getSelectedSlot() == slotMaca && slotAntes >= 0 && slotAntes < 9) {
            mc.player.getInventory().setSelectedSlot(slotAntes);
        }
    }

    @Override protected void onDisable() { pararDeComer(); }
    @Override public void onBroken() { pararDeComer(); }

    @Override public int width() { return 84; }
    @Override public int height() { return 20; }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        float segundos;
        boolean fim = false;
        if (preview) segundos = antes.getInt() * 0.8f;
        else if (mostraContagem() && avisando()) segundos = restante / 20f;
        else if (acabou.get() && aviso.index() != NENHUM && acabouTicks > 0) {
            segundos = 0;
            fim = true;
        } else return;
        if (maca == null) maca = new ItemStack(Items.GOLDEN_APPLE);
        if (background.get()) g.fill(x - 2, y - 2, x + width() + 2, y + height() + 2, BACKGROUND);
        g.item(maca, x, y + 2);
        if (fim) {
            g.text(font(), "Acabou!", x + 22, y + 2, corPisca.argb(0xFF), true);
            g.text(font(), "Regeneração", x + 22, y + 11, WHITE, true);
            return;
        }
        boolean ultimo = segundos <= 1f && (System.currentTimeMillis() / 150) % 2 == 0;
        g.pose().pushMatrix();
        g.pose().translate(x + 22, y + 1);
        g.pose().scale(2f, 2f);
        g.text(font(), String.format("%.1fs", segundos), 0, 0, ultimo ? WHITE : accent(), true);
        g.pose().popMatrix();
        int bx = x + 22, bw = width() - 22;
        float total = Math.max(1, antes.getInt());
        g.fill(bx, y + 18, bx + bw, y + 19, 0x55FFFFFF);
        g.fill(bx, y + 18, bx + Math.round(bw * Math.min(1f, segundos / total)), y + 19, accent());
    }

    /** O pisca, por cima do jogo. */
    @Override
    public void desenhar(GuiGraphicsExtractor g) {
        if (!isEnabled() || !pisca() || mc.player == null || mc.gui.screen() instanceof GuiHudEditor) return;
        float intensidade;
        if (avisando()) {
            double hz = restante <= 20 ? 4 : 2;
            intensidade = 0.675f + 0.325f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * hz * 2 * Math.PI);
        } else if (acabou.get() && acabouTicks > 0) {
            intensidade = acabouTicks / (float) ACABOU_TICKS;
        } else return;
        int alfa = Math.round((float) (forca.get() / 100.0) * 255 * intensidade);
        if (alfa <= 2) return;
        int w = g.guiWidth(), h = g.guiHeight();
        if (onde.index() == 0) {
            g.fill(0, 0, w, h, corPisca.argb(alfa));
            return;
        }
        int faixas = 12;
        for (int i = 0; i < faixas; i++) {
            int c = corPisca.argb(alfa * (faixas - i) / faixas);
            int d = i * 2;
            g.fill(d, d, w - d, d + 2, c);
            g.fill(d, h - d - 2, w - d, h - d, c);
            g.fill(d, d + 2, d + 2, h - d - 2, c);
            g.fill(w - d - 2, d + 2, w - d, h - d - 2, c);
        }
    }
}
