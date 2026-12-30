package com.flpv.supplier;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.decor.FLPVDecor;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVAttachmentTree;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVFactoryManager;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTrophyGear;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.medical.FLPVMedicine;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVCarryLimits;
import com.flpv.server.interaction.FLPVDummyManager;
import com.fpsvo.campaign.SvoPhases;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVNeutralTrader {
   public static final String APP = "trader";
   public static final int S_STATE = 2;
   public static final int C_BUY = 1;
   public static final int C_FUND = 2;
   public static final int TAB_GOODS = 0;
   public static final int TAB_FOREIGN = 1;
   public static final int TAB_DAY = 2;
   public static final int TAB_SELL = 3;
   public static final int TAB_DECOR = 4;
   public static final String SELL_ALL = "s:all";
   public static final int MAX_TIMES = 10;
   private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   private static final double REACH = 8.0;
   private static final Set<String> START_GEAR = Set.of(
      "gear:burn_green",
      "gear:burn_yellow",
      "gear:lockpick",
      "gear:bandages",
      "gear:medkit",
      "gear:walkietalkie",
      "gear:binoculars",
      "gear:rangefinder",
      "gear:knife",
      "gear:machete",
      "gear:pickaxe",
      "gear:snow_shovel",
      "gear:iron_axe"
   );
   private static FLPVNeutralTrader.Config cfg;
   private static FLPVNeutralTrader.State state;
   private static int ticks;

   private static List<FLPVNeutralTrader.DayGood> startDayGoods() {
      ArrayList var0 = new ArrayList();
      FLPVNeutralTrader.DayGood var1 = new FLPVNeutralTrader.DayGood("ivf:rpg29", 120, 3, 6);
      var1.with = "ivf:launcher:pg29v";
      var1.withCount = 2;
      var0.add(var1);
      var0.add(new FLPVNeutralTrader.DayGood("fracturepoint:thermal_helmet_ru", 150, 2, 3));
      var0.add(new FLPVNeutralTrader.DayGood("fracturepoint:thermal_helmet_nato", 150, 2, 3));
      var0.add(new FLPVNeutralTrader.DayGood("fullfud:fpv_drone_rpg26", 100, 3, 6));
      FLPVNeutralTrader.DayGood var2 = new FLPVNeutralTrader.DayGood("ivf:javelin", 150, 2, 6);
      var2.with = "ivf:launcher:javelin_missile";
      var2.withCount = 1;
      var0.add(var2);
      return var0;
   }

   private FLPVNeutralTrader() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("neutral_trader.json");
   }

   public static synchronized FLPVNeutralTrader.Config config() {
      if (cfg != null) {
         return cfg;
      } else {
         FLPVNeutralTrader.Config var0 = FLPVJson.read(file(), FLPVNeutralTrader.Config.class);
         if (var0 == null) {
            var0 = new FLPVNeutralTrader.Config();
         }

         boolean var1 = var0.goods == null;
         if (var1) {
            var0.goods = new ArrayList<>();

            for (FLPVFactoryCatalog.Entry var3 : FLPVFactoryCatalog.all()) {
               if (var3.enabled && (var3.side == null || var3.side.isBlank() || "any".equalsIgnoreCase(var3.side))) {
                  boolean var4 = "AMMO".equals(var3.category) && var3.id.startsWith("ammo:") && !var3.id.contains("rocket");
                  if ((START_GEAR.contains(var3.id) || var4) && !FLPVFactoryCatalog.buildStack(var3, 1).isEmpty()) {
                     FLPVNeutralTrader.Good var5 = new FLPVNeutralTrader.Good();
                     var5.item = var3.itemId;
                     var5.nbt = var3.nbt == null ? "" : var3.nbt;
                     var5.name = clip(var3.name == null ? var3.itemId : var3.name);
                     var5.count = Math.max(1, var3.count);
                     var5.dollars = (int)Math.max(1L, Math.round(FLPVFactoryManager.shopDollars(var3, 1.0, false) * var0.factor));
                     var0.goods.add(var5);
                  }
               }
            }
         }

         boolean var6 = var0.version < 8;
         if (var0.version < 2) {
            var0.goods.removeIf(var0x -> (var0x.item + var0x.nbt).contains("rpg_rocket") || var0x.item.contains("zu23"));
         }

         if (var0.version < 3) {
            for (FLPVNeutralTrader.Good var15 : var0.goods) {
               if (var15 != null && "minecraft:iron_axe".equals(var15.item)) {
                  var15.item = "flpv:lumber_axe";
                  if ("Топор (железный)".equals(var15.name)) {
                     var15.name = "Топор лесоруба";
                  }
               }
            }

            var0.version = 3;
         }

         if (var0.version < 4) {
            if (var0.dayGoods != null) {
               for (FLPVNeutralTrader.DayGood var16 : var0.dayGoods) {
                  if (var16 != null && "ivf:launcher:rpg29".equals(var16.id)) {
                     var16.id = "ivf:rpg29";
                  }
               }

               var0.dayGoods.removeIf(var0x -> var0x == null || FLPVFractureArmor.gone(var0x.id));

               for (FLPVNeutralTrader.DayGood var17 : startDayGoods()) {
                  if (var0.dayGoods.stream().noneMatch(var1x -> var17.id.equals(var1x.id))) {
                     var0.dayGoods.add(var17);
                  }
               }
            }

            var0.version = 4;
         }

         if (var0.version < 5) {
            var0.version = 5;
         }

         if (var1 || var0.version < 6) {
            if (var0.goods.stream().noneMatch(var0x -> var0x != null && "flpv:pickaxe".equals(var0x.item))) {
               FLPVNeutralTrader.Good var10 = new FLPVNeutralTrader.Good();
               var10.item = "flpv:pickaxe";
               var10.name = "Кирка";
               var10.count = 1;
               var10.dollars = 42;
               var0.goods.add(var10);
            }

            var0.version = 6;
         }

         if (var1 || var0.version < 7) {
            if (var0.goods.stream().noneMatch(var0x -> var0x != null && "flpv:guitar".equals(var0x.item))) {
               FLPVNeutralTrader.Good var11 = new FLPVNeutralTrader.Good();
               var11.item = "flpv:guitar";
               var11.name = "Гитара";
               var11.count = 1;
               var11.dollars = 120;
               var0.goods.add(var11);
            }

            var0.version = 7;
         }

         if (var1 || var0.version < 8) {
            for (FLPVNeutralTrader.Good var18 : var0.goods) {
               if (var18 != null) {
                  if ("marbledsfirstaid:bandages".equals(var18.item) && "Бинты".equals(var18.name)) {
                     var18.name = "Бинт";
                  }

                  var18.item = FLPVMedicine.modernId(var18.item);
               }
            }

            if (var0.goods.stream().noneMatch(var0x -> var0x != null && "flpv:medkit".equals(var0x.item))) {
               FLPVNeutralTrader.Good var13 = new FLPVNeutralTrader.Good();
               var13.item = "flpv:medkit";
               var13.name = "Аптечка";
               var13.count = 1;
               var13.dollars = 83;
               var0.goods.add(var13);
            }

            var0.version = 8;
         }

         List<FLPVNeutralTrader.Good> var14 = decor();
         if (var0.decor < var14.size()) {
            for (FLPVNeutralTrader.Good var20 : var14.subList(Math.max(0, var0.decor), var14.size())) {
               if (var0.goods.stream().noneMatch(var1x -> var1x != null && var20.item.equals(var1x.item))) {
                  var0.goods.add(var20);
               }
            }

            var0.decor = var14.size();
            var6 = true;
         }

         if (var0.dayGoods == null) {
            var0.dayGoods = startDayGoods();
         }

         if (var0.foreignTrophies == null) {
            var0.foreignTrophies = new int[0];
         }

         cfg = var0;
         if (var1 || var6) {
            save();
         }

         return var0;
      }
   }

   private static List<FLPVNeutralTrader.Good> decor() {
      ArrayList var0 = new ArrayList();

      for (FLPVDecor.Offer var2 : FLPVDecor.GOODS) {
         FLPVNeutralTrader.Good var3 = new FLPVNeutralTrader.Good();
         var3.item = var2.item();
         var3.name = var2.name();
         var3.count = var2.count();
         var3.dollars = var2.dollars();
         var0.add(var3);
      }

      return var0;
   }

   private static int tabOf(FLPVNeutralTrader.Good var0) {
      return var0.item != null && var0.item.startsWith("flpv:decor_") ? 4 : 0;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), cfg, true);
   }

   static ItemStack stack(FLPVNeutralTrader.Good var0) {
      ResourceLocation var1 = ResourceLocation.tryParse(var0.item == null ? "" : var0.item);
      if (var1 == null) {
         return ItemStack.EMPTY;
      } else {
         Item var2 = (Item)BuiltInRegistries.ITEM.get(var1);
         if (var2 == Items.AIR) {
            return ItemStack.EMPTY;
         } else {
            ItemStack var3 = new ItemStack(var2, Math.max(1, var0.count));
            if (var0.nbt != null && !var0.nbt.isBlank()) {
               try {
                  var3.setTag(TagParser.parseTag(var0.nbt));
               } catch (Exception var5) {
                  return ItemStack.EMPTY;
               }
            }

            return var3;
         }
      }
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("neutral_trader_state.json");
   }

   private static synchronized FLPVNeutralTrader.State state() {
      if (state == null) {
         state = FLPVJson.read(stateFile(), FLPVNeutralTrader.State.class);
         if (state == null) {
            state = new FLPVNeutralTrader.State();
         }

         if (state.buyers == null) {
            state.buyers = new ArrayList<>();
         }
      }

      return state;
   }

   private static synchronized void saveState() {
      FLPVJson.write(stateFile(), state, true);
   }

   private static FLPVFactoryCatalog.Entry find(String var0) {
      if (var0 != null && !var0.isBlank()) {
         FLPVFactoryCatalog.Entry var1 = FLPVFactoryCatalog.get(var0);
         if (var1 != null) {
            return var1.enabled ? var1 : null;
         } else {
            for (FLPVFactoryCatalog.Entry var3 : FLPVFactoryCatalog.all()) {
               if (var3.enabled
                  && !"VEHICLE".equals(var3.category)
                  && ("ATTACHMENT".equals(var3.category) ? var0.equals(FLPVAttachmentTree.idOf(var3.nbt)) : var0.equals(var3.itemId))) {
                  return var3;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private static FLPVNeutralTrader.DayGood dayGood() {
      String var0 = state().id;

      for (FLPVNeutralTrader.DayGood var2 : config().dayGoods) {
         if (var2 != null && var0.equals(var2.id)) {
            return var2;
         }
      }

      return null;
   }

   private static FLPVFactoryCatalog.Entry dayEntry() {
      FLPVNeutralTrader.DayGood var0 = dayGood();
      return var0 == null ? null : find(var0.id);
   }

   private static String today() {
      return ZonedDateTime.now(MSK).minusHours(Math.max(0, Math.min(23, config().dayHour))).toLocalDate().toString();
   }

   private static synchronized boolean roll(boolean var0) {
      FLPVNeutralTrader.State var1 = state();
      String var2 = today();
      if (!var0 && var2.equals(var1.day)) {
         return false;
      } else {
         int var3 = SvoPhases.wipeDay(System.currentTimeMillis());
         ArrayList<FLPVNeutralTrader.DayGood> var4 = new ArrayList<>();

         for (FLPVNeutralTrader.DayGood var6 : config().dayGoods) {
            if (var6 != null && (var3 <= 0 || var3 >= var6.day)) {
               FLPVFactoryCatalog.Entry var7 = find(var6.id);
               if (var7 != null && !FLPVFactoryCatalog.buildStack(var7, 1).isEmpty() && SvoPhases.blocked(FLPVResearch.nodeOf(var7)) == null) {
                  var4.add(var6);
               }
            }
         }

         if (var4.size() > 1) {
            var4.removeIf(var1x -> var1x.id.equals(var1.id));
         }

         FLPVNeutralTrader.DayGood var8 = var4.isEmpty() ? null : (FLPVNeutralTrader.DayGood)var4.get(ThreadLocalRandom.current().nextInt(var4.size()));
         var1.day = var2;
         var1.id = var8 == null ? "" : var8.id;
         var1.left = var8 == null ? 0 : Math.max(1, var8.stock);
         var1.buyers.clear();
         saveState();
         return true;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 1200 == 0) {
         if (state().used && roll(false) && config().dayAnnounce) {
            FLPVFactoryCatalog.Entry var1 = dayEntry();
            if (var1 != null) {
               var0.getServer()
                  .getPlayerList()
                  .broadcastSystemMessage(
                     Component.literal(
                        "§6[Торговец] §fВ нейтральную зону привезли: §e"
                           + var1.name
                           + "§f, "
                           + state().left
                           + " шт. на всех. Кто первый доедет, тот и заберёт."
                     ),
                     false
                  );
            }
         }
      }
   }

   private static String goodKey(int var0, FLPVNeutralTrader.Good var1) {
      return "g:" + var0 + ":" + Integer.toHexString((var1.item + "|" + var1.nbt + "|" + var1.count).hashCode());
   }

   private static List<FLPVNeutralTrader.Row> foreign(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      FLPVNeutralTrader.Config var2 = config();
      boolean var3 = FLPVPmcFaction.isMember(var0.getUUID());
      FLPVTeam var4 = FLPVTeams.teamOf(var0);
      if (!var3 && !var4.isPlayable()) {
         return var1;
      } else {
         for (FLPVArsenal.Gun var6 : FLPVArsenal.GUNS) {
            if (var6.tier() <= var2.foreignTier
               && (var3 || !var6.side().equals(var4.configName()) && FLPVArsenal.byGunId(var6.gunId(), var4.configName()) == null)) {
               FLPVFactoryCatalog.Entry var7 = FLPVFactoryCatalog.get(var6.entryId());
               if (var7 != null && var7.enabled && FLPVUnitPerks.factoryRefusal(var0, var7.itemId, var7.nbt) == null) {
                  ItemStack var8 = FLPVFactoryCatalog.buildStack(var7, 1);
                  if (!var8.isEmpty()) {
                     int var9 = (int)Math.max(1L, Math.round(FLPVFactoryManager.shopDollars(var7, 1.0, false) * Math.max(0.0, var2.foreignFactor)));
                     int var10 = var2.foreignTrophies.length == 0
                        ? 0
                        : Math.max(0, var2.foreignTrophies[Math.max(0, Math.min(var2.foreignTrophies.length - 1, var6.tier()))]);
                     var1.add(new FLPVNeutralTrader.Row(1, "f:" + var7.id, var8, 1, var7.name, var9, var10, -1));
                  }
               }
            }
         }

         return var1;
      }
   }

   private static FLPVNeutralTrader.Row dayRow(ServerPlayer var0) {
      roll(false);
      FLPVNeutralTrader.DayGood var1 = dayGood();
      FLPVFactoryCatalog.Entry var2 = dayEntry();
      if (var1 != null && var2 != null) {
         ItemStack var3 = FLPVFactoryCatalog.buildStack(var2, 1);
         if (var3.isEmpty()) {
            return null;
         } else {
            FLPVFactoryCatalog.Entry var4 = var1.withCount > 0 ? find(var1.with) : null;
            return new FLPVNeutralTrader.Row(
               2,
               "d:" + var1.id,
               var3,
               1,
               var2.name + (var4 == null ? "" : " + " + var4.name + " ×" + var1.withCount),
               FLPVFactoryManager.shopDollars(var2, 1.0, false),
               Math.max(0, var1.trophies),
               Math.max(0, state().left)
            );
         }
      } else {
         return null;
      }
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (!state().used) {
         state().used = true;
         saveState();
      }

      send(var0, true, true, "");
   }

   private static void send(ServerPlayer var0, boolean var1, boolean var2, String var3) {
      ArrayList<FLPVNeutralTrader.Row> var4 = new ArrayList<>();
      synchronized (FLPVNeutralTrader.class) {
         List var6 = config().goods;

         for (int var7 = 0; var7 < Math.min(180, var6.size()); var7++) {
            FLPVNeutralTrader.Good var8 = (FLPVNeutralTrader.Good)var6.get(var7);
            ItemStack var9 = stack(var8);
            var4.add(
               new FLPVNeutralTrader.Row(
                  tabOf(var8),
                  goodKey(var7, var8),
                  var9,
                  var9.isEmpty() ? var8.count : var9.getCount(),
                  var8.name == null ? "" : var8.name,
                  Math.max(0, var8.dollars),
                  Math.max(0, var8.trophies),
                  -1
               )
            );
         }
      }

      var4.addAll(foreign(var0));
      FLPVNeutralTrader.Row var12 = dayRow(var0);
      if (var12 != null) {
         var4.add(var12);
      }

      for (FLPVTrophyGear.Offer var15 : FLPVTrophyGear.traderOffers(var0, config().buyShare)) {
         var4.add(
            new FLPVNeutralTrader.Row(3, var15.key(), FLPVFactoryCatalog.buildStack(var15.entry(), 1), var15.count(), var15.entry().name, var15.price(), 0, -1)
         );
      }

      FLPVUserDataManager.UserData var14 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      FLPVOrgs.Org var16 = FLPVOrgs.of(var0.getUUID());
      String var17 = var16 != null ? var16.name : (FLPVTeams.teamOf(var0).isPlayable() ? FLPVTeams.teamOf(var0).label() : "");
      FLPVApps.send(var0, "trader", 2, var7x -> {
         var7x.writeBoolean(var1);
         var7x.writeBoolean(var2);
         var7x.writeUtf(cut(var3, 200), 200);
         var7x.writeInt(var14 == null ? 0 : var14.dollars);
         var7x.writeInt(FLPVMaterials.get(var0));
         var7x.writeUtf(cut(var17 == null ? "" : var17, 40), 40);
         var7x.writeByte(config().dayHour);
         var7x.writeVarInt(var4.size());

         for (FLPVNeutralTrader.Row var9x : var4) {
            ItemStack var10 = var9x.stack().copy();
            if (!var10.isEmpty()) {
               var10.setCount(1);
            }

            var7x.writeByte(var9x.tab());
            var7x.writeUtf(cut(var9x.key(), 120), 120);
            var7x.writeItem(var10);
            var7x.writeVarInt(Math.max(1, var9x.count()));
            var7x.writeUtf(clip(var9x.name()), 80);
            var7x.writeVarInt(var9x.dollars());
            var7x.writeVarInt(var9x.trophies());
            var7x.writeVarInt(var9x.left() + 1);
         }
      });
   }

   private static String cut(String var0, int var1) {
      return var0.length() > var1 ? var0.substring(0, var1) : var0;
   }

   private static String clip(String var0) {
      return cut(var0, 80);
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1 || var1 == 2) {
         String var3 = var1 == 1 ? var2.readUtf(120) : "";
         int var4 = var2.readVarInt();
         int var5 = var1 == 1 ? var2.readVarInt() : 0;
         int var6 = var1 == 1 && var2.isReadable() ? Math.max(1, Math.min(10, var2.readVarInt())) : 1;
         if (FLPVPacketLimiter.allow(var0, "trader", 5.0, 8.0)) {
            String[] var7 = new String[]{"Куплено"};
            String var8 = !near(var0)
               ? "Подойдите к торговцу."
               : (var1 == 2 ? fund(var0, var4, var7) : (var3.startsWith("s:") ? sell(var0, var3, var4, var7) : buy(var0, var3, var4, var5, var6, var7)));
            send(var0, false, var8 == null, var8 == null ? var7[0] : var8);
         }
      }
   }

   private static boolean near(ServerPlayer var0) {
      return var0.isAlive()
         && !FLPVKnockState.isKnocked(var0.getUUID())
         && !FLPVKpz.handsTied(var0)
         && !var0.level().getEntitiesOfClass(FLPVDummyEntity.class, var0.getBoundingBox().inflate(8.0), var0x -> var0x.isAlive() && var0x.npcRole() == 16).isEmpty();
   }

   private static String fund(ServerPlayer var0, int var1, String[] var2) {
      if (var1 < 1) {
         return "У вас нет трофеев.";
      } else {
         FLPVOrgs.Org var3 = FLPVOrgs.of(var0.getUUID());
         if (var3 != null && (long)var3.materials + var1 > 350000L) {
            return "Фонд заполнен.";
         } else {
            String var4 = var3 != null ? FLPVOrgs.deposit(var0, 0L, var1) : FLPVBank.depositMaterials(var0, 0, var1);
            var2[0] = "В фонд сдано трофеев: " + var1;
            return var4;
         }
      }
   }

   private static String sell(ServerPlayer var0, String var1, int var2, String[] var3) {
      List<FLPVTrophyGear.Offer> var4 = FLPVTrophyGear.traderOffers(var0, config().buyShare);
      if (!var1.equals("s:all")) {
         var4.removeIf(var1x -> !var1x.key().equals(var1));
      }

      long var5 = 0L;

      for (FLPVTrophyGear.Offer var8 : var4) {
         var5 += var8.price();
      }

      if (var4.isEmpty()) {
         return "Сдавать нечего.";
      } else if (var5 != var2) {
         return "Вещи или цены изменились, посмотрите ещё раз.";
      } else {
         int var9 = FLPVTrophyGear.sellToTrader(var0, var4);
         var3[0] = "Сдано: +" + var9 + " $";
         return var9 > 0 ? null : "Не получилось сдать.";
      }
   }

   private static String buy(ServerPlayer var0, String var1, int var2, int var3) {
      return buy(var0, var1, var2, var3, 1, new String[1]);
   }

   private static String buy(ServerPlayer var0, String var1, int var2, int var3, int var4, String[] var5) {
      ArrayList<ItemStack> var6 = new ArrayList<>();
      FLPVNeutralTrader.Row var7 = null;
      if (var1.startsWith("g:")) {
         synchronized (FLPVNeutralTrader.class) {
            List var9 = config().goods;

            for (int var10 = 0; var10 < var9.size() && var7 == null; var10++) {
               FLPVNeutralTrader.Good var11 = (FLPVNeutralTrader.Good)var9.get(var10);
               if (goodKey(var10, var11).equals(var1)) {
                  var7 = new FLPVNeutralTrader.Row(0, var1, stack(var11), var11.count, var11.name, Math.max(0, var11.dollars), Math.max(0, var11.trophies), -1);
               }
            }
         }
      } else if (var1.startsWith("f:")) {
         for (FLPVNeutralTrader.Row var24 : foreign(var0)) {
            if (var24.key().equals(var1)) {
               var7 = var24;
            }
         }
      } else if (var1.startsWith("d:")) {
         FLPVNeutralTrader.Row var21 = dayRow(var0);
         if (var21 != null && var21.key().equals(var1)) {
            var7 = var21;
            if (var21.left() <= 0) {
               return "Разобрали. Новый товар в " + config().dayHour + ":00 МСК.";
            }

            if (state().buyers.contains(var0.getUUID().toString())) {
               return "Одна штука в руки: сегодня вы уже брали.";
            }

            FLPVNeutralTrader.DayGood var25 = dayGood();
            FLPVFactoryCatalog.Entry var28 = var25 != null && var25.withCount > 0 ? find(var25.with) : null;

            for (int var31 = 0; var28 != null && var31 < Math.min(8, var25.withCount); var31++) {
               var6.add(FLPVFactoryCatalog.buildStack(var28, 1));
            }
         }
      }

      if (var7 == null) {
         return "Товара уже нет.";
      } else if (var7.dollars() != var2 || var7.trophies() != var3) {
         return "Цены изменились, посмотрите ещё раз.";
      } else if (var7.stack().isEmpty()) {
         return "Товар недоступен.";
      } else {
         if (var7.tab() == 2) {
            var4 = 1;
         }

         for (int var22 = 0; var22 < var4; var22++) {
            var6.add(0, var7.stack().copy());
         }

         var2 *= var4;
         var3 *= var4;
         int var23 = 0;

         for (ItemStack var29 : var0.getInventory().items) {
            if (var29.isEmpty()) {
               var23++;
            }
         }

         int var27 = Math.max(1, var7.stack().getMaxStackSize());
         int var30 = var6.size() - var4 + (var7.stack().getCount() * var4 + var27 - 1) / var27;
         if (var23 < var30) {
            return "Нужно свободных мест в инвентаре: " + var30 + ".";
         } else {
            String var32 = FLPVCarryLimits.problem(var0, var6, List.of());
            if (var32 != null) {
               return var32;
            } else {
               String var12 = var0.getGameProfile().getName();
               FLPVUserDataManager.UserData var13 = FLPVUserDataManager.getUserData(var0.getUUID(), var12);
               if (var13 != null && var13.dollars >= var2) {
                  if (var3 > 0 && !FLPVMaterials.take(var0, var3)) {
                     return "Не хватает трофеев: нужно " + var3 + ".";
                  } else {
                     if (var7.tab() == 2) {
                        state().left--;
                        state().buyers.add(var0.getUUID().toString());
                        saveState();
                     }

                     FLPVBank.note(var12, "Торговец: " + var7.name());
                     var13.dollars -= var2;
                     FLPVUserDataManager.saveUserData(var0.getUUID(), var13);
                     FLPVUserDataManager.triggerSync(var0);

                     for (ItemStack var15 : var6) {
                        while (!var15.isEmpty()) {
                           ItemStack var16 = var15.split(Math.min(var15.getCount(), var15.getMaxStackSize()));
                           var0.getInventory().add(var16);
                           if (!var16.isEmpty()) {
                              var0.drop(var16, false);
                           }
                        }
                     }

                     var0.inventoryMenu.broadcastChanges();
                     FLPVActionLog.log(
                        var12,
                        "Торговец",
                        "покупка",
                        var7.name() + " x" + var7.count() * var4 + " за " + var2 + " $" + (var3 > 0 ? " и " + var3 + " троф." : "")
                     );
                     var5[0] = "Куплено: " + var7.name() + (var7.count() * var4 > 1 ? " ×" + var7.count() * var4 : "");
                     return null;
                  }
               } else {
                  return "Не хватает денег: нужно " + var2 + " $.";
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onRegisterCommands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2));
      LiteralArgumentBuilder var2 = (LiteralArgumentBuilder)Commands.literal("trader").requires(var0x -> var0x.hasPermission(2));
      var2.then(
         ((LiteralArgumentBuilder)Commands.literal("npc").executes(var0x -> FLPVDummyManager.spawnTrader((CommandSourceStack)var0x.getSource(), null)))
            .then(
               Commands.argument("name", StringArgumentType.greedyString())
                  .executes(var0x -> FLPVDummyManager.spawnTrader((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
            )
      );
      var2.then(
         Commands.literal("add")
            .then(
               ((RequiredArgumentBuilder)Commands.argument("dollars", IntegerArgumentType.integer(0, 10000000))
                     .executes(var0x -> add((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "dollars"), 0)))
                  .then(
                     Commands.argument("trophies", IntegerArgumentType.integer(0, 10000))
                        .executes(
                           var0x -> add(
                              (CommandSourceStack)var0x.getSource(),
                              IntegerArgumentType.getInteger(var0x, "dollars"),
                              IntegerArgumentType.getInteger(var0x, "trophies")
                           )
                        )
                  )
            )
      );
      var2.then(
         Commands.literal("remove")
            .then(
               Commands.argument("id", IntegerArgumentType.integer(1))
                  .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "id")))
            )
      );
      var2.then(
         Commands.literal("price")
            .then(
               Commands.argument("id", IntegerArgumentType.integer(1))
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("dollars", IntegerArgumentType.integer(0, 10000000))
                           .executes(
                              var0x -> price(
                                 (CommandSourceStack)var0x.getSource(),
                                 IntegerArgumentType.getInteger(var0x, "id"),
                                 IntegerArgumentType.getInteger(var0x, "dollars"),
                                 -1
                              )
                           ))
                        .then(
                           Commands.argument("trophies", IntegerArgumentType.integer(0, 10000))
                              .executes(
                                 var0x -> price(
                                    (CommandSourceStack)var0x.getSource(),
                                    IntegerArgumentType.getInteger(var0x, "id"),
                                    IntegerArgumentType.getInteger(var0x, "dollars"),
                                    IntegerArgumentType.getInteger(var0x, "trophies")
                                 )
                              )
                        )
                  )
            )
      );
      var2.then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource())));
      var2.then(
         Commands.literal("day")
            .executes(
               var0x -> {
                  roll(true);
                  FLPVFactoryCatalog.Entry var1x = dayEntry();
                  ((CommandSourceStack)var0x.getSource())
                     .sendSuccess(
                        () -> Component.literal(
                           var1x == null
                              ? "§e[Торговец] Сегодня редкого товара нет (календарь вайпа или пустой dayGoods)."
                              : "§a[Торговец] Товар дня: §f" + var1x.name
                        ),
                        true
                     );
                  return var1x == null ? 0 : 1;
               }
            )
      );
      var2.then(Commands.literal("reload").executes(var0x -> {
         synchronized (FLPVNeutralTrader.class) {
            cfg = null;
         }

         return list((CommandSourceStack)var0x.getSource());
      }));
      var1.then(var2);
      var0.getDispatcher().register(var1);
   }

   private static int add(CommandSourceStack var0, int var1, int var2) {
      ServerPlayer var3 = var0.getPlayer();
      ItemStack var4 = var3 == null ? ItemStack.EMPTY : var3.getMainHandItem();
      if (var4.isEmpty()) {
         var0.sendFailure(Component.literal("§c[Торговец] Возьмите товар в руку: стопка в руке = одна покупка."));
         return 0;
      } else {
         FLPVNeutralTrader.Good var5 = new FLPVNeutralTrader.Good();
         var5.item = BuiltInRegistries.ITEM.getKey(var4.getItem()).toString();
         var5.nbt = var4.hasTag() ? var4.getTag().toString() : "";
         var5.name = clip(var4.getHoverName().getString());
         var5.count = var4.getCount();
         var5.dollars = var1;
         var5.trophies = var2;
         int var6;
         synchronized (FLPVNeutralTrader.class) {
            config().goods.add(var5);
            var6 = config().goods.size();
            save();
         }

         var0.sendSuccess(() -> Component.literal("§a[Торговец] Товар №" + var6 + ": " + line(var5)), true);
         return 1;
      }
   }

   private static int noGood(CommandSourceStack var0, int var1) {
      var0.sendFailure(Component.literal("§c[Торговец] Нет товара №" + var1 + " (/fp trader list)."));
      return 0;
   }

   private static int remove(CommandSourceStack var0, int var1) {
      FLPVNeutralTrader.Good var2;
      synchronized (FLPVNeutralTrader.class) {
         if (var1 > config().goods.size()) {
            return noGood(var0, var1);
         }

         var2 = config().goods.remove(var1 - 1);
         save();
      }

      var0.sendSuccess(() -> Component.literal("§a[Торговец] Убран: " + line(var2) + ". §7Номера после него сдвинулись."), true);
      return 1;
   }

   private static int price(CommandSourceStack var0, int var1, int var2, int var3) {
      FLPVNeutralTrader.Good var4;
      synchronized (FLPVNeutralTrader.class) {
         if (var1 > config().goods.size()) {
            return noGood(var0, var1);
         }

         var4 = config().goods.get(var1 - 1);
         var4.dollars = var2;
         if (var3 >= 0) {
            var4.trophies = var3;
         }

         save();
      }

      var0.sendSuccess(() -> Component.literal("§a[Торговец] Товар №" + var1 + ": " + line(var4)), true);
      return 1;
   }

   private static String line(FLPVNeutralTrader.Good var0) {
      return "§f" + var0.name + " ×" + var0.count + " §7— §e" + var0.dollars + " $" + (var0.trophies > 0 ? " и " + var0.trophies + " троф." : "");
   }

   private static int list(CommandSourceStack var0) {
      StringBuilder var1 = new StringBuilder("§6[Торговец] Товары:");
      int var2;
      synchronized (FLPVNeutralTrader.class) {
         var2 = config().goods.size();

         for (int var4 = 0; var4 < var2; var4++) {
            var1.append("\n §e№").append(var4 + 1).append(' ').append(line(config().goods.get(var4)));
         }
      }

      var0.sendSuccess(() -> Component.literal(var1.toString()), false);
      return var2;
   }

   public static final class Config {
      public int version = 8;
      public double factor = 1.5;
      public List<FLPVNeutralTrader.Good> goods;
      public int decor;
      public int foreignTier = 2;
      public double foreignFactor = 2.0;
      public int[] foreignTrophies = new int[]{10, 10, 20};
      public double buyShare = 0.4;
      public int dayHour = 18;
      public boolean dayAnnounce = true;
      public List<FLPVNeutralTrader.DayGood> dayGoods = FLPVNeutralTrader.startDayGoods();
   }

   public static final class DayGood {
      public String id = "";
      public int trophies = 100;
      public int stock = 3;
      public int day = 1;
      public String with = "";
      public int withCount;

      DayGood() {
      }

      DayGood(String var1, int var2, int var3, int var4) {
         this.id = var1;
         this.trophies = var2;
         this.stock = var3;
         this.day = var4;
      }
   }

   public static final class Good {
      public String item = "";
      public String nbt = "";
      public String name = "";
      public int count = 1;
      public int dollars;
      public int trophies;
   }

   private record Row(int tab, String key, ItemStack stack, int count, String name, int dollars, int trophies, int left) {
   }

   public static final class State {
      public String day = "";
      public String id = "";
      public int left;
      public List<String> buyers = new ArrayList<>();
      public boolean used;
   }
}
