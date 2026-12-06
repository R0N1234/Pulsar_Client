package dev.pulsarclient.mods;

import dev.pulsarclient.settings.ModeSetting;

/** Mods de visual sem estado: o efeito todo está nos mixins, que só perguntam se o mod está ligado. */
public final class VisuaisSimples {
    private VisuaisSimples() {}

    /** Tremor de Dano: tira o balanço da câmera ao levar dano (GameRendererMixin cancela o bobHurt). */
    public static class TremorDano extends PulsarMod {
        public TremorDano() { super("tremor_dano", "Tremor de Dano", "Tira o tremor da câmera ao levar dano", Category.COMBATE, false); }
    }

    /** Supernova: brilho total, como visão noturna só na tela (LightmapMixin). O brilho das opções não muda. */
    public static class Supernova extends PulsarMod {
        public Supernova() { super("supernova", "Supernova", "Brilho total, enxerga no escuro", Category.VISUAL, false); }
    }

    /** Atmosfera: tira a chuva e fixa a hora do dia só para você (LevelMixin e ClockMixin). */
    public static class Atmosfera extends PulsarMod {
        private static final long[] TIMES = {-1, 6000, 12500, 18000};
        private final ModeSetting time = add(new ModeSetting("hora", "Hora do dia", 0, "Do servidor", "Dia", "Pôr do sol", "Noite"));
        private final ModeSetting weather = add(new ModeSetting("tempo", "Chuva e neve", 1, "Do servidor", "Sempre limpo"));

        public Atmosfera() { super("atmosfera", "Atmosfera", "Tira a chuva e fixa a hora do dia só para você", Category.VISUAL, false); }

        public boolean semChuva() { return weather.index() == 1; }

        /** Hora fixa em ticks do dia (0 a 23999), ou -1 para a do servidor. */
        public long hora() { return TIMES[time.index()]; }
    }
}
