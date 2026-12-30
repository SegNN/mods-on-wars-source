package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.fx.Fragments;
import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.fx.particle.FxBudget;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.radiation.Shielding;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags.Blocks;

public final class NukeDust {
   private static final RandomSource RANDOM = RandomSource.create();
   static final double NEAR = 160.0;
   private static final double STEP = 9.0;
   private static final int MAX_SPOTS = 40;
   private static final double TEARS_PSI = 1.5;
   private static final double DUST_SPEED = 4.0;
   private static final double DEBRIS_FULL = 48.0;
   private static final int CELL = 4;
   private static final double MINERAL = 1500.0;
   private static final double METAL = 7000.0;
   static final int DEBRIS_LATE = 20;
   private static final float DARK_FROM = 0.67F;
   private static final float DARK_TO = 0.74F;
   private static final float SMOKE_GREY = 0.5F;
   private static final float SMOKE_FROM = 0.55F;
   private static final float SMOKE_TO = 0.75F;
   private static final float VEIL_RISE = 0.12F;
   private static final float VEIL_DECAY = 0.96F;
   private static final float VEIL_MAX = 0.85F;
   private static final double VEIL_DEPTH = 6.0;
   private static float veil;
   private static float veilTarget;
   private static float veilWanted;
   private static final float[] VEIL_SPRAY = new float[]{0.68235296F, 0.72156864F, 0.74509805F};
   private static final float[] veilRgb = new float[3];
   private static final float[] GUST_WALL = new float[20];
   private static final Map<ClientNuclear.Active, BlastDust> DUST = new IdentityHashMap<>();
   private static int packets;
   private static int places;
   private static int streaks;
   private static final int[] TORN = new int[Fragments.Kind.values().length];

   private NukeDust() {
   }

   static void veil(ClientNuclear.Active var0, Vec3 var1, double var2, boolean var4) {
      ClientLevel var5 = Minecraft.getInstance().level;
      if (var5 != null && !(var2 <= 0.0)) {
         if (var4) {
            System.arraycopy(VEIL_SPRAY, 0, veilRgb, 0, 3);
         } else {
            NukePall.Sky var6 = new NukePall.Sky();
            NukePall.sky(var5, var1, 0.0F, var6);
            if (!NukePall.dustColor(var0, var6, var1.x, var1.y, var1.z, veilRgb)) {
               return;
            }
         }

         veilWanted = Math.max(veilWanted, (float)Math.min(0.85F, 1.0 - Math.exp(-var2 * 6.0)));
      }
   }

   static void front(ClientNuclear.Active var0, Vec3 var1) {
      Detonation var2 = var0.d;
      BlastWall.Wall var3 = var0.wall.wall(var0.seconds(0.0F));
      if (!(var3.density() < 0.05)) {
         ClientLevel var4 = Minecraft.getInstance().level;
         if (var4 != null) {
            double var5 = var1.x - var2.burst().x;
            double var7 = var1.z - var2.burst().z;
            double var9 = Math.sqrt(var5 * var5 + var7 * var7);
            double var11 = var3.head();
            if (!(Math.abs(var9 - var11) > 160.0)) {
               double var13 = var9 < 1.0 ? Math.PI : Math.acos(Mth.clamp((var9 * var9 + var11 * var11 - 25600.0) / (2.0 * var9 * var11), -1.0, 1.0));
               double var15 = Math.atan2(var7, var5);
               double var17 = var0.ticks(0.0F);
               double var19 = Math.min(4.0, var2.frontRadius(var17 + 1.0) - var2.frontRadius(var17));
               boolean var21 = var4.dimensionType().hasCeiling();
               int var22 = var4.getMinBuildHeight() + 1;
               int var23 = Math.min(40, (int)Math.round(2.0 * var13 * var11 / 9.0 * var3.density() * Fx.density(var1)));
               MutableBlockPos var24 = new MutableBlockPos();
               NukePall.Sky var25 = new NukePall.Sky();
               NukePall.sky(var4, var1, 0.0F, var25);
               float[] var26 = new float[3];
               float[] var27 = new float[3];
               boolean var28 = !NukePall.drawsHead(var0, var1);

               for (int var29 = 0; var29 < var23; var29++) {
                  double var30 = var15 + (RANDOM.nextDouble() * 2.0 - 1.0) * var13;
                  double var32 = Math.cos(var30);
                  double var34 = Math.sin(var30);
                  double var36 = var11 - RANDOM.nextDouble() * Math.min(12.0, var3.height() * 0.3);
                  double var38 = var2.burst().x + var32 * var36;
                  double var40 = var2.burst().z + var34 * var36;
                  if (!((var38 - var1.x) * (var38 - var1.x) + (var40 - var1.z) * (var40 - var1.z) > 25600.0)) {
                     int var42 = Mth.floor(var38);
                     int var43 = Mth.floor(var40);
                     LevelChunk var44 = var4.getChunkSource().getChunk(var42 >> 4, var43 >> 4, false);
                     if (var44 != null && (var21 || !NukeWater.water(var44, var42, var43, var24))) {
                        int var45 = var21 ? var22 : var44.getHeight(Types.MOTION_BLOCKING, var42 & 15, var43 & 15) + 1;
                        boolean var46 = var45 > var22;
                        if (!var46) {
                           var45 = Mth.floor(var2.groundY());
                        }

                        if (var28) {
                           double var47 = Math.pow(RANDOM.nextDouble(), 1.6);
                           double var49 = var3.height() * 0.8 * var47;
                           double var51 = var19 * (0.25 + 0.45 * RANDOM.nextDouble());
                           boolean var53 = RANDOM.nextFloat() < 0.35F;
                           double var54 = var45 + 0.5 + var49;
                           if (!wallColor(var0, var25, var38, var54, var40, var53 ? 0.67F : 1.0F, var26)
                              || !wallColor(var0, var25, var38, var54 + 0.4 * var3.height(), var40, 1.05F * (var53 ? 0.74F : 1.0F), var27)) {
                              continue;
                           }

                           Fx.smoke()
                              .vel(var32 * var51, (0.04 + 0.2 * RANDOM.nextDouble()) * (1.0 - var47), var34 * var51)
                              .size((float)(1.5 + 0.06 * var49), (float)(5.0 + Math.min(10.0, var3.height() * 0.08) + 3.0 * RANDOM.nextDouble()))
                              .growFast()
                              .life(50 + RANDOM.nextInt(50))
                              .color(var26, var27)
                              .prelit()
                              .alpha(0.8F)
                              .drag(0.95F)
                              .smooth()
                              .collide()
                              .wind(0.0F)
                              .fadeIn(3)
                              .fadeFrom(0.45F)
                              .budget(FxBudget.GROUND)
                              .spawn(var4, var38, var54, var40);
                        }

                        Vec3 var56 = new Vec3(var38, var45, var40);
                        double var48 = var2.psi(var56);
                        if (!(var48 < 1.0)) {
                           double var50 = Detonation.throwSpeed(var2.dynamicPressureKpa(var56));
                           if (RANDOM.nextFloat() < 0.6F) {
                              double var52 = var50 * (0.4 + 0.7 * RANDOM.nextDouble());
                              Fx.smoke()
                                 .vel(var32 * var52, var52 * (0.2 + 0.4 * RANDOM.nextDouble()), var34 * var52)
                                 .size(0.12F, 0.2F)
                                 .life(30 + RANDOM.nextInt(30))
                                 .color(2761760, 3813932)
                                 .alpha(0.95F)
                                 .drag(0.97F)
                                 .gravity(0.05F)
                                 .collide()
                                 .wind(0.0F)
                                 .fadeIn(0)
                                 .fadeFrom(0.8F)
                                 .spin(0.3F)
                                 .budget(FxBudget.DEBRIS)
                                 .spawn(var4, var38, var45 + 0.5 + RANDOM.nextDouble() * 2.0, var40);
                           }

                           if (var46 && var48 >= 1.5 && RANDOM.nextFloat() < 0.5F) {
                              var24.set(var42, var45 - 1, var43);
                              BlockState var57 = var44.getBlockState(var24);
                              if (litter(var57)) {
                                 Fragments.torn(
                                    var4,
                                    var57,
                                    var24,
                                    Fragments.Kind.LEAF,
                                    var38,
                                    var45 + 0.3,
                                    var40,
                                    0.0,
                                    0.0,
                                    0.0,
                                    0.0F,
                                    BlastGust.at(var0, var56),
                                    0,
                                    false
                                 );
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

   static void debris(ClientNuclear.Active var0, S2C.NukeDebris var1) {
      ClientLevel var2 = Minecraft.getInstance().level;
      if (var2 != null) {
         Detonation var3 = var0.d;
         double var4 = var0.ticks(0.0F);
         double var6 = var1.weight();
         Vec3 var8 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         HashMap<Long, double[]> var9 = new HashMap<>();
         packets++;

         for (S2C.NukeDebris.Piece var11 : var1.pieces()) {
            Vec3 var12 = Vec3.atCenterOf(var11.pos());
            double var13 = var3.arrivalTicks(var12.distanceTo(var3.burst())) - var4;
            if (!(var13 < -20.0)) {
               int var15 = Mth.clamp((int)Math.ceil(var13), 0, 40);
               BlastGust var16 = BlastGust.at(var0, var12);
               Fragments.Kind var17 = Fragments.Kind.of(var2, var11.pos(), var11.state());
               double var18 = var12.distanceTo(var8);
               double var20 = var17.perBlock * Fx.density(var12) * Math.min(1.0, 2304.0 / (var18 * var18));
               int var22 = (int)var20 + (RANDOM.nextDouble() < var20 - (int)var20 ? 1 : 0);
               places++;

               for (int var23 = 0; var23 < var22; var23++) {
                  if (Fragments.torn(
                     var2,
                     var11.state(),
                     var11.pos(),
                     var17,
                     var12.x + (RANDOM.nextDouble() - 0.5) * 0.6,
                     var12.y + (RANDOM.nextDouble() - 0.5) * 0.6,
                     var12.z + (RANDOM.nextDouble() - 0.5) * 0.6,
                     0.0,
                     0.0,
                     0.0,
                     0.25F + 0.35F * RANDOM.nextFloat(),
                     var16,
                     var15,
                     !ground(var11.state())
                  )) {
                     TORN[var17.ordinal()]++;
                  }
               }

               if (!(var18 > 160.0) && var17 == Fragments.Kind.CHUNK) {
                  double var34 = Shielding.material(var2, var11.pos(), var11.state());
                  if (!(var34 < 1500.0) && !(var34 >= 7000.0) && !ground(var11.state())) {
                     double var25 = var6 * BlastDust.FINES * Shielding.density(var2, var11.pos(), var11.state());
                     long var27 = var18 <= 48.0
                        ? BlockPos.asLong(
                           Math.floorDiv(var11.pos().getX(), 4), Math.floorDiv(var11.pos().getY(), 4), Math.floorDiv(var11.pos().getZ(), 4)
                        )
                        : Long.MIN_VALUE;
                     double[] var29 = var9.computeIfAbsent(var27, var0x -> new double[5]);
                     var29[0] += var25;
                     var29[1] += var25 * var12.x;
                     var29[2] += var25 * var12.y;
                     var29[3] += var25 * var12.z;
                     var29[4] += var25 * var12.lengthSqr();
                  }
               }
            }
         }

         if (!var9.isEmpty()) {
            BlastDust var30 = DUST.get(var0);
            if (var30 == null || var30.ended()) {
               DUST.put(var0, var30 = new BlastDust(var0));
               SmokeGrid.add(var30);
            }

            for (double[] var32 : var9.values()) {
               if (!(var32[0] <= 0.0)) {
                  Vec3 var33 = new Vec3(var32[1] / var32[0], var32[2] / var32[0], var32[3] / var32[0]);
                  var30.add(var33, var32[0], Math.sqrt(Math.max(0.0, var32[4] / var32[0] - var33.lengthSqr()) / 3.0), var8);
                  streaks++;
               }
            }
         }
      }
   }

   private static boolean ground(BlockState var0) {
      return var0.is(BlockTags.DIRT)
         || var0.is(BlockTags.SAND)
         || var0.is(BlockTags.BASE_STONE_OVERWORLD)
         || var0.is(BlockTags.BASE_STONE_NETHER)
         || var0.is(BlockTags.TERRACOTTA)
         || var0.is(BlockTags.SNOW)
         || var0.is(Blocks.SANDSTONE)
         || var0.is(Blocks.ORES)
         || var0.is(Blocks.GRAVEL)
         || var0.is(net.minecraft.world.level.block.Blocks.CLAY)
         || var0.is(net.minecraft.world.level.block.Blocks.CALCITE)
         || var0.is(net.minecraft.world.level.block.Blocks.DRIPSTONE_BLOCK)
         || var0.is(net.minecraft.world.level.block.Blocks.HAY_BLOCK);
   }

   private static boolean litter(BlockState var0) {
      return var0.is(BlockTags.LEAVES) || var0.is(BlockTags.DIRT);
   }

   private static boolean wallColor(ClientNuclear.Active var0, NukePall.Sky var1, double var2, double var4, double var6, float var8, float[] var9) {
      if (!NukePall.dustColor(var0, var1, var2, var4, var6, var9)) {
         return false;
      } else {
         for (int var10 = 0; var10 < 3; var10++) {
            var9[var10] = Math.min(1.0F, var9[var10] * var8);
         }

         return true;
      }
   }

   static void gust(ClientNuclear.Active var0, Vec3 var1, double var2, int var4) {
      ClientLevel var5 = Minecraft.getInstance().level;
      if (var5 != null) {
         Detonation var6 = var0.d;
         boolean var7 = var5.dimensionType().hasCeiling();
         boolean var8 = !var7 && NukeWater.waterAround(var5, var1.x, var1.z);
         boolean var9 = !NukePall.drawsHead(var0, var1);
         if (var9 || !var7 && !var8) {
            float[] var10 = new float[3];
            float[] var11 = new float[3];
            float[] var12 = new float[3];
            float[] var13 = new float[3];
            if (var9) {
               if (!var0.wall.slot(var0.seconds(0.0F), GUST_WALL)) {
                  return;
               }

               NukePall.Sky var14 = new NukePall.Sky();
               NukePall.sky(var5, var1, 0.0F, var14);
               double var15 = 0.5 * GUST_WALL[2];
               if (!wallColor(var0, var14, var1.x, var1.y, var1.z, 1.05F, var10)
                  || !wallColor(var0, var14, var1.x, var1.y + var15, var1.z, 1.0F, var11)) {
                  return;
               }

               grey(var10, 0.55F, var12);
               grey(var11, 0.75F, var13);
            }

            BlastGust var35 = BlastGust.at(var0, var1);
            double[] var36 = new double[3];
            var35.at(var1.x, var1.y, var1.z, var36);
            Vec3 var16 = new Vec3(var1.x - var6.burst().x, 0.0, var1.z - var6.burst().z);
            var16 = var16.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : var16.normalize();
            double var17 = Mth.clamp(0.4 + var2 * 0.25, 0.4, 2.5) * (1.0 - var4 / 80.0);
            int var19 = (int)(Mth.clamp(var2 * 12.0, 12.0, 90.0) * (1.0 - var4 / 60.0));
            MutableBlockPos var20 = new MutableBlockPos();

            for (int var21 = 0; var21 < var19; var21++) {
               double var22 = -14.0 + RANDOM.nextDouble() * 20.0;
               double var24 = (RANDOM.nextDouble() - 0.5) * 30.0;
               double var26 = -2.0 + RANDOM.nextDouble() * 8.0;
               Vec3 var28 = var1.add(var16.scale(var22)).add(-var16.z * var24, var26, var16.x * var24);
               double var29 = var17 * (0.7 + RANDOM.nextDouble() * 0.6);
               if (var21 % 5 == 0 && !var7 && !var8) {
                  int var38 = Mth.floor(var28.x);
                  int var39 = Mth.floor(var28.z);
                  LevelChunk var33 = var5.getChunkSource().getChunk(var38 >> 4, var39 >> 4, false);
                  if (var33 != null) {
                     var20.set(var38, var33.getHeight(Types.MOTION_BLOCKING, var38 & 15, var39 & 15), var39);
                     BlockState var34 = var33.getBlockState(var20);
                     if (litter(var34)) {
                        Fragments.torn(
                           var5,
                           var34,
                           var20,
                           Fragments.Kind.LEAF,
                           var28.x,
                           Math.max(var28.y, var20.getY() + 1.2),
                           var28.z,
                           var36[0],
                           0.0,
                           var36[2],
                           0.0F,
                           var35,
                           0,
                           false
                        );
                     }
                  }
               } else if (var9 && RANDOM.nextDouble() < inHead(var0, GUST_WALL, var28)) {
                  boolean var31 = var21 % 5 == 1;
                  Fx.Spec var32 = Fx.smoke()
                     .vel(var16.x * var29, 0.01 + RANDOM.nextDouble() * 0.04, var16.z * var29)
                     .size(1.2F, 5.0F + RANDOM.nextFloat() * 3.0F)
                     .growFast();
                  if (var8) {
                     var32.life(40 + RANDOM.nextInt(40)).color(12897747, 15659764).alpha(0.55F).budget(FxBudget.SPRAY);
                  } else {
                     var32.life(70 + RANDOM.nextInt(90)).color(var31 ? var12 : var10, var31 ? var13 : var11).prelit().alpha(0.7F).budget(FxBudget.GROUND);
                  }

                  var32.drag(0.97F).smooth().collide().wind(0.0F).fadeIn(2).fadeFrom(0.35F).spawn(var5, var28);
               }
            }
         }
      }
   }

   private static double inHead(ClientNuclear.Active var0, float[] var1, Vec3 var2) {
      double var3 = var0.ground.hasWater() ? var0.ground.water(var2.x, var2.z) : 0.0;
      double var5 = var1[3] + (var1[7] - var1[3]) * var3;
      if (var5 <= 0.0) {
         return 0.0;
      } else {
         Detonation var7 = var0.d;
         return BlastWall.sigma(
               var1,
               var2.x - var7.burst().x,
               var2.z - var7.burst().z,
               var2.y - var7.groundY() - var0.ground.at(var2.x, var2.z),
               var3
            )
            / var5;
      }
   }

   private static void grey(float[] var0, float var1, float[] var2) {
      float var3 = 0.2126F * var0[0] + 0.7152F * var0[1] + 0.0722F * var0[2];

      for (int var4 = 0; var4 < 3; var4++) {
         var2[var4] = Mth.lerp(0.5F, var0[var4], var3) * var1;
      }
   }

   static void tick() {
      DUST.values().removeIf(BlastDust::ended);
      veilTarget = Math.max(veilTarget * 0.96F, veilWanted);
      veilWanted = 0.0F;
      veil = veil < veilTarget ? Math.min(veilTarget, veil + 0.12F) : veilTarget;
      if (veil < 0.01F) {
         veilTarget = 0.0F;
         veil = 0.0F;
      }
   }

   public static String describe() {
      StringBuilder var0 = new StringBuilder();

      for (BlastDust var2 : DUST.values()) {
         var0.append(' ').append(var2.describe());
      }

      return String.format(
         Locale.ROOT,
         "debris packets %d, places %d, torn chunk %d board %d pane %d leaf %d (alive %d), dust streaks %d;%s",
         packets,
         places,
         TORN[0],
         TORN[1],
         TORN[2],
         TORN[3],
         Fragments.alive(),
         streaks,
         var0
      );
   }

   static void reset() {
      veilWanted = 0.0F;
      veilTarget = 0.0F;
      veil = 0.0F;

      for (BlastDust var1 : DUST.values()) {
         var1.end();
      }

      DUST.clear();
      streaks = 0;
      places = 0;
      packets = 0;
      Arrays.fill(TORN, 0);
   }

   static void render(GuiGraphics var0) {
      if (!(veil <= 0.0F)) {
         int var1 = (int)(veil * 255.0F);
         int var2 = 0;

         for (int var3 = 0; var3 < 3; var3++) {
            var2 = var2 << 8 | Mth.clamp(Math.round(veilRgb[var3] * 255.0F), 0, 255);
         }

         var0.fill(0, 0, var0.guiWidth(), var0.guiHeight(), var1 << 24 | var2);
      }
   }
}
