package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.item.FpvGogglesItem;
import com.fullfud.fullfud.core.DroneEntityIndex;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class FpvGogglesFeed {
   private static final double VIDEO_RANGE_BLOCKS = 600.0;
   private static final double VIDEO_FADE_START_BLOCKS = 500.0;
   private static final int SNOW_WIDTH = 360;
   private static final int SNOW_HEIGHT = 288;
   private static final long FIELD_NANOS = 20000000L;
   private static final long TEAR_NANOS = 350000000L;
   private static DynamicTexture snowTexture;
   private static ResourceLocation snowLocation;
   private static long lastFieldNanos;
   private static UUID lastFeedId;
   private static long lostFeedNanos;

   private FpvGogglesFeed() {
   }

   public static boolean wearingGoggles(Minecraft minecraft) {
      return minecraft.player != null && minecraft.player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof FpvGogglesItem;
   }

   private static Optional<UUID> boundDroneId(Minecraft minecraft) {
      if (!wearingGoggles(minecraft)) {
         return Optional.empty();
      } else {
         ItemStack head = minecraft.player.getItemBySlot(EquipmentSlot.HEAD);
         return FpvGogglesItem.getLinked(head);
      }
   }

   public static boolean transmits(FpvDroneEntity drone) {
      return drone != null && !drone.isRemoved() && drone.isAlive() && drone.hasBattery() && drone.getBatteryTicks() > 0;
   }

   public static boolean receives(Minecraft minecraft, FpvDroneEntity drone) {
      return transmits(drone) && boundDroneId(minecraft).filter(drone.getUUID()::equals).isPresent() && videoQuality(minecraft, drone) > 0.0F;
   }

   public static FpvDroneEntity boundDrone(Minecraft minecraft) {
      Optional<UUID> id = boundDroneId(minecraft);
      if (!id.isEmpty() && minecraft.level != null) {
         for (Entity entity : DroneEntityIndex.fpvs(minecraft.level)) {
            if (entity instanceof FpvDroneEntity drone && id.get().equals(drone.getUUID())) {
               return receives(minecraft, drone) ? drone : null;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static float videoQuality(Minecraft minecraft, FpvDroneEntity drone) {
      if (minecraft.player != null && drone != null) {
         if (minecraft.player.getUUID().equals(drone.getControllerId()) && drone.isRemoteControlActiveSynced()) {
            return drone.getSignalQuality();
         } else {
            double scale = Math.max(0.1, drone.getSignalRangeScale());
            double distance = Math.sqrt(drone.distanceToSqr(minecraft.player));
            double max = 600.0 * scale;
            double fade = 500.0 * scale;
            if (distance > max) {
               return 0.0F;
            } else {
               return distance > fade ? (float)(0.5 * (1.0 - (distance - fade) / (max - fade))) : (float)(1.0 - distance / fade * 0.5);
            }
         }
      } else {
         return 0.0F;
      }
   }

   static void trackFeed(FpvDroneEntity feed) {
      if (feed != null) {
         lastFeedId = feed.getUUID();
         lostFeedNanos = 0L;
      } else if (lastFeedId != null) {
         lastFeedId = null;
         lostFeedNanos = System.nanoTime();
      }
   }

   static void renderSnow(GuiGraphics graphics, Minecraft minecraft) {
      ensureTexture(minecraft);
      if (snowTexture != null) {
         long now = System.nanoTime();
         float tear = lostFeedNanos == 0L ? 0.0F : 1.0F - Mth.clamp((float)(now - lostFeedNanos) / 3.5E8F, 0.0F, 1.0F);
         if (now - lastFieldNanos >= 20000000L) {
            lastFieldNanos = now;
            fillSnow(snowTexture.getPixels(), tear);
            snowTexture.upload();
         }

         int width = graphics.guiWidth();
         int height = graphics.guiHeight();
         graphics.blit(snowLocation, 0, 0, width, height, 0.0F, 0.0F, 360, 288, 360, 288);
      }
   }

   private static void fillSnow(NativeImage image, float tear) {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      int tearBand = random.nextInt(288);

      for (int y = 0; y < 288; y++) {
         float lineGain = 0.82F + 0.18F * random.nextFloat();
         boolean torn = tear > 0.0F && Math.abs(y - tearBand) < 40.0F * tear + random.nextInt(6);
         int tornLevel = random.nextBoolean() ? 18 : 235;
         float previous = random.nextFloat();

         for (int x = 0; x < 360; x++) {
            float raw = random.nextFloat();
            float smeared = previous * 0.35F + raw * 0.65F;
            previous = raw;
            int level = Mth.clamp((int)(smeared * smeared * 255.0F * lineGain + 20.0F), 0, 255);
            if (torn) {
               level = (level + tornLevel * 2) / 3;
            }

            image.setPixelRGBA(x, y, 0xFF000000 | level << 16 | level << 8 | level);
         }
      }
   }

   private static void ensureTexture(Minecraft minecraft) {
      if (snowTexture == null) {
         snowTexture = new DynamicTexture(360, 288, false);
         snowLocation = minecraft.getTextureManager().register("fullfud_goggles_snow", snowTexture);
      }
   }
}
