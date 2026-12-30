package com.flpv.network;

import com.flpv.donate.FLPVDonate;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVUserDataManager;
import java.io.File;
import java.nio.file.Files;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record SaveCustomPatchPacket(String patchId, String customName, byte[] pngBytes) {
   private static final Pattern PATCH_ID = Pattern.compile("^custom_patch_[A-Za-z0-9_]{1,40}$");
   private static final Map<UUID, Long> LAST_SAVE = new ConcurrentHashMap<>();
   private static final int MAX_SIDE = 256;

   private static boolean isSmallPng(byte[] var0) {
      if (var0 != null && var0.length >= 33 && var0.length <= 262144) {
         byte[] var1 = new byte[]{-119, 80, 78, 71, 13, 10, 26, 10};

         for (int var2 = 0; var2 < var1.length; var2++) {
            if (var0[var2] != var1[var2]) {
               return false;
            }
         }

         int var4 = (var0[16] & 255) << 24 | (var0[17] & 255) << 16 | (var0[18] & 255) << 8 | var0[19] & 255;
         int var3 = (var0[20] & 255) << 24 | (var0[21] & 255) << 16 | (var0[22] & 255) << 8 | var0[23] & 255;
         return var4 > 0 && var3 > 0 && var4 <= 256 && var3 <= 256;
      } else {
         return false;
      }
   }

   public static void encode(SaveCustomPatchPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.patchId() != null ? var0.patchId() : "", 64);
      var1.writeUtf(var0.customName() != null ? var0.customName() : "", 128);
      var1.writeByteArray(var0.pngBytes());
   }

   public static SaveCustomPatchPacket decode(FriendlyByteBuf var0) {
      return new SaveCustomPatchPacket(var0.readUtf(64), var0.readUtf(128), var0.readByteArray(262144));
   }

   public static void handle(SaveCustomPatchPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               String var3 = var2x.getGameProfile().getName();
               String var4 = var0.patchId();
               byte[] var5 = var0.pngBytes();
               if (var4 == null || !PATCH_ID.matcher(var4).matches()) {
                  return;
               }

               if (!isSmallPng(var5)) {
                  return;
               }

               if (!FLPVOrgs.mayPaint(var2x, var4)) {
                  var2x.displayClientMessage(Component.literal("§c[Нашивка] Это нашивка организации: рисует её только командир, один раз."), true);
                  return;
               }

               long var6 = System.currentTimeMillis();
               Long var8 = LAST_SAVE.get(var2x.getUUID());
               if (var8 != null && var6 - var8 < 3000L) {
                  return;
               }

               LAST_SAVE.put(var2x.getUUID(), var6);
               String var9 = var0.customName() == null ? "" : var0.customName().replaceAll("[§&\\p{Cntrl}]", "").trim();
               if (var9.length() > 32) {
                  var9 = var9.substring(0, 32);
               }

               boolean var10 = false;
               synchronized (FLPVUserDataManager.class) {
                  FLPVUserDataManager.UserData var12 = FLPVUserDataManager.getUserData(var2x.getUUID(), var3);
                  if (var12 != null) {
                     String var13 = var4.replace("custom_patch_", "");
                     String var14 = !var9.isBlank() ? var9 : "Кастомная нашивка #" + var13;
                     if (FLPVDonate.painted(var2x, var12, var4)) {
                        var2x.displayClientMessage(Component.literal("§c[Нашивка] Нашивку можно раскрасить только один раз."), true);
                        return;
                     }

                     boolean var15 = false;

                     for (FLPVUserDataManager.ItemData var17 : var12.inventory) {
                        if (var4.equals(var17.patchId)) {
                           var17.painted = true;
                           var17.name = var14;
                           var17.rarity = "COVERT";
                           var17.type = "Патч";
                           var15 = true;
                           break;
                        }
                     }

                     if (!var15) {
                        for (FLPVUserDataManager.ItemData var25 : var12.inventory) {
                           if (var25.name != null
                              && (var25.name.contains("Кастомная нашивка") || var25.name.contains("Пустая нашивка"))
                              && (var25.patchId == null || var25.patchId.isEmpty())) {
                              var25.patchId = var4;
                              var25.painted = true;
                              var25.name = var14;
                              var25.rarity = "COVERT";
                              var25.type = "Патч";
                              var15 = true;
                              break;
                           }
                        }
                     }

                     if (var15) {
                        FLPVUserDataManager.saveUserData(var3, var12);
                        var10 = true;
                     }
                  }
               }

               if (!var10) {
                  return;
               }

               try {
                  File var21 = new File("config/flpv/custom_patches");
                  if (!var21.exists()) {
                     var21.mkdirs();
                  }

                  File var22 = new File(var21, var4 + ".png");
                  if (!var22.exists()) {
                     Files.write(var22.toPath(), var5);
                  }

                  File var23 = new File("config/flpv/custom_patches/" + var2x.getUUID());
                  if (!var23.exists()) {
                     var23.mkdirs();
                  }

                  Files.write(new File(var23, var4 + ".png").toPath(), var5);
               } catch (Throwable var19) {
               }

               FLPVUserDataManager.triggerSync(var2x);
               FLPVOrgs.patchPainted(var2x, var4);
               FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new SyncCustomPatchS2CPacket(var2x.getUUID(), var4, var5));
            }
         }
      );
      var2.setPacketHandled(true);
   }
}
