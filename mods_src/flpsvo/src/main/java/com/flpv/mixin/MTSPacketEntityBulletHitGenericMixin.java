package com.flpv.mixin;

import com.flpv.server.FLPVBuild;
import java.lang.reflect.Field;
import java.util.UUID;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.packets.instances.PacketEntityBulletHitGeneric;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PacketEntityBulletHitGeneric.class},
   remap = false
)
public abstract class MTSPacketEntityBulletHitGenericMixin {
   @Shadow
   @Final
   private UUID gunID;
   @Shadow
   @Final
   private Point3D position;

   @Inject(
      method = {"handle"},
      at = {@At("HEAD")}
   )
   private void damageFlpvBuildStructure(AWrapperWorld var1, CallbackInfo var2) {
      Level var3 = extractLevel(var1);
      if (var3 != null && !var3.isClientSide && this.position != null) {
         PartGun var4 = var1.getBulletGun(this.gunID);
         FLPVBuild.damageStructureAt(var3, new Vec3(this.position.x, this.position.y, this.position.z), bulletDamage(var4));
      }
   }

   private static double bulletDamage(PartGun var0) {
      try {
         if (var0 != null
            && var0.lastLoadedBullet != null
            && var0.lastLoadedBullet.definition != null
            && ((JSONBullet)var0.lastLoadedBullet.definition).bullet != null) {
            return Math.max(20.0, (double)((JSONBullet)var0.lastLoadedBullet.definition).bullet.damage);
         }
      } catch (Throwable var2) {
      }

      return 60.0;
   }

   private static Level extractLevel(AWrapperWorld var0) {
      if (!(var0 instanceof WrapperWorld)) {
         return null;
      } else {
         try {
            Field var1 = WrapperWorld.class.getDeclaredField("world");
            var1.setAccessible(true);
            Object var2 = var1.get(var0);
            return var2 instanceof Level ? (Level)var2 : null;
         } catch (ReflectiveOperationException var3) {
            return null;
         }
      }
   }
}
