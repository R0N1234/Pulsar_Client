package dev.pulsarclient;

import dev.pulsarclient.gui.GuiKitPvp;
import dev.pulsarclient.gui.GuiPulsarPanel;
import dev.pulsarclient.hud.GuiHudEditor;
import dev.pulsarclient.mods.FocarJogador;
import dev.pulsarclient.mods.KitPvp;
import dev.pulsarclient.mods.PulsarMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.lang.reflect.Method;

/**
 * Teste automático do CI (só com -Dpulsar.selftest=true): confere os mixins em todas as classes do jogo, abre as telas
 * do Pulsar, cria um mundo, liga todos os mods e abre o inventário. Cada etapa escreve "[Pulsar] Autoteste: ..." no log,
 * que o teste do launcher (launcher/test/versao-26.js) lê para tirar os prints e decidir se passou.
 */
final class Autoteste {
    private static final boolean LIGADO = Boolean.getBoolean("pulsar.selftest");
    private static int etapa;
    private static int espera;
    private static int ticksNoMundo;
    private static int ticksNoInicio;
    private static String falha;

    private Autoteste() {}

    static void log(String s) {
        System.out.println("[Pulsar] Autoteste: " + s);
    }

    private static void falhou(String s, Throwable t) {
        falha = s + (t == null ? "" : " (" + t + ")");
        if (t != null) t.printStackTrace();
        log("FALHOU: " + falha);
        etapa = 99;
    }

    static void tick(PulsarClient p) {
        if (!LIGADO || etapa >= 99) return;
        Minecraft mc = Minecraft.getInstance();
        if (espera > 0) {
            espera--;
            return;
        }
        try {
            switch (etapa) {
                case 0 -> {
                    var tela = mc.gui.screen();
                    if (tela instanceof AccessibilityOnboardingScreen a) {
                        // Primeira abertura da 26.2: a tela de acessibilidade vem antes do menu. onClose() é o botão
                        // "Continuar" (some com fade e abre o menu).
                        log("fechando a tela de acessibilidade da primeira abertura");
                        a.onClose();
                        espera = 40;
                        return;
                    }
                    if (!(tela instanceof TitleScreen)) {
                        if (++ticksNoInicio % 200 == 0)
                            log("esperando o menu, tela atual: " + (tela == null ? "nenhuma" : tela.getClass().getName()));
                        return;
                    }
                    log("menu do jogo aberto");
                    espera = 40;
                    etapa = 1;
                }
                case 1 -> {
                    // Carrega todas as classes que o Pulsar muda: um mixin que não encaixa na 26.2 aparece aqui.
                    MixinEnvironment.getCurrentEnvironment().audit();
                    log("mixins aplicados em todas as classes");
                    abrir(mc, new GuiPulsarPanel(null), "tela painel");
                    etapa = 2;
                }
                case 2 -> {
                    abrir(mc, GuiPulsarPanel.options(null, p.mod(FocarJogador.class)), "tela opcoes");
                    etapa = 3;
                }
                case 3 -> {
                    abrir(mc, new GuiHudEditor(null), "tela editor de hud");
                    etapa = 4;
                }
                case 4 -> {
                    // No menu os itens ainda não têm componentes: o editor do Kit PvP só abre dentro do mundo (etapa 10).
                    if (KitPvp.itensProntos()) {
                        falhou("os itens já têm componentes no menu; o editor do Kit PvP deveria abrir aqui", null);
                        return;
                    }
                    etapa = 5;
                }
                case 5 -> {
                    for (PulsarMod m : p.mods()) m.setEnabled(true);
                    mc.gui.setScreen(null);
                    CreateWorldScreen.openFresh(mc, () -> mc.gui.setScreen(new TitleScreen()));
                    log("criando um mundo");
                    espera = 60;
                    etapa = 6;
                }
                case 6 -> {
                    if (mc.gui.screen() instanceof CreateWorldScreen c) {
                        Method criar = CreateWorldScreen.class.getDeclaredMethod("onCreate");
                        criar.setAccessible(true);
                        criar.invoke(c);
                        etapa = 7;
                    } else if (++ticksNoMundo > 600) {
                        falhou("a tela de criar mundo não abriu", null);
                    }
                }
                case 7 -> {
                    if (mc.level == null || mc.player == null || mc.gui.screen() != null) {
                        if (++ticksNoMundo > 6000) falhou("o mundo não abriu em 5 minutos", null);
                        return;
                    }
                    ticksNoMundo = 0;
                    log("no mundo");
                    espera = 100;
                    etapa = 8;
                }
                case 8 -> {
                    log("hud no mundo (" + PulsarClient.desenhosHud() + " quadros de HUD)");
                    espera = 60;
                    etapa = 9;
                }
                case 9 -> {
                    abrir(mc, new InventoryScreen(mc.player), "inventario");
                    etapa = 10;
                }
                case 10 -> {
                    abrir(mc, new GuiKitPvp(null, p.mod(KitPvp.class)), "tela kit pvp");
                    etapa = 11;
                }
                case 11 -> {
                    mc.gui.setScreen(null);
                    StringBuilder q = new StringBuilder();
                    for (PulsarMod m : p.mods()) if (p.quebrado(m)) q.append(m.id()).append(' ');
                    if (PulsarClient.desenhosHud() == 0) falhou("a HUD do Pulsar não desenhou no mundo", null);
                    else if (!q.isEmpty()) falhou("mods com erro: " + q.toString().trim(), null);
                    else {
                        log("OK (" + p.mods().size() + " mods ligados, nenhum com erro)");
                        etapa = 99;
                    }
                }
                default -> {
                }
            }
        } catch (Throwable t) {
            falhou("etapa " + etapa, t);
        }
    }

    private static void abrir(Minecraft mc, net.minecraft.client.gui.screens.Screen tela, String nome) {
        mc.gui.setScreen(tela);
        log(nome);
        espera = 80;
    }
}
