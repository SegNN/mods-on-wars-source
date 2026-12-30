package com.flpv.client.sound;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.client.event.sound.PlayStreamingSourceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class DeadSilence {
   private static final int LAST = 512;
   private static final Set<Integer> HEART = ConcurrentHashMap.newKeySet();
   private static volatile boolean on;
   private static volatile float ceiling = 1.0F;

   private DeadSilence() {
   }

   public static boolean active() {
      return on;
   }

   public static boolean heart(int var0) {
      return HEART.contains(var0);
   }

   public static void hold(float var0) {
      on = true;
      ceiling = Mth.clamp(var0 * var0, 0.0F, 1.0F);
      sweep();
   }

   public static void end() {
      if (on) {
         on = false;
         ceiling = 1.0F;
         HEART.clear();
         sweep();
      }
   }

   private static void sweep() {
      try {
         if (ALC10.alcGetCurrentContext() == 0L) {
            return;
         }

         for (int var0 = 1; var0 <= 512; var0++) {
            if (!HEART.contains(var0) && AL10.alIsSource(var0)) {
               AL10.alSourcef(var0, 4110, ceiling);
            }
         }

         AL10.alGetError();
      } catch (Throwable var1) {
      }
   }

   @SubscribeEvent
   public static void onSource(PlaySoundSourceEvent var0) {
      if (on) {
         start(var0.getSound().getLocation().getPath(), var0.getChannel().source);
      }
   }

   @SubscribeEvent
   public static void onStream(PlayStreamingSourceEvent var0) {
      if (on) {
         start(var0.getSound().getLocation().getPath(), var0.getChannel().source);
      }
   }

   private static void start(String var0, int var1) {
      boolean var2 = var0.equals("blastfx.heartbeat");
      if (var2) {
         HEART.add(var1);
      } else {
         HEART.remove(var1);
      }

      AL10.alSourcef(var1, 4110, var2 ? 1.0F : ceiling);
   }
}
