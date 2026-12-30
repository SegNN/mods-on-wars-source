package com.flpv.client.graffiti;

import com.flpv.FLPV;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.entity.Entity;

public final class IvfPaintSource implements PaintSource {
   private static Method KEY;
   private static Method GROUPS;
   private static Method POSE;
   private static boolean looked;
   private final Entity entity;
   private final double[] last = new double[12];
   private boolean posed;

   private static synchronized boolean api() {
      if (!looked) {
         looked = true;

         try {
            Class var0 = Class.forName("ivf.forge.client.PaintGeometryApi");
            KEY = var0.getMethod("key", Entity.class);
            GROUPS = var0.getMethod("groups", Entity.class);
            POSE = var0.getMethod("pose", Entity.class, float.class);
         } catch (Throwable var1) {
            KEY = null;
            FLPV.LOGGER.info("Paint: this IVF has no PaintGeometryApi, its vehicles are not drawn on");
         }
      }

      return KEY != null;
   }

   public static boolean isIvf(Entity var0) {
      return var0 != null && var0.getClass().getName().startsWith("ivf.");
   }

   public static IvfPaintSource of(Entity var0) {
      if (isIvf(var0) && api()) {
         try {
            return KEY.invoke(null, var0) == null ? null : new IvfPaintSource(var0);
         } catch (Throwable var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   private IvfPaintSource(Entity var1) {
      this.entity = var1;
   }

   @Override
   public Object identity() {
      return this.entity;
   }

   @Override
   public boolean valid() {
      return this.entity.isAlive() && !this.entity.isRemoved();
   }

   @Override
   public double x() {
      return this.entity.getX();
   }

   @Override
   public double y() {
      return this.entity.getY();
   }

   @Override
   public double z() {
      return this.entity.getZ();
   }

   @Override
   public PaintMesh mesh() {
      try {
         String var1 = (String)KEY.invoke(null, this.entity);
         return var1 == null ? null : PaintMesh.ofTriangles("ivf|" + var1, () -> {
            ArrayList<String> var1x = new ArrayList<>();
            ArrayList<float[]> var2x = new ArrayList<>();

            try {
               for (Object[] var4 : (List<Object[]>)GROUPS.invoke(null, this.entity)) {
                  var1x.add((String)var4[0]);
                  var2x.add((float[])var4[1]);
               }
            } catch (ReflectiveOperationException var5) {
               throw new IllegalStateException(var5);
            }

            return new PaintMesh.Triangles(var1x, var2x);
         });
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("Paint: the IVF hull of {} cannot be read", this.entity, var2);
         return null;
      }
   }

   @Override
   public void pose(PaintObject var1, float var2) {
      double[] var3 = null;

      try {
         var3 = (double[])POSE.invoke(null, this.entity, var2);
      } catch (Throwable var5) {
      }

      if (var3 != null && var3.length >= 12) {
         System.arraycopy(var3, 0, this.last, 0, 12);
         this.posed = true;
      } else if (!this.posed) {
         this.last[0] = this.entity.getX();
         this.last[1] = this.entity.getY();
         this.last[2] = this.entity.getZ();
         this.last[3] = 1.0;
         this.last[7] = 1.0;
         this.last[11] = 1.0;
      }

      var1.px = this.last[0];
      var1.py = this.last[1];
      var1.pz = this.last[2];

      for (int var4 = 0; var4 < 3; var4++) {
         var1.ax[var4] = this.last[3 + var4];
         var1.ay[var4] = this.last[6 + var4];
         var1.az[var4] = this.last[9 + var4];
      }

      var1.sx = var1.sy = var1.sz = 1.0;
      Arrays.fill(var1.shown, true);
   }
}
