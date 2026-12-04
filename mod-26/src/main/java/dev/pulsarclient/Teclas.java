package dev.pulsarclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Teclas do Pulsar em Opções > Controles, na categoria "Pulsar Client".
 * Sem a Fabric API: elas entram no fim da lista de teclas do jogo pelo OptionsMixin, antes do options.txt ser lido.
 */
public final class Teclas {
    public static final KeyMapping.Category CATEGORIA = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("pulsar", "pulsar"));
    private static final List<KeyMapping> TODAS = new ArrayList<>();

    private Teclas() {}

    /** Nova tecla; code é o código GLFW da tecla padrão (InputConstants.UNKNOWN.getValue() = nenhuma). */
    public static KeyMapping nova(String id, int code) {
        KeyMapping k = new KeyMapping("key.pulsar." + id, InputConstants.Type.KEYSYM, code, CATEGORIA);
        TODAS.add(k);
        return k;
    }

    public static KeyMapping[] juntar(KeyMapping[] doJogo) {
        List<KeyMapping> out = new ArrayList<>(List.of(doJogo));
        for (KeyMapping k : TODAS) if (!out.contains(k)) out.add(k);
        return out.toArray(new KeyMapping[0]);
    }
}
