package com.flpv.inbound.client.nuclear;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

public final class NukeArming {
   private static final int DELAY = 60;
   @Nullable
   private static Runnable pending;
   private static int left;

   private NukeArming() {
   }

   public static void toggle(Runnable var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (pending != null) {
         cancel();
         var1.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.6F));
      } else {
         pending = var0;
         left = 60;
         var1.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT, 0.5F));
      }
   }

   public static void cancel() {
      pending = null;
      left = 0;
   }

   public static boolean armed() {
      return pending != null;
   }

   public static double ticksLeft(float var0) {
      return Math.max(0.0F, left - var0);
   }

   public static void tick() {
      if (pending != null) {
         left--;
         if (left % 20 == 0 && left > 0) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT, 0.5F + (60 - left) / 120.0F));
         }

         if (left <= 0) {
            Runnable var0 = pending;
            pending = null;
            var0.run();
         }
      }
   }
}
