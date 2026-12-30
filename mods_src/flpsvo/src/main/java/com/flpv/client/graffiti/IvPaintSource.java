package com.flpv.client.graffiti;

import minecrafttransportsimulator.baseclasses.AnimationSwitchbox;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;

public final class IvPaintSource implements PaintSource {
   public final AEntityD_Definable<?> entity;

   public IvPaintSource(AEntityD_Definable<?> var1) {
      this.entity = var1;
   }

   @Override
   public Object identity() {
      return this.entity;
   }

   @Override
   public boolean valid() {
      return this.entity.isValid;
   }

   @Override
   public double x() {
      return this.entity.position.x;
   }

   @Override
   public double y() {
      return this.entity.position.y;
   }

   @Override
   public double z() {
      return this.entity.position.z;
   }

   @Override
   public PaintMesh mesh() {
      return PaintMesh.of(this.entity);
   }

   @Override
   public void pose(PaintObject var1, float var2) {
      boolean var3 = this.entity.requiresDeltaUpdates();
      if (var3) {
         var1.px = this.entity.prevPosition.x + (this.entity.position.x - this.entity.prevPosition.x) * var2;
         var1.py = this.entity.prevPosition.y + (this.entity.position.y - this.entity.prevPosition.y) * var2;
         var1.pz = this.entity.prevPosition.z + (this.entity.position.z - this.entity.prevPosition.z) * var2;
      } else {
         var1.px = this.entity.position.x;
         var1.py = this.entity.position.y;
         var1.pz = this.entity.position.z;
      }

      RotationMatrix var4 = new RotationMatrix();
      if (var3) {
         this.entity.getInterpolatedOrientation(var4, var2);
      } else {
         var4.set(this.entity.orientation);
      }

      Point3D var5 = var4.rotate(new Point3D(1.0, 0.0, 0.0));
      Point3D var6 = var4.rotate(new Point3D(0.0, 1.0, 0.0));
      Point3D var7 = var4.rotate(new Point3D(0.0, 0.0, 1.0));
      var1.ax[0] = var5.x;
      var1.ax[1] = var5.y;
      var1.ax[2] = var5.z;
      var1.ay[0] = var6.x;
      var1.ay[1] = var6.y;
      var1.ay[2] = var6.z;
      var1.az[0] = var7.x;
      var1.az[1] = var7.y;
      var1.az[2] = var7.z;
      var1.sx = this.entity.prevScale.x + (this.entity.scale.x - this.entity.prevScale.x) * var2;
      var1.sy = this.entity.prevScale.y + (this.entity.scale.y - this.entity.prevScale.y) * var2;
      var1.sz = this.entity.prevScale.z + (this.entity.scale.z - this.entity.prevScale.z) * var2;
      if (var1.sx == 0.0) {
         var1.sx = 1.0;
      }

      if (var1.sy == 0.0) {
         var1.sy = 1.0;
      }

      if (var1.sz == 0.0) {
         var1.sz = 1.0;
      }

      double[] var8 = var1.gm;

      for (int var9 = 0; var9 < var1.shown.length; var9++) {
         AnimationSwitchbox var10 = (AnimationSwitchbox)this.entity.animatedObjectSwitchboxes.get(var1.mesh.groupNames[var9]);
         if (var10 == null) {
            var1.shown[var9] = true;
            if (var1.groupMoves[var9]) {
               var1.identity(var9);
            }
         } else {
            boolean var11;
            try {
               var11 = var10.runSwitchbox(var2, false);
            } catch (RuntimeException var24) {
               var11 = true;
            }

            var1.shown[var9] = var11;
            if (var11) {
               TransformationMatrix var12 = var10.netMatrix;
               Point3D var13 = var12.transform(new Point3D(0.0, 0.0, 0.0));
               double var14 = var13.x;
               double var16 = var13.y;
               double var18 = var13.z;
               Point3D var20 = var12.transform(new Point3D(1.0, 0.0, 0.0));
               Point3D var21 = var12.transform(new Point3D(0.0, 1.0, 0.0));
               Point3D var22 = var12.transform(new Point3D(0.0, 0.0, 1.0));
               int var23 = var9 * 12;
               var8[var23] = var20.x - var14;
               var8[var23 + 1] = var20.y - var16;
               var8[var23 + 2] = var20.z - var18;
               var8[var23 + 3] = var21.x - var14;
               var8[var23 + 4] = var21.y - var16;
               var8[var23 + 5] = var21.z - var18;
               var8[var23 + 6] = var22.x - var14;
               var8[var23 + 7] = var22.y - var16;
               var8[var23 + 8] = var22.z - var18;
               var8[var23 + 9] = var14;
               var8[var23 + 10] = var16;
               var8[var23 + 11] = var18;
               var1.groupMoves[var9] = true;
            }
         }
      }
   }
}
