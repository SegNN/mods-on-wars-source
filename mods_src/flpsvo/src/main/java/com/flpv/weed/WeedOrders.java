package com.flpv.weed;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.economy.FLPVHourCaps;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.haul.FLPVCrateZone;
import com.flpv.item.FLPVItems;
import com.flpv.leaderboard.FLPVDailyTop;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class WeedOrders {
   public static final int C_BOARD = 30;
   public static final int C_TAKE = 31;
   public static final int C_GIVE_UP = 32;
   public static final int S_BOARD = 16;
   public static final int S_ROUTE = 17;
   public static final int S_BOT = 20;
   public static final int BOT_TEXT = 0;
   public static final int BOT_TAKEN = 1;
   public static final int BOT_CLOSED = 2;
   public static final Map<UUID, long[]> PAID = new ConcurrentHashMap<>();
   private static final double MIN_SPOT_GAP = 24.0;
   private static final String[] NICKS = new String[]{"Тень", "Кот_Учёный", "Барон", "Лис", "Призрак_88", "Север", "Док", "Шмель", "Ворон", "Гоша_Курьер"};
   private static WeedOrders.FileState state;
   private static int ticks;

   private WeedOrders() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("weed_orders.json");
   }

   private static synchronized WeedOrders.FileState st() {
      if (state == null) {
         WeedOrders.FileState var0 = FLPVJson.read(file(), WeedOrders.FileState.class);
         if (var0 == null) {
            var0 = new WeedOrders.FileState();
         }

         if (var0.spots == null) {
            var0.spots = new LinkedHashMap<>();
         }

         if (var0.orders == null) {
            var0.orders = new ArrayList<>();
         }

         if (var0.owed == null) {
            var0.owed = new LinkedHashMap<>();
         }

         var0.owed.values().removeIf(var0x -> var0x == null);
         var0.owed.values().forEach(var0x -> {
            if (var0x.why == null) {
               var0x.why = "Заказ закрыт";
            }
         });

         for (int var1 = 0; var1 < var0.orders.size(); var1++) {
            WeedOrders.Order var2 = var0.orders.get(var1);
            if (var2 == null) {
               var0.orders.set(var1, fresh(var0));
            } else {
               if (var2.route == null) {
                  var2.route = new ArrayList<>();
               }

               if (var2.done == null) {
                  var2.done = new ArrayList<>();
               }

               if (var2.taker == null) {
                  var2.taker = "";
               }

               if (var2.nick == null) {
                  var2.nick = "";
               }

               if (var2.taker.isEmpty() || uuidOf(var2.taker) != null && !var2.route.isEmpty() && var2.route.size() == var2.done.size() && var2.count >= 1) {
                  WeedConfig.Data var3 = WeedConfig.get();
                  if (var2.taker.isEmpty()
                     && (
                        var2.price < FLPVJobIncome.money(var3.priceMin)
                           || var2.price > FLPVJobIncome.money(var3.priceMax)
                           || var2.count < var3.minCount
                           || var2.count > var3.maxCount
                     )) {
                     var0.orders.set(var1, fresh(var0));
                  }
               } else {
                  FLPV.LOGGER.warn("Weed order {} is broken in weed_orders.json: drawn again", var2.id);
                  var0.orders.set(var1, fresh(var0));
               }
            }
         }

         while (var0.orders.size() < WeedConfig.get().customers) {
            var0.orders.add(fresh(var0));
         }

         state = var0;
         FLPVJson.write(file(), var0, true);
      }

      return state;
   }

   private static synchronized void save() {
      if (state != null) {
         FLPVJson.write(file(), state, true);
      }
   }

   private static long now() {
      return System.currentTimeMillis();
   }

   private static WeedOrders.Order fresh(WeedOrders.FileState var0) {
      ThreadLocalRandom var1 = ThreadLocalRandom.current();
      WeedOrders.Order var2 = new WeedOrders.Order();
      var2.id = var0.nextId++;
      var2.nick = NICKS[var1.nextInt(NICKS.length)];
      WeedConfig.Data var3 = WeedConfig.get();
      var2.count = var1.nextInt(var3.minCount, var3.maxCount + 1);
      var2.price = FLPVJobIncome.money(var3.priceMin + var1.nextInt((var3.priceMax - var3.priceMin) / var3.priceStep + 1) * var3.priceStep);
      return var2;
   }

   static long room(UUID var0) {
      int var1 = WeedConfig.get().hourCap;
      if (var1 <= 0) {
         return 2305843009213693951L;
      } else {
         long[] var2 = PAID.get(var0);
         return var2 != null && now() - var2[0] <= 3600000L ? Math.max(0L, var1 - var2[1]) : var1;
      }
   }

   static long windowEnd(UUID var0) {
      long[] var1 = PAID.get(var0);
      return var1 == null ? now() : var1[0] + 3600000L;
   }

   static void addPaid(UUID var0, long var1) {
      if (var1 > 0L) {
         long var3 = now();
         PAID.compute(var0, (var4, var5) -> var5 != null && var3 - var5[0] <= 3600000L ? new long[]{var5[0], var5[1] + var1} : new long[]{var3, var1});
      }
   }

   public static void resetPaid(UUID var0) {
      PAID.remove(var0);
   }

   public static long paidInHour(UUID var0) {
      long[] var1 = PAID.get(var0);
      return var1 != null && now() - var1[0] <= 3600000L ? var1[1] : 0L;
   }

   static synchronized List<WeedOrders.Order> orders() {
      return st().orders;
   }

   static WeedOrders.Order orderOf(String var0) {
      for (WeedOrders.Order var2 : st().orders) {
         if (var0.equals(var2.taker)) {
            return var2;
         }
      }

      return null;
   }

   private static boolean onBoard(WeedOrders.Order var0, long var1) {
      return var0.taker.isEmpty() && var1 >= var0.back;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 33) {
         WeedStashDrop.photo(var0);
      } else if (FLPVPacketLimiter.allow(var0, "weeddark", 3.0, 6.0)) {
         if (var1 == 31) {
            take(var0, var2.readVarInt());
         } else if (var1 == 32) {
            giveUp(var0);
         }

         sendBoard(var0);
      }
   }

   private static int stashes(ServerPlayer var0) {
      int var1 = 0;

      for (ItemStack var3 : var0.getInventory().items) {
         if (var3.is((Item)FLPVItems.WEED_STASH.get())) {
            var1 += var3.getCount();
         }
      }

      return var1;
   }

   static synchronized void take(ServerPlayer var0, int var1) {
      String var2 = var0.getUUID().toString();
      if (orderOf(var2) != null) {
         bot(var0, 0, "У тебя уже есть заказ. Сначала разложи его или брось.");
      } else {
         WeedConfig.Data var3 = WeedConfig.get();
         if (FLPVLevels.getRankLevel(var0.getUUID()) < var3.minRankLevel && !var0.hasPermissions(2) && !FLPVOrgs.noRank(var0.getUUID())) {
            bot(var0, 0, "Сюда берут не новичков: сначала станьте Рядовым (путь новобранца).");
         } else {
            WeedOrders.Order var4 = null;

            for (WeedOrders.Order var6 : st().orders) {
               if (var6.id == var1 && onBoard(var6, now())) {
                  var4 = var6;
               }
            }

            if (var4 == null) {
               bot(var0, 0, "Опоздал, этот заказ уже забрали.");
            } else if (var3.hourCap > 0 && (long)var4.count * var4.price > room(var0.getUUID())) {
               long var8 = (windowEnd(var0.getUUID()) - now() + 59999L) / 60000L;
               bot(
                  var0,
                  0,
                  "Лимит даркнета за час: осталось "
                     + room(var0.getUUID())
                     + " $, а этот заказ стоит "
                     + var4.count * var4.price
                     + " $. Возьми заказ поменьше или подожди "
                     + Math.max(1L, var8)
                     + " мин."
               );
            } else if (stashes(var0) < var4.count) {
               bot(var0, 0, "Мало товара: нужно " + var4.count + " закладок, у тебя " + stashes(var0) + ". Закладки крутят на столе.");
            } else {
               List var7 = route(var0, var4.count);
               if (var7 == null) {
                  bot(var0, 0, "Сейчас нет " + var4.count + " свободных точек под этот заказ. Загляни позже.");
               } else {
                  var4.taker = var2;
                  var4.route = var7;
                  var4.done = new ArrayList<>(Collections.nCopies(var7.size(), false));
                  var4.deadline = now() + var4.count * WeedConfig.msPerStash();
                  var4.expired = false;
                  save();
                  sendRoute(var0);
                  bot(
                     var0,
                     1,
                     "Принято. "
                        + var4.count
                        + " шт., на всё "
                        + (var4.count * WeedConfig.get().secondsPerStash + 59) / 60
                        + " мин. Точки — зелёные метки на карте КПК: кидай закладку в круг и фоткай камерой КПК."
                  );
                  FLPVActionLog.log(var0.getGameProfile().getName(), "Даркнет", "взял заказ", var4.nick + ": " + var4.count + " x " + var4.price + " $");
               }
            }
         }
      }
   }

   private static List<String> route(ServerPlayer var0, int var1) {
      for (double var2 = 24.0; var2 >= 1.0; var2 /= 2.0) {
         List var4 = route(var0, var1, var2);
         if (var4 != null) {
            return var4;
         }
      }

      return route(var0, var1, 0.0);
   }

   private static List<String> route(ServerPlayer var0, int var1, double var2) {
      HashSet var4 = new HashSet();

      for (WeedOrders.Order var6 : st().orders) {
         if (!var6.taker.isEmpty()) {
            var4.addAll(var6.route);
         }
      }

      String var15 = var0.level().dimension().location().toString();
      ArrayList<String> var16 = new ArrayList<>();
      st().spots.forEach((var3, var4x) -> {
         if (!var4.contains(var3) && var15.equals(var4x.dim)) {
            var16.add(var3);
         }
      });
      Collections.shuffle(var16);
      ArrayList<String> var7 = new ArrayList<>();

      for (String var9 : var16) {
         WeedOrders.Spot var10 = st().spots.get(var9);
         boolean var11 = true;

         for (String var13 : var7) {
            WeedOrders.Spot var14 = st().spots.get(var13);
            if (Math.hypot(var10.x - var14.x, var10.z - var14.z) < var2) {
               var11 = false;
            }
         }

         if (var11) {
            var7.add(var9);
         }

         if (var7.size() == var1) {
            return var7;
         }
      }

      return null;
   }

   static synchronized void giveUp(ServerPlayer var0) {
      WeedOrders.Order var1 = orderOf(var0.getUUID().toString());
      if (var1 != null) {
         close(var0.getUUID(), var1, "Заказ брошен");
         finish(var0);
      }
   }

   static synchronized void pointDone(ServerPlayer var0, int var1) {
      WeedOrders.Order var2 = orderOf(var0.getUUID().toString());
      if (var2 != null && var1 >= 0 && var1 < var2.done.size() && !var2.done.get(var1)) {
         var2.done.set(var1, true);
         save();
         sendRoute(var0);
         if (!var2.done.contains(false)) {
            close(var0.getUUID(), var2, "Заказ выполнен");
            finish(var0);
         }
      }
   }

   static synchronized WeedOrders.Owed owedOf(UUID var0) {
      return st().owed.get(var0.toString());
   }

   static synchronized void forgetOwed(UUID var0) {
      if (st().owed.remove(var0.toString()) != null) {
         save();
      }
   }

   static synchronized int currentId(ServerPlayer var0) {
      WeedOrders.Order var1 = orderOf(var0.getUUID().toString());
      return var1 == null ? 0 : var1.id;
   }

   static synchronized String spotId(ServerPlayer var0, int var1) {
      WeedOrders.Order var2 = orderOf(var0.getUUID().toString());
      return var2 != null && var1 >= 0 && var1 < var2.route.size() ? var2.route.get(var1) : "";
   }

   static synchronized int indexOfSpot(ServerPlayer var0, int var1, String var2) {
      WeedOrders.Order var3 = orderOf(var0.getUUID().toString());
      return var3 != null && var3.id == var1 && var2 != null ? var3.route.indexOf(var2) : -1;
   }

   private static void close(UUID var0, WeedOrders.Order var1, String var2) {
      int var3 = (int)var1.done.stream().filter(var0x -> var0x).count();
      long var4 = (long)var3 * var1.price;
      WeedOrders.Owed var6 = st().owed.computeIfAbsent(var0.toString(), var0x -> new WeedOrders.Owed());
      var6.paid = var6.paid + Math.min(var4, Math.max(0L, room(var0) - var6.paid));
      var6.earned += var4;
      var6.fine = var6.fine + (long)Math.max(0, var1.count - var3) * WeedConfig.get().fine;
      var6.laid += var3;
      var6.count = var6.count + var1.count;
      var6.why = var2;
      WeedOrders.Order var7 = fresh(st());
      var7.back = now() + WeedConfig.cooldownMs();
      int var8 = st().orders.indexOf(var1);
      if (var8 >= 0) {
         st().orders.set(var8, var7);
      } else {
         st().orders.add(var7);
      }

      WeedStashDrop.forget(var0);
      save();
   }

   private static void finish(ServerPlayer var0) {
      apply(var0);
      sendRoute(var0);
   }

   static synchronized void apply(ServerPlayer var0) {
      WeedOrders.Owed var1 = st().owed.get(var0.getUUID().toString());
      if (var1 != null) {
         FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var2 != null) {
            long var3 = Math.min(var1.fine, Math.max(0L, var2.dollars + var1.paid));
            long var5 = var1.paid - var3;
            if (var5 == 0L || FLPVRecruitPath.credit(var0, var5, "Даркнет: " + var1.why.toLowerCase(Locale.ROOT))) {
               st().owed.remove(var0.getUUID().toString());
               addPaid(var0.getUUID(), var1.paid);
               if (var1.paid > 0L) {
                  FLPVHourCaps.save();
               }

               save();
               if (var1.laid > 0) {
                  FLPVJobUnits.done(var0, FLPVJobUnits.Job.WEED, var1.laid);
               }

               if (var5 > 0L) {
                  FLPVDailyTop.earned(var0, var5);
               }

               int var7 = Math.max(0, var1.count - var1.laid);
               FLPVActionLog.log(
                  FLPVLogTypes.Type.DARKNET_RESULT,
                  var0.getGameProfile().getName(),
                  "Даркнет",
                  var1.why
                     + ": разложено "
                     + var1.laid
                     + " из "
                     + var1.count
                     + ", итог "
                     + (var5 >= 0L ? "+" : "")
                     + var5
                     + " $"
                     + (var1.paid < var1.earned ? " (часть не вошла в лимит часа)" : "")
                     + ".",
                  var5,
                  "$"
               );
               bot(
                  var0,
                  2,
                  var1.why
                     + ": разложено "
                     + var1.laid
                     + " из "
                     + var1.count
                     + ", "
                     + (var5 >= 0L ? "+" : "")
                     + var5
                     + " $"
                     + (
                        var7 > 0
                           ? ". Штраф " + WeedConfig.get().fine + " $ за каждую неразложенную."
                           : (var1.paid < var1.earned ? ". Лимит даркнета за час: часть оплаты не вошла." : ". Красава.")
                     )
               );
               if (var7 == 0) {
                  WeedNotes.ok(var0, (Item)FLPVItems.WEED_STASH.get(), "ЗАКАЗ ВЫПОЛНЕН", "+" + var5 + " $", "Следующий — в «Даркнете»");
               } else {
                  WeedNotes.bad(
                     var0,
                     (Item)FLPVItems.WEED_STASH.get(),
                     "ЗАКАЗ ПРОВАЛЕН",
                     "Разложено " + var1.laid + " из " + var1.count + " · " + (var5 >= 0L ? "+" : "") + var5 + " $",
                     "Штраф " + WeedConfig.get().fine + " $ за каждую неразложенную"
                  );
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 20 == 0) {
         try {
            MinecraftServer var1 = var0.getServer();
            long var2 = now();
            synchronized (WeedOrders.class) {
               for (WeedOrders.Order var6 : new ArrayList<>(st().orders)) {
                  try {
                     if (!var6.taker.isEmpty() && var2 >= var6.deadline) {
                        UUID var7 = uuidOf(var6.taker);
                        if (var7 == null) {
                           replaceBroken(var6);
                        } else {
                           close(var7, var6, "Время вышло");
                           ServerPlayer var8 = var1.getPlayerList().getPlayer(var7);
                           if (var8 != null) {
                              finish(var8);
                           }
                        }
                     }
                  } catch (RuntimeException var10) {
                     FLPV.LOGGER.warn("Weed order {} could not be closed: {}", var6.id, var10.toString());
                     replaceBroken(var6);
                  }
               }

               for (String var14 : new ArrayList<>(st().owed.keySet())) {
                  UUID var15 = uuidOf(var14);
                  if (var15 == null) {
                     st().owed.remove(var14);
                  } else {
                     ServerPlayer var16 = var1.getPlayerList().getPlayer(var15);
                     if (var16 != null) {
                        apply(var16);
                     }
                  }
               }
            }
         } catch (Exception var12) {
            FLPV.LOGGER.warn("Weed orders tick failed", var12);
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         synchronized (WeedOrders.class) {
            WeedOrders.Order var3 = orderOf(var1.getUUID().toString());
            if (var3 != null && now() >= var3.deadline) {
               close(var1.getUUID(), var3, "Время вышло");
            }

            apply(var1);
         }

         sendRoute(var1);
      }
   }

   private static UUID uuidOf(String var0) {
      try {
         return var0 != null && !var0.isEmpty() ? UUID.fromString(var0) : null;
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   private static void replaceBroken(WeedOrders.Order var0) {
      int var1 = st().orders.indexOf(var0);
      if (var1 >= 0) {
         st().orders.set(var1, fresh(st()));
      }

      save();
   }

   private static boolean isDone(WeedOrders.Order var0, int var1) {
      return var1 >= 0 && var1 < var0.done.size() && var0.done.get(var1);
   }

   static void bot(ServerPlayer var0, int var1, String var2) {
      FLPVApps.send(var0, "weed", 20, var2x -> {
         var2x.writeByte(var1);
         var2x.writeUtf(var2, 400);
      });
   }

   static void sendBoard(ServerPlayer var0) {
      long var1 = now();
      String var3 = var0.getUUID().toString();
      ArrayList<WeedOrders.Order> var4 = new ArrayList<>();

      for (WeedOrders.Order var6 : st().orders) {
         if (onBoard(var6, var1)) {
            var4.add(var6);
         }
      }

      WeedOrders.Order var10 = orderOf(var3);
      int var11 = (int)st().orders.stream().filter(var2 -> var2.taker.isEmpty() && var1 < var2.back).count();
      long var7 = st().orders.stream().filter(var2 -> var2.taker.isEmpty() && var1 < var2.back).mapToLong(var2 -> var2.back - var1).min().orElse(0L);
      int var9 = stashes(var0);
      FLPVApps.send(var0, "weed", 16, var8 -> {
         var8.writeVarInt(var9);
         var8.writeVarInt(var4.size());

         for (WeedOrders.Order var10x : var4) {
            var8.writeVarInt(var10x.id);
            var8.writeUtf(var10x.nick, 32);
            var8.writeVarInt(var10x.count);
            var8.writeVarInt(var10x.price);
         }

         var8.writeVarInt(var11);
         var8.writeLong(var7);
         var8.writeBoolean(var10 != null);
         if (var10 != null) {
            var8.writeUtf(var10.nick, 32);
            var8.writeVarInt(var10.count);
            var8.writeVarInt(var10.price);
            var8.writeLong(Math.max(0L, var10.deadline - var1));
            var8.writeVarInt((int)var10.done.stream().filter(var0xx -> var0xx).count());
         }

         var8.writeVarInt(WeedConfig.get().fine);
         var8.writeVarInt(WeedConfig.get().secondsPerStash);
      });
   }

   static void sendRoute(ServerPlayer var0) {
      WeedOrders.Order var1 = orderOf(var0.getUUID().toString());
      ArrayList var2 = new ArrayList();
      ArrayList var3 = new ArrayList();
      if (var1 != null) {
         for (int var4 = 0; var4 < var1.route.size(); var4++) {
            WeedOrders.Spot var5 = st().spots.get(var1.route.get(var4));
            if (var5 != null) {
               var2.add(new double[]{var5.x, var5.y, var5.z});
               var3.add(isDone(var1, var4));
            }
         }
      }

      FLPVCrateZone.syncTo(var0);
      FLPVApps.send(var0, "weed", 17, var2x -> {
         var2x.writeVarInt(var2.size());

         for (int var3x = 0; var3x < var2.size(); var3x++) {
            var2x.writeDouble(((double[])var2.get(var3x))[0]);
            var2x.writeDouble(((double[])var2.get(var3x))[1]);
            var2x.writeDouble(((double[])var2.get(var3x))[2]);
            var2x.writeBoolean((Boolean)var3.get(var3x));
         }
      });
   }

   public static synchronized List<Object[]> boxesFor(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      WeedOrders.Order var2 = orderOf(var0.getUUID().toString());
      if (var2 == null) {
         return var1;
      } else {
         double var3 = 2.0;

         for (int var5 = 0; var5 < var2.route.size(); var5++) {
            WeedOrders.Spot var6 = st().spots.get(var2.route.get(var5));
            if (var6 != null && !isDone(var2, var5)) {
               var1.add(new Object[]{var6.dim, var6.x - var3, var6.z - var3, var6.x + var3, var6.z + var3, (int)Math.floor(var6.y)});
            }
         }

         return var1;
      }
   }

   static List<WeedOrders.Spot> routeOf(ServerPlayer var0) {
      WeedOrders.Order var1 = orderOf(var0.getUUID().toString());
      ArrayList var2 = new ArrayList();
      if (var1 != null) {
         for (String var4 : var1.route) {
            var2.add(st().spots.get(var4));
         }
      }

      return var2;
   }

   static boolean doneAt(ServerPlayer var0, int var1) {
      WeedOrders.Order var2 = orderOf(var0.getUUID().toString());
      return var2 == null || var1 >= var2.done.size() || isDone(var2, var1);
   }

   static synchronized List<String> boardLines(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();
      long var2 = now();

      for (WeedOrders.Order var5 : st().orders) {
         String var6;
         if (!var5.taker.isEmpty()) {
            UUID var7 = uuidOf(var5.taker);
            ServerPlayer var8 = var7 == null ? null : var0.getPlayerList().getPlayer(var7);
            var6 = "§e"
               + (var8 == null ? var5.taker.substring(0, Math.min(8, var5.taker.length())) : var8.getGameProfile().getName())
               + " §7"
               + var5.done.stream().filter(var0x -> var0x).count()
               + "/"
               + var5.count
               + ", ещё "
               + Math.max(0L, (var5.deadline - var2) / 60000L)
               + " мин";
         } else if (var2 >= var5.back) {
            var6 = "§aна доске";
         } else {
            var6 = "§8отдыхает " + (var5.back - var2) / 60000L + " мин";
         }

         var1.add("§f#" + var5.id + " §7" + var5.nick + " " + var5.count + " шт. × " + var5.price + " $ — " + var6);
      }

      return var1;
   }

   static synchronized int resetBoard(MinecraftServer var0, boolean var1) {
      int var2 = 0;
      List var3 = st().orders;

      for (int var4 = 0; var4 < var3.size(); var4++) {
         WeedOrders.Order var5 = (WeedOrders.Order)var3.get(var4);
         if (var5.taker.isEmpty() || var1) {
            String var6 = var5.taker;
            var3.set(var4, fresh(st()));
            var2++;
            if (!var6.isEmpty()) {
               UUID var7 = uuidOf(var6);
               ServerPlayer var8 = var7 == null ? null : var0.getPlayerList().getPlayer(var7);
               if (var8 != null) {
                  bot(var8, 2, "Заказ снят администратором. Ни оплаты, ни штрафа.");
                  sendRoute(var8);
               }
            }
         }
      }

      int var9 = WeedConfig.get().customers;

      while (var3.size() < var9) {
         var3.add(fresh(st()));
      }

      for (int var10 = var3.size() - 1; var10 >= var9 && var10 >= 0; var10--) {
         if (((WeedOrders.Order)var3.get(var10)).taker.isEmpty()) {
            var3.remove(var10);
         }
      }

      save();
      return var2;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("weedspot")
                           .then(
                              Commands.literal("add")
                                 .then(
                                    Commands.argument("id", StringArgumentType.greedyString())
                                       .executes(var0x -> spotAdd((CommandSourceStack)var0x.getSource(), WeedAdmin.idOf(var0x)))
                                 )
                           ))
                        .then(
                           Commands.literal("remove")
                              .then(
                                 Commands.argument("id", StringArgumentType.greedyString())
                                    .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(st().spots.keySet(), var1))
                                    .executes(var0x -> spotRemove((CommandSourceStack)var0x.getSource(), WeedAdmin.idOf(var0x)))
                              )
                        ))
                     .then(Commands.literal("list").executes(var0x -> spotList((CommandSourceStack)var0x.getSource())))
               )
         );
   }

   private static int spotAdd(CommandSourceStack var0, String var1) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         WeedOrders.Spot var7 = new WeedOrders.Spot();
         var7.dim = var2.level().dimension().location().toString();
         var7.x = Math.floor(var2.getX()) + 0.5;
         var7.y = Math.floor(var2.getY());
         var7.z = Math.floor(var2.getZ()) + 0.5;
         synchronized (WeedOrders.class) {
            st().spots.put(var1, var7);
            save();
         }

         var0.sendSuccess(
            () -> Component.literal(
               "§aМесто закладки §f" + var1 + "§a: " + (int)var7.x + " " + (int)var7.y + " " + (int)var7.z + " §7(всего " + st().spots.size() + ")"
            ),
            true
         );
         return 1;
      } else {
         return 0;
      }
   }

   private static int spotRemove(CommandSourceStack var0, String var1) {
      synchronized (WeedOrders.class) {
         if (st().spots.remove(var1) == null) {
            var0.sendFailure(Component.literal("Нет места " + var1));
            return 0;
         }

         save();
      }

      var0.sendSuccess(() -> Component.literal("§aМесто §f" + var1 + " §aудалено."), true);
      return 1;
   }

   private static int spotList(CommandSourceStack var0) {
      StringBuilder var1 = new StringBuilder("§6Места закладок (" + st().spots.size() + "):");
      st()
         .spots
         .forEach(
            (var1x, var2) -> var1.append("\n§f")
               .append(var1x)
               .append(" §7")
               .append((int)var2.x)
               .append(' ')
               .append((int)var2.y)
               .append(' ')
               .append((int)var2.z)
         );
      var0.sendSuccess(() -> Component.literal(var1.toString()), false);
      return st().spots.size();
   }

   private static final class FileState {
      Map<String, WeedOrders.Spot> spots = new LinkedHashMap<>();
      List<WeedOrders.Order> orders = new ArrayList<>();
      int nextId = 1;
      Map<String, WeedOrders.Owed> owed = new LinkedHashMap<>();
   }

   static final class Order {
      int id;
      String nick = "";
      int count;
      int price;
      String taker = "";
      long back;
      long deadline;
      List<String> route = new ArrayList<>();
      List<Boolean> done = new ArrayList<>();
      boolean expired;
   }

   static final class Owed {
      long paid;
      long earned;
      long fine;
      int laid;
      int count;
      String why = "";
   }

   public static final class Spot {
      String dim = "minecraft:overworld";
      double x;
      double y;
      double z;
   }
}
