package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.far.FarSprites;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.fx.layer.FxLights;
import com.flpv.inbound.client.fx.layer.HeatPass;
import com.flpv.inbound.client.fx.smoke.FirePlume;
import com.flpv.inbound.client.fx.smoke.History;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.grid.SubstationBlock;
import com.flpv.inbound.nuclear.model.FuelPool;
import com.flpv.inbound.util.LocalWind;
import com.flpv.inbound.util.Wind;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.Stream;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class FireSmoke implements SmokeGrid.Source {
   static final int SEGMENTS = 10;
   static final int PERIOD = 20;
   public static final double REACH = 24.0 * SmokeGrid.CELL[7];
   private static final Long2ObjectOpenHashMap<FireSmoke> OIL_FIRES = new Long2ObjectOpenHashMap();
   private static final List<FireSmoke> POOLS = new ArrayList<>();
   private static final Int2ObjectOpenHashMap<FireSmoke> POOL_IDS = new Int2ObjectOpenHashMap();
   static final FuelCells FUEL = new FuelCells();
   public static final double OIL_AREA = 2.0;
   public static final FireSmoke.Fuel OIL = new FireSmoke.Fuel(3588000.0, 2.0, 1.3043478260869566E-9);
   private static ClientLevel world;
   private static int clock;
   private static final double[] BB = new double[4];
   private static final Vector4f COLUMN = new Vector4f();
   private static final double[] WEIGHT = new double[4];
   static final int HISTORY = 1024;
   final FireSmoke.Fuel fuel;
   @Nullable
   DoubleUnaryOperator burning;
   @Nullable
   private FuelBurn burn;
   double x;
   double y;
   double z;
   double blocks;
   double fire;
   final double start;
   double end = Double.NaN;
   boolean gone;
   FirePlume plume;
   FirePlume own;
   double wx;
   double wz;
   double visible;
   double flame;
   private final History history = new History(1024);
   private final History fires = new History(1024);
   private double strongest;
   static final double FLAME_ON_SCREEN = 0.8;
   private static final double[] FAR_LIGHT = new double[5];

   @Override
   public boolean volume() {
      return true;
   }

   private FireSmoke(FireSmoke.Fuel var1, double var2, double var4, double var6, double var8, double var10) {
      this.fuel = var1;
      this.x = var2;
      this.y = var4;
      this.z = var6;
      this.blocks = var8;
      this.fire = var8;
      this.start = var10;
   }

   private void record(double var1, double var3, double var5) {
      this.history.record(var1, var3);
      this.fires.record(var1, Math.max(var5, var3));
      this.strongest = Math.max(this.strongest, Math.max(var5, var3));
   }

   double blocksAt(double var1) {
      return var1 < this.start || !Double.isNaN(this.end) && var1 >= this.end ? 0.0 : this.history.at(var1);
   }

   double fireAt(double var1) {
      return this.fires.at(var1);
   }

   private double wind() {
      LocalWind var1 = ClientAir.site(this.x, this.z);
      return ClientAir.speed(this.x, Math.max(this.y, this.y - var1.above(this.y) + var1.canopy()), this.z);
   }

   private void air() {
      Wind var1 = ClientAir.now().wind();
      double var2 = this.wind();
      this.wx = var1.speed() > 1.0E-6 ? var1.x() : 1.0;
      this.wz = var1.speed() > 1.0E-6 ? var1.z() : 0.0;
      this.plume = this.fuel.plume(this.blocks, this.fire, var2, ClientAir.now().stability());
      this.own = this.fuel.plume(this.blocks, var2, ClientAir.now().stability());
      this.flame = this.own.flameHeight();
      this.visible = this.fuel.plume(this.strongest, var2, ClientAir.now().stability()).visible(REACH);
   }

   static void merge(List<FireSmoke> var0) {
      int var1 = var0.size();
      if (var1 != 0) {
         double[] var2 = new double[var1];
         double[] var3 = new double[var1];
         double[] var4 = new double[var1];
         double[] var5 = new double[var1];
         double var6 = ClientAir.now().stability();

         for (int var8 = 0; var8 < var1; var8++) {
            FireSmoke var9 = (FireSmoke)var0.get(var8);
            var2[var8] = var9.x;
            var3[var8] = var9.z;
            var4[var8] = var9.blocks * var9.fuel.watts;
            var5[var8] = var9.fuel.plume(var9.blocks, var9.wind(), var6).finalRise;
         }

         double[] var10 = fires(var2, var3, var4, var5);

         for (int var11 = 0; var11 < var1; var11++) {
            ((FireSmoke)var0.get(var11)).fire = var10[var11] / ((FireSmoke)var0.get(var11)).fuel.watts;
         }
      }
   }

   static double[] fires(double[] var0, double[] var1, double[] var2, double[] var3) {
      int var4 = var0.length;
      int[] var5 = new int[var4];
      int var6 = 0;

      while (var6 < var4) {
         var5[var6] = var6++;
      }

      for (int var10 = 0; var10 < var4; var10++) {
         for (int var7 = var10 + 1; var7 < var4; var7++) {
            if (Math.hypot(var0[var10] - var0[var7], var1[var10] - var1[var7]) <= 0.6 * (var3[var10] + var3[var7])) {
               var5[root(var5, var10)] = root(var5, var7);
            }
         }
      }

      double[] var11 = new double[var4];
      double[] var12 = new double[var4];

      for (int var8 = 0; var8 < var4; var8++) {
         int var9 = root(var5, var8);
         var11[var9] += var2[var8];
      }

      for (int var13 = 0; var13 < var4; var13++) {
         var12[var13] = var11[root(var5, var13)];
      }

      return var12;
   }

   private static int root(int[] var0, int var1) {
      while (var0[var1] != var1) {
         var1 = var0[var1] = var0[var0[var1]];
      }

      return var1;
   }

   public static void tick(ClientLevel var0) {
      if (var0 != world) {
         reset();
         world = var0;
      }

      if (++clock % 20 == 0) {
         double var1 = SmokeGrid.seconds(0.0F);
         ObjectIterator var3 = OIL_FIRES.long2ObjectEntrySet().iterator();

         while (var3.hasNext()) {
            Entry var4 = (Entry)var3.next();
            FireSmoke var5 = (FireSmoke)var4.getValue();
            BlockPos var6 = BlockPos.of(var4.getLongKey());
            if (var0.getChunkSource().getChunkNow(var6.getX() >> 4, var6.getZ() >> 4) != null && !SubstationBlock.out(var0.getBlockState(var6))) {
               var5.end = var1;
               var3.remove();
            }
         }

         Iterator var8 = POOLS.iterator();

         while (var8.hasNext()) {
            FireSmoke var9 = (FireSmoke)var8.next();
            double var11 = var9.burning.applyAsDouble(var1 - var9.start);
            var9.blocks = var11;
            if (var11 <= 0.0 && var1 > var9.start) {
               var9.end = var1;
               var8.remove();
               if (var9.burn != null) {
                  POOL_IDS.remove(var9.burn.id, var9);
               }

               columns();
            }
         }

         ArrayList<FireSmoke> var10 = new ArrayList<>(OIL_FIRES.values());
         var10.addAll(POOLS);
         merge(var10);

         for (FireSmoke var7 : var10) {
            var7.record(var1, var7.blocks, var7.fire);
            var7.air();
         }
      }
   }

   public static void substation(ClientLevel var0, BlockPos var1) {
      if (var0 != world) {
         reset();
         world = var0;
      }

      long var2 = var1.asLong();
      if (!OIL_FIRES.containsKey(var2)) {
         double var4 = SmokeGrid.seconds(0.0F);
         FireSmoke var6 = new FireSmoke(OIL, var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5, 1.0, var4);
         var6.record(var4, 1.0, 1.0);
         var6.air();
         OIL_FIRES.put(var2, var6);
         SmokeGrid.add(var6);
      }
   }

   @Nullable
   public static FuelBurn fuel(ClientLevel var0, int var1, FuelPool var2, List<BlockPos> var3, long var4, double var6) {
      if (var0 != world) {
         reset();
         world = var0;
      }

      FireSmoke var8 = (FireSmoke)POOL_IDS.get(var1);
      if (var8 != null && var8.burn != null) {
         var8.burn.update(var3, var4);
         Vec3 var10 = var8.burn.centre();
         var8.x = var10.x;
         var8.y = var10.y;
         var8.z = var10.z;
         columns();
         return null;
      } else {
         FuelBurn var9 = new FuelBurn(var1, var2, var3.size(), var3, var4);
         POOL_IDS.put(var1, pool(var0, var9, var6));
         return var9;
      }
   }

   static FireSmoke pool(ClientLevel var0, FuelBurn var1, double var2) {
      if (var0 != world) {
         reset();
         world = var0;
      }

      Vec3 var4 = var1.centre();
      double var5 = SmokeGrid.seconds(0.0F);
      FuelPool var7 = var1.law;
      FireSmoke.Fuel var8 = new FireSmoke.Fuel(var7.watts(), var7.area(), var7.fuel().sootYield / var7.fuel().heatJPerKg);
      FireSmoke var9 = new FireSmoke(var8, var4.x, var4.y, var4.z, 1.0, var5 - var2);
      var9.burning = var1::share;
      var9.burn = var1;
      var9.record(var5, 1.0, 1.0);
      var9.air();
      POOLS.add(var9);
      columns();
      SmokeGrid.add(var9);
      return var9;
   }

   private static void columns() {
      FUEL.index(POOLS.stream().filter(var0 -> var0.burn != null).map(var0 -> var0.burn.live()).toList());
   }

   public static void reset() {
      ObjectIterator var1 = OIL_FIRES.values().iterator();

      while (var1.hasNext()) {
         FireSmoke var0 = (FireSmoke)var1.next();
         var0.gone = true;
      }

      for (FireSmoke var2 : POOLS) {
         var2.gone = true;
      }

      OIL_FIRES.clear();
      POOLS.clear();
      POOL_IDS.clear();
      FUEL.clear();
      world = null;
   }

   @Override
   public boolean emit(double var1, SmokeGrid.Sink var3) {
      if (this.gone) {
         return false;
      } else {
         double var4 = this.plume.wind;
         double var6 = this.plume.stability;
         double var8 = Math.min(this.visible, var4 * (var1 - this.start));
         if (!Double.isNaN(this.end) && var4 * (var1 - this.end) >= var8) {
            return false;
         } else if (var8 <= 0.0) {
            return true;
         } else {
            lay(
               this.fuel,
               this.x,
               this.y,
               this.z,
               this.wx,
               this.wz,
               var4,
               var6,
               var8,
               this.plume.size,
               var5 -> this.blocksAt(var1 - var5 / var4),
               var5 -> this.fireAt(var1 - var5 / var4),
               var3
            );
            return true;
         }
      }
   }

   public static void lay(
      FireSmoke.Fuel var0,
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      DoubleUnaryOperator var19,
      DoubleUnaryOperator var20,
      SmokeGrid.Sink var21
   ) {
      byte var22 = 11;
      double[] var23 = new double[var22];
      double[] var24 = new double[var22];

      for (int var25 = 0; var25 < var22; var25++) {
         double var26 = var25 / 10.0;
         var23[var25] = var15 * var26 * var26;
         var24[var25] = var19.applyAsDouble(var23[var25]);
      }

      FirePlume[] var50 = new FirePlume[var22];

      for (int var51 = 0; var51 < var22; var51++) {
         if (var24[var51] > 0.0) {
            var50[var51] = var0.plume(var24[var51], var20.applyAsDouble(var23[var51]), var11, var13);
         }
      }

      for (int var52 = 0; var52 < var22; var52++) {
         if (var50[var52] == null) {
            for (int var27 = 1; var27 < var22 && var50[var52] == null; var27++) {
               if (var52 - var27 >= 0 && var24[var52 - var27] > 0.0) {
                  var50[var52] = var50[var52 - var27];
               } else if (var52 + var27 < var22 && var24[var52 + var27] > 0.0) {
                  var50[var52] = var50[var52 + var27];
               }
            }

            if (var50[var52] == null) {
               return;
            }
         }
      }

      var17 = Math.max(var17, 0.25);

      for (int var53 = 1; var53 < var22; var53++) {
         boolean var54 = var24[var53 - 1] > 0.0;
         boolean var28 = var24[var53] > 0.0;
         if (!var54 && !var28) {
            empty(var21, var1, var3, var5, var7, var9, var23[var53 - 1], var23[var53], var50[var53 - 1], var50[var53], var17);
         } else {
            double var29 = var23[var53 - 1];
            double var31 = var23[var53];
            FirePlume var33 = var50[var53 - 1];
            FirePlume var34 = var50[var53];
            if (var54 != var28) {
               double var35 = var29;
               double var37 = var31;

               for (int var39 = 0; var39 < 24; var39++) {
                  double var40 = 0.5 * (var35 + var37);
                  if (var19.applyAsDouble(var40) > 0.0 == var54) {
                     var35 = var40;
                  } else {
                     var37 = var40;
                  }
               }

               if (var54) {
                  var31 = var35;
                  var34 = var33;
               } else {
                  var29 = var37;
                  var33 = var34;
               }
            }

            if (Math.max(var33.tau(var29), var34.tau(var31)) < 0.02) {
               empty(var21, var1, var3, var5, var7, var9, var29, var31, var33, var34, var17);
            } else {
               double var55 = var33.rise(var29);
               double var56 = var34.rise(var31);
               double var57 = 0.5 * (var29 + var31);
               double var41 = var31 - var29;
               double var43 = Math.sqrt(var41 * var41 + (var56 - var55) * (var56 - var55));
               double var45 = var43 > 0.0 ? var41 / var43 : 1.0;
               double var47 = 288.15 + var34.excess(0.5 * (var55 + var56));
               var21.tube(
                  var1 + var7 * var29,
                  var3 + var55,
                  var5 + var9 * var29,
                  var33.sigmaY(var29),
                  var33.sigmaZ(var29),
                  var33.sootPerMetre() * var45,
                  0.0,
                  var1 + var7 * var31,
                  var3 + var56,
                  var5 + var9 * var31,
                  var34.sigmaY(var31),
                  var34.sigmaZ(var31),
                  var34.sootPerMetre() * var45,
                  0.0,
                  1.0F,
                  1.0F,
                  1.0F,
                  var47,
                  var34.riseSpeed(var57),
                  var17
               );
            }
         }
      }
   }

   private static void empty(
      SmokeGrid.Sink var0,
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      FirePlume var15,
      FirePlume var16,
      double var17
   ) {
      var0.tube(
         var1 + var7 * var11,
         var3 + var15.rise(var11),
         var5 + var9 * var11,
         var15.sigmaY(var11),
         var15.sigmaZ(var11),
         0.0,
         0.0,
         var1 + var7 * var13,
         var3 + var16.rise(var13),
         var5 + var9 * var13,
         var16.sigmaY(var13),
         var16.sigmaZ(var13),
         0.0,
         0.0,
         1.0F,
         1.0F,
         1.0F,
         288.15,
         0.0,
         var17
      );
   }

   @Override
   public boolean ended() {
      return this.gone || !Double.isNaN(this.end) && SmokeGrid.seconds(0.0F) - this.end > REACH / this.plume.wind;
   }

   @Override
   public long seed() {
      return Double.doubleToLongBits(this.start) * 31L + Double.doubleToLongBits(this.x) * 17L + Double.doubleToLongBits(this.z);
   }

   @Override
   public boolean budgeted() {
      return true;
   }

   public static void lights(Vec3 var0, double var1, double var3, Matrix4f var5, Matrix4f var6) {
      if (!OIL_FIRES.isEmpty() || !POOLS.isEmpty()) {
         FirePlume.flameLight(BB);
         Vector4f var7 = COLUMN;
         double[] var8 = WEIGHT;

         for (int var9 = 0; var9 < 4; var9++) {
            var5.getColumn(var9, var7);
            var8[var9] = var7.w > 0.0F ? Double.MAX_VALUE : 0.0;
         }

         for (FireSmoke var10 : all()) {
            double var11 = 0.5 * var10.flame;
            double var13 = var10.x - var0.x;
            double var15 = var10.y + var11 - var0.y;
            double var17 = var10.z - var0.z;
            double var19 = BB[3] * var11 * var11 / Math.max(var13 * var13 + var15 * var15 + var17 * var17, var11 * var11);
            int var21 = 0;

            for (int var22 = 1; var22 < 4; var22++) {
               if (var8[var22] < var8[var21]) {
                  var21 = var22;
               }
            }

            if (!(var19 <= var8[var21])) {
               var8[var21] = var19;
               var5.setColumn(var21, var7.set((float)var13, (float)var15, (float)var17, (float)var11));
               var6.setColumn(var21, var7.set((float)(BB[0] * var1), (float)(BB[1] * var1), (float)(BB[2] * var1), (float)var3));
            }
         }
      }
   }

   private static Iterable<FireSmoke> all() {
      return () -> Stream.concat(OIL_FIRES.values().stream(), POOLS.stream()).iterator();
   }

   public static void lights(FarView var0, FxLights var1) {
      if (!OIL_FIRES.isEmpty() || !POOLS.isEmpty()) {
         FirePlume.flameLight(BB);
         double var2 = Math.max(BB[0], Math.max(BB[1], BB[2]));
         Vec3 var4 = var0.camera();

         for (FireSmoke var6 : all()) {
            if (Double.isNaN(var6.end)) {
               double var7 = 0.5 * var6.flame;
               var1.add(
                  var6.x - var4.x,
                  var6.y + var7 - var4.y,
                  var6.z - var4.z,
                  var7,
                  BB[3] * var0.exposure(),
                  0.8,
                  (float)(BB[0] / var2),
                  (float)(BB[1] / var2),
                  (float)(BB[2] / var2)
               );
            }
         }
      }
   }

   public static void far(FarView var0, FarSprites var1) {
      if (!OIL_FIRES.isEmpty() || !POOLS.isEmpty()) {
         Vec3 var2 = var0.camera();
         int var3 = FirePlume.FLAME_COLOR;
         float var4 = (var3 >> 16 & 0xFF) / 255.0F;
         float var5 = (var3 >> 8 & 0xFF) / 255.0F;
         float var6 = (var3 & 0xFF) / 255.0F;

         for (FireSmoke var8 : (Iterable<FireSmoke>)() -> Stream.concat(OIL_FIRES.values().stream(), POOLS.stream()).iterator()) {
            if (Double.isNaN(var8.end) && !var8.gone && !(var8.blocks <= 0.0) && !(var8.flame <= 0.0)) {
               double var9 = var8.burning == null ? var8.blocks * var8.fuel.area : var8.fuel.area;
               double var11 = 2.0 * Math.sqrt(var9 / Math.PI);
               double var13 = Math.sqrt(var8.flame * var11 / Math.PI);
               double var15 = var8.x - var2.x;
               double var17 = var8.y + 0.5 * var8.flame - var2.y;
               double var19 = var8.z - var2.z;
               double var21 = Math.sqrt(var15 * var15 + var17 * var17 + var19 * var19);
               double var23 = var0.farShare(var21);
               double var25 = var0.air(var21, var17);
               var1.light(
                  var15, var17, var19, var13, FirePlume.FLAME_LUMINANCE * var0.exposure() * var25, var25, var0.pixel(), var4, var5, var6, var23, 1.0, FAR_LIGHT
               );
            }
         }
      }
   }

   public static void heat(Vec3 var0, HeatPass.Frame var1, double var2) {
      if (!OIL_FIRES.isEmpty() || !POOLS.isEmpty()) {
         FirePlume.flameLight(BB);

         for (FireSmoke var5 : all()) {
            if (Double.isNaN(var5.end) && !var5.gone) {
               double var6 = var5.x - var0.x;
               double var8 = var5.y - var0.y;
               double var10 = var5.z - var0.z;
               var1.plume(var6, var8, var10, var5.own, 1.0);
               double var12 = 0.5 * var5.flame;
               var1.light(var6, var8 + var12, var10, var12, BB[0], BB[1], BB[2], var2, var12);
            }
         }
      }
   }

   public static String describe() {
      FireSmoke var0 = OIL_FIRES.isEmpty() ? null : (FireSmoke)OIL_FIRES.values().iterator().next();
      String var1 = var0 == null
         ? ""
         : String.format(Locale.ROOT, " oil %d (%.1f MW, flame %.1f, rise %.0f)", OIL_FIRES.size(), OIL.watts() / 1000000.0, var0.flame, var0.plume.finalRise);
      if (!POOLS.isEmpty()) {
         FireSmoke var2 = POOLS.get(POOLS.size() - 1);
         var1 = var1
            + String.format(
               Locale.ROOT,
               " pools %d (%.1f MW, fire %.1f MW, rise %.0f)",
               POOLS.size(),
               var2.blocks * var2.fuel.watts() / 1000000.0,
               var2.fire * var2.fuel.watts() / 1000000.0,
               var2.plume.finalRise
            );
      }

      return var1.isEmpty() ? "fires 0" : "fires" + var1;
   }

   public record Fuel(double watts, double area, double sootPerJoule) {
      FirePlume plume(double var1, double var3, double var5) {
         return this.plume(var1, var1, var3, var5);
      }

      FirePlume plume(double var1, double var3, double var5, double var7) {
         double var9 = Math.max(var3, var1);
         return new FirePlume(
            var9 * this.watts, Math.sqrt(var9 * this.area / Math.PI), var9 > 0.0 ? this.sootPerJoule * var1 / var9 : this.sootPerJoule, var5, var7
         );
      }
   }
}
