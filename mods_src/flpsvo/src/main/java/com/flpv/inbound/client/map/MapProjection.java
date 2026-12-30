package com.flpv.inbound.client.map;

import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.Vec3;

public record MapProjection(double ox, double oy, double cx, double cz, double k) {
   private static final int GRID_MIN_PX = 40;
   private static final double[] GRID_STEPS = new double[]{10.0, 20.0, 50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0, 10000.0};

   public int x(double var1) {
      return (int)Math.round(this.ox + (var1 - this.cx) * this.k);
   }

   public int y(double var1) {
      return (int)Math.round(this.oy + (var1 - this.cz) * this.k);
   }

   public int[] at(Vec3 var1) {
      return this.at(var1.x, var1.z);
   }

   public int[] at(double var1, double var3) {
      return new int[]{this.x(var1), this.y(var3)};
   }

   public double worldX(double var1) {
      return this.cx + (var1 - this.ox) / this.k;
   }

   public double worldZ(double var1) {
      return this.cz + (var1 - this.oy) / this.k;
   }

   public void drawGrid(GuiGraphics var1, Font var2, int var3, int var4, int var5, int var6, int var7, int var8) {
      double var9 = GRID_STEPS[GRID_STEPS.length - 1];

      for (double var14 : GRID_STEPS) {
         if (var14 * this.k >= 40.0) {
            var9 = var14;
            break;
         }
      }

      for (double var16 = Math.floor(this.worldX(var3) / var9) * var9; var16 <= this.worldX(var5); var16 += var9) {
         int var19 = this.x(var16);
         var1.fill(var19, var4, var19 + 1, var6, var7);
      }

      for (double var17 = Math.floor(this.worldZ(var4) / var9) * var9; var17 <= this.worldZ(var6); var17 += var9) {
         int var20 = this.y(var17);
         var1.fill(var3, var20, var5, var20 + 1, var7);
      }

      MutableComponent var18 = Component.translatable("inbound.map.grid", new Object[]{String.format(Locale.ROOT, "%.0f", var9)});
      var1.drawString(var2, var18, var3 + 8, var6 - 14, var8);
   }
}
