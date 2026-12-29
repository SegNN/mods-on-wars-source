package dev.fieldlens.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.fieldlens.CameraBasis;
import dev.fieldlens.CameraSignal;
import dev.fieldlens.FieldLens;
import dev.fieldlens.Fov;
import dev.fieldlens.LensRenderer;
import dev.fieldlens.RecorderOverlay;
import dev.fieldlens.ScopePassBridge;
import dev.fieldlens.WeaponDynamicsBridge;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({GameRenderer.class})
public abstract class GameRendererMixin {
    @WrapOperation(
        method = {"renderLevel"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V"
        )}
    )
    private void bodycam$world(
        LevelRenderer level,
        PoseStack pose,
        float tick,
        long time,
        boolean outline,
        Camera camera,
        GameRenderer renderer,
        LightTexture light,
        Matrix4f projection,
        Operation<Void> op
    ) {
        LensRenderer.beforeWorld(pose.last().pose(), projection);
        op.call(new Object[]{level, pose, tick, time, outline, camera, renderer, light, projection});
    }

    @WrapOperation(
        method = {"renderLevel"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraftforge/client/ForgeHooksClient;onCameraSetup(Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/Camera;F)Lnet/minecraftforge/client/event/ViewportEvent$ComputeCameraAngles;"
        )}
    )
    private ComputeCameraAngles bodycam$worldAngles(GameRenderer renderer, Camera camera, float tick, Operation<ComputeCameraAngles> original) {
        ComputeCameraAngles angles = (ComputeCameraAngles)original.call(new Object[]{renderer, camera, tick});
        if (FieldLens.active() && !ScopePassBridge.secondary()) {
            angles.setRoll(angles.getRoll() - (float)FieldLens.RIG.pose.roll());
            Quaternionf rotation = camera.rotation()
                .rotationYXZ((float)Math.toRadians(-angles.getYaw()), (float)Math.toRadians(angles.getPitch()), (float)Math.toRadians(angles.getRoll()));
            CameraBasis.updateLegacy(rotation, camera.getLookVector(), camera.getUpVector(), camera.getLeftVector());
        }

        return angles;
    }

    @WrapOperation(
        method = {"renderLevel"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraftforge/client/ForgeHooksClient;dispatchRenderStage(Lnet/minecraftforge/client/event/RenderLevelStageEvent$Stage;Lnet/minecraft/client/renderer/LevelRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;ILnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;)V"
        )}
    )
    private void bodycam$forgeWorld(
        Stage stage,
        LevelRenderer level,
        PoseStack pose,
        Matrix4f projection,
        int ticks,
        Camera camera,
        Frustum frustum,
        Operation<Void> original,
        @Local(ordinal = 0) PoseStack worldPose
    ) {
        if (FieldLens.active() && !ScopePassBridge.secondary()) {
            pose = new PoseStack();
            pose.last().pose().set(worldPose.last().pose());
            pose.last().normal().set(worldPose.last().normal());
        }

        try {
            original.call(new Object[]{stage, level, pose, projection, ticks, camera, frustum});
        } finally {
            LensRenderer.afterWorld();
        }
    }

    @Redirect(
        method = {"render"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V"
        )
    )
    private void bodycam$outline(LevelRenderer level) {
        if (!LensRenderer.outlineDone()) {
            level.doEntityOutline();
        }
    }

    @Inject(
        method = {"renderLevel"},
        at = {@At("RETURN")}
    )
    private void bodycam$sensor(CallbackInfo ci) {
        LensRenderer.afterHands();
    }

    @Inject(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V",
            ordinal = 0
        )}
    )
    private void bodycam$externalComplete(CallbackInfo ci) {
        if (ScopePassBridge.installed()) {
            LensRenderer.externalCompositeComplete();
        }

        LensRenderer.afterShaderPack();
    }

    @Inject(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;F)V"
        )}
    )
    private void bodycam$prepareGui(CallbackInfo ci) {
        if (ScopePassBridge.installed() && LensRenderer.canRender()) {
            ShaderInstance shader = GameRenderer.getPositionTexShader();
            shader.apply();
            shader.clear();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    @WrapOperation(
        method = {"render"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;F)V"
        )}
    )
    private void bodycam$recorder(Gui gui, GuiGraphics graphics, float tick, Operation<Void> original) {
        original.call(new Object[]{gui, graphics, tick});
        Minecraft mc = Minecraft.getInstance();
        if (FieldLens.active() && FieldLens.settings().recordingOverlay && !mc.options.hideGui && mc.screen == null) {
            RecorderOverlay.draw(graphics);
        }

        CameraSignal.drawReconnect(graphics);
    }

    @Inject(
        method = {"bobView"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bodycam$bob(CallbackInfo ci) {
        if (FieldLens.active()) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"getFov"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void bodycam$fov(Camera camera, float tick, boolean changing, CallbackInfoReturnable<Double> cir) {
        Fov.apply(cir, changing);
    }

    @Inject(
        method = {"renderItemInHand"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;setIdentity()V",
            shift = Shift.AFTER
        )}
    )
    private void bodycam$weapon(PoseStack pose, Camera camera, float partial, CallbackInfo ci) {
        WeaponDynamicsBridge.handPose(pose, camera, partial);
    }

    @Inject(
        method = {"close"},
        at = {@At("HEAD")}
    )
    private void bodycam$close(CallbackInfo ci) {
        LensRenderer.close();
        RecorderOverlay.close();
    }
}
