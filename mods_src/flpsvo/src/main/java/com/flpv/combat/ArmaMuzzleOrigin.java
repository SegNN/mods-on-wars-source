package com.flpv.combat;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ArmaMuzzleOrigin {
   private static final double FORWARD = 0.62;
   private static final double HIP_RIGHT = 0.13;
   private static final double HIP_DOWN = 0.13;
   private static final double ADS_DOWN = 0.065;

   private ArmaMuzzleOrigin() {
   }

   @SubscribeEvent
   public static void spawn(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && !var0.loadedFromDisk()) {
         if (var0.getEntity() instanceof EntityKineticBullet var1) {
            if (var1.getOwner() instanceof LivingEntity var13 && !var13.isPassenger()) {
               float var14 = 1.0F;
               if (var13 instanceof Player) {
                  IGunOperator var4 = IGunOperator.fromLivingEntity(var13);
                  var14 = var4 == null ? 0.0F : var4.getSynAimingProgress();
               }

               Vec3 var15 = var13.getEyePosition();
               Vec3 var5 = var13.getViewVector(1.0F);
               Vec3 var6 = var5.cross(new Vec3(0.0, 1.0, 0.0));
               if (!(var6.lengthSqr() < 1.0E-4)) {
                  var6 = var6.normalize();
                  Vec3 var7 = var6.cross(var5).normalize();
                  double var8 = 1.0 - var14;
                  Vec3 var10 = var15.add(var5.scale(0.62)).add(var6.scale(0.13 * var8)).subtract(var7.scale(0.13 * var8 + 0.065 * var14));
                  BlockHitResult var11 = var0.getLevel().clip(new ClipContext(var15, var10, Block.COLLIDER, Fluid.NONE, var13));
                  if (var11.getType() == Type.MISS) {
                     Vec3 var12 = var10.subtract(var15);
                     var1.setPos(var1.getX() + var12.x, var1.getY() + var12.y, var1.getZ() + var12.z);
                     var1.xo = var1.getX();
                     var1.yo = var1.getY();
                     var1.zo = var1.getZ();
                  }
               }
            }
         }
      }
   }
}
