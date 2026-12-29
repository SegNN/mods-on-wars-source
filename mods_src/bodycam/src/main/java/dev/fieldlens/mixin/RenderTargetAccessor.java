package dev.fieldlens.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({RenderTarget.class})
public interface RenderTargetAccessor {
    @Accessor("colorTextureId")
    void bodycam$color(int var1);

    @Accessor("depthBufferId")
    int bodycam$depth();

    @Accessor("depthBufferId")
    void bodycam$depth(int var1);
}
