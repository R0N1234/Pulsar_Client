package dev.pulsarclient.mods;

import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Desenho no mundo pelos gizmos do jogo (caixas e textos virados para a câmera), com a posição suavizada do quadro. */
public final class NoMundo3D {
    private NoMundo3D() {}

    /** Caixa de acerto da entidade, na posição do quadro (sem tremer entre os ticks), aumentada ou diminuída a partir do meio. */
    public static AABB caixa(Entity e, float partial, double escala, double folga) {
        Vec3 agora = e.position();
        Vec3 quadro = e.getPosition(partial);
        AABB bb = e.getBoundingBox().move(quadro.subtract(agora));
        Vec3 c = bb.getCenter();
        double hx = bb.getXsize() / 2 * escala + folga, hy = bb.getYsize() / 2 * escala + folga, hz = bb.getZsize() / 2 * escala + folga;
        return new AABB(c.x - hx, c.y - hy, c.z - hz, c.x + hx, c.y + hy, c.z + hz);
    }

    public static void contorno(AABB bb, int argb, float largura, int preenchimento, boolean atrasDeParede) {
        GizmoStyle estilo = preenchimento != 0 ? GizmoStyle.strokeAndFill(argb, largura, preenchimento) : GizmoStyle.stroke(argb, largura);
        var g = Gizmos.cuboid(bb, estilo);
        if (atrasDeParede) g.setAlwaysOnTop();
    }

    /** Texto virado para a câmera em cima da entidade (ou num ponto), na cor dada. */
    public static void texto(String texto, Vec3 onde, int argb, float escala, boolean atrasDeParede) {
        var g = Gizmos.billboardText(texto, onde, TextGizmo.Style.forColorAndCentered(argb).withScale(escala));
        if (atrasDeParede) g.setAlwaysOnTop();
    }

    public static Vec3 emCima(Entity e, float partial, double acima) {
        return e.getPosition(partial).add(0, e.getBbHeight() + acima, 0);
    }
}
