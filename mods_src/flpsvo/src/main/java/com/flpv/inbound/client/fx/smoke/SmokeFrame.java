package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.client.far.FarBlasts;
import com.flpv.inbound.client.fx.ClientAir;
import com.flpv.inbound.client.fx.FireSmoke;
import com.flpv.inbound.client.fx.layer.PallPass;
import com.flpv.inbound.client.fx.layer.SmokePass;
import com.flpv.inbound.client.nuclear.NukePall;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SmokeFrame {
   static final float PERIOD = 6.0F;
   static final double NOISE_WIND_HEIGHT = 100.0;
   private static SmokeGrid.Frame grid;

   private SmokeFrame() {
   }

   public static void build(Vec3 var0, float var1) {
      SmokeGrid.enable(PallPass.available() && SmokePass.available());
      grid = SmokeGrid.frame(var0.x, var0.y, var0.z, SmokeGrid.seconds(var1));
   }

   @Nullable
   public static PallPass.Frame frame(ClientLevel var0, Vec3 var1, float var2, @Nullable PallPass.Frame var3) {
      boolean var4 = PallPass.available() && SmokePass.available();
      if (var4 && grid != null && !grid.empty()) {
         PallPass.Frame var5 = var3 != null ? var3 : NukePall.lightFrame(var0, var1, var2);
         var5.smoke = grid;
         float var6 = 32.0F;
         double var7 = SmokeGrid.seconds(var2);
         var5.smokeNoise
            .set(
               (float)Math.floorMod((long)Math.floor(var1.x * 1024.0), (long)var6 * 1024L) / 1024.0F,
               (float)Math.floorMod((long)Math.floor(var1.y * 1024.0), (long)var6 * 1024L) / 1024.0F,
               (float)Math.floorMod((long)Math.floor(var1.z * 1024.0), (long)var6 * 1024L) / 1024.0F,
               (float)(var7 % 384.0)
            );
         double var9 = 163.0;
         var5.smokeWind.set((float)(20.0 * ClientAir.windX(var9)), 0.0F, (float)(20.0 * ClientAir.windZ(var9)), 6.0F);
         var5.smokeBalls.zero();
         var5.smokeBallLight.zero();
         FarBlasts.fireballs(var1, var2, var5.exposure, 0.0, var5.smokeBalls, var5.smokeBallLight);
         FireSmoke.lights(var1, var5.exposure, 0.0, var5.smokeBalls, var5.smokeBallLight);
         return var5;
      } else {
         if (var3 != null) {
            var3.smoke = null;
         }

         return var3;
      }
   }
}
