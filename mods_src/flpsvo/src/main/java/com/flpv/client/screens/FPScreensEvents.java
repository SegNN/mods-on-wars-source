package com.flpv.client.screens;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.client.event.ScreenEvent.Render.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FPScreensEvents {
   private static final Logger LOG = LoggerFactory.getLogger("FLPV/Screens");
   public static final boolean OFF = Boolean.getBoolean("flpv.vanillaScreens");
   private static Field disconnectReason;
   private static Field disconnectParent;
   private static boolean fieldsTried;
   private static boolean darkChecked;

   private FPScreensEvents() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onOpening(Opening var0) {
      if (!OFF) {
         if (!darkChecked) {
            darkChecked = true;
            darkEarlyWindowOnce();
         }

         if (var0.getNewScreen() instanceof DisconnectedScreen var1) {
            Component var5 = reason(var1);
            String var3 = FPFreeModeScreen.freeModeSentence(var5);
            if (var3 != null) {
               FPFreeModeScreen.Missing var4 = FPFreeModeScreen.missingOf(var3);
               LOG.info("[Screens] free-mode kick ({}): {}", var4, var3);
               var0.setNewScreen(new FPFreeModeScreen(parent(var1), var4, var3));
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onRenderPre(Pre var0) {
      Screen var1 = var0.getScreen();
      if (FPLoading.works() && FPJoinScreens.handles(var1)) {
         try {
            FPJoinScreens.paint(var1, var0.getGuiGraphics(), var0.getMouseX(), var0.getMouseY());
            var0.setCanceled(true);
         } catch (Throwable var3) {
            FPLoading.fail(var1.getClass().getSimpleName(), var3);
         }
      }
   }

   @SubscribeEvent
   public static void onFrame(RenderTickEvent var0) {
      if (var0.phase == Phase.END && FPLoading.works()) {
         try {
            FPLoading.after();
         } catch (Throwable var2) {
            FPLoading.fail("the way out", var2);
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         FPReturn.tick();
      }
   }

   @SubscribeEvent
   public static void onEntered(LoggingIn var0) {
      FPReturn.entered(var0.getConnection());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onMousePre(net.minecraftforge.client.event.ScreenEvent.MouseButtonPressed.Pre var0) {
      Screen var1 = var0.getScreen();
      if (FPLoading.works() && (var1 instanceof DisconnectedScreen || var1 instanceof ConnectScreen)) {
         var0.setCanceled(true);
         FPJoinScreens.press(var1, var0.getMouseX(), var0.getMouseY(), var0.getButton());
      }
   }

   private static void fields() {
      if (!fieldsTried) {
         fieldsTried = true;

         try {
            disconnectReason = ObfuscationReflectionHelper.findField(DisconnectedScreen.class, "f_95988_");
            disconnectParent = ObfuscationReflectionHelper.findField(DisconnectedScreen.class, "f_95990_");
         } catch (Throwable var1) {
            LOG.warn("[Screens] DisconnectedScreen fields not found, the free-mode screen is off: {}", var1.toString());
         }
      }
   }

   static Component reason(DisconnectedScreen var0) {
      fields();

      try {
         return disconnectReason != null ? (Component)disconnectReason.get(var0) : null;
      } catch (Throwable var2) {
         return null;
      }
   }

   static Screen parent(DisconnectedScreen var0) {
      fields();

      try {
         return disconnectParent != null ? (Screen)disconnectParent.get(var0) : null;
      } catch (Throwable var2) {
         return null;
      }
   }

   private static void darkEarlyWindowOnce() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("screens_dark_background.txt");
         if (Files.exists(var0)) {
            return;
         }

         Minecraft var1 = Minecraft.getInstance();
         boolean var2 = (Boolean)var1.options.darkMojangStudiosBackground().get();
         if (!var2) {
            var1.options.darkMojangStudiosBackground().set(true);
            var1.options.save();
         }

         Files.createDirectories(var0.getParent());
         Files.writeString(
            var0, "darkMojangStudiosBackground set by FLPV (was " + var2 + "); delete this file to let FLPV set it again\n", StandardCharsets.UTF_8
         );
         LOG.info("[Screens] early window background: darkMojangStudiosBackground {} -> true (from the next start)", var2);
      } catch (Throwable var3) {
         LOG.warn("[Screens] could not set darkMojangStudiosBackground: {}", var3.toString());
      }
   }

   static {
      if (!OFF) {
         FPLoadReader.ask();
      }
   }
}
