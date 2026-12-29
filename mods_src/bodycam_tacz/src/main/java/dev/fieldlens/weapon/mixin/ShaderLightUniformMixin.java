package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.NativeShaderLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"net.irisshaders.iris.uniforms.CommonUniforms"},
    remap = false
)
public abstract class ShaderLightUniformMixin {
    @Inject(
        method = {"generalCommonUniforms(Lnet/irisshaders/iris/gl/uniform/UniformHolder;Lnet/irisshaders/iris/uniforms/FrameUpdateNotifier;Lnet/irisshaders/iris/shaderpack/properties/PackDirectives;)V"},
        at = {@At("RETURN")},
        require = 0
    )
    private static void bodycam$uniforms(@Coerce Object holder, @Coerce Object notifier, @Coerce Object directives, CallbackInfo ci) {
        NativeShaderLight.register(holder);
    }
}
