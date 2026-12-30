package com.flpv.client;

import com.flpv.FLPV;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLPaths;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class FLPVGunfireDefaults {
   private static final double TRACER_NIGHT = 1.5;
   private static final double TRACER_DAY = 1.0714285714285714;

   private FLPVGunfireDefaults() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent var0) {
      var0.enqueueWork(() -> {
         apply();
         dimMuzzle();
         fights();
         arma();
      });
   }

   static void arma() {
      if (ModList.get().isLoaded("senkosgunfirelight")) {
         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv_gunfire_light_arma_v1.done");
            if (Files.exists(var0)) {
               return;
            }

            Class var1 = Class.forName("com.senko.gunfirelight.GunfireConfig");
            String[][] var2 = new String[][]{
               {"MUZZLE_RADIUS", "4.0"},
               {"MUZZLE_INTENSITY", "1.2"},
               {"MUZZLE_SECONDS", "0.05"},
               {"FLASH_HIDER_INTENSITY", "0.2"},
               {"BULLET_RADIUS", "2.5"},
               {"MODEL_INTENSITY", "0.04"}
            };

            for (String[] var6 : var2) {
               DoubleValue var7 = (DoubleValue)var1.getField(var6[0]).get(null);
               var7.set(Double.parseDouble(var6[1]));
               var7.save();
            }

            Files.writeString(var0, "Illuminated Gunfire: Arma-like muzzle blink and dim bullets (FrontPunch, round 189). Delete this file to do it again.");
            FLPV.LOGGER.info("FrontPunch: gunfire light set like Arma (muzzle 4/1.2/0.05 s, bullets 2.5)");
         } catch (Throwable var8) {
            FLPV.LOGGER.warn("FrontPunch: could not set the Arma gunfire light", var8);
         }
      }
   }

   static void fights() {
      if (ModList.get().isLoaded("senkosgunfirelight")) {
         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv_gunfire_light_fights_v3.done");
            if (Files.exists(var0)) {
               return;
            }

            Class var1 = Class.forName("com.senko.gunfirelight.GunfireConfig");
            BooleanValue var2 = (BooleanValue)var1.getField("CONTACT_SHADOWS").get(null);
            IntValue var3 = (IntValue)var1.getField("LIGHTS_PER_TILE").get(null);
            var2.set(false);
            var2.save();
            if ((Integer)var3.get() > 12) {
               var3.set(12);
               var3.save();
            }

            Files.writeString(
               var0, "Illuminated Gunfire: contactShadows off, lightsPerTile at most 12 (FrontPunch, round 167c). Delete this file to do it again."
            );
            FLPV.LOGGER.info("FrontPunch: gunfire light contact shadows off, at most 12 lights per tile");
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("FrontPunch: could not lighten Illuminated Gunfire for fights", var4);
         }
      }
   }

   static void apply() {
      if (ModList.get().isLoaded("senkosgunfirelight")) {
         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv_gunfire_light_defaults_v1.done");
            if (Files.exists(var0)) {
               return;
            }

            Class var1 = Class.forName("com.senko.gunfirelight.GunfireConfig");
            DoubleValue var2 = (DoubleValue)var1.getField("MAX_DISTANCE").get(null);
            IntValue var3 = (IntValue)var1.getField("LIGHTS_PER_TILE").get(null);
            var2.set(96.0);
            var2.save();
            var3.set(16);
            var3.save();
            Files.writeString(var0, "Illuminated Gunfire: maxDistance 96, lightsPerTile 16 (FrontPunch, round 92). Delete this file to do it again.");
            FLPV.LOGGER.info("FrontPunch: gunfire light reach set to 96 blocks, 16 lights per tile");
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("FrontPunch: could not set the defaults of Illuminated Gunfire", var4);
         }
      }
   }

   static void dimMuzzle() {
      if (ModList.get().isLoaded("senkosgunfirelight")) {
         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv_gunfire_light_muzzle_v2.done");
            if (Files.exists(var0)) {
               return;
            }

            Class var1 = Class.forName("com.senko.gunfirelight.GunfireConfig");

            for (String var5 : new String[]{"MUZZLE_INTENSITY", "SUPPRESSED_INTENSITY", "FLASH_HIDER_INTENSITY"}) {
               DoubleValue var6 = (DoubleValue)var1.getField(var5).get(null);
               var6.set(Math.round((Double)var6.get() / 1.5 * 1000.0) / 1000.0);
               var6.save();
            }

            Files.writeString(var0, "Illuminated Gunfire: muzzle intensities divided by 1.5 (FrontPunch, round 92). Delete this file to do it again.");
            FLPV.LOGGER.info("FrontPunch: gunfire muzzle brightness divided by 1.5");
         } catch (Throwable var7) {
            FLPV.LOGGER.warn("FrontPunch: could not dim the muzzle light of Illuminated Gunfire", var7);
         }
      }
   }

   public static boolean aiming() {
      try {
         Minecraft var0 = Minecraft.getInstance();
         if (var0.player == null) {
            return false;
         } else {
            IClientPlayerGunOperator var1 = IClientPlayerGunOperator.fromLocalPlayer(var0.player);
            return var1 != null && var1.getClientAimingProgress(var0.getFrameTime()) > 0.15F;
         }
      } catch (Throwable var2) {
         return false;
      }
   }

   public static boolean ownShotWhileAiming(LivingEntity var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var0 != null && var0 == var1.player && aiming();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class Daylight {
      private static boolean day;
      private static boolean known;
      private static int tick;

      private Daylight() {
      }

      @SubscribeEvent
      public static void tick(ClientTickEvent var0) {
         if (var0.phase == Phase.END && ++tick % 40 == 0) {
            ClientLevel var1 = Minecraft.getInstance().level;
            if (var1 != null && ModList.get().isLoaded("senkosgunfirelight")) {
               try {
                  double var2 = var1.dimensionType().hasSkyLight() ? Mth.cos(var1.getSunAngle(1.0F)) : -1.0;
                  boolean var4 = day ? var2 > 0.05 : var2 > 0.2;
                  if (known && var4 == day) {
                     return;
                  }

                  known = true;
                  day = var4;
                  Class var5 = Class.forName("com.senko.gunfirelight.GunfireConfig");
                  DoubleValue var6 = (DoubleValue)var5.getField("BULLET_INTENSITY").get(null);
                  double var7 = day ? 1.0714285714285714 : 1.5;
                  if (Math.abs((Double)var6.get() - var7) > 0.001) {
                     var6.set(var7);
                     var6.save();
                  }
               } catch (Throwable var9) {
                  known = true;
               }
            }
         }
      }
   }
}
