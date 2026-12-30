package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.fx.layer.PallPass;
import com.flpv.inbound.client.map.TerrainTiles;
import com.flpv.inbound.nuclear.Detonation;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class FireStorms {
   static final float FIRE_R = 1.0F;
   static final float FIRE_G = 0.42F;
   static final float FIRE_B = 0.11F;
   static final double FLAME_NIGHT = 1.0;
   static final double FLAME_DAY = 0.6;
   static final double GLOW_NIGHT = 3.0;
   static final double GLOW_DAY = 0.12;
   static final double SMOKE_SIGMA_M = 0.07;
   static final float FLAME_NEAR = 96.0F;
   static final double WHIRL_LEAN = 0.3;
   static final double GATE_RATE = 0.05;
   static final int WHIRLS = 4;
   private static final int SIDES_AND_NEAR = 31;
   private static final Vector3f LO = new Vector3f();
   private static final Vector3f HI = new Vector3f();
   private static final int CANDIDATES = 8;
   private static final double[] DIST = new double[8];
   private static final int[] SLOT = new int[8];
   private static final int[] INDEX = new int[8];
   private static final float[][] POS = new float[8][4];
   private static final float[][] SHAPE = new float[8][4];
   private static final float[][] LEAN = new float[8][4];
   private static int lastWhirls;
   static volatile boolean enabled = false;
   private static final MutableBlockPos AT = new MutableBlockPos();

   private FireStorms() {
   }

   static void tick(List<ClientNuclear.Active> var0) {
      ClientLevel var1 = Minecraft.getInstance().level;

      for (ClientNuclear.Active var3 : var0) {
         double var4 = var3.storm.gate();
         var3.storm.gate(var4 + 0.05 * (var3.storm.trust() - var4));
         if (var1 != null) {
            var3.storm.survey(surface(var1), NukeWater.under(var1, var3.d).water());
         }
      }
   }

   static FireStorm.Surface surface(ClientLevel var0) {
      return (var1, var2) -> {
         LevelChunk var3 = var0.getChunkSource().getChunk(var1 >> 4, var2 >> 4, false);
         if (var3 == null) {
            return TerrainTiles.wet(var1, var2);
         } else {
            int var4 = var3.getHeight(Types.MOTION_BLOCKING, var1 & 15, var2 & 15);
            if (var4 < var0.getMinBuildHeight()) {
               return -1;
            } else {
               BlockState var5 = var3.getBlockState(AT.set(var1, var4, var2));
               return var5.getFluidState().isEmpty() && !var5.is(BlockTags.ICE) && !var5.is(Blocks.SNOW_BLOCK) && !var5.is(Blocks.POWDER_SNOW)
                  ? 0
                  : 1;
            }
         }
      };
   }

   static void frame(ClientNuclear.Active[] var0, int var1, Vec3 var2, float var3, FrustumIntersection var4, float var5, PallPass.Frame var6) {
      var6.fire0.clear();
      var6.fire1.clear();
      var6.fireMin.set(Float.MAX_VALUE);
      var6.fireMax.set(-Float.MAX_VALUE);
      var6.whirlPos.zero();
      var6.whirlShape.zero();
      var6.whirlLean.zero();
      if (!enabled) {
         lastWhirls = 0;
      } else {
         for (int var7 = 0; var7 < var1; var7++) {
            slot(var0[var7], var7, var2, var3, var5, var6);
         }

         lastWhirls = whirls(var0, var1, var2, var3, var4, var6);
      }
   }

   static double glow(double var0, double var2) {
      return var0 * 3.0 * (0.12 + 0.88 * var2);
   }

   private static void slot(ClientNuclear.Active var0, int var1, Vec3 var2, float var3, float var4, PallPass.Frame var5) {
      FireStorm var6 = var0.storm;
      double var7 = var0.ticks(var3);
      var6.refresh(var7);
      double var9 = var6.gate();
      if (!(var6.half() <= 0.0) && var6.version() != 0 && !(var9 < 0.01)) {
         Detonation var11 = var0.d;
         double var12 = 1.0F - var5.sun.w;
         double var14 = var11.blocks(var11.windSpeed());
         double var16 = var11.blocks(25.0);
         double var18 = Math.cos(var11.windDir()) * var14 / var16;
         double var20 = Math.sin(var11.windDir()) * var14 / var16;
         double var22 = var0.pall.hazeTop();
         double var24 = var11.blocks(200.0);
         double var26 = var6.half();
         double var28 = var6.cell();
         PallPass.Fire var30 = var1 == 0 ? var5.fire0 : var5.fire1;
         Matrix4f var31 = var30.params;
         var31.m00((float)var26).m01((float)var28).m02((float)var22).m03((float)var24);
         var31.m10((float)var18).m11((float)var20).m12((float)var16).m13((float)glow(var9, var12));
         var31.m20((float)(var9 * (0.6 + 0.4 * var12))).m21((float)(0.07 / var11.scale())).m22((float)(var7 / 20.0)).m23(96.0F);
         var31.m30(1.0F).m31(0.42F).m32(0.11F).m33(var4);
         var30.map = var6.map();
         var30.side = var6.side();
         var30.source = var6;
         var30.version = var6.version();
         int var32 = (2 * var1 + 1) * 128 * 4;

         for (int var33 = 0; var33 < 128; var33++) {
            var5.table[var32 + 4 * var33 + 2] = var5.table[var32 + 4 * var33 + 2] * (float)(1.0 - var9);
         }

         double var42 = FireStorm.bend(var22, var24);
         double var35 = var26 + FireStorm.width(var22, var28);
         float var37 = (float)(var11.burst().x - var2.x);
         float var38 = (float)(var11.burst().z - var2.z);
         float var39 = (float)(var11.groundY() - var2.y);
         float var40 = (float)(var18 * var42);
         float var41 = (float)(var20 * var42);
         LO.set((float)(var37 - var35 + Math.min(0.0F, var40)), var39 - 40.0F, (float)(var38 - var35 + Math.min(0.0F, var41)));
         HI.set((float)(var37 + var35 + Math.max(0.0F, var40)), (float)(var39 + var22), (float)(var38 + var35 + Math.max(0.0F, var41)));
         grow(var5, LO, HI);
      }
   }

   private static int whirls(ClientNuclear.Active[] var0, int var1, Vec3 var2, float var3, FrustumIntersection var4, PallPass.Frame var5) {
      int var6 = 0;

      for (int var7 = 0; var7 < var1; var7++) {
         PallPass.Fire var8 = var7 == 0 ? var5.fire0 : var5.fire1;
         if (!(var8.params.m00() <= 0.0F)) {
            ClientNuclear.Active var9 = var0[var7];
            double var10 = var9.ticks(var3) / 20.0;
            double var12 = var9.storm.gate();
            float var14 = (float)(0.3 * var8.params.m10());
            float var15 = (float)(0.3 * var8.params.m11());
            List var16 = var9.storm.whirls();

            for (int var17 = 0; var17 < var16.size(); var17++) {
               FireStorm.Whirl var18 = (FireStorm.Whirl)var16.get(var17);
               double var19 = var18.strength(var10) * var12 * var9.storm.dryAt(var18.x(), var18.z());
               if (!(var19 < 0.01)) {
                  float var21 = (float)(var18.baseX(var10) - var2.x);
                  float var22 = (float)(var18.baseZ(var10) - var2.z);
                  float var23 = (float)(var9.storm.whirlGround(var17) - var2.y);
                  float var24 = (float)var18.height();
                  float var25 = (float)(var18.radius() * 3.0);
                  LO.set(var21 - var25 + Math.min(0.0F, var14 * var24), var23 - 4.0F, var22 - var25 + Math.min(0.0F, var15 * var24));
                  HI.set(var21 + var25 + Math.max(0.0F, var14 * var24), var23 + var24, var22 + var25 + Math.max(0.0F, var15 * var24));
                  if (var4.intersectAab(LO, HI, 31) < 0) {
                     double var26 = Math.hypot(var21, var22);
                     int var28 = Math.min(var6, 7);
                     if (var6 != 8 || !(var26 >= DIST[var28])) {
                        while (var28 > 0 && DIST[var28 - 1] > var26) {
                           DIST[var28] = DIST[var28 - 1];
                           SLOT[var28] = SLOT[var28 - 1];
                           INDEX[var28] = INDEX[var28 - 1];
                           copy(var28 - 1, var28);
                           var28--;
                        }

                        DIST[var28] = var26;
                        SLOT[var28] = var7;
                        INDEX[var28] = var17;
                        set(POS[var28], var21, var22, var23, (float)var18.radius());
                        set(SHAPE[var28], var24, (float)var19, (float)(var10 - var18.startS()), var18.spin());
                        set(LEAN[var28], var14, var15, var8.params.m20(), (float)var18.phase());
                        grow(var5, LO, HI);
                        var6 = Math.min(8, var6 + 1);
                     }
                  }
               }
            }
         }
      }

      int var29 = Math.min(var6, 4);

      for (int var30 = 0; var30 < var29; var30++) {
         column(var5.whirlPos, var30, POS[var30]);
         column(var5.whirlShape, var30, SHAPE[var30]);
         column(var5.whirlLean, var30, LEAN[var30]);
      }

      return var29;
   }

   private static void copy(int var0, int var1) {
      System.arraycopy(POS[var0], 0, POS[var1], 0, 4);
      System.arraycopy(SHAPE[var0], 0, SHAPE[var1], 0, 4);
      System.arraycopy(LEAN[var0], 0, LEAN[var1], 0, 4);
   }

   private static void set(float[] var0, float var1, float var2, float var3, float var4) {
      var0[0] = var1;
      var0[1] = var2;
      var0[2] = var3;
      var0[3] = var4;
   }

   private static void column(Matrix4f var0, int var1, float[] var2) {
      switch (var1) {
         case 0:
            var0.m00(var2[0]).m01(var2[1]).m02(var2[2]).m03(var2[3]);
            break;
         case 1:
            var0.m10(var2[0]).m11(var2[1]).m12(var2[2]).m13(var2[3]);
            break;
         case 2:
            var0.m20(var2[0]).m21(var2[1]).m22(var2[2]).m23(var2[3]);
            break;
         default:
            var0.m30(var2[0]).m31(var2[1]).m32(var2[2]).m33(var2[3]);
      }
   }

   private static void grow(PallPass.Frame var0, Vector3f var1, Vector3f var2) {
      var0.fireMin.min(var1);
      var0.fireMax.max(var2);
      var0.min.min(var1);
      var0.max.max(var2);
   }

   static String describe() {
      for (ClientNuclear.Active var1 : ClientNuclear.detonations()) {
         FireStorm var2 = var1.storm;
         if (var2.cells() != 0) {
            double var3 = var1.ticks(0.0F) / 20.0;
            int var5 = 0;

            for (FireStorm.Whirl var7 : var2.whirls()) {
               if (var7.strength(var3) > 0.0) {
                  var5++;
               }
            }

            return String.format(
               Locale.ROOT,
               "strike #%d at %.0f s: %d sources (%.0f-block cells, map %d²), burning %.0f of %.0f, gate %.2f, whirls %d of %d now (%d in frame)",
               var1.d.id(),
               var3,
               var2.cells(),
               var2.cell(),
               var2.side(),
               var2.burning(),
               var2.total(),
               var2.gate(),
               var5,
               var2.whirls().size(),
               lastWhirls
            );
         }
      }

      return "none";
   }
}
