package dev.fieldlens.mixin;

import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ShaderInstance.class})
public interface ShaderCacheAccessor {
    @Accessor("lastProgramId")
    static void bodycam$program(int id) {
        throw new AssertionError();
    }

    @Accessor("lastAppliedShader")
    static void bodycam$shader(ShaderInstance shader) {
        throw new AssertionError();
    }
}
