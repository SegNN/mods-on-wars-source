package com.flpv.inbound.client.fx;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.sound.BlastSounds;
import com.flpv.inbound.nuclear.model.GroundShock;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class GroundShake {
   static final double BODY_RING_S = 0.4;
   static final double QUIET_MPS = 1.0E-4;
   static final double FULL_OVER_THRESHOLD = 1000.0;
   private static String last = "-";

   private GroundShake() {
   }

   public static String describe() {
      return last;
   }

   public static void schedule(Vec3 var0, GroundShock.Source var1, long var2, long var4) {
      Minecraft var6 = Minecraft.getInstance();
      LocalPlayer var7 = var6.player;
      ClientLevel var8 = var6.level;
      if (var7 != null && var8 != null) {
         double var9 = var7.position().distanceTo(var0);
         GroundShock.Sample var11 = GroundShock.sample(var1, var9);
         if (var11.perceptibility() > 0.0 || var11.peakVelocityMps() > 0.0) {
            double var12 = var11.durationSeconds() + 0.4;
            double var14 = Math.max(0L, var8.getGameTime() - var2);
            last = String.format(
               Locale.ROOT,
               "ground r %.0f m arrival %.2f s ppv %.2f mm/s %.2f Hz felt %.2f jolt %.2f for %.2f s, %.0f ticks after the source",
               var9,
               var11.arrivalSeconds(),
               1000.0 * var11.peakVelocityMps(),
               var11.frequencyHz(),
               var11.perceptibility(),
               strength(var11),
               var12,
               var14
            );
            Inbound.LOG.info("Ground wave at the player: {}", last);
            Effects.add(
               new GroundShake.Arrival(20.0 * var11.arrivalSeconds(), 20.0 * var12, var14, BlastTime.ticks(), var5 -> arrive(var11, var12, var5, var4))
            );
         }
      }
   }

   static double strength(GroundShock.Sample var0) {
      double var1 = Math.log10(Math.max(var0.peakVelocityMps(), 1.0E-12) / 1.0E-4) / Math.log10(1000.0);
      return var0.perceptibility() * Mth.clamp(var1, 0.0, 1.0);
   }

   private static void arrive(GroundShock.Sample var0, double var1, double var3, long var5) {
      CameraShake.ground(strength(var0), var1, var3, var5);
      BlastSounds.quake(var0.peakVelocityMps());
   }

   record Arrival(double arrivalTicks, double lengthTicks, double ageAtBirth, long born, DoubleConsumer arrive) implements Effects.Effect {
      @Override
      public boolean tick(ClientLevel var1, int var2) {
         double var3 = this.ageAtBirth + (BlastTime.ticks() - this.born);
         if (var3 < this.arrivalTicks) {
            return true;
         } else {
            double var5 = var3 - this.arrivalTicks;
            if (var5 < this.lengthTicks) {
               this.arrive.accept(var5);
            }

            return false;
         }
      }
   }
}
