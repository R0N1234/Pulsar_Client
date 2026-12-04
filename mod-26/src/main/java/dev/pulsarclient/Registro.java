package dev.pulsarclient;

import dev.pulsarclient.mods.AntiBatata;
import dev.pulsarclient.mods.BarraChefe;
import dev.pulsarclient.mods.Blindagem;
import dev.pulsarclient.mods.CampoColisao;
import dev.pulsarclient.mods.CombatHud;
import dev.pulsarclient.mods.ContadorItens;
import dev.pulsarclient.mods.ContadorTnt;
import dev.pulsarclient.mods.Contorno;
import dev.pulsarclient.mods.Cronometro;
import dev.pulsarclient.mods.Efeitos;
import dev.pulsarclient.mods.FocarJogador;
import dev.pulsarclient.mods.GgAutomatico;
import dev.pulsarclient.mods.Impacto;
import dev.pulsarclient.mods.Inventario;
import dev.pulsarclient.mods.KitPvp;
import dev.pulsarclient.mods.MeuNick;
import dev.pulsarclient.mods.OrbitaLivre;
import dev.pulsarclient.mods.PacoteAtivo;
import dev.pulsarclient.mods.PoeiraEstelar;
import dev.pulsarclient.mods.Propulsao;
import dev.pulsarclient.mods.PulsarMod;
import dev.pulsarclient.mods.Recargas;
import dev.pulsarclient.mods.Sequencias;
import dev.pulsarclient.mods.SimpleHudMods;
import dev.pulsarclient.mods.TeclasPulse;
import dev.pulsarclient.mods.Telescopio;
import dev.pulsarclient.mods.VisuaisSimples;
import dev.pulsarclient.mods.WTap;

import java.util.function.Consumer;

/** Todos os mods do Pulsar na 26.2, na mesma ordem do painel da 1.8.9. */
final class Registro {
    private Registro() {}

    static void todos(Consumer<PulsarMod> add) {
        add.accept(new TeclasPulse());
        add.accept(new SimpleHudMods.FrequenciaCps());
        add.accept(new SimpleHudMods.Fps());
        add.accept(new SimpleHudMods.Latencia());
        add.accept(new SimpleHudMods.Coordenadas());
        add.accept(new SimpleHudMods.Relogio());
        add.accept(new SimpleHudMods.Memoria());
        add.accept(new SimpleHudMods.Bussola());
        add.accept(new SimpleHudMods.Servidor());
        add.accept(new SimpleHudMods.Saturacao());
        add.accept(new BarraChefe());
        add.accept(new PacoteAtivo());
        add.accept(new Cronometro());
        add.accept(new Propulsao());
        // Depois da Propulsão: no começo do tick o W-Tap solta o correr que a Propulsão segurou no fim do tick anterior.
        add.accept(new WTap());
        add.accept(new Blindagem());
        add.accept(new Efeitos());
        add.accept(new CombatHud.Combo());
        add.accept(new CombatHud.Alcance());
        add.accept(new VisuaisSimples.TremorDano());
        add.accept(new CampoColisao());
        add.accept(new ContadorItens());
        add.accept(new ContadorTnt());
        add.accept(new Recargas());
        add.accept(new Impacto());
        add.accept(new Inventario());
        add.accept(new KitPvp());
        add.accept(new AntiBatata());
        add.accept(new FocarJogador());
        add.accept(new Sequencias());
        add.accept(new Telescopio());
        add.accept(new OrbitaLivre());
        add.accept(new MeuNick());
        add.accept(new PoeiraEstelar());
        add.accept(new VisuaisSimples.Supernova());
        add.accept(new Contorno());
        add.accept(new VisuaisSimples.Atmosfera());
        add.accept(new GgAutomatico());
    }
}
