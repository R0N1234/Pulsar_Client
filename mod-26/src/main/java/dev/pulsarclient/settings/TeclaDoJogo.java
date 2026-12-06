package dev.pulsarclient.settings;

import com.google.gson.JsonElement;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Tecla de uma ação do mod (zoom, órbita, cronômetro...) escolhida no painel do mod.
 * É a mesma tecla de Opções > Controles: mudar num lugar muda no outro, e ela fica salva no options.txt do jogo.
 */
public class TeclaDoJogo extends KeySetting {
    private final KeyMapping bind;

    public TeclaDoJogo(String key, String label, KeyMapping bind) {
        super(key, label, 0);
        this.bind = bind;
    }

    public KeyMapping bind() { return bind; }

    @Override
    public int get() {
        return codigo(bind);
    }

    /** O código do Pulsar (GLFW; mouse = botão - 100; 0 = nenhuma) da tecla de um controle do jogo. */
    public static int codigo(KeyMapping kb) {
        if (kb.isUnbound()) return 0;
        InputConstants.Key k = InputConstants.getKey(kb.saveString());
        return k.getType() == InputConstants.Type.MOUSE ? k.getValue() - 100 : k.getType() == InputConstants.Type.KEYSYM ? k.getValue() : 0;
    }

    @Override
    public void set(int code) {
        InputConstants.Key k = code == 0 ? InputConstants.UNKNOWN
                : code < 0 ? InputConstants.Type.MOUSE.getOrCreate(code + 100) : InputConstants.Type.KEYSYM.getOrCreate(code);
        bind.setKey(k);
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    @Override public JsonElement save() { return null; }
    @Override public void load(JsonElement v) {}
}
