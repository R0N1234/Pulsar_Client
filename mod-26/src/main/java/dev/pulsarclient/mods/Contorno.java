package dev.pulsarclient.mods;

import dev.pulsarclient.PulsarClient;
import dev.pulsarclient.settings.BoolSetting;
import dev.pulsarclient.settings.ColorSetting;
import dev.pulsarclient.settings.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Contorno: cor e espessura da linha em volta do bloco que você está mirando (no lugar do contorno preto do jogo). */
public class Contorno extends PulsarMod implements PulsarClient.NoMundo {
    private final ColorSetting color = add(new ColorSetting("cor", "Cor", ColorSetting.CIANO));
    private final SliderSetting width = add(new SliderSetting("espessura", "Espessura", 2.5, 1, 6, 0.5, ""));
    private final SliderSetting alpha = add(new SliderSetting("opacidade", "Opacidade", 80, 20, 100, 5, "%"));
    private final BoolSetting throughWalls = add(new BoolSetting("atras", "Aparecer atrás de blocos", false));

    public Contorno() {
        super("contorno", "Contorno", "Cor e espessura do contorno do bloco", Category.VISUAL, false);
    }

    @Override
    public void noMundo(float partial) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        if (state.isAir()) return;
        VoxelShape shape = state.getShape(mc.level, pos);
        AABB bb = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
        int a = (int) Math.round(alpha.get() / 100.0 * 255);
        NoMundo3D.contorno(bb.inflate(0.002), color.argb(a), (float) width.get(), 0, throughWalls.get());
    }
}
