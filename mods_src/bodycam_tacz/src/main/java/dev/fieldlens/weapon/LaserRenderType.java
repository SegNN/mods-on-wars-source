package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;

final class LaserRenderType extends RenderType {
    static final RenderType TYPE = create(
        "bodycam_laser",
        DefaultVertexFormat.POSITION_COLOR,
        Mode.QUADS,
        1024,
        false,
        true,
        CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false)
    );

    private LaserRenderType() {
        super("bodycam_laser", DefaultVertexFormat.POSITION_COLOR, Mode.QUADS, 256, false, true, () -> {}, () -> {});
    }
}
