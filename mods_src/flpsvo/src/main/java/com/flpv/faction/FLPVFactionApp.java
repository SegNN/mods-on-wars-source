package com.flpv.faction;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFines;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVUnitTreasury;
import com.flpv.kpz.FLPVKpz;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVLicenceGates;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.network.ServerNetworkHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVFactionApp {
   public static final String APP = "fac";
   public static final int C_STATE = 1;
   public static final int C_LOG = 2;
   public static final int C_KICK = 3;
   public static final int C_RANK = 4;
   public static final int C_UNIT = 5;
   public static final int C_UNIT_KICK = 6;
   public static final int C_BLANKS = 7;
   public static final int C_JOIN = 8;
   public static final int C_LEAVE = 9;
   public static final int S_STATE = 1;
   public static final int S_LOG = 2;
   public static final int S_RESULT = 3;
   public static final int S_BLANKS = 4;
   private static final int MAX_ROWS = 400;
   private static final int LOG_LINES = 150;
   private static final int BLANK_LINES = 80;
   private static final Map<UUID, long[]> PLAYTIME = new ConcurrentHashMap<>();
   public static final long REJOIN_MS = 1800000L;
   private static final Map<UUID, Long> LEFT_AT = new ConcurrentHashMap<>();

   private FLPVFactionApp() {
   }

   public static boolean isLeader(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return true;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return !var1.isPlayable() ? false : FLPVCommandRoles.isGeneral(var0.getUUID(), var1) || FLPVTeamLeaderManager.isTeamLeader(var0.getUUID());
      }
   }

   public static boolean seesJournal(ServerPlayer var0) {
      return var0.hasPermissions(2) || isLeader(var0) || FLPVFines.isMilitaryPolice(var0);
   }

   public static boolean commands(ServerPlayer var0, FLPVRanks.Subdivision var1) {
      if (var0.hasPermissions(2)) {
         return true;
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         return var2.isPlayable() && var1 != null && var1 != FLPVRanks.Subdivision.NONE ? var0.getUUID().equals(FLPVUnits.getCommander(var2, var1)) : false;
      }
   }

   private static FLPVTeam sideOf(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      return var1.isPlayable() ? var1 : FLPVTeam.RED;
   }

   private static String nameOf(UUID var0) {
      FLPVRoster.Member var1 = FLPVRoster.get(var0);
      if (var1 != null && !var1.name.isBlank()) {
         return var1.name;
      } else {
         String var2 = FLPVPlayerIds.nameOf(var0);
         return var2 == null ? var0.toString().substring(0, 8) : var2;
      }
   }

   public static String nameOfPlayer(UUID var0) {
      return nameOf(var0);
   }

   private static int playSeconds(UUID var0, String var1) {
      long var2 = System.currentTimeMillis();
      long[] var4 = PLAYTIME.get(var0);
      if (var4 != null && var2 - var4[1] < 30000L) {
         return (int)var4[0];
      } else {
         int var5 = 0;
         long var6 = 0L;

         try {
            FLPVUserDataManager.UserData var8 = FLPVUserDataManager.getUserData(var0, var1);
            if (var8 != null) {
               var5 = var8.playtimeSeconds;
               var6 = var8.lastSeenAt;
            }
         } catch (RuntimeException var9) {
         }

         PLAYTIME.put(var0, new long[]{var5, var2, var6});
         return var5;
      }
   }

   private static long lastSeen(UUID var0, String var1) {
      long[] var2 = PLAYTIME.get(var0);
      if (var2 == null || var2.length < 3) {
         playSeconds(var0, var1);
         var2 = PLAYTIME.get(var0);
      }

      return var2 != null && var2.length >= 3 ? var2[2] : 0L;
   }

   public static void sendState(ServerPlayer var0, int var1) {
      FLPVTeam var2 = sideOf(var0);
      FLPVRoster.syncOnline(var0.server);
      if (var1 < 0) {
         FLPVRanks.Subdivision var3 = FLPVUnits.getUnit(var0.getUUID());
         var1 = var3 == FLPVRanks.Subdivision.NONE ? 1 : var3.getId();
      }

      FLPVRanks.Subdivision var15 = var1 <= 0 ? FLPVRanks.Subdivision.NONE : FLPVRanks.Subdivision.byId(var1);
      boolean var4 = var15 != FLPVRanks.Subdivision.NONE;
      boolean var5 = var4 ? commands(var0, var15) : isLeader(var0);
      List<Entry<UUID, FLPVRoster.Member>> var6 = FLPVRoster.members(var2);
      int var7 = 0;
      int var8 = 0;
      ArrayList<Entry<UUID, FLPVRoster.Member>> var9 = new ArrayList<>();

      for (Entry var11 : var6) {
         if (!FLPVPmcFaction.isMember((UUID)var11.getKey()) && (!var4 || FLPVUnits.getUnit((UUID)var11.getKey()) == var15)) {
            var8++;
            boolean var12 = var0.server.getPlayerList().getPlayer((UUID)var11.getKey()) != null;
            if (var12) {
               var7++;
            }

            if (var9.size() < 400) {
               var9.add(var11);
            }
         }
      }

      int var16 = 0;

      for (int var17 = 1; var17 <= 6; var17++) {
         if (FLPVUnits.getCommander(var2, FLPVRanks.Subdivision.byId(var17)) != null) {
            var16++;
         }
      }

      int var18 = var7;
      int var19 = var8;
      int var13 = var16;
      UUID var14 = var4 ? FLPVUnits.getCommander(var2, var15) : null;
      FLPVApps.send(var0, "fac", 1, var10 -> {
         var10.writeByte(var4 ? var15.getId() : 0);
         var10.writeUtf(var2.label(), 40);
         var10.writeUtf(var4 ? var15.getFullName() : "Армия стороны", 60);
         var10.writeBoolean(var5);
         var10.writeInt(var18);
         var10.writeInt(var19);
         var10.writeInt(var13);
         var10.writeLong(FLPVTreasury.dollars(var2));
         var10.writeInt(FLPVMaterials.faction(var2));
         var10.writeLong(var4 ? FLPVUnitTreasury.dollars(var2, var15) : 0L);
         var10.writeInt(var4 ? FLPVUnitTreasury.materials(var2, var15) : 0);
         var10.writeUtf(var14 == null ? "" : nameOf(var14), 32);
         var10.writeByte(FLPVUnits.getUnit(var0.getUUID()).getId());
         var10.writeVarInt(var9.size());

         for (Entry var12x : var9) {
            UUID var13x = (UUID)var12x.getKey();
            String var14x = nameOf(var13x);
            var10.writeUtf(var13x.toString(), 40);
            var10.writeUtf(var14x, 32);
            var10.writeInt(FLPVPlayerIds.idOf(var13x, var14x));
            var10.writeByte(FLPVLevels.getRankLevel(var13x));
            var10.writeByte(FLPVUnits.getUnit(var13x).getId());
            var10.writeInt(playSeconds(var13x, var14x));
            boolean var15x = var0.server.getPlayerList().getPlayer(var13x) != null;
            var10.writeBoolean(var15x);
            short var16x = 0;
            if (FLPVCommandRoles.isGeneral(var13x, var2) || FLPVTeamLeaderManager.isTeamLeader(var13x)) {
               var16x |= 1;
            }

            if (FLPVUnits.isCommander(var13x)) {
               var16x |= 2;
            }

            if (FLPVKpz.isCuffed(var13x)) {
               var16x |= 4;
            }

            if (FLPVKpz.isJailed(var13x)) {
               var16x |= 8;
            }

            if (FLPVOrgs.isMemberOf(var13x, "sso")) {
               var16x |= 16;
            }

            if (FLPVOrgs.isMemberOf(var13x, "pmc")) {
               var16x |= 32;
            }

            if (FLPVPromotion.isReadyForPromotion(var13x)) {
               var16x |= 64;
            }

            if (mayPromote(var0, var13x)) {
               var16x |= 128;
            }

            var10.writeByte(var16x);
         }

         var10.writeByte(seesJournal(var0) ? 1 : 0);
         var10.writeVarInt(var9.size());

         for (Entry var19x : var9) {
            var10.writeLong(lastSeen((UUID)var19x.getKey(), nameOf((UUID)var19x.getKey())));
         }

         var10.writeVarInt(var4 ? FLPVUnitLimits.limit(var2, var15) : 0);

         for (Entry var20 : var9) {
            var10.writeByte(FLPVDossier.count((UUID)var20.getKey()));
         }
      });
   }

   public static void sendLog(ServerPlayer var0) {
      FLPVTeam var1 = sideOf(var0);
      List<FLPVFactionLog.Entry> var2 = seesJournal(var0) ? FLPVFactionLog.latest(var1, 150) : List.<FLPVFactionLog.Entry>of();
      FLPVApps.send(var0, "fac", 2, var1x -> {
         var1x.writeVarInt(var2.size());

         for (FLPVFactionLog.Entry var3 : var2) {
            var1x.writeLong(var3.ts);
            var1x.writeByte(var3.kind);
            var1x.writeUtf(var3.actor, 40);
            var1x.writeUtf(var3.target, 40);
            var1x.writeUtf(var3.text, 100);
         }
      });
   }

   public static void sendBlanks(ServerPlayer var0) {
      FLPVTeam var1 = sideOf(var0);
      List<FLPVBlanks.Blank> var2 = seesJournal(var0) ? FLPVBlanks.latest(var1, 80, -1) : List.<FLPVBlanks.Blank>of();
      FLPVApps.send(var0, "fac", 4, var1x -> {
         var1x.writeVarInt(var2.size());

         for (FLPVBlanks.Blank var3 : var2) {
            var1x.writeInt(var3.id);
            var1x.writeLong(var3.ts);
            var1x.writeByte(var3.kind);
            var1x.writeUtf(var3.subject, 32);
            var1x.writeUtf(var3.subjectWritten, 40);
            var1x.writeUtf(var3.officer, 32);
            var1x.writeUtf(var3.officerWritten, 40);
            var1x.writeUtf(var3.reason, 120);
            var1x.writeUtf(var3.article, 60);
            var1x.writeUtf(var3.notes, 200);
            var1x.writeInt(var3.minutes);
            var1x.writeInt(var3.amount);
         }
      });
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "fac", 3, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 120);
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var0.hasPermissions(2) || FLPVTeams.teamOf(var0).isPlayable()) {
         switch (var1) {
            case 1:
               sendState(var0, var2.readByte());
               break;
            case 2:
               sendLog(var0);
               break;
            case 3:
               String var10 = kick(var0, parse(var2.readUtf(40)));
               result(var0, var10 == null, var10 == null ? "Исключён из фракции." : var10);
               if (var10 == null) {
                  sendState(var0, 0);
               }
               break;
            case 4:
               UUID var9 = parse(var2.readUtf(40));
               byte var14 = var2.readByte();
               String var16 = rank(var0, var9, var14);
               result(var0, var16 == null, var16 == null ? (var14 > 0 ? "Звание повышено." : "Звание понижено.") : var16);
               if (var16 == null) {
                  sendState(var0, 0);
               }
               break;
            case 5:
               UUID var8 = parse(var2.readUtf(40));
               byte var13 = var2.readByte();
               String var15 = setUnit(var0, var8, var13);
               result(var0, var15 == null, var15 == null ? "Подразделение изменено." : var15);
               if (var15 == null) {
                  sendState(var0, 0);
               }
               break;
            case 6:
               UUID var7 = parse(var2.readUtf(40));
               byte var12 = var2.readByte();
               String var5 = unitKick(var0, var7, FLPVRanks.Subdivision.byId(var12));
               result(var0, var5 == null, var5 == null ? "Исключён из подразделения." : var5);
               if (var5 == null) {
                  sendState(var0, var12);
               }
               break;
            case 7:
               sendBlanks(var0);
               break;
            case 8:
               byte var6 = var2.readByte();
               String var11 = joinUnit(var0, FLPVRanks.Subdivision.byId(var6));
               result(var0, var11 == null, var11 == null ? "Вы вступили в подразделение." : var11);
               sendState(var0, var6);
               break;
            case 9:
               FLPVRanks.Subdivision var3 = FLPVUnits.getUnit(var0.getUUID());
               String var4 = leaveUnit(var0);
               result(var0, var4 == null, var4 == null ? "Вы покинули подразделение." : var4);
               sendState(var0, var3 == null ? 0 : var3.getId());
         }
      }
   }

   public static String joinUnit(ServerPlayer var0, FLPVRanks.Subdivision var1) {
      if (var1 != null && var1 != FLPVRanks.Subdivision.NONE) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            return "Сначала вступите в сторону.";
         } else if (FLPVOrgs.of(var0.getUUID()) != null) {
            return "Бойцы ЧВК и ССО в подразделения не вступают.";
         } else if (FLPVLevels.getRankLevel(var0.getUUID()) < 0) {
            return "В подразделение вступают со звания рядового.";
         } else {
            FLPVRanks.Subdivision var3 = FLPVUnits.getUnit(var0.getUUID());
            if (var3 == var1) {
               return "Вы уже в этом подразделении.";
            } else if (var3 != null && var3 != FLPVRanks.Subdivision.NONE) {
               return "Вы уже в подразделении " + var3.getTag() + ": сначала покиньте его.";
            } else if (var1 == FLPVRanks.Subdivision.VP) {
               return "В военную полицию принимают только по приглашению её командира.";
            } else {
               Long var4 = LEFT_AT.get(var0.getUUID());
               if (var4 != null && System.currentTimeMillis() - var4 < 1800000L) {
                  return "Вы недавно покинули подразделение: вступить можно через "
                     + ((1800000L - (System.currentTimeMillis() - var4)) / 60000L + 1L)
                     + " мин.";
               } else {
                  String var5 = FLPVUnitLimits.refusal(var2, var1);
                  if (var5 != null) {
                     return var5;
                  } else {
                     String var6 = FLPVLicenceGates.unitJoinRefusal(var0, var0.getUUID(), var1);
                     if (var6 != null) {
                        return var6;
                     } else {
                        String var7 = var0.getGameProfile().getName();
                        FLPVFactionLog.asActor(var7, () -> FLPVUnits.setUnit(var0.getUUID(), var1));
                        ServerNetworkHelper.sendUnitsToAll(var0.server);
                        var0.refreshTabListName();
                        FLPVActionLog.log(var7, var1.getTag(), "вступил в подразделение (сам)", var1.getFullName());
                        var0.sendSystemMessage(
                           Component.literal(
                              "§6[Подразделение] §fВы вступили в §e" + var1.getFullName() + " §7[" + var1.getTag() + "]§f. Бонусы подразделения действуют."
                           )
                        );
                        UUID var8 = FLPVUnits.getCommander(var2, var1);
                        ServerPlayer var9 = var8 == null ? null : var0.server.getPlayerList().getPlayer(var8);
                        if (var9 != null) {
                           var9.sendSystemMessage(Component.literal("§6[Подразделение] §e" + var7 + " §fвступил в ваше подразделение."));
                        }

                        return null;
                     }
                  }
               }
            }
         }
      } else {
         return "Выберите подразделение.";
      }
   }

   public static String leaveUnit(ServerPlayer var0) {
      FLPVRanks.Subdivision var1 = FLPVUnits.getUnit(var0.getUUID());
      if (var1 == null || var1 == FLPVRanks.Subdivision.NONE) {
         return "Вы не в подразделении.";
      } else if (FLPVUnits.isCommander(var0.getUUID())) {
         return "Командир не может просто уйти: снять его может лидер стороны.";
      } else {
         String var2 = var0.getGameProfile().getName();
         FLPVFactionLog.asActor(var2, () -> FLPVUnits.removeUnit(var0.getUUID()));
         LEFT_AT.put(var0.getUUID(), System.currentTimeMillis());
         ServerNetworkHelper.sendUnitsToAll(var0.server);
         var0.refreshTabListName();
         FLPVActionLog.log(var2, var1.getTag(), "покинул подразделение", var1.getFullName());
         return null;
      }
   }

   public static void resetJoinForTests() {
      LEFT_AT.clear();
   }

   private static UUID parse(String var0) {
      try {
         return UUID.fromString(var0);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   private static boolean sameSide(ServerPlayer var0, UUID var1) {
      FLPVRoster.Member var2 = FLPVRoster.get(var1);
      return var2 != null && var2.team.equals(sideOf(var0).configName());
   }

   private static String protectedFrom(ServerPlayer var0, UUID var1) {
      if (var0.hasPermissions(2)) {
         return null;
      } else {
         FLPVTeam var2 = sideOf(var0);
         if (var2.isPlayable() && FLPVCommandRoles.isGeneral(var0.getUUID(), var2)) {
            return null;
         } else if (!FLPVUnits.isCommander(var1) && (!var2.isPlayable() || !FLPVCommandRoles.isGeneral(var1, var2))) {
            return FLPVLevels.getRankLevel(var1) >= FLPVLevels.getRankLevel(var0.getUUID())
               ? "Лидер не может снимать или понижать бойца своего звания и выше."
               : null;
         } else {
            return "Командиров подразделений и генерала снимает только генерал или администрация.";
         }
      }
   }

   public static String kick(ServerPlayer var0, UUID var1) {
      if (var1 == null || !sameSide(var0, var1)) {
         return "Такого военнослужащего нет.";
      } else if (!isLeader(var0)) {
         return "Исключать из фракции может только лидер.";
      } else if (var1.equals(var0.getUUID())) {
         return "Себя исключить нельзя.";
      } else {
         String var2 = protectedFrom(var0, var1);
         if (var2 != null) {
            return var2;
         } else {
            FLPVTeam var3 = sideOf(var0);
            String var4 = nameOf(var1);
            FLPVFactionLog.asActor(var0.getGameProfile().getName(), () -> {
               FLPVUnits.removeUnit(var1);
               FLPVRoster.remove(var1);
               FLPVServiceRecord.add(var1, "Исключён из фракции");
               FLPVFactionLog.record(var3, FLPVFactionLog.Kind.KICK, var0.getGameProfile().getName(), var4, "исключён из фракции");
            });
            ServerPlayer var5 = var0.server.getPlayerList().getPlayer(var1);
            if (var5 != null) {
               FLPVServerEvents.changeTeam(var5, FLPVTeam.NONE);
               var5.sendSystemMessage(Component.literal("§c[Фракция] §fВас исключили из фракции."));
            } else {
               FLPVTeams.clearTeam(var1);
            }

            return null;
         }
      }
   }

   public static String rank(ServerPlayer var0, UUID var1, int var2) {
      if (var2 > 0) {
         return promote(var0, var1);
      } else if (var1 == null || !sameSide(var0, var1)) {
         return "Такого военнослужащего нет.";
      } else if (!isLeader(var0)) {
         return "Менять звания может только лидер.";
      } else if (var1.equals(var0.getUUID()) && !var0.hasPermissions(2)) {
         return "Звание себе менять нельзя.";
      } else {
         if (!var1.equals(var0.getUUID())) {
            String var3 = protectedFrom(var0, var1);
            if (var3 != null) {
               return var3;
            }
         }

         int var6 = FLPVLevels.getRankLevel(var1);
         int var4 = Math.max(0, Math.min(14, var6 + (var2 > 0 ? 1 : -1)));
         if (var4 == var6) {
            return var2 > 0 ? "Выше звания нет." : "Ниже звания нет.";
         } else {
            String var5 = var0.getGameProfile().getName();
            FLPVFactionLog.asActor(var5, () -> FLPVLevels.setRankLevel(var1, var4));
            return null;
         }
      }
   }

   public static boolean mayPromote(ServerPlayer var0, UUID var1) {
      return whyNotPromote(var0, var1) == null;
   }

   private static String whyNotPromote(ServerPlayer var0, UUID var1) {
      if (var1 != null && sameSide(var0, var1)) {
         if (var1.equals(var0.getUUID())) {
            return "Звание себе менять нельзя.";
         } else {
            int var2 = FLPVLevels.getRankLevel(var1);
            if (var2 >= 14) {
               return "Выше звания нет.";
            } else if (isLeader(var0)) {
               return null;
            } else {
               FLPVTeam var3 = FLPVTeams.teamOf(var0);
               FLPVRanks.Subdivision var4 = FLPVRanks.Subdivision.NONE;

               for (FLPVRanks.Subdivision var8 : FLPVRanks.Subdivision.values()) {
                  if (var8 != FLPVRanks.Subdivision.NONE && var0.getUUID().equals(FLPVUnits.getCommander(var3, var8))) {
                     var4 = var8;
                  }
               }

               if (var4 == FLPVRanks.Subdivision.NONE) {
                  return "Повышают генерал и командиры подразделений.";
               } else if (var2 == 0) {
                  return null;
               } else if (FLPVUnits.getUnit(var1) != var4) {
                  return "Командир повышает новобранцев и бойцов своего подразделения.";
               } else {
                  return var2 + 1 >= FLPVLevels.getRankLevel(var0.getUUID()) ? "Командир не может повысить до своего звания и выше. Дальше — генерал." : null;
               }
            }
         }
      } else {
         return "Повышать можно только бойца своей стороны.";
      }
   }

   public static String promote(ServerPlayer var0, UUID var1) {
      String var2 = whyNotPromote(var0, var1);
      if (var2 != null) {
         return var2;
      } else if (FLPVDossier.count(var1) >= 3) {
         return "У бойца 3 выговора: повышение закрыто, пока он не отсидит срок в КПЗ.";
      } else if (!FLPVPromotion.isReadyForPromotion(var1)) {
         return "В отчётной книге закрыты не все задания — повысить пока нельзя.";
      } else {
         int var3 = FLPVLevels.getRankLevel(var1) + 1;
         FLPVFactionLog.asActor(var0.getGameProfile().getName(), () -> FLPVLevels.setRankLevel(var1, var3));
         return null;
      }
   }

   public static String promoteByRadial(ServerPlayer var0, UUID var1) {
      return promote(var0, var1);
   }

   public static String setUnit(ServerPlayer var0, UUID var1, int var2) {
      if (var1 == null || !sameSide(var0, var1)) {
         return "Такого военнослужащего нет.";
      } else if (!isLeader(var0)) {
         return "Переводить между подразделениями может только лидер.";
      } else if (var1.equals(var0.getUUID()) && !var0.hasPermissions(2)) {
         return "Себя переводить нельзя: подразделение назначает другой лидер или оператор.";
      } else {
         FLPVRanks.Subdivision var3 = FLPVRanks.Subdivision.byId(var2);
         if (FLPVLicenceGates.testIgnoreOp || !var0.hasPermissions(2)) {
            if (var3 != FLPVRanks.Subdivision.NONE && FLPVLevels.getRankLevel(var1) < 0) {
               return "Новобранцев в подразделение не берут: нужно звание не ниже рядового.";
            }

            if (var3 != FLPVRanks.Subdivision.NONE && var3 != FLPVUnits.getUnit(var1)) {
               String var4 = FLPVUnitLimits.refusal(FLPVTeams.teamOf(var1), var3);
               if (var4 != null) {
                  return var4;
               }
            }
         }

         String var5 = var0.getGameProfile().getName();
         FLPVFactionLog.asActor(var5, () -> FLPVUnits.setUnit(var1, var3));
         return null;
      }
   }

   public static String unitKick(ServerPlayer var0, UUID var1, FLPVRanks.Subdivision var2) {
      if (var1 == null || !sameSide(var0, var1)) {
         return "Такого военнослужащего нет.";
      } else if (var2 == null || var2 == FLPVRanks.Subdivision.NONE) {
         return "Выберите подразделение.";
      } else if (!commands(var0, var2)) {
         return "Исключать из подразделения может только его командир.";
      } else if (FLPVUnits.getUnit(var1) != var2) {
         return "Он не в этом подразделении.";
      } else if (var1.equals(var0.getUUID())) {
         return "Себя исключить нельзя.";
      } else {
         String var3 = var0.getGameProfile().getName();
         FLPVFactionLog.asActor(var3, () -> FLPVUnits.removeUnit(var1));
         return null;
      }
   }
}
