package com.flpv.client;

import com.flpv.network.FLPVClientReportC2SPacket;
import com.flpv.network.FLPVNetwork;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;

public final class FLPVClientReport {
   private static volatile String hash;
   private static boolean hashing;

   private FLPVClientReport() {
   }

   public static synchronized void send() {
      if (hash != null) {
         transmit();
      } else if (!hashing) {
         hashing = true;
         Thread var0 = new Thread(() -> {
            String var0x = compute();
            hash = var0x;
            hashing = false;
            Minecraft var1 = Minecraft.getInstance();
            var1.execute(FLPVClientReport::transmit);
         }, "flpv-client-report");
         var0.setDaemon(true);
         var0.start();
      }
   }

   private static void transmit() {
      ArrayList var0 = new ArrayList();

      try {
         for (IModInfo var2 : ModList.get().getMods()) {
            if (var0.size() >= 400) {
               break;
            }

            String var3 = var2.getModId() + "@" + var2.getVersion();
            var0.add(var3.length() > 100 ? var3.substring(0, 100) : var3);
         }
      } catch (Throwable var4) {
      }

      FLPVNetwork.sendToServerSafe(new FLPVClientReportC2SPacket(hash == null ? "" : hash, var0));
   }

   private static String compute() {
      try {
         IModFileInfo var0 = ModList.get().getModFileById("flpv");
         if (var0 == null) {
            return "";
         } else {
            Path var1 = var0.getFile().getFilePath();
            if (var1 != null && Files.isRegularFile(var1)) {
               MessageDigest var2 = MessageDigest.getInstance("SHA-256");

               try (InputStream var3 = Files.newInputStream(var1)) {
                  byte[] var4 = new byte[65536];

                  int var5;
                  while ((var5 = var3.read(var4)) > 0) {
                     var2.update(var4, 0, var5);
                  }
               }

               StringBuilder var11 = new StringBuilder();

               for (byte var7 : var2.digest()) {
                  var11.append(String.format("%02x", var7));
               }

               return var11.toString();
            } else {
               return "dev";
            }
         }
      } catch (Throwable var10) {
         return "";
      }
   }
}
