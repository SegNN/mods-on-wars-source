package com.flpv.org;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVTreasury;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVContracts {
   public static final String OPEN = "OPEN";
   public static final String TAKEN = "TAKEN";
   public static final String DONE = "DONE";
   public static final String CANCELLED = "CANCELLED";
   public static final String EXPIRED = "EXPIRED";
   public static final String[][] KINDS = new String[][]{
      {"capture", "ПОМОЩЬ В ЗАХВАТЕ"},
      {"kill", "ЛИКВИДАЦИЯ ИГРОКОВ ПРОТИВНИКА"},
      {"defend", "ОБОРОНА ТОЧКИ"},
      {"escort", "СОПРОВОЖДЕНИЕ"},
      {"ally", "ВРЕМЕННЫЙ СОЮЗ"},
      {"other", "ДРУГОЕ"}
   };
   public static final int MAX_OPEN_PER_FACTION = 8;
   public static final int MAX_TAKEN_PER_ORG = 3;
   public static final int KEEP_CLOSED = 60;
   public static final int TITLE_MAX = 40;
   public static final int DESC_MAX = 160;
   private static FLPVContracts.State state;
   private static volatile Map<String, FLPVTeam> truces = Map.of();
   private static volatile boolean loaded;
   public static final int MIN_WAIT_MINUTES = 10;
   public static final int MAX_WAIT_MINUTES = 43200;
   public static final long MIN_WORK_MS = 600000L;
   private static int tickCounter;

   private FLPVContracts() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("org_contracts.json");
   }

   private static synchronized FLPVContracts.State state() {
      if (state == null) {
         FLPVContracts.State var0 = FLPVJson.read(file(), FLPVContracts.State.class);
         boolean var1 = var0 == null;
         if (var1) {
            var0 = FLPVJson.read(FLPVJson.dir().resolve("contracts.json"), FLPVContracts.State.class);
         }

         state = var0 == null ? new FLPVContracts.State() : var0;
         if (state.list == null) {
            state.list = new ArrayList<>();
         }

         truces(false);
         if (var1) {
            save();
         }
      }

      return state;
   }

   private static void save() {
      FLPVJson.write(file(), state(), true);
      truces(true);
   }

   public static FLPVTeam truceSide(String var0) {
      if (!loaded) {
         state();
      }

      return var0 == null ? FLPVTeam.NONE : truces.getOrDefault(var0, FLPVTeam.NONE);
   }

   private static void truces(boolean var0) {
      HashMap<String, FLPVContracts.Contract> var1 = new HashMap<>();

      for (FLPVContracts.Contract var3 : state.list) {
         if ("TAKEN".equals(var3.status) && !var3.orgId.isEmpty() && var3.side().isPlayable()) {
            FLPVContracts.Contract var4 = var1.get(var3.orgId);
            if (var4 == null || var3.takenAt < var4.takenAt) {
               var1.put(var3.orgId, var3);
            }
         }
      }

      HashMap<String, FLPVTeam> var12 = new HashMap<>();
      Map<String, FLPVTeam> var13 = truces;
      var1.forEach((var1x, var2) -> var12.put(var1x, var2.side()));
      truces = Map.copyOf(var12);
      loaded = true;
      if (var0 && !var12.equals(var13)) {
         MinecraftServer var14 = ServerLifecycleHooks.getCurrentServer();
         if (var14 != null) {
            HashSet<String> var5 = new HashSet<>(var13.keySet());
            var5.addAll(var12.keySet());

            for (String var7 : var5) {
               FLPVTeam var8 = (FLPVTeam)var13.get(var7);
               FLPVTeam var9 = (FLPVTeam)var12.get(var7);
               if (var8 != var9) {
                  FLPVOrgs.Org var10 = FLPVOrgs.byId(var7);
                  String var11 = var10 == null ? "" : " «" + var10.name + "»";
                  if (var8 != null) {
                     tellTruce(
                        var14,
                        var7,
                        var8,
                        "§6[Контракты] §cКонтракт ЧВК" + var11 + " и " + var8.label() + " закончился: они снова могут стрелять друг в друга."
                     );
                  }

                  if (var9 != null) {
                     tellTruce(
                        var14,
                        var7,
                        var9,
                        "§6[Контракты] §aЧВК"
                           + var11
                           + " работает на сторону «"
                           + var9.label()
                           + "»: пока контракт идёт, урона друг по другу и по технике нет."
                     );
                  }
               }
            }
         }
      }
   }

   private static void tellTruce(MinecraftServer var0, String var1, FLPVTeam var2, String var3) {
      for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
         String var6 = FLPVFriendlyFire.factionOf(var5.getUUID());
         if (var6.equals(var2.name()) || var6.equals("pmc:" + var1)) {
            tell(var5, var3);
         }
      }
   }

   public static synchronized void resetForTests() {
      state = new FLPVContracts.State();
      state.wipedR49 = true;
      save();
   }

   public static synchronized int wipeAll(MinecraftServer var0) {
      int var1 = state().list.size();

      for (FLPVContracts.Contract var3 : new ArrayList<>(state().list)) {
         if ("OPEN".equals(var3.status) || "TAKEN".equals(var3.status)) {
            close(var0, var3, "CANCELLED", "Контракт «" + var3.title + "» снят: история контрактов очищена, залог возвращён.");
         }
      }

      state().list.clear();
      state().wipedR49 = true;
      save();
      return var1;
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      synchronized (FLPVContracts.class) {
         if (!state().wipedR49) {
            int var2 = wipeAll(var0.getServer());
            FLPV.LOGGER.info("Contracts: the history is deleted once (round 49), {} contracts removed", var2);
         }
      }
   }

   public static synchronized List<FLPVContracts.Contract> all() {
      return new ArrayList<>(state().list);
   }

   public static synchronized FLPVContracts.Contract get(int var0) {
      for (FLPVContracts.Contract var2 : state().list) {
         if (var2.id == var0) {
            return var2;
         }
      }

      return null;
   }

   public static String kindName(String var0) {
      for (String[] var4 : KINDS) {
         if (var4[0].equals(var0)) {
            return var4[1];
         }
      }

      return "ДРУГОЕ";
   }

   private static FLPVTeam sideOf(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      return var1.isPlayable() ? var1 : FLPVTeam.NONE;
   }

   public static boolean canOrder(ServerPlayer var0) {
      return var0.hasPermissions(2) || sideOf(var0).isPlayable() && FLPVFactionApp.isLeader(var0);
   }

   public static boolean visibleFor(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return true;
      } else {
         return !FLPVOrgs.anyPmc()
            ? false
            : FLPVFactionApp.isLeader(var0)
               || FLPVUnits.isCommander(var0.getUUID())
               || FLPVOrgs.isMemberOf(var0.getUUID(), "sso")
               || FLPVOrgs.isMemberOf(var0.getUUID(), "pmc");
      }
   }

   private static void tell(ServerPlayer var0, String var1) {
      if (var0 != null) {
         var0.sendSystemMessage(Component.literal(var1));
      }
   }

   private static void tellSide(MinecraftServer var0, FLPVTeam var1, String var2) {
      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         if (FLPVTeams.teamOf(var4) == var1 && FLPVFactionApp.isLeader(var4)) {
            tell(var4, var2);
         }
      }
   }

   public static boolean supports(FLPVOrgs.Org var0, FLPVTeam var1) {
      if (var0 != null && var1 != null && var1.isPlayable()) {
         for (FLPVContracts.Contract var3 : state().list) {
            if ("TAKEN".equals(var3.status) && var0.id.equals(var3.orgId) && var1.configName().equals(var3.faction)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static synchronized void addTakenForTests(String var0, FLPVTeam var1) {
      FLPVContracts.Contract var2 = new FLPVContracts.Contract();
      FLPVContracts.State var10001 = state();
      int var3 = var10001.next;
      var10001.next += 1;
      var2.id = var3;
      var2.faction = var1.configName();
      var2.title = "test";
      var2.status = "TAKEN";
      var2.orgId = var0;
      var2.created = System.currentTimeMillis();
      var2.takenAt = var2.created;
      state().list.add(var2);
      truces(true);
   }

   public static synchronized String create(ServerPlayer var0, String var1, String var2, String var3, long var4, int var6, int var7) {
      return createMinutes(var0, var1, var2, var3, var4, var6, Math.max(1, Math.min(336, var7)) * 60);
   }

   public static synchronized String createMinutes(ServerPlayer var0, String var1, String var2, String var3, long var4, int var6, int var7) {
      if (!canOrder(var0)) {
         return "Заказывать контракты может лидер или генерал фракции.";
      } else {
         FLPVTeam var8 = sideOf(var0);
         if (!var8.isPlayable()) {
            return "Контракт заказывает фракция: вступите в сторону.";
         } else if (!FLPVOrgs.anyPmc()) {
            return "Пока нет ни одной ЧВК: контракт брать некому.";
         } else {
            String var9 = FLPVOrgs.cleanName(var2);
            String var10 = FLPVOrgs.cleanName(var3);
            if (var9.length() < 3) {
               return "Название задания: от 3 символов.";
            } else {
               if (var9.length() > 40) {
                  var9 = var9.substring(0, 40);
               }

               if (var10.length() > 160) {
                  var10 = var10.substring(0, 160);
               }

               boolean var11 = false;

               for (String[] var15 : KINDS) {
                  if (var15[0].equals(var1)) {
                     var11 = true;
                  }
               }

               if (!var11) {
                  var1 = "other";
               }

               if (var4 < 0L || var6 < 0) {
                  return "Награда не может быть отрицательной.";
               } else if (var6 > 0) {
                  return "Трофеями за контракт не платят, только долларами.";
               } else if (var4 <= 100000000L && var6 <= 100000) {
                  int var17 = 0;

                  for (FLPVContracts.Contract var20 : state().list) {
                     if (var20.faction.equals(var8.configName()) && ("OPEN".equals(var20.status) || "TAKEN".equals(var20.status))) {
                        var17++;
                     }
                  }

                  if (var17 >= 8) {
                     return "У фракции уже " + var17 + " действующих контрактов: закройте лишние.";
                  } else if (var4 > 0L && FLPVTreasury.dollars(var8) < var4) {
                     return "В казне фракции не хватает долларов: нужно " + var4 + " $.";
                  } else if (!var0.hasPermissions(2) && var4 > FLPVTreasury.dollars(var8) / 5L) {
                     return "Один контракт — не больше пятой части казны: до " + FLPVTreasury.dollars(var8) / 5L + " $.";
                  } else if (!var0.hasPermissions(2) && var6 > FLPVMaterials.faction(var8) / 5) {
                     return "Один контракт — не больше пятой части склада: до " + FLPVMaterials.faction(var8) / 5 + " троф.";
                  } else if (var6 > 0 && FLPVMaterials.faction(var8) < var6) {
                     return "В фонде стороны не хватает трофеев: нужно " + var6 + ".";
                  } else if (var4 > 0L && !FLPVTreasury.takeDollars(var8, var4)) {
                     return "Казна фракции изменилась: повторите.";
                  } else if (var6 > 0 && !FLPVMaterials.takeFaction(var8, var6)) {
                     if (var4 > 0L) {
                        FLPVTreasury.addDollars(var8, var4);
                     }

                     return "Склад фракции изменился: повторите.";
                  } else {
                     FLPVContracts.Contract var19 = new FLPVContracts.Contract();
                     var19.id = state().next++;
                     var19.faction = var8.configName();
                     var19.creator = var0.getGameProfile().getName();
                     var19.creatorId = var0.getUUID().toString();
                     var19.kind = var1;
                     var19.title = var9;
                     var19.desc = var10;
                     var19.dollars = var4;
                     var19.materials = var6;
                     var19.created = System.currentTimeMillis();
                     var19.expires = var19.created + Math.max(10, Math.min(43200, var7)) * 60000L;
                     state().list.add(var19);
                     trim();
                     save();
                     FLPVTreasury.syncTeam(var0.server, var8);
                     FLPVActionLog.log(var19.creator, var8.label(), "заказал контракт №" + var19.id, var9 + ": " + var4 + " $, " + var6 + " троф.");

                     for (ServerPlayer var22 : var0.server.getPlayerList().getPlayers()) {
                        FLPVOrgs.Org var16 = FLPVOrgs.of(var22.getUUID());
                        if (var16 != null && var16.isPmc() && var16.commands(var22.getUUID().toString())) {
                           tell(
                              var22,
                              "§6[Контракты] §f"
                                 + var8.label()
                                 + " заказала: §e"
                                 + var9
                                 + " §7("
                                 + var4
                                 + " $"
                                 + (var6 > 0 ? ", " + var6 + " троф." : "")
                                 + ")"
                           );
                        }
                     }

                     return null;
                  }
               } else {
                  return "Награда слишком большая.";
               }
            }
         }
      }
   }

   private static void trim() {
      ArrayList var0 = new ArrayList();

      for (FLPVContracts.Contract var2 : state().list) {
         if (!"OPEN".equals(var2.status) && !"TAKEN".equals(var2.status)) {
            var0.add(var2);
         }
      }

      while (var0.size() > 60) {
         FLPVContracts.Contract var3 = (FLPVContracts.Contract)var0.remove(0);
         state().list.remove(var3);
      }
   }

   public static synchronized String take(ServerPlayer var0, int var1) {
      FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
      if (var2 == null || !var2.isPmc()) {
         return "Контракты берёт только ЧВК.";
      } else if (!var2.commands(var0.getUUID().toString())) {
         return "Брать контракт может командир ЧВК или его зам.";
      } else {
         FLPVContracts.Contract var3 = get(var1);
         if (var3 != null && "OPEN".equals(var3.status)) {
            if (!var0.getUUID().toString().equals(var3.creatorId)
               && (
                  !sideOf(var0).configName().equals(var3.faction)
                     || !FLPVCommandRoles.isGeneral(var0.getUUID(), sideOf(var0)) && !FLPVTeamLeaderManager.isTeamLeader(var0.getUUID())
               )) {
               int var4 = 0;

               for (FLPVContracts.Contract var6 : state().list) {
                  if ("TAKEN".equals(var6.status) && var2.id.equals(var6.orgId)) {
                     var4++;
                  }
               }

               FLPVTeam var7 = truceSide(var2.id);
               if (var7.isPlayable() && var7 != var3.side()) {
                  return "ЧВК уже работает на сторону «" + var7.label() + "». Контракт другой стороны можно взять, когда этот закончится.";
               } else if (var4 >= 3) {
                  return "ЧВК может вести не больше 3 контрактов сразу.";
               } else {
                  var3.status = "TAKEN";
                  var3.orgId = var2.id;
                  var3.orgName = var2.name;
                  var3.takenAt = System.currentTimeMillis();
                  save();
                  FLPVOrgs.broadcast(var0.server, var2, "§6[Контракты] §fЧВК взяла контракт §e" + var3.title + "§f.");
                  tellSide(var0.server, var3.side(), "§6[Контракты] §fЧВК §e" + var2.name + " §fвзяла ваш контракт §e" + var3.title + "§f.");
                  FLPVActionLog.log(var0.getGameProfile().getName(), var2.name, "взял контракт №" + var3.id, var3.title);
                  return null;
               }
            } else {
               return "Контракт своей же фракции взять нельзя: заказывает один, исполняет другой.";
            }
         } else {
            return "Контракт уже не доступен.";
         }
      }
   }

   public static synchronized String drop(ServerPlayer var0, int var1) {
      FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
      if (var2 != null && var2.commands(var0.getUUID().toString())) {
         FLPVContracts.Contract var3 = get(var1);
         if (var3 != null && "TAKEN".equals(var3.status) && var2.id.equals(var3.orgId)) {
            var3.status = "OPEN";
            var3.orgId = "";
            var3.orgName = "";
            var3.takenAt = 0L;
            var3.expires = Math.max(var3.expires, System.currentTimeMillis() + 86400000L);
            save();
            tellSide(var0.server, var3.side(), "§6[Контракты] §fЧВК §e" + var2.name + " §fотказалась от контракта §e" + var3.title + "§f: он снова открыт.");
            return null;
         } else {
            return "Это не ваш контракт.";
         }
      } else {
         return "Отказаться может командир ЧВК или его зам.";
      }
   }

   private static boolean mayManage(ServerPlayer var0, FLPVContracts.Contract var1) {
      return var0.hasPermissions(2) || canOrder(var0) && sideOf(var0).configName().equals(var1.faction);
   }

   public static synchronized String complete(ServerPlayer var0, int var1) {
      FLPVContracts.Contract var2 = get(var1);
      if (var2 == null) {
         return "Контракта нет.";
      } else if (!mayManage(var0, var2)) {
         return "Подтвердить выполнение может только заказчик.";
      } else if (!"TAKEN".equals(var2.status)) {
         return "Контракт ещё никто не взял.";
      } else {
         FLPVOrgs.Org var3 = FLPVOrgs.byId(var2.orgId);
         if (var3 == null) {
            return "Исполнитель распущен: контракт снова открыт.";
         } else if (!var0.hasPermissions(2) && var2.takenAt > 0L && System.currentTimeMillis() - var2.takenAt < 600000L) {
            long var6 = (600000L - (System.currentTimeMillis() - var2.takenAt) + 59999L) / 60000L;
            return "Рано: выплатить награду можно через " + var6 + " мин. Контракт в силе.";
         } else if (var3.dollars + var2.dollars > 2000000000L) {
            return "Казна ЧВК переполнена: выплатить награду некуда.";
         } else {
            FLPVOrgs.payTreasury(var3, var2.dollars, var2.materials, "контракт «" + var2.title + "»");
            var2.status = "DONE";
            var2.closedAt = System.currentTimeMillis();
            save();
            double var4 = FLPVPmcPoints.onContractDone(var3);
            if (var4 > 0.0) {
               FLPVOrgs.broadcast(var0.server, var3, "§6[Контракты] §7Трофеи ЧВК: +" + String.format(Locale.ROOT, "%.1f", var4));
            }

            FLPVOrgs.broadcast(
               var0.server,
               var3,
               "§6[Контракты] §aКонтракт «"
                  + var2.title
                  + "» выполнен: в казну "
                  + var2.dollars
                  + " $"
                  + (var2.materials > 0 ? ", " + var2.materials + " троф." : "")
                  + "."
            );
            FLPVActionLog.log(var0.getGameProfile().getName(), var3.name, "закрыл контракт №" + var2.id, var2.dollars + " $, " + var2.materials + " троф.");
            return null;
         }
      }
   }

   public static synchronized String cancel(ServerPlayer var0, int var1) {
      FLPVContracts.Contract var2 = get(var1);
      if (var2 == null) {
         return "Контракта нет.";
      } else if (!mayManage(var0, var2)) {
         return "Отменить может только заказчик.";
      } else {
         return !"OPEN".equals(var2.status) && !"TAKEN".equals(var2.status)
            ? "Контракт уже закрыт."
            : close(var0.server, var2, "CANCELLED", "Контракт «" + var2.title + "» отменён заказчиком: залог возвращён.");
      }
   }

   public static synchronized String cancelAdmin(MinecraftServer var0, int var1) {
      FLPVContracts.Contract var2 = get(var1);
      if (var2 == null) {
         return "Контракта нет.";
      } else {
         return !"OPEN".equals(var2.status) && !"TAKEN".equals(var2.status)
            ? "Контракт уже закрыт."
            : close(var0, var2, "CANCELLED", "Контракт «" + var2.title + "» отменён администратором: залог возвращён.");
      }
   }

   private static String close(MinecraftServer var0, FLPVContracts.Contract var1, String var2, String var3) {
      FLPVTeam var4 = var1.side();
      if (var1.dollars > 0L && var4.isPlayable()) {
         long var5 = FLPVTreasury.addDollars(var4, var1.dollars);
         if (var5 < var1.dollars) {
            FLPV.LOGGER
               .warn(
                  "Contract {}: the treasury of {} is full, {} of {} $ could not be returned", new Object[]{var1.id, var4, var1.dollars - var5, var1.dollars}
               );
         }
      }

      if (var1.materials > 0 && var4.isPlayable()) {
         int var7 = FLPVMaterials.addFaction(var4, var1.materials);
         if (var7 < var1.materials) {
            FLPV.LOGGER
               .warn(
                  "Contract {}: the material pool of {} is full, {} of {} could not be returned",
                  new Object[]{var1.id, var4, var1.materials - var7, var1.materials}
               );
         }
      }

      FLPVOrgs.Org var8 = FLPVOrgs.byId(var1.orgId);
      if (var8 != null) {
         FLPVOrgs.broadcast(var0, var8, "§6[Контракты] §c" + var3);
      }

      var1.status = var2;
      var1.closedAt = System.currentTimeMillis();
      save();
      if (var4.isPlayable() && var0 != null) {
         FLPVTreasury.syncTeam(var0, var4);
      }

      return null;
   }

   static synchronized void orgGone(FLPVOrgs.Org var0) {
      boolean var1 = false;

      for (FLPVContracts.Contract var3 : state().list) {
         if ("TAKEN".equals(var3.status) && var0.id.equals(var3.orgId)) {
            var3.status = "OPEN";
            var3.orgId = "";
            var3.orgName = "";
            var3.takenAt = 0L;
            var3.expires = Math.max(var3.expires, System.currentTimeMillis() + 86400000L);
            var1 = true;
         }
      }

      if (var1) {
         save();
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         if (++tickCounter % 1200 == 0) {
            try {
               expire(var0.getServer(), System.currentTimeMillis());
            } catch (Throwable var2) {
               FLPV.LOGGER.warn("Contracts: expiry failed: {}", var2.toString());
            }
         }
      }
   }

   public static synchronized int expire(MinecraftServer var0, long var1) {
      int var3 = 0;

      for (FLPVContracts.Contract var5 : new ArrayList<>(state().list)) {
         if ("OPEN".equals(var5.status) && var5.expires > 0L && var5.expires < var1) {
            close(var0, var5, "EXPIRED", "Контракт «" + var5.title + "» не нашёл исполнителя: залог возвращён.");
            tellSide(var0, var5.side(), "§6[Контракты] §fКонтракт §e" + var5.title + " §fне нашёл исполнителя: залог вернулся в казну.");
            var3++;
         }
      }

      return var3;
   }

   public static synchronized List<FLPVContracts.Contract> visibleList(ServerPlayer var0) {
      ArrayList<FLPVContracts.Contract> var1 = new ArrayList<>();
      boolean var2 = var0.hasPermissions(2);
      FLPVTeam var3 = sideOf(var0);
      FLPVOrgs.Org var4 = FLPVOrgs.of(var0.getUUID());

      for (FLPVContracts.Contract var6 : state().list) {
         boolean var7 = var3.isPlayable() && var6.faction.equals(var3.configName());
         boolean var8 = var4 != null && var4.isPmc() && var4.id.equals(var6.orgId);
         boolean var9 = "OPEN".equals(var6.status);
         if (var2 || var7 || var8 || var4 != null && var4.isPmc() && var9) {
            var1.add(var6);
         }
      }

      var1.sort((var0x, var1x) -> {
         int var2x = rank(var0x.status);
         int var3x = rank(var1x.status);
         return var2x != var3x ? Integer.compare(var2x, var3x) : Long.compare(var1x.created, var0x.created);
      });
      return var1.size() > 60 ? new ArrayList<>(var1.subList(0, 60)) : var1;
   }

   private static int rank(String var0) {
      return switch (var0) {
         case "OPEN" -> 0;
         case "TAKEN" -> 1;
         default -> 2;
      };
   }

   public static synchronized int takenBy(String var0) {
      int var1 = 0;

      for (FLPVContracts.Contract var3 : state().list) {
         if ("TAKEN".equals(var3.status) && var3.orgId.equals(var0)) {
            var1++;
         }
      }

      return var1;
   }

   public static String describe(FLPVContracts.Contract var0) {
      return "§7№"
         + var0.id
         + " §f"
         + var0.title
         + " §7("
         + var0.faction.toUpperCase(Locale.ROOT)
         + ", "
         + var0.status
         + ", "
         + var0.dollars
         + " $, "
         + var0.materials
         + " троф."
         + (var0.orgName.isEmpty() ? "" : ", " + var0.orgName)
         + ")";
   }

   static UUID parse(String var0) {
      return FLPVOrgs.parse(var0);
   }

   public static final class Contract {
      public int id;
      public String faction = "";
      public String creator = "";
      public String creatorId = "";
      public String kind = "other";
      public String title = "";
      public String desc = "";
      public long dollars;
      public int materials;
      public long created;
      public long expires;
      public String status = "OPEN";
      public String orgId = "";
      public String orgName = "";
      public long takenAt;
      public long closedAt;

      public FLPVTeam side() {
         return FLPVTeam.parse(this.faction);
      }
   }

   private static final class State {
      int next = 1;
      List<FLPVContracts.Contract> list = new ArrayList<>();
      boolean wipedR49;
   }
}
