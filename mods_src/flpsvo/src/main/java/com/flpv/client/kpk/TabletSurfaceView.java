package com.flpv.client.kpk;

import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;

public record TabletSurfaceView(Matrix4f glass, Matrix4f projection, int width, int height, TabletSurfaceView rest) {
   public TabletSurfaceView(Matrix4f var1, Matrix4f var2, int var3, int var4) {
      this(var1, var2, var3, var4, null);
   }

   public static TabletSurfaceView fullscreen(int var0, int var1) {
      return rectangle(0.0F, 0.0F, var0, var1, var0, var1);
   }

   public TabletSurfaceView expandToFullscreen(float var1) {
      if (var1 <= 0.0F) {
         return this;
      } else if (var1 >= 1.0F) {
         return fullscreen(this.width, this.height);
      } else {
         Vector2f var2 = this.project(0.0, 0.0);
         Vector2f var3 = this.project(800.0, 528.0);
         return rectangle(
            var2.x * (1.0F - var1),
            var2.y * (1.0F - var1),
            var3.x + (this.width - var3.x) * var1,
            var3.y + (this.height - var3.y) * var1,
            this.width,
            this.height
         );
      }
   }

   private static TabletSurfaceView rectangle(float var0, float var1, float var2, float var3, int var4, int var5) {
      Matrix4f var6 = new Matrix4f().translate(var0, var1, 0.0F).scale((var2 - var0) / 15.65F, -(var3 - var1) / 9.5F, 1.0F).translate(7.825F, -10.45F, 0.0F);
      return new TabletSurfaceView(var6, new Matrix4f().setOrtho(0.0F, var4, var5, 0.0F, -1000.0F, 1000.0F), var4, var5);
   }

   public Vector2f project(double var1, double var3) {
      float var5 = -7.825F + (float)var1 * 15.65F / 800.0F;
      float var6 = 10.45F - (float)var3 * 9.5F / 528.0F;
      Vector4f var7 = new Matrix4f(this.projection).mul(this.glass).transform(new Vector4f(var5, var6, 0.355F, 1.0F));
      return new Vector2f((var7.x / var7.w + 1.0F) * this.width / 2.0F, (1.0F - var7.y / var7.w) * this.height / 2.0F);
   }

   public float scaleX() {
      return this.rest != null ? this.rest.scaleX() : this.project(0.0, 60.0).distance(this.project(800.0, 60.0)) / 800.0F;
   }

   public float scaleY() {
      return this.rest != null ? this.rest.scaleY() : this.project(400.0, 0.0).distance(this.project(400.0, 528.0)) / 528.0F;
   }

   public float snappedX(float var1, float var2) {
      return var1 + (Math.round(this.project(var1, var2).x) - this.project(var1, var2).x) / this.scaleX();
   }

   public float snappedY(float var1, float var2) {
      return var2 + (Math.round(this.project(var1, var2).y) - this.project(var1, var2).y) / this.scaleY();
   }
}
