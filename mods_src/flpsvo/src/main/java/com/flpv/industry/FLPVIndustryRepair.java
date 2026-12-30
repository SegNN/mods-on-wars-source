package com.flpv.industry;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.economy.FLPVFactoryAreas;
import com.flpv.economy.FLPVFactoryManager;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVTeams;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVIndustryRepair {
   public static final String APP = "irep";
   public static final int C_OPEN = 1;
   public static final int C_POUR = 2;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   private static final double MAX_DIST_SQR = 64.0;

   private FLPVIndustryRepair() {
   }

   private static String orgIdOf(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
      return var1 == null ? "" : var1.id;
   }

   public static boolean repairs(FLPVDummyEntity var0) {
      return var0 != null && (var0.isMine() || var0.isPlant());
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (FLPVAuthStorage.isAuthenticated(var0.getUUID()) && repairs(var1)) {
         sendState(var0, var1);
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      int var3 = var2.readInt();
      if (var0.level().getEntity(var3) instanceof FLPVDummyEntity var5 && repairs(var5) && !(var0.distanceToSqr(var5) > 64.0) && var5.pmcAllows(var0)) {
         if (var1 == 1) {
            sendState(var0, var5);
         } else if (var1 == 2) {
            String var6 = var2.readUtf(40);
            int var7 = var2.readVarInt();
            boolean var8 = var2.readBoolean();
            FLPVIndustryRepair.Result var9 = pour(var0, var5, var6, var7, var8);
            FLPVApps.send(var0, "irep", 2, var1x -> {
               var1x.writeBoolean(var9.ok());
               var1x.writeUtf(var9.message(), 200);
            });
            sendState(var0, var5);
         }
      }
   }

   public static FLPVIndustryRepair.Result pour(ServerPlayer var0, FLPVDummyEntity var1, String var2, int var3, boolean var4) {
      if (var2 != null && var2.startsWith("bridge:")) {
         return pourBridge(var0, var1, var2, var3, var4);
      } else {
         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         if (!var5.isPlayable() && !var0.hasPermissions(2)) {
            return new FLPVIndustryRepair.Result(false, "Ремонтом занимаются бойцы фракций.");
         } else {
            Zone var6 = null;

            for (Zone var8 : FLPVIndustry.servedBy(var1)) {
               if (var8.id.equalsIgnoreCase(var2)) {
                  var6 = var8;
               }
            }

            if (var6 == null) {
               return new FLPVIndustryRepair.Result(false, "Эту зону здесь не чинят.");
            } else {
               FLPVTeam var27 = FLPVIndustry.sideOf(var6);
               if (var27.isPlayable() && var27 != var5 && !var0.hasPermissions(2)) {
                  return new FLPVIndustryRepair.Result(false, "Это зона другой стороны.");
               } else {
                  FLPVOrgs.Org var28 = FLPVIndustry.pmcOf(var6);
                  FLPVOrgs.Org var9 = !var4
                     ? null
                     : (var28 != null ? var28 : (!var1.pmcOrg().isEmpty() && !var27.isPlayable() ? FLPVOrgs.byId(var1.pmcOrg()) : null));
                  if (var9 != null && !var0.hasPermissions(2) && !var9.id.equals(orgIdOf(var0))) {
                     return new FLPVIndustryRepair.Result(false, "Казной ЧВК платят только бойцы этой ЧВК.");
                  } else if (var4 && var9 == null && !FLPVFactoryManager.canPayFromFaction(var0)) {
                     return new FLPVIndustryRepair.Result(false, "Казной стороны платят генерал и командиры подразделений.");
                  } else {
                     int var10 = FLPVIndustry.materialsNeeded(var6);
                     if (var10 <= 0) {
                        return new FLPVIndustryRepair.Result(false, "Ремонт не нужен: зона цела или ремонт уже оплачен полностью.");
                     } else {
                        double var11 = FLPVUnitPerks.repairCheaper(var0);
                        int var13 = (int)Math.ceil(var10 / Math.max(1.0, var11) - 1.0E-9);
                        int var14 = onePercent(var11);
                        FLPVTeam var15 = var5.isPlayable() ? var5 : var27;
                        int var16 = var4 ? (var9 != null ? (int)Math.min(2147483647L, var9.dollars) : treasury(var15)) : FLPVIndustry.own(var0);
                        if (var16 <= 0) {
                           return new FLPVIndustryRepair.Result(false, var4 ? "Казна пуста." : "У вас нет долларов.");
                        } else {
                           int var17 = wholePercents(var3, var13, var16, var14);
                           if (var17 <= 0) {
                              return new FLPVIndustryRepair.Result(
                                 false,
                                 "Ремонт идёт по 1 %: нужно хотя бы "
                                    + var14
                                    + " $"
                                    + (var16 < var14 ? " (у " + (var4 ? "фракции" : "вас") + " " + var16 + ")" : "")
                              );
                           } else {
                              String var18 = var0.getGameProfile().getName();
                              String var19 = var9 != null
                                 ? (
                                    FLPVOrgs.spendTreasury(var9.id, var17, 0, var18, "ремонт промзоны")
                                       ? null
                                       : "Не хватает долларов казны ЧВК: нужно " + var17 + " $."
                                 )
                                 : FLPVIndustry.takeMaterials(var0, var15, var17, var4);
                              if (var19 != null) {
                                 return new FLPVIndustryRepair.Result(false, var19);
                              } else {
                                 int var20 = FLPVIndustry.fund(var6, var17, var11, var18);
                                 if (var20 < var17) {
                                    if (var9 != null) {
                                       FLPVOrgs.refundTreasury(var9.id, var17 - var20, 0, "ремонт промзоны: остаток");
                                    } else if (var4) {
                                       FLPVTreasury.addDollars(var15, var17 - var20);
                                    } else {
                                       FLPVIndustry.takeOwn(var0, var20 - var17, "Ремонт: остаток");
                                    }

                                    FLPVMaterials.sync(var0);
                                 }

                                 if (var20 <= 0) {
                                    return new FLPVIndustryRepair.Result(false, "Ремонт уже оплачен полностью.");
                                 } else {
                                    double var21 = var20 * Math.max(1.0, var11) / FLPVIndustry.materialsPerPercent();
                                    String var23 = String.format(Locale.ROOT, "%.1f", var21);
                                    FLPVIndustry.log(
                                       var18, "оплатил ремонт", var20 + " $ (" + (var4 ? "фракции" : "свои") + ") → " + var6.id + ", +" + var23 + " %"
                                    );
                                    String var24 = "§6[Промзона] §a"
                                       + var18
                                       + " вложил "
                                       + var20
                                       + " $ в ремонт: "
                                       + FLPVIndustry.nameOf(var6)
                                       + " §7(+"
                                       + var23
                                       + " %, прочность "
                                       + FLPVIndustry.hpPercent(var6.id)
                                       + " %)";
                                    if (var28 != null) {
                                       FLPVOrgs.broadcast(var0.server, var28, var24);
                                    } else {
                                       FLPVIndustry.notifyTeam(var0.server, var27.isPlayable() ? var27 : var15, var24);
                                    }

                                    long var25 = FLPVIndustry.etaSeconds(var6);
                                    return new FLPVIndustryRepair.Result(
                                       true,
                                       "Оплачено "
                                          + var20
                                          + " $: ремонт +"
                                          + var23
                                          + " %, всё оплаченное будет готово через "
                                          + Math.max(1L, (var25 + 59L) / 60L)
                                          + " мин."
                                    );
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static FLPVIndustryRepair.Result pourBridge(ServerPlayer var0, FLPVDummyEntity var1, String var2, int var3, boolean var4) {
      FLPVTeam var5 = FLPVTeams.teamOf(var0);
      if (!var5.isPlayable() && !var0.hasPermissions(2)) {
         return new FLPVIndustryRepair.Result(false, "Ремонтом занимаются бойцы фракций.");
      } else if (var1.isMine()) {
         return new FLPVIndustryRepair.Result(false, "Мосты чинит заводчанин.");
      } else {
         FLPVBridges.Bridge var6 = FLPVBridges.byRowId(var2);
         if (var6 != null && FLPVBridges.ready(var0.server, var6)) {
            FLPVOrgs.Org var7 = var4 && !var1.pmcOrg().isEmpty() ? FLPVOrgs.byId(var1.pmcOrg()) : null;
            if (var7 != null && !var0.hasPermissions(2) && !var7.id.equals(orgIdOf(var0))) {
               return new FLPVIndustryRepair.Result(false, "Казной ЧВК платят только бойцы этой ЧВК.");
            } else if (!var4 || var7 != null || var5.isPlayable() && FLPVFactoryManager.canPayFromFaction(var0)) {
               int var8 = FLPVBridges.needBlocks(var0.server, var6);
               if (var8 <= 0) {
                  return new FLPVIndustryRepair.Result(false, "Ремонт не нужен: мост цел или ремонт уже оплачен полностью.");
               } else {
                  int var9 = FLPVBridges.materialsPerBlock();
                  double var10 = Math.max(1.0, FLPVUnitPerks.repairCheaper(var0));
                  int var12 = (int)Math.ceil(var8 * var9 / var10 - 1.0E-9);
                  int var13 = Math.max(1, (int)Math.ceil(FLPVBridges.perPercent(var0.server, var6) / var10 - 1.0E-9));
                  int var14 = var4 ? (var7 != null ? (int)Math.min(2147483647L, var7.dollars) : treasury(var5)) : FLPVIndustry.own(var0);
                  if (var14 <= 0) {
                     return new FLPVIndustryRepair.Result(false, var4 ? "Казна пуста." : "У вас нет долларов.");
                  } else {
                     int var15 = wholePercents(var3, var12, var14, Math.min(var13, var12));
                     if (var15 <= 0) {
                        return new FLPVIndustryRepair.Result(
                           false,
                           "Ремонт идёт по 1 %: нужно хотя бы " + var13 + " $" + (var14 < var13 ? " (у " + (var4 ? "фракции" : "вас") + " " + var14 + ")" : "")
                        );
                     } else {
                        int var16 = var15 >= var12 ? var8 : Math.min(var8, (int)Math.floor(var15 * var10 / var9 + 1.0E-9));
                        if (var16 <= 0) {
                           return new FLPVIndustryRepair.Result(false, "Нужно хотя бы " + (int)Math.ceil(var9 / var10 - 1.0E-9) + " $ на один блок.");
                        } else {
                           String var17 = var0.getGameProfile().getName();
                           String var18;
                           if (var7 != null) {
                              var18 = FLPVOrgs.spendTreasury(var7.id, var15, 0, var17, "ремонт моста")
                                 ? null
                                 : "Не хватает долларов казны ЧВК: нужно " + var15 + " $.";
                           } else if (var4) {
                              var18 = FLPVTreasury.takeDollars(var5, var15) ? null : "Не хватает долларов в казне стороны: нужно " + var15 + " $.";
                              if (var18 == null) {
                                 FLPVTreasuryLog.record(var5, 0, FLPVTreasuryLog.Kind.SPEND, var17, -var15, 0, "ремонт моста");
                              }
                           } else {
                              var18 = FLPVIndustry.takeOwn(var0, var15, "Ремонт моста") ? null : "Не хватает ваших долларов: нужно " + var15 + " $.";
                           }

                           if (var18 != null) {
                              return new FLPVIndustryRepair.Result(false, var18);
                           } else {
                              int var19 = FLPVBridges.fund(var0.server, var6, var16, var17);
                              if (var19 <= 0) {
                                 if (var7 != null) {
                                    FLPVOrgs.refundTreasury(var7.id, var15, 0, "ремонт моста: остаток");
                                 } else if (var4) {
                                    FLPVTreasury.addDollars(var5, var15);
                                 } else {
                                    FLPVIndustry.takeOwn(var0, -var15, "Ремонт: остаток");
                                 }

                                 FLPVMaterials.sync(var0);
                                 return new FLPVIndustryRepair.Result(false, "Ремонт уже оплачен полностью.");
                              } else {
                                 FLPVMaterials.sync(var0);
                                 FLPVIndustry.log(
                                    var17,
                                    "оплатил ремонт моста",
                                    var15 + " $ (" + (var7 != null ? "ЧВК" : (var4 ? "фракции" : "свои")) + ") → " + var6.id + ", " + var19 + " блоков"
                                 );
                                 String var20 = "§6[Мост] §a"
                                    + var17
                                    + " вложил "
                                    + var15
                                    + " $ в ремонт моста «"
                                    + var6.name
                                    + "» §7("
                                    + var19
                                    + " блоков, целостность "
                                    + (int)Math.floor(FLPVBridges.intact(var0.server, var6))
                                    + " %)";
                                 if (var7 != null) {
                                    FLPVOrgs.broadcast(var0.server, var7, var20);
                                 } else {
                                    FLPVIndustry.notifyTeam(var0.server, var5, var20);
                                 }

                                 return new FLPVIndustryRepair.Result(
                                    true,
                                    "Оплачено "
                                       + var15
                                       + " $: "
                                       + var19
                                       + " блоков моста встают на место (около "
                                       + Math.max(1L, FLPVBridges.etaSeconds(var0.server, var6))
                                       + " с)."
                                 );
                              }
                           }
                        }
                     }
                  }
               }
            } else {
               return new FLPVIndustryRepair.Result(false, "Казной стороны платят генерал и командиры подразделений.");
            }
         } else {
            return new FLPVIndustryRepair.Result(false, "Такого моста нет.");
         }
      }
   }

   private static int treasury(FLPVTeam var0) {
      return (int)Math.min(2147483647L, Math.max(0L, FLPVTreasury.dollars(var0)));
   }

   public static int onePercent(double var0) {
      int var2 = FLPVIndustry.materialsPerPercent();
      return Math.max(1, (int)Math.ceil(var2 / Math.max(1.0, var0) - 1.0E-9));
   }

   public static int wholePercents(int var0, int var1, int var2, int var3) {
      if (var0 > 0 && var1 > 0 && var2 > 0) {
         int var4 = Math.min(Math.min(var0, var1), var2);
         if (var4 >= var1) {
            return var1;
         } else {
            int var5 = Math.max(1, var3);
            return var4 / var5 * var5;
         }
      } else {
         return 0;
      }
   }

   private static void sendState(ServerPlayer var0, FLPVDummyEntity var1) {
      List var2 = FLPVIndustry.servedBy(var1);
      FLPVTeam var3 = FLPVTeams.teamOf(var0);
      FLPVOrgs.Org var4 = var1.pmcOrg().isEmpty() ? null : FLPVOrgs.byId(var1.pmcOrg());
      boolean var5 = var4 != null ? var4.id.equals(orgIdOf(var0)) : var3.isPlayable() && FLPVFactoryManager.canPayFromFaction(var0);
      FLPVIndustry.Config var6 = FLPVIndustry.config();
      String var7 = var1.isMine() ? "ШАХТЁР · РЕМОНТ ШАХТЫ" : "ЗАВОДЧАНИН · РЕМОНТ ПРОМЗОНЫ";
      double var8 = FLPVUnitPerks.repairCheaper(var0);
      FLPVApps.send(var0, "irep", 1, var10 -> {
         var10.writeInt(var1.getId());
         var10.writeUtf(var7, 60);
         var10.writeVarInt(FLPVIndustry.own(var0));
         var10.writeVarInt(var4 != null ? (int)Math.min(2147483647L, var4.dollars) : (var3.isPlayable() ? treasury(var3) : 0));
         var10.writeBoolean(var5);
         var10.writeVarInt(FLPVIndustry.materialsPerPercent());
         var10.writeVarInt(var6.fullRepairMinutes);
         var10.writeDouble(Math.max(1.0, var8));
         ArrayList<FLPVBridges.Bridge> var11 = new ArrayList<>();
         if (!var1.isMine()) {
            String var12 = var1.level().dimension().location().toString();

            for (FLPVBridges.Bridge var14 : FLPVBridges.all()) {
               if (var14.dim.equals(var12) && var11.size() + Math.min(var2.size(), 16) < 16) {
                  var11.add(var14);
               }
            }
         }

         int var18 = Math.min(var2.size(), 16);
         var10.writeVarInt(var18 + var11.size());

         for (int var19 = 0; var19 < var2.size() && var19 < 16; var19++) {
            Zone var21 = (Zone)var2.get(var19);
            FLPVIndustry.State var15 = FLPVIndustry.stateOf(var21);
            FLPVFactoryAreas.Kind var16 = FLPVFactoryAreas.kindOf(var21.type);
            var10.writeUtf(var21.id, 40);
            var10.writeUtf(var16 == null ? "Зона" : var16.title(), 40);
            var10.writeUtf(var21.name == null ? var21.id : var21.name, 60);
            var10.writeUtf(FLPVIndustry.sideOf(var21).label(), 40);
            boolean var17 = var15 != null && var15.captured;
            var10.writeBoolean(var17);
            var10.writeDouble(var15 == null ? 100.0 : var15.hp);
            var10.writeDouble(var15 == null ? 0.0 : var15.funded);
            var10.writeVarLong(FLPVIndustry.etaSeconds(var21));
            var10.writeVarInt(var15 == null ? 0 : var15.lostStructure);
            var10.writeVarInt(var15 == null ? 0 : var15.structureBlocks);
            var10.writeVarInt(FLPVIndustry.materialsNeeded(var21));
         }

         MinecraftServer var20 = var0.server;

         for (FLPVBridges.Bridge var25 : var11) {
            var10.writeUtf("bridge:" + var25.id, 40);
            var10.writeUtf("Мост", 40);
            var10.writeUtf(var25.name, 60);
            var10.writeUtf("общий объект", 40);
            var10.writeBoolean(FLPVBridges.ready(var20, var25));
            var10.writeDouble(FLPVBridges.intact(var20, var25));
            var10.writeDouble(FLPVBridges.fundedPercent(var20, var25));
            var10.writeVarLong(FLPVBridges.etaSeconds(var20, var25));
            var10.writeVarInt(FLPVBridges.lostBlocks(var20, var25));
            var10.writeVarInt(FLPVBridges.structureBlocks(var20, var25));
            var10.writeVarInt(FLPVBridges.needBlocks(var20, var25) * FLPVBridges.materialsPerBlock());
         }

         var10.writeVarInt(var18 + var11.size());

         for (int var23 = 0; var23 < var18; var23++) {
            var10.writeVarInt(0);
         }

         for (FLPVBridges.Bridge var26 : var11) {
            var10.writeVarInt(FLPVBridges.perPercent(var20, var26));
         }
      });
   }

   public record Result(boolean ok, String message) {
   }
}
