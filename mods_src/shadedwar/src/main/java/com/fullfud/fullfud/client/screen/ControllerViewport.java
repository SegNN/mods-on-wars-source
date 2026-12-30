package com.fullfud.fullfud.client.screen;

public record ControllerViewport(int width, int height, float scale) {
   public static ControllerViewport fit(int width, int height) {
      float scale = Math.min(1.0F, Math.min(width / 400.0F, height / 320.0F));
      return new ControllerViewport((int)Math.ceil(width / scale), (int)Math.ceil(height / scale), scale);
   }

   public double pointer(double coordinate) {
      return coordinate / this.scale;
   }
}
