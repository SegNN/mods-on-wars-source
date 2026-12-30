package com.flpv.org;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVUnitTreasury;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVOrgApp {
   public static final String APP = "org";
   public static final int C_STATE = 1;
   public static final int C_CREATE = 2;
   public static final int C_KICK = 3;
   public static final int C_LEAVE = 4;
   public static final int C_RENAME = 5;
   public static final int C_FLAG = 6;
   public static final int C_DEPOSIT = 7;
   public static final int C_WITHDRAW = 8;
   public static final int C_DISBAND = 9;
   public static final int C_CONTRACTS = 10;
   public static final int C_ORDER = 11;
   public static final int C_TAKE = 12;
   public static final int C_DROP = 13;
   public static final int C_DONE = 14;
   public static final int C_CANCEL = 15;
   public static final int C_RES_STATE = 16;
   public static final int C_RES_UNLOCK = 17;
   public static final int C_CUSTOM_FLAG = 18;
   public static final int C_PMC_RANK = 19;
   public static final int C_UNITS = 20;
   public static final int C_PMC_TRANSFER = 21;
   public static final int C_PMC_SET_RANK = 22;
   public static final int C_PMC_UNIT = 23;
   public static final int C_PMC_UNIT_CMD = 24;
   public static final int C_DEPUTY = 25;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int S_CONTRACTS = 3;
   public static final int S_RESEARCH = 5;
   public static final int S_UNITS = 6;
   private static final int MAX_ROWS = 80;
   public static boolean testNoCooldown;
   private static final Map<UUID, Long> LAST_MONEY = new ConcurrentHashMap<>();

   private FLPVOrgApp() {
   }

   private static boolean tooOften(ServerPlayer var0) {
      if (testNoCooldown) {
         return false;
      } else {
         long var1 = System.currentTimeMillis();
         Long var3 = LAST_MONEY.put(var0.getUUID(), var1);
         return var3 != null && var1 - var3 < 1000L;
      }
   }

   private static void result(ServerPlayer var0, String var1, String var2) {
      FLPVApps.send(var0, "org", 2, var2x -> {
         var2x.writeBoolean(var1 == null);
         String var3 = var1 == null ? var2 : var1;
         var2x.writeUtf(var3.length() > 120 ? var3.substring(0, 119) + "…" : var3, 120);
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if ((var1 == 5 || var1 == 6 || var1 == 18 || var1 == 7 || var1 == 8 || var1 == 17) && tooOften(var0)) {
         result(var0, "Не так часто: подождите секунду.", "");
      } else {
         switch (var1) {
            case 1:
               sendState(var0);
               break;
            case 2:
               String var31 = var2.readUtf(8);
               String var40 = var2.readUtf(40);
               String var48 = var2.readUtf(16);
               byte[] var51 = var2.isReadable() ? var2.readByteArray(384) : new byte[0];
               String var7 = FLPVOrgs.create(var0, var31, var40, var48, var51);
               result(var0, var7, "Организация создана.");
               sendState(var0);
               break;
            case 3:
               UUID var30 = parse(var2.readUtf(40));
               String var39 = var30 == null ? "Такого бойца нет." : FLPVOrgs.kick(var0, var30);
               result(var0, var39, "Исключён.");
               sendState(var0);
               break;
            case 4:
               String var29 = FLPVOrgs.leave(var0);
               result(var0, var29, "Вы вышли из организации.");
               sendState(var0);
               break;
            case 5:
               String var28 = FLPVOrgs.rename(var0, var2.readUtf(40));
               result(var0, var28, "Название изменено.");
               sendState(var0);
               break;
            case 6:
               String var27 = FLPVOrgs.setFlag(var0, var2.readUtf(16));
               result(var0, var27, "Флаг изменён.");
               sendState(var0);
               break;
            case 7:
               long var26 = Math.max(0L, var2.readLong());
               int var47 = Math.max(0, var2.readInt());
               String var50 = FLPVOrgs.deposit(var0, var26, var47);
               result(var0, var50, "В казну внесено.");
               sendState(var0);
               break;
            case 8:
               long var25 = Math.max(0L, var2.readLong());
               int var46 = Math.max(0, var2.readInt());
               String var49 = FLPVOrgs.withdraw(var0, var25, var46);
               result(var0, var49, "Снято с казны.");
               sendState(var0);
               break;
            case 9:
               FLPVOrgs.Org var24 = FLPVOrgs.of(var0.getUUID());
               String var38 = var24 == null ? "Вы не состоите в организации." : FLPVOrgs.disband(var0, var24);
               result(var0, var38, "Организация распущена.");
               sendState(var0);
               break;
            case 10:
               sendContracts(var0);
               break;
            case 11:
               String var23 = var2.readUtf(16);
               String var37 = var2.readUtf(60);
               String var45 = var2.readUtf(200);
               long var6 = var2.readLong();
               int var8 = var2.readInt();
               int var9 = var2.readInt();
               int var10 = var2.isReadable(4) ? var2.readInt() : var9 * 60;
               String var11 = FLPVContracts.createMinutes(var0, var23, var37, var45, var6, var8, var10);
               result(var0, var11, "Контракт заказан.");
               sendContracts(var0);
               break;
            case 12:
               String var22 = FLPVContracts.take(var0, var2.readInt());
               result(var0, var22, "Контракт взят.");
               sendContracts(var0);
               sendState(var0);
               break;
            case 13:
               String var21 = FLPVContracts.drop(var0, var2.readInt());
               result(var0, var21, "Вы отказались от контракта.");
               sendContracts(var0);
               break;
            case 14:
               String var20 = FLPVContracts.complete(var0, var2.readInt());
               result(var0, var20, "Контракт закрыт, награда выплачена.");
               sendContracts(var0);
               break;
            case 15:
               String var19 = FLPVContracts.cancel(var0, var2.readInt());
               result(var0, var19, "Контракт отменён, залог возвращён.");
               sendContracts(var0);
               break;
            case 16:
               FLPVOrgResearch.sendState(var0);
               break;
            case 17:
               String var18 = FLPVOrgResearch.unlock(var0, var2.readUtf(120));
               result(var0, var18, "Открыто!");
               FLPVOrgResearch.sendState(var0);
               sendState(var0);
               break;
            case 18:
               String var17 = FLPVOrgs.setCustomFlag(var0, var2.readByteArray(384));
               result(var0, var17, "Свой флаг сохранён.");
               sendState(var0);
               break;
            case 19:
               UUID var16 = parse(var2.readUtf(40));
               byte var36 = var2.readByte();
               String var44 = var16 == null ? "Игрок не найден." : FLPVOrgs.changePmcRank(var0, var16, var36);
               result(var0, var44, "Звание изменено.");
               sendState(var0);
               break;
            case 20:
               sendUnits(var0);
               break;
            case 21:
               UUID var15 = parse(var2.readUtf(40));
               String var35 = var15 == null ? "Игрок не найден." : FLPVOrgs.transferLeader(var0, var15);
               result(var0, var35, "Командование передано.");
               sendState(var0);
               break;
            case 22:
               UUID var14 = parse(var2.readUtf(40));
               byte var34 = var2.readByte();
               String var43 = var14 == null ? "Игрок не найден." : FLPVOrgs.setPmcRank(var0.server, var0, var0.getGameProfile().getName(), var14, var34);
               result(var0, var43, "Звание выдано.");
               sendState(var0);
               break;
            case 23:
               UUID var13 = parse(var2.readUtf(40));
               byte var33 = var2.readByte();
               String var42 = var13 == null
                  ? "Игрок не найден."
                  : FLPVOrgs.setPmcUnit(var0.server, var0, var0.getGameProfile().getName(), var13, FLPVRanks.Subdivision.byId(var33));
               result(var0, var42, var33 == 0 ? "Снят с подразделения." : "Зачислен в подразделение.");
               sendState(var0);
               sendUnits(var0);
               break;
            case 24:
               UUID var12 = parse(var2.readUtf(40));
               boolean var32 = var2.readBoolean();
               String var41 = var12 == null ? "Игрок не найден." : FLPVOrgs.setPmcUnitCommander(var0.server, var0, var0.getGameProfile().getName(), var12, var32);
               result(var0, var41, var32 ? "Командир подразделения назначен." : "Командир подразделения снят.");
               sendState(var0);
               sendUnits(var0);
               break;
            case 25:
               UUID var3 = parse(var2.readUtf(40));
               boolean var4 = var2.readBoolean();
               String var5 = var3 == null ? "Игрок не найден." : FLPVOrgs.setDeputyByLeader(var0, var3, var4);
               result(var0, var5, var4 ? "Зам командира назначен." : "Зам командира снят.");
               sendState(var0);
         }
      }
   }

   private static UUID parse(String var0) {
      try {
         return UUID.fromString(var0);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   public static void sendState(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
      if (var1 != null) {
         boolean var12 = var0.getUUID().toString().equals(var1.leader);
         boolean var13 = var1.isDeputy(var0.getUUID().toString());
         ArrayList<String> var14 = new ArrayList<>();

         for (String var17 : var1.members.keySet()) {
            if (var1.isDeputy(var17)) {
               var14.add(var17);
            }
         }

         UUID var16 = var1.leaderId();
         String var18 = var16 == null ? "" : memberName(var1, var16);
         ArrayList<UUID> var7 = new ArrayList<>();

         for (String var9 : var1.members.keySet()) {
            UUID var10 = parse(var9);
            if (var10 != null && var7.size() < 80) {
               var7.add(var10);
            }
         }

         List<FLPVOrgs.LogLine> var19 = var1.log.size() > 40 ? var1.log.subList(var1.log.size() - 40, var1.log.size()) : var1.log;
         FLPVTeam var20 = var1.side();
         long var21 = FLPVOrgs.nextPayday(var1, var0.getUUID());
         FLPVApps.send(var0, "org", 1, var11 -> {
            var11.writeBoolean(true);
            var11.writeUtf(var1.id, 16);
            var11.writeUtf(var1.type, 8);
            var11.writeUtf(var1.name, 40);
            var11.writeUtf(var1.flag, 16);
            var11.writeByteArray("custom".equals(var1.flag) ? OrgFlag.decode(var1.flagData) : new byte[0]);
            var11.writeUtf(var20.isPlayable() ? var20.label() : "", 40);
            var11.writeBoolean(var12);
            var11.writeUtf(var18, 32);
            var11.writeLong(var1.dollars);
            var11.writeInt(var1.materials);
            var11.writeInt(var1.recruits());
            var11.writeInt(FLPVOrgs.maxRecruits(var1));
            var11.writeInt(FLPVOrgs.payday(var1));
            var11.writeLong(var21);
            var11.writeInt(FLPVOrgs.config().paydayHours);
            var11.writeUtf(var1.patchId, 64);
            var11.writeBoolean(var1.painted);
            var11.writeVarInt(var7.size());

            for (UUID var13x : var7) {
               String var14x = memberName(var1, var13x);
               FLPVOrgs.Stat var15 = FLPVOrgs.stat(var13x, var14x);
               var11.writeUtf(var13x.toString(), 40);
               var11.writeUtf(var14x, 32);
               var11.writeInt(FLPVPlayerIds.idOf(var13x, var14x));
               var11.writeByte(var1.isPmc() ? FLPVOrgs.pmcRank(var13x) : FLPVLevels.getRankLevel(var13x));
               var11.writeByte(FLPVUnits.getUnit(var13x).getId());
               var11.writeInt(var15.seconds());
               var11.writeBoolean(var0.server.getPlayerList().getPlayer(var13x) != null);
               var11.writeBoolean(var13x.toString().equals(var1.leader));
               var11.writeInt(var15.kills());
               var11.writeInt(var15.deaths());
            }

            var11.writeVarInt(var19.size());

            for (int var16x = var19.size() - 1; var16x >= 0; var16x--) {
               FLPVOrgs.LogLine var19x = (FLPVOrgs.LogLine)var19.get(var16x);
               var11.writeLong(var19x.ts);
               var11.writeUtf(var19x.who, 32);
               var11.writeUtf(var19x.text, 100);
            }

            var11.writeBoolean(var13);
            var11.writeVarInt(var14.size());

            for (String var20x : var14) {
               var11.writeUtf(var20x, 40);
            }

            ArrayList<String> var18x = new ArrayList<>();

            for (String var23 : var1.members.keySet()) {
               if (FLPVOrgs.isUnitCommander(var1, var23)) {
                  var18x.add(var23);
               }
            }

            var11.writeVarInt(var18x.size());

            for (String var24 : var18x) {
               var11.writeUtf(var24, 40);
            }
         });
      } else {
         FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         boolean var3 = var0.hasPermissions(2);
         boolean var4 = var2 != null && var2.pmc || var3;
         boolean var5 = var2 != null && var2.elite || var3;
         FLPVTeam var6 = FLPVTeams.teamOf(var0);
         FLPVApps.send(var0, "org", 1, var3x -> {
            var3x.writeBoolean(false);
            var3x.writeBoolean(var4);
            var3x.writeBoolean(var5);
            var3x.writeUtf(var6.isPlayable() ? var6.label() : "", 40);
         });
      }
   }

   private static void sendUnits(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
      if (var1 != null && var1.isPmc()) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         int[] var3 = new int[FLPVRanks.Subdivision.values().length + 1];

         for (String var5 : var1.members.keySet()) {
            UUID var6 = parse(var5);
            if (var6 != null) {
               FLPVRanks.Subdivision var7 = FLPVUnits.getUnit(var6);
               if (var7 != FLPVRanks.Subdivision.NONE && var7.getId() < var3.length) {
                  var3[var7.getId()]++;
               }
            }
         }

         FLPVApps.send(var0, "org", 6, var3x -> {
            var3x.writeUtf(var2.isPlayable() ? var2.label() : "", 40);
            byte var4 = 6;
            var3x.writeByte(var4);

            for (int var5x = 1; var5x <= var4; var5x++) {
               FLPVRanks.Subdivision var6x = FLPVRanks.Subdivision.byId(var5x);
               String var7x = FLPVOrgs.unitCommanderName(var1, var6x);
               var3x.writeByte(var5x);
               var3x.writeUtf(var7x, 32);
               var3x.writeVarInt(var3[var5x]);
               var3x.writeLong(var2.isPlayable() ? FLPVUnitTreasury.dollars(var2, var6x) : 0L);
               var3x.writeInt(var2.isPlayable() ? FLPVUnitTreasury.materials(var2, var6x) : 0);
            }
         });
      }
   }

   private static String memberName(FLPVOrgs.Org var0, UUID var1) {
      FLPVOrgs.Member var2 = var0.members.get(var1.toString());
      if (var2 != null && !var2.name.isEmpty()) {
         return var2.name;
      } else {
         String var3 = FLPVPlayerIds.nameOf(var1);
         return var3 == null ? var1.toString().substring(0, 8) : var3;
      }
   }

   public static void sendContracts(ServerPlayer var0) {
      boolean var1 = FLPVContracts.visibleFor(var0);
      FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
      boolean var3 = var2 != null && var2.isPmc() && var2.commands(var0.getUUID().toString());
      FLPVTeam var4 = FLPVTeams.teamOf(var0);
      List<FLPVContracts.Contract> var5 = var1 ? FLPVContracts.visibleList(var0) : new ArrayList<>();
      FLPVApps.send(var0, "org", 3, var6 -> {
         var6.writeBoolean(var1);
         var6.writeBoolean(FLPVContracts.canOrder(var0));
         var6.writeBoolean(var3);
         var6.writeInt(var2 == null ? 0 : FLPVContracts.takenBy(var2.id));
         var6.writeInt(3);
         var6.writeLong(var4.isPlayable() ? FLPVTreasury.dollars(var4) : 0L);
         var6.writeInt(var4.isPlayable() ? FLPVMaterials.faction(var4) : 0);
         var6.writeVarInt(var5.size());

         for (FLPVContracts.Contract var8 : var5) {
            var6.writeInt(var8.id);
            var6.writeUtf(var8.faction, 8);
            FLPVTeam var9 = var8.side();
            var6.writeUtf(var9.isPlayable() ? var9.label() : "", 40);
            var6.writeUtf(var8.creator, 32);
            var6.writeUtf(var8.kind, 16);
            var6.writeUtf(var8.title, 60);
            var6.writeUtf(var8.desc, 200);
            var6.writeLong(var8.dollars);
            var6.writeInt(var8.materials);
            var6.writeLong(var8.created);
            var6.writeLong(var8.expires);
            var6.writeUtf(var8.status, 12);
            var6.writeUtf(var8.orgName, 40);
            var6.writeBoolean(var2 != null && var2.id.equals(var8.orgId));
            var6.writeBoolean(var4.isPlayable() && var8.faction.equals(var4.configName()));
         }
      });
   }
}
