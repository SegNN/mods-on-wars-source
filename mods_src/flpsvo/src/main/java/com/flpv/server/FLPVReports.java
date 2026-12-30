package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.data.ReportData;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.ReportSyncS2CPacket;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameType;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVReports {
   public static final long COOLDOWN_MS = 300000L;
   public static final long MUTE_MS = 3600000L;
   public static final long CLOSE_DELETE_MS = 300000L;
   private static final Map<Integer, FLPVReports.Report> REPORTS = new ConcurrentHashMap<>();
   private static int nextId = 1000;
   private static final Map<UUID, Long> LAST_REPORT = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> MUTED_UNTIL = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> ADMIN_SELECTED = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> SURVEIL_PREV_GM = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_PLAYER_MESSAGE = new ConcurrentHashMap<>();
   public static final String LIST_APP = "rlist";
   private static final long LEFT_MS = 1800000L;
   private static final Map<UUID, FLPVReports.Gone> LEFT = new ConcurrentHashMap<>();

   private FLPVReports() {
   }

   public static boolean isAdmin(ServerPlayer var0) {
      return var0 != null && var0.hasPermissions(2);
   }

   private static FLPVReports.Report openReportOf(UUID var0) {
      for (FLPVReports.Report var2 : REPORTS.values()) {
         if (var2.playerUuid.equals(var0) && var2.status != 2) {
            return var2;
         }
      }

      return null;
   }

   public static void openForPlayer(ServerPlayer var0) {
      Long var1 = MUTED_UNTIL.get(var0.getUUID());
      if (var1 != null && var1 > System.currentTimeMillis()) {
         long var4 = (var1 - System.currentTimeMillis()) / 60000L + 1L;
         var0.sendSystemMessage(Component.literal("§cВаши обращения заглушены ещё на " + var4 + " мин."));
      } else {
         FLPVReports.Report var2 = openReportOf(var0.getUUID());
         sendPlayer(var0, var2, true);
      }
   }

   public static void openForAdmin(ServerPlayer var0) {
      sendAdmin(var0, true);
   }

   private static String passport(ServerPlayer var0) {
      String var1 = FLPVNrpChat.rpName(var0);
      return var1.equals(var0.getGameProfile().getName()) ? "" : var1;
   }

   public static void left(ServerPlayer var0) {
      LEFT.put(var0.getUUID(), new FLPVReports.Gone(var0.getGameProfile().getName(), passport(var0), System.currentTimeMillis()));
   }

   public static void handleList(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         long var3 = System.currentTimeMillis();
         LEFT.values().removeIf(var2x -> var3 - var2x.at() > 1800000L);
         ArrayList<ServerPlayer> var5 = new ArrayList<>(var0.server.getPlayerList().getPlayers());
         var5.remove(var0);
         HashSet var6 = new HashSet();
         var6.add(var0.getGameProfile().getName());

         for (ServerPlayer var8 : var5) {
            var6.add(var8.getGameProfile().getName());
         }

         ArrayList<FLPVReports.Gone> var10 = new ArrayList<>();

         for (FLPVReports.Gone var9 : LEFT.values()) {
            if (var10.size() < 200 && !var6.contains(var9.nick())) {
               var10.add(var9);
            }
         }

         FLPVApps.send(var0, "rlist", 1, var2x -> {
            var2x.writeVarInt(var5.size() + var10.size());

            for (ServerPlayer var4 : var5) {
               var2x.writeUtf(var4.getGameProfile().getName(), 32);
               var2x.writeUtf(passport(var4), 64);
               var2x.writeBoolean(true);
            }

            for (FLPVReports.Gone var6x : var10) {
               var2x.writeUtf(var6x.nick(), 32);
               var2x.writeUtf(var6x.name(), 64);
               var2x.writeBoolean(false);
            }
         });
      }
   }

   private static String known(ServerPlayer var0, String var1) {
      if (var1.isEmpty()) {
         return var1;
      } else {
         for (ServerPlayer var3 : var0.server.getPlayerList().getPlayers()) {
            String var4 = var3.getGameProfile().getName();
            String var5 = passport(var3);
            if (var1.equalsIgnoreCase(var4) || !var5.isEmpty() && var1.equalsIgnoreCase(var5)) {
               return var5.isEmpty() ? var4 : var4 + " (" + var5 + ")";
            }
         }

         for (FLPVReports.Gone var7 : LEFT.values()) {
            if (var1.equalsIgnoreCase(var7.nick()) || !var7.name().isEmpty() && var1.equalsIgnoreCase(var7.name())) {
               return var7.name().isEmpty() ? var7.nick() : var7.nick() + " (" + var7.name() + ")";
            }
         }

         return var1;
      }
   }

   public static void playerSubmit(ServerPlayer var0, String var1, String var2) {
      var1 = sanitize(var1);
      var2 = known(var0, sanitize(var2));
      if (!var1.isEmpty()) {
         Long var3 = MUTED_UNTIL.get(var0.getUUID());
         if (var3 != null && var3 > System.currentTimeMillis()) {
            long var11 = (var3 - System.currentTimeMillis()) / 60000L + 1L;
            var0.sendSystemMessage(Component.literal("§cВаши обращения заглушены ещё на " + var11 + " мин."));
         } else {
            FLPVReports.Report var4 = openReportOf(var0.getUUID());
            if (var4 == null) {
               long var5 = LAST_REPORT.getOrDefault(var0.getUUID(), 0L);
               if (System.currentTimeMillis() - var5 < 300000L) {
                  long var13 = (300000L - (System.currentTimeMillis() - var5)) / 1000L + 1L;
                  var0.sendSystemMessage(Component.literal("§cНовое обращение можно создать через " + var13 / 60L + " мин " + var13 % 60L + " сек."));
                  return;
               }

               var4 = new FLPVReports.Report(nextId++, var0.getUUID(), var0.getGameProfile().getName());
               var4.violatorNick = var2;
               REPORTS.put(var4.id, var4);
               LAST_REPORT.put(var0.getUUID(), System.currentTimeMillis());
            }

            long var12 = System.currentTimeMillis();
            Long var7 = LAST_PLAYER_MESSAGE.get(var0.getUUID());
            if (var7 != null && var12 - var7 < 1500L) {
               var0.sendSystemMessage(Component.literal("§cСлишком часто. Подождите пару секунд."));
            } else if (var4.messages.size() >= 60) {
               var0.sendSystemMessage(Component.literal("§cВ обращении слишком много сообщений. Дождитесь ответа администрации."));
            } else {
               LAST_PLAYER_MESSAGE.put(var0.getUUID(), var12);
               var4.messages.add(new ReportData.Msg(var4.playerName, var1, false, System.currentTimeMillis()));
               var0.sendSystemMessage(Component.literal("§aОбращение #" + var4.id + " отправлено. Ответ администрации придёт в чат."));
               sendPlayer(var0, var4, false);
               broadcastAdmins();
               notifyAdmins(var0.server, var4, var1);
            }
         }
      }
   }

   public static void orderTicket(ServerPlayer var0, String var1) {
      var1 = sanitize(var1);
      if (!var1.isEmpty()) {
         FLPVReports.Report var2 = openReportOf(var0.getUUID());
         if (var2 == null) {
            var2 = new FLPVReports.Report(nextId++, var0.getUUID(), var0.getGameProfile().getName());
            var2.violatorNick = "";
            REPORTS.put(var2.id, var2);
         }

         var2.messages.add(new ReportData.Msg(var2.playerName, var1, false, System.currentTimeMillis()));
         var0.sendSystemMessage(Component.literal("§aЗаказ записан в обращение #" + var2.id + ". Нажмите Y → «Обращение» и опишите, что вы хотите."));
         sendPlayer(var0, var2, false);
         broadcastAdmins();
         notifyAdmins(var0.server, var2, var1);
      }
   }

   public static void adminSelect(ServerPlayer var0, int var1) {
      if (isAdmin(var0)) {
         ADMIN_SELECTED.put(var0.getUUID(), var1);
         sendAdmin(var0, false);
      }
   }

   public static void adminMessage(ServerPlayer var0, int var1, String var2) {
      if (isAdmin(var0)) {
         FLPVReports.Report var3 = REPORTS.get(var1);
         if (var3 != null && var3.status != 2) {
            var2 = sanitize(var2);
            if (!var2.isEmpty()) {
               if (var3.status == 0) {
                  var3.adminUuid = var0.getUUID();
                  var3.adminName = var0.getGameProfile().getName();
                  var3.status = 1;
                  notifyPlayerChat(var0.server, var3, "§aВаше обращение #" + var3.id + " взято на обработку администратором " + var3.adminName + ".");
               }

               var3.messages.add(new ReportData.Msg(var0.getGameProfile().getName(), var2, true, System.currentTimeMillis()));
               notifyPlayerChat(var0.server, var3, "§e[Обращение #" + var3.id + "] §f" + var0.getGameProfile().getName() + ": §7" + var2);
               pushReport(var0.server, var3);
               broadcastAdmins();
            }
         }
      }
   }

   public static void adminTake(ServerPlayer var0, int var1) {
      if (isAdmin(var0)) {
         FLPVReports.Report var2 = REPORTS.get(var1);
         if (var2 != null && var2.status != 2) {
            var2.adminUuid = var0.getUUID();
            var2.adminName = var0.getGameProfile().getName();
            var2.status = 1;
            ADMIN_SELECTED.put(var0.getUUID(), var1);
            notifyPlayerChat(var0.server, var2, "§aВаше обращение #" + var2.id + " взято на обработку администратором " + var2.adminName + ".");
            broadcastAdmins();
         }
      }
   }

   public static void adminClose(ServerPlayer var0, int var1) {
      if (isAdmin(var0)) {
         FLPVReports.Report var2 = REPORTS.get(var1);
         if (var2 != null) {
            var2.status = 2;
            var2.deleteAtMs = System.currentTimeMillis() + 300000L;
            var2.messages.add(new ReportData.Msg(var0.getGameProfile().getName(), "__closed__", true, System.currentTimeMillis()));
            notifyPlayerChat(var0.server, var2, "§7Администратор " + var0.getGameProfile().getName() + " закрыл ваше обращение #" + var2.id + ".");
            pushReport(var0.server, var2);
            broadcastAdmins();
         }
      }
   }

   public static void adminMute(ServerPlayer var0, int var1) {
      if (isAdmin(var0)) {
         FLPVReports.Report var2 = REPORTS.get(var1);
         if (var2 != null) {
            MUTED_UNTIL.put(var2.playerUuid, System.currentTimeMillis() + 3600000L);
            var0.sendSystemMessage(Component.literal("§eИгрок " + var2.playerName + " заглушён в обращениях на 1 час."));
            ServerPlayer var3 = var0.server.getPlayerList().getPlayer(var2.playerUuid);
            if (var3 != null) {
               var3.sendSystemMessage(Component.literal("§cВаши обращения заглушены на 1 час за спам."));
            }
         }
      }
   }

   public static void adminTpTo(ServerPlayer var0, int var1) {
      if (isAdmin(var0)) {
         ServerPlayer var2 = targetOf(var0, var1);
         if (var2 != null) {
            var0.teleportTo(var2.serverLevel(), var2.getX(), var2.getY(), var2.getZ(), var2.getYRot(), var2.getXRot());
         }
      }
   }

   public static void adminTpFrom(ServerPlayer var0, int var1) {
      if (isAdmin(var0)) {
         ServerPlayer var2 = targetOf(var0, var1);
         if (var2 != null) {
            var2.teleportTo(var0.serverLevel(), var0.getX(), var0.getY(), var0.getZ(), var0.getYRot(), var0.getXRot());
         }
      }
   }

   public static void adminSurveil(ServerPlayer var0, int var1) {
      if (isAdmin(var0)) {
         ServerPlayer var2 = targetOf(var0, var1);
         if (var2 != null) {
            SURVEIL_PREV_GM.put(var0.getUUID(), var0.gameMode.getGameModeForPlayer().getId());
            var0.setGameMode(GameType.SPECTATOR);
            var0.teleportTo(var2.serverLevel(), var2.getX(), var2.getY(), var2.getZ(), var2.getYRot(), var2.getXRot());
            var0.setCamera(var2);
            var0.sendSystemMessage(Component.literal("§eСлежка за " + var2.getGameProfile().getName() + ". Смените режим игры, чтобы выйти."));
         }
      }
   }

   private static ServerPlayer targetOf(ServerPlayer var0, int var1) {
      FLPVReports.Report var2 = REPORTS.get(var1);
      if (var2 == null) {
         return null;
      } else {
         ServerPlayer var3 = var0.server.getPlayerList().getPlayer(var2.playerUuid);
         if (var3 == null) {
            var0.sendSystemMessage(Component.literal("§cАвтор обращения '" + var2.playerName + "' сейчас не в сети."));
         }

         return var3;
      }
   }

   public static void tick(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();
      boolean var3 = false;

      for (FLPVReports.Report var5 : new ArrayList<>(REPORTS.values())) {
         if (var5.status == 2 && var5.deleteAtMs > 0L && var1 >= var5.deleteAtMs) {
            REPORTS.remove(var5.id);
            var3 = true;
         }
      }

      if (var3) {
         broadcastAdmins();
      }
   }

   private static void notifyPlayerChat(MinecraftServer var0, FLPVReports.Report var1, String var2) {
      ServerPlayer var3 = var0.getPlayerList().getPlayer(var1.playerUuid);
      if (var3 != null) {
         var3.sendSystemMessage(Component.literal(var2));
      }
   }

   private static void pushReport(MinecraftServer var0, FLPVReports.Report var1) {
      ServerPlayer var2 = var0.getPlayerList().getPlayer(var1.playerUuid);
      if (var2 != null) {
         sendPlayer(var2, var1, false);
      }
   }

   private static void notifyAdmins(MinecraftServer var0, FLPVReports.Report var1, String var2) {
      if (var0 != null && var1 != null) {
         String var3 = var2 == null ? "" : (var2.length() > 120 ? var2.substring(0, 120) + "…" : var2);
         boolean var4 = var1.messages.size() <= 1;
         MutableComponent var5 = Component.literal(
               "§c[Репорт #"
                  + var1.id
                  + "] §e"
                  + var1.playerName
                  + (var1.violatorNick != null && !var1.violatorNick.isBlank() ? " §7на §e" + var1.violatorNick : "")
                  + "§f: "
                  + var3
            )
            .withStyle(
               var0x -> var0x.withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/report"))
                  .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Открыть обращения")))
            );

         for (ServerPlayer var7 : var0.getPlayerList().getPlayers()) {
            if (isAdmin(var7)) {
               var7.sendSystemMessage(var5);
               var7.playNotifySound(
                  var4 ? (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value() : (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(),
                  SoundSource.MASTER,
                  0.6F,
                  var4 ? 1.0F : 1.25F
               );
            }
         }
      }
   }

   public static void broadcastAdmins() {
      MinecraftServer var0 = ServerLifecycleHooks.getCurrentServer();
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            if (isAdmin(var2)) {
               sendAdmin(var2, false);
            }
         }
      }
   }

   private static void sendPlayer(ServerPlayer var0, FLPVReports.Report var1, boolean var2) {
      Object var3 = var1 == null ? List.of() : new ArrayList<>(var1.messages);
      long var4 = LAST_REPORT.getOrDefault(var0.getUUID(), 0L);
      long var6 = var1 == null ? var4 + 300000L : 0L;
      int var8 = var1 == null ? -1 : var1.status;
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new ReportSyncS2CPacket(false, var2, var1 == null ? -1 : var1.id, var8, var6, List.of(), (List<ReportData.Msg>)var3)
         );
   }

   private static void sendAdmin(ServerPlayer var0, boolean var1) {
      ArrayList<ReportData.Ticket> var2 = new ArrayList<>();

      for (FLPVReports.Report var4 : REPORTS.values()) {
         String var5 = "";

         for (ReportData.Msg var7 : var4.messages) {
            if (!var7.text().equals("__closed__")) {
               var5 = var7.text();
               break;
            }
         }

         long var13 = var4.createdMs;

         for (ReportData.Msg var9 : var4.messages) {
            if (!var9.fromAdmin() && var9.at() > 0L) {
               var13 = Math.max(var13, var9.at());
            }
         }

         var2.add(new ReportData.Ticket(var4.id, var4.playerName, var4.violatorNick, var4.status, var4.adminName, var5, formatDate(var13)));
      }

      var2.sort((var0x, var1x) -> Integer.compare(var0x.id(), var1x.id()));
      int var10 = ADMIN_SELECTED.getOrDefault(var0.getUUID(), var2.isEmpty() ? -1 : ((ReportData.Ticket)var2.get(0)).id());
      FLPVReports.Report var11 = REPORTS.get(var10);
      Object var12 = var11 == null ? List.of() : new ArrayList<>(var11.messages);
      int var14 = var11 == null ? -1 : var11.status;
      FLPVNetwork.CHANNEL
         .send(PacketDistributor.PLAYER.with(() -> var0), new ReportSyncS2CPacket(true, var1, var10, var14, 0L, var2, (List<ReportData.Msg>)var12));
   }

   public static String formatDate(long var0) {
      return DateTimeFormatter.ofPattern("HH:mm · dd.MM.yyyy").format(Instant.ofEpochMilli(var0).atZone(ZoneId.of("Europe/Moscow")));
   }

   private static String sanitize(String var0) {
      if (var0 == null) {
         return "";
      } else {
         var0 = var0.replace("§", "").trim();
         if (var0.length() > 1000) {
            var0 = var0.substring(0, 1000);
         }

         return var0;
      }
   }

   private record Gone(String nick, String name, long at) {
   }

   public static final class Report {
      public final int id;
      public final UUID playerUuid;
      public final String playerName;
      public String violatorNick = "";
      public final List<ReportData.Msg> messages = new ArrayList<>();
      public int status = 0;
      public UUID adminUuid = null;
      public String adminName = "";
      public final long createdMs = System.currentTimeMillis();
      public long deleteAtMs = 0L;

      Report(int var1, UUID var2, String var3) {
         this.id = var1;
         this.playerUuid = var2;
         this.playerName = var3;
      }
   }
}
