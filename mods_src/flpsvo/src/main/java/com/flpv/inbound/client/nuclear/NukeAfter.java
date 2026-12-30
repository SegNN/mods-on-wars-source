package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.far.FarTerrain;
import com.flpv.inbound.client.fx.BlastEffects;
import com.flpv.inbound.client.fx.FireWatch;
import com.flpv.inbound.client.sound.AmbientLoop;
import com.flpv.inbound.client.sound.FireRoar;
import com.flpv.inbound.client.sound.Sources;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class NukeAfter {
   static final int QUADRANTS = 4;
   static final double STORM_FLAME_M = 5.0;
   static final float[] ROAR_TONES = new float[]{0.9F, 0.97F, 1.04F, 1.11F};
   static final float WIND_TONE = 1.0F;
   private static final double WIND_RANGE = 1500.0;
   private static final double WIND_REF = 50.0;
   private static final double WIND_VOLUME = 0.3;
   private static final double ARC = 64.0;
   private static final int EVERY = 5;
   private static final double COLLAPSE_TAU = 2400.0;
   private static final int RUINS_KEPT = 512;
   private static final double COLLAPSE_RATE = 0.02;
   private static final double TRUST_MIN = 40.0;
   private final ClientNuclear.Active a;
   private final Detonation d;
   private final RandomSource random;
   @Nullable
   private FireField field;
   private List<FireField.Secondary> secondaries = List.of();
   private int nextSecondary = -1;
   private final AmbientLoop[] roar = new AmbientLoop[4];
   @Nullable
   private AmbientLoop wind;
   private final int[] retry = new int[5];
   private final float[] roarVolume = new float[4];
   private final double[] roarDistance = new double[4];
   private final FireRoar fire = new FireRoar();
   private double stormWatts;
   private double seenWatts;
   private float windVolume;
   private Vec3 windToward = Vec3.ZERO;
   private double windDistance;
   private double trust = 1.0;
   private double modelLoaded;
   private double seenLoaded;
   private double modelRest = 1.0;
   private final List<BlockPos> ruins = new ArrayList<>();
   private int ruinsSeen;
   private double firstRuin = Double.NaN;
   private int fired;

   NukeAfter(ClientNuclear.Active var1) {
      this.a = var1;
      this.d = var1.d;
      this.random = RandomSource.create(this.d.seed() ^ 718821L);
   }

   private FireField field() {
      if (this.field == null) {
         this.field = new FireField(this.d);
         this.secondaries = this.field.secondaries();
      }

      return this.field;
   }

   boolean burning() {
      double var1 = this.a.ticks(0.0F);
      return var1 > 0.0 && var1 < this.field().endTicks() && this.field().total > 0.0;
   }

   void tick() {
      Minecraft var1 = Minecraft.getInstance();
      ClientLevel var2 = var1.level;
      if (var2 != null) {
         FireField var3 = this.field();
         double var4 = this.a.ticks(0.0F);
         if (this.nextSecondary < 0) {
            this.nextSecondary = 0;

            while (this.nextSecondary < this.secondaries.size() && this.secondaries.get(this.nextSecondary).ticks() <= var4) {
               this.nextSecondary++;
            }
         }

         Vec3 var6 = var1.gameRenderer.getMainCamera().getPosition();
         boolean var7 = var3.total > 0.0 && var4 < var3.endTicks();
         if (!var7 && !this.a.storm.burningAt(var4)) {
            this.end();
         } else {
            if ((long)var4 % 5L == 0L) {
               this.measure(var2, var3, var4, var6, var7);
            }

            this.sound(var6);
            if (var7) {
               this.secondaries(var2, var4);
            }

            this.collapses(var4);
         }
      }
   }

   private void measure(ClientLevel var1, FireField var2, double var3, Vec3 var5, boolean var6) {
      double[] var7 = new double[4];
      double var8 = 0.0;
      Vec3 var10 = this.d.burst();
      double var11 = this.d.ruinRadius() + 64.0;
      double[] var13 = new double[]{0.0};
      this.fire.clear();
      FireWatch.forEach((var7x, var9, var11x, var13x) -> {
         if (!(Math.hypot(var7x - var10.x, var11x - var10.z) > var11)) {
            var13[0] += var13x;
            this.fire.add(var7x - var5.x, var9 - var5.y, var11x - var5.z, var13x * 175000.0);
            sink(var7, var5, var7x, var11x, var13x);
         }
      });
      this.seenWatts = var13[0] * 175000.0;
      this.stormWatts = this.storm(var1, var3, var5);
      this.roar();
      if (!var6) {
         this.windVolume = 0.0F;
      } else {
         double var14 = var2.burning(var3);
         double var16 = var14 <= 0.0 ? 0.0 : Math.max(0.0, 1.0 - var13[0] / var14);
         double var18 = this.d.fires() ? this.trust * var16 : 0.0;

         for (int var20 = 0; var20 < var2.fires.length; var20++) {
            double var21 = var2.burning(var20, var3);
            if (!(var21 <= 0.0)) {
               double var23 = FireField.radius(var20);
               int var25 = (int)Math.max(8.0, Math.min(96.0, Math.ceil((Math.PI * 2) * var23 / 64.0)));
               double var26 = var21 / var25;
               double var28 = var20 * 0.618;

               for (int var30 = 0; var30 < var25; var30++) {
                  double var31 = (Math.PI * 2) * (var30 + 0.5) / var25 + var28;
                  double var33 = var10.x + Math.cos(var31) * var23;
                  double var35 = var10.z + Math.sin(var31) * var23;
                  if (var1.getChunkSource().getChunk((int)Math.floor(var33) >> 4, (int)Math.floor(var35) >> 4, false) != null) {
                     var8 += var26;
                  } else {
                     sink(var7, var5, var33, var35, var26 * var18);
                  }
               }
            }
         }

         this.modelLoaded = var8;
         this.modelRest = var16;
         this.seenLoaded = var13[0];
         if (var8 >= 40.0) {
            this.trust = this.trust + 0.2 * (Math.min(4.0, var13[0] / var8) - this.trust);
            if (var3 < var2.lastIgnition() + 400.0 + 4200.0) {
               this.a.storm.seen(this.trust);
            }
         }

         double var37 = var7[3];
         this.windVolume = var37 <= 0.0 ? 0.0F : (float)(0.3 * Math.min(1.0, Math.sqrt(var37 / 50.0)));
         if (this.windVolume < 0.03F) {
            this.windVolume = 0.0F;
         }

         this.windToward = var37 <= 0.0 ? Vec3.ZERO : new Vec3(var7[0] / var37, var5.y, var7[1] / var37);
         this.windDistance = var37 <= 0.0 ? 0.0 : var7[2] / var37;
      }
   }

   private double storm(ClientLevel var1, double var2, Vec3 var4) {
      FireStorm var5 = this.a.storm;
      var5.refresh(var2);
      double var6 = var5.gate();
      float[] var8 = var5.map();
      int var9 = var5.side();
      if (!(var6 < 0.001) && var9 != 0 && var8.length >= var9 * var9 * 4) {
         double var10 = var5.cell();
         double var12 = var5.half();
         double var14 = var10 * var10;
         double var16 = this.d.groundY() + 5.0;
         double var18 = 0.0;
         Vec3 var20 = this.d.burst();

         for (int var21 = 0; var21 < var9 * var9; var21++) {
            double var22 = var8[var21 * 4];
            if (!(var22 <= 0.0)) {
               double var24 = var20.x + (var21 % var9 + 0.5) * var10 - var12;
               double var26 = var20.z + (var21 / var9 + 0.5) * var10 - var12;
               if (var1.getChunkSource().getChunk((int)Math.floor(var24) >> 4, (int)Math.floor(var26) >> 4, false) == null) {
                  double var28 = var6 * var22 * var14 * 175000.0;
                  this.fire.add(var24 - var4.x, var16 - var4.y, var26 - var4.z, var28);
                  var18 += var28;
               }
            }
         }

         return var18;
      } else {
         return 0.0;
      }
   }

   private void roar() {
      Sources.Source var1 = Sources.NUKE_FIRE;
      ClientLevel var2 = Minecraft.getInstance().level;
      this.fire.finish(var1.spectrum(), var2 == null ? Propagation.Weather.NIGHT : Air.weather(var2));

      for (int var3 = 0; var3 < 4; var3++) {
         this.roarVolume[var3] = this.fire.volume(var3, var1.fileLufs(), var1.ceilingLufs());
         this.roarDistance[var3] = this.fire.distance(var3);
      }
   }

   private static void sink(double[] var0, Vec3 var1, double var2, double var4, double var6) {
      if (!(var6 <= 0.0)) {
         double var8 = var2 - var1.x;
         double var10 = var4 - var1.z;
         double var12 = Math.sqrt(var8 * var8 + var10 * var10);
         if (var12 < 1500.0) {
            double var14 = var6 / Math.max(30.0, var12);
            var0[0] += var14 * var2;
            var0[1] += var14 * var4;
            var0[2] += var14 * var12;
            var0[3] += var14;
         }
      }
   }

   private void sound(Vec3 var1) {
      boolean var2 = Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.AMBIENT) > 0.0F;

      for (int var3 = 0; var3 < 4; var3++) {
         double var4 = (Math.PI * 2) * var3 / 4.0;
         Vec3 var6 = var1.add(Math.cos(var4) * 10.0, 0.0, Math.sin(var4) * 10.0);
         this.roar[var3] = this.loop(
            var3,
            this.roar[var3],
            var2,
            var1,
            var6,
            this.roarVolume[var3],
            this.roarDistance[var3],
            (SoundEvent)ModSounds.NUKE_FIRE.get(),
            ROAR_TONES[var3],
            this.d.seed() + var3
         );
      }

      this.wind = this.loop(
         4, this.wind, var2, var1, this.windToward, this.windVolume, this.windDistance, (SoundEvent)ModSounds.NUKE_FIRE_WIND.get(), 1.0F, this.d.seed() ^ 61L
      );
   }

   @Nullable
   private AmbientLoop loop(
      int var1, @Nullable AmbientLoop var2, boolean var3, Vec3 var4, Vec3 var5, float var6, double var7, SoundEvent var9, float var10, long var11
   ) {
      if (this.retry[var1] > 0) {
         this.retry[var1]--;
      }

      if (var2 != null && var2.playing()) {
         var2.set(var4, var5, var6, var7);
         return var2;
      } else {
         if (var2 != null) {
            var2.end();
         }

         if (!(var6 <= 0.0F) && var3 && this.retry[var1] <= 0) {
            AmbientLoop var13 = new AmbientLoop(var9, SoundSource.AMBIENT, var10, var11);
            var13.set(var4, var5, var6, var7);
            Minecraft.getInstance().getSoundManager().play(var13);
            this.retry[var1] = 20;
            return var13;
         } else {
            return null;
         }
      }
   }

   private void secondaries(ClientLevel var1, double var2) {
      while (this.nextSecondary < this.secondaries.size() && this.secondaries.get(this.nextSecondary).ticks() <= var2) {
         FireField.Secondary var4 = this.secondaries.get(this.nextSecondary++);
         if (this.d.fires() && !(this.trust < 0.2)) {
            double var5 = FarTerrain.of(var1).at((int)Math.floor(var4.x()), (int)Math.floor(var4.z()));
            if (Double.isNaN(var5) || var5 <= var1.getMinBuildHeight() + 1) {
               var5 = this.d.groundY() + 1.0;
            }

            BlastEffects.blast(
               new S2C.Blast(
                  var4.big() ? 1 : 0, new Vec3(var4.x(), var5 + 0.5, var4.z()), GroundMaterial.BRICK.ordinal(), (float)var5, var4.seed(), Optional.empty(), -1
               )
            );
            this.fired++;
         }
      }
   }

   void ruins(List<S2C.NukeDebris.Piece> var1) {
      if (Double.isNaN(this.firstRuin)) {
         this.firstRuin = this.a.ticks(0.0F);
      }

      for (S2C.NukeDebris.Piece var3 : var1) {
         this.ruinsSeen++;
         if (this.ruins.size() < 512) {
            this.ruins.add(var3.pos());
         } else {
            int var4 = this.random.nextInt(this.ruinsSeen);
            if (var4 < 512) {
               this.ruins.set(var4, var3.pos());
            }
         }
      }
   }

   private void collapses(double var1) {
      if (!this.ruins.isEmpty() && !Double.isNaN(this.firstRuin) && !(var1 < this.firstRuin + 40.0)) {
         double var3 = 0.02 * Math.exp(-(var1 - this.firstRuin) / 2400.0);
         if (!(this.random.nextDouble() >= var3)) {
            BlockPos var5 = this.ruins.get(this.random.nextInt(this.ruins.size()));
            Vec3 var6 = Vec3.atCenterOf(var5);
            boolean var7 = this.random.nextFloat() < 0.35F;
            Sources.play(
               var7 ? (SoundEvent)ModSounds.DEBRIS_FALL.get() : (SoundEvent)ModSounds.NUKE_COLLAPSE.get(),
               var6,
               var7 ? Sources.RUIN_DEBRIS : Sources.NUKE_COLLAPSE,
               0.8F + this.random.nextFloat() * 0.3F
            );
         }
      }
   }

   void end() {
      for (AmbientLoop var4 : this.roar) {
         if (var4 != null) {
            var4.end();
         }
      }

      if (this.wind != null) {
         this.wind.end();
      }
   }

   String describe() {
      FireField var1 = this.field();
      double var2 = this.a.ticks(0.0F);
      return String.format(
         Locale.ROOT,
         "fire model %.0f burning %.0f trust %.2f rest %.2f (model here %.0f seen %.0f) heat storm %.0f MW seen %.1f MW roar %.1f/%.1f/%.1f/%.1f dBA vol %.3f/%.3f/%.3f/%.3f wind %.2f secondary %d/%d ruins %d",
         var1.total,
         var1.burning(var2),
         this.trust,
         this.modelRest,
         this.modelLoaded,
         this.seenLoaded,
         this.stormWatts / 1000000.0,
         this.seenWatts / 1000000.0,
         this.fire.level(0),
         this.fire.level(1),
         this.fire.level(2),
         this.fire.level(3),
         this.roarVolume[0],
         this.roarVolume[1],
         this.roarVolume[2],
         this.roarVolume[3],
         this.windVolume,
         this.fired,
         this.secondaries.size(),
         this.ruins.size()
      );
   }
}
