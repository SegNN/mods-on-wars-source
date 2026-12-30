package com.flpv.client;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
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
public final class FLPVParCoolCompat {
   private FLPVParCoolCompat() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent var0) {
      var0.enqueueWork(FLPVParCoolCompat::moveKeys);
      var0.enqueueWork(FLPVParCoolCompat::round63);
   }

   static void round63() {
      if (ModList.get().isLoaded("tacz")) {
         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv_tacz_crawl_toggle_v63.done");
            if (Files.exists(var0)) {
               return;
            }

            Class var1 = Class.forName("com.tacz.guns.config.client.KeyConfig");
            BooleanValue var2 = (BooleanValue)var1.getField("HOLD_TO_CRAWL").get(null);
            if (var2 != null && Boolean.TRUE.equals(var2.get())) {
               var2.set(false);
               var2.save();
               FLPV.LOGGER.info("FrontPunch: the crawl of TaCZ is a switch now (HoldToCrawl = false)");
            }

            Files.writeString(var0, "TaCZ crawl switched from hold to toggle (FrontPunch, round 63). Delete this file to do it again.");
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("FrontPunch: could not switch the crawl of TaCZ to a toggle (round 63)", var3);
         }
      }
   }

   static void round24() {
      if (ModList.get().isLoaded("parcool")) {
         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv_parcool_keys_v24.done");
            if (Files.exists(var0)) {
               return;
            }

            Minecraft var1 = Minecraft.getInstance();
            if (var1.options == null) {
               return;
            }

            for (KeyMapping var5 : var1.options.keyMappings) {
               if (var5.getName().equals("key.parcool.crawl") && var5.getKey().getType() == Type.KEYSYM && var5.getKey().getValue() == 67) {
                  var5.setKey(InputConstants.UNKNOWN);
                  KeyMapping.resetMapping();
                  var1.options.save();
                  FLPV.LOGGER.info("FrontPunch: ParCool crawl key is unbound again (C is the crawl of TaCZ)");
               }
            }

            hideParCoolStamina();
            switchOffFastRunAnimation();
            Files.writeString(
               var0,
               "ParCool crawl key unbound, its stamina bar hidden, the lean animation of the fast run off (FrontPunch, round 24). Delete this file to do it again."
            );
         } catch (Throwable var6) {
            FLPV.LOGGER.warn("FrontPunch: could not set up the ParCool keys (round 24)", var6);
         }
      }
   }

   static void round25() {
      if (ModList.get().isLoaded("parcool")) {
         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv_parcool_animations_v25.done");
            if (Files.exists(var0)) {
               return;
            }

            Class var1 = Class.forName("com.alrex.parcool.client.animation.system.config.AnimationSystemConfig");
            Object var2 = var1.getMethod("getInstance").invoke(null);
            if (var2 == null) {
               return;
            }

            Map<?, ?> var3 = (Map<?, ?>)var1.getMethod("getAnimationAvailabilities").invoke(var2);
            Set<String> var4 = Set.of("parcool:hang_on", "parcool:climb_up", "parcool:hang_down", "parcool:wall_jump", "parcool:vault");
            int var5 = 0;

            for (BooleanValue var7 : (java.util.Collection<BooleanValue>)var3.values()) {
               List var8 = var7.getPath();
               if (!var8.isEmpty()) {
                  boolean var9 = var4.contains(var8.get(var8.size() - 1));
                  if ((Boolean)var7.get() != var9) {
                     var7.set(var9);
                     var7.save();
                     var5++;
                  }
               }
            }

            Files.writeString(
               var0,
               "ParCool animations: only hang on, climb up, wall jump and vault stay on (FrontPunch, round 25): "
                  + var5
                  + " changed. Delete this file to do it again."
            );
            FLPV.LOGGER.info("FrontPunch: ParCool animations switched off except the hang, the climb up, the wall jump and the vault ({} changed)", var5);
         } catch (Throwable var10) {
            FLPV.LOGGER.warn("FrontPunch: could not set up the ParCool animations (round 25)", var10);
         }
      }
   }

   private static void switchOffFastRunAnimation() throws Exception {
      Class var0 = Class.forName("com.alrex.parcool.client.animation.system.config.AnimationSystemConfig");
      Object var1 = var0.getMethod("getInstance").invoke(null);
      if (var1 != null) {
         Map<?, ?> var2 = (Map<?, ?>)var0.getMethod("getAnimationAvailabilities").invoke(var1);

         for (BooleanValue var4 : (java.util.Collection<BooleanValue>)var2.values()) {
            List var5 = var4.getPath();
            if (!var5.isEmpty() && ((String)var5.get(var5.size() - 1)).equals("parcool:fast_run")) {
               var4.set(false);
               var4.save();
            }
         }
      }
   }

   private static void hideParCoolStamina() throws Exception {
      Class var0 = Class.forName("com.alrex.parcool.ParCool");
      Object var1 = var0.getMethod("getConfig").invoke(null);
      Object var2 = var1.getClass().getMethod("client").invoke(var1);
      Object var3 = var2.getClass().getField("staminaHud").get(var2);
      EnumValue var4 = (EnumValue)var3.getClass().getMethod("type").invoke(var3);
      Enum var5 = Enum.valueOf((Class<Enum>)var4.get().getClass(), "Hide");
      var4.set(var5);
      var4.save();
   }

   private static void moveKeys() {
      if (ModList.get().isLoaded("parcool")) {
         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv_parcool_keys.done");
            if (Files.exists(var0)) {
               return;
            }

            Minecraft var1 = Minecraft.getInstance();
            if (var1.options == null) {
               return;
            }

            int var2 = 0;

            for (KeyMapping var6 : var1.options.keyMappings) {
               String var7 = var6.getName();
               int var8 = var6.getKey().getValue();
               if ((var7.equals("key.parcool.crawl") || var7.equals("key.parcool.hide_in_block")) && var8 == 67) {
                  var6.setKey(InputConstants.UNKNOWN);
                  var2++;
               } else if ((var7.equals("key.parcool.dodge") || var7.equals("key.parcool.breakfall") || var7.equals("key.parcool.horizontal_wall_run"))
                  && var8 == 82) {
                  var6.setKey(Type.KEYSYM.getOrCreate(342));
                  var2++;
               } else if ((var7.equals("key.parcool.hang") || var7.equals("key.parcool.slide_down")) && var6.getKey().getType() == Type.MOUSE && var8 == 1) {
                  var6.setKey(Type.KEYSYM.getOrCreate(342));
                  var2++;
               }
            }

            if (var2 > 0) {
               KeyMapping.resetMapping();
               var1.options.save();
            }

            Files.writeString(
               var0,
               "ParCool keys were moved once by FrontPunch (crawl, hide in block: unbound; dodge, breakfall, wall run: left Alt). Delete this file to do it again.\n"
            );
            FLPV.LOGGER.info("FrontPunch: {} ParCool keys moved away from the keys of TaCZ", var2);
         } catch (Throwable var9) {
            FLPV.LOGGER.warn("FrontPunch: could not move the ParCool keys", var9);
         }
      }
   }

   static void round108() {
      if (ModList.get().isLoaded("parcool")) {
         try {
            Minecraft var0 = Minecraft.getInstance();
            if (var0.options == null) {
               return;
            }

            for (KeyMapping var4 : var0.options.keyMappings) {
               if (var4.getName().equals("key.parcool.open_setting_skilltree") && !var4.isUnbound()) {
                  var4.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.UNKNOWN);
                  KeyMapping.resetMapping();
                  var0.options.save();
                  FLPV.LOGGER.info("FrontPunch: ParCool Alt+P (settings / skill tree) is unbound");
               }
            }
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("FrontPunch: could not unbind the ParCool skill tree key (round 108)", var5);
         }
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class FirstTick {
      private static boolean ran;

      @SubscribeEvent
      public static void tick(ClientTickEvent var0) {
         if (!ran) {
            ran = true;
            FLPVParCoolCompat.round24();
            FLPVParCoolCompat.round25();
            FLPVParCoolCompat.round108();
         }
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class NoSkillScreens {
      @SubscribeEvent
      public static void opening(Opening var0) {
         Screen var1 = var0.getNewScreen();
         if (var1 != null) {
            String var2 = var1.getClass().getName();
            if (var2.equals("com.alrex.parcool.client.gui.screen.ParCoolSkillTreeScreen")
               || var2.equals("com.alrex.parcool.client.gui.screen.ParCoolSettingScreen")) {
               var0.setCanceled(true);
            }
         }
      }
   }
}
