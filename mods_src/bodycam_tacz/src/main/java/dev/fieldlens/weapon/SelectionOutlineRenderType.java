package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;

public final class SelectionOutlineRenderType extends RenderType {
    public static final RenderType TYPE = create(
        "bodycam_selection",
        DefaultVertexFormat.POSITION_COLOR_NORMAL,
        Mode.LINES,
        256,
        false,
        false,
        CompositeState.builder()
            .setShaderState(RENDERTYPE_LINES_SHADER)
            .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
            .setLayeringState(VIEW_OFFSET_Z_LAYERING)
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setOutputState(ITEM_ENTITY_TARGET)
            .setCullState(NO_CULL)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false)
    );

    private SelectionOutlineRenderType() {
        super("bodycam_selection", DefaultVertexFormat.POSITION_COLOR_NORMAL, Mode.LINES, 256, false, false, () -> {}, () -> {});
    }
}
