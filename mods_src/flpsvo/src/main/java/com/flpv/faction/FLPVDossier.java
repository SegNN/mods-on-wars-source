package com.flpv.faction;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.couple.FLPVCouples;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.kpz.FLPVKpz;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVDossier {
   public static final String APP = "dos";
   public static final int C_GET = 1;
   public static final int C_GIVE = 2;
   public static final int C_CLEAR = 3;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int MAX = 3;
   public static final int MIN_REASON = 5;
   public static final int MAX_REASON = 60;
   public static final long AGAIN_MS = 600000L;
   private static FLPVDossier.FileState state;
   private static final Map<String, Long> LAST = new ConcurrentHashMap<>();

   private FLPVDossier() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("reprimands.json");
   }

   private static synchronized FLPVDossier.FileState state() {
      if (state == null) {
         state = FLPVJson.read(file(), FLPVDossier.FileState.class);
         if (state == null || state.players == null) {
            state = new FLPVDossier.FileState();
         }
      }

      return state;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), state(), true);
   }

   public static synchronized List<FLPVDossier.Reprimand> of(UUID var0) {
      List<FLPVDossier.Reprimand> var1 = var0 == null ? null : state().players.get(var0.toString());
      return var1 == null ? List.of() : new ArrayList<>(var1);
   }

   public static int count(UUID var0) {
      return of(var0).size();
   }

   public static synchronized int clear(UUID var0) {
      List var1 = var0 == null ? null : state().players.remove(var0.toString());
      if (var1 != null) {
         save();
      }

      return var1 == null ? 0 : var1.size();
   }

   public static synchronized void clearAll() {
      LAST.clear();
      if (!state().players.isEmpty()) {
         state().players.clear();
         save();
      }
   }

   public static void served(MinecraftServer var0, UUID var1, String var2, long var3, long var5) {
      if (var5 > 0L && var3 * 2L >= var5) {
         int var7 = clear(var1);
         if (var7 != 0) {
            FLPVServiceRecord.add(var1, "Выговоры сняты: отбыл срок", "КПЗ");
            ServerPlayer var8 = var0 == null ? null : var0.getPlayerList().getPlayer(var1);
            if (var8 != null) {
               var8.sendSystemMessage(Component.literal("§a[Служба] Вы отсидели срок: выговоры (" + var7 + ") сняты."));
            }

            FLPVActionLog.log("КПЗ", var2, "сняты выговоры", "отсидел срок, было " + var7);
         }
      }
   }

   private static boolean leads(UUID var0, FLPVTeam var1) {
      return var1.isPlayable() && (FLPVCommandRoles.isGeneral(var0, var1) || FLPVTeamLeaderManager.isTeamLeader(var0));
   }

   public static String refusal(ServerPlayer var0, UUID var1) {
      if (var1 == null) {
         return "Игрок не найден.";
      } else {
         UUID var2 = var0.getUUID();
         if (var1.equals(var2)) {
            return "Себе выговор не выписывают.";
         } else if (FLPVKpz.isCuffed(var2) || FLPVKpz.isJailed(var2)) {
            return "Задержанный выговоры не выписывает.";
         } else if (var0.hasPermissions(2)) {
            return null;
         } else {
            String var3 = FLPVFriendlyFire.factionOf(var2);
            if (!var3.isEmpty() && var3.equals(FLPVFriendlyFire.factionOf(var1))) {
               FLPVOrgs.Org var4 = FLPVOrgs.of(var2);
               if (var4 == null || !var4.isPmc()) {
                  FLPVTeam var5 = FLPVTeams.teamOf(var2);
                  if (var1.equals(FLPVCommandRoles.generalUuid(var5))) {
                     return "Генералу выговор не выписать.";
                  } else if (var2.equals(FLPVCommandRoles.generalUuid(var5))) {
                     return null;
                  } else if (leads(var1, var5)) {
                     return "Лидеру стороны и замам генерала выговор выписывает только генерал.";
                  } else if (leads(var2, var5)) {
                     return null;
                  } else if (FLPVUnits.isCommander(var1)) {
                     return "Командиру подразделения выговор выписывают лидер стороны и генерал.";
                  } else {
                     FLPVRanks.Subdivision var6 = FLPVUnits.commanderUnit(var2);
                     if (var6 != FLPVRanks.Subdivision.NONE && FLPVUnits.getUnit(var1) == var6) {
                        return null;
                     } else {
                        int var7 = FLPVLevels.getRankLevel(var2);
                        if (var6 == FLPVRanks.Subdivision.NONE && var7 < FLPVRanks.Rank.JUNIOR_LIEUTENANT.level()) {
                           return "Выговоры выписывают офицеры (от младшего лейтенанта), командиры и их замы, генерал.";
                        } else {
                           return var7 > FLPVLevels.getRankLevel(var1) ? null : "Выговор можно выписать только младшему по званию.";
                        }
                     }
                  }
               } else if (!var4.commands(var2.toString())) {
                  return "Выговоры в ЧВК выписывают командир и его замы.";
               } else if (var1.toString().equals(var4.leader)) {
                  return "Командиру ЧВК выговор не выписать.";
               } else {
                  return var4.isDeputy(var1.toString()) && !var2.toString().equals(var4.leader) ? "Заму выговор выписывает только командир ЧВК." : null;
               }
            } else {
               return "Выговор можно выписать только бойцу своей фракции.";
            }
         }
      }
   }

   private static boolean mayClear(ServerPlayer var0, UUID var1) {
      if (refusal(var0, var1) != null) {
         return false;
      } else if (var0.hasPermissions(2)) {
         return true;
      } else {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         return var2 != null && var2.isPmc() ? var0.getUUID().toString().equals(var2.leader) : leads(var0.getUUID(), FLPVTeams.teamOf(var0));
      }
   }

   public static String give(ServerPlayer var0, UUID var1, String var2) {
      String var3 = refusal(var0, var1);
      if (var3 != null) {
         return var3;
      } else {
         String var4 = var2 == null ? "" : var2.replaceAll("[§&\\p{Cntrl}]", "").trim();
         if (var4.length() > 60) {
            var4 = var4.substring(0, 60);
         }

         if (var4.length() < 5) {
            return "Напишите причину (от 5 букв).";
         } else {
            String var5 = var0.getUUID() + ">" + var1;
            long var6 = System.currentTimeMillis();
            Long var8 = LAST.get(var5);
            if (var8 != null && var6 - var8 < 600000L) {
               return "Этому бойцу вы уже выписали выговор: следующий через " + ((600000L - (var6 - var8)) / 60000L + 1L) + " мин.";
            } else {
               String var9 = var0.getGameProfile().getName();
               String var10 = nameOf(var1);
               int var11;
               synchronized (FLPVDossier.class) {
                  List var13 = state().players.computeIfAbsent(var1.toString(), var0x -> new ArrayList<>());
                  if (var13.size() >= 3) {
                     return "У бойца уже 3 выговора: дальше только КПЗ.";
                  }

                  FLPVDossier.Reprimand var14 = new FLPVDossier.Reprimand();
                  var14.ts = var6;
                  var14.by = var9;
                  var14.reason = var4;
                  var13.add(var14);
                  var11 = var13.size();
                  save();
               }

               LAST.put(var5, var6);
               FLPVServiceRecord.add(var1, "Выговор: " + var4, var9);
               FLPVTeam var19 = FLPVTeams.teamOf(var1);
               FLPVOrgs.Org var20 = FLPVOrgs.of(var1);
               boolean var21 = var20 != null && var20.isPmc();
               if (var19.isPlayable() && !var21) {
                  FLPVFactionLog.record(var19, FLPVFactionLog.Kind.OTHER, var9, var10, "выговор " + var11 + "/3: " + var4);
               }

               FLPVActionLog.log(var9, var10, "выписал выговор " + var11 + "/3", var4);
               ServerPlayer var15 = var0.server.getPlayerList().getPlayer(var1);
               if (var15 != null) {
                  var15.sendSystemMessage(
                     Component.literal(
                        "§c[Служба] §e"
                           + var9
                           + " §fвыписал вам выговор §c"
                           + var11
                           + "/3§f: "
                           + var4
                           + (var11 >= 3 ? ". §cПовышения закрыты§f, пока вы не отсидите срок в КПЗ." : "")
                     )
                  );
               }

               if (var11 >= 3 && var19.isPlayable() && !var21) {
                  for (ServerPlayer var17 : var0.server.getPlayerList().getPlayers()) {
                     if (FLPVTeams.teamOf(var17) == var19 && FLPVUnits.getUnit(var17.getUUID()) == FLPVRanks.Subdivision.VP) {
                        var17.sendSystemMessage(Component.literal("§6[Военная полиция] §fУ бойца §e" + var10 + " §f3 выговора: подлежит задержанию."));
                     }
                  }
               }

               return null;
            }
         }
      }
   }

   private static String nameOf(UUID var0) {
      return FLPVFactionApp.nameOfPlayer(var0);
   }

   private static UUID resolve(ServerPlayer var0, String var1) {
      if (var1 != null && !var1.isBlank()) {
         try {
            return UUID.fromString(var1);
         } catch (IllegalArgumentException var4) {
            ServerPlayer var3 = var0.server.getPlayerList().getPlayerByName(var1);
            return var3 == null ? null : var3.getUUID();
         }
      } else {
         return var0.getUUID();
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      UUID var3 = resolve(var0, var2.readUtf(40));
      switch (var1) {
         case 1:
            send(var0, var3);
            break;
         case 2:
            String var6 = give(var0, var3, var2.readUtf(120));
            result(var0, var6 == null, var6 == null ? "Выговор выписан." : var6);
            send(var0, var3);
            break;
         case 3:
            if (var3 == null || !mayClear(var0, var3)) {
               result(var0, false, "Снять выговоры может лидер стороны или генерал.");
               return;
            }

            int var4 = clear(var3);
            if (var4 > 0) {
               FLPVServiceRecord.add(var3, "Выговоры сняты", var0.getGameProfile().getName());
            }

            if (var4 > 0) {
               FLPVActionLog.log(var0.getGameProfile().getName(), nameOf(var3), "снял выговоры", "было " + var4);
            }

            ServerPlayer var5 = var0.server.getPlayerList().getPlayer(var3);
            if (var4 > 0 && var5 != null) {
               var5.sendSystemMessage(Component.literal("§a[Служба] §e" + var0.getGameProfile().getName() + " §fснял с вас выговоры."));
            }

            result(var0, true, "Выговоры сняты.");
            send(var0, var3);
      }
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "dos", 2, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 160);
      });
   }

   static String post(UUID var0, FLPVTeam var1) {
      FLPVOrgs.Org var2 = FLPVOrgs.of(var0);
      if (var2 != null && var2.isPmc()) {
         return var0.toString().equals(var2.leader) ? "Командир ЧВК" : (var2.isDeputy(var0.toString()) ? "Зам. командира" : "Боец");
      } else if (var0.equals(FLPVCommandRoles.generalUuid(var1))) {
         return "Генерал";
      } else if (FLPVCommandRoles.isDeputy(var0, var1)) {
         return "Зам. генерала";
      } else if (FLPVTeamLeaderManager.isTeamLeader(var0)) {
         return "Лидер стороны";
      } else if (FLPVUnits.isCommander(var0)) {
         return "Командир " + FLPVUnits.getUnit(var0).getTag();
      } else {
         return FLPVUnits.isDeputyOrHigher(var0, var1)
            ? "Зам. командира"
            : (FLPVLevels.getRankLevel(var0) >= FLPVRanks.Rank.JUNIOR_LIEUTENANT.level() ? "Офицер" : "Боец");
      }
   }

   public static void send(ServerPlayer var0, UUID var1) {
      if (var1 == null) {
         result(var0, false, "Игрок не найден.");
      } else {
         String var2 = FLPVFriendlyFire.factionOf(var0.getUUID());
         if (var1.equals(var0.getUUID()) || var0.hasPermissions(2) || !var2.isEmpty() && var2.equals(FLPVFriendlyFire.factionOf(var1))) {
            String var3 = nameOf(var1);
            FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var1, var3);
            if (var4 == null) {
               result(var0, false, "Профиль ещё загружается.");
            } else {
               FLPVTeam var5 = FLPVTeams.teamOf(var1);
               FLPVRanks.Subdivision var6 = FLPVUnits.getUnit(var1);
               FLPVOrgs.Org var7 = FLPVOrgs.of(var1);
               boolean var8 = var7 != null && var7.isPmc();
               boolean var9 = var0.server.getPlayerList().getPlayer(var1) != null;
               int var10 = var9 ? FLPVServerEvents.PLAYTIME_TICKS.getOrDefault(var1, 0) / 20 : 0;
               FLPVRoster.Member var11 = FLPVRoster.get(var1);
               List<FLPVDossier.Reprimand> var12 = of(var1);
               FLPVApps.send(var0, "dos", 1, var12x -> {
                  var12x.writeUtf(var1.toString(), 40);
                  var12x.writeUtf(var3, 32);
                  var12x.writeInt(FLPVPlayerIds.idOf(var1, var3));
                  var12x.writeUtf(clip(var8 ? "ЧВК «" + var7.name + "»" : (var5.isPlayable() ? var5.label() : "Без стороны"), 40), 40);
                  var12x.writeUtf(var8 ? "" : clip(FLPVLevels.getRank(var1).getDisplayName(), 40), 40);
                  var12x.writeUtf(var6 == FLPVRanks.Subdivision.NONE ? "" : var6.getTag(), 8);
                  var12x.writeUtf(clip(post(var1, var5), 40), 40);
                  var12x.writeLong((long)var4.playtimeSeconds + var10);
                  var12x.writeInt(var4.kills);
                  var12x.writeInt(var4.deaths);
                  var12x.writeInt(var4.kpzCount);
                  var12x.writeLong(var4.kpzSeconds);
                  var12x.writeLong(var11 == null ? 0L : var11.joined);
                  var12x.writeLong(var9 ? -1L : var4.lastSeenAt);
                  var12x.writeByte(3);
                  var12x.writeVarInt(var12.size());

                  for (FLPVDossier.Reprimand var14 : var12) {
                     var12x.writeLong(var14.ts);
                     var12x.writeUtf(clip(var14.by, 32), 32);
                     var12x.writeUtf(clip(var14.reason, 60), 60);
                  }

                  var12x.writeByte((refusal(var0, var1) == null ? 1 : 0) | (mayClear(var0, var1) ? 2 : 0));
                  var12x.writeUtf(clip(FLPVCouples.line(var1), 64), 64);
                  var12x.writeUtf(clip(FLPVCouples.since(var1), 40), 40);
               });
            }
         } else {
            result(var0, false, "Досье чужой фракции закрыто.");
         }
      }
   }

   private static String clip(String var0, int var1) {
      return var0 == null ? "" : (var0.length() > var1 ? var0.substring(0, var1) : var0);
   }

   public static synchronized void resetForTests() {
      state = new FLPVDossier.FileState();
      LAST.clear();
      FLPV.LOGGER.info("[Dossier] reset for tests");
   }

   private static final class FileState {
      Map<String, List<FLPVDossier.Reprimand>> players = new HashMap<>();
   }

   public static final class Reprimand {
      public long ts;
      public String by = "";
      public String reason = "";
   }
}
