package com.flpv.economy;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVPosts;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.combat.FLPVCarryLimits;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FLPVWarehouse {
   public static final String APP = "wh";
   public static final int C_DEPOSIT = 1;
   public static final int C_TAKE = 2;
   public static final int C_REFRESH = 3;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   private static final double MAX_DIST_SQR = 64.0;
   private static final int MAX_NBT = 3000;
   public static final int PMC_NPC_UNIT = 100;
   private static final Map<UUID, FLPVWarehouse.Session> SESSIONS = new ConcurrentHashMap<>();
   static final Map<UUID, long[]> TAKEN = new ConcurrentHashMap<>();
   private static FLPVWarehouse.FileState state;
   private static final Set<String> IVF_NOT_VEHICLES = Set.of("wrench", "paint_gun", "jerrycan", "zu23", "welder");

   private FLPVWarehouse() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("warehouse.json");
   }

   private static synchronized FLPVWarehouse.FileState state() {
      if (state == null) {
         FLPVWarehouse.FileState var0 = FLPVJson.read(file(), FLPVWarehouse.FileState.class);
         state = var0 == null ? new FLPVWarehouse.FileState() : var0;
         if (state.config == null) {
            state.config = new FLPVWarehouse.Config();
         }

         if (state.sides == null) {
            state.sides = new HashMap<>();
         }

         if (var0 == null) {
            FLPVJson.write(file(), state, true);
         }
      }

      return state;
   }

   private static void save() {
      FLPVJson.write(file(), state(), true);
   }

   public static synchronized FLPVWarehouse.Config config() {
      return state().config;
   }

   public static synchronized void resetForTests() {
      state = new FLPVWarehouse.FileState();
      TAKEN.clear();
      SESSIONS.clear();
   }

   public static synchronized int clearAll() {
      int var0 = 0;

      for (FLPVWarehouse.Side var2 : state().sides.values()) {
         var0 += var2.entries.size();
      }

      state().sides.clear();
      save();
      return var0;
   }

   private static synchronized FLPVWarehouse.Side side(FLPVTeam var0) {
      return side(var0, FLPVRanks.Subdivision.NONE);
   }

   private static synchronized FLPVWarehouse.Side side(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      String var2 = var1 != null && var1 != FLPVRanks.Subdivision.NONE ? var0.configName() + ":" + var1.name().toLowerCase(Locale.ROOT) : var0.configName();
      return state().sides.computeIfAbsent(var2, var0x -> new FLPVWarehouse.Side());
   }

   private static synchronized FLPVWarehouse.Side pmcStore(String var0) {
      return state().sides.computeIfAbsent("pmc:" + var0, var0x -> new FLPVWarehouse.Side());
   }

   public static synchronized List<FLPVWarehouse.Entry> entries(FLPVTeam var0) {
      return new ArrayList<>(side(var0).entries);
   }

   public static synchronized List<FLPVWarehouse.Entry> pmcEntries(String var0) {
      return new ArrayList<>(pmcStore(var0).entries);
   }

   public static String pmcAccessProblem(ServerPlayer var0, String var1) {
      if (var1 == null || var1.isEmpty()) {
         return "Склад ЧВК работает для бойцов ЧВК.";
      } else if (var0.hasPermissions(2)) {
         return null;
      } else {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         if (var2 != null && var2.isPmc()) {
            return var2.id.equals(var1) ? null : "Это склад другой ЧВК.";
         } else {
            return "Это склад ЧВК: открывают только её бойцы.";
         }
      }
   }

   private static boolean pmcUnlimited(ServerPlayer var0, String var1) {
      if (var0.hasPermissions(2)) {
         return true;
      } else {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         return var2 != null && var2.id.equals(var1) && var2.commands(var0.getUUID().toString());
      }
   }

   public static synchronized List<FLPVWarehouse.Entry> entries(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return new ArrayList<>(side(var0, var1).entries);
   }

   public static synchronized int count(FLPVTeam var0, String var1) {
      int var2 = 0;

      for (FLPVWarehouse.Entry var4 : side(var0).entries) {
         if (var4.item.equals(var1)) {
            var2 += var4.count;
         }
      }

      return var2;
   }

   public static boolean canOpen(ServerPlayer var0) {
      return var0.hasPermissions(2)
         || FLPVPosts.highPost(var0.getUUID())
         || FLPVLevels.getLevel(var0.getUUID()) >= config().openLevel
         || FLPVUnitPerks.warehouseOpen(var0);
   }

   public static boolean canTake(ServerPlayer var0) {
      return canOpen(var0);
   }

   public static boolean canOpenUnit(ServerPlayer var0, FLPVRanks.Subdivision var1) {
      return var0.hasPermissions(2) || var1 != null && var1 != FLPVRanks.Subdivision.NONE && FLPVUnits.getUnit(var0.getUUID()) == var1;
   }

   public static boolean unlimited(ServerPlayer var0) {
      return var0.hasPermissions(2) || FLPVPosts.highPost(var0.getUUID());
   }

   private static boolean unlimited(ServerPlayer var0, FLPVTeam var1, FLPVRanks.Subdivision var2) {
      return var2 != null && var2 != FLPVRanks.Subdivision.NONE
         ? var0.hasPermissions(2) || var0.getUUID().equals(FLPVUnits.getCommander(var1, var2)) || FLPVUnits.deputyUnit(var0.getUUID(), var1) == var2
         : unlimited(var0);
   }

   public static String accessProblem(ServerPlayer var0, FLPVTeam var1, FLPVRanks.Subdivision var2) {
      if (var1.isPlayable() && (FLPVTeams.teamOf(var0) == var1 || var0.hasPermissions(2))) {
         if (var2 != null && var2 != FLPVRanks.Subdivision.NONE) {
            return !canOpenUnit(var0, var2) && !FLPVOrgs.isMemberOf(var0.getUUID(), "pmc")
               ? "Это склад подразделения " + var2.getTag() + ": открывают только его бойцы."
               : null;
         } else {
            return canOpen(var0) ? null : "Склад стороны открывают бойцы от звания «младший сержант» (и бойцы ЛБ).";
         }
      } else {
         return "Это склад другой стороны.";
      }
   }

   public static boolean ammoWithoutLimit(String var0, String var1) {
      return "tacz:ammo".equals(var0) && (var1 == null || !var1.contains("tacz:rpg_rocket"));
   }

   private static int takenThisHour(UUID var0) {
      long[] var1 = TAKEN.get(var0);
      return var1 != null && System.currentTimeMillis() - var1[0] <= 3600000L ? (int)var1[1] : 0;
   }

   private static void addTaken(UUID var0, int var1) {
      long var2 = System.currentTimeMillis();
      TAKEN.compute(var0, (var3, var4) -> var4 != null && var2 - var4[0] <= 3600000L ? new long[]{var4[0], var4[1] + var1} : new long[]{var2, var1});
   }

   private static String nbtOf(ItemStack var0) {
      return var0.hasTag() && var0.getTag() != null ? var0.getTag().toString() : "";
   }

   private static String itemIdOf(ItemStack var0) {
      ResourceLocation var1 = BuiltInRegistries.ITEM.getKey(var0.getItem());
      return var1 == null ? "" : var1.toString();
   }

   static ItemStack stackOf(FLPVWarehouse.Entry var0, int var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var0.item);
      Item var3 = var2 == null ? Items.AIR : (Item)BuiltInRegistries.ITEM.get(var2);
      if (var3 == Items.AIR) {
         return ItemStack.EMPTY;
      } else {
         ItemStack var4 = new ItemStack(var3, var1);
         if (var0.nbt != null && !var0.nbt.isEmpty()) {
            try {
               var4.setTag(TagParser.parseTag(var0.nbt));
            } catch (Exception var6) {
               return ItemStack.EMPTY;
            }
         }

         return var4;
      }
   }

   public static boolean isIvfVehicle(ItemStack var0) {
      if (var0 != null && !var0.isEmpty() && var0.getMaxStackSize() == 1) {
         ResourceLocation var1 = BuiltInRegistries.ITEM.getKey(var0.getItem());
         if (var1 != null && "ivf".equals(var1.getNamespace()) && !IVF_NOT_VEHICLES.contains(var1.getPath())) {
            String var2 = var0.getItem().getClass().getName();
            return !var2.contains("Launcher");
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static String describe(String var0, String var1) {
      for (String var5 : new String[]{"GunId", "AmmoId", "AttachmentId"}) {
         int var6 = var1.indexOf(var5 + ":\"");
         if (var6 >= 0) {
            int var7 = var6 + var5.length() + 2;
            int var8 = var1.indexOf(34, var7);
            if (var8 > var7) {
               return var1.substring(var7, var8);
            }
         }
      }

      return var0;
   }

   private static void log(FLPVWarehouse.Side var0, String var1, String var2) {
      FLPVWarehouse.LogLine var3 = new FLPVWarehouse.LogLine();
      var3.ts = System.currentTimeMillis();
      var3.who = var1;
      var3.text = var2;
      var0.journal.add(var3);

      while (var0.journal.size() > Math.max(10, config().journalKeep)) {
         var0.journal.remove(0);
      }
   }

   private static int room(Inventory var0, ItemStack var1) {
      int var2 = 0;
      int var3 = var1.getMaxStackSize();

      for (ItemStack var5 : var0.items) {
         if (var5.isEmpty()) {
            var2 += var3;
         } else if (ItemStack.isSameItemSameTags(var5, var1)) {
            var2 += Math.max(0, var3 - var5.getCount());
         }
      }

      return var2;
   }

   public static synchronized String deposit(ServerPlayer var0, FLPVTeam var1, int var2, int var3) {
      return deposit(var0, var1, FLPVRanks.Subdivision.NONE, var2, var3);
   }

   public static synchronized String deposit(ServerPlayer var0, FLPVTeam var1, FLPVRanks.Subdivision var2, int var3, int var4) {
      String var5 = accessProblem(var0, var1, var2);
      return var5 != null ? var5 : depositInto(var0, side(var1, var2), var3, var4);
   }

   public static synchronized String depositPmc(ServerPlayer var0, String var1, int var2, int var3) {
      String var4 = pmcAccessProblem(var0, var1);
      return var4 != null ? var4 : depositInto(var0, pmcStore(var1), var2, var3);
   }

   private static String depositInto(ServerPlayer var0, FLPVWarehouse.Side var1, int var2, int var3) {
      Inventory var4 = var0.getInventory();
      if (var2 >= 0 && var2 < var4.items.size() && var3 > 0) {
         ItemStack var5 = (ItemStack)var4.items.get(var2);
         if (var5.isEmpty()) {
            return "В этой ячейке пусто.";
         } else if (isIvfVehicle(var5)) {
            return "Технику на склад сдавать нельзя: её место в ангаре.";
         } else if (FLPVRangeGun.is(var5)) {
            return "Тестовое оружие тира на склад не сдаётся.";
         } else {
            ItemStack var6 = var5.copy();
            FLPVGunSkins.strip(var6);
            String var7 = nbtOf(var6);
            if (var7.length() > 3000) {
               return "Предмет с большими данными склад не принимает.";
            } else {
               String var8 = itemIdOf(var5);
               if (var8.isEmpty()) {
                  return "Предмет неизвестен.";
               } else {
                  int var9 = Math.min(var3, var5.getCount());
                  FLPVWarehouse.Config var10 = config();
                  FLPVWarehouse.Entry var11 = null;

                  for (FLPVWarehouse.Entry var13 : var1.entries) {
                     if (var13.item.equals(var8) && var13.nbt.equals(var7)) {
                        var11 = var13;
                     }
                  }

                  if (var11 == null) {
                     if (var1.entries.size() >= var10.maxEntries) {
                        return "Склад заполнен: " + var10.maxEntries + " позиций.";
                     }

                     var11 = new FLPVWarehouse.Entry();
                     var11.id = UUID.randomUUID().toString().substring(0, 8);
                     var11.item = var8;
                     var11.nbt = var7;
                     var1.entries.add(var11);
                  }

                  var9 = Math.min(var9, var10.maxPerEntry - var11.count);
                  if (var9 <= 0) {
                     if (var11.count == 0) {
                        var1.entries.remove(var11);
                     }

                     return "Больше этого на склад не помещается.";
                  } else {
                     var11.count += var9;
                     var5.shrink(var9);
                     if (var5.isEmpty()) {
                        var4.items.set(var2, ItemStack.EMPTY);
                     }

                     var4.setChanged();
                     var0.containerMenu.broadcastChanges();
                     log(var1, var0.getGameProfile().getName(), "сдал ×" + var9 + " " + describe(var8, var7));
                     save();
                     return null;
                  }
               }
            }
         }
      } else {
         return "Нечего сдавать.";
      }
   }

   public static synchronized String take(ServerPlayer var0, FLPVTeam var1, String var2, int var3) {
      return take(var0, var1, FLPVRanks.Subdivision.NONE, var2, var3);
   }

   public static synchronized String take(ServerPlayer var0, FLPVTeam var1, FLPVRanks.Subdivision var2, String var3, int var4) {
      String var5 = accessProblem(var0, var1, var2);
      return var5 != null ? var5 : takeFrom(var0, side(var1, var2), unlimited(var0, var1, var2), var3, var4);
   }

   public static synchronized String takePmc(ServerPlayer var0, String var1, String var2, int var3) {
      String var4 = pmcAccessProblem(var0, var1);
      return var4 != null ? var4 : takeFrom(var0, pmcStore(var1), pmcUnlimited(var0, var1), var2, var3);
   }

   private static String takeFrom(ServerPlayer var0, FLPVWarehouse.Side var1, boolean var2, String var3, int var4) {
      FLPVWarehouse.Entry var5 = null;

      for (FLPVWarehouse.Entry var7 : var1.entries) {
         if (var7.id.equals(var3)) {
            var5 = var7;
         }
      }

      if (var5 == null) {
         return "Этой позиции уже нет на складе.";
      } else {
         int var16 = Math.min(Math.max(1, var4), var5.count);
         boolean var18 = !var2 && !ammoWithoutLimit(var5.item, var5.nbt);
         if (var18) {
            int var8 = Math.max(0, config().officerHourlyItems - takenThisHour(var0.getUUID()));
            if (var8 <= 0) {
               return "Лимит в час исчерпан: можно брать до " + config().officerHourlyItems + " предметов в час.";
            }

            var16 = Math.min(var16, var8);
         }

         ItemStack var19 = stackOf(var5, 1);
         if (var19.isEmpty()) {
            return "Этот предмет больше нельзя выдать.";
         } else {
            Inventory var9 = var0.getInventory();
            int var10 = room(var9, var19);
            if (var10 <= 0) {
               return "В инвентаре нет места.";
            } else {
               int var11 = FLPVCarryLimits.room(var0, var19);
               if (var11 <= 0) {
                  return FLPVCarryLimits.text(var0, FLPVCarryLimits.kind(var19));
               } else {
                  var16 = Math.min(var16, Math.min(var10, var11));
                  int var12 = 0;
                  int var13 = var19.getMaxStackSize();

                  while (var12 < var16) {
                     int var14 = Math.min(var13, var16 - var12);
                     ItemStack var15 = stackOf(var5, var14);
                     if (!var9.add(var15)) {
                        var12 += var14 - var15.getCount();
                        break;
                     }

                     var12 += var14 - var15.getCount();
                     if (!var15.isEmpty()) {
                        break;
                     }
                  }

                  if (var12 <= 0) {
                     return "В инвентаре нет места.";
                  } else {
                     var5.count -= var12;
                     if (var5.count <= 0) {
                        var1.entries.remove(var5);
                     }

                     if (var18) {
                        addTaken(var0.getUUID(), var12);
                     }

                     var0.containerMenu.broadcastChanges();
                     log(var1, var0.getGameProfile().getName(), "взял ×" + var12 + " " + describe(var5.item, var5.nbt));
                     save();
                     return null;
                  }
               }
            }
         }
      }
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (var1.getUnitId() != 100) {
         FLPVTeam var7 = FLPVTeam.byId(var1.getFactionId());
         FLPVTeam var8 = FLPVTeams.teamOf(var0);
         if (!var8.isPlayable() && !var0.hasPermissions(2)) {
            var0.sendSystemMessage(Component.literal("§c[Склад] Склад работает для игроков фракций."));
         } else {
            FLPVTeam var9 = var7.isPlayable() ? var7 : var8;
            FLPVRanks.Subdivision var5 = FLPVRanks.Subdivision.byId(var1.getUnitId());
            String var6 = accessProblem(var0, var9, var5);
            if (var6 != null) {
               var0.sendSystemMessage(Component.literal("§c[Склад] " + var6));
            } else {
               SESSIONS.put(var0.getUUID(), new FLPVWarehouse.Session(var1.getId(), var9, var5, ""));
               sendState(var0, var9, var5, var1.getId());
            }
         }
      } else {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         String var3 = var2 != null && var2.isPmc() ? var2.id : "";
         String var4 = pmcAccessProblem(var0, var3);
         if (var4 != null) {
            var0.sendSystemMessage(Component.literal("§c[Склад] " + var4));
         } else {
            SESSIONS.put(var0.getUUID(), new FLPVWarehouse.Session(var1.getId(), FLPVTeam.NONE, FLPVRanks.Subdivision.NONE, var3));
            sendStatePmc(var0, var3, var1.getId());
         }
      }
   }

   private static boolean sessionOk(ServerPlayer var0, FLPVWarehouse.Session var1) {
      return var1 == null ? false : var0.level().getEntity(var1.npcId()) instanceof FLPVDummyEntity var3 && var3.npcRole() == 4 && var0.distanceToSqr(var3) <= 64.0;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      FLPVWarehouse.Session var3 = SESSIONS.get(var0.getUUID());
      if (!sessionOk(var0, var3)) {
         SESSIONS.remove(var0.getUUID());
      } else {
         switch (var1) {
            case 1:
               int var7 = var2.readVarInt();
               int var8 = var2.readVarInt();
               String var9 = var3.org().isEmpty() ? deposit(var0, var3.side(), var3.unit(), var7, var8) : depositPmc(var0, var3.org(), var7, var8);
               result(var0, var9 == null, var9 == null ? "Сдано." : var9);
               refresh(var0, var3);
               break;
            case 2:
               String var4 = var2.readUtf(16);
               int var5 = var2.readVarInt();
               String var6 = var3.org().isEmpty() ? take(var0, var3.side(), var3.unit(), var4, var5) : takePmc(var0, var3.org(), var4, var5);
               result(var0, var6 == null, var6 == null ? "Выдано." : var6);
               refresh(var0, var3);
               break;
            case 3:
               refresh(var0, var3);
         }
      }
   }

   private static void refresh(ServerPlayer var0, FLPVWarehouse.Session var1) {
      if (var1.org().isEmpty()) {
         sendState(var0, var1.side(), var1.unit(), var1.npcId());
      } else {
         sendStatePmc(var0, var1.org(), var1.npcId());
      }
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "wh", 2, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 160);
      });
   }

   private static synchronized void sendState(ServerPlayer var0, FLPVTeam var1, FLPVRanks.Subdivision var2, int var3) {
      String var4 = var2 != null && var2 != FLPVRanks.Subdivision.NONE ? var1.label() + " · " + var2.getTag() : var1.label();
      sendStateOf(var0, side(var1, var2), accessProblem(var0, var1, var2) == null, unlimited(var0, var1, var2), var4, var3);
   }

   private static synchronized void sendStatePmc(ServerPlayer var0, String var1, int var2) {
      FLPVOrgs.Org var3 = FLPVOrgs.byId(var1);
      sendStateOf(var0, pmcStore(var1), pmcAccessProblem(var0, var1) == null, pmcUnlimited(var0, var1), "ЧВК" + (var3 == null ? "" : " · " + var3.name), var2);
   }

   private static void sendStateOf(ServerPlayer var0, FLPVWarehouse.Side var1, boolean var2, boolean var3, String var4, int var5) {
      FLPVWarehouse.Config var6 = config();
      int var7 = var3 ? -1 : Math.max(0, var6.officerHourlyItems - takenThisHour(var0.getUUID()));
      FLPVApps.send(var0, "wh", 1, var6x -> {
         var6x.writeInt(var5);
         var6x.writeUtf(var4, 40);
         var6x.writeInt(var1.entries.size());
         var6x.writeInt(var6.maxEntries);
         var6x.writeBoolean(var2);
         var6x.writeInt(var7);
         var6x.writeVarInt(var1.entries.size());

         for (FLPVWarehouse.Entry var8 : var1.entries) {
            var6x.writeUtf(var8.id, 16);
            var6x.writeUtf(var8.item, 80);
            var6x.writeUtf(var8.nbt, 3016);
            var6x.writeVarInt(var8.count);
         }

         int var10 = Math.max(0, var1.journal.size() - Math.max(10, config().journalKeep));
         var6x.writeVarInt(var1.journal.size() - var10);

         for (int var11 = var10; var11 < var1.journal.size(); var11++) {
            FLPVWarehouse.LogLine var9 = var1.journal.get(var11);
            var6x.writeLong(var9.ts);
            var6x.writeUtf(var9.who, 40);
            var6x.writeUtf(var9.text, 120);
         }
      });
   }

   public static void onLogout(UUID var0) {
      SESSIONS.remove(var0);
   }

   public static final class Config {
      public int maxEntries = 120;
      public int maxPerEntry = 20000;
      public int openLevel = 5;
      public int officerLevel = 9;
      public int officerHourlyItems = 64;
      public int journalKeep = 60;
   }

   public static final class Entry {
      public String id = "";
      public String item = "";
      public String nbt = "";
      public int count;
   }

   private static final class FileState {
      FLPVWarehouse.Config config = new FLPVWarehouse.Config();
      Map<String, FLPVWarehouse.Side> sides = new HashMap<>();
   }

   public static final class LogLine {
      public long ts;
      public String who = "";
      public String text = "";
   }

   private record Session(int npcId, FLPVTeam side, FLPVRanks.Subdivision unit, String org) {
   }

   public static final class Side {
      public List<FLPVWarehouse.Entry> entries = new ArrayList<>();
      public List<FLPVWarehouse.LogLine> journal = new ArrayList<>();
   }
}
