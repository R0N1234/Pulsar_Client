package dev.pulsarclient.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * Uma tecla escolhida no painel. Na 26.2 o código é o do GLFW (o mesmo do Minecraft novo):
 * maior que zero é tecla do teclado, negativo é botão do mouse (botão - 100) e zero é nenhuma.
 * O config da 26.2 fica na pasta dela (instancia-26.2), separado do config da 1.8.9, que usa os códigos do LWJGL 2.
 */
public class KeySetting extends Setting {
    private int code;

    public KeySetting(String key, String label, int code) {
        super(key, label);
        this.code = code;
    }

    public int get() { return code; }
    public void set(int code) { this.code = code; }

    public String display() {
        return nome(get());
    }

    public static String nome(int code) {
        if (code == 0) return "Nenhuma";
        InputConstants.Key k = code < 0 ? InputConstants.Type.MOUSE.getOrCreate(code + 100) : InputConstants.Type.KEYSYM.getOrCreate(code);
        return k.getDisplayName().getString();
    }

    @Override public JsonElement save() { return new JsonPrimitive(code); }
    @Override public void load(JsonElement v) { if (v.isJsonPrimitive()) code = v.getAsInt(); }
}
