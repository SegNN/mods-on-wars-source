package com.flpv.inbound.nuclear;

import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.flpv.inbound.nuclear.model.ArrivalTable;
import com.flpv.inbound.nuclear.model.BlackRainModel;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.model.FalloutModel;
import com.flpv.inbound.nuclear.model.FireballModel;
import com.flpv.inbound.nuclear.model.FrontProfile;
import com.flpv.inbound.nuclear.model.HobBlast;
import com.flpv.inbound.nuclear.model.ThermalModel;
import com.flpv.inbound.util.StreamCodecs;
import com.flpv.inbound.util.Terrain;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public record Detonation(
   int id,
   Vec3 burst,
   double groundY,
   double yieldKt,
   boolean surface,
   long gameTime,
   float windDir,
   float windSpeed,
   float visibility,
   long seed,
   float scale,
   boolean fallout,
   float wave,
   long dayTime,
   boolean fires
) {
   public static final float OLD_WAVE = 0.17492712F;
   public static final long NO_DAY_TIME = Long.MIN_VALUE;
   public static final Codec<Detonation> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.INT.fieldOf("id").forGetter(Detonation::id),
            Vec3.CODEC.fieldOf("burst").forGetter(Detonation::burst),
            Codec.DOUBLE.fieldOf("ground_y").forGetter(Detonation::groundY),
            Codec.DOUBLE.fieldOf("yield").forGetter(Detonation::yieldKt),
            Codec.BOOL.fieldOf("surface").forGetter(Detonation::surface),
            Codec.LONG.fieldOf("game_time").forGetter(Detonation::gameTime),
            Codec.FLOAT.fieldOf("wind_dir").forGetter(Detonation::windDir),
            Codec.FLOAT.fieldOf("wind_speed").forGetter(Detonation::windSpeed),
            Codec.FLOAT.fieldOf("visibility").forGetter(Detonation::visibility),
            Codec.LONG.fieldOf("seed").forGetter(Detonation::seed),
            Codec.FLOAT.fieldOf("scale").forGetter(Detonation::scale),
            Codec.BOOL.fieldOf("fallout").forGetter(Detonation::fallout),
            Codec.FLOAT.optionalFieldOf("wave", 0.17492712F).forGetter(Detonation::wave),
            Codec.LONG.optionalFieldOf("day_time", Long.MIN_VALUE).forGetter(Detonation::dayTime),
            Codec.BOOL.optionalFieldOf("fires", true).forGetter(Detonation::fires)
         )
         .apply(var0, Detonation::new)
   );
   public static final StreamCodec<ByteBuf, Detonation> STREAM_CODEC = new StreamCodec<ByteBuf, Detonation>() {
      public Detonation decode(ByteBuf var1) {
         return new Detonation(
            ByteBufCodecs.VAR_INT.decode(var1),
            StreamCodecs.VEC3.decode(var1),
            var1.readDouble(),
            var1.readDouble(),
            var1.readBoolean(),
            var1.readLong(),
            var1.readFloat(),
            var1.readFloat(),
            var1.readFloat(),
            var1.readLong(),
            var1.readFloat(),
            var1.readBoolean(),
            0.17492712F
         );
      }

      public void encode(ByteBuf var1, Detonation var2) {
         ByteBufCodecs.VAR_INT.encode(var1, var2.id);
         StreamCodecs.VEC3.encode(var1, var2.burst);
         var1.writeDouble(var2.groundY);
         var1.writeDouble(var2.yieldKt);
         var1.writeBoolean(var2.surface);
         var1.writeLong(var2.gameTime);
         var1.writeFloat(var2.windDir);
         var1.writeFloat(var2.windSpeed);
         var1.writeFloat(var2.visibility);
         var1.writeLong(var2.seed);
         var1.writeFloat(var2.scale);
         var1.writeBoolean(var2.fallout);
      }
   };
   public static final double FAR_KPA = BlastModel.kpa(0.5);
   public static final double RUIN_EDGE_KPA = BlastModel.kpa(0.34);
   public static final double HIT_KPA = BlastModel.kpa(0.3);

   public Detonation(
      int var1,
      Vec3 var2,
      double var3,
      double var5,
      boolean var7,
      long var8,
      float var10,
      float var11,
      float var12,
      long var13,
      float var15,
      boolean var16,
      float var17
   ) {
      this(var1, var2, var3, var5, var7, var8, var10, var11, var12, var13, var15, var16, var17, Long.MIN_VALUE);
   }

   public Detonation(
      int var1,
      Vec3 var2,
      double var3,
      double var5,
      boolean var7,
      long var8,
      float var10,
      float var11,
      float var12,
      long var13,
      float var15,
      boolean var16,
      float var17,
      long var18
   ) {
      this(var1, var2, var3, var5, var7, var8, var10, var11, var12, var13, var15, var16, var17, var18, true);
   }

   public Detonation withWave(float var1) {
      return new Detonation(
         this.id,
         this.burst,
         this.groundY,
         this.yieldKt,
         this.surface,
         this.gameTime,
         this.windDir,
         this.windSpeed,
         this.visibility,
         this.seed,
         this.scale,
         this.fallout,
         var1,
         this.dayTime,
         this.fires
      );
   }

   public Detonation withFires(boolean var1) {
      return new Detonation(
         this.id,
         this.burst,
         this.groundY,
         this.yieldKt,
         this.surface,
         this.gameTime,
         this.windDir,
         this.windSpeed,
         this.visibility,
         this.seed,
         this.scale,
         this.fallout,
         this.wave,
         this.dayTime,
         var1
      );
   }

   public Detonation withDayTime(long var1) {
      return new Detonation(
         this.id,
         this.burst,
         this.groundY,
         this.yieldKt,
         this.surface,
         this.gameTime,
         this.windDir,
         this.windSpeed,
         this.visibility,
         this.seed,
         this.scale,
         this.fallout,
         this.wave,
         var1,
         this.fires
      );
   }

   public boolean hasDayTime() {
      return this.dayTime != Long.MIN_VALUE;
   }

   public double metres(double var1) {
      return var1 / this.scale;
   }

   public double blocks(double var1) {
      return var1 * this.scale;
   }

   public double hobMetres() {
      return this.metres(this.burst.y - this.groundY);
   }

   public double overpressureKpa(Vec3 var1) {
      double var2 = this.heightAbove(var1);
      double var4 = this.metres(var1.distanceTo(this.burst));
      return BlastModel.kpa(HobBlast.psi(Math.sqrt(Math.max(0.0, var4 * var4 - var2 * var2)), var2, this.yieldKt));
   }

   public double psi(Vec3 var1) {
      return BlastModel.psi(this.overpressureKpa(var1));
   }

   public double groundOverpressureKpa(double var1) {
      return BlastModel.kpa(HobBlast.psi(this.metres(var1), this.groundHob(), this.yieldKt));
   }

   public double groundRange(double var1) {
      return this.blocks(HobBlast.rangeFor(BlastModel.psi(var1), this.groundHob(), this.yieldKt));
   }

   public double slantOf(double var1) {
      return Math.hypot(var1, this.blocks(this.groundHob()));
   }

   public double groundOf(double var1) {
      double var3 = this.blocks(this.groundHob());
      return Math.sqrt(Math.max(0.0, var1 * var1 - var3 * var3));
   }

   public double dynamicPressureKpa(Vec3 var1) {
      return BlastModel.dynamicPressureKpa(this.overpressureKpa(var1)) * this.along(var1);
   }

   public double blastWind(Vec3 var1) {
      return BlastModel.windSpeed(this.overpressureKpa(var1)) * Math.sqrt(this.along(var1));
   }

   public double groundWind(double var1) {
      double var3 = this.metres(var1);
      return BlastModel.windSpeed(this.groundOverpressureKpa(var1)) * Math.sqrt(HobBlast.alongGround(var3, this.groundHob(), this.yieldKt));
   }

   public double positivePhaseSeconds(Vec3 var1) {
      double var2 = this.heightAbove(var1);
      double var4 = this.metres(var1.distanceTo(this.burst));
      return HobBlast.positivePhaseSeconds(Math.sqrt(Math.max(0.0, var4 * var4 - var2 * var2)), var2, this.yieldKt);
   }

   public double groundPositivePhaseSeconds(double var1) {
      return HobBlast.positivePhaseSeconds(this.metres(var1), this.groundHob(), this.yieldKt);
   }

   public double positivePhaseTicks(double var1) {
      return this.groundPositivePhaseSeconds(this.groundOf(var1)) * 20.0 * this.scale;
   }

   public double phaseEndRadius(double var1) {
      double var3 = 0.0;
      double var5 = this.frontRadius(var1);
      if (!(var5 <= 0.0) && !(this.arrivalTicks(var3) + this.positivePhaseTicks(var3) > var1)) {
         for (int var7 = 0; var7 < 40; var7++) {
            double var8 = 0.5 * (var3 + var5);
            if (this.arrivalTicks(var8) + this.positivePhaseTicks(var8) <= var1) {
               var3 = var8;
            } else {
               var5 = var8;
            }
         }

         return var3;
      } else {
         return 0.0;
      }
   }

   private double along(Vec3 var1) {
      double var2 = this.heightAbove(var1);
      double var4 = this.metres(var1.distanceTo(this.burst));
      return HobBlast.alongGround(Math.sqrt(Math.max(0.0, var4 * var4 - var2 * var2)), var2, this.yieldKt);
   }

   private double heightAbove(Vec3 var1) {
      return Math.max(0.0, this.metres(this.burst.y - var1.y));
   }

   private double groundHob() {
      return Math.max(0.0, this.hobMetres());
   }

   public static double throwSpeed(double var0) {
      return Math.min(6.0, 0.8 * Math.sqrt(var0));
   }

   public ArrivalTable arrival() {
      return Detonation.Caches.arrival(this);
   }

   public FrontProfile front() {
      return Detonation.Caches.front(this);
   }

   public double arrivalTicks(double var1) {
      return this.front().arrivalTicks(var1);
   }

   public double pulseTicks() {
      return FireballModel.pulseSeconds(this.yieldKt) * 20.0 * this.scale;
   }

   public double flashTicks(double var1, double var3) {
      return FireballModel.thermalTau(var1 <= var3 ? 1.0 : var3 / var1) / 10.0 * this.pulseTicks();
   }

   public double frontRadius(double var1) {
      return this.front().radiusAt(var1);
   }

   public double radiusMax() {
      return Detonation.Caches.radiusMax(this);
   }

   public double blastReach() {
      return Detonation.Caches.blastReach(this);
   }

   public double ruinRadius() {
      return Detonation.Caches.ruinRadius(this);
   }

   public double fluence(Vec3 var1) {
      return ThermalModel.fluenceCalPerCm2(Math.max(1.0, this.metres(var1.distanceTo(this.burst))), this.yieldKt, this.surface, this.visibility);
   }

   public double fireballRadius() {
      return this.blocks(FireballModel.maxRadius(this.yieldKt, this.surface));
   }

   public FalloutModel falloutModel() {
      return new FalloutModel(this.yieldKt, this.hobMetres(), this.windDir, this.windSpeed);
   }

   public BlackRainModel blackRainModel() {
      return Detonation.Caches.blackRain(this);
   }

   public boolean hasFallout() {
      return this.fallout && (this.falloutModel().surfaceFraction() > 0.0 || this.blackRainModel().fireRadiusM() > 0.0);
   }

   public double falloutRate(double var1, double var3, long var5) {
      if (!this.hasFallout()) {
         return 0.0;
      } else {
         double var7 = var5 / 1000.0;
         double var9 = this.metres(var1 - this.burst.x);
         double var11 = this.metres(var3 - this.burst.z);
         double var13 = this.blackRainModel().depositH1(var9, var11, var5 / 20.0);
         double var15 = Math.pow(Math.max(var7, 0.5), -1.2);
         return this.falloutModel().doseRate(var9, var11, var7) + var13 * var15;
      }
   }

   public double falloutArrivalTicks(double var1, double var3) {
      return this.falloutModel().arrivalHours(this.metres(var1 - this.burst.x), this.metres(var3 - this.burst.z)) * 1000.0;
   }

   public boolean blackRain(double var1, double var3, long var5) {
      return this.blackRainModel().raining(this.metres(var1 - this.burst.x), this.metres(var3 - this.burst.z), var5 / 20.0);
   }

   public double blackRainEndTicks() {
      return this.blackRainModel().endSeconds() * 20.0;
   }

   public static boolean underOpenSky(Level var0, Vec3 var1) {
      return Terrain.height(var0, Types.MOTION_BLOCKING, Mth.floor(var1.x), Mth.floor(var1.z)) <= var1.y;
   }

   private static final class Caches {
      private static final Map<Detonation, ArrivalTable> ARRIVAL = Collections.synchronizedMap(new WeakHashMap<>());
      private static final Map<Detonation, FrontProfile> FRONT = Collections.synchronizedMap(new WeakHashMap<>());
      private static final Map<Detonation, Double> RADIUS = Collections.synchronizedMap(new WeakHashMap<>());
      private static final Map<Detonation, Double> RUINS = Collections.synchronizedMap(new WeakHashMap<>());
      private static final Map<Detonation, Double> REACH = Collections.synchronizedMap(new WeakHashMap<>());
      private static final int REACH_HEIGHTS = 32;
      private static final Map<Detonation, BlackRainModel> RAIN = Collections.synchronizedMap(new WeakHashMap<>());

      static double ruinRadius(Detonation var0) {
         return RUINS.computeIfAbsent(
            var0, var0x -> Math.min(var0x.radiusMax() * 1.5, Math.max(var0x.radiusMax(), var0x.groundRange(Detonation.RUIN_EDGE_KPA)))
         );
      }

      static ArrivalTable arrival(Detonation var0) {
         return ARRIVAL.computeIfAbsent(var0, var0x -> ArrivalTable.of(var0x.yieldKt, var0x.groundHob(), Math.max(1000.0, var0x.metres(tableRange(var0x)))));
      }

      static FrontProfile front(Detonation var0) {
         return FRONT.computeIfAbsent(
            var0,
            var0x -> FrontProfile.of(
               var0x.arrival(),
               var0x.scale,
               FrontProfile.slowFrom(var0x.fireballRadius()),
               var0x.slantOf(var0x.groundRange(Detonation.HIT_KPA)),
               tableRange(var0x),
               var0x.wave * 17.15
            )
         );
      }

      private static double tableRange(Detonation var0) {
         return Math.max(var0.radiusMax() * 1.5, var0.blastReach());
      }

      static double blastReach(Detonation var0) {
         return REACH.computeIfAbsent(var0, var0x -> {
            double var1 = var0x.groundHob();
            double var3 = BlastModel.psi(Detonation.HIT_KPA);
            double var5 = 0.0;

            for (int var7 = 0; var7 <= 32; var7++) {
               double var8 = var1 * var7 / 32.0;
               double var10 = HobBlast.rangeFor(var3, var8, var0x.yieldKt);
               if (var10 > 0.0) {
                  var5 = Math.max(var5, Math.hypot(var10, var8));
               }
            }

            return var0x.blocks(var5);
         });
      }

      static BlackRainModel blackRain(Detonation var0) {
         return RAIN.computeIfAbsent(var0, var0x -> {
            double var1 = Math.max(0.0, var0x.hobMetres());
            double var3 = ThermalModel.rangeForFluence(5.0, var0x.yieldKt, var0x.surface, var0x.visibility);
            double var5 = var0x.fires ? Math.sqrt(Math.max(0.0, var3 * var3 - var1 * var1)) : 0.0;
            return new BlackRainModel(var0x.yieldKt, var5, var0x.windDir, var0x.windSpeed, 1.0 - var0x.falloutModel().surfaceFraction());
         });
      }

      static double radiusMax(Detonation var0) {
         return RADIUS.computeIfAbsent(var0, var0x -> {
            double var1 = ThermalModel.rangeForFluence(3.0, var0x.yieldKt, var0x.surface, var0x.visibility);
            return Math.max(var0x.groundRange(Detonation.FAR_KPA), var0x.groundOf(var0x.blocks(var1)));
         });
      }
   }
}
