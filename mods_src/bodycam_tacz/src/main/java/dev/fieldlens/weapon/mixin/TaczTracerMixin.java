package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.bedrock.BedrockModel;
import com.tacz.guns.entity.EntityKineticBullet;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.weapon.ExperimentalAim;
import dev.fieldlens.weapon.TaczMuzzleAlignment;
import dev.fieldlens.weapon.WeaponWaterEffects;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.renderer.entity.EntityBulletRenderer"},
    remap = false
)
public class TaczTracerMixin {
    @Unique
    private static final Map<EntityKineticBullet, Double> bodycam$distance = new WeakHashMap<>();

    @Inject(
        method = {"renderTracerAmmo"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bodycam$tracerVisibility(EntityKineticBullet bullet, float[] color, float partial, PoseStack pose, int light, CallbackInfo ci) {
        if (!ExperimentalAim.config.bulletTracers || WeaponWaterEffects.replacesTracer(bullet, partial)) {
            ci.cancel();
        }
    }

    @WrapOperation(
        method = {"lambda$renderTracerAmmo$1"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/tacz/guns/entity/EntityKineticBullet;getFirstPersonRenderOffset()Lorg/joml/Vector3f;"
        )}
    )
    private Vector3f bodycam$fromMuzzle(EntityKineticBullet bullet, Operation<Vector3f> original) {
        Vector3f existing = (Vector3f)original.call(new Object[]{bullet});
        if (existing != null) {
            return existing;
        } else {
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            float yaw = camera.getYRot();
            float pitch = camera.getXRot();
            Vector3f offset = TaczMuzzleAlignment.tracerOffset(bullet, yaw, pitch);
            if (offset == null) {
                return null;
            } else {
                bullet.setCameraYRot(yaw);
                bullet.setCameraXRot(pitch);
                bullet.setFirstPersonRenderOffset(offset);
                return offset;
            }
        }
    }

    @ModifyConstant(
        method = {"lambda$renderTracerAmmo$1"},
        constant = {@Constant(
            doubleValue = 50.0
        )},
        require = 2
    )
    private double bodycam$converge(double original, EntityKineticBullet bullet, PoseStack pose, float partial, int light, float[] color, BedrockModel model) {
        Double cached = bodycam$distance.get(bullet);
        if (cached != null) {
            return cached;
        } else {
            return ExperimentalAim.enabled() && !GunCompatibility.precisionView() && bullet.getOwner() == Minecraft.getInstance().player
                ? bodycam$distance.computeIfAbsent(bullet, b -> Math.max(3.0, Math.min(128.0, TaczMuzzleAlignment.lastConvergence)))
                : original;
        }
    }
}
