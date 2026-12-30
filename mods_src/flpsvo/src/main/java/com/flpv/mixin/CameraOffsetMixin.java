package com.flpv.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.Config.Movement;
import ru.liko.tacz_mechanics.movement.PlayerState;
import ru.liko.tacz_mechanics.movement.client.MovementClientHandler;

@Mixin({Camera.class})
public abstract class CameraOffsetMixin {
   @Inject(
      method = {"setup", "m_90575_"},
      at = {@At("HEAD")},
      remap = false
   )
   private void onSetupHead(BlockGetter var1, Entity var2, boolean var3, boolean var4, float var5, CallbackInfo var6) {
      if (!var3 && var2 instanceof Player var7 && !var7.isSpectator()) {
         try {
            float var8 = MovementClientHandler.cameraProbeOffset;
            if (var8 != 0.0F) {
               float var9 = Math.abs(var8);
               double var10 = var9 * 0.6;
               float var12 = var2.getYRot();
               double var13 = Math.toRadians(var12);
               double var15 = -Math.cos(var13) * Math.signum(var8);
               double var17 = -Math.sin(var13) * Math.signum(var8);
               double var19 = var7.getY() + var7.getEyeHeight();
               PlayerState var21 = MovementClientHandler.getStateForPlayer(var7);
               if (var21 != null) {
                  if (var21.isCrawling()) {
                     var19 += Movement.crawlYOffset;
                  } else if (var21.isSitting()) {
                     var19 += Movement.sitYOffset;
                  }
               }

               Vec3 var22 = new Vec3(var7.getX(), var19, var7.getZ());
               double var23 = var10 + 0.55;
               Vec3 var25 = var22.add(var15 * var23, 0.0, var17 * var23);
               ClipContext var26 = new ClipContext(var22, var25, Block.COLLIDER, Fluid.NONE, var2);
               BlockHitResult var27 = var1.clip(var26);
               if (var27.getType() != Type.MISS) {
                  double var28 = var27.getLocation().distanceTo(var22);
                  double var30 = var28 - 0.5;
                  if (var30 < 0.0) {
                     var30 = 0.0;
                  }

                  float var32 = (float)(var30 / 0.6) * Math.signum(var8);
                  if (Math.abs(var32) < var9) {
                     MovementClientHandler.cameraProbeOffset = var32;
                  }
               }
            }
         } catch (Throwable var33) {
         }
      }
   }
}
