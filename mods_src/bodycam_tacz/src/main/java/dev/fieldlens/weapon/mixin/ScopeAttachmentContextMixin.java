package dev.fieldlens.weapon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import dev.fieldlens.FieldLens;
import dev.fieldlens.ScopePassBridge;
import dev.fieldlens.weapon.ScopeGlassProjection;
import dev.fieldlens.weapon.ScopeRimProjection;
import dev.fieldlens.weapon.TaczRenderContext;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.raiiiden.taczso.PipLensRenderer"},
    remap = false
)
public abstract class ScopeAttachmentContextMixin {
    @Inject(
        method = {"render"},
        at = {@At("HEAD")},
        cancellable = true,
        require = 0,
        remap = false
    )
    private static void bodycam$weaponOpticsOnly(
        PoseStack pose,
        ItemDisplayContext display,
        RenderType type,
        int light,
        int overlay,
        boolean scope,
        List<List<BedrockPart>> ocular,
        List<Boolean> scopeOcular,
        List<List<BedrockPart>> divisions,
        float radius,
        List<BedrockPart> ring,
        @Coerce Object renderPart,
        CallbackInfo ci
    ) {
        boolean hand = display == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || display == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        if (hand && FieldLens.active() && !ScopePassBridge.secondary()) {
            if (!TaczRenderContext.currentItemIsGunOrHeld()) {
                ci.cancel();
            } else {
                ScopePassBridge.ocularKinds(scopeOcular);
                ScopeRimProjection.capture(pose, ring);
                ScopeGlassProjection.capture(pose, ocular, scopeOcular, scope, ring);
            }
        }
    }

    @Inject(
        method = {"render"},
        at = {@At("RETURN")},
        require = 0,
        remap = false
    )
    private static void bodycam$endGlass(CallbackInfo ci) {
        if (!ScopePassBridge.secondary()) {
            ScopePassBridge.endGlass();
        }
    }
}
