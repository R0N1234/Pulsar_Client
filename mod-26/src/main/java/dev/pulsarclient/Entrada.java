package dev.pulsarclient;

import dev.pulsarclient.mods.ClickTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Teclado, mouse e ataques vindos dos mixins, repassados para os mods. */
public final class Entrada {
    private static final int PRESS = 1;
    private static final List<Consumer<Entity>> ATAQUE = new ArrayList<>();
    private static final List<Consumer<String>> CHAT = new ArrayList<>();

    private Entrada() {}

    /** O mod quer saber de cada ataque do jogador local (antes do pacote ir para o servidor). */
    public static void aoAtacar(Consumer<Entity> c) { ATAQUE.add(c); }

    /** O mod quer ler cada linha que chega no chat (texto puro, sem cores). */
    public static void aoChat(Consumer<String> c) { CHAT.add(c); }

    public static void chat(String linha) {
        for (Consumer<String> c : CHAT) {
            try {
                c.accept(linha);
            } catch (Throwable t) {
                System.err.println("[Pulsar] Erro num ouvinte do chat: " + t);
            }
        }
    }

    public static void tecla(int key, int action) {
        PulsarClient p = PulsarClient.get();
        if (p == null || action != PRESS) return;
        p.pressToggleKey(key);
    }

    public static void botao(int button, int action) {
        PulsarClient p = PulsarClient.get();
        if (p == null || action != PRESS) return;
        if (Minecraft.getInstance().gui.screen() == null) ClickTracker.click(button);
        p.pressToggleKey(button - 100);
    }

    public static void ataque(Player player, Entity alvo) {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player || alvo == null) return;
        for (Consumer<Entity> c : ATAQUE) {
            try {
                c.accept(alvo);
            } catch (Throwable t) {
                System.err.println("[Pulsar] Erro num ouvinte de ataque: " + t);
            }
        }
    }
}
