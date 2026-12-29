package dev.fieldlens.weapon.mixin;

import com.google.common.collect.ImmutableList;
import dev.fieldlens.weapon.NativeLightSourceAdapter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(
    targets = {"net.irisshaders.iris.shaderpack.include.IncludeGraph"},
    remap = false
)
public abstract class ShaderLightSourceMixin {
    @ModifyArg(
        method = {"<init>(Ljava/nio/file/Path;Lcom/google/common/collect/ImmutableList;)V", "<init>(Ljava/nio/file/Path;Lcom/google/common/collect/ImmutableList;Z)V"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/irisshaders/iris/shaderpack/include/FileNode;<init>(Lnet/irisshaders/iris/shaderpack/include/AbsolutePackPath;Lcom/google/common/collect/ImmutableList;)V"
        ),
        index = 1,
        require = 0
    )
    private ImmutableList<String> bodycam$source(ImmutableList<String> lines) {
        String source = String.join("\n", lines);
        String adapted = NativeLightSourceAdapter.adaptSource(source);
        return adapted.equals(source) ? lines : ImmutableList.copyOf(adapted.split("\n", -1));
    }
}
