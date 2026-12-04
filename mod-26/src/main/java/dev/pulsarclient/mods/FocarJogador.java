package dev.pulsarclient.mods;

import dev.pulsarclient.Entrada;
import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ColorSetting;
import dev.pulsarclient.settings.KeySetting;
import dev.pulsarclient.settings.SliderSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;

/**
 * Focar Jogador: quando a treta começa (você bate em alguém ou leva hit), aparece um aviso com a cabeça da skin,
 * o nick e a tecla para focar. Com o foco, o nick dele aparece na cor escolhida em cima dele (através de parede,
 * menos agachado) e uma caixa em volta dele enquanto está à vista. Sem ver o jogador por um tempo, o foco sai sozinho.
 */
public class FocarJogador extends HudMod implements PulsarClient.NoMundo {
    private static final int AVISO_TICKS = 20 * 6;
    private static final double ALCANCE_HIT = 6.5;

    private final KeySetting tecla = add(new KeySetting("tecla_focar", "Tecla para focar o jogador", GLFW.GLFW_KEY_V));
    private final ColorSetting destaque = add(new ColorSetting("destaque", "Cor do destaque", ColorSetting.VERMELHO));
    private final SliderSetting semVer = add(new SliderSetting("sem_ver", "Tirar o foco depois de", 30, 5, 120, 5, "s"));
    private final BoolSetting caixa = add(new BoolSetting("caixa", "Caixa em volta do jogador à vista", true));
    private final BoolSetting avisoBater = add(new BoolSetting("aviso_bater", "Perguntar quando você bate em alguém", true));
    private final BoolSetting avisoLevar = add(new BoolSetting("aviso_levar", "Perguntar quando alguém te bate", true));
    private final BoolSetting somAviso = add(new BoolSetting("som", "Som ao focar e ao tirar o foco", true));

    private int ticks;
    private int hurtAntes;
    private UUID candidato;
    private String candidatoNome = "";
    private int avisoAte = -1;
    private UUID foco;
    private String focoNome = "";
    private int vistoEm;

    public FocarJogador() {
        super("focar_jogador", "Focar Jogador", "Na treta, pergunta se quer focar o jogador: o nick fica destacado e uma caixa aparece em volta dele",
                Category.COMBATE, CENTRO, 40, false);
        Entrada.aoAtacar(alvo -> {
            if (isEnabled() && avisoBater.get() && alvo instanceof Player p) perguntar(p);
        });
    }

    public boolean avisando() { return avisoAte >= ticks && candidato != null; }

    public void focar(Player p) {
        if (p == null) {
            if (foco != null) {
                foco = null;
                focoNome = "";
                if (somAviso.get()) tocar(0.7f);
            }
            return;
        }
        foco = p.getUUID();
        focoNome = p.getName().getString();
        vistoEm = ticks;
        avisoAte = -1;
        candidato = null;
        if (somAviso.get()) tocar(1.4f);
        System.out.println("[Pulsar] Focar Jogador: focado em " + focoNome);
    }

    private void tocar(float tom) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, tom));
    }

    private void perguntar(Player p) {
        if (p == null || p == mc.player || p.getUUID().equals(foco)) return;
        candidato = p.getUUID();
        candidatoNome = p.getName().getString();
        avisoAte = ticks + AVISO_TICKS;
    }

    private Player jogador(UUID id) {
        if (id == null || mc.level == null) return null;
        for (AbstractClientPlayer p : mc.level.players()) if (p.getUUID().equals(id) && p.isAlive()) return p;
        return null;
    }

    private Player quemBateu(LocalPlayer eu) {
        Player melhor = null;
        double melhorD = ALCANCE_HIT * ALCANCE_HIT;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p == eu || !p.isAlive()) continue;
            double d = p.distanceToSqr(eu);
            if (p.swinging) d *= 0.25;
            if (d < melhorD) {
                melhorD = d;
                melhor = p;
            }
        }
        return melhor;
    }

    @Override
    public void tick() {
        ticks++;
        LocalPlayer eu = mc.player;
        if (eu == null || mc.level == null || !isEnabled()) {
            foco = null;
            candidato = null;
            hurtAntes = 0;
            return;
        }
        if (eu.hurtTime > hurtAntes && avisoLevar.get()) perguntar(quemBateu(eu));
        hurtAntes = eu.hurtTime;
        if (foco != null) {
            Player p = jogador(foco);
            if (p != null && eu.hasLineOfSight(p)) vistoEm = ticks;
            if (ticks - vistoEm > semVer.getInt() * 20) {
                foco = null;
                focoNome = "";
            }
        }
    }

    /** Tecla do foco: chamada pelo PulsarClient a cada tecla apertada fora de telas. */
    @Override
    public void teclaApertada(int codigo) {
        if (!isEnabled() || codigo == 0 || codigo != tecla.get() || mc.gui.screen() != null || mc.player == null) return;
        if (avisando()) {
            Player c = jogador(candidato);
            if (c != null) focar(c);
            else avisoAte = -1;
        } else if (foco != null) {
            focar(null);
        }
    }

    @Override
    public void noMundo(float partial) {
        Player p = jogador(foco);
        if (p == null || p == mc.getCameraEntity()) return;
        NoMundo3D.texto("§l" + p.getName().getString(), NoMundo3D.emCima(p, partial, 0.8), destaque.argb(0xFF), 0.32f, !p.isCrouching());
        if (caixa.get() && mc.player.hasLineOfSight(p)) {
            NoMundo3D.contorno(NoMundo3D.caixa(p, partial, 1.0, 0.05), destaque.argb(230), 2.5f, 0, false);
        }
    }

    @Override public int width() { return 130; }
    @Override public int height() { return 22; }

    private PlayerSkin skinDe(UUID id) {
        Player p = jogador(id);
        if (p instanceof AbstractClientPlayer acp) return acp.getSkin();
        if (mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(id);
            if (info != null) return info.getSkin();
        }
        return DefaultPlayerSkin.get(id);
    }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        UUID id;
        String nome;
        boolean focadoAgora;
        if (preview) {
            id = mc.player != null ? mc.player.getUUID() : null;
            nome = mc.player != null ? mc.player.getName().getString() : "Jogador";
            focadoAgora = false;
        } else if (avisando()) {
            id = candidato;
            nome = candidatoNome;
            focadoAgora = false;
        } else if (foco != null) {
            id = foco;
            nome = focoNome;
            focadoAgora = true;
        } else return;
        int w = width(), h = height();
        if (background.get()) g.fill(x - 2, y - 2, x + w + 2, y + h + 2, BACKGROUND);
        int cor = focadoAgora ? destaque.argb(0xFF) : accent();
        g.fill(x, y, x + 2, y + h, cor);
        if (id != null) PlayerFaceExtractor.extractRenderState(g, skinDe(id), x + 6, y + 2, 18);
        int tx = x + 28;
        g.text(font(), nome, tx, y + 1, WHITE, true);
        if (focadoAgora) {
            g.text(font(), "§lFOCADO §r§7(" + tecla.display() + " tira)", tx, y + 12, cor, true);
        } else {
            g.text(font(), "Focar jogador?", tx, y + 12, 0xFFC8D2E8, true);
            String t = "[" + tecla.display() + "]";
            int tw = font().width(t);
            g.fill(x + w - tw - 6, y + 10, x + w - 1, y + 21, 0x80000000);
            g.text(font(), t, x + w - tw - 4, y + 12, cor, true);
        }
    }
}
