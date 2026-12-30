package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.fx.layer.WaterDecal;
import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.fx.particle.FxBudget;
import com.flpv.inbound.client.fx.particle.FxPool;
import com.flpv.inbound.client.map.TerrainTiles;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.WaterModel;
import java.util.Locale;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class NukeWater {
   private static final RandomSource RANDOM = RandomSource.create();
   static final double BAND = 25.0;
   static final double CALM = 600.0;
   private static final double STEP = 4.0;
   private static final int MAX_SPOTS = 64;
   private static final double SPRAY_SPEED = 4.0;
   static final long GUESS_TICKS = 30L;
   static final long GUESS_TICKS_PAST = 100L;
   private static final int SPRAY_DARK = 13226712;
   private static final int SPRAY_LIGHT = 15922679;
   private static final float[] DARK = new float[64];
   private static final float[] FOAM = new float[64];
   private static int lastSpots;

   private NukeWater() {
   }

   static NukeWater.Under under(@Nullable ClientLevel var0, Detonation var1) {
      if (var0 != null && !var0.dimensionType().hasCeiling()) {
         int var2 = Mth.floor(var1.burst().x);
         int var3 = Mth.floor(var1.burst().z);
         int var4 = surfaceBlock(var1.groundY());
         LevelChunk var5 = var0.getChunkSource().getChunk(var2 >> 4, var3 >> 4, false);
         if (var5 != null) {
            return new NukeWater.Under(var5.getFluidState(new BlockPos(var2, var4, var3)).is(FluidTags.WATER) ? 1.0 : 0.0, NukeWater.Source.CHUNK);
         } else {
            OptionalInt var6 = TerrainTiles.waterDepth(var2, var3);
            return var6.isPresent()
               ? new NukeWater.Under(var6.getAsInt() > 0 ? 1.0 : 0.0, NukeWater.Source.TILES)
               : new NukeWater.Under(guess(var1.groundY(), 63), NukeWater.Source.SEA_LEVEL);
         }
      } else {
         return new NukeWater.Under(0.0, NukeWater.Source.NONE);
      }
   }

   static double guess(double var0, int var2) {
      return Mth.ceil(var0) == var2 ? 1.0 : 0.0;
   }

   static int surfaceBlock(double var0) {
      return Mth.ceil(var0) - 1;
   }

   static boolean settles(NukeWater.Under var0, long var1, boolean var3) {
      return var0.sure() || var1 > (var3 ? 30L : 100L);
   }

   static void tick(ClientNuclear.Active var0, ClientLevel var1, Vec3 var2) {
      front(var0, var1, var2);
   }

   static void resolve(ClientNuclear.Active var0, @Nullable ClientLevel var1) {
      BurstWater var2 = var0.water;
      if (!var2.settled()) {
         NukeWater.Under var3 = under(var1, var0.d);
         var2.set(var3.water(), var3.water() * WaterModel.wetBurst(var0.d.hobMetres(), var0.d.yieldKt()));
         var0.pall.water(var3.water(), var2.wet());
         if (settles(var3, var0.age(), var0.live)) {
            var2.settle(var3.source());
         }
      }
   }

   static boolean water(LevelChunk var0, int var1, int var2, MutableBlockPos var3) {
      int var4 = var0.getHeight(Types.MOTION_BLOCKING, var1 & 15, var2 & 15) - 1;
      return var4 >= var0.getMinBuildHeight() && var0.getFluidState(var3.set(var1, var4, var2)).is(FluidTags.WATER);
   }

   static boolean waterAround(ClientLevel var0, double var1, double var3) {
      MutableBlockPos var5 = new MutableBlockPos();
      int var6 = 0;

      for (int var7 = 0; var7 < 5; var7++) {
         int var8 = Mth.floor(var1) + (var7 == 1 ? 8 : (var7 == 2 ? -8 : 0));
         int var9 = Mth.floor(var3) + (var7 == 3 ? 8 : (var7 == 4 ? -8 : 0));
         LevelChunk var10 = var0.getChunkSource().getChunk(var8 >> 4, var9 >> 4, false);
         if (var10 != null && water(var10, var8, var9, var5)) {
            var6++;
         }
      }

      return var6 >= 3;
   }

   private static double wind(Detonation var0, double var1) {
      return var0.groundWind(var0.groundOf(var1));
   }

   private static void front(ClientNuclear.Active var0, ClientLevel var1, Vec3 var2) {
      lastSpots = 0;
      if (!var1.dimensionType().hasCeiling()) {
         Detonation var3 = var0.d;
         double var4 = var0.ticks(0.0F);
         double var6 = var3.frontRadius(var4);
         double var8 = Math.max(0.0, var3.burst().y - var3.groundY());
         if (!(var6 <= var8)) {
            double var10 = Math.sqrt(var6 * var6 - var8 * var8);
            double var12 = var2.x - var3.burst().x;
            double var14 = var2.z - var3.burst().z;
            double var16 = Math.sqrt(var12 * var12 + var14 * var14);
            if (!(Math.abs(var16 - var10) > 160.0)) {
               double var18 = wind(var3, var6);
               double var20 = WaterModel.spray(var18);
               if (!(var20 < 0.02)) {
                  double var22 = var3.blocks(WaterModel.sprayHeight(var18));
                  double var24 = var16 < 1.0 ? Math.PI : Math.acos(Mth.clamp((var16 * var16 + var10 * var10 - 25600.0) / (2.0 * var16 * var10), -1.0, 1.0));
                  double var26 = Math.atan2(var14, var12);
                  double var28 = Math.min(4.0, var3.frontRadius(var4 + 1.0) - var6);
                  double var30 = 10.0 * var3.scale();
                  double var32 = Math.max(0.0, var6 - var3.frontRadius(Math.max(0.0, var4 - var30)));
                  int var34 = Math.min(64, (int)Math.round(2.0 * var24 * var10 / 4.0 * var20 * Fx.density(var2)));
                  boolean var35 = !NukePall.drawsHead(var0, var2);
                  MutableBlockPos var36 = new MutableBlockPos();

                  for (int var37 = 0; var37 < var34; var37++) {
                     double var38 = var26 + (RANDOM.nextDouble() * 2.0 - 1.0) * var24;
                     double var40 = Math.cos(var38);
                     double var42 = Math.sin(var38);
                     double var44 = var10 - var32 - RANDOM.nextDouble() * Math.min(10.0, var22 * 0.4);
                     double var46 = var3.burst().x + var40 * var44;
                     double var48 = var3.burst().z + var42 * var44;
                     if (!((var46 - var2.x) * (var46 - var2.x) + (var48 - var2.z) * (var48 - var2.z) > 25600.0)) {
                        int var50 = Mth.floor(var46);
                        int var51 = Mth.floor(var48);
                        LevelChunk var52 = var1.getChunkSource().getChunk(var50 >> 4, var51 >> 4, false);
                        if (var52 != null && water(var52, var50, var51, var36)) {
                           double var53 = var36.getY() + 0.9;
                           lastSpots++;
                           double var55 = Math.pow(RANDOM.nextDouble(), 2.2);
                           double var57 = var22 * 0.85 * var55;
                           if (var35) {
                              double var59 = var28 * (0.35 + 0.45 * RANDOM.nextDouble());
                              Fx.smoke()
                                 .vel(var40 * var59, (0.03 + 0.12 * RANDOM.nextDouble()) * (1.0 - var55), var42 * var59)
                                 .size((float)(2.0 + 0.1 * var57), (float)(6.0 + Math.min(14.0, var22 * 0.3) + 4.0 * RANDOM.nextDouble()))
                                 .growFast()
                                 .life(40 + RANDOM.nextInt(50))
                                 .color(13226712, 15922679)
                                 .alpha((float)(0.22 + 0.25 * var20))
                                 .drag(0.94F)
                                 .smooth()
                                 .wind(0.0F)
                                 .fadeIn(6)
                                 .fadeFrom(0.3F)
                                 .budget(FxBudget.SPRAY)
                                 .spawn(var1, var46, var53 + 0.3 + var57, var48);
                           }

                           if (RANDOM.nextDouble() < 0.4 + 0.6 * var20) {
                              for (int var62 = 0; var62 < 2; var62++) {
                                 double var60 = Math.min(4.0, 0.6 + var28) * (0.4 + 0.6 * RANDOM.nextDouble());
                                 Fx.smoke()
                                    .vel(var40 * var60, 0.15 + 0.45 * var20 * RANDOM.nextDouble(), var42 * var60)
                                    .size(0.1F, 0.16F)
                                    .life(18 + RANDOM.nextInt(20))
                                    .color(14477036, 15922679)
                                    .alpha(0.9F)
                                    .drag(0.98F)
                                    .gravity(0.06F)
                                    .collide()
                                    .wind(0.0F)
                                    .fadeIn(0)
                                    .fadeFrom(0.7F)
                                    .budget(FxBudget.SPRAY)
                                    .spawn(var1, var46, var53 + 0.2 + RANDOM.nextDouble() * Math.min(4.0, var57 + 1.0), var48);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void decals(float var0) {
      for (ClientNuclear.Active var2 : ClientNuclear.detonations()) {
         decal(var2, var0);
      }
   }

   static void decal(ClientNuclear.Active var0, float var1) {
      if (WaterDecal.wanted()) {
         Detonation var2 = var0.d;
         double var3 = var0.ticks(var1);
         double var5 = var2.frontRadius(var3);
         double var7 = Math.max(0.0, var2.burst().y - var2.groundY());
         if (!(var5 <= var7)) {
            double var9 = Math.sqrt(var5 * var5 - var7 * var7);
            if (profile(var2, var3, var9, var7, DARK, FOAM)) {
               WaterDecal.ring(var2.burst().x, var2.burst().z, var9, var9, DARK, FOAM);
            }
         }
      }
   }

   static boolean profile(Detonation var0, double var1, double var3, double var5, float[] var7, float[] var8) {
      float var9 = 0.0F;

      for (int var10 = 0; var10 < var7.length; var10++) {
         double var11 = WaterDecal.sampleAt(var10, var3);
         double var13 = Math.max(0.0, var3 - var11);
         double var15 = Math.hypot(var13, var5);
         double var17 = Math.max(0.0, var1 - var0.arrivalTicks(var15));
         double var19 = wind(var0, var15);
         var7[var10] = (float)WaterModel.darkness(var19, var17, 25.0, 600.0);
         var8[var10] = (float)WaterModel.whitecaps(var19, var17, 600.0);
         var9 = Math.max(var9, Math.max(var7[var10], var8[var10]));
      }

      return var9 > 0.004F;
   }

   public static String describe() {
      StringBuilder var0 = new StringBuilder();

      for (ClientNuclear.Active var2 : ClientNuclear.detonations()) {
         double var3 = var2.seconds(0.0F);
         WaterModel.Column var5 = var2.water.wet() > 0.0 ? WaterModel.column(var3, var2.d.yieldKt()) : null;
         String var6 = var5 == null ? "none" : String.format(Locale.ROOT, "top %.0f m, r %.0f m, water %.2f", var5.top(), var5.outer(), var5.water());
         BlastWall.Wall var7 = var2.wall.wall(var3);
         var0.append(
            String.format(
               Locale.ROOT,
               " [#%d t=%.1fs wet=%.2f (%s) column %s, surge r %.0f m, wall=%.0f]",
               var2.d.id(),
               var3,
               var2.water.wet(),
               var2.water.source(),
               var6,
               WaterModel.surgeRadius(var3, var2.d.yieldKt()) * (var2.water.wet() > 0.0 ? 1 : 0),
               var7.head()
            )
         );
      }

      Minecraft var8 = Minecraft.getInstance();
      int var9 = var8.level == null ? 0 : FxPool.INSTANCE.live(FxBudget.SPRAY);
      int var10 = var8.level == null ? 0 : FxPool.INSTANCE.live(FxBudget.GROUND);
      return String.format(
         Locale.ROOT, "decal %s, spray spots %d, spray particles %d, ground dust particles %d%s", WaterDecal.describe(), lastSpots, var9, var10, var0
      );
   }

   static enum Source {
      CHUNK,
      TILES,
      SEA_LEVEL,
      NONE;
   }

   record Under(double water, NukeWater.Source source) {
      boolean sure() {
         return this.source == NukeWater.Source.CHUNK || this.source == NukeWater.Source.TILES;
      }
   }
}
