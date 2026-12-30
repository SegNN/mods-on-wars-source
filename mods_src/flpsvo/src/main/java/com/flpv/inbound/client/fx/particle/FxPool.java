package com.flpv.inbound.client.fx.particle;

import com.flpv.inbound.client.fx.layer.FxFrame;
import com.flpv.inbound.client.fx.layer.FxQuads;
import java.util.Arrays;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import org.joml.FrustumIntersection;

public final class FxPool {
   public static final FxPool INSTANCE = new FxPool();
   final RandomSource random = RandomSource.create();
   private final FxParticle[] parts = new FxParticle[FxBudget.total()];
   private int count;
   private int settled;
   private final int[] live = new int[FxBudget.values().length];
   private final long[] refused = new long[FxBudget.values().length];
   private ClientLevel level;

   private FxPool() {
   }

   void spawn(Fx.Spec var1, ClientLevel var2, double var3, double var5, double var7, float var9, float var10) {
      int var11 = var1.budget.ordinal();
      if (this.live[var11] >= var1.budget.limit) {
         this.refused[var11]++;
      } else {
         FxParticle var12 = this.parts[this.count];
         if (var12 == null) {
            this.parts[this.count] = var12 = new FxParticle();
         }

         var12.init(var1, var3, var5, var7, var9, var10, this.random, var2);
         this.count++;
         this.live[var11]++;
      }
   }

   public void tick(ClientLevel var1) {
      if (var1 != this.level) {
         this.clear();
         this.level = var1;
      } else {
         int var2 = this.settled;

         for (int var3 = 0; var3 < var2; var3++) {
            this.parts[var3].tick(var1, this);
         }

         int var7 = 0;

         for (int var4 = 0; var4 < this.count; var4++) {
            FxParticle var5 = this.parts[var4];
            if (var5.dead) {
               this.live[var5.budget.ordinal()]--;
            } else {
               if (var7 != var4) {
                  this.parts[var4] = this.parts[var7];
                  this.parts[var7] = var5;
               }

               var7++;
            }
         }

         this.count = var7;
         this.settled = var7;
      }
   }

   public void collect(FxFrame var1, FxQuads var2, float var3) {
      FrustumIntersection var4 = var1.frustum;

      for (int var5 = 0; var5 < this.count; var5++) {
         FxParticle var6 = this.parts[var5];
         float var7 = (float)(var6.x - var1.cam.x);
         float var8 = (float)(var6.y - var1.cam.y);
         float var9 = (float)(var6.z - var1.cam.z);
         if (var4.testSphere(var7, var8, var9, (float)var6.reach())) {
            var6.emit(var1, var2, var3);
         }
      }
   }

   public void clear() {
      this.level = null;
      this.count = this.settled = 0;
      Arrays.fill(this.live, 0);
   }

   public int count() {
      return this.count;
   }

   public int live(FxBudget var1) {
      return this.live[var1.ordinal()];
   }

   public long refused(FxBudget var1) {
      return this.refused[var1.ordinal()];
   }

   public int near(double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15) {
      int var17 = 0;

      for (int var18 = 0; var18 < this.count; var18++) {
         FxParticle var19 = this.parts[var18];
         double var20 = var19.x - var1;
         double var22 = var19.y - var3;
         double var24 = var19.z - var5;
         double var26 = Math.sqrt(var20 * var20 + var22 * var22 + var24 * var24);
         if (var26 < var13 && var20 * var7 + var22 * var9 + var24 * var11 > var26 * var15) {
            var17++;
         }
      }

      return var17;
   }
}
