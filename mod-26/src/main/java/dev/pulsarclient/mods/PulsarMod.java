package dev.pulsarclient.mods;

import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.KeySetting;
import dev.pulsarclient.settings.Setting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base de todo mod do Pulsar (26.2). O id é o mesmo da 1.8.9 e do launcher (launcher/src/mods.js),
 * para o launcher ligar e desligar o mesmo mod nas duas versões.
 */
public abstract class PulsarMod {
    protected final Minecraft mc = Minecraft.getInstance();
    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting> settings = new ArrayList<>();
    private final KeySetting toggleKey = add(new KeySetting("tecla_ligar", "Tecla para ligar e desligar", 0));
    private final BoolSetting favorite = add(new BoolSetting("favorito", "Favorito", false) {
        @Override public boolean visible() { return false; }
    });
    private boolean enabled;

    protected PulsarMod(String id, String name, String description, Category category, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = enabledByDefault;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String description() { return description; }
    public Category category() { return category; }
    public List<Setting> settings() { return Collections.unmodifiableList(settings); }

    public List<Setting> panelSettings() {
        List<Setting> out = new ArrayList<>();
        for (Setting s : settings) if (s.visible()) out.add(s);
        return out;
    }

    public boolean isEnabled() { return enabled; }
    public KeySetting toggleKey() { return toggleKey; }
    public boolean favorite() { return favorite.get(); }
    public void toggleFavorite() { favorite.toggle(); }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        this.enabled = enabled;
        if (enabled) onEnable();
        else onDisable();
    }

    public void toggle() { setEnabled(!enabled); }

    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    /** Aviso curto que o painel mostra em cima das opções do mod. null = nada. */
    public String aviso() { return null; }

    protected void onEnable() {}
    protected void onDisable() {}

    /** Fim de cada tick do cliente, ligado ou não. */
    public void tick() {}

    /** Começo de cada tick do cliente (antes do jogador se mover), ligado ou não. */
    public void tickInicio() {}

    /** Uma tecla (código GLFW) ou botão do mouse (botão - 100) foi apertado no jogo, fora de telas. */
    public void teclaApertada(int codigo) {}

    /** Chamado uma vez quando o mod dá erro e é pausado: desfaz o que ele mudou no jogo. */
    public void onBroken() {}
}
