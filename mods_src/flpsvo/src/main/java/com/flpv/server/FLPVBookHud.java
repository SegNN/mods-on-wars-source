package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVRanks;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVBookHud {
   public static final int S_BOOK = 4;
   private static final Map<UUID, String> LAST_SENT = new ConcurrentHashMap<>();
   private static final Map<UUID, int[]> LAST_DONE = new ConcurrentHashMap<>();
   private static int ticks;
   private static final Map<UUID, String> PINNED = new ConcurrentHashMap<>();
   public static final int C_PIN = 1;

   private FLPVBookHud() {
   }

   private static String clock(int var0) {
      return String.format("%02d:%02d", var0 / 60, var0 % 60);
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 40 == 0) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
               try {
                  update(var3);
               } catch (Throwable var5) {
                  FLPV.LOGGER.debug("Report book HUD failed for {}", var3.getGameProfile().getName(), var5);
               }
            }
         }
      }
   }

   public static void update(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      if (FLPVAuthStorage.isAuthenticated(var1)) {
         boolean var2 = FLPVRecruitPath.current(var1) != null;
         int var3 = FLPVLevels.getRankLevel(var1);
         List var4 = FLPVPromotion.getTasks(var3);
         if (!var2 && FLPVTeams.teamOf(var0).isPlayable() && !var4.isEmpty()) {
            int[] var5 = FLPVPromotion.bookStatus(var1, var3);
            int var6 = var5[0];
            int var7 = var5[1];
            int var8 = var5[2];
            String var9 = PINNED.get(var1);
            if (var9 != null) {
               int var10 = -1;

               for (int var11 = 0; var11 < var4.size(); var11++) {
                  if (((FLPVPromotion.TaskDef)var4.get(var11)).id.equals(var9)) {
                     var10 = var11;
                  }
               }

               int[] var20 = var10 < 0 ? null : FLPVPromotion.taskValue(var1, var3, var10);
               if (var20 != null && var20[0] < var20[1]) {
                  var8 = var10;
                  var5 = new int[]{var6, var7, var10, var20[0], var20[1]};
               } else {
                  PINNED.remove(var1);
               }
            }

            String var19 = FLPVRanks.Rank.byLevel(var3 + 1).getDisplayName();
            int[] var21 = LAST_DONE.put(var1, new int[]{var3, var6});
            if (var21 != null && var21[0] == var3 && var6 > var21[1]) {
               var0.sendSystemMessage(
                  Component.literal(
                     "§a[Отчётная книга] §fВы выполнили §e"
                        + var6
                        + "/"
                        + var7
                        + "§f заданий для повышения до §e"
                        + var19
                        + "§f."
                        + (var6 >= var7 ? (var3 < 13 ? " §aЗвание придёт само." : " §aЗвание присвоит генерал.") : "")
                  )
               );
               var0.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.5F, 1.6F);
            }

            String var12;
            String var13;
            String var14;
            float var15;
            if (var8 < 0) {
               var12 = "Все задания выполнены";
               var13 = var3 < 13 ? "Новое звание придёт само в течение 10 секунд." : "Звание полковника присваивает генерал.";
               var14 = "";
               var15 = 1.0F;
            } else {
               FLPVPromotion.TaskDef var16 = (FLPVPromotion.TaskDef)var4.get(var8);
               int var17 = var5[3];
               int var18 = Math.max(1, var5[4]);
               var12 = FLPVPromotion.bookTitle(var16);
               var13 = shorten(FLPVPromotion.bookDescription(var16));

               var14 = switch (var16.type) {
                  case TIMER_IN_ZONE -> clock(var17) + " / " + clock(var18);
                  case SIGNATURES -> "подписи " + var17 + "/" + var18 + " · " + var16.requiredSignerLabel;
                  default -> var17 + " / " + var18;
               };
               var15 = Math.min(1.0F, (float)var17 / var18);
            }

            send(var0, new String[]{var12, var13, var14, String.valueOf(var6), String.valueOf(var7), var19, String.valueOf(var15)});
         } else {
            send(var0, null);
            LAST_DONE.remove(var1);
         }
      }
   }

   static String shorten(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim();
         int var2 = var1.indexOf(". ");
         if (var2 > 0) {
            var1 = var1.substring(0, var2 + 1);
         }

         if (var1.length() > 70) {
            int var3 = var1.lastIndexOf(32, 67);
            var1 = var1.substring(0, var3 > 30 ? var3 : 67) + "..";
         }

         return var1;
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         String var3 = var2.readUtf(60);
         int var4 = FLPVLevels.getRankLevel(var0.getUUID());
         boolean var5 = false;

         for (FLPVPromotion.TaskDef var7 : FLPVPromotion.getTasks(var4)) {
            if (var7.id.equals(var3)) {
               var5 = true;
            }
         }

         if (var5) {
            PINNED.put(var0.getUUID(), var3);
            LAST_SENT.remove(var0.getUUID());
            update(var0);
         }
      }
   }

   private static void send(ServerPlayer var0, String[] var1) {
      String var2 = var1 == null ? "" : String.join("|", var1);
      String var3 = LAST_SENT.put(var0.getUUID(), var2);
      if (!var2.equals(var3)) {
         FLPVApps.send(var0, "path", 4, var1x -> {
            var1x.writeBoolean(var1 != null);
            if (var1 != null) {
               var1x.writeUtf(var1[0], 80);
               var1x.writeUtf(var1[1], 300);
               var1x.writeUtf(var1[2], 120);
               var1x.writeVarInt(Integer.parseInt(var1[3]));
               var1x.writeVarInt(Integer.parseInt(var1[4]));
               var1x.writeUtf(var1[5], 40);
               var1x.writeFloat(Float.parseFloat(var1[6]));
            }
         });
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      LAST_SENT.remove(var0.getEntity().getUUID());
      LAST_DONE.remove(var0.getEntity().getUUID());
      PINNED.remove(var0.getEntity().getUUID());
   }
}
