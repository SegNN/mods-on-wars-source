package com.flpv.mixin;

import com.flpv.compat.MtsProjectileCompat;
import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.server.FLPVBuild;
import com.flpv.vehicledmg.VehicleBlastPolicy;
import java.util.ArrayList;
import java.util.List;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {WrapperWorld.class},
   remap = false
)
public abstract class MTSWrapperWorldMixin {
   @Shadow
   @Final
   protected Level world;

   @Inject(
      method = {"attackEntities"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void addMineBulletHits(Damage var1, Point3D var2, boolean var3, CallbackInfoReturnable<List<IWrapperEntity>> var4) {
      if (var1 != null && var1.box != null) {
         AABB var5 = WrapperWorld.convert(var1.box);
         Vec3 var6 = null;
         Vec3 var7 = null;
         if (var2 != null) {
            var5 = var5.expandTowards(var2.x, var2.y, var2.z).inflate(0.05);
            var6 = new Vec3(var1.box.globalCenter.x, var1.box.globalCenter.y, var1.box.globalCenter.z);
            var7 = var6.add(var2.x, var2.y, var2.z);
         }

         if (!this.world.isClientSide) {
            FLPVBuild.damageStructureIntersecting(this.world, var5, var6, var7, Math.max(8.0, var1.amount));
         }

         if (var1.damgeSource instanceof PartGun) {
            List<IWrapperEntity> var8 = var4.getReturnValue();
            ArrayList<IWrapperEntity> var9 = var3 ? new ArrayList<>(var8 != null ? var8 : List.of()) : null;
            boolean var10 = var3 && var9.removeIf(MtsProjectileCompat::isRidingLiveMtsVehicle);
            List<BaseMineEntity> var11 = this.world.getEntitiesOfClass(BaseMineEntity.class, var5, var0 -> var0.isAlive() && var0.isPickable() && var0.isArmed());
            if (var11.isEmpty()) {
               if (var10) {
                  var4.setReturnValue(var9);
               }
            } else {
               for (BaseMineEntity var13 : var11) {
                  if (var2 == null || !var13.getBoundingBox().inflate(0.05).clip(var6, var7).isEmpty()) {
                     if (var3) {
                        var9.add(WrapperEntity.getWrapperFor(var13));
                        var10 = true;
                     } else if (!this.world.isClientSide) {
                        var13.detonate();
                     }
                  }
               }

               if (var10) {
                  var4.setReturnValue(var9);
               }
            }
         }
      }
   }

   @Inject(
      method = {"spawnExplosion"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flpv$sameDestruction(Point3D var1, double var2, boolean var4, boolean var5, CallbackInfo var6) {
      if (this.world instanceof ServerLevel var7 && var1 != null) {
         try {
            if (VehicleBlastPolicy.interceptIvExplosion(var7, var1.x, var1.y, var1.z, var2)) {
               var6.cancel();
            }
         } catch (Throwable var9) {
         }
      }
   }
}
