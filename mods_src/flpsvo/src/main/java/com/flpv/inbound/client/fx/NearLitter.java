package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.far.FarBlasts;
import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.fx.particle.FxBudget;
import com.flpv.inbound.nuclear.model.DustModel;
import com.flpv.inbound.nuclear.model.LocalLitter;
import com.flpv.inbound.nuclear.model.ShockAtBody;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class NearLitter {
   static final double REACH = 16.0;
   static final double STEP = 1.0;
   static final double PER_M2 = 1.2;
   static final int MAX = 400;
   static final float CLUMP_MIN = 0.25F;
   static final float CLUMP_MAX = 0.5F;
   static final float GRAIN_MIN = 0.06F;
   static final float GRAIN_MAX = 0.12F;
   static final double MIN_KICK_MPS = 0.2;
   static final double LIFT_MIN = 0.35;
   static final double LIFT_MAX = 0.7;
   static final double GRAIN_DENSITY = 1600.0;
   static final double CRUMB_M = 0.002;
   static final float PUFF_MIN = 0.6F;
   static final float PUFF_MAX = 1.2F;
   static final float PUFF_ALPHA = 0.5F;
   static final double DUST_SETTLE_MPS = 0.027;
   static final float PUFF_GROWTH = 2.0F;
   static final int PUFF_LIFE = 80;
   static final int PUFF_LIFE_SPREAD = 40;
   private static String last = "-";
   private static final Fragments.Wind AIR = (var0, var2, var4, var6) -> {
      var6[0] = ClientAir.windX(var2);
      var6[2] = ClientAir.windZ(var2);
      var6[1] = Math.hypot(var6[0], var6[2]);
   };
   static final double CAMERA_AT_BODY = 6.0;
   private static final int[][] COLUMNS = columns();
   static final double SLANT_STEP = 0.25;
   static final double ALONG_STEP = 0.05;
   static final float PUFF_SEEN = 0.02F;

   private NearLitter() {
   }

   public static String describe() {
      return last;
   }

   static NearLitter.Cover cover(BlockState var0, BlockState var1) {
      if (!var0.getFluidState().isEmpty()) {
         return null;
      } else {
         boolean var2 = !var1.isAir() && var1.canBeReplaced() && var1.getFluidState().isEmpty();
         if (var2) {
            return new NearLitter.Cover(DustModel.Surface.COVERED, Fragments.Kind.LEAF, var1, true);
         } else if (var0.is(BlockTags.LEAVES)) {
            return new NearLitter.Cover(DustModel.Surface.COVERED, Fragments.Kind.LEAF, var0, true);
         } else if (var0.is(Blocks.GRASS_BLOCK)) {
            return new NearLitter.Cover(DustModel.Surface.COVERED, Fragments.Kind.LEAF, Blocks.GRASS.defaultBlockState(), true);
         } else if (FarBlasts.loose(var0)) {
            return new NearLitter.Cover(DustModel.Surface.FIELD, Fragments.Kind.CHUNK, var0, true);
         } else if (FarBlasts.sod(var0)) {
            return new NearLitter.Cover(DustModel.Surface.COVERED, Fragments.Kind.LEAF, Blocks.GRASS.defaultBlockState(), true);
         } else {
            return var0.isAir() ? null : new NearLitter.Cover(DustModel.Surface.HARD, Fragments.Kind.CHUNK, var0, false);
         }
      }
   }

   static void front(BlastSource var0, Vec3 var1, Vec3 var2, double var3, long var5) {
      Minecraft var7 = Minecraft.getInstance();
      ClientLevel var8 = var7.level;
      Vec3 var9 = var7.gameRenderer.getMainCamera().getPosition();
      if (var8 != null && !var0.underground() && !(var9.distanceTo(var2) > 6.0)) {
         spawn(var8, var0.chargeKg(), var0.surface(), var1, var9, var3, RandomSource.create(var5 ^ 24301L));
      }
   }

   private static int[][] columns() {
      int var0 = (int)Math.ceil(16.0);
      ArrayList<int[]> var1 = new ArrayList<>();

      for (int var2 = -var0; var2 <= var0; var2++) {
         for (int var3 = -var0; var3 <= var0; var3++) {
            if ((var2 * var2 + var3 * var3) * 1.0 * 1.0 <= 256.0) {
               var1.add(new int[]{var2, var3});
            }
         }
      }

      var1.sort(Comparator.comparingInt(var0x -> var0x[0] * var0x[0] + var0x[1] * var0x[1]));
      return var1.toArray(new int[0][]);
   }

   static boolean open(BlockState var0) {
      return var0.isAir() || var0.canBeReplaced() && var0.getFluidState().isEmpty();
   }

   static int[] exposed(IntFunction<BlockState> var0, int var1, int var2) {
      int[] var3 = new int[8];
      int var4 = 0;
      BlockState var5 = (BlockState)var0.apply(var1 + 1);

      for (int var6 = var1; var6 >= var2; var6--) {
         BlockState var7 = (BlockState)var0.apply(var6);
         if (!open(var7) && open(var5)) {
            if (var4 == var3.length) {
               var3 = Arrays.copyOf(var3, 2 * var4);
            }

            var3[var4++] = var6;
         }

         var5 = var7;
      }

      return Arrays.copyOf(var3, var4);
   }

   static double terminal(Fragments.Kind var0) {
      return var0 == Fragments.Kind.LEAF ? Fragments.terminal(var0, 0.0, 0.25) : Fragments.terminal(var0, 1600.0, 0.002);
   }

   static void spawn(ClientLevel var0, double var1, boolean var3, Vec3 var4, Vec3 var5, double var6, RandomSource var8) {
      if (var1 > 0.0 && visible(var1, var3, Math.max(0.5, var5.distanceTo(var4) - 16.0))) {
         int var9 = Fragments.share(400);
         int var10 = 0;
         int var11 = 0;
         HashMap<Integer, ShockAtBody> var12 = new HashMap<>();
         HashMap<Long, LocalLitter.Lift> var13 = new HashMap<>();
         double var14 = var4.y;
         MutableBlockPos var16 = new MutableBlockPos();
         int var17 = Math.max(var0.getMinBuildHeight(), Mth.floor(var5.y - 16.0));
         int var18 = Mth.floor(var5.y + 16.0);

         for (int[] var22 : COLUMNS) {
            if (var10 >= var9) {
               break;
            }

            double var23 = var22[0] * 1.0 + (var8.nextDouble() - 0.5) * 1.0;
            double var25 = var22[1] * 1.0 + (var8.nextDouble() - 0.5) * 1.0;
            double var27 = var5.x + var23;
            double var29 = var5.z + var25;
            int var31 = Mth.floor(var27);
            int var32 = Mth.floor(var29);
            LevelChunk var33 = var0.getChunkSource().getChunkNow(var31 >> 4, var32 >> 4);
            if (var33 != null) {
               int var34 = Math.min(var18, var33.getHeight(Types.MOTION_BLOCKING, var31 & 15, var32 & 15));

               for (int var38 : exposed(var4x -> var33.getBlockState(var16.set(var31, var4x, var32)), var34, var17)) {
                  double var39 = var38 + 1.05;
                  if (!(var23 * var23 + var25 * var25 + (var39 - var5.y) * (var39 - var5.y) > 256.0)
                     && var0.getBrightness(LightLayer.SKY, var16.set(var31, var38 + 1, var32)) > 0) {
                     BlockState var41 = var33.getBlockState(var16.set(var31, var38, var32));
                     BlockState var42 = var33.getBlockState(var16.set(var31, var38 + 1, var32));
                     NearLitter.Cover var43 = cover(var41, var42);
                     if (var43 != null) {
                        boolean var44 = var43.torn == var41 && var41.is(BlockTags.LEAVES);
                        double var45 = Math.hypot(var27 - var4.x, var29 - var4.z);
                        double var47 = Math.hypot(var45, var39 - var4.y);
                        double var49 = !var44 && !(var39 > var14 + 2.0) ? FrontLitter.along(var45, var47) : 1.0;
                        int var51 = (int)Math.round(var47 / 0.25);
                        int var52 = (int)Math.round(var49 / 0.05);
                        long var53 = (long)var51 << 16
                           | (long)var52 << 8
                           | (long)surfaceIndex(var43.surface) << 1
                           | (var43.kind == Fragments.Kind.LEAF ? 1 : 0);
                        ShockAtBody var55 = var12.computeIfAbsent(var51, var3x -> ShockAtBody.chemical(var1, var3, var3x.intValue() * 0.25));
                        LocalLitter.Lift var56 = var13.computeIfAbsent(
                           var53, var3x -> LocalLitter.lift(var55, var43.surface, var52 * 0.05, terminal(var43.kind))
                        );
                        int var57 = Math.max(0, (int)Math.ceil(20.0 * (var55.arrivalSeconds() - var6)));
                        if (var57 <= 40) {
                           double var58 = var45 > 1.0E-6 ? (var27 - var4.x) / var45 : 0.0;
                           double var60 = var45 > 1.0E-6 ? (var29 - var4.z) / var45 : 0.0;
                           double var62 = var56.releaseShare() * 1.2 * 1.0 * 1.0;
                           int var64 = (int)var62 + (var8.nextDouble() < var62 - (int)var62 ? 1 : 0);
                           if (var43.pieces && pieces(var56)) {
                              double var65 = Math.hypot(var56.horizontalMps(), var56.verticalMps()) / 20.0;
                              BlockPos var67 = new BlockPos(var31, var43.torn == var42 ? var38 + 1 : var38, var32);

                              for (int var68 = 0; var68 < var64 && var10 < var9; var68++) {
                                 double[] var69 = FrontLitter.launch(var65, 0.35 + 0.35 * var8.nextDouble());
                                 float var70 = var43.kind == Fragments.Kind.LEAF ? 0.25F + 0.25F * var8.nextFloat() : 0.06F + 0.06F * var8.nextFloat();
                                 if (Fragments.torn(
                                    var0,
                                    var43.torn,
                                    var67,
                                    var43.kind,
                                    var27 + (var8.nextDouble() - 0.5) * 1.0,
                                    var39,
                                    var29 + (var8.nextDouble() - 0.5) * 1.0,
                                    var58 * var69[0],
                                    var69[1],
                                    var60 * var69[0],
                                    var70,
                                    var56.settlingMps(),
                                    AIR,
                                    var57,
                                    var44
                                 )) {
                                    var10++;
                                 }
                              }
                           }

                           if (dust(var0, var56, var41, var27, var39, var29, var58, var60, var57, var8)) {
                              var11++;
                           }
                        }
                     }
                  }
               }
            }
         }

         last = String.format(Locale.ROOT, "near litter pieces %d puffs %d", var10, var11);
      }
   }

   private static int surfaceIndex(DustModel.Surface var0) {
      return var0 == DustModel.Surface.FIELD ? 0 : (var0 == DustModel.Surface.COVERED ? 1 : 2);
   }

   static boolean visible(double var0, boolean var2, double var3) {
      ShockAtBody var5 = ShockAtBody.chemical(var0, var2, var3);
      LocalLitter.Lift var6 = LocalLitter.lift(var5, DustModel.Surface.FIELD, 1.0, terminal(Fragments.Kind.CHUNK));
      LocalLitter.Lift var7 = LocalLitter.lift(var5, DustModel.Surface.COVERED, 1.0, terminal(Fragments.Kind.LEAF));
      return pieces(var6) || pieces(var7) || dustAlpha(var6.massKgPerM2(), 0.6F) >= 0.02F;
   }

   static float dustAlpha(double var0, float var2) {
      double var3 = DustModel.K_MIX * Math.max(0.0, var0) * 1.0 * 1.0 / (Math.PI * var2 * var2);
      return (float)Math.min(0.5, 1.0 - Math.exp(-var3));
   }

   static boolean pieces(LocalLitter.Lift var0) {
      return var0.releaseShare() > 0.0 && Math.hypot(var0.horizontalMps(), var0.verticalMps()) >= 0.2;
   }

   private static boolean dust(
      ClientLevel var0, LocalLitter.Lift var1, BlockState var2, double var3, double var5, double var7, double var9, double var11, int var13, RandomSource var14
   ) {
      if (!(var1.massKgPerM2() > 0.0)) {
         return false;
      } else {
         float var15 = 0.6F + 0.6F * var14.nextFloat();
         float var16 = dustAlpha(var1.massKgPerM2(), var15);
         if (var16 < 0.02F) {
            return false;
         } else {
            float[] var17 = FarBlasts.dustColour(GroundMaterial.of(var2));
            double var18 = var1.airDisplacementM() / 2.0;
            Fx.smoke()
               .vel(var9 * var18, var1.verticalMps() / 40.0, var11 * var18)
               .size(var15, var15 * 2.0F)
               .life(80 + var14.nextInt(40))
               .color(var17, var17)
               .alpha(var16)
               .drag(0.5F)
               .gravity(0.00135F)
               .wind(1.0F)
               .fadeIn(1, var13)
               .fadeFrom(0.5F)
               .budget(FxBudget.GROUND)
               .spawn(var0, new Vec3(var3, var5 - 0.6, var7));
            return true;
         }
      }
   }

   record Cover(DustModel.Surface surface, Fragments.Kind kind, BlockState torn, boolean pieces) {
   }
}
