package dev.pulsarclient.mods;

import dev.pulsarclient.Entrada;
import dev.pulsarclient.settings.ActionSetting;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ModeSetting;
import dev.pulsarclient.settings.SliderSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sequências de Abate (26.2): a cada jogador eliminado por você, o nome da sequência aparece na tela em letras vermelhas
 * com sangue escorrendo, e a voz do Pulsar anuncia (FIRST BLOOD, DOUBLE KILL... GODLIKE).
 * Mesmas regras da 1.8.9: o seu golpe confirmado (o alvo piscou de dano logo depois do clique), a morte de verdade até
 * 5 s depois e ninguém mais batendo nele depois de você; ou o aviso de abate no chat do servidor.
 * As vozes vêm do assets/pulsar/sounds.json (precisa da Fabric API para o jogo carregar os sons do mod).
 * A troca de voz pela pasta pulsar/sons/sequencias da 1.8.9 não veio para a 26.2.
 */
public class Sequencias extends HudMod {
    public static final String[] NOMES = {"first_blood", "double_kill", "triple_kill", "multi_kill", "mega_kill", "ultra_kill",
            "monster_kill", "killing_spree", "rampage", "dominating", "unstoppable", "godlike"};
    public static final String[] TEXTOS = {"FIRST BLOOD", "DOUBLE KILL", "TRIPLE KILL", "MULTI KILL", "MEGA KILL", "ULTRA KILL",
            "MONSTER KILL", "KILLING SPREE", "RAMPAGE", "DOMINATING", "UNSTOPPABLE", "GODLIKE"};
    public static final String[] NOMES_ARENA = {"first_blood", "double_kill", "multi_kill", "mega_kill", "ultra_kill",
            "monster_kill", "ludicrous_kill", "holy_shit"};
    public static final String[] TEXTOS_ARENA = {"FIRST BLOOD", "DOUBLE KILL", "MULTI KILL", "MEGA KILL", "ULTRA KILL",
            "MONSTER KILL", "LUDICROUS KILL", "HOLY SHIT"};
    private static final int VERMELHO = 0xFFE3141E, ESCURO = 0xFF8A0A12, CLARO = 0xFFFF5A5A;
    private static final int JANELA_ABATE = 100;
    private static final int CONFIRMAR = 6;
    private static final int ESPERA_CHAT = 6;
    private static final double PERTO_OUTRO = 6.0;
    private static final int GOTAS = 7;

    private final ModeSetting lista = add(new ModeSetting("lista", "Lista de sequências", 0, "Pulsar", "Arena"));
    private final ModeSetting deteccao = add(new ModeSetting("deteccao", "Como reconhecer o abate", 0, "Jogo e chat do servidor", "Só o chat do servidor", "Só o jogo"));
    private final SliderSetting intervalo = add(new SliderSetting("intervalo", "Tempo entre abates para seguir a sequência", 10, 3, 30, 1, "s"));
    private final SliderSetting duracao = add(new SliderSetting("duracao", "Tempo do texto na tela", 3, 1, 8, 0.5, "s"));
    private final BoolSetting sangue = add(new BoolSetting("sangue", "Sangue escorrendo nas letras", true));
    private final BoolSetting som = add(new BoolSetting("som", "Voz do Pulsar anunciando", true));
    private final SliderSetting volume = add(new SliderSetting("volume", "Volume da voz", 100, 0, 100, 5, "%"));
    private final ActionSetting testar = add(new ActionSetting("testar", "Testar a próxima sequência", this::abate));
    private final ActionSetting testarTodos = add(new ActionSetting("testar_todos", "Testar todos os sons, um por um", this::testarTodos));

    private int ticks;
    private final Map<LivingEntity, Alvo> alvos = new HashMap<>();
    private final Map<String, Integer> pendentes = new HashMap<>();
    private final Map<String, Integer> contados = new HashMap<>();
    private Object mundo;
    private int contagem;
    private int ultimoAbate = -100000;
    private int mostrarAte = -1;
    private long mostrouEm;
    private int indice;
    private long semente;
    private int fila = -1;
    private int proximoTeste;

    public Sequencias() {
        super("sequencias", "Sequências de Abate", "FIRST BLOOD, DOUBLE KILL... GODLIKE na tela, com sangue escorrendo e a voz do Pulsar",
                Category.COMBATE, CENTRO, 80, false);
        Entrada.aoAtacar(this::ataque);
        Entrada.aoChat(this::chat);
    }

    private String[] nomes() { return lista.index() == 1 ? NOMES_ARENA : NOMES; }
    private String[] textos() { return lista.index() == 1 ? TEXTOS_ARENA : TEXTOS; }
    public String textoAtual() { return textos()[Math.min(indice, textos().length - 1)]; }

    public void testarTodos() {
        fila = 0;
        proximoTeste = ticks;
        contagem = 0;
        ultimoAbate = -100000;
    }

    private static final class Alvo {
        int clique = -100000;
        int golpe = -100000;
        int outro = -100000;
        int dano;
    }

    private void ataque(Entity alvo) {
        if (!isEnabled() || mc.player == null) return;
        if (!(alvo instanceof Player p) || alvo == mc.player) return;
        Alvo a = alvos.computeIfAbsent(p, k -> {
            Alvo n = new Alvo();
            n.dano = p.hurtTime;
            return n;
        });
        a.clique = ticks;
    }

    private void chat(String linha) {
        if (!isEnabled() || mc.player == null || deteccao.index() == 2) return;
        String[] r = lerChat(linha, mc.player.getGameProfile().name(), online());
        if (r == null) return;
        String vitima = r[0].toLowerCase(Locale.ROOT);
        if (r[1] == null) {
            if (pendentes.remove(vitima) != null) System.out.println("[Pulsar] Sequências: " + r[0] + " foi de outro jogador (chat)");
            return;
        }
        pendentes.remove(vitima);
        contar(r[0], "chat");
    }

    private Collection<String> online() {
        List<String> nomes = new ArrayList<>();
        if (mc.getConnection() == null) return nomes;
        for (PlayerInfo i : mc.getConnection().getOnlinePlayers()) nomes.add(i.getProfile().name());
        return nomes;
    }

    private static boolean morreu(LivingEntity e) {
        return e.getHealth() <= 0 || e.deathTime > 0;
    }

    @Override
    public void tick() {
        ticks++;
        if (fila >= 0 && ticks >= proximoTeste) {
            if (fila >= nomes().length || !isEnabled()) {
                fila = -1;
            } else {
                mostrar(fila++, 0);
                proximoTeste = ticks + Math.max(50, (int) Math.round(duracao.get() * 20));
            }
        }
        if (mc.player == null || mc.level == null || mc.level != mundo) {
            mundo = mc.level;
            alvos.clear();
            pendentes.clear();
            if (mc.player == null || mc.level == null) contagem = 0;
            return;
        }
        if (!isEnabled()) {
            alvos.clear();
            pendentes.clear();
            return;
        }
        Iterator<Map.Entry<LivingEntity, Alvo>> it = alvos.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LivingEntity, Alvo> e = it.next();
            LivingEntity alvo = e.getKey();
            Alvo a = e.getValue();
            if (alvo.hurtTime > a.dano) {
                if (ticks - a.clique <= CONFIRMAR) a.golpe = ticks;
                else if (outroBatendo(alvo)) a.outro = ticks;
            }
            a.dano = alvo.hurtTime;
            String nome = alvo.getName().getString();
            if (morreu(alvo)) {
                it.remove();
                boolean meu = ticks - a.golpe <= JANELA_ABATE && a.golpe >= a.outro;
                if (meu && deteccao.index() != 1) {
                    pendentes.put(nome.toLowerCase(Locale.ROOT), ticks);
                } else if (!meu && a.golpe > -100000) {
                    System.out.println("[Pulsar] Sequências: " + nome + " morreu, mas o último golpe não foi seu");
                }
            } else if (alvo.isRemoved() || ticks - Math.max(a.clique, a.golpe) > JANELA_ABATE) {
                it.remove();
            }
        }
        Iterator<Map.Entry<String, Integer>> p = pendentes.entrySet().iterator();
        while (p.hasNext()) {
            Map.Entry<String, Integer> e = p.next();
            if (ticks - e.getValue() < ESPERA_CHAT) continue;
            p.remove();
            contar(e.getKey(), "jogo");
        }
        contados.values().removeIf(t -> ticks - t > JANELA_ABATE);
        if (mc.player.getHealth() <= 0 && contagem > 0) {
            contagem = 0;
            ultimoAbate = -100000;
        }
    }

    private boolean outroBatendo(LivingEntity alvo) {
        for (Player p : mc.level.players()) {
            if (p == mc.player || p == alvo || p.isRemoved()) continue;
            if (p.distanceToSqr(alvo) <= PERTO_OUTRO * PERTO_OUTRO && (p.swinging || p.swingTime > 0)) return true;
        }
        return false;
    }

    private void contar(String nome, String fonte) {
        String chave = nome.toLowerCase(Locale.ROOT);
        Integer antes = contados.get(chave);
        if (antes != null && ticks - antes <= JANELA_ABATE) return;
        contados.put(chave, ticks);
        System.out.println("[Pulsar] Sequências: " + nome + " eliminado (" + fonte + ")");
        abate();
    }

    // ---------- abates no chat do servidor ----------

    private static final String NOME = "([A-Za-z0-9_]{1,16})";
    private static final String VERBO = "(?:matou|eliminou|abateu|assassinou|derrubou|finalizou|killed|slew|eliminated|murdered)";
    private static final String MORTO = "(?:foi |was )?(?:morto|morta|eliminad[oa]|abatid[oa]|assassinad[oa]|derrubad[oa]|finalizad[oa]|slain|killed|eliminated|murdered)";
    /** "Você matou Fulano", "You killed Fulano". */
    private static final Pattern VOCE_MATOU = Pattern.compile("(?i)\\b(?:voc[eê]|vc|you)\\s+" + VERBO + "\\s+(?:o jogador\\s+|a jogadora\\s+|the player\\s+)?" + NOME + "\\b");
    /** "Fulano foi morto por Rick", "Fulano was slain by Rick", "Fulano morreu para Rick" (Rick pode ser qualquer um). */
    private static final Pattern MORTO_POR = Pattern.compile("(?i)\\b(?!(?:foi|was)\\b)" + NOME + "(?:\\s*\\([^)]*\\))?\\s+(?:" + MORTO + "|morreu)\\s+(?:por|pelo|pela|para|pra|by)\\s+(?:o jogador\\s+|the player\\s+)?(voc[eê]|[A-Za-z0-9_]{1,16})(?![\\p{L}\\p{N}_])");
    /** "Rick matou Fulano" (o primeiro nome é quem matou). */
    private static final Pattern MATOU = Pattern.compile("(?i)\\b" + NOME + "\\s+" + VERBO + "\\s+(?:o jogador\\s+|a jogadora\\s+|the player\\s+)?" + NOME + "\\b");
    /** Mensagem de jogador: o texto antes do aviso termina com um nick e ":", "»", ">" ou "->". */
    private static final Pattern FALA = Pattern.compile("([A-Za-z0-9_]{3,16})\\s*(?::|»|>|->)");

    /**
     * Lê um aviso de abate do chat. Devolve {vítima, quem matou} com quem matou = seu nick quando foi você,
     * {vítima, null} quando foi outro jogador, ou null quando a linha não é um aviso de abate.
     * online: os nicks do servidor (TAB), para reconhecer mensagens de jogadores; null trata qualquer nick como jogador.
     */
    public static String[] lerChat(String linha, String eu, Collection<String> online) {
        Matcher m = VOCE_MATOU.matcher(linha);
        if (m.find() && !fala(linha, m.start(), online)) return vitima(m.group(1), eu, eu);
        m = MORTO_POR.matcher(linha);
        if (m.find() && !fala(linha, m.start(), online)) {
            String quem = m.group(2);
            boolean fui = quem.equalsIgnoreCase(eu) || quem.matches("(?i)voc[eê]|vc|you");
            return vitima(m.group(1), fui ? eu : null, eu);
        }
        m = MATOU.matcher(linha);
        if (m.find() && !fala(linha, m.start(), online)) {
            String quem = m.group(1);
            if (quem.matches("(?i)voc[eê]|vc|you|que|quem|who")) return null;
            return vitima(m.group(2), quem.equalsIgnoreCase(eu) ? eu : null, eu);
        }
        return null;
    }

    private static String[] vitima(String nome, String matador, String eu) {
        if (nome == null || nome.equalsIgnoreCase(eu) || nome.matches("(?i)voc[eê]|vc|you|o|a|um|uma|the|por|by")) return null;
        return new String[]{nome, matador};
    }

    /** O aviso está dentro de uma mensagem que um jogador mandou no chat ("Nick: ...", "<Nick> ...", "Nick » ..."). */
    private static boolean fala(String linha, int inicio, Collection<String> online) {
        Matcher f = FALA.matcher(linha.substring(0, inicio));
        while (f.find()) {
            if (online == null) return true;
            for (String n : online) if (n.equalsIgnoreCase(f.group(1))) return true;
        }
        return false;
    }

    /** Mais um abate: segue a sequência se foi dentro do intervalo, senão começa de novo. */
    public void abate() {
        contagem = ticks - ultimoAbate <= intervalo.getInt() * 20 ? contagem + 1 : 1;
        ultimoAbate = ticks;
        mostrar(Math.min(contagem, nomes().length) - 1, contagem);
    }

    private void mostrar(int i, int contagemLog) {
        indice = i;
        mostrarAte = ticks + (int) Math.round(duracao.get() * 20);
        mostrouEm = System.currentTimeMillis();
        semente = mostrouEm;
        System.out.println("[Pulsar] Sequências: " + textos()[indice] + (contagemLog > 0 ? " (" + contagemLog + ")" : " (teste)"));
        if (som.get() && volume.get() > 0) {
            SoundEvent voz = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("pulsar", "sequencias." + nomes()[indice]));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(voz, 1f, (float) (volume.get() / 100.0)));
        }
    }

    // ---------- desenho ----------

    private boolean mostrando() {
        return mostrarAte >= ticks;
    }

    @Override public int width() { return font().width("LUDICROUS KILL") * 2 + 8; }
    @Override public int height() { return 34; }

    @Override
    public void render(GuiGraphicsExtractor g, boolean preview) {
        if (!preview && !mostrando()) return;
        String texto = preview ? textos()[3] : textoAtual();
        float t = preview ? 1.5f : (System.currentTimeMillis() - mostrouEm) / 1000f;
        float fim = (float) duracao.get();
        float pop = t < 0.15f ? 1.35f - 0.35f * (t / 0.15f) : 1f;
        float alfa = preview ? 1f : t > fim - 0.5f ? Math.max(0f, (fim - t) / 0.5f) : 1f;
        if (alfa <= 0.02f) return;
        int a = Math.round(alfa * 255);
        int w = width();
        if (background.get()) g.fill(x - 2, y - 2, x + w + 2, y + height() + 2, (a / 2) << 24);
        int tw = font().width(texto) * 2;
        int cx = x + w / 2, cy = y + 9;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(2f * pop, 2f * pop);
        g.text(font(), texto, -tw / 4 + 1, -4 + 1, (a << 24) | (ESCURO & 0xFFFFFF), false);
        g.text(font(), texto, -tw / 4, -4, (a << 24) | (VERMELHO & 0xFFFFFF), false);
        g.pose().popMatrix();
        if (sangue.get()) gotas(g, cx - tw / 2, cy + 6, tw, t, a);
    }

    private void gotas(GuiGraphicsExtractor g, int esquerda, int topo, int largura, float t, int alfaTexto) {
        Random r = new Random(semente);
        for (int i = 0; i < GOTAS; i++) {
            int gx = esquerda + 4 + r.nextInt(Math.max(1, largura - 8));
            float atraso = r.nextFloat() * 0.9f;
            float vel = 6 + r.nextFloat() * 8;
            int gros = 1 + r.nextInt(2);
            float vida = t - atraso;
            if (vida <= 0) continue;
            float queda = Math.min(height() - 12, vel * vida * (1 + vida * 0.6f));
            int fimY = topo + Math.round(queda);
            int a = Math.min(alfaTexto, Math.round(255 * Math.max(0f, 1f - vida / 2.6f)));
            if (a <= 0) continue;
            g.fill(gx, topo - 1, gx + gros, fimY, (a << 24) | (ESCURO & 0xFFFFFF));
            g.fill(gx, topo - 1, gx + gros, topo + Math.round(queda * 0.35f), ((a * 3 / 4) << 24) | (VERMELHO & 0xFFFFFF));
            g.fill(gx - 1, fimY - 1, gx + gros + 1, fimY + 2, (a << 24) | (VERMELHO & 0xFFFFFF));
            g.fill(gx, fimY, gx + 1, fimY + 1, (a << 24) | (CLARO & 0xFFFFFF));
            if (vida > 1.2f) {
                int py = fimY + 3 + Math.round((vida - 1.2f) * 26);
                if (py < y + height() + 2) g.fill(gx, py, gx + gros, py + 2, (a << 24) | (VERMELHO & 0xFFFFFF));
            }
        }
    }
}
