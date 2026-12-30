package com.flpv.client.setup;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FirstSetup {
   private static Boolean done;
   private static int inWorld;

   private FirstSetup() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("first_setup.txt");
   }

   public static boolean done() {
      if (done == null) {
         done = Files.isRegularFile(file()) || Boolean.getBoolean("fpsvo.smoke") && !Boolean.getBoolean("fpsvo.smoke.setup");
      }

      return done;
   }

   static void markDone() {
      done = true;

      try {
         Files.createDirectories(file().getParent());
         Files.writeString(file(), "done " + LocalDateTime.now() + "\n");
      } catch (Exception var1) {
      }
   }

   public static void open() {
      Minecraft.getInstance().setScreen(new FirstSetupScreen(false));
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            AutoTune.tick();
            if (!done()) {
               if (++inWorld >= 40 && var1.screen == null && var1.getOverlay() == null) {
                  var1.setScreen(new FirstSetupScreen(true));
               }
            }
         } else {
            inWorld = 0;
         }
      }
   }
}
