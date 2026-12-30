package com.flpv.client.screenshot;

import com.flpv.client.gui.screen.ScreenshotScreen;
import com.flpv.network.AdminScreenshotChunkPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.RequestScreenshotPacket;
import com.flpv.network.ScreenshotChunkPacket;
import com.flpv.network.ScreenshotListPacket;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.network.NetworkEvent.Context;
import org.lwjgl.glfw.GLFWNativeWin32;

public final class ClientScreenshotPacketHandler {
   private static final Map<String, Map<Integer, byte[]>> pendingAdminChunks = new ConcurrentHashMap<>();

   private ClientScreenshotPacketHandler() {
   }

   public static void handleRequest(RequestScreenshotPacket var0, Supplier<Context> var1) {
      UUID var2 = var0.getTransactionId();
      String var3 = var0.getAdminName();
      Minecraft.getInstance().execute(() -> {
         try {
            CompletableFuture.runAsync(() -> {
               try {
                  byte[] var2x = null;
                  if (NativeScreenshot.isLoaded()) {
                     try {
                        long var3xx = Minecraft.getInstance().getWindow().getWindow();
                        long var5 = GLFWNativeWin32.glfwGetWin32Window(var3xx);
                        byte[] var7 = NativeScreenshot.captureScreen(var5, var2.toString());
                        if (var7 != null && var7.length >= 64) {
                           byte[] var8 = hexStringToByteArray(NativeScreenshot.getJarHash());
                           var2x = new byte[var7.length + 32];
                           System.arraycopy(var7, 0, var2x, 0, 64);
                           System.arraycopy(var8, 0, var2x, 64, 32);
                           System.arraycopy(var7, 64, var2x, 96, var7.length - 64);
                        }
                     } catch (Throwable var10) {
                        var10.printStackTrace();
                     }
                  }

                  if (var2x == null) {
                     CompletableFuture var12 = new CompletableFuture();
                     Minecraft.getInstance().execute(() -> {
                        try {
                           RenderTarget var1xxx = Minecraft.getInstance().getMainRenderTarget();
                           NativeImage var2xx = Screenshot.takeScreenshot(var1xxx);
                           if (var2xx != null) {
                              byte[] var3xxx = var2xx.asByteArray();
                              var2xx.close();
                              byte[] var4x = new byte[96 + var3xxx.length];
                              System.arraycopy(var3xxx, 0, var4x, 96, var3xxx.length);
                              var12.complete(var4x);
                           } else {
                              var12.complete(null);
                           }
                        } catch (Throwable var5x) {
                           var5x.printStackTrace();
                           var12.complete(null);
                        }
                     });
                     var2x = (byte[])var12.get();
                  }

                  if (var2x == null || var2x.length <= 96) {
                     return;
                  }

                  short var13 = 16384;
                  int var4 = (var2x.length + var13 - 1) / var13;

                  for (int var14 = 0; var14 < var4; var14++) {
                     int var6 = var14 * var13;
                     int var15 = Math.min(var13, var2x.length - var6);
                     byte[] var16 = new byte[var15];
                     System.arraycopy(var2x, var6, var16, 0, var15);
                     ScreenshotChunkPacket var9 = new ScreenshotChunkPacket(var2, var14, var4, var16, var3);
                     FLPVNetwork.CHANNEL.sendToServer(var9);
                     Thread.sleep(15L);
                  }
               } catch (Exception var11) {
                  var11.printStackTrace();
               }
            });
         } catch (Exception var3x) {
            var3x.printStackTrace();
         }
      });
   }

   private static byte[] hexStringToByteArray(String var0) {
      int var1 = var0.length();
      byte[] var2 = new byte[var1 / 2];

      for (byte var3 = 0; var3 < var1; var3 += 2) {
         var2[var3 / 2] = (byte)((Character.digit(var0.charAt(var3), 16) << 4) + Character.digit(var0.charAt(var3 + 1), 16));
      }

      return var2;
   }

   public static void handleScreenshotList(ScreenshotListPacket var0, Supplier<Context> var1) {
      Minecraft.getInstance().tell(() -> {
         Screen var1x = Minecraft.getInstance().screen;
         if (var1x instanceof ScreenshotScreen) {
            ((ScreenshotScreen)var1x).updateEntries(var0.getEntries());
         } else {
            Minecraft.getInstance().setScreen(new ScreenshotScreen(var0.getEntries()));
         }
      });
   }

   public static void handleAdminScreenshotChunk(AdminScreenshotChunkPacket var0, Supplier<Context> var1) {
      String var2 = var0.getFilename();
      int var3 = var0.getChunkIndex();
      int var4 = var0.getTotalChunks();
      byte[] var5 = var0.getData();
      Map var6 = pendingAdminChunks.computeIfAbsent(var2, var0x -> new ConcurrentHashMap<>());
      var6.put(var3, var5);
      Minecraft.getInstance().tell(() -> {
         Screen var3x = Minecraft.getInstance().screen;
         if (var3x instanceof ScreenshotScreen) {
            ((ScreenshotScreen)var3x).updateDownloadProgress(var2, var6.size(), var4);
         }
      });
      if (var6.size() == var4) {
         pendingAdminChunks.remove(var2);
         int var7 = 0;

         for (int var8 = 0; var8 < var4; var8++) {
            byte[] var9 = (byte[])var6.get(var8);
            if (var9 != null) {
               var7 += var9.length;
            }
         }

         byte[] var12 = new byte[var7];
         int var13 = 0;

         for (int var10 = 0; var10 < var4; var10++) {
            byte[] var11 = (byte[])var6.get(var10);
            if (var11 != null) {
               System.arraycopy(var11, 0, var12, var13, var11.length);
               var13 += var11.length;
            }
         }

         Minecraft.getInstance().tell(() -> {
            Screen var2x = Minecraft.getInstance().screen;
            if (var2x instanceof ScreenshotScreen) {
               ((ScreenshotScreen)var2x).onScreenshotDataReceived(var2, var12);
            }
         });
      }
   }
}
