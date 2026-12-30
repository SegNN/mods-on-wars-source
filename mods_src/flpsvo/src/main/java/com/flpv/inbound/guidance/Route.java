package com.flpv.inbound.guidance;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Route {
   private final List<Vec3> points;
   @Nullable
   private final Vec3 origin;
   private final boolean operator;
   private int next;

   public Route(List<Vec3> var1) {
      this(var1, (Vec3)null);
   }

   public Route(List<Vec3> var1, @Nullable Vec3 var2) {
      this(var1, var2, false);
   }

   private Route(List<Vec3> var1, @Nullable Vec3 var2, boolean var3) {
      this.points = new ArrayList<>(var1);
      this.origin = var2;
      this.operator = var3;
   }

   public static Route operator(List<Vec3> var0, Vec3 var1) {
      return new Route(var0, new Vec3(var1.x, 0.0, var1.z), true);
   }

   public boolean byOperator() {
      return this.operator;
   }

   public static Route direct() {
      return new Route(List.of());
   }

   @Nullable
   public Vec3 current() {
      return this.next < this.points.size() ? this.points.get(this.next) : null;
   }

   public boolean finished() {
      return this.next >= this.points.size();
   }

   public Route after(Vec3 var1, Vec3 var2) {
      ArrayList var3 = new ArrayList();
      var3.add(new Vec3(var1.x, 0.0, var1.z));
      var3.addAll(this.points.subList(this.next, this.points.size()));
      return new Route(var3, new Vec3(var2.x, 0.0, var2.z), this.operator);
   }

   public void skip() {
      this.next = this.points.size();
   }

   public void update(Vec3 var1, double var2) {
      while (this.next < this.points.size()) {
         Vec3 var4 = this.points.get(this.next);
         Vec3 var5 = this.next == 0 ? this.origin : this.points.get(this.next - 1);
         double var6 = var4.x - var1.x;
         double var8 = var4.z - var1.z;
         boolean var10 = var6 * var6 + var8 * var8 <= var2 * var2;
         if (!var10 && var5 != null) {
            double var11 = var4.x - var5.x;
            double var13 = var4.z - var5.z;
            var10 = var11 * var6 + var13 * var8 < 0.0 && var6 * var6 + var8 * var8 < 4.0 * var2 * var2;
         }

         if (!var10) {
            return;
         }

         this.next++;
      }
   }

   public double remaining(Vec3 var1, Vec3 var2) {
      double var3 = 0.0;
      Vec3 var5 = var1;

      for (int var6 = this.next; var6 < this.points.size(); var6++) {
         var3 += horizontal(var5, this.points.get(var6));
         var5 = this.points.get(var6);
      }

      return var3 + horizontal(var5, var2);
   }

   public int size() {
      return this.points.size();
   }

   public int index() {
      return this.next;
   }

   public List<Vec3> points() {
      return List.copyOf(this.points);
   }

   static double horizontal(Vec3 var0, Vec3 var1) {
      double var2 = var1.x - var0.x;
      double var4 = var1.z - var0.z;
      return Math.sqrt(var2 * var2 + var4 * var4);
   }

   public static Route plan(Vec3 var0, Vec3 var1, Vec3 var2, double var3, double var5, double var7) {
      Vec3 var9 = new Vec3(var2.x, 0.0, var2.z);
      var9 = var9.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : var9.normalize();
      Vec3 var10 = new Vec3(var1.x - var9.x * var5, 0.0, var1.z - var9.z * var5);
      Vec3 var11 = new Vec3(var0.x, 0.0, var0.z);
      double var12 = horizontal(var11, var10);
      ArrayList var14 = new ArrayList();
      double var15 = var3 - var5;
      if (var15 > var12 + 1.0) {
         Vec3 var17 = var11.add(var10).scale(0.5);
         Vec3 var18 = var12 > 1.0 ? var10.subtract(var11).normalize() : var9;
         Vec3 var19 = new Vec3(-var18.z, 0.0, var18.x).scale(var7);
         double var20 = var12 / 2.0;
         double var22 = Math.sqrt(Math.max(0.0, var15 * var15 / 4.0 - var20 * var20));
         var14.add(var17.add(var19.scale(var22)));
      }

      var14.add(var10);
      return new Route(var14, var11);
   }

   public Route inLane(double var1, double var3, double var5, Vec3 var7) {
      if (var1 != 0.0 && this.origin != null) {
         ArrayList var8 = new ArrayList();
         var8.add(this.origin);
         var8.addAll(this.points.subList(this.next, this.points.size()));
         var8.add(new Vec3(var7.x, 0.0, var7.z));
         double var9 = 0.0;

         for (int var11 = 1; var11 < var8.size(); var11++) {
            var9 += horizontal((Vec3)var8.get(var11 - 1), (Vec3)var8.get(var11));
         }

         double[] var27 = new double[]{Math.min(var3, var9 - var5), Math.max(var3, var9 - var5)};
         ArrayList var12 = new ArrayList();
         ArrayList var13 = new ArrayList();
         double var14 = 0.0;

         for (int var16 = 1; var16 < var8.size(); var16++) {
            Vec3 var17 = (Vec3)var8.get(var16 - 1);
            Vec3 var18 = (Vec3)var8.get(var16);
            double var19 = horizontal(var17, var18);

            for (double var24 : var27) {
               if (var24 > var14 + 1.0 && var24 < var14 + var19 - 1.0 && (var13.isEmpty() || var24 > (Double)var13.get(var13.size() - 1) + 1.0)) {
                  var12.add(var17.add(var18.subtract(var17).scale((var24 - var14) / var19)));
                  var13.add(var24);
               }
            }

            var14 += var19;
            if (var16 < var8.size() - 1) {
               var12.add(var18);
               var13.add(var14);
            }
         }

         ArrayList var28 = new ArrayList(var12.size());

         for (int var29 = 0; var29 < var12.size(); var29++) {
            Vec3 var30 = (Vec3)var12.get(var29);
            Vec3 var31 = var29 == 0 ? this.origin : (Vec3)var12.get(var29 - 1);
            Vec3 var20 = var29 == var12.size() - 1 ? (Vec3)var8.get(var8.size() - 1) : (Vec3)var12.get(var29 + 1);
            double var32 = (Double)var13.get(var29);
            double var33 = (var3 > 0.0 ? Math.min(1.0, var32 / var3) : 1.0) * (var5 > 0.0 ? Math.min(1.0, (var9 - var32) / var5) : 1.0);

            for (Vec3 var26 : sides(var31, var30, var20)) {
               var28.add(var30.add(var26.scale(var1 * var33)));
            }
         }

         return new Route(var28, this.origin, this.operator);
      } else {
         return this;
      }
   }

   private static List<Vec3> sides(Vec3 var0, Vec3 var1, Vec3 var2) {
      Vec3 var3 = across(var0, var1);
      Vec3 var4 = across(var1, var2);
      if (var3 == null) {
         var3 = var4;
      }

      if (var4 == null) {
         var4 = var3;
      }

      if (var3 == null) {
         return List.of(Vec3.ZERO);
      } else {
         Vec3 var5 = var3.add(var4);
         double var6 = var5.length();
         return var6 < 1.0 ? List.of(var3, var4) : List.of(var5.scale(2.0 / (var6 * var6)));
      }
   }

   @Nullable
   private static Vec3 across(Vec3 var0, Vec3 var1) {
      double var2 = var1.x - var0.x;
      double var4 = var1.z - var0.z;
      double var6 = Math.sqrt(var2 * var2 + var4 * var4);
      return var6 < 1.0E-6 ? null : new Vec3(-var4 / var6, 0.0, var2 / var6);
   }

   public CompoundTag save() {
      CompoundTag var1 = new CompoundTag();
      ListTag var2 = new ListTag();

      for (Vec3 var4 : this.points) {
         CompoundTag var5 = new CompoundTag();
         var5.putDouble("x", var4.x);
         var5.putDouble("z", var4.z);
         var2.add(var5);
      }

      var1.put("points", var2);
      var1.putInt("next", this.next);
      if (this.origin != null) {
         var1.putDouble("origin_x", this.origin.x);
         var1.putDouble("origin_z", this.origin.z);
      }

      if (this.operator) {
         var1.putBoolean("operator", true);
      }

      return var1;
   }

   public static Route load(CompoundTag var0) {
      ArrayList var1 = new ArrayList();

      for (Tag var3 : var0.getList("points", 10)) {
         CompoundTag var4 = (CompoundTag)var3;
         var1.add(new Vec3(var4.getDouble("x"), 0.0, var4.getDouble("z")));
      }

      Vec3 var5 = var0.contains("origin_x") ? new Vec3(var0.getDouble("origin_x"), 0.0, var0.getDouble("origin_z")) : null;
      Route var6 = new Route(var1, var5, var0.getBoolean("operator"));
      var6.next = Math.min(var0.getInt("next"), var1.size());
      return var6;
   }
}
