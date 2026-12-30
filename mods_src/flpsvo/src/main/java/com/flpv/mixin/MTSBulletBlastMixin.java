package com.flpv.mixin;

import com.flpv.industry.FLPVIndustry;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.blocks.components.ABlockBase.Axis;
import minecrafttransportsimulator.entities.instances.EntityBullet;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.entities.instances.EntityBullet.HitType;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EntityBullet.class},
   remap = false
)
public abstract class MTSBulletBlastMixin {
   @Inject(
      method = {"performGenericHitLogic"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void flpv$creditIndustryHit(PartGun var0, int var1, Point3D var2, Axis var3, HitType var4, CallbackInfo var5) {
      try {
         if (var0 == null || var2 == null || var0.lastController == null || var0.lastLoadedBullet == null || var0.world == null) {
            return;
         }

         if (!explosive(var0)) {
            return;
         }

         if (!(InterfaceInterface.toExternal((WrapperWorld)var0.world) instanceof ServerLevel var6)) {
            return;
         }

         if (!(var0.lastController instanceof WrapperEntity var10)) {
            return;
         }

         FLPVIndustry.creditHitAt(var6, new Vec3(var2.x, var2.y, var2.z), InterfaceInterface.toExternal(var10));
      } catch (Throwable var9) {
      }
   }

   private static boolean explosive(PartGun var0) {
      JSONBullet var1 = (JSONBullet)var0.lastLoadedBullet.definition;
      if (var1 == null || var1.bullet == null) {
         return false;
      } else if (var1.bullet.blastStrength > 0.0F) {
         return true;
      } else {
         try {
            return var1.bullet.blastDamage > 0.0F;
         } catch (Throwable var3) {
            return false;
         }
      }
   }
}
