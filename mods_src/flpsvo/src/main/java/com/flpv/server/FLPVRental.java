package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.donate.FLPVRentPass;
import com.flpv.economy.FLPVFactoryManager;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.exam.FLPVExamConfig;
import com.flpv.exam.FLPVExams;
import com.flpv.ivf.IvfFleet;
import com.flpv.network.FLPVFactoryOrdersSyncS2CPacket;
import com.flpv.server.interaction.FLPVDummyManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVRental {
   public static final int PRICE = 200;
   static final String[][] MODELS = new String[][]{
      {"uaz", "uaz469:uaz469", "75", "УАЗ-469", "125", "АРЕНДА УАЗ"}, {"buhanka", "uaz452:uaz452", "150", "Буханка УАЗ-452", "175", "АРЕНДА БУХАНКА"}
   };
   public static final String[] TOYOTA = new String[]{"toyota", "toyota:toyota", "0", "Пикап Toyota", "0", "АРЕНДА TOYOTA", "digital", "toyota:toyota_digital"};
   public static final long HOUR_MS = 3600000L;
   private static final String TAG_OWNER = "flpv_rent_owner";
   private static final String TAG_UNTIL = "flpv_rent_until";
   private static final String TAG_EMPTY = "flpv_rent_empty";
   private static final String TAG_TURN = "flpv_rent_turn";
   public static final long BACK_MS = 180000L;
   public static final long EMPTY_MS = 1200000L;
   private static final Map<UUID, FLPVRental.Empty> EMPTY = new ConcurrentHashMap<>();
   public static final long AGAIN_MS = 1500000L;
   private static FLPVRental.TakenAll taken;
   private static FLPVRental.Spots spots;
   private static final String BACK = "back";
   private static final Map<UUID, FLPVRental.Rent> RENTS = new ConcurrentHashMap<>();
   private static final ConcurrentLinkedQueue<Entity> STALE = new ConcurrentLinkedQueue<>();
   private static String lastFail = "";

   private static boolean toyota(ServerPlayer var0) {
      return FLPVRentPass.active(var0.getUUID(), System.currentTimeMillis());
   }

   private static List<String[]> cars(ServerPlayer var0) {
      ArrayList var1 = new ArrayList<>(Arrays.asList(MODELS));
      if (toyota(var0)) {
         var1.add(TOYOTA);
      }

      return var1;
   }

   private static String[] rowOf(String var0) {
      if (TOYOTA[1].equals(var0)) {
         return TOYOTA;
      } else {
         for (String[] var4 : MODELS) {
            if (var4[1].equals(var0)) {
               return var4;
            }
         }

         return null;
      }
   }

   private static Path takenFile() {
      return FLPVJson.dir().resolve("rent_state.json");
   }

   private static synchronized FLPVRental.TakenAll taken() {
      if (taken == null) {
         FLPVRental.TakenAll var0 = FLPVJson.read(takenFile(), FLPVRental.TakenAll.class);
         taken = var0 == null ? new FLPVRental.TakenAll() : var0;
         if (taken.players == null) {
            taken.players = new HashMap<>();
         }

         long var1 = System.currentTimeMillis();
         taken.players.values().removeIf(var2 -> var2 == null || var2.until <= var1 && var2.at + 1500000L <= var1);

         for (Entry var4 : taken.players.entrySet()) {
            FLPVRental.Taken var5 = (FLPVRental.Taken)var4.getValue();
            if (!var5.over && var5.until > var1) {
               try {
                  RENTS.putIfAbsent(
                     UUID.fromString((String)var4.getKey()), new FLPVRental.Rent(UUID.fromString(var5.vehicle), var5.dim, var5.until, var5.model)
                  );
               } catch (IllegalArgumentException var7) {
                  var5.over = true;
               }
            }
         }
      }

      return taken;
   }

   private static FLPVRental.Rent rentOf(UUID var0) {
      taken();
      return RENTS.get(var0);
   }

   private static synchronized void remember(UUID var0, FLPVRental.Rent var1) {
      FLPVRental.Taken var2 = new FLPVRental.Taken();
      var2.at = System.currentTimeMillis();
      var2.until = var1.until();
      var2.vehicle = var1.vehicle().toString();
      var2.dim = var1.dim();
      var2.model = var1.model();
      taken().players.put(var0.toString(), var2);
      FLPVJson.write(takenFile(), taken, false);
   }

   private static synchronized void over(UUID var0) {
      FLPVRental.Taken var1 = taken().players.get(var0.toString());
      if (var1 != null && !var1.over) {
         var1.over = true;
         FLPVJson.write(takenFile(), taken, false);
      }
   }

   public static synchronized long waitMs(UUID var0) {
      FLPVRental.Taken var1 = taken().players.get(var0.toString());
      return var1 == null ? 0L : Math.max(0L, var1.at + 1500000L - System.currentTimeMillis());
   }

   private static String again(ServerPlayer var0) {
      FLPVRental.Rent var1 = rentOf(var0.getUUID());
      long var2 = waitMs(var0.getUUID());
      if (var1 != null && var1.until() > System.currentTimeMillis()) {
         return "У тебя уже есть арендованная машина (ещё "
            + minutesLeft(var1.until())
            + " мин). Потерял её? Верни бесплатно у арендовщика или помощника."
            + (var2 > 0L ? "" : " Отмени аренду, чтобы взять другую.");
      } else {
         return var2 <= 0L ? null : "Новую машину можно взять через " + Math.max(1L, (var2 + 59999L) / 60000L) + " мин: аренда раз в 25 минут.";
      }
   }

   public static synchronized void takenForTests(UUID var0, long var1, boolean var3) {
      FLPVRental.Taken var4 = taken().players.get(var0.toString());
      if (var4 != null) {
         var4.at = System.currentTimeMillis() - var1;
      }

      if (var3) {
         FLPVJson.write(takenFile(), taken, false);
         FLPVJson.finishAndGoSync();
         taken = null;
         RENTS.clear();
         EMPTY.clear();
      }
   }

   private static Path spotsFile() {
      return FLPVJson.dir().resolve("rent_spots.json");
   }

   private static synchronized FLPVRental.Spots spots() {
      if (spots == null) {
         FLPVRental.Spots var0 = FLPVJson.read(spotsFile(), FLPVRental.Spots.class);
         spots = var0 == null ? new FLPVRental.Spots() : var0;
         if (spots.spots == null) {
            spots.spots = new LinkedHashMap<>();
         }
      }

      return spots;
   }

   private static String key(String var0) {
      return var0 == null ? "" : var0.replaceAll("§.", "").trim().toLowerCase(Locale.ROOT);
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      FLPVRental.Rent var2 = rentOf(var0.getUUID());
      boolean var3 = var2 != null && var2.until() > System.currentTimeMillis();
      ArrayList<String[]> var4 = new ArrayList<>();
      ArrayList<String> var5 = new ArrayList<>();
      boolean var6 = false;

      for (String[] var8 : FLPVParking.rows(var0)) {
         var5.add(var8[4]);
         var4.add(new String[]{var8[0], var8[1], var8[2], var8[3]});
         var6 = true;
      }

      if (var3 && !FLPVParking.rentParked(var0.getUUID())) {
         var5.add(var2.model());
         var4.add(new String[]{"back", "ВЕРНУТЬ МАШИНУ", "Потеряли или застряли? Машина встанет здесь, час идёт дальше. Взорванную не вернуть.", "БЕСПЛАТНО"});
      }

      for (String[] var11 : cars(var0)) {
         if (IvfFleet.hasModel(var11[1]) && (!var6 && !var3 || var4.size() < 4)) {
            var5.add(var11 == TOYOTA ? var11[7] : var11[1]);
            var4.add(
               new String[]{
                  var11[0],
                  var11[3].toUpperCase(Locale.ROOT),
                  var11 == TOYOTA
                     ? "Быстрее добраться на удобном ТС: до 144 км/ч, 6 мест. На 1 час, без прав. Куплена в «Маркете»."
                     : "Без прав, на 1 час. За рулём только ты, другие садятся пассажирами. Пустую 20 минут заберут, вернёте её здесь.",
                  priceText(priceFor(var0, var11)).toUpperCase(Locale.ROOT) + " / 1 Ч"
               }
            );
         }
      }

      if (var3) {
         var4.add(
            new String[]{
               "cancel", "ОТМЕНИТЬ АРЕНДУ", "Машина исчезнет сразу. Деньги за оставшееся время не возвращаются.", "ЕЩЁ " + minutesLeft(var2.until()) + " МИН"
            }
         );
      }

      String var10 = var3 && rowOf(var2.model()) != null && !FLPVParking.rentParked(var0.getUUID()) ? rowOf(var2.model())[0] : "";
      boolean var12 = var6;
      FLPVApps.send(var0, "rent", 3, var5x -> {
         var5x.writeInt(var1.getId());
         var5x.writeUtf(var10, 16);
         var5x.writeVarInt(var4.size());

         for (String[] var7 : var4) {
            for (String var11x : var7) {
               var5x.writeUtf(var11x, 200);
            }
         }

         var5x.writeUtf("rent", 16);
         var5x.writeUtf("АРЕНДА ТЕХНИКИ", 40);
         var5x.writeUtf(var12 ? "ЗАБЕРИ СВОЮ МАШИНУ ИЛИ ВОЗЬМИ НА 1 ЧАС" : "ВЫБЕРИ МАШИНУ НА 1 ЧАС", 60);
         var5x.writeUtf("ВЗЯТЬ", 20);
         var5x.writeUtf("ВАША МАШИНА", 20);
         var5x.writeUtf("Машина встаёт рядом с арендовщиком. Права не нужны. Новая раз в 25 минут, потерянную вернут бесплатно, взорванную нет.", 200);
         var5x.writeVarInt(var4.size());

         for (int var12x = 0; var12x < var4.size(); var12x++) {
            var5x.writeUtf(var12x < var5.size() ? (String)var5.get(var12x) : "", 64);
         }
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         String var3 = var2.readUtf(16);
         FLPVDummyEntity var4 = null;

         for (Entity var6 : var0.level().getEntities(var0, var0.getBoundingBox().inflate(8.0))) {
            if (var6 instanceof FLPVDummyEntity var7 && var7.npcRole() == 15) {
               var4 = var7;
               break;
            }
         }

         if (var4 == null) {
            var0.sendSystemMessage(Component.literal("§c[Аренда] Подойдите к арендовщику."));
         } else if ("cancel".equals(var3)) {
            cancel(var0);
         } else if ("back".equals(var3)) {
            back(var0, spotOf(var0, var4));
         } else if (var3.startsWith("pk")) {
            String var9 = FLPVParking.take(var0, var3, spotOf(var0, var4));
            if (var9 != null) {
               var0.sendSystemMessage(Component.literal("§c[Парковщик] " + var9));
            }
         } else {
            for (String[] var10 : cars(var0)) {
               if (var10[0].equals(var3)) {
                  rentAt(var0, var10, var4);
               }
            }
         }
      }
   }

   private static Entity carOf(MinecraftServer var0, FLPVRental.Rent var1) {
      if (var0 != null) {
         for (ServerLevel var3 : var0.getAllLevels()) {
            if (var3.dimension().location().toString().equals(var1.dim())) {
               return var3.getEntity(var1.vehicle());
            }
         }
      }

      return null;
   }

   private static int backHere(ServerPlayer var0) {
      for (Entity var2 : var0.level().getEntities(var0, var0.getBoundingBox().inflate(8.0))) {
         if (var2 instanceof FLPVDummyEntity var3 && (var3.npcRole() == 15 || var3.npcRole() == 5) && var3.pmcAllows(var0)) {
            return back(var0, spotOf(var0, var3));
         }
      }

      return fail(var0, "Потерянную машину возвращает арендовщик или помощник на базе: подойди к нему.");
   }

   private static int back(ServerPlayer var0, double[] var1) {
      FLPVRental.Rent var2 = rentOf(var0.getUUID());
      long var3 = System.currentTimeMillis();
      if (var2 != null && var2.until() > var3) {
         Entity var5 = carOf(var0.getServer(), var2);
         if (var5 != null && IvfFleet.isWreck(var5)) {
            blownUp(var0.getUUID(), var2, var0);
            return 0;
         } else if (var5 != null && IvfFleet.hasOccupants(var5)) {
            return fail(var0, "В машине сидят люди: вернуть можно только пустую.");
         } else if (var5 != null && var5.level() == var0.level() && var5.distanceToSqr(var0) < 576.0) {
            return fail(var0, "Машина стоит рядом с тобой.");
         } else {
            if (takenOf(var0.getUUID()) == null) {
               remember(var0.getUUID(), var2);
            }

            FLPVRental.Taken var6 = takenOf(var0.getUUID());
            long var7 = var6.backAt + 180000L - var3;
            if (var7 > 0L) {
               return fail(var0, "Машину возвращают раз в 3 минуты: подожди ещё " + (var7 + 999L) / 1000L + " с.");
            } else {
               String var9 = !var2.model().isBlank() ? var2.model() : (var5 == null ? "" : IvfFleet.modelId(var5));
               if (var9 != null && !var9.isBlank() && IvfFleet.hasModel(var9)) {
                  Entity var10 = null;

                  for (int var11 = 0; var11 < 5 && var10 == null; var11++) {
                     var10 = IvfFleet.spawn(
                        var0.serverLevel(), var9, TOYOTA[1].equals(var9) ? TOYOTA[6] : null, null, var1[0], var1[1] + var11, var1[2], (float)var1[3], null
                     );
                  }

                  if (var10 == null) {
                     return fail(var0, "Место занято: подожди, пока другая машина отъедет.");
                  } else {
                     if (var5 != null) {
                        remove(var5);
                     }

                     FLPVParking.forgetRent(var0.getUUID());
                     if (EMPTY.remove(var0.getUUID()) != null) {
                        FLPVFactoryManager.marksChanged();
                     }

                     var6.turn++;
                     var6.backAt = var3;
                     unparked(var0, var10, var9, var2.until());
                     IvfFleet.seatDriver(var10, var0);
                     var0.sendSystemMessage(Component.literal("§a[Аренда] Машина снова у тебя, осталось " + minutesLeft(var2.until()) + " мин. Старая исчезла."));
                     FLPV.LOGGER
                        .info("[FLPV] rent: {} brought back {} ({})", new Object[]{var0.getGameProfile().getName(), var9, var5 == null ? "not loaded" : "loaded"});
                     return 1;
                  }
               } else {
                  return fail(var0, "Эту машину сейчас нельзя выдать.");
               }
            }
         }
      } else {
         return fail(var0, "У тебя нет арендованной машины.");
      }
   }

   private static synchronized FLPVRental.Taken takenOf(UUID var0) {
      return taken().players.get(var0.toString());
   }

   private static void blownUp(UUID var0, FLPVRental.Rent var1, ServerPlayer var2) {
      if (RENTS.remove(var0, var1)) {
         over(var0);
         if (EMPTY.remove(var0) != null) {
            FLPVFactoryManager.marksChanged();
         }

         long var3 = waitMs(var0);
         if (var2 != null) {
            var2.sendSystemMessage(
               Component.literal(
                  "§c[Аренда] Машину уничтожили: аренда окончена." + (var3 <= 0L ? "" : " Новую можно взять через " + (var3 + 59999L) / 60000L + " мин.")
               )
            );
         }

         FLPV.LOGGER.info("[FLPV] rent: the car of {} was destroyed", var0);
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent var0) {
      Entity var1 = var0.getEntity();
      if (!var0.getLevel().isClientSide() && var1.isRemoved() && !RENTS.isEmpty() && var1.getPersistentData().contains("flpv_rent_owner") && IvfFleet.isWreck(var1)
         )
       {
         UUID var2 = renterOf(var1);
         MinecraftServer var3 = var0.getLevel().getServer();
         if (var2 != null && var3 != null) {
            blownUp(var2, RENTS.get(var2), var3.getPlayerList().getPlayer(var2));
         }
      }
   }

   private static boolean offerBack(ServerPlayer var0) {
      FLPVRental.Rent var1 = rentOf(var0.getUUID());
      if (var1 != null && var1.until() > System.currentTimeMillis()) {
         Entity var2 = carOf(var0.getServer(), var1);
         if (var2 != null && var2.level() == var0.level() && var2.distanceToSqr(var0) < 576.0) {
            return false;
         } else {
            var0.sendSystemMessage(
               Component.literal("§e[Аренда] §fПотерял машину? Осталось " + minutesLeft(var1.until()) + " мин. ")
                  .append(
                     Component.literal("[ВЕРНУТЬ МАШИНУ]")
                        .withStyle(
                           Style.EMPTY
                              .withColor(ChatFormatting.GREEN)
                              .withBold(true)
                              .withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/rent back"))
                              .withHoverEvent(
                                 new HoverEvent(
                                    net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                    Component.literal("Бесплатно, машина встанет здесь. Взорванную не вернуть")
                                 )
                              )
                        )
                  )
            );
            return true;
         }
      } else {
         return false;
      }
   }

   public static void cancel(ServerPlayer var0) {
      FLPVRental.Rent var1 = rentOf(var0.getUUID());
      RENTS.remove(var0.getUUID());
      over(var0.getUUID());
      FLPVParking.forgetRent(var0.getUUID());
      if (EMPTY.remove(var0.getUUID()) != null) {
         FLPVFactoryManager.marksChanged();
      }

      if (var1 == null) {
         var0.sendSystemMessage(Component.literal("§c[Аренда] У вас нет арендованной машины."));
      } else {
         MinecraftServer var2 = var0.getServer();
         if (var2 != null) {
            for (ServerLevel var4 : var2.getAllLevels()) {
               if (var4.dimension().location().toString().equals(var1.dim())) {
                  Entity var5 = var4.getEntity(var1.vehicle());
                  if (var5 != null) {
                     remove(var5);
                  }
               }
            }
         }

         long var6 = waitMs(var0.getUUID());
         var0.sendSystemMessage(
            Component.literal(
               "§e[Аренда] Аренда отменена: машина возвращена." + (var6 <= 0L ? "" : " Новую можно взять через " + (var6 + 59999L) / 60000L + " мин.")
            )
         );
      }
   }

   private static double[] spotOf(ServerPlayer var0, FLPVDummyEntity var1) {
      FLPVRental.Spot var2 = spots().spots.get(key(var1.getSkinName()));
      if (var2 != null && var0.level().dimension().location().toString().equals(var2.dim)) {
         return new double[]{var2.x, var2.y, var2.z, var2.yaw};
      } else {
         double var3 = Math.toRadians(var1.getYRot());
         return new double[]{var1.getX() - Math.sin(var3) * 4.0, var1.getY(), var1.getZ() + Math.cos(var3) * 4.0, var1.getYRot()};
      }
   }

   private static int rentAt(ServerPlayer var0, String[] var1, FLPVDummyEntity var2) {
      double[] var3 = spotOf(var0, var2);
      return rent(var0, var1, var3[0], var3[1], var3[2], (float)var3[3], true);
   }

   private FLPVRental() {
   }

   public static boolean newcomer(ServerPlayer var0) {
      return FLPVRecruitPath.current(var0.getUUID()) != null || FLPVNewbies.earnsBonus(var0) || FLPVNewbies.freeRent(var0);
   }

   static int priceFor(ServerPlayer var0, String[] var1) {
      return FLPVNewbies.freeRent(var0) ? 0 : Integer.parseInt(var1[newcomer(var0) ? 2 : 4]);
   }

   private static String priceText(int var0) {
      return var0 <= 0 ? "бесплатно" : var0 + " $";
   }

   public static List<String[]> helperCars(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();

      for (String[] var3 : cars(var0)) {
         if (IvfFleet.hasModel(var3[1])) {
            var1.add(new String[]{var3[0], var3[5], var3[3], String.valueOf(priceFor(var0, var3)), var3 == TOYOTA ? var3[7] : var3[1]});
         }
      }

      return var1;
   }

   public static long minutesLeftOf(ServerPlayer var0) {
      FLPVRental.Rent var1 = rentOf(var0.getUUID());
      return var1 != null && var1.until() > System.currentTimeMillis() ? minutesLeft(var1.until()) : 0L;
   }

   public static String rentedName(ServerPlayer var0) {
      FLPVRental.Rent var1 = RENTS.get(var0.getUUID());
      if (var1 == null) {
         return "";
      } else {
         String[] var2 = rowOf(var1.model());
         return var2 == null ? "машина" : var2[3];
      }
   }

   public static String lastFail() {
      return lastFail;
   }

   private static int fail(ServerPlayer var0, String var1) {
      lastFail = var1;
      var0.sendSystemMessage(Component.literal("§c[Аренда] " + var1));
      return 0;
   }

   public static int rentFromHelper(ServerPlayer var0, String var1) {
      return rentFromHelper(var0, var1, null);
   }

   public static int rentFromHelper(ServerPlayer var0, String var1, FLPVDummyEntity var2) {
      FLPVRental.Spot var3 = var2 == null ? null : spots().spots.get(key(var2.getSkinName()));
      boolean var4 = var3 != null && var0.level().dimension().location().toString().equals(var3.dim);

      for (String[] var6 : cars(var0)) {
         if (var6[0].equals(var1)) {
            return var4 ? rent(var0, var6, var3.x, var3.y, var3.z, var3.yaw, true) : rent(var0, var6, Double.NaN, 0.0, 0.0, 0.0F, true);
         }
      }

      return fail(var0, "Такой машины нет.");
   }

   public static String refusal(ServerPlayer var0) {
      FLPVRecruitPath.Step var1 = FLPVRecruitPath.current(var0.getUUID());
      if (var1 != FLPVRecruitPath.Step.RENT && var1 != FLPVRecruitPath.Step.FACTORY && var1 != FLPVRecruitPath.Step.MINE) {
         return "Аренда машины только для новобранцев, которым по «Пути новобранца» нужно доехать до завода или шахты.";
      } else if (!FLPVTeams.teamOf(var0).isPlayable()) {
         return "Сначала вступите во фракцию.";
      } else {
         String var2 = again(var0);
         if (var2 != null) {
            return var2;
         } else {
            return !IvfFleet.available() ? "Аренда недоступна (нет мода техники)." : null;
         }
      }
   }

   public static String helperButtons() {
      StringBuilder var0 = new StringBuilder("rent:");

      for (String[] var4 : MODELS) {
         if (IvfFleet.hasModel(var4[1])) {
            if (var0.length() > 5) {
               var0.append(';');
            }

            var0.append(var4[0]).append('|').append(var4[3].toUpperCase(Locale.ROOT)).append(": ").append(var4[2]).append(" $");
         }
      }

      if (var0.length() == 5) {
         var0.append("|МАШИНА: ").append(200).append(" $");
      }

      return var0.toString();
   }

   private static String pathRefusal(ServerPlayer var0) {
      FLPVRecruitPath.Step var1 = FLPVRecruitPath.current(var0.getUUID());
      return var1 != null && FLPVRecruitPath.position(var1) < FLPVRecruitPath.position(FLPVRecruitPath.Step.RENT)
         ? "Сначала пройди «Путь новобранца» до шага «Транспорт». Сейчас твоё задание: «" + var1.title + "»."
         : null;
   }

   public static String renterRefusal(ServerPlayer var0) {
      if (!FLPVTeams.teamOf(var0).isPlayable()) {
         return "Сначала вступите во фракцию.";
      } else {
         String var1 = pathRefusal(var0);
         if (var1 != null) {
            return var1;
         } else {
            String var2 = again(var0);
            if (var2 != null) {
               return var2;
            } else {
               return !IvfFleet.available() ? "Аренда недоступна (нет мода техники)." : null;
            }
         }
      }
   }

   public static void offer(ServerPlayer var0) {
      if (!offerBack(var0) && refusal(var0) == null) {
         MutableComponent var1 = Component.literal("§e[Помощник] §fДалеко идти? Новобранцу можно взять машину напрокат без прав. ");
         boolean var2 = false;

         for (String[] var4 : cars(var0)) {
            if (IvfFleet.hasModel(var4[1])) {
               var2 = true;
               var1 = var1.copy().append(button("[" + var4[3] + ": " + priceText(priceFor(var0, var4)) + " / 1 ч]", "/rent " + var4[0])).append(" ");
            }
         }

         if (!var2) {
            var1 = var1.copy().append(button("[АРЕНДОВАТЬ МАШИНУ: " + priceText(FLPVNewbies.freeRent(var0) ? 0 : 200) + " / 1 ч]", "/rent"));
         }

         var0.sendSystemMessage(var1);
      }
   }

   private static Component button(String var0, String var1) {
      return Component.literal(var0)
         .withStyle(
            Style.EMPTY
               .withColor(ChatFormatting.GREEN)
               .withBold(true)
               .withClickEvent(new ClickEvent(Action.RUN_COMMAND, var1))
               .withHoverEvent(
                  new HoverEvent(
                     net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Машина без прав на 1 час, чтобы доехать до завода или шахты")
                  )
               )
         );
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      CommandDispatcher var1 = var0.getDispatcher();
      LiteralArgumentBuilder var2 = (LiteralArgumentBuilder)Commands.literal("rent").executes(var0x -> {
         ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
         if (refusal(var1x) == null && Arrays.stream(MODELS).anyMatch(var0xx -> IvfFleet.hasModel(var0xx[1]))) {
            offer(var1x);
            return 1;
         } else {
            return rent(var1x, null);
         }
      });

      for (String[] var6 : MODELS) {
         var2.then(Commands.literal(var6[0]).executes(var1x -> rent(((CommandSourceStack)var1x.getSource()).getPlayerOrException(), var6)));
      }

      var2.then(Commands.literal(TOYOTA[0]).executes(var0x -> rent(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), TOYOTA)));
      var2.then(Commands.literal("cancel").executes(var0x -> {
         cancel(((CommandSourceStack)var0x.getSource()).getPlayerOrException());
         return 1;
      }));
      var2.then(Commands.literal("back").executes(var0x -> backHere(((CommandSourceStack)var0x.getSource()).getPlayerOrException())));
      var2.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("npc").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> FLPVDummyManager.spawnRent((CommandSourceStack)var0x.getSource(), null)))
            .then(
               Commands.argument("name", StringArgumentType.greedyString())
                  .executes(var0x -> FLPVDummyManager.spawnRent((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
            )
      );
      var2.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("park").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> parkInfo((CommandSourceStack)var0x.getSource())))
            .then(((RequiredArgumentBuilder)Commands.argument("seconds", IntegerArgumentType.integer(0, 86400)).executes(var0x -> {
               FLPVParking.set(IntegerArgumentType.getInteger(var0x, "seconds"), -1.0);
               return parkInfo((CommandSourceStack)var0x.getSource());
            })).then(Commands.argument("blocks", IntegerArgumentType.integer(0, 300)).executes(var0x -> {
               FLPVParking.set(IntegerArgumentType.getInteger(var0x, "seconds"), IntegerArgumentType.getInteger(var0x, "blocks"));
               return parkInfo((CommandSourceStack)var0x.getSource());
            })))
      );
      var2.then(
         ((LiteralArgumentBuilder)Commands.literal("spot").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("name", StringArgumentType.greedyString())
                  .executes(
                     var0x -> {
                        ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                        String var2x = StringArgumentType.getString(var0x, "name");
                        FLPVRental.Spot var3 = new FLPVRental.Spot();
                        var3.dim = var1x.level().dimension().location().toString();
                        var3.x = var1x.getX();
                        var3.y = var1x.getY();
                        var3.z = var1x.getZ();
                        var3.yaw = var1x.getYRot();
                        synchronized (FLPVRental.class) {
                           spots().spots.put(key(var2x), var3);
                           FLPVJson.write(spotsFile(), spots, true);
                        }

                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal("§a[Аренда] Машины арендовщика «" + var2x + "» будут вставать здесь (носом туда, куда вы смотрите)."),
                              true
                           );
                        return 1;
                     }
                  )
            )
      );
      var2.then(
         ((LiteralArgumentBuilder)Commands.literal("spots").requires(var0x -> var0x.hasPermission(2)))
            .executes(
               var0x -> {
                  FLPVRental.Spots var1x = spots();
                  if (var1x.spots.isEmpty()) {
                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(
                           () -> Component.literal("§e[Аренда] Точек нет: машины встают в 4 блоках перед арендовщиком. Задать: /rent spot <имя>"), false
                        );
                  }

                  for (Entry var3 : var1x.spots.entrySet()) {
                     FLPVRental.Spot var4 = (FLPVRental.Spot)var3.getValue();
                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(
                           () -> Component.literal(
                              "§e" + (String)var3.getKey() + "§7: " + var4.dim + " " + Math.round(var4.x) + " " + Math.round(var4.y) + " " + Math.round(var4.z)
                           ),
                           false
                        );
                  }

                  return 1;
               }
            )
      );
      var1.register(var2);
   }

   private static int parkInfo(CommandSourceStack var0) {
      FLPVParking.Config var1 = FLPVParking.config();
      var0.sendSuccess(
         () -> Component.literal(
            var1.enabled
               ? "§e[Парковщик] Пустую технику у заводов и шахт (+"
                  + Math.round(var1.around)
                  + " блоков) забирает через "
                  + var1.emptySeconds
                  + " с. Изменить: /rent park <секунды> [блоков], 0 = выключить"
               : "§e[Парковщик] Выключен. Включить: /rent park 120"
         ),
         false
      );
      return 1;
   }

   private static int rent(ServerPlayer var0, String[] var1) {
      return rent(var0, var1, Double.NaN, 0.0, 0.0, 0.0F, false);
   }

   private static int rent(ServerPlayer var0, String[] var1, double var2, double var4, double var6, float var8, boolean var9) {
      lastFail = "";
      String var10 = var9 ? renterRefusal(var0) : refusal(var0);
      if (var10 != null) {
         return fail(var0, var10);
      } else if (var1 == TOYOTA && !toyota(var0)) {
         return fail(var0, "Toyota выдают тем, кто купил её аренду в «Маркете».");
      } else if (var1 == TOYOTA && !IvfFleet.hasModel(TOYOTA[1])) {
         return fail(var0, "Аренда недоступна (нет мода техники).");
      } else {
         String var11 = var1 == TOYOTA ? TOYOTA[6] : null;
         FLPVTeam var12 = FLPVTeams.teamOf(var0);
         String var13 = var1 != null && IvfFleet.hasModel(var1[1]) ? var1[1] : FLPVExamConfig.get().driveVehicle.get(var12.configName());
         int var14 = var1 != null && IvfFleet.hasModel(var1[1]) ? priceFor(var0, var1) : (FLPVNewbies.freeRent(var0) ? 0 : 200);
         if (var13 != null && !var13.isBlank() && IvfFleet.hasModel(var13.trim())) {
            String var15 = var0.getGameProfile().getName();
            FLPVUserDataManager.UserData var16 = FLPVUserDataManager.getUserData(var0.getUUID(), var15);
            if (var16 != null && var16.dollars >= var14) {
               ServerLevel var17 = var0.serverLevel();
               Vec3 var18 = var0.getLookAngle();
               double var19 = Math.max(0.1, Math.sqrt(var18.x * var18.x + var18.z * var18.z));
               double var21 = var0.getX() + var18.x / var19 * 3.5;
               double var23 = var0.getZ() + var18.z / var19 * 3.5;
               Entity var25 = null;
               if (!Double.isNaN(var2)) {
                  for (int var26 = 0; var26 < 5 && var25 == null; var26++) {
                     var25 = IvfFleet.spawn(var17, var13.trim(), var11, null, var2, var4 + var26, var6, var8, null);
                  }
               } else {
                  for (int var29 = 0; var29 < 4 && var25 == null; var29++) {
                     var25 = IvfFleet.spawn(var17, var13.trim(), var11, null, var21, var0.getY() + var29, var23, var0.getYRot(), null);
                  }

                  for (int var30 = 0; var30 < 4 && var25 == null; var30++) {
                     var25 = IvfFleet.spawn(var17, var13.trim(), var11, null, var0.getX(), var0.getY() + var30, var0.getZ(), var0.getYRot(), null);
                  }
               }

               if (var25 == null) {
                  return fail(var0, "Здесь машине не встать: выйди на открытое место и попробуй ещё раз.");
               } else {
                  long var31 = System.currentTimeMillis() + 3600000L;
                  var25.getPersistentData().putString("flpv_rent_owner", var0.getUUID().toString());
                  var25.getPersistentData().putLong("flpv_rent_until", var31);
                  FLPVExams.disarm(var25);
                  FLPVRental.Rent var28 = new FLPVRental.Rent(var25.getUUID(), var17.dimension().location().toString(), var31, var13.trim());
                  RENTS.put(var0.getUUID(), var28);
                  remember(var0.getUUID(), var28);
                  if (var14 > 0) {
                     FLPVBank.note(var15, "Аренда машины (1 ч)");
                     var16.dollars -= var14;
                     FLPVUserDataManager.saveUserData(var0.getUUID(), var16);
                     FLPVUserDataManager.triggerSync(var0);
                  }

                  if (var14 > 0 && var12.isPlayable()) {
                     FLPVTreasury.addDollars(var12, var14);
                     FLPVTreasuryLog.record(var12, 0, FLPVTreasuryLog.Kind.INCOME, var15, var14, 0, "аренда машины");
                     if (var0.getServer() != null) {
                        FLPVTreasury.syncTeam(var0.getServer(), var12);
                     }
                  }

                  IvfFleet.seatDriver(var25, var0);
                  var0.sendSystemMessage(
                     Component.literal(
                        "§a[Аренда] Машина твоя на 1 час ("
                           + (var14 > 0 ? "−" + var14 + " $" : (var1 == TOYOTA ? "бесплатно, куплена в «Маркете»" : "бесплатно, первые 8 часов игры"))
                           + "). Права не нужны. За рулём только ты, другие садятся пассажирами. Через час машина исчезнет, пустую заберут через 20 минут. Потеряешь её, верни бесплатно у арендовщика или помощника. Взорванную не вернуть."
                     )
                  );
                  FLPV.LOGGER.info("[FLPV] rent: {} rented {} until {}", new Object[]{var15, var13, var31});
                  FLPVRecruitPath.onRented(var0);
                  return 1;
               }
            } else {
               return fail(var0, "Не хватает денег: аренда стоит " + var14 + " $.");
            }
         } else {
            return fail(var0, "Машина для аренды не настроена (exam.json → driveVehicle).");
         }
      }
   }

   public static boolean rentSeat(ServerPlayer var0, Entity var1) {
      if (var0 != null && var1 != null) {
         Entity var2 = IvfFleet.vehicleOf(var1);
         if (var2 == null) {
            var2 = var1;
         }

         return var0.getUUID().toString().equals(var2.getPersistentData().getString("flpv_rent_owner"))
            && var2.getPersistentData().getLong("flpv_rent_until") > System.currentTimeMillis();
      } else {
         return false;
      }
   }

   static UUID renterOf(Entity var0) {
      if (!var0.getPersistentData().contains("flpv_rent_owner")) {
         return null;
      } else {
         try {
            UUID var1 = UUID.fromString(var0.getPersistentData().getString("flpv_rent_owner"));
            FLPVRental.Rent var2 = rentOf(var1);
            return var2 != null && var2.vehicle().equals(var0.getUUID()) ? var1 : null;
         } catch (IllegalArgumentException var3) {
            return null;
         }
      }
   }

   static String titleOf(String var0) {
      String[] var1 = rowOf(var0);
      return var1 == null ? "" : var1[3];
   }

   static long parked(Entity var0) {
      UUID var1 = renterOf(var0);
      if (var1 != null && EMPTY.remove(var1) != null) {
         FLPVFactoryManager.marksChanged();
      }

      return var0.getPersistentData().getLong("flpv_rent_until");
   }

   static synchronized void unparked(ServerPlayer var0, Entity var1, String var2, long var3) {
      var1.getPersistentData().putString("flpv_rent_owner", var0.getUUID().toString());
      var1.getPersistentData().putLong("flpv_rent_until", var3);
      FLPVExams.disarm(var1);
      FLPVRental.Rent var5 = new FLPVRental.Rent(var1.getUUID(), var0.serverLevel().dimension().location().toString(), var3, var2);
      RENTS.put(var0.getUUID(), var5);
      FLPVRental.Taken var6 = taken().players.get(var0.getUUID().toString());
      if (var6 != null) {
         var1.getPersistentData().putInt("flpv_rent_turn", var6.turn);
         var6.vehicle = var5.vehicle().toString();
         var6.dim = var5.dim();
         FLPVJson.write(takenFile(), taken, false);
      }
   }

   public static boolean isRental(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         Entity var1 = IvfFleet.vehicleOf(var0);
         if (var1 == null) {
            var1 = var0;
         }

         return var1.getPersistentData().contains("flpv_rent_owner");
      }
   }

   static boolean wheelOfOther(ServerPlayer var0, Entity var1, boolean var2) {
      if (var0 != null && var1 != null && isRental(var1) && !rentSeat(var0, var1) && !var0.hasPermissions(2)) {
         FLPVLicenceGates.Seat var3 = FLPVLicenceGates.seatOf(var1, var0, var2);
         return var3 != null && var3.driver();
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onMount(EntityMountEvent var0) {
      if (var0.isMounting() && !var0.getLevel().isClientSide() && var0.getEntityMounting() instanceof ServerPlayer var1) {
         Entity var3 = var0.getEntityBeingMounted();
         if (wheelOfOther(var1, var3, true)) {
            var0.setCanceled(true);
            var1.displayClientMessage(Component.literal("§cЗа рулём арендованной машины только арендатор: садитесь пассажиром с другой двери"), true);
         }
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide()) {
         Entity var1 = var0.getEntity();
         if (var1.getPersistentData().contains("flpv_rent_owner")) {
            long var2 = var1.getPersistentData().getLong("flpv_rent_until");
            long var4 = var1.getPersistentData().getLong("flpv_rent_empty");
            if (var2 > System.currentTimeMillis() && (var4 <= 0L || var4 + 1200000L > System.currentTimeMillis())) {
               try {
                  UUID var6 = UUID.fromString(var1.getPersistentData().getString("flpv_rent_owner"));
                  synchronized (FLPVRental.class) {
                     FLPVRental.Taken var8 = taken().players.get(var6.toString());
                     if (var8 != null && (var8.over || var8.until != var2 || var8.turn != var1.getPersistentData().getInt("flpv_rent_turn"))) {
                        STALE.add(var1);
                        return;
                     }
                  }

                  RENTS.putIfAbsent(var6, new FLPVRental.Rent(var1.getUUID(), var0.getLevel().dimension().location().toString(), var2, ""));
               } catch (IllegalArgumentException var11) {
                  STALE.add(var1);
               }
            } else {
               STALE.add(var1);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            Entity var2;
            while ((var2 = STALE.poll()) != null) {
               remove(var2);
            }

            if (var1.getTickCount() % 20 == 7 && !RENTS.isEmpty()) {
               long var13 = System.currentTimeMillis();

               for (Entry var5 : RENTS.entrySet()) {
                  FLPVRental.Rent var6 = (FLPVRental.Rent)var5.getValue();
                  ServerPlayer var7 = var1.getPlayerList().getPlayer((UUID)var5.getKey());
                  if (!leftAlone(var1, (UUID)var5.getKey(), var6, var7, var13)) {
                     long var8 = var6.until() - var13;
                     if (var7 != null && var8 > 59000L && var8 <= 60000L) {
                        var7.sendSystemMessage(Component.literal("§e[Аренда] Через минуту машина исчезнет."));
                     }

                     if (var8 <= 0L) {
                        ServerLevel var10 = null;

                        for (ServerLevel var12 : var1.getAllLevels()) {
                           if (var12.dimension().location().toString().equals(var6.dim())) {
                              var10 = var12;
                           }
                        }

                        Entity var14 = var10 == null ? null : var10.getEntity(var6.vehicle());
                        if (var14 != null) {
                           remove(var14);
                        }

                        RENTS.remove(var5.getKey(), var6);
                        over((UUID)var5.getKey());
                        FLPVParking.forgetRent((UUID)var5.getKey());
                        if (EMPTY.remove(var5.getKey()) != null) {
                           FLPVFactoryManager.marksChanged();
                        }

                        if (var7 != null) {
                           var7.sendSystemMessage(Component.literal("§e[Аренда] Час аренды закончился: машина возвращена."));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean leftAlone(MinecraftServer var0, UUID var1, FLPVRental.Rent var2, ServerPlayer var3, long var4) {
      ServerLevel var6 = null;

      for (ServerLevel var8 : var0.getAllLevels()) {
         if (var8.dimension().location().toString().equals(var2.dim())) {
            var6 = var8;
         }
      }

      Entity var15 = var6 == null ? null : var6.getEntity(var2.vehicle());
      FLPVRental.Empty var16 = EMPTY.get(var1);
      if (var16 != null && !var16.vehicle().equals(var2.vehicle())) {
         var16 = null;
      }

      if (var15 != null && IvfFleet.hasOccupants(var15)) {
         if (var15.getPersistentData().contains("flpv_rent_empty")) {
            var15.getPersistentData().remove("flpv_rent_empty");
         }

         if (EMPTY.remove(var1) != null) {
            FLPVFactoryManager.marksChanged();
         }

         return false;
      } else {
         if (var16 == null) {
            long var9 = var15 == null ? 0L : var15.getPersistentData().getLong("flpv_rent_empty");
            if (var15 == null) {
               return false;
            }

            boolean var11 = var9 <= 0L;
            if (var11) {
               CompoundTag var10000 = var15.getPersistentData();
               var9 = var4;
               var10000.putLong("flpv_rent_empty", var4);
            }

            EMPTY.put(var1, var16 = new FLPVRental.Empty(var2.vehicle(), var9, var15.getX(), var15.getY(), var15.getZ()));
            FLPVFactoryManager.marksChanged();
            if (var11 && var3 != null) {
               var3.displayClientMessage(Component.literal("§e[Аренда] Машина пустая: через 20 минут её заберут. Сядьте в неё, и отсчёт сбросится."), true);
            }
         } else if (var15 != null && Math.abs(var15.getX() - var16.x()) + Math.abs(var15.getZ() - var16.z()) > 2.0) {
            EMPTY.put(var1, var16 = new FLPVRental.Empty(var2.vehicle(), var16.since(), var15.getX(), var15.getY(), var15.getZ()));
         }

         long var17 = var16.since() + 1200000L - var4;
         if (var3 != null && var17 > 119000L && var17 <= 120000L) {
            var3.sendSystemMessage(Component.literal("§e[Аренда] Машина стоит пустая: через 2 минуты её заберут."));
         }

         if (var17 > 0L) {
            return false;
         } else {
            if (var15 != null) {
               remove(var15);
            }

            synchronized (FLPVRental.class) {
               FLPVRental.Taken var12 = taken().players.get(var1.toString());
               if (var12 != null) {
                  var12.turn++;
                  FLPVJson.write(takenFile(), taken, false);
               }
            }

            EMPTY.remove(var1);
            FLPVFactoryManager.marksChanged();
            if (var3 != null) {
               var3.sendSystemMessage(
                  Component.literal(
                     "§e[Аренда] Машина 20 минут стояла пустая, её забрали. Вернуть бесплатно можно у арендовщика или помощника, осталось "
                        + minutesLeft(var2.until())
                        + " мин."
                  )
               );
            }

            FLPV.LOGGER.info("[FLPV] rent: the empty car of {} went back", var1);
            return true;
         }
      }
   }

   public static FLPVFactoryOrdersSyncS2CPacket.View mark(ServerPlayer var0, long var1) {
      FLPVRental.Rent var3 = RENTS.get(var0.getUUID());
      FLPVRental.Empty var4 = EMPTY.get(var0.getUUID());
      if (var3 != null && var4 != null && var3.dim().equals(var0.level().dimension().location().toString())) {
         long var5 = Math.min(var4.since() + 1200000L, var3.until()) - var1;
         return var5 <= 0L
            ? null
            : new FLPVFactoryOrdersSyncS2CPacket.View(
               var3.vehicle().hashCode(), var4.x(), var4.y(), var4.z(), 3, rentedName(var0), var0.getGameProfile().getName(), (int)var5, 1200000
            );
      } else {
         return null;
      }
   }

   public static void emptyForTests(UUID var0, long var1) {
      EMPTY.computeIfPresent(var0, (var2, var3) -> new FLPVRental.Empty(var3.vehicle(), System.currentTimeMillis() - var1, var3.x(), var3.y(), var3.z()));
   }

   private static void remove(Entity var0) {
      try {
         for (Entity var2 : var0.getPassengers()) {
            var2.stopRiding();
         }

         if (!var0.isRemoved()) {
            IvfFleet.remove(var0);
         }

         if (!var0.isRemoved()) {
            var0.discard();
         }
      } catch (Throwable var3) {
         if (!var0.isRemoved()) {
            var0.discard();
         }
      }
   }

   private static long minutesLeft(long var0) {
      return Math.max(1L, (var0 - System.currentTimeMillis() + 59999L) / 60000L);
   }

   private record Empty(UUID vehicle, long since, double x, double y, double z) {
   }

   private record Rent(UUID vehicle, String dim, long until, String model) {
   }

   public static final class Spot {
      public String dim;
      public double x;
      public double y;
      public double z;
      public float yaw;
   }

   public static final class Spots {
      public Map<String, FLPVRental.Spot> spots = new LinkedHashMap<>();
   }

   public static final class Taken {
      public long at;
      public long until;
      public String vehicle = "";
      public String dim = "";
      public String model = "";
      public boolean over;
      public int turn;
      public long backAt;
   }

   public static final class TakenAll {
      public Map<String, FLPVRental.Taken> players = new HashMap<>();
   }
}
