package com.flpv.compat.emf;

import net.minecraft.client.model.geom.ModelPart;

public final class EmfPose {
   public final float xRot;
   public final float yRot;
   public final float zRot;
   public final float x;
   public final float y;
   public final float z;
   public final float xScale;
   public final float yScale;
   public final float zScale;
   public final boolean visible;
   public final boolean skipDraw;
   public final boolean rotationOnly;
   public final float weight;
   public final boolean selfBlended;

   public EmfPose(ModelPart var1) {
      this(var1, false);
   }

   public EmfPose(ModelPart var1, boolean var2) {
      this.xRot = var1.xRot;
      this.yRot = var1.yRot;
      this.zRot = var1.zRot;
      this.x = var1.x;
      this.y = var1.y;
      this.z = var1.z;
      this.xScale = var1.xScale;
      this.yScale = var1.yScale;
      this.zScale = var1.zScale;
      this.visible = var1.visible;
      this.skipDraw = var1.skipDraw;
      this.rotationOnly = var2;
      this.weight = 1.0F;
      this.selfBlended = false;
   }

   private EmfPose(EmfPose var1, float var2) {
      this.xRot = var1.xRot;
      this.yRot = var1.yRot;
      this.zRot = var1.zRot;
      this.x = var1.x;
      this.y = var1.y;
      this.z = var1.z;
      this.xScale = var1.xScale;
      this.yScale = var1.yScale;
      this.zScale = var1.zScale;
      this.visible = var1.visible;
      this.skipDraw = var1.skipDraw;
      this.rotationOnly = var1.rotationOnly;
      this.weight = var2;
      this.selfBlended = true;
   }

   public EmfPose blended(float var1) {
      float var2 = Float.isFinite(var1) ? Math.max(0.0F, Math.min(1.0F, var1)) : 1.0F;
      return new EmfPose(this, var2);
   }

   public static void copy(ModelPart var0, ModelPart var1) {
      var1.xRot = var0.xRot;
      var1.yRot = var0.yRot;
      var1.zRot = var0.zRot;
      var1.x = var0.x;
      var1.y = var0.y;
      var1.z = var0.z;
      var1.xScale = var0.xScale;
      var1.yScale = var0.yScale;
      var1.zScale = var0.zScale;
      var1.visible = var0.visible;
      var1.skipDraw = var0.skipDraw;
   }

   public void apply(ModelPart var1) {
      if (this.weight < 1.0F) {
         this.applyWeighted(var1);
      } else {
         var1.xRot = this.xRot;
         var1.yRot = this.yRot;
         var1.zRot = this.zRot;
         if (!this.rotationOnly) {
            var1.x = this.x;
            var1.y = this.y;
            var1.z = this.z;
            var1.xScale = this.xScale;
            var1.yScale = this.yScale;
            var1.zScale = this.zScale;
            var1.visible = this.visible;
            var1.skipDraw = this.skipDraw;
         }
      }
   }

   public void applyRotation(ModelPart var1) {
      if (this.weight < 1.0F) {
         var1.xRot = lerpAngle(var1.xRot, this.xRot, this.weight);
         var1.yRot = lerpAngle(var1.yRot, this.yRot, this.weight);
         var1.zRot = lerpAngle(var1.zRot, this.zRot, this.weight);
      } else {
         var1.xRot = this.xRot;
         var1.yRot = this.yRot;
         var1.zRot = this.zRot;
      }
   }

   private void applyWeighted(ModelPart var1) {
      this.applyRotation(var1);
      if (!this.rotationOnly) {
         float var2 = this.weight;
         var1.x = var1.x + (this.x - var1.x) * var2;
         var1.y = var1.y + (this.y - var1.y) * var2;
         var1.z = var1.z + (this.z - var1.z) * var2;
         var1.xScale = var1.xScale + (this.xScale - var1.xScale) * var2;
         var1.yScale = var1.yScale + (this.yScale - var1.yScale) * var2;
         var1.zScale = var1.zScale + (this.zScale - var1.zScale) * var2;
         if (var2 >= 0.5F) {
            var1.visible = this.visible;
            var1.skipDraw = this.skipDraw;
         }
      }
   }

   static float lerpAngle(float var0, float var1, float var2) {
      float var3 = (var1 - var0 + (float) Math.PI) % (float) (Math.PI * 2);
      if (var3 < 0.0F) {
         var3 += (float) (Math.PI * 2);
      }

      return var0 + (var3 - (float) Math.PI) * var2;
   }
}
