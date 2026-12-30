package com.flpv.client.screens;

import com.flpv.server.FLPVPatience;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.Connection;
import org.lwjgl.glfw.GLFW;

public final class FPReturn {
   private static final boolean OFF = "false".equals(System.getProperty("flpv.autoReturn"));
   private static final long LIMIT = 600000L;
   private static final long STAYED = 60000L;
   private static final int SHORT = 3;
   private static boolean on;
   private static boolean spent;
   private static int tries;
   private static int brief;
   private static long began;
   private static long next;
   private static long entered;
   private static FLPVPatience.Clock clock;

   private FPReturn() {
   }

   static void lost(boolean var0, boolean var1) {
      long var2 = Util.getMillis();
      spent = false;
      clock = null;
      if (entered != 0L) {
         brief = var2 - entered < 60000L ? brief + 1 : 0;
         entered = 0L;
      }

      if (!OFF && var0 && brief < 3 && known()) {
         if (!on) {
            on = true;
            tries = 0;
            began = var2;
         } else if (var2 - began > 600000L) {
            stop();
            spent = true;
            return;
         }

         next = var2 + (var1 ? 25000L : (tries == 0 ? 4000L : (tries < 5 ? 8000L : 12000L))) + (long)(Math.random() * 3000.0);
      } else {
         stop();
      }
   }

   static void stop() {
      on = false;
      tries = 0;
   }

   static boolean on() {
      return on;
   }

   static int left() {
      return (int)Math.max(0L, Math.min(99L, (next - Util.getMillis() + 999L) / 1000L));
   }

   static String line() {
      return on
         ? "Зайдём снова сами через " + left() + " с." + (tries > 0 ? " Попытка " + (tries + 1) + "." : "")
         : (spent ? "Сервер не ответил за 10 минут. Зайдите позже." : "");
   }

   static void tick() {
      if (on) {
         Minecraft var0 = Minecraft.getInstance();
         Screen var1 = var0.screen;
         if (var0.level == null && !(var1 instanceof ConnectScreen)) {
            if (!(var1 instanceof DisconnectedScreen)) {
               stop();
            } else if (Util.getMillis() >= next) {
               go(var1);
            }
         }
      }
   }

   static void go(Screen var0) {
      if (known()) {
         next = Long.MAX_VALUE;
         tries++;
         Minecraft var1 = Minecraft.getInstance();
         Screen var2 = var0 instanceof DisconnectedScreen var3 ? FPScreensEvents.parent(var3) : null;
         ConnectScreen.startConnecting(
            (Screen)(var2 != null ? var2 : new JoinMultiplayerScreen(new TitleScreen())),
            var1,
            ServerAddress.parseString(FPLastServer.address()),
            FPLastServer.data(),
            false
         );
      }
   }

   static boolean known() {
      String var0 = FPLastServer.address();
      return var0 != null && ServerAddress.isValidAddress(var0);
   }

   static void entered(Connection var0) {
      clock = FLPVPatience.longer(var0);
      entered = Util.getMillis();
      if (on) {
         stop();
         Minecraft var1 = Minecraft.getInstance();
         if (!var1.isWindowActive()) {
            GLFW.glfwRequestWindowAttention(var1.getWindow().getWindow());
         }
      }
   }

   public static float silent() {
      FLPVPatience.Clock var0 = clock;
      return var0 == null ? 0.0F : var0.silent();
   }
}
