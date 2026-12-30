package com.flpv.client.gunpose;

import com.flpv.FLPV;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.face.MedClient;
import com.flpv.client.kpz.FLPVExecutionClient;
import java.util.function.BiFunction;
import net.minecraft.world.entity.Entity;

public final class BodyScenes {
   private static boolean asked;
   private static boolean given;
   private static Entity figure;
   private static double[] stance;

   private BodyScenes() {
   }

   public static boolean register() {
      if (asked) {
         return given;
      } else {
         asked = true;

         try {
            BiFunction<Entity, Float, double[]> var0 = BodyScenes::numbers;
            Class.forName("ivf.forge.client.DriverPoseClient").getMethod("scene", BiFunction.class).invoke(null, var0);
            given = true;
         } catch (Throwable var1) {
            FLPV.LOGGER.info("FrontPunch: this IVF does not bend the limbs of a man on his feet, straight ones are drawn");
         }

         return given;
      }
   }

   public static void stand(Entity var0, double[] var1) {
      figure = var1 == null ? null : var0;
      stance = var1;
   }

   private static double[] numbers(Entity var0, Float var1) {
      if (var0 == figure && var0 != null) {
         return stance;
      } else {
         double[] var2 = FLPVExecutionClient.numbers(var0, var1);
         if (var2 == null) {
            var2 = CarryClient.numbers(var0, var1);
         }

         if (var2 == null) {
            var2 = MedClient.numbers(var0, var1);
         }

         return var2 != null ? var2 : GunPoses.numbers(var0);
      }
   }

   public static boolean on(Entity var0) {
      return given
         && (
            var0 == figure && var0 != null
               || FLPVExecutionClient.posing(var0.getId())
               || CarryClient.posing(var0)
               || MedClient.posing(var0)
               || GunPoses.numbers(var0) != null
         );
   }
}
