package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.far.Sight;
import com.flpv.inbound.client.fx.layer.PallPass;
import com.flpv.inbound.client.sound.SoundFilters;
import com.flpv.inbound.nuclear.Detonation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class NukePall {
   static final double TILE_M = 256.0;
   static final double MUFFLE_PER_SIGMA = 25.0;
   private static final PallPass.Frame FRAME = new PallPass.Frame();
   private static final float[] ROW = new float[1536];
   private static final double[] DRIFT = new double[2];
   private static final double[] SURGE = new double[3];
   private static final Vector3f LO = new Vector3f();
   private static final Vector3f HI = new Vector3f();
   private static final Vector3f CULL = new Vector3f();
   private static final float[] GLOW = new float[8];
   private static final float[] WALL = new float[20];
   private static final float[] WALL_TICK = new float[20];
   public static final double[] DUST = new double[]{0.6, 0.53, 0.45};
   static final double[] SMOKE = new double[]{0.3, 0.27, 0.24};
   static final double[] FIRE = new double[]{1.0, 0.541, 0.18};
   private static final double DUST_G = PallLight.truncated(0.6);
   private static final double[] DUST_W = albedo(DUST);
   private static final double[] SMOKE_W = albedo(SMOKE);
   private static final NukePall.Sky SKY = new NukePall.Sky();
   private static final float[] DUST_WALL = new float[20];
   private static final float[] DUST_GLOW = new float[8];
   private static final ClientNuclear.Active[] SLOTTED = new ClientNuclear.Active[2];
   private static final int SIDES_AND_NEAR = 31;
   private static volatile float sigma;
   private static volatile float mist;
   private static volatile float muffle;
   private static volatile float tauUp;
   private static volatile float tauDown;
   private static volatile double earX;
   private static volatile double earY;
   private static volatile double earZ;

   private NukePall() {
   }

   static PallPass.Quality quality() {
      return switch ((InboundConfig.Client.DustQuality)InboundConfig.CLIENT.nukeDustQuality.get()) {
         case OFF -> PallPass.Quality.OFF;
         case LOW -> PallPass.Quality.LOW;
         case MEDIUM -> PallPass.Quality.HIGH;
         case HIGH -> PallPass.Quality.HIGH;
      };
   }

   static boolean muffles() {
      return quality() != PallPass.Quality.OFF && (Boolean)InboundConfig.CLIENT.soundMuffling.get();
   }

   static void tick(ClientLevel var0, Vec3 var1) {
      List<ClientNuclear.Active> var2 = ClientNuclear.detonations();
      FireStorms.tick(var2);
      if (var2.isEmpty()) {
         unmuffle();
         tauDown = 0.0F;
         tauUp = 0.0F;
         mist = 0.0F;
         sigma = 0.0F;
         NukeAsh.tick(var0, var1, 0.0, 0.0, (ClientNuclear.Active)null);
      } else {
         PallPass.prepare();
         double var3 = 0.0;
         double var5 = 0.0;
         double var7 = 0.0;
         double var9 = 0.0;
         double var11 = 0.0;
         double var13 = 0.0;
         double var15 = 0.0;
         double var17 = 0.0;
         ClientNuclear.Active var19 = null;
         ClientNuclear.Active var20 = null;

         for (ClientNuclear.Active var22 : var2) {
            double var23 = var22.ticks(0.0F);
            Detonation var25 = var22.d;
            double var26 = var1.x - var25.burst().x;
            double var28 = var1.z - var25.burst().z;
            double var30 = var1.y - var25.groundY();
            double var32 = var22.ground.at(var1.x, var1.z);
            double var34 = 0.0;
            double var36 = 0.0;
            if (var22.wall.slot(var22.seconds(0.0F), WALL_TICK) && WALL_TICK[3] > 0.0F) {
               var36 = var22.ground.hasWater() ? var22.ground.water(var1.x, var1.z) : 0.0;
               var34 = BlastWall.sigma(WALL_TICK, var26, var28, var30 - var32, var36);
               var15 += BlastWall.tau(WALL_TICK, var26, var28, var30 - var32, Double.POSITIVE_INFINITY, var36);
               var17 += BlastWall.tau(WALL_TICK, var26, var28, 0.0, var30 - var32, var36);
               if (var34 > var11) {
                  var11 = var34;
                  var13 = var36;
                  var20 = var22;
               }
            }

            boolean var38 = var22.pall.visible(var23);
            if (var38 || !(var34 <= 0.0)) {
               PallField.Water var39 = water(var22);
               double var40 = var34 + (var38 ? var22.pall.sigma(var26, var28, var30, var32, var23, var39) : 0.0);
               if (var38) {
                  var15 += var22.pall.tau(var26, var28, var30, Double.POSITIVE_INFINITY, var32, var23, var39);
                  var17 += var22.pall.tau(var26, var28, var32, var30, var32, var23, var39);
               }

               if (var40 > var7) {
                  var7 = var40;
                  var19 = var22;
               }

               var3 += var40;
               var5 += var34 * var36 + (var38 ? var22.pall.mist(var26, var28, var30, var32, var23, var39) : 0.0);
               var9 = Math.max(var9, var22.pall.ashRate(var26, var28, var23, var39));
            }
         }

         double var45 = var0.dimensionType().hasSkyLight() ? var0.getBrightness(LightLayer.SKY, BlockPos.containing(var1)) / 15.0 : 1.0;
         var3 *= var45;
         var5 *= var45;
         var11 *= var45;
         sigma = (float)var3;
         mist = (float)var5;
         tauUp = (float)var15;
         tauDown = (float)var17;
         if (var20 != null && !drawsHead(var20, var1)) {
            NukeDust.veil(var20, var1, var11, var13 > 0.5);
         }

         if (muffles()) {
            float var46 = (float)(1.0 - Math.exp(-25.0 * var3));
            muffle = muffle + (var46 - muffle) * 0.1F;
         } else {
            unmuffle();
         }

         earX = var1.x;
         earY = var1.y;
         earZ = var1.z;
         NukeAsh.tick(var0, var1, var9, var3 - var5, var19);
      }
   }

   static PallField.Water water(ClientNuclear.Active var0) {
      double var1 = var0.d.burst().x;
      double var3 = var0.d.burst().z;
      return (var5, var7) -> var0.ground.water(var1 + var5, var3 + var7);
   }

   static void reset() {
      unmuffle();
      tauDown = 0.0F;
      tauUp = 0.0F;
      mist = 0.0F;
      sigma = 0.0F;
      PallPass.reset();
      NukeAsh.reset();
   }

   private static void unmuffle() {
      if (muffle > 0.01F) {
         SoundFilters.restoreLoops();
      }

      muffle = 0.0F;
   }

   public static float muffle(SoundInstance var0) {
      float var1 = muffle;
      if (!(var1 <= 0.01F)
         && var0.getSource() != SoundSource.MUSIC
         && var0.getSource() != SoundSource.RECORDS
         && (var0.getSource() != SoundSource.MASTER || !var0.isRelative())) {
         double var2 = var0.isRelative()
            ? Math.sqrt(var0.getX() * var0.getX() + var0.getY() * var0.getY() + var0.getZ() * var0.getZ())
            : Math.sqrt(Mth.square(var0.getX() - earX) + Mth.square(var0.getY() - earY) + Mth.square(var0.getZ() - earZ));
         return var1 * (float)(1.0 - Math.exp(-sigma * Math.max(8.0, var2)));
      } else {
         return 0.0F;
      }
   }

   @Nullable
   public static PallPass.Frame frame(ClientLevel var0, Vec3 var1, float var2, FrustumIntersection var3) {
      if (!PallPass.available()) {
         return null;
      } else {
         List<ClientNuclear.Active> var4 = ClientNuclear.detonations();
         if (var4.isEmpty()) {
            return null;
         } else {
            PallPass.Quality var5 = quality();
            PallPass.Frame var6 = FRAME;
            double var7 = Sight.range(var0.getRainLevel(var2), var0.getThunderLevel(var2));
            double var9 = 3.912 / var7;
            MushroomField.air(((ClientNuclear.Active)var4.get(0)).d, var1, var7, var6.air);
            light(var0, var1, var2, var6);
            var6.mushroomCount = MushroomField.frame(var4, var1, var2, var3, var6.sun, var0.getMinBuildHeight(), var0.getMaxBuildHeight(), var6.mushrooms);
            openSky(var0, var6.openSky, var6.faceShade);
            double var11 = 0.2126 * PallLight.linear(var6.openSky.x) + 0.7152 * PallLight.linear(var6.openSky.y) + 0.0722 * PallLight.linear(var6.openSky.z);
            var6.ballsLit = MushroomField.balls(var4, var1, var2, var9, var6.exposure, var11, var6.balls, var6.ballLight);
            ArrayList<ClientNuclear.Active> var13 = new ArrayList<>();
            if (var5 != PallPass.Quality.OFF) {
               for (ClientNuclear.Active var15 : var4) {
                  if (visible(var15, var2)) {
                     var13.add(var15);
                  }
               }
            }

            if (var13.isEmpty() && var6.mushroomCount == 0 && !var6.ballsLit) {
               return null;
            } else {
               var13.sort(Comparator.comparingDouble(var2x -> outside(var2x, var1, var2)));
               var6.quality = var5 == PallPass.Quality.OFF ? PallPass.Quality.LOW : var5;
               var6.slot0.zero();
               var6.slot1.zero();
               var6.glow0.zero();
               var6.glow1.zero();
               var6.hot0.zero();
               var6.hot1.zero();
               var6.ground0.clear();
               var6.ground1.clear();
               var6.water0.zero();
               var6.water1.zero();
               var6.wall0.zero();
               var6.wall1.zero();
               var6.wilson0.zero();
               var6.wilson1.zero();
               var6.floorFrom = Math.max(16, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 - 24);
               var6.min.set(Float.MAX_VALUE);
               var6.max.set(-Float.MAX_VALUE);
               int var17 = 0;
               float var18 = (float)(var0.getMinBuildHeight() - var1.y);

               for (int var16 = 0; var16 < var13.size() && var17 < 2; var16++) {
                  if (slot((ClientNuclear.Active)var13.get(var16), var17, var1, var2, var3, var18, var6)) {
                     SLOTTED[var17++] = (ClientNuclear.Active)var13.get(var16);
                  }
               }

               if (var17 == 0 && var6.mushroomCount == 0 && !var6.ballsLit) {
                  return null;
               } else {
                  if (var17 == 0) {
                     var6.min.zero();
                     var6.max.zero();
                  }

                  MushroomField.fire(var2, var6);
                  float var19 = var0.effects().getCloudHeight();
                  FireStorms.frame(SLOTTED, var17, var1, var2, var3, Float.isNaN(var19) ? 1000000.0F : (float)(var19 - var1.y), var6);
                  if (var5 == PallPass.Quality.OFF) {
                     var6.eyeDust.zero();
                  } else {
                     var6.eyeDust.set(sigma, tauUp, tauDown);
                  }

                  return var6;
               }
            }
         }
      }
   }

   public static PallPass.Frame lightFrame(ClientLevel var0, Vec3 var1, float var2) {
      PallPass.Frame var3 = FRAME;
      double var4 = Sight.range(var0.getRainLevel(var2), var0.getThunderLevel(var2));
      Sight.Air var6 = Sight.Air.at(var1.y - 63.0, var4);
      var3.air.set((float)var6.haze(), (float)var6.clean(), (float)var6.weather(), 8.3333335E-4F);
      light(var0, var1, var2, var3);
      openSky(var0, var3.openSky, var3.faceShade);
      Arrays.fill(var3.mushrooms, 0.0F);
      var3.mushroomCount = 0;
      var3.balls.zero();
      var3.ballLight.zero();
      var3.ballsLit = false;
      PallPass.Quality var7 = quality();
      var3.quality = var7 == PallPass.Quality.OFF ? PallPass.Quality.LOW : var7;
      var3.slot0.zero();
      var3.slot1.zero();
      var3.glow0.zero();
      var3.glow1.zero();
      var3.hot0.zero();
      var3.hot1.zero();
      var3.ground0.clear();
      var3.ground1.clear();
      var3.water0.zero();
      var3.water1.zero();
      var3.wall0.zero();
      var3.wall1.zero();
      var3.wilson0.zero();
      var3.wilson1.zero();
      var3.fire0.clear();
      var3.fire1.clear();
      var3.fireMin.set(1.0F);
      var3.fireMax.set(-1.0F);
      var3.whirlPos.zero();
      var3.whirlShape.zero();
      var3.whirlLean.zero();
      var3.floorFrom = Math.max(16, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 - 24);
      var3.min.zero();
      var3.max.zero();
      var3.eyeDust.zero();
      return var3;
   }

   private static void openSky(ClientLevel var0, Vector3f var1, Vector4f var2) {
      int var3 = Minecraft.getInstance().gameRenderer.lightTexture().lightPixels.getPixelRGBA(0, 15);
      var1.set((var3 & 0xFF) / 255.0F, (var3 >> 8 & 0xFF) / 255.0F, (var3 >> 16 & 0xFF) / 255.0F);
      var2.set(var0.getShade(Direction.UP, true), var0.getShade(Direction.DOWN, true), var0.getShade(Direction.NORTH, true), var0.getShade(Direction.EAST, true));
   }

   private static boolean visible(ClientNuclear.Active var0, float var1) {
      double var2 = var0.seconds(var1);
      return var0.pall.visible(var0.ticks(var1)) || var0.wall.reach(var2) > 0.0 || var0.wall.wilsonReach(var2) > 0.0;
   }

   private static double outside(ClientNuclear.Active var0, Vec3 var1, float var2) {
      double var3 = Math.max(var0.pall.extent(var0.ticks(var2)), var0.wall.reach(var0.seconds(var2)));
      return Math.max(0.0, Math.hypot(var1.x - var0.d.burst().x, var1.z - var0.d.burst().z) - var3);
   }

   private static boolean slot(ClientNuclear.Active var0, int var1, Vec3 var2, float var3, FrustumIntersection var4, float var5, PallPass.Frame var6) {
      Detonation var7 = var0.d;
      PallField var8 = var0.pall;
      double var9 = var0.ticks(var3);
      boolean var11 = var0.ground.hasWater();
      var8.row(var9, var0.ground.hasLand(), var11, ROW);
      double var12 = 1.0;
      boolean var14 = false;

      for (int var15 = 0; var15 < 384; var15++) {
         var14 |= ROW[4 * var15] > 0.0F;
         var12 = Math.max(var12, (double)ROW[4 * var15 + 1]);
      }

      if (var8.surge(var9, SURGE)) {
         var14 = true;
         var12 = Math.max(var12, SURGE[1]);
      }

      double var28 = var0.seconds(var3);
      boolean var17 = var0.wall.slot(var28, WALL);
      var14 |= var17;
      if (!var14) {
         return false;
      } else {
         var8.drift(var9, DRIFT);
         double var18 = var8.plume(var9);
         float var20 = (float)(var7.burst().x - var2.x);
         float var21 = (float)(var7.burst().z - var2.z);
         float var22 = (float)(var7.groundY() - var2.y);
         float var23 = (float)Math.max(var8.extent(var9), Math.max(var0.wall.reach(var28) + 1.0, var0.wall.wilsonReach(var28)));
         LO.set(var20 - var23, (float)(var22 - var12), var21 - var23);
         HI.set(var20 + var23, (float)(var22 + Math.max(var0.ground.high(), 0.0F) + var12 * 1.3 * 1.05), var21 + var23);
         if (WALL[3] > 0.0F) {
            LO.y = Math.min(LO.y, var22 + Math.min(var0.ground.low(), 0.0F) - 0.5F * WALL[2]);
            HI.y = Math.max(HI.y, var22 + Math.max(var0.ground.high(), 0.0F) + WALL[2]);
         }

         if (WALL[18] > 0.0F) {
            HI.y = Math.max(HI.y, (float)(var22 + WALL[19] + var0.wall.wilsonReach(var28)));
         }

         CULL.set(LO.x, Math.min(LO.y, var5), LO.z);
         if (var4.intersectAab(CULL, HI, 31) >= 0) {
            return false;
         } else {
            System.arraycopy(ROW, 0, var6.table, var1 * ROW.length, ROW.length);
            double var24 = Math.cbrt(var7.yieldKt() / 15.0);
            Matrix4f var26 = var1 == 0 ? var6.slot0 : var6.slot1;
            var26.m00(var20).m01(var21).m02(var22).m03((float)var8.reach());
            var26.m10((float)DRIFT[0]).m11((float)DRIFT[1]).m12((float)var18).m13(1.0F);
            var26.m20((float)Math.cos(var7.windDir())).m21((float)Math.sin(var7.windDir()));
            var26.m30((float)(0.0978 / var7.scale())).m31((float)Math.max(48.0, var7.blocks(256.0 * var24))).m32((float)(var9 / 20.0));
            tableRows(var26, var1);
            (var1 == 0 ? var6.water0 : var6.water1).set((float)SURGE[0], (float)SURGE[1], (float)SURGE[2], var11 ? 1.0F : 0.0F);
            var0.puffs.pallLight(MushroomField.shape(var0, var3), GLOW);
            (var1 == 0 ? var6.glow0 : var6.glow1).set(GLOW[0], GLOW[1], GLOW[2], GLOW[3]);
            (var1 == 0 ? var6.hot0 : var6.hot1).set(GLOW[4], GLOW[5], GLOW[6], GLOW[7]);
            var0.ground.frame(var1 == 0 ? var6.ground0 : var6.ground1);
            (var1 == 0 ? var6.wall0 : var6.wall1).set(WALL);
            (var1 == 0 ? var6.wilson0 : var6.wilson1).set(WALL[16], WALL[17], WALL[18], WALL[19]);
            var6.min.min(LO);
            var6.max.max(HI);
            return true;
         }
      }
   }

   private static void light(ClientLevel var0, Vec3 var1, float var2, PallPass.Frame var3) {
      sky(var0, var1, var2, SKY);
      var3.sun.set(SKY.sx, SKY.sy, 0.0F, SKY.day);
      var3.skyLight.set(SKY.sky[0], SKY.sky[1], SKY.sky[2]);
      var3.sunLight.set(SKY.sun[0], SKY.sun[1], SKY.sun[2]);
      var3.base = SKY.base;
      var3.exposure = SKY.exposure;
      var3.glowOnSmoke = SKY.glowOnSmoke;
      float var4 = 0.6F * (1.0F - 0.75F * SKY.day);
      var3.fireLight.set(var4, var4 * 0.45F, var4 * 0.16F);
      float var5 = Math.max(SKY.sy, 0.12F);
      var3.ambient.set(thinDust(0, var5, var3), thinDust(1, var5, var3), thinDust(2, var5, var3), 1.0F);
   }

   static void sky(ClientLevel var0, Vec3 var1, float var2, NukePall.Sky var3) {
      float var4 = var0.getTimeOfDay(var2) * (float) (Math.PI * 2);
      var3.sx = -Mth.sin(var4);
      var3.sy = Mth.cos(var4);
      boolean var5 = var0.dimensionType().hasSkyLight() && !var0.dimensionType().hasCeiling();
      float var6 = var5 ? smooth(-0.06F, 0.18F, var3.sy) * (1.0F - 0.55F * var0.getRainLevel(var2)) * (1.0F - 0.35F * var0.getThunderLevel(var2)) : 0.0F;
      var3.day = var6;
      Vec3 var7 = var0.getSkyColor(var1, var2);
      float var8 = 1.0F - var6;
      float var9 = FarView.ambient(var0, var2);
      float var10 = (float)PallLight.linear(nightSky(var9, var8));
      var3.sky[0] = skyLight(var7.x, var10);
      var3.sky[1] = skyLight(var7.y, var10);
      var3.sky[2] = skyLight(var7.z, var10);
      float var11 = Mth.clamp(var3.sy / 0.35F, 0.0F, 1.0F);
      var3.sun[0] = sunLight(1.0, var3.sky[0], var6);
      var3.sun[1] = sunLight((0.62 + 0.36 * var11) / 0.98, var3.sky[1], var6);
      var3.sun[2] = sunLight((0.38 + 0.52 * var11) / 0.9, var3.sky[2], var6);
      var3.base = var9;
      var3.exposure = (float)Sight.adapted(1.0, var9);
      var3.glowOnSmoke = (float)CloudPuffs.glowOnSmoke(var9);
   }

   static boolean drawsHead(ClientNuclear.Active var0, Vec3 var1) {
      if (quality() != PallPass.Quality.OFF && PallPass.available()) {
         double var2 = outside(var0, var1, 0.0F);
         int var4 = 0;
         boolean var5 = true;

         for (ClientNuclear.Active var7 : ClientNuclear.detonations()) {
            if (var7 == var0) {
               var5 = false;
            } else if (visible(var7, 0.0F)) {
               double var8 = outside(var7, var1, 0.0F);
               if (var8 < var2 || var8 == var2 && var5) {
                  var4++;
               }
            }
         }

         return var4 < 2;
      } else {
         return false;
      }
   }

   static boolean dustColor(ClientNuclear.Active var0, NukePall.Sky var1, double var2, double var4, double var6, float[] var8) {
      double var9 = var0.seconds(0.0F);
      if (var0.wall.slot(var9, DUST_WALL) && !(DUST_WALL[3] <= 0.0F)) {
         var0.puffs.pallLightNow(var0, DUST_GLOW);
         Detonation var11 = var0.d;
         double var12 = var4 - var11.groundY();
         dustLight(
            DUST_WALL,
            DUST_GLOW,
            var1,
            var11.windDir(),
            var2 - var11.burst().x,
            var12,
            var6 - var11.burst().z,
            var12 - var0.ground.at(var2, var6),
            var8
         );
         return true;
      } else {
         return false;
      }
   }

   static void dustLight(float[] var0, float[] var1, NukePall.Sky var2, double var3, double var5, double var7, double var9, double var11, float[] var13) {
      double var14 = Math.hypot(var5, var9);
      double var16 = var0[2];
      double var18 = 1.5 * var0[1] + var16;
      double var20 = var0[0] - var14;
      double var22 = Math.max(var16 - var11, 0.0);
      double var24 = var14 > 0.001 ? var5 / var14 : 1.0;
      double var26 = var14 > 0.001 ? var9 / var14 : 0.0;
      double var28 = chord(var0, var5, var9, var11, 0.0, 1.0, 0.0, Math.max(var16 * BlastWall.top(var20 / Math.max((double)var0[1], 0.001)) - var11, 0.0), 4);
      double var30 = chord(
         var0, var5, var9, var11, var24, 0.0, var26, Math.max(var20 - var0[1] * Math.pow(Mth.clamp(var11 / Math.max(var16, 0.001), 0.0, 1.0), 1.2), 0.0), 4
      );
      double var32 = chord(var0, var5, var9, var11, 0.0, -1.0, 0.0, Math.max(var11, 0.0), 2);
      double var34 = Math.min(var28, var30);
      double var36 = var34 + var32;
      double var38 = chordNear(var0, var5, var9, var11, var2.sx, var2.sy, 0.0, toLight(var2.sy, var22, var18), 4);
      double var40 = Math.cos(var3) * var1[2] - var5;
      double var42 = var1[7] - var7;
      double var44 = Math.sin(var3) * var1[2] - var9;
      double var46 = Math.max(Math.sqrt(var40 * var40 + var42 * var42 + var44 * var44), 0.001);
      double var48 = chordNear(var0, var5, var9, var11, var40 / var46, var42 / var46, var44 / var46, toLight(var42 / var46, var22, var18), 4);
      double var50 = Math.max((double)var2.sy, 0.12);
      double var52 = Mth.clamp(var42 / var46, 0.12, 1.0);
      double var54 = Math.min(var48, var28 + Math.max(var48 - var28 / var52, 0.0));
      double var56 = var54 + var32;
      double var58 = Math.hypot(var5, var9);
      double var60 = Math.max((double)var1[3], 0.001);
      double var62 = CloudPuffs.ball(var2.exposure, var1[0], var46);
      double var64 = CloudPuffs.burn(var58, 0.0, var1[1], var1[3]) * (1.0 - 0.75 * var2.day);
      double var66 = 0.77 * (1.0 - CloudPuffs.smooth(0.92 * var60, 1.04 * var60, var58));
      double[] var68 = new double[3];

      for (int var69 = 0; var69 < 3; var69++) {
         double var70 = Mth.lerp(var66, DUST_W[var69], SMOKE_W[var69]);
         double var72 = FIRE[var69];
         double var74 = var1[4 + var69] * var62;
         double var76 = PallLight.diffuse(var70, DUST_G, var34, var36, 0.2, var50, var2.sun[var69], 1.0, 0.0, var2.sky[var69], 0.0, 0.0)
            + PallLight.diffuse(var70, DUST_G, var54, var56, 0.2, var50, 0.0, var52, var74, 0.0, 0.0, 0.0);
         double var78 = 0.25 * (var2.sun[var69] * Math.exp(-var38) + var74 * Math.exp(-var48));
         double var80 = 0.0;
         if (var64 > 0.0) {
            double var82 = PallLight.flame(var2.base, var72 * var64 * var2.glowOnSmoke / DUST[var69], var72);
            var80 = Math.min(Math.max(PallLight.diffuse(var70, DUST_G, var34, var36, 0.2, 1.0, 0.0, 1.0, 0.0, 0.0, var82, 0.0), 0.0), PallLight.linear(var72));
         }

         var68[var69] = var70 * (Math.max(var76, 0.0) + var78 + var80);
      }

      PallLight.screen(var68, var13);
   }

   static void tableRows(Matrix4f var0, int var1) {
      var0.m22(tableRow(var1, 0)).m23(tableRow(var1, 2)).m33(tableRow(var1, 1));
   }

   static float tableRow(int var0, int var1) {
      return (3 * var0 + var1 + 0.5F) / 6.0F;
   }

   private static double toLight(double var0, double var2, double var4) {
      return var0 > 0.05 ? Math.min(var4, var2 / var0) : var4;
   }

   private static double chord(float[] var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, int var15) {
      double var16 = 0.0;
      double var18 = var13 / var15;

      for (int var20 = 0; var20 < var15; var20++) {
         double var21 = (var20 + 0.5) * var18;
         var16 += BlastWall.sigma(var0, var1 + var7 * var21, var3 + var11 * var21, var5 + var9 * var21, 0.0);
      }

      return var16 * var18;
   }

   private static double chordNear(float[] var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, int var15) {
      double var16 = 0.0;
      double var18 = var15 * var15;

      for (int var20 = 0; var20 < var15; var20++) {
         double var21 = var20 * var20 / var18;
         double var23 = (var20 + 1) * (var20 + 1) / var18;
         double var25 = 0.5 * (var21 + var23) * var13;
         var16 += BlastWall.sigma(var0, var1 + var7 * var25, var3 + var11 * var25, var5 + var9 * var25, 0.0) * (var23 - var21);
      }

      return var16 * var13;
   }

   private static float thinDust(int var0, float var1, PallPass.Frame var2) {
      return (float)PallLight.display(PallLight.thin(DUST_W[var0], var2.sunLight.get(var0), var2.skyLight.get(var0), var1, 0.2));
   }

   private static double[] albedo(double[] var0) {
      double[] var1 = new double[3];

      for (int var2 = 0; var2 < 3; var2++) {
         var1[var2] = PallLight.albedo(PallLight.linear(var0[var2]), DUST_G);
      }

      return var1;
   }

   static float skyLight(double var0, float var2) {
      return Math.max((float)(0.5 * PallLight.linear(var0)), var2);
   }

   static float sunLight(double var0, float var2, float var3) {
      return var3 * (float)(PallLight.linear(var0) * Math.max(1.0F - var2, 0.0F));
   }

   static float nightSky(float var0, float var1) {
      return var0 * var1;
   }

   private static float smooth(float var0, float var1, float var2) {
      float var3 = Mth.clamp((var2 - var0) / (var1 - var0), 0.0F, 1.0F);
      return var3 * var3 * (3.0F - 2.0F * var3);
   }

   public static void firestorm(boolean var0) {
      FireStorms.enabled = false;
   }

   public static float sigma() {
      return sigma;
   }

   public static String describe() {
      Minecraft var0 = Minecraft.getInstance();
      PallPass.Frame var1 = FRAME;
      List var2 = ClientNuclear.detonations();
      String var3 = "-";
      if (!var2.isEmpty()) {
         ClientNuclear.Active var4 = (ClientNuclear.Active)var2.get(var2.size() - 1);
         Vec3 var5 = var0.gameRenderer.getMainCamera().getPosition();
         double[] var6 = new double[2];
         double[] var7 = new double[2];
         var4.pall.drift(var4.ticks(0.0F), var6);
         var4.pall.source(var5.x - var4.d.burst().x, var5.z - var4.d.burst().z, var4.ticks(0.0F), var7);
         var3 = String.format(
            Locale.ROOT,
            "%.2f water (land %b, water %b), wind to %.0f° drift %.0f blocks, water where the pall at the camera rose %.2f",
            var4.ground.waterShare(),
            var4.ground.hasLand(),
            var4.ground.hasWater(),
            Math.toDegrees(var4.d.windDir()),
            Math.hypot(var6[0], var6[1]),
            var4.ground.water(var4.d.burst().x + var7[0], var4.d.burst().z + var7[1])
         );
      }

      return String.format(
         Locale.ROOT,
         "sigma at camera %.4f /block (visibility %.0f blocks; mist %.4f), depth up %.2f down %.2f, muffle %.2f, ash %d, quality %s, light: sky %.3f, fires %.2f × %.2f, ball r %.0f blocks, black body %.3g %.3g %.3g, under the pall: %s, surge r %.0f top %.0f sigma %.4f, frames: %s; mushrooms %d (exposure %.0f); firestorm: %s",
         sigma,
         sigma > 1.0E-5F ? 3.912 / sigma : Double.POSITIVE_INFINITY,
         mist,
         tauUp,
         tauDown,
         muffle,
         NukeAsh.alive(),
         quality(),
         var1.skyLight.y,
         var1.glowOnSmoke,
         var1.glow0.y,
         var1.glow0.x,
         var1.hot0.x,
         var1.hot0.y,
         var1.hot0.z,
         var3,
         var1.water0.x,
         var1.water0.y,
         var1.water0.z,
         var0.level == null ? "-" : PallPass.describe(),
         var1.mushroomCount,
         var1.exposure,
         FireStorms.describe()
      );
   }

   static final class Sky {
      float sx;
      float sy;
      float day;
      final float[] sun = new float[3];
      final float[] sky = new float[3];
      float base;
      float exposure;
      float glowOnSmoke;
   }
}
