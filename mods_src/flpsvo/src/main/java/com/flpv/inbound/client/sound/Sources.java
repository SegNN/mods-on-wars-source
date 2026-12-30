package com.flpv.inbound.client.sound;

import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.Spectra;
import com.flpv.inbound.sound.Spectrum;
import com.flpv.inbound.strike.Hearing;
import com.flpv.inbound.util.Air;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Sources {
   public static final Sources.Source SIREN = new Sources.Source(153.0, Spectra.SIREN, -5.8);
   public static final Sources.Source NUKE_ALARM = new Sources.Source(153.0, Spectra.NUKE_ALARM, -7.0, -19.0);
   public static final Sources.Source GRID_FAIL = new Sources.Source(140.0, Spectra.GRID_FAIL, -8.2);
   public static final Sources.Source GRID_SPARK = new Sources.Source(115.0, Spectra.GRID_SPARK, -13.2);
   public static final Sources.Source GRID_HUM = new Sources.Source(84.0, Spectra.GRID_HUM, -17.0);
   public static final Sources.Source GRID_POWER_DOWN = new Sources.Source(100.0, Spectra.GRID_POWER_DOWN, -8.1);
   public static final Sources.Source GRID_POWER_UP = new Sources.Source(100.0, Spectra.GRID_POWER_UP, -9.0);
   public static final Sources.Source NUKE_COLLAPSE = new Sources.Source(125.0, Spectra.NUKE_COLLAPSE, -14.7, -19.0);
   public static final Sources.Source RUIN_DEBRIS = new Sources.Source(110.0, Spectra.DEBRIS_FALL, -11.9, -19.0);
   public static final Sources.Source NUKE_LAUNCH = new Sources.Source(Double.NaN, Spectra.NUKE_LAUNCH, -11.7, -19.0);
   public static final double FLAME_EFFICIENCY = 1.0E-6;
   public static final Sources.Source BLAST_FIRE = new Sources.Source(Double.NaN, Spectra.BLAST_FIRE, -13.5);
   public static final double IMPACT_EFFICIENCY = 1.0E-4;
   public static final Sources.Source EJECTA = new Sources.Source(Double.NaN, Spectra.DEBRIS_FALL, -11.9);
   public static final Sources.Source RUIN_GLASS = new Sources.Source(Double.NaN, Spectra.NUKE_GLASS, -8.4, -19.0);
   public static final Sources.Source RUIN_CLATTER = new Sources.Source(Double.NaN, Spectra.DEBRIS_FALL, -11.9, -19.0);
   public static final Sources.Source NUKE_FIRE = new Sources.Source(Double.NaN, Spectra.NUKE_FIRE, -14.5, -19.0);
   private static final List<Sources.Pending> PENDING = new ArrayList<>();
   private static long ticks;

   private Sources() {
   }

   public static double flame(double var0, Spectrum var2) {
      return lw(1.0E-6 * var0) + var2.aWeighting();
   }

   public static double fall(double var0, double var2, double var4, Spectrum var6) {
      return lw(1.0E-4 * var0 * 9.81 * var2 / Math.max(var4, 0.1)) + var6.aWeighting();
   }

   public static double lw(double var0) {
      return var0 > 0.0 ? 10.0 * Math.log10(var0 / 1.0E-12) : Double.NEGATIVE_INFINITY;
   }

   public static float volume(Sources.Source var0, Vec3 var1, Vec3 var2, Propagation.Weather var3) {
      return Loudness.volume(gain(var0, var1, var2, var3), var0.fileLufs);
   }

   static double gain(Sources.Source var0, Vec3 var1, Vec3 var2, Propagation.Weather var3) {
      if (!Double.isNaN(var0.lwA) && var0.lwA != Double.NEGATIVE_INFINITY) {
         double[] var4 = new double[Propagation.BANDS];
         Propagation.Path var5 = Propagation.Path.over(var1.distanceTo(var2), Hearing.height(var1, var2), var3);
         double var6 = Propagation.level(var0.lwA - var0.spectrum.aWeighting(), var0.spectrum, var5, var4);
         return Loudness.gain(var6, Propagation.margin(var4, var3), var0.ceilingLufs);
      } else {
         return 0.0;
      }
   }

   public static float volume(Sources.Source var0, Vec3 var1) {
      Minecraft var2 = Minecraft.getInstance();
      return var2.level == null ? 0.0F : volume(var0, var1, var2.gameRenderer.getMainCamera().getPosition(), Air.weather(var2.level));
   }

   public static void play(SoundEvent var0, Vec3 var1, Sources.Source var2, float var3) {
      play(var0, var1, var2, var3, (Sources.Player)null);
   }

   static void play(SoundEvent var0, Vec3 var1, Sources.Source var2, float var3, @Nullable Sources.Player var4) {
      Minecraft var5 = Minecraft.getInstance();
      if (var5.level != null) {
         PENDING.add(new Sources.Pending(var0, var1, var3, var2, var5.level, ticks, var4));
         tick(var5);
      }
   }

   static void tick() {
      ticks++;
      tick(Minecraft.getInstance());
   }

   private static void tick(Minecraft var0) {
      if (!PENDING.isEmpty()) {
         if (var0.level == null) {
            PENDING.clear();
         } else {
            Vec3 var1 = var0.gameRenderer.getMainCamera().getPosition();
            Propagation.Weather var2 = Air.weather(var0.level);
            Iterator var3 = PENDING.iterator();

            while (var3.hasNext()) {
               Sources.Pending var4 = (Sources.Pending)var3.next();
               double var5 = var1.distanceTo(var4.at);
               double var7 = (ticks - var4.born) * 343.0 / 20.0;
               if (var4.level != var0.level || var7 > 20580.0) {
                  var3.remove();
               } else if (!(var7 < var5)) {
                  var3.remove();
                  float var9 = volume(var4.source, var4.at, var1, var2);
                  if (!(var9 < 0.005F)) {
                     if (var4.player == null) {
                        ClientSounds.atEar(var4.event, var4.at, var9, var4.pitch);
                     } else {
                        var4.player.play(var4.event, var4.at, var9, var4.pitch);
                     }
                  }
               }
            }
         }
      }
   }

   static void reset() {
      PENDING.clear();
   }

   private record Pending(SoundEvent event, Vec3 at, float pitch, Sources.Source source, ClientLevel level, long born, @Nullable Sources.Player player) {
   }

   @FunctionalInterface
   interface Player {
      void play(SoundEvent var1, Vec3 var2, float var3, float var4);
   }

   public record Source(double lwA, Spectrum spectrum, double fileLufs, double ceilingLufs) {
      Source(double var1, Spectrum var3, double var4) {
         this(var1, var3, var4, -13.5);
      }

      public Sources.Source power(double var1) {
         return new Sources.Source(var1, this.spectrum, this.fileLufs, this.ceilingLufs);
      }
   }
}
