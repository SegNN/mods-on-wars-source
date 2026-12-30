package com.flpv.mixin;

import com.flpv.blood.BodyPose;
import com.flpv.blood.BodyShots;
import com.flpv.compat.MtsProjectileCompat;
import com.flpv.knock.KnockLookup;
import com.flpv.server.combat.FLPVProneHitbox;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.tacz.guns.entity.EntityKineticBullet.EntityResult;
import com.tacz.guns.util.EntityUtil;
import com.tacz.guns.util.HitboxHelper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {EntityUtil.class},
   remap = false
)
public class TaczEntityUtilMixin {
   @Inject(
      method = {"findEntityOnPath"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void addMtsMultipartHit(Projectile var0, Vec3 var1, Vec3 var2, CallbackInfoReturnable<EntityResult> var3) {
      EntityResult var4 = (EntityResult)var3.getReturnValue();
      if (var4 != null && (MtsProjectileCompat.isRidingLiveMtsVehicle(var4.getEntity()) || MtsProjectileCompat.isDamageModelVehicle(var4.getEntity()))) {
         var4 = null;
      }

      EntityResult var5 = MtsProjectileCompat.findMultipartHit(var0, var1, var2);
      if (var5 == null || var4 != null && !(distanceToSqr(var1, var5) < distanceToSqr(var1, var4))) {
         if (var4 != var3.getReturnValue()) {
            var3.setReturnValue(var4);
         }
      } else {
         var3.setReturnValue(var5);
      }
   }

   @Inject(
      method = {"findEntitiesOnPath"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void addMtsMultipartHits(Projectile var0, Vec3 var1, Vec3 var2, CallbackInfoReturnable<List<EntityResult>> var3) {
      List<EntityResult> var4 = var3.getReturnValue();
      ArrayList<EntityResult> var10;
      if (var4 == null) {
         var10 = new ArrayList<>();
      } else {
         var10 = new ArrayList<>(var4);
      }

      var10.removeIf(var0x -> MtsProjectileCompat.isRidingLiveMtsVehicle(var0x.getEntity()) || MtsProjectileCompat.isDamageModelVehicle(var0x.getEntity()));
      EntityResult var5 = MtsProjectileCompat.findMultipartHit(var0, var1, var2);
      if (var5 != null) {
         Entity var6 = var5.getEntity();
         boolean var7 = false;

         for (int var8 = 0; var8 < var10.size(); var8++) {
            EntityResult var9 = (EntityResult)var10.get(var8);
            if (var9.getEntity() == var6) {
               if (distanceToSqr(var1, var5) < distanceToSqr(var1, var9)) {
                  var10.set(var8, var5);
               }

               var7 = true;
               break;
            }
         }

         if (!var7) {
            var10.add(var5);
         }
      }

      var10.sort(Comparator.comparingDouble(var1x -> distanceToSqr(var1, var1x)));
      var3.setReturnValue(var10);
   }

   private static double distanceToSqr(Vec3 var0, EntityResult var1) {
      return var0.distanceToSqr(var1.getHitPos());
   }

   @Inject(
      method = {"getHitResult"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void proneHitResult(Projectile var0, Entity var1, Vec3 var2, Vec3 var3, CallbackInfoReturnable<EntityResult> var4) {
      if (BodyShots.CORPSES && var1 instanceof CorpseEntity var10) {
         BodyPose.Hit var11 = BodyPose.cast(var10, var2, var3, 0.6F);
         var4.setReturnValue(var11 == null ? null : new EntityResult(var1, var11.at(), false));
      } else if (FLPVProneHitbox.lying(var1) && var1 instanceof Player var5 && !knocked(var5)) {
         try {
            AABB var6 = HitboxHelper.getFixedBoundingBox(var1, var0.getOwner());
            Vec3 var7 = new Vec3((var6.minX + var6.maxX) / 2.0, var6.minY, (var6.minZ + var6.maxZ) / 2.0);
            FLPVProneHitbox.Hit var8 = FLPVProneHitbox.clip(var5, var7, var2, var3);
            var4.setReturnValue(var8 == null ? null : new EntityResult(var5, var8.pos(), var8.head()));
         } catch (Throwable var9) {
         }
      }
   }

   private static boolean knocked(Player var0) {
      return KnockLookup.knocked(var0);
   }

   @Inject(
      method = {"getHitResult"},
      at = {@At("TAIL")},
      cancellable = true
   )
   private static void onGetHitResult(Projectile var0, Entity var1, Vec3 var2, Vec3 var3, CallbackInfoReturnable<EntityResult> var4) {
      if (var1 instanceof Player var5) {
         boolean var6 = knocked(var5);
         if (var6) {
            AABB var7 = var5.getBoundingBox();
            Vec3 var8 = (Vec3)var7.clip(var2, var3).orElse(null);
            if (var8 == null) {
               var4.setReturnValue(null);
               return;
            }

            Vec3 var9 = var8.subtract(var5.position());
            float var10 = var5.getYRot();
            float var11 = var10 * (float) (Math.PI / 180.0);
            double var12 = -Math.sin(var11) * 1.4;
            double var14 = Math.cos(var11) * 1.4;
            double var16 = var12 * var12 + var14 * var14;
            boolean var18 = false;
            if (var16 > 0.01) {
               double var19 = (var9.x * var12 + var9.z * var14) / var16;
               if (var19 >= 0.75) {
                  var18 = true;
               }
            }

            var4.setReturnValue(new EntityResult(var5, var8, var18));
         }
      }
   }
}
