package com.flpv.inbound.compat;

import com.flpv.inbound.Inbound;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

public final class AircraftCombat {
   private static final String AH1Z = "ivf.forge.aircraft.ah1z.Ah1zEntity";
   private static final String ROTOR = "rotor";
   private static final String TAIL_ROTOR = "tail_rotor";

   private AircraftCombat() {
   }

   public static boolean isAh1z(Entity var0) {
      return ModList.get().isLoaded("ivf") && var0.getClass().getName().equals("ivf.forge.aircraft.ah1z.Ah1zEntity");
   }

   public static void shock(Entity var0) {
      if (isAh1z(var0) && var0.isAlive()) {
         try {
            Object var1 = var0.getClass().getMethod("damage").invoke(var0);
            Object var2 = var1.getClass().getMethod("model").invoke(var1);
            Method var3 = var2.getClass().getMethod("component", String.class);
            Object var4 = var3.invoke(null, "tail_rotor");
            Object var5 = var3.invoke(null, "rotor");
            Method var6 = var2.getClass().getMethod("set", var4.getClass(), double.class);
            var6.invoke(var2, var4, var4.getClass().getField("reserve").getDouble(var4));
            var6.invoke(var2, var5, var5.getClass().getField("reserve").getDouble(var5));
            Method var7 = var1.getClass().getMethod("engineHit", int.class);
            var7.invoke(var1, 0);
            var7.invoke(var1, 1);
            var1.getClass().getMethod("apply").invoke(var1);
         } catch (ReflectiveOperationException | LinkageError var8) {
            Inbound.LOG.error("Could not disable AH-1Z flight systems", var8);
         }
      }
   }

   public static void directBlast(ServerLevel var0, Entity var1, Vec3 var2, double var3, DamageSource var5) {
      if (isAh1z(var1) && var1.isAlive()) {
         try {
            Class var6 = Class.forName("ivf.physics.math.Vec3");
            Object var7 = var6.getConstructor(double.class, double.class, double.class).newInstance(var2.x, var2.y, var2.z);
            var1.getClass()
               .getMethod("blast", var6, double.class, double.class, DamageSource.class)
               .invoke(var1, var7, var3, Math.max(1.0, var1.position().distanceTo(var2)), var5);
         } catch (ReflectiveOperationException | LinkageError var8) {
         }
      }
   }
}
