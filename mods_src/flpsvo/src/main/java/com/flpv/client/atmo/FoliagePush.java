package com.flpv.client.atmo;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FoliagePush {
   public static final ResourceLocation ID = new ResourceLocation("flpv", "foliage_push");
   private static final int N = 128;
   private static final double REACH = 30.0;
   private static DynamicTexture texture;
   private static final float[] STRENGTH = new float[16384];
   private static boolean dirty;
   private static int ticks;
   private static int pressedBy;

   private FoliagePush() {
   }

   public static String debug() {
      return "texture " + (texture != null) + " ticks " + ticks + " entities " + pressedBy;
   }

   public static int pressedCells() {
      int var0 = 0;

      for (float var4 : STRENGTH) {
         if (var4 > 0.0F) {
            var0++;
         }
      }

      return var0;
   }

   public static void register() {
      if (texture == null) {
         try {
            texture = new DynamicTexture(128, 128, true);
            NativeImage var0 = texture.getPixels();
            if (var0 != null) {
               var0.fillRect(0, 0, 128, 128, 32896);
            }

            texture.upload();
            Minecraft.getInstance().getTextureManager().register(ID, texture);
         } catch (Throwable var1) {
            FLPV.LOGGER.warn("[FLPV] foliage push texture: {}", var1.toString());
            texture = null;
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (texture == null) {
            register();
            if (texture == null) {
               return;
            }
         }

         if (var1.level != null && var1.player != null && !var1.isPaused() && FLPVShaderPack.running()) {
            NativeImage var2 = texture.getPixels();
            if (var2 != null) {
               ticks++;

               for (int var3 = 0; var3 < STRENGTH.length; var3++) {
                  float var4 = STRENGTH[var3];
                  if (!(var4 <= 0.0F)) {
                     var4 = var4 < 0.03F ? 0.0F : var4 * 0.9F;
                     STRENGTH[var3] = var4;
                     int var5 = var3 % 128;
                     int var6 = var3 / 128;
                     int var7 = var2.getPixelRGBA(var5, var6);
                     var2.setPixelRGBA(var5, var6, var7 & -16711681 | Math.round(var4 * 255.0F) << 16);
                     dirty = true;
                  }
               }

               Vec3 var8 = var1.gameRenderer.getMainCamera().getPosition();
               int var10 = 0;

               for (Entity var12 : var1.level.entitiesForRendering()) {
                  if (var10 >= 64) {
                     break;
                  }

                  if (!var12.isSpectator() && !var12.isPassenger() && !(var12.distanceToSqr(var8) > 900.0)) {
                     boolean var13 = var12 instanceof LivingEntity;
                     if ((var13 || !(var12.getBbWidth() < 1.2F)) && (!var13 || !var12.isInvisible())) {
                        var10++;
                        press(var2, var12);
                     }
                  }
               }

               pressedBy = var10;
               if (dirty) {
                  texture.upload();
                  dirty = false;
               }
            }
         }
      }
   }

   private static void press(NativeImage var0, Entity var1) {
      double var2 = var1.getBbWidth() * 0.5 + 0.35;
      double var4 = var1.getX();
      double var6 = var1.getZ();
      Vec3 var8 = var1.getDeltaMovement();
      double var9 = Math.hypot(var8.x, var8.z);
      double var11 = var9 > 0.001 ? var8.x / var9 : 0.0;
      double var13 = var9 > 0.001 ? var8.z / var9 : 0.0;
      int var15 = Math.floorMod((int)Math.floor(var1.getY()), 256);
      int var16 = (int)Math.floor((var4 - var2) * 2.0);
      int var17 = (int)Math.floor((var4 + var2) * 2.0);
      int var18 = (int)Math.floor((var6 - var2) * 2.0);
      int var19 = (int)Math.floor((var6 + var2) * 2.0);

      for (int var20 = var16; var20 <= var17; var20++) {
         for (int var21 = var18; var21 <= var19; var21++) {
            double var22 = (var20 + 0.5) / 2.0;
            double var24 = (var21 + 0.5) / 2.0;
            double var26 = var22 - var4;
            double var28 = var24 - var6;
            double var30 = Math.hypot(var26, var28);
            if (!(var30 > var2)) {
               double var32 = 1.0 - var30 / var2 * (var30 / var2);
               double var34 = var30 > 0.05 ? var26 / var30 : var11;
               double var36 = var30 > 0.05 ? var28 / var30 : var13;
               double var38 = var34 + var11 * Math.min(1.0, var9 * 4.0);
               double var40 = var36 + var13 * Math.min(1.0, var9 * 4.0);
               double var42 = Math.hypot(var38, var40);
               if (!(var42 < 0.001)) {
                  var38 /= var42;
                  var40 /= var42;
                  int var44 = Math.floorMod(var20, 128);
                  int var45 = Math.floorMod(var21, 128);
                  int var46 = var45 * 128 + var44;
                  if (!(var32 <= STRENGTH[var46])) {
                     STRENGTH[var46] = (float)var32;
                     int var47 = (int)Math.round((var38 * 0.5 + 0.5) * 255.0);
                     int var48 = (int)Math.round((var40 * 0.5 + 0.5) * 255.0);
                     int var49 = (int)Math.round(var32 * 255.0);
                     var0.setPixelRGBA(var44, var45, var15 << 24 | var49 << 16 | var48 << 8 | var47);
                     dirty = true;
                  }
               }
            }
         }
      }
   }
}
