package com.flpv.server.admin;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTreasury;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVTeams;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVAdminFactions {
   public static final String APP = "admf";
   public static final int C_LIST = 1;
   public static final int C_ACT = 2;
   public static final int C_MEMBERS = 3;
   public static final int S_LIST = 1;
   public static final int S_MEMBERS = 2;
   public static final int S_RESULT = 3;

   private FLPVAdminFactions() {
   }

   private static boolean staff(ServerPlayer var0) {
      return var0 != null && var0.hasPermissions(2) && FLPVAuthStorage.isAuthenticated(var0.getUUID());
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (staff(var0)) {
         switch (var1) {
            case 1:
               sendList(var0);
               break;
            case 2:
               String var3 = var2.readUtf(40);
               String var4 = var2.readUtf(24);
               String var5 = var2.readUtf(48);
               long var6 = var2.readLong();
               String var8 = act(var0, var3, var4, var5, var6);
               FLPVApps.send(var0, "admf", 3, var1x -> {
                  var1x.writeBoolean(var8 == null);
                  var1x.writeUtf(var8 == null ? "Готово." : var8, 160);
               });
               sendList(var0);
               if (var3.startsWith("org:")) {
                  sendMembers(var0, var3);
               }
               break;
            case 3:
               sendMembers(var0, var2.readUtf(40));
         }
      }
   }

   private static String sideKey(FLPVTeam var0) {
      return var0 == FLPVTeam.RED ? "red" : "blue";
   }

   public static void sendList(ServerPlayer var0) {
      MinecraftServer var1 = var0.server;
      ArrayList var2 = new ArrayList();

      for (FLPVTeam var6 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         int var7 = 0;

         for (ServerPlayer var9 : var1.getPlayerList().getPlayers()) {
            if (FLPVTeams.teamOf(var9) == var6) {
               var7++;
            }
         }

         var2.add(
            new Object[]{
               "side:" + sideKey(var6),
               0,
               var6.label(),
               "СТОРОНА",
               sideKey(var6),
               var7,
               var7,
               FLPVTreasury.dollars(var6),
               FLPVMaterials.faction(var6),
               "",
               false
            }
         );
      }

      for (FLPVOrgs.Org var12 : FLPVOrgs.all()) {
         int var13 = 0;

         for (String var16 : var12.members.keySet()) {
            try {
               if (var1.getPlayerList().getPlayer(UUID.fromString(var16)) != null) {
                  var13++;
               }
            } catch (IllegalArgumentException var10) {
            }
         }

         String var15 = "";
         FLPVOrgs.Member var17 = var12.members.get(var12.leader);
         if (var17 != null) {
            var15 = var17.name;
         }

         var2.add(
            new Object[]{
               "org:" + var12.id,
               var12.isPmc() ? 1 : 2,
               var12.name,
               var12.tag(),
               var12.faction == null ? "" : var12.faction,
               var12.members.size(),
               var13,
               var12.dollars,
               var12.materials,
               var15,
               true
            }
         );
      }

      FLPVApps.send(var0, "admf", 1, var1x -> {
         var1x.writeVarInt(var2.size());

         for (Object var3Obj : var2) {
            Object[] var3 = (Object[])var3Obj;
            var1x.writeUtf((String)var3[0], 40);
            var1x.writeByte((Integer)var3[1]);
            var1x.writeUtf((String)var3[2], 60);
            var1x.writeUtf((String)var3[3], 20);
            var1x.writeUtf((String)var3[4], 8);
            var1x.writeInt((Integer)var3[5]);
            var1x.writeInt((Integer)var3[6]);
            var1x.writeLong((Long)var3[7]);
            var1x.writeInt((Integer)var3[8]);
            var1x.writeUtf((String)var3[9], 40);
            var1x.writeBoolean((Boolean)var3[10]);
         }
      });
   }

   public static void sendMembers(ServerPlayer var0, String var1) {
      FLPVOrgs.Org var2 = var1.startsWith("org:") ? FLPVOrgs.byId(var1.substring(4)) : null;
      ArrayList var3 = new ArrayList();
      if (var2 != null) {
         for (Entry var5 : var2.members.entrySet()) {
            boolean var6 = false;

            try {
               var6 = var0.server.getPlayerList().getPlayer(UUID.fromString((String)var5.getKey())) != null;
            } catch (IllegalArgumentException var8) {
            }

            var3.add(
               new String[]{
                  (String)var5.getKey(), ((FLPVOrgs.Member)var5.getValue()).name, var6 ? "1" : "0", ((String)var5.getKey()).equals(var2.leader) ? "1" : "0"
               }
            );
         }
      }

      FLPVApps.send(var0, "admf", 2, var2x -> {
         var2x.writeUtf(var1, 40);
         var2x.writeVarInt(Math.min(var3.size(), 80));

         for (int var3x = 0; var3x < Math.min(var3.size(), 80); var3x++) {
            String[] var4 = (String[])var3.get(var3x);
            var2x.writeUtf(var4[0], 40);
            var2x.writeUtf(var4[1] == null ? "" : var4[1], 40);
            var2x.writeBoolean("1".equals(var4[2]));
            var2x.writeBoolean("1".equals(var4[3]));
         }
      });
   }

   public static String act(ServerPlayer var0, String var1, String var2, String var3, long var4) {
      if (!staff(var0)) {
         return "Нет прав.";
      } else {
         String var6 = var2 == null ? "" : var2.toUpperCase(Locale.ROOT);
         String var7 = var0.getGameProfile().getName();
         long var8 = Math.max(0L, Math.min(2000000000L, var4));
         if (var1 != null && var1.startsWith("side:")) {
            FLPVTeam var19 = FLPVTeam.parse(var1.substring(5));
            if (!var19.isPlayable()) {
               return "Нет такой стороны.";
            } else if ("DELETE".equals(var6) || "DISBAND".equals(var6)) {
               return "Две стороны удалять нельзя: ими можно только управлять.";
            } else if (!"GIVE_POINTS".equals(var6) && !"TAKE_POINTS".equals(var6)) {
               if ("GIVE_BO".equals(var6)) {
                  if (var8 <= 0L) {
                     return "Введите количество БО.";
                  } else {
                     int var21 = 0;

                     for (ServerPlayer var27 : var0.server.getPlayerList().getPlayers()) {
                        if (!var27.isSpectator() && FLPVTeams.teamOf(var27) == var19) {
                           FLPVBattleCoins.add(var27, (int)Math.min(1000000L, var8), "выдача администратора");
                           var21++;
                        }
                     }

                     FLPVActionLog.log(
                        FLPVLogTypes.Type.ADMIN_ACTION,
                        var7,
                        "Боевые очки " + var19.label(),
                        "Админ " + var7 + " выдал стороне " + var19.label() + " по " + var8 + " БО: получили " + var21 + " игроков онлайн."
                     );
                     return var21 == 0 ? "На стороне нет игроков онлайн: никому не выдано." : null;
                  }
               } else {
                  long var20 = FLPVTreasury.dollars(var19);
                  int var26 = FLPVMaterials.faction(var19);
                  String var14 = sideAction(var19, var6, var8);
                  if (var14 == null) {
                     FLPVActionLog.log(
                        !var6.endsWith("_DOLLARS") && !var6.endsWith("_MATERIALS") ? FLPVLogTypes.Type.ADMIN_ACTION : FLPVLogTypes.Type.ADMIN_MONEY,
                        var7,
                        "Казна " + var19.label(),
                        "Админ "
                           + var7
                           + " изменил казну "
                           + var19.label()
                           + ": "
                           + var6
                           + " "
                           + var8
                           + (var6.endsWith("_MATERIALS") ? " троф." : " $")
                           + ". Теперь: "
                           + FLPVTreasury.dollars(var19)
                           + " $, "
                           + FLPVMaterials.faction(var19)
                           + " троф.",
                        var6.endsWith("_MATERIALS") ? (long)FLPVMaterials.faction(var19) - var26 : FLPVTreasury.dollars(var19) - var20,
                        var6.endsWith("_MATERIALS") ? "троф" : "$"
                     );
                     FLPVTreasury.syncTeam(var0.server, var19);
                  }

                  return var14;
               }
            } else if (var8 <= 0L) {
               return "Введите количество очков.";
            } else {
               int var11 = FLPVResearch.points(var19);
               int var22 = FLPVResearch.givePoints(var19, (int)Math.min(100000L, var8) * ("TAKE_POINTS".equals(var6) ? -1 : 1));
               FLPVResearch.flush();
               FLPVActionLog.log(
                  FLPVLogTypes.Type.ADMIN_ACTION,
                  var7,
                  "Трофеи " + var19.label(),
                  "Админ "
                     + var7
                     + ("TAKE_POINTS".equals(var6) ? " забрал у стороны " : " выдал стороне ")
                     + var19.label()
                     + " "
                     + var8
                     + " очк. захвата: было "
                     + var11
                     + ", стало "
                     + var22
                     + "."
               );
               return null;
            }
         } else if (var1 != null && var1.startsWith("org:")) {
            FLPVOrgs.Org var10 = FLPVOrgs.byId(var1.substring(4));
            if (var10 == null) {
               return "Организации уже нет.";
            } else {
               switch (var6) {
                  case "SET_DOLLARS":
                  case "ADD_DOLLARS":
                  case "REMOVE_DOLLARS":
                     long var25 = switch (var6) {
                        case "ADD_DOLLARS" -> var10.dollars + var8;
                        case "REMOVE_DOLLARS" -> var10.dollars - var8;
                        default -> var8;
                     };
                     return FLPVOrgs.adminSetTreasury(var10, var25, var10.materials, var7);
                  case "SET_MATERIALS":
                  case "ADD_MATERIALS":
                  case "REMOVE_MATERIALS":
                     long var24 = switch (var6) {
                        case "ADD_MATERIALS" -> var10.materials + var8;
                        case "REMOVE_MATERIALS" -> var10.materials - var8;
                        default -> var8;
                     };
                     return FLPVOrgs.adminSetTreasury(var10, var10.dollars, (int)Math.max(0L, Math.min(1000000L, var24)), var7);
                  case "RENAME":
                     return FLPVOrgs.adminRename(var10, var3, var7);
                  case "KICK":
                     try {
                        return FLPVOrgs.kickAdmin(var0.server, var7, UUID.fromString(var3));
                     } catch (IllegalArgumentException var18) {
                        return "Неверный игрок.";
                     }
                  case "SET_LEADER":
                     try {
                        return FLPVOrgs.adminSetLeader(var0.server, var10, UUID.fromString(var3), var7);
                     } catch (IllegalArgumentException var17) {
                        return "Неверный игрок.";
                     }
                  case "DISBAND":
                  case "DELETE":
                     String var13 = FLPVOrgs.disbandAdmin(var0.server, var7, var10);
                     if (var13 != null) {
                        FLPVOrgs.adminSetTreasury(var10, 0L, 0, var7);
                        var13 = FLPVOrgs.disbandAdmin(var0.server, var7, var10);
                     }

                     return var13;
                  default:
                     return "Неизвестное действие.";
               }
            }
         } else {
            return "Неизвестная запись.";
         }
      }
   }

   private static String sideAction(FLPVTeam var0, String var1, long var2) {
      switch (var1) {
         case "SET_DOLLARS":
            FLPVTreasury.setDollars(var0, var2);
            break;
         case "ADD_DOLLARS":
            FLPVTreasury.addDollars(var0, var2);
            break;
         case "REMOVE_DOLLARS":
            FLPVTreasury.setDollars(var0, Math.max(0L, FLPVTreasury.dollars(var0) - var2));
            break;
         case "SET_MATERIALS":
            FLPVMaterials.setFaction(var0, (int)Math.min(350000L, var2));
            break;
         case "ADD_MATERIALS":
            FLPVMaterials.addFaction(var0, (int)Math.min(350000L, var2));
            break;
         case "REMOVE_MATERIALS":
            FLPVMaterials.setFaction(var0, Math.max(0, FLPVMaterials.faction(var0) - (int)Math.min(350000L, var2)));
            break;
         default:
            return "Неизвестное действие.";
      }

      return null;
   }
}
