package com.flpv.mixin;

import com.flpv.client.LeanStates;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.liko.tacz_mechanics.Config.Movement;
import ru.liko.tacz_mechanics.movement.MovementStateManager;
import ru.liko.tacz_mechanics.movement.PlayerState;

@Mixin(
   value = {PlayerState.class},
   remap = false
)
public class PlayerStateMixin {
   @Unique
   private long flpv$leanAt = Long.MIN_VALUE;
   @Unique
   private float flpv$leanAsked;
   @Unique
   private float flpv$leanAllowed;

   @Inject(
      method = {"getProbeOffset"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void onGetProbeOffset(CallbackInfoReturnable<Float> var1) {
      float var2 = (Float)var1.getReturnValue();
      if (var2 != 0.0F) {
         long var3 = Util.getMillis() / 50L;
         if (var3 == this.flpv$leanAt && var2 == this.flpv$leanAsked) {
            var1.setReturnValue(this.flpv$leanAllowed);
         } else {
            this.flpv$leanAt = var3;
            this.flpv$leanAsked = this.flpv$leanAllowed = var2;
            Player var5 = this.getPlayerForState((PlayerState)(Object)this);
            if (var5 != null) {
               this.flpv$leanAllowed = this.calculateMaxLeanOffset(var5, var2);
               var1.setReturnValue(this.flpv$leanAllowed);
            }
         }
      }
   }

   private Player getPlayerForState(PlayerState var1) {
      try {
         MinecraftServer var2 = ServerLifecycleHooks.getCurrentServer();
         if (var2 != null && var2.isSameThread()) {
            for (ServerPlayer var4 : var2.getPlayerList().getPlayers()) {
               if (MovementStateManager.get(var4.getUUID()) == var1) {
                  return var4;
               }
            }

            return null;
         }

         if (FMLEnvironment.dist.isClient()) {
            return LeanStates.player(var1);
         }
      } catch (Throwable var5) {
      }

      return null;
   }

   private float calculateMaxLeanOffset(Player var1, float var2) {
      float var3 = Math.abs(var2);
      double var4 = var3 * 0.6;
      if (var4 <= 0.001) {
         return var2;
      } else {
         float var6 = var1.getYRot();
         double var7 = Math.toRadians(var6);
         double var9 = -Math.cos(var7) * Math.signum(var2);
         double var11 = -Math.sin(var7) * Math.signum(var2);
         PlayerState var13 = (PlayerState)(Object)this;
         double var14 = var1.getY() + var1.getEyeHeight();

         try {
            if (var13.isCrawling()) {
               var14 += Movement.crawlYOffset;
            } else if (var13.isSitting()) {
               var14 += Movement.sitYOffset;
            }
         } catch (Throwable var26) {
         }

         Vec3 var16 = new Vec3(var1.getX(), var14, var1.getZ());
         Vec3 var17 = var16.add(var9 * var4, 0.0, var11 * var4);
         ClipContext var18 = new ClipContext(var16, var17, Block.COLLIDER, Fluid.NONE, var1);
         BlockHitResult var19 = var1.level().clip(var18);
         if (var19.getType() != Type.MISS) {
            double var20 = var19.getLocation().distanceTo(var16);
            double var22 = var20 - 0.25;
            if (var22 <= 0.0) {
               return 0.0F;
            }

            double var24 = var22 / 0.6 * Math.signum(var2);
            if (Math.abs(var24) < var3) {
               return (float)var24;
            }
         }

         return var2;
      }
   }
}
