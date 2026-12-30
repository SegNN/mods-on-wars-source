package com.flpv.client;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Init.Post;
import net.minecraftforge.client.event.ScreenEvent.Init.Pre;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVSettingsHide {
   private static final String EMBEDDIUM_SCREEN = "me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI";
   private static Field pagesField;
   private static boolean pagesLooked;

   private FLPVSettingsHide() {
   }

   public static boolean allowed() {
      return Boolean.getBoolean("flpv.packScreens");
   }

   @SubscribeEvent
   public static void onInitPre(Pre var0) {
      if (!allowed() && var0.getScreen().getClass().getName().equals("me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI")) {
         try {
            if (!pagesLooked) {
               pagesLooked = true;
               pagesField = var0.getScreen().getClass().getDeclaredField("pages");
               pagesField.setAccessible(true);
            }

            if (!(pagesField != null && pagesField.get(var0.getScreen()) instanceof List var1)) {
               return;
            }

            var1.removeIf(var0x -> {
               try {
                  return var0x.getClass().getMethod("getName").invoke(var0x) instanceof Component var1x && isPackText(var1x);
               } catch (ReflectiveOperationException var3x) {
                  return false;
               }
            });
         } catch (Throwable var3) {
         }
      }
   }

   @SubscribeEvent
   public static void onInitPost(Post var0) {
      Screen var1 = var0.getScreen();
      if (!allowed() && (var1 instanceof OptionsScreen || var1 instanceof VideoSettingsScreen)) {
         for (GuiEventListener var3 : List.copyOf(var0.getListenersList())) {
            if (var3 instanceof AbstractWidget var4 && isPackText(var4.getMessage())) {
               hide(var4);
               var0.removeListener(var4);
            } else if (var3 instanceof ContainerEventHandler var5) {
               hideIn(var5, 0);
            }
         }
      }
   }

   private static void hideIn(ContainerEventHandler var0, int var1) {
      if (var1 <= 3) {
         for (GuiEventListener var3 : var0.children()) {
            if (var3 instanceof AbstractWidget var4 && isPackText(var4.getMessage())) {
               hide(var4);
            } else if (var3 instanceof ContainerEventHandler var5) {
               hideIn(var5, var1 + 1);
            }
         }
      }
   }

   private static void hide(AbstractWidget var0) {
      var0.visible = false;
      var0.active = false;
   }

   private static boolean isPackText(Component var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.getContents() instanceof TranslatableContents var2 ? var2.getKey().toLowerCase(Locale.ROOT) : "";
         String var4 = var0.getString().toLowerCase(Locale.ROOT);
         return var1.contains("resourcepack")
            || var1.contains("shaderpack")
            || var4.contains("resource pack")
            || var4.contains("shader pack")
            || var4.contains("ресурс")
            || var4.contains("шейдер");
      }
   }
}
