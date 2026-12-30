package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.ivf.IvfFleet;
import com.tacz.guns.entity.EntityKineticBullet;
import java.lang.reflect.Field;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ExplosionEvent.Start;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVRpg7Burst {
   public static final ResourceLocation ROCKET = new ResourceLocation("tacz", "rpg_rocket");
   public static final String IVF_ROUND = "rpg18";
   private static Field exploderField;
   private static boolean fieldLooked;

   private FLPVRpg7Burst() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void explosionStart(Start var0) {
      if (!var0.isCanceled() && var0.getLevel() instanceof ServerLevel var1) {
         try {
            Explosion var7 = var0.getExplosion();
            Entity var3 = rocketOf(var7);
            if (var3 == null) {
               return;
            }

            Vec3 var4 = var7.getPosition();
            Vec3 var5 = var3.getDeltaMovement();
            IvfFleet.launcherBurst(var1, "rpg18", var4.x, var4.y, var4.z, var5.x, var5.y, var5.z);
         } catch (Throwable var6) {
            FLPV.LOGGER.debug("RPG-7 burst skipped: {}", var6.toString());
         }
      }
   }

   static Entity rocketOf(Explosion var0) {
      Entity var1 = var0.getDirectSourceEntity();
      if (isRocket(var1)) {
         return var1;
      } else {
         LivingEntity var6 = var0.getIndirectSourceEntity();
         if (isRocket(var6)) {
            return var6;
         } else {
            if (!fieldLooked) {
               fieldLooked = true;

               try {
                  Field var2 = var0.getClass().getDeclaredField("exploder");
                  var2.setAccessible(true);
                  exploderField = var2;
               } catch (Throwable var5) {
                  exploderField = null;
               }
            }

            if (exploderField != null && exploderField.getDeclaringClass().isInstance(var0)) {
               try {
                  if (exploderField.get(var0) instanceof Entity var7 && isRocket(var7)) {
                     return var7;
                  }
               } catch (Throwable var4) {
               }
            }

            return null;
         }
      }
   }

   private static boolean isRocket(Entity var0) {
      return var0 instanceof EntityKineticBullet var1 && ROCKET.equals(var1.getAmmoId());
   }
}
