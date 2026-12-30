package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.function.DoubleSupplier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record BlastTarget(BlastTarget.Family family, GroundMaterial material, double slab, double hole, @Nullable Vec3 face, Vec3 normal, boolean atFace) {
   static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);
   static final double FINES_LOOSE = 0.02;
   static final double PM10_CONTACT = 0.001;
   static final double FINES_CRUSHED = 0.005;
   public static final BlastTarget SOIL = new BlastTarget(BlastTarget.Family.SOIL, GroundMaterial.DIRT, 0.0, 0.0, (Vec3)null, DOWN, false);
   public static final double SPALL_CONE_DEG = 30.0;
   static final double GURNEY_TNT = 2440.0;
   public static final double SLAB_FRONT = 0.3;

   public BlastTarget.Matter matter() {
      return BlastTarget.Matter.of(this.material);
   }

   public static BlastTarget.Family family(GroundMaterial var0, boolean var1, double var2, boolean var4) {
      if (var0.isWater()) {
         return BlastTarget.Family.WATER;
      } else if (!var4) {
         return BlastTarget.Family.AIR;
      } else if (var2 > 0.0) {
         return BlastTarget.Family.SLAB;
      } else {
         return var1 ? BlastTarget.Family.SOIL : BlastTarget.Family.HARD;
      }
   }

   public static BlastTarget of(GroundMaterial var0, double var1, double var3) {
      return new BlastTarget(family(var0, BlastTarget.Matter.of(var0).loose, 0.0, CloudModel.digs(var1, var3)), var0, 0.0, 0.0, (Vec3)null, DOWN, false);
   }

   public static BlastTarget of(GroundMaterial var0, boolean var1, double var2, double var4) {
      return of(var0, var1, var2, var4, (Vec3)null, DOWN);
   }

   public static BlastTarget of(GroundMaterial var0, boolean var1, double var2, double var4, @Nullable Vec3 var6, Vec3 var7) {
      BlastTarget.Family var8 = family(var0, var1, var2, true);
      boolean var9 = var8 == BlastTarget.Family.SLAB;
      double var10 = var9 ? Math.sqrt(Math.max(0.0, var4 * var4 - var2 * var2)) : 0.0;
      return new BlastTarget(var8, var0, var9 ? var2 : 0.0, var10, var9 ? var6 : null, var9 ? var7.normalize() : DOWN, true);
   }

   @Nullable
   public Vec3 exit() {
      return this.face == null ? null : this.face.add(this.normal.scale(this.slab));
   }

   public void spall(double var1, int var3, DoubleSupplier var4, Ejecta.Pieces var5) {
      Vec3 var6 = this.exit();
      if (var6 != null && var3 > 0) {
         double var7 = this.plugSpeed(var1);
         double var9 = Math.toRadians(30.0);
         Vec3[] var11 = Ejecta.across(this.normal);

         for (int var12 = 0; var12 < var3; var12++) {
            double var13 = var4.getAsDouble() * Math.PI * 2.0;
            double var15 = var9 * Math.sqrt(var4.getAsDouble());
            double var17 = this.hole * Math.sqrt(var4.getAsDouble());
            Vec3 var19 = var11[0].scale(Math.cos(var13)).add(var11[1].scale(Math.sin(var13)));
            double var20 = var7 * (0.7 + 0.6 * var4.getAsDouble());
            var5.piece(
               var6.add(var19.scale(var17)).add(this.normal.scale(0.3)),
               this.normal.scale(Math.cos(var15) * var20).add(var19.scale(Math.sin(var15) * var20))
            );
         }
      }
   }

   public double volume(double var1) {
      return switch (this.family) {
         case SLAB -> Math.PI * this.hole * this.hole * this.slab;
         case SOIL, HARD -> CraterModel.chargeVolume(var1, this.material.soil());
         case WATER, AIR -> 0.0;
      };
   }

   public double plugSpeed(double var1) {
      double var3 = this.mass(var1);
      if (this.family == BlastTarget.Family.SLAB && !(var3 <= 0.0) && !(var1 <= 0.0)) {
         double var5 = var3 / var1;
         double var7 = 1.0 + 2.0 * var5;
         return 2440.0 / Math.sqrt((var7 * var7 * var7 + 1.0) / (6.0 * (1.0 + var5)) + var5);
      } else {
         return 0.0;
      }
   }

   public double dust(double var1) {
      return this.mass(var1) * this.matter().fines * (this.family == BlastTarget.Family.SLAB ? 0.3 : 1.0);
   }

   public double ballistic(double var1) {
      return this.mass(var1) * (1.0 - this.matter().fines);
   }

   public double clods(double var1) {
      return this.family == BlastTarget.Family.SOIL ? this.ballistic(var1) * this.matter().clods : this.ballistic(var1);
   }

   public double clodVolume(double var1) {
      return this.clods(var1) / this.matter().density;
   }

   public double mass(double var1) {
      return this.volume(var1) * this.matter().density;
   }

   public static enum Family {
      SOIL,
      HARD,
      SLAB,
      WATER,
      AIR;
   }

   public static enum Matter {
      DIRT(1600.0, 0.001, 2650.0, 0.5, 0.02, true, 0.6F, 0.53F, 0.45F),
      SAND(1600.0, 3.5E-4, 2650.0, 0.0, 0.02, true, 0.85F, 0.78F, 0.58F),
      SNOW(400.0, 0.001, 917.0, 0.0, 0.02, true, 0.95F, 0.95F, 0.97F),
      GRAVEL(1700.0, 0.01, 2650.0, 0.8, 0.02, true, 0.58F, 0.55F, 0.5F),
      CLAY(1900.0, 0.005, 2600.0, 0.5, 0.02, true, 0.7F, 0.52F, 0.42F),
      STONE(2500.0, 0.0, 2650.0, 1.0, 0.005, false, 0.72F, 0.71F, 0.68F),
      DEEPSLATE(2800.0, 0.0, 2800.0, 1.0, 0.005, false, 0.42F, 0.42F, 0.44F),
      BRICK(1900.0, 0.0, 2600.0, 1.0, 0.005, false, 0.66F, 0.6F, 0.55F),
      WOOD(500.0, 0.0, 500.0, 1.0, 0.02, false, 0.7F, 0.58F, 0.4F),
      WATER(1000.0, 0.0, 1000.0, 0.0, 0.0, false, 0.8F, 0.85F, 0.9F);

      public final double density;
      public final double grain;
      public final double grainDensity;
      public final double clods;
      public final double fines;
      public final boolean loose;
      public final float r;
      public final float g;
      public final float b;

      private Matter(double var3, double var5, double var7, double var9, double var11, boolean var13, float var14, float var15, float var16) {
         this.fines = var11;
         this.density = var3;
         this.grain = var5;
         this.grainDensity = var7;
         this.clods = var9;
         this.loose = var13;
         this.r = var14;
         this.g = var15;
         this.b = var16;
      }

      public double extinction() {
         return this.grain > 0.0 ? 6.0 / (2.0 * this.grainDensity * this.grain) : 0.0;
      }

      public static BlastTarget.Matter of(GroundMaterial var0) {
         return switch (var0) {
            case DIRT -> DIRT;
            case SAND -> SAND;
            case SNOW -> SNOW;
            case GRAVEL -> GRAVEL;
            case TERRACOTTA -> CLAY;
            case STONE -> STONE;
            case DEEPSLATE -> DEEPSLATE;
            case BRICK -> BRICK;
            case WOOD -> WOOD;
            case WATER -> WATER;
         };
      }
   }
}
