package dev.fieldlens.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.fieldlens.ExternalScopeMask;
import dev.fieldlens.FieldLens;
import dev.fieldlens.LensRenderer;
import dev.fieldlens.ScopePassBridge;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = {"com.raiiiden.taczso.PipLensRenderer"},
    remap = false
)
public abstract class ExternalSightMixin {
    @Inject(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;stencilFunc(III)V",
            shift = Shift.AFTER
        )},
        remap = false
    )
    private static void bodycam$observeGlass(CallbackInfo ci) {
        int reference = ExternalScopeMask.currentReference();
        if (reference >= 128) {
            LensRenderer.captureExternalScope(reference);
        }
    }

    @Inject(
        method = {"extendOcularStencil"},
        at = {@At("HEAD")},
        cancellable = true,
        require = 0,
        remap = false
    )
    private static void bodycam$skipClosedRim(CallbackInfo ci, @Local(argsOnly = true) ItemDisplayContext display) {
        if (bodycam$firstPersonOptic(display) && ScopePassBridge.skipsClosedRimExtension()) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"aimedOcular"},
        at = {@At("RETURN")},
        cancellable = true,
        remap = false
    )
    private static void bodycam$selectedOcular(CallbackInfoReturnable<Integer> cir) {
        int original = cir.getReturnValueI();
        int selected = FieldLens.active() && !ScopePassBridge.secondary() ? ScopePassBridge.resolveOcular(original) : original;
        ScopePassBridge.selectedOcular(selected);
        if (selected != original) {
            cir.setReturnValue(selected);
        }
    }

    @ModifyExpressionValue(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/raiiiden/taczso/PipLensRenderer$OcularGeometry;radius()F",
            ordinal = 0
        )},
        require = 0,
        remap = false
    )
    private static float bodycam$keepInactiveGlass(float radius, @Local(argsOnly = true) ItemDisplayContext display) {
        if (!bodycam$firstPersonOptic(display)) {
            return radius;
        } else {
            return bodycam$closedScope() ? 0.0F : radius;
        }
    }

    @Inject(
        method = {"computeOcularGeometry"},
        at = {@At(
            value = "NEW",
            target = "(FFFFFFFF[FF)Lcom/raiiiden/taczso/PipLensRenderer$OcularGeometry;"
        )},
        require = 0,
        remap = false
    )
    private static void bodycam$fitCircularAperture(
        CallbackInfoReturnable<?> result,
        @Local(argsOnly = true,index = 1) List<?> ocular,
        @Local(index = 6) LocalFloatRef cx,
        @Local(index = 7) LocalFloatRef cy,
        @Local(index = 16) LocalFloatRef stencilRadius,
        @Local(index = 17) float screenX,
        @Local(index = 18) float screenY,
        @Local(index = 19) LocalFloatRef pixelRadius,
        @Local(index = 20) LocalFloatRef outerRadius
    ) {
        if (FieldLens.active() && !ScopePassBridge.secondary() && !ScopePassBridge.reflexView()) {
            float glass = ScopePassBridge.glassRadius(ocular, screenX, screenY);
            float radius = stencilRadius.get();
            float glassRadius = pixelRadius.get();
            if (!(radius <= 0.0F) && !(glassRadius <= 0.0F)) {
                RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
                Matrix4f transform = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
                float x = cx.get();
                float y = cy.get();
                if (glass > 1.0F) {
                    float u = 2.0F * screenX / target.width - 1.0F;
                    float v = 2.0F * screenY / target.height - 1.0F;
                    float a = transform.m00() - u * transform.m03();
                    float b = transform.m10() - u * transform.m13();
                    float c = transform.m01() - v * transform.m03();
                    float d = transform.m11() - v * transform.m13();
                    float w = transform.m33() - 90.0F * transform.m23();
                    float p = u * w - (transform.m30() - 90.0F * transform.m20());
                    float q = v * w - (transform.m31() - 90.0F * transform.m21());
                    float det = a * d - b * c;
                    if (Float.isFinite(det) && Math.abs(det) > 1.0E-6F) {
                        x = (p * d - b * q) / det;
                        y = (a * q - p * c) / det;
                    }
                }

                Vector4f center = transform.transform(new Vector4f(x, y, -90.0F, 1.0F));
                Vector4f edge = transform.transform(new Vector4f(x + radius, y, -90.0F, 1.0F));
                if (!(center.w <= 0.0F) && !(edge.w <= 0.0F)) {
                    float dx = (edge.x / edge.w - center.x / center.w) * target.width * 0.5F;
                    float dy = (edge.y / edge.w - center.y / center.w) * target.height * 0.5F;
                    float projectedRadius = (float)Math.hypot(dx, dy);
                    if (Float.isFinite(projectedRadius) && !(projectedRadius <= 0.0F)) {
                        float pixels = ScopePassBridge.fittedRadius(screenX, screenY, glassRadius, projectedRadius, glass) * ScopePassBridge.apertureTrim();
                        cx.set(x);
                        cy.set(y);
                        stencilRadius.set(radius * pixels / projectedRadius);
                        pixelRadius.set(pixels);
                        if (glass > 1.0F) {
                            outerRadius.set(pixels);
                        }
                    }
                }
            }
        }
    }

    @WrapOperation(
        method = {"prepareScopeGlass"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/raiiiden/taczso/glass/ScopeGlass;prepareScope(IFFFFFFFFLorg/joml/Matrix4f;Lorg/joml/Matrix4f;)Z"
        )},
        require = 0,
        remap = false
    )
    private static boolean bodycam$shadeOnlyAperture(
        int reference,
        float x,
        float y,
        float z,
        float radius,
        float screenX,
        float screenY,
        float pixelRadius,
        float outerRadius,
        Matrix4f projection,
        Matrix4f modelView,
        Operation<Boolean> original
    ) {
        boolean bodycam = FieldLens.active() && !ScopePassBridge.secondary() && !ScopePassBridge.reflexView();
        return (Boolean)original.call(
            new Object[]{reference, x, y, z, radius, screenX, screenY, pixelRadius, bodycam ? pixelRadius : outerRadius, projection, modelView}
        );
    }

    @WrapOperation(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/raiiiden/taczso/inline/InlineScopePass;recordLens(FFFFFFFFLorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"
        )},
        require = 0,
        remap = false
    )
    private static void bodycam$recordActiveLens(
        float x,
        float y,
        float z,
        float radius,
        float screenX,
        float screenY,
        float screenRadius,
        float outerRadius,
        Matrix4f projection,
        Matrix4f modelView,
        Operation<Void> original
    ) {
        if (!bodycam$closedScope()) {
            original.call(new Object[]{x, y, z, radius, screenX, screenY, screenRadius, outerRadius, projection, modelView});
        }
    }

    @Inject(
        method = {"prepareScopeGlass"},
        at = {@At("HEAD")},
        cancellable = true,
        require = 0,
        remap = false
    )
    private static void bodycam$skipClosedGlass(CallbackInfoReturnable<Boolean> result) {
        if (bodycam$closedScope()) {
            result.setReturnValue(false);
        }
    }

    @Inject(
        method = {"divisionGrow"},
        at = {@At("HEAD")},
        cancellable = true,
        require = 0,
        remap = false
    )
    private static void bodycam$keepClosedGlassAtModelSize(CallbackInfoReturnable<Float> result) {
        if (bodycam$closedScope()) {
            result.setReturnValue(1.0F);
        }
    }

    @WrapOperation(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/raiiiden/taczso/inline/InlineScopePass;noteEyepiece(FF)V"
        )},
        require = 0,
        remap = false
    )
    private static void bodycam$noteOpenEyepiece(float depth, float outerRadius, Operation<Void> original) {
        if (!bodycam$closedScope()) {
            original.call(new Object[]{depth, outerRadius});
        }
    }

    @WrapOperation(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/raiiiden/taczso/vision/ScopeVision;apply(I)V"
        )},
        require = 0,
        remap = false
    )
    private static void bodycam$applyOpenScopeVision(int reference, Operation<Void> original) {
        if (!bodycam$closedScope()) {
            original.call(new Object[]{reference});
        }
    }

    @Unique
    private static boolean bodycam$closedScope() {
        return FieldLens.active() && !ScopePassBridge.secondary() && !ScopePassBridge.magnifiedPassAllowed();
    }

    @Unique
    private static boolean bodycam$firstPersonOptic(ItemDisplayContext display) {
        return FieldLens.active()
            && !ScopePassBridge.secondary()
            && (display == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || display == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
    }
}
