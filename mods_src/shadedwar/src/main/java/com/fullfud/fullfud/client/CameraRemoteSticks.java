package com.fullfud.fullfud.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class CameraRemoteSticks {
   private static final float SPRING_TICKS = 1.5F;
   public static volatile float[] devOverride;
   private static final float[] shown = new float[4];
   private static long lastNanos;
   private static boolean firstPerson;

   private CameraRemoteSticks() {
   }

   static void beginFirstPerson() {
      firstPerson = true;
      update();
   }

   static void endFirstPerson() {
      firstPerson = false;
   }

   public static float[] current() {
      return firstPerson ? shown : new float[4];
   }

   private static void update() {
      long now = System.nanoTime();
      float ticks = lastNanos == 0L ? 1.0F : Math.min(5.0F, (float)(now - lastNanos) / 5.0E7F);
      lastNanos = now;
      float[] target = target();
      float keep = (float)Math.exp(-ticks / 1.5F);

      for (int i = 0; i < 4; i++) {
         shown[i] = target[i] + (shown[i] - target[i]) * keep;
      }
   }

   private static float[] target() {
      float[] dev = devOverride;
      if (dev != null) {
         return dev;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc.screen != null) {
            return new float[4];
         } else {
            long window = mc.getWindow().getWindow();
            return new float[]{
               key(window, 69) - key(window, 81),
               key(window, mc.options.keyJump) - key(window, mc.options.keyShift),
               key(window, mc.options.keyRight) - key(window, mc.options.keyLeft),
               key(window, mc.options.keyUp) - key(window, mc.options.keyDown)
            };
         }
      }
   }

   private static float key(long window, int key) {
      return InputConstants.isKeyDown(window, key) ? 1.0F : 0.0F;
   }

   private static float key(long window, KeyMapping mapping) {
      Key key = mapping.getKey();
      return key.getType() == Type.KEYSYM && InputConstants.isKeyDown(window, key.getValue()) ? 1.0F : 0.0F;
   }
}
