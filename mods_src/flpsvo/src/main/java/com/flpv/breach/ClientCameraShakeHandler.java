package com.flpv.breach;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ClientCameraShakeHandler {
   private static final long MIN_TRIGGER_INTERVAL_MILLIS = 55L;
   private static float ticksRemaining;
   private static float durationTicks;
   private static float strength;
   private static float frequency;
   private static float rollWeight;
   private static float pitchWeight;
   private static long lastTriggerMillis;

   private ClientCameraShakeHandler() {
   }

   public static void shotgun(Vec3 var0, boolean var1, boolean var2) {
      if ((Boolean)BallisticBlockConfig.ENABLE_SHOTGUN_SHAKE.get()) {
         trigger(var0, 0.24F * (var2 ? 1.25F : 1.0F) * (var1 ? 0.45F : 1.0F), 0.75F, 1.0F, 2.2F, 0.8F);
      }
   }

   public static void heavyAutomatic(Vec3 var0, boolean var1) {
      if ((Boolean)BallisticBlockConfig.ENABLE_SHOTGUN_SHAKE.get()) {
         trigger(var0, 0.08F * (var1 ? 0.45F : 1.0F), 0.55F, 0.55F, 3.0F, 0.45F);
      }
   }

   public static void suppression(Vec3 var0, float var1, boolean var2) {
      if ((Boolean)BallisticBlockConfig.ENABLE_SUPPRESSION_SHAKE.get()) {
         trigger(var0, (var2 ? 0.28F : 0.12F) * Mth.clamp(var1, 0.0F, 1.0F), 0.9F, 0.85F, 3.8F, 0.7F);
      }
   }

   public static void breaching(Vec3 var0, boolean var1) {
      if ((Boolean)BallisticBlockConfig.ENABLE_BREACHING_SHAKE.get()) {
         trigger(var0, var1 ? 0.34F : 0.2F, 0.8F, 0.95F, 2.0F, var1 ? 1.1F : 0.85F);
      }
   }

   public static void closeImpact(Vec3 var0, boolean var1) {
      trigger(var0, var1 ? 0.16F : 0.075F, 0.5F, 0.6F, 2.6F, 0.55F);
   }

   public static void explosion(Vec3 var0) {
      if ((Boolean)BallisticBlockConfig.ENABLE_EXPLOSION_SHAKE.get()) {
         trigger(var0, 0.55F, 1.0F, 1.0F, 1.35F, 1.65F);
      }
   }

   public static void flashbang(Vec3 var0, float var1) {
      trigger(var0, 0.12F * Mth.clamp(var1, 0.12F, 1.0F), 0.36F, 0.42F, 2.6F, 0.7F);
   }

   public static void tick() {
      if (ticksRemaining > 0.0F) {
         ticksRemaining = Math.max(0.0F, ticksRemaining - 1.0F);
         if (ticksRemaining <= 0.0F) {
            strength = 0.0F;
         }
      }
   }

   public static ClientCameraShakeHandler.ShakeOffset offset(float var0) {
      if ((Boolean)BallisticBlockConfig.ENABLE_CAMERA_SHAKE.get() && !(ticksRemaining <= 0.0F) && !(strength <= 0.001F)) {
         float var1 = durationTicks - ticksRemaining + var0;
         float var2 = Mth.clamp(ticksRemaining / Math.max(1.0F, durationTicks), 0.0F, 1.0F);
         var2 *= var2;
         float var3 = var1 * frequency;
         float var4 = strength * var2;
         float var5 = Mth.clamp(Mth.sin(var3 * 1.17F) * var4 * rollWeight, -0.75F, 0.75F);
         float var6 = Mth.clamp(Mth.sin(var3 * 0.83F + 1.3F) * var4 * pitchWeight * 0.42F, -0.35F, 0.35F);
         return new ClientCameraShakeHandler.ShakeOffset(var6, var5);
      } else {
         return ClientCameraShakeHandler.ShakeOffset.NONE;
      }
   }

   public static void clear() {
      ticksRemaining = 0.0F;
      durationTicks = 0.0F;
      strength = 0.0F;
      frequency = 0.0F;
      rollWeight = 0.0F;
      pitchWeight = 0.0F;
      lastTriggerMillis = 0L;
   }

   private static void trigger(Vec3 var0, float var1, float var2, float var3, float var4, float var5) {
      if ((Boolean)BallisticBlockConfig.ENABLE_CAMERA_SHAKE.get() && !(var1 <= 0.0F)) {
         Minecraft var6 = Minecraft.getInstance();
         LocalPlayer var7 = var6.player;
         if (var7 != null) {
            long var8 = System.currentTimeMillis();
            if (var8 - lastTriggerMillis >= 55L || !(var1 < strength * 0.9F)) {
               double var10 = ((Integer)BallisticBlockConfig.CAMERA_SHAKE_MAX_DISTANCE.get()).intValue();
               double var12 = var7.getEyePosition().distanceTo(var0);
               if (!(var12 > var10)) {
                  float var14 = (float)(1.0 - Mth.clamp(var12 / var10, 0.0, 1.0));
                  float var15 = var1 * var14 * var14 * ((Double)BallisticBlockConfig.CAMERA_SHAKE_INTENSITY.get()).floatValue();
                  var15 = Mth.clamp(var15, 0.0F, 0.72F);
                  if (!(var15 <= 0.006F)) {
                     lastTriggerMillis = var8;
                     strength = Math.max(strength * 0.65F, var15);
                     durationTicks = Math.max(2.0F, ((Integer)BallisticBlockConfig.CAMERA_SHAKE_DURATION_TICKS.get()).intValue() * var5);
                     ticksRemaining = Math.max(ticksRemaining, durationTicks);
                     frequency = var4;
                     rollWeight = var2;
                     pitchWeight = var3;
                  }
               }
            }
         }
      }
   }

   public record ShakeOffset(float pitch, float roll) {
      static final ClientCameraShakeHandler.ShakeOffset NONE = new ClientCameraShakeHandler.ShakeOffset(0.0F, 0.0F);
   }
}
