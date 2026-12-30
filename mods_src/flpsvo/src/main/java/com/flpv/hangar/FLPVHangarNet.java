package com.flpv.hangar;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.data.FLPVRanks;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTreasury;
import com.flpv.ivf.IvfRules;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVUnits;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVHangarNet {
   public static final String APP = "hangar";
   public static final int C_REFRESH = 1;
   public static final int C_SELECT = 2;
   public static final int C_MODE = 3;
   public static final int C_BUY = 4;
   public static final int C_RESEARCH = 5;
   public static final int C_SPAWN = 6;
   public static final int C_EXIT = 7;
   public static final int C_STORE = 8;
   public static final int C_SKIN = 9;
   public static final int C_KIT = 10;
   public static final int C_G_UNLOCK = 11;
   public static final int C_G_BEGIN = 12;
   public static final int C_G_CHUNK = 13;
   public static final int C_G_END = 14;
   public static final int C_G_CLEAR = 15;
   public static final int C_G_REQUEST = 16;
   public static final int C_PAY = 17;
   public static final int C_MARKINGS = 18;
   public static final int C_CAGES = 19;
   public static final int S_STATE = 1;
   public static final int S_CLOSED = 2;
   public static final int S_RESULT = 3;
   public static final int S_CAN_STORE = 4;
   public static final int S_GRAFFITI_INDEX = 5;
   public static final int S_GRAFFITI_DATA = 6;
   public static final int K_OWNED_IN = 0;
   public static final int K_OWNED_OUT = 1;
   public static final int K_OWNED_DESTROYED = 2;
   public static final int K_SHOP = 3;
   public static final int K_MODEL = 4;
   public static final int K_STORED = 5;
   public static final int K_RESEARCH = 6;
   private static final Map<String, double[]> SIZES = new HashMap<>();

   private static FLPVHangarNet.Entry card(
      ServerPlayer var0, String var1, String var2, String var3, String var4, int var5, long var6, long var8, int var10, String var11, boolean var12
   ) {
      int var13 = var5 == 4 && !FLPVBattleCoins.exempt(var0) && FLPVBattleCoins.spendOpen(System.currentTimeMillis())
         ? FLPVBattleCoins.vehicleCoins(var2, var3)
         : 0;
      String var14 = IvfRules.isIvfRegistry(var2) ? FLPVHangarCatalog.icon(var2, var3) : "";
      return new FLPVHangarNet.Entry(
         var1,
         var2,
         var3,
         var4,
         var5,
         var6,
         var8,
         var10,
         var11,
         var12,
         FLPVVehicleClass.unitTag(var2, var3),
         FLPVVehicleClass.unitOk(var0, var2, var3),
         FLPVVehicleClass.of(var2, var3).ordinal(),
         var13,
         var14
      );
   }

   private FLPVHangarNet() {
   }

   private static String ownKey(String var0, String var1) {
      String var2 = var0.toLowerCase(Locale.ROOT);
      return IvfRules.isIvfRegistry(var0) ? var2 + "|" + (var1 == null ? "" : var1.toLowerCase(Locale.ROOT)) : var2;
   }

   private static double[] sizeOf(String var0, String var1) {
      return SIZES.computeIfAbsent(var0 + "|" + var1, var2 -> FLPVHangarVehicles.size(var0, var1));
   }

   public static List<FLPVHangarNet.Entry> entries(ServerPlayer var0, FLPVHangarSessions.Session var1) {
      ArrayList<FLPVHangarNet.Entry> var2 = new ArrayList<>();
      if ("personal".equals(var1.mode)) {
         ArrayList<String> var3 = new ArrayList<>();

         for (FLPVHangarStore.Vehicle var5 : FLPVHangarStore.personal(var0.getUUID())) {
            if (FLPVHangarCatalog.isHangarVehicle(var5.registry)) {
               int var6 = "OUT".equals(var5.status) ? 1 : ("DESTROYED".equals(var5.status) ? 2 : 0);
               FLPVHangarCatalog.Model var7 = FLPVHangarCatalog.findAny(var1.side, var5.registry, var5.sub);
               String var8 = var7 == null ? "" : var7.minRank();
               var2.add(
                  card(
                     var0,
                     "p:" + var5.id,
                     var5.registry,
                     var5.sub,
                     var5.name,
                     var6,
                     Math.max(0L, var5.respawnAt - FLPVHangarStore.now()),
                     0L,
                     0,
                     FLPVHangarLogic.rankName(var8),
                     FLPVHangarLogic.rankReached(var0, var8)
                  )
               );
               var3.add(ownKey(var5.registry, var5.sub));
            }
         }

         for (FLPVHangarCatalog.Model var14 : FLPVHangarCatalog.modelsFor(var0.getUUID(), var1.side)) {
            if (!var3.contains(ownKey(var14.registry(), var14.sub()))
               && FLPVHangarCatalog.personalAllowed(
                  FLPVHangarCatalog.sideOf(var0.getUUID(), var1.side, var14.registry(), var14.sub()), var14.registry(), var14.sub()
               )
               && FLPVHangarCatalog.purchaseProblem(var0, var14.sub()) == null
               && FLPVResearch.vehicleUnlocked(var0, var1.side, var14.registry(), var14.sub())) {
               String var17 = FLPVHangarLogic.buyRank(var14);
               var2.add(
                  card(
                     var0,
                     "m:" + var14.key(),
                     var14.registry(),
                     var14.sub(),
                     var14.name(),
                     3,
                     0L,
                     var14.personalDollars(),
                     var14.personalMaterials(),
                     FLPVHangarLogic.rankName(var17),
                     FLPVHangarLogic.rankReached(var0, var17)
                  )
               );
            }
         }
      } else if ("unit".equals(var1.mode)) {
         FLPVRanks.Subdivision var9 = FLPVUnits.getUnit(var0.getUUID());
         if (var9 != null && var9 != FLPVRanks.Subdivision.NONE) {
            for (FLPVHangarStore.Vehicle var15 : FLPVHangarStore.unitStored(var1.storeKey, var9)) {
               if (FLPVHangarCatalog.isHangarVehicle(var15.registry)) {
                  FLPVHangarCatalog.Model var18 = FLPVHangarCatalog.findAny(var1.side, var15.registry, var15.sub);
                  String var20 = var18 == null ? "" : var18.minRank();
                  boolean var21 = FLPVHangarLogic.rankReached(var0, var20) && FLPVHangarLogic.rankReached(var0, "#3");
                  var2.add(card(var0, "u:" + var15.id, var15.registry, var15.sub, var15.name, 5, 0L, 0L, 0, FLPVHangarLogic.rankName(var20), var21));
               }
            }
         }
      } else {
         for (FLPVHangarStore.Vehicle var13 : FLPVHangarStore.faction(var1.storeKey).stored) {
            if (FLPVHangarCatalog.isHangarVehicle(var13.registry)) {
               FLPVHangarCatalog.Model var16 = FLPVHangarCatalog.findAny(var1.side, var13.registry, var13.sub);
               String var19 = var16 == null ? "" : var16.minRank();
               var2.add(
                  card(
                     var0,
                     "s:" + var13.id,
                     var13.registry,
                     var13.sub,
                     var13.name,
                     5,
                     0L,
                     0L,
                     0,
                     FLPVHangarLogic.rankName(var19),
                     FLPVHangarLogic.rankReached(var0, var19)
                  )
               );
            }
         }
      }

      if (var1.air) {
         var2.removeIf(var0x -> var0x.cls() != FLPVVehicleClass.Kind.AIR.ordinal());
      } else if (!var1.fieldSpot && FLPVGarageTerminals.hasAir(var1.group)) {
         var2.removeIf(var0x -> var0x.cls() == FLPVVehicleClass.Kind.AIR.ordinal());
      }

      return var2;
   }

   public static FLPVHangarNet.Entry entry(ServerPlayer var0, FLPVHangarSessions.Session var1, String var2) {
      for (FLPVHangarNet.Entry var4 : entries(var0, var1)) {
         if (var4.ref().equals(var2)) {
            return var4;
         }
      }

      return null;
   }

   private static void writeState(FriendlyByteBuf var0, ServerPlayer var1, FLPVHangarSessions.Session var2, boolean var3) {
      var0.writeBoolean(var3);
      var0.writeUtf(var2.mode, 12);
      var0.writeUtf(var2.selected == null ? "" : var2.selected, 80);
      FLPVOrgs.Org var4 = var2.isPmc() ? FLPVOrgs.of(var1.getUUID()) : null;
      String var5 = !var2.isPmc() ? var2.side.label() : "ЧВК «" + (var4 != null && var4.isPmc() ? var4.name : "Свобода") + "»";
      if (var2.air) {
         var5 = "АВИАЦИЯ · " + var5;
      }

      var0.writeUtf(var5.length() > 40 ? var5.substring(0, 40) : var5, 40);
      var0.writeBoolean(!var2.isPmc() && FLPVBank.treasuryAccess(var1));
      var0.writeLong(FLPVHangarLogic.wallet(var1));
      var0.writeLong(var2.isPmc() ? (var4 != null ? var4.dollars : 0L) : FLPVTreasury.dollars(var2.side));
      var0.writeInt(var2.isPmc() ? (var4 != null ? var4.materials : 0) : FLPVMaterials.faction(var2.side));
      var0.writeInt(FLPVMaterials.get(var1));
      var0.writeInt(FLPVBattleCoins.balance(var1));
      var0.writeBoolean(!var2.isPmc() && var2.payFaction && FLPVBank.treasuryControl(var1));
      var0.writeDouble(var2.stageX);
      var0.writeDouble(var2.stageY);
      var0.writeDouble(var2.stageZ);
      var0.writeFloat(var2.bay.syaw);
      var0.writeDouble(var2.bay.vx);
      var0.writeDouble(var2.bay.vy);
      var0.writeDouble(var2.bay.vz);
      List<FLPVHangarNet.Entry> var6 = entries(var1, var2);
      var0.writeVarInt(var6.size());

      for (FLPVHangarNet.Entry var8 : var6) {
         var0.writeUtf(var8.ref(), 80);
         var0.writeUtf(var8.registry(), 80);
         var0.writeUtf(var8.sub(), 64);
         var0.writeUtf(var8.name() == null ? "" : var8.name(), 60);
         var0.writeByte(var8.kind());
         var0.writeLong(var8.respawnLeftMs());
         var0.writeLong(var8.priceDollars());
         var0.writeInt(var8.priceMaterials());
         var0.writeUtf(var8.minRank() == null ? "" : var8.minRank(), 40);
         var0.writeBoolean(var8.rankOk());
         var0.writeUtf(var8.unit() == null ? "" : var8.unit(), 8);
         var0.writeBoolean(var8.unitOk());
         var0.writeByte(var8.cls());
         var0.writeVarInt(var8.battle());
         double[] var9 = sizeOf(var8.registry(), var8.sub());
         var0.writeFloat((float)var9[0]);
         var0.writeFloat((float)var9[1]);
         var0.writeFloat((float)var9[2]);
         var0.writeUtf(var8.icon() == null ? "" : var8.icon(), 120);
      }

      writeCustom(var0, var1, var2);
   }

   public static FLPVHangarStore.Vehicle customizable(ServerPlayer var0, FLPVHangarSessions.Session var1) {
      if (var1.selected != null && var1.selected.startsWith("p:") && "personal".equals(var1.mode)) {
         FLPVHangarStore.Vehicle var2 = FLPVHangarStore.findPersonal(var0.getUUID(), var1.selected.substring(2));
         return var2 != null && "IN_HANGAR".equals(var2.status) ? var2 : null;
      } else {
         return null;
      }
   }

   private static void writeCustom(FriendlyByteBuf var0, ServerPlayer var1, FLPVHangarSessions.Session var2) {
      FLPVHangarStore.Vehicle var3 = customizable(var1, var2);
      var0.writeBoolean(var3 != null);
      if (var3 != null) {
         var3.fix();
         var0.writeUtf(FLPVHangarLogic.currentSkin(var3), 40);
         var0.writeUtf(var2.previewSub == null ? "" : var2.previewSub, 40);
         List<FLPVHangarCustom.Skin> var4 = FLPVHangarCustom.skins(var3.registry, var3.sub);
         var0.writeVarInt(var4.size());
         long var5 = FLPVHangarLogic.skinPrice(var2.side, var3);

         for (FLPVHangarCustom.Skin var8 : var4) {
            var0.writeUtf(var8.sub(), 40);
            var0.writeUtf(var8.name(), 60);
            var0.writeLong(var5);
            var0.writeBoolean(FLPVHangarLogic.skinOwned(var3, var8.sub()));
         }

         List<FLPVHangarCustom.Kit> var10 = FLPVHangarCustom.kits(var3.registry, var3.sub);
         var0.writeVarInt(var10.size());

         for (FLPVHangarCustom.Kit var9 : var10) {
            var0.writeUtf(var9.key(), 80);
            var0.writeUtf(var9.name(), 60);
            var0.writeUtf(var9.type(), 40);
            var0.writeLong(FLPVHangarLogic.kitPrice(var2.side, var3, var9.key()));
            var0.writeBoolean(var3.kitsOwned.contains(var9.key()));
            var0.writeBoolean(var3.kitsActive.contains(var9.key()));
            var0.writeBoolean(var2.previewKits.contains(var9.key()));
         }

         var0.writeInt(FLPVHangarLogic.graffitiPrice(var1));
         var0.writeBoolean(!var3.graffiti.isEmpty());
         var0.writeBoolean(var3.graffitiUnlocked);
         var0.writeInt(FLPVHangarLogic.coins(var1));
         var0.writeUtf(var3.id, 16);
         var0.writeBoolean(FLPVHangarLogic.graffitiSupported(var3));
      }
   }

   private static void refreshStand(ServerPlayer var0, FLPVHangarSessions.Session var1, FLPVHangarStore.Vehicle var2) {
      boolean var3 = IvfRules.isIvfRegistry(var2.registry);
      String var4 = var1.previewSub != null && !var1.previewSub.isEmpty() ? var1.previewSub : FLPVHangarLogic.currentSkin(var2);
      ArrayList var5 = new ArrayList<>(var2.kitsActive);

      for (String var7 : var1.previewKits) {
         if (!var5.contains(var7)) {
            var5.add(var7);
         }
      }

      FLPVHangarSessions.showOnStand(var0, var1, var2.registry, var3 ? var2.sub : var4, var3 ? var4 : "", var5);
      if (var3) {
         FLPVHangarMarkings.showOnStand(var1, var2);
      }
   }

   public static void sendOpen(ServerPlayer var0, FLPVHangarSessions.Session var1) {
      FLPVApps.send(var0, "hangar", 1, var2 -> writeState(var2, var0, var1, true));
   }

   public static void sendState(ServerPlayer var0, FLPVHangarSessions.Session var1) {
      FLPVApps.send(var0, "hangar", 1, var2 -> writeState(var2, var0, var1, false));
   }

   public static void sendClosed(ServerPlayer var0) {
      FLPVApps.send(var0, "hangar", 2);
   }

   public static void sendResult(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "hangar", 3, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 200);
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 8) {
         byte var11 = var2.readByte();
         String var25 = FLPVHangarLogic.store(var0, var11);
         sendResult(
            var0,
            var25 == null,
            var25 == null
               ? (
                  var11 == 0
                     ? "Техника завезена в личный ангар."
                     : (var11 == 2 ? "Техника завезена в ангар подразделения." : "Техника завезена во фракционный ангар.")
               )
               : var25
         );
      } else if (var1 == 16) {
         String var10 = var2.readUtf(16);
         if (FLPVPacketLimiter.allow(var0, "graffiti", 1.5, 6.0)) {
            FLPVHangarGraffiti.sendData(var0, var10);
         }
      } else if (var1 == 1 && !FLPVHangarSessions.inSession(var0.getUUID())) {
         FLPVApps.send(var0, "hangar", 4, var1x -> var1x.writeBoolean(FLPVHangarLogic.canStoreHere(var0)));
      } else {
         FLPVHangarSessions.Session var3 = FLPVHangarSessions.get(var0.getUUID());
         if (var3 != null) {
            FLPVHangarSessions.touch(var3);
            if ((var1 == 2 || var1 == 3 || var1 == 9 || var1 == 10) && !FLPVPacketLimiter.allow(var0, "hangarStand", 4.0, 6.0)) {
               sendState(var0, var3);
            } else {
               switch (var1) {
                  case 1:
                     sendState(var0, var3);
                     break;
                  case 2:
                     String var24 = var2.readUtf(80);
                     String var34 = select(var0, var3, var24);
                     if (var34 != null) {
                        sendResult(var0, false, var34);
                     }

                     sendState(var0, var3);
                     break;
                  case 3:
                     byte var23 = var2.readByte();
                     String var33 = var23 == 0 ? "personal" : (var23 == 2 ? "unit" : "faction");
                     if (!var33.equals(var3.mode)) {
                        var3.mode = var33;
                        var3.selected = "";
                        FLPVHangarSessions.clearShowroom(var3);
                        List var38 = entries(var0, var3);
                        if (!var38.isEmpty()) {
                           select(var0, var3, ((FLPVHangarNet.Entry)var38.get(0)).ref());
                        }
                     }

                     sendState(var0, var3);
                     break;
                  case 4:
                     String var22 = var2.readUtf(80);
                     FLPVHangarNet.Entry var32 = entry(var0, var3, var22);
                     String var37 = var32 != null && "personal".equals(var3.mode)
                        ? FLPVHangarLogic.buy(var0, var3.side, var32.registry(), var32.sub())
                        : "Нельзя купить эту запись.";
                     sendResult(var0, var37 == null, var37 == null ? "Куплено: " + var32.name() : var37);
                     if (var37 == null) {
                        for (FLPVHangarNet.Entry var45 : entries(var0, var3)) {
                           if (var45.ref().startsWith("p:") && ownKey(var45.registry(), var45.sub()).equals(ownKey(var32.registry(), var32.sub()))) {
                              select(var0, var3, var45.ref());
                              break;
                           }
                        }
                     }

                     sendState(var0, var3);
                     break;
                  case 5:
                     String var21 = var2.readUtf(80);
                     sendResult(var0, false, "Технику изучают в КПК: Фракции, Прокачка.");
                     sendState(var0, var3);
                     break;
                  case 6:
                     String var20 = var2.readUtf(80);
                     String var31 = FLPVHangarLogic.driveOut(var0, var3, var20);
                     if (var31 != null) {
                        sendResult(var0, false, var31);
                        sendState(var0, var3);
                     }
                     break;
                  case 7:
                     FLPVHangarSessions.close(var0, true);
                  case 8:
                  case 16:
                  default:
                     break;
                  case 9:
                     String var19 = var2.readUtf(40);
                     boolean var30 = var2.readByte() == 1;
                     FLPVHangarStore.Vehicle var36 = customizable(var0, var3);
                     if (var36 == null) {
                        sendResult(var0, false, "Кастомизировать можно свою машину, которая стоит в ангаре.");
                     } else if (var30) {
                        String var42 = FLPVHangarLogic.chooseSkin(var0, var3.side, var36, var19);
                        sendResult(var0, var42 == null, var42 == null ? "Окраска применена." : var42);
                        if (var42 == null) {
                           var3.previewSub = "";
                           refreshStand(var0, var3, var36);
                        }
                     } else {
                        boolean var41 = false;

                        for (FLPVHangarCustom.Skin var46 : FLPVHangarCustom.skins(var36.registry, var36.sub)) {
                           if (var46.sub().equals(var19)) {
                              var41 = true;
                           }
                        }

                        if (var41 || !IvfRules.isIvfRegistry(var36.registry)) {
                           var3.previewSub = var19;
                           refreshStand(var0, var3, var36);
                        }
                     }

                     sendState(var0, var3);
                     break;
                  case 10:
                     String var18 = var2.readUtf(80);
                     boolean var29 = var2.readByte() == 1;
                     FLPVHangarStore.Vehicle var35 = customizable(var0, var3);
                     if (var35 == null) {
                        sendResult(var0, false, "Кастомизировать можно свою машину, которая стоит в ангаре.");
                     } else if (var29) {
                        String var40 = FLPVHangarLogic.chooseKit(var0, var3.side, var35, var18);
                        sendResult(var0, var40 == null, var40 == null ? "Готово." : var40);
                        if (var40 == null) {
                           var3.previewKits.remove(var18);
                           refreshStand(var0, var3, var35);
                        }
                     } else {
                        boolean var39 = false;

                        for (FLPVHangarCustom.Kit var9 : FLPVHangarCustom.kits(var35.registry, var35.sub)) {
                           if (var9.key().equals(var18)) {
                              var39 = true;
                           }
                        }

                        if (var39 || !IvfRules.isIvfRegistry(var35.registry)) {
                           if (!var3.previewKits.remove(var18)) {
                              var3.previewKits.add(var18);
                           }

                           refreshStand(var0, var3, var35);
                        }
                     }

                     sendState(var0, var3);
                     break;
                  case 11:
                     FLPVHangarStore.Vehicle var17 = customizable(var0, var3);
                     String var28 = var17 == null ? "Рисовать можно на своей машине, которая стоит в ангаре." : FLPVHangarLogic.unlockGraffiti(var0, var17);
                     sendResult(var0, var28 == null, var28 == null ? "Рисование открыто." : var28);
                     sendState(var0, var3);
                     break;
                  case 12:
                     FLPVHangarStore.Vehicle var16 = customizable(var0, var3);
                     String var27 = var16 == null
                        ? "Рисовать можно на своей машине, которая стоит в ангаре."
                        : (
                           !FLPVHangarLogic.graffitiSupported(var16)
                              ? "Рисунки на этой технике недоступны."
                              : (!var16.graffitiUnlocked ? "Рисование на этой машине не открыто." : FLPVHangarGraffiti.begin(var0, var16.id, var2.readInt()))
                        );
                     if (var27 != null) {
                        sendResult(var0, false, var27);
                     }
                     break;
                  case 13:
                     String var15 = FLPVHangarGraffiti.chunk(var0, var2.readByteArray(200000));
                     if (var15 != null) {
                        sendResult(var0, false, var15);
                     }
                     break;
                  case 14:
                     String[] var14 = new String[1];
                     Map.Entry var26 = FLPVHangarGraffiti.finish(var0, var14);
                     FLPVHangarStore.Vehicle var6 = customizable(var0, var3);
                     if (var26 != null && var6 != null && ((String)var26.getKey()).equals(var6.id)) {
                        String var7 = FLPVHangarLogic.saveGraffiti(var6, (byte[])var26.getValue());
                        sendResult(var0, var7 == null, var7 == null ? "Граффити сохранено." : var7);
                        if (var7 == null) {
                           FLPVHangarGraffiti.markDirty();
                        }
                     } else {
                        sendResult(var0, false, var26 == null ? var14[0] : "Рисунок не от этой машины.");
                     }

                     sendState(var0, var3);
                     break;
                  case 15:
                     FLPVHangarStore.Vehicle var13 = customizable(var0, var3);
                     if (var13 != null && var13.graffitiUnlocked) {
                        FLPVHangarLogic.clearGraffiti(var13);
                        sendResult(var0, true, "Граффити стёрто.");
                     }

                     sendState(var0, var3);
                     break;
                  case 17:
                     var3.payFaction = var2.readByte() == 1 && FLPVBank.treasuryControl(var0) && !var3.isPmc();
                     sendState(var0, var3);
                     break;
                  case 18:
                     FLPVHangarStore.Vehicle var12 = customizable(var0, var3);
                     String var5 = FLPVHangarMarkings.openOnStand(var0, var3, var12);
                     if (var5 != null) {
                        sendResult(var0, false, var5);
                     }
                     break;
                  case 19:
                     String var4 = FLPVHangarMarkings.openCagesOnStand(var0, var3, customizable(var0, var3));
                     if (var4 != null) {
                        sendResult(var0, false, var4);
                     }
               }
            }
         }
      }
   }

   public static String select(ServerPlayer var0, FLPVHangarSessions.Session var1, String var2) {
      FLPVHangarNet.Entry var3 = entry(var0, var1, var2);
      if (var3 == null) {
         return "Такой записи нет.";
      } else {
         var1.selected = var2;
         var1.previewSub = "";
         var1.previewKits.clear();
         FLPVHangarStore.Vehicle var4 = var2.startsWith("p:") ? FLPVHangarStore.findPersonal(var0.getUUID(), var2.substring(2)) : null;
         boolean var5 = var4 != null
            ? FLPVHangarSessions.showOnStand(
               var0, var1, var4.registry, var4.sub, IvfRules.isIvfRegistry(var4.registry) ? FLPVHangarLogic.currentSkin(var4) : "", var4.kitsActive
            )
            : FLPVHangarSessions.showOnStand(var0, var1, var3.registry(), var3.sub());
         if (!var5) {
            return "Не удалось поставить машину на стенд.";
         } else {
            if (var4 != null && IvfRules.isIvfRegistry(var4.registry)) {
               FLPVHangarMarkings.showOnStand(var1, var4);
            }

            return null;
         }
      }
   }

   public record Entry(
      String ref,
      String registry,
      String sub,
      String name,
      int kind,
      long respawnLeftMs,
      long priceDollars,
      int priceMaterials,
      String minRank,
      boolean rankOk,
      String unit,
      boolean unitOk,
      int cls,
      int battle,
      String icon
   ) {
   }
}
