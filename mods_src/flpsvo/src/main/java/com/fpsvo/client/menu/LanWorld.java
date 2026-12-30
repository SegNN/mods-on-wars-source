package com.fpsvo.client.menu;

import com.flpv.FLPV;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User.Type;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;

final class LanWorld {
   private static final GameType[] MODES = new GameType[]{GameType.SURVIVAL, GameType.ADVENTURE, GameType.CREATIVE};
   private static final String[] MODE_NAMES = new String[]{"ВЫЖИВАНИЕ", "ПРИКЛЮЧЕНИЕ", "ТВОРЧЕСТВО"};
   private static String port = "25565";
   private static String error = "";
   private static String address = "";
   private static int mode;
   private static boolean cheats;
   private static Boolean offline;

   private LanWorld() {
   }

   static boolean single() {
      return Minecraft.getInstance().hasSingleplayerServer();
   }

   static boolean open() {
      IntegratedServer var0 = Minecraft.getInstance().getSingleplayerServer();
      return var0 != null && var0.isPublished();
   }

   static String portText() {
      IntegratedServer var0 = Minecraft.getInstance().getSingleplayerServer();
      return var0 != null && var0.isPublished() ? String.valueOf(var0.getPort()) : port;
   }

   static void type(char var0) {
      if (var0 >= '0' && var0 <= '9' && port.length() < 5) {
         port = port + var0;
      }
   }

   static void erase() {
      if (!port.isEmpty()) {
         port = port.substring(0, port.length() - 1);
      }
   }

   static String modeName() {
      return MODE_NAMES[mode];
   }

   static void nextMode() {
      mode = (mode + 1) % MODES.length;
   }

   static boolean cheats() {
      return cheats;
   }

   static void toggleCheats() {
      cheats = !cheats;
   }

   static boolean offline() {
      return offline != null ? offline : Minecraft.getInstance().getUser().getType() != Type.MSA;
   }

   static void toggleOffline() {
      offline = !offline();
   }

   static String error() {
      return error;
   }

   static String address() {
      return address;
   }

   static void publish() {
      Minecraft var0 = Minecraft.getInstance();
      IntegratedServer var1 = var0.getSingleplayerServer();
      if (var1 != null && !var1.isPublished()) {
         int var2;
         try {
            var2 = Integer.parseInt(port);
         } catch (NumberFormatException var4) {
            var2 = 0;
         }

         if (var2 < 1024 || var2 > 65535) {
            error = "Порт должен быть числом от 1024 до 65535.";
         } else if (!HttpUtil.isPortAvailable(var2)) {
            error = "Порт " + var2 + " уже занят другой программой, возьмите другой.";
         } else {
            var1.setUsesAuthentication(!offline());
            if (!var1.publishServer(MODES[mode], cheats, var2)) {
               error = "Игра не смогла открыть порт " + var2 + ".";
            } else {
               error = "";
               address = home() + ":" + var2;
               var0.updateTitle();
            }
         }
      }
   }

   private static String home() {
      try {
         for (NetworkInterface var1 : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (var1.isUp() && !var1.isLoopback() && !var1.isVirtual()) {
               for (InetAddress var3 : Collections.list(var1.getInetAddresses())) {
                  if (var3 instanceof Inet4Address && var3.isSiteLocalAddress()) {
                     return var3.getHostAddress();
                  }
               }
            }
         }
      } catch (SocketException var4) {
         FLPV.LOGGER.debug("no network interfaces", var4);
      }

      return "localhost";
   }
}
