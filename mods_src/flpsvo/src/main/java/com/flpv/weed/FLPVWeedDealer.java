package com.flpv.weed;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVEntities;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.supplier.FLPVGrid;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVWeedDealer {
   public static final String APP = "weed";
   public static final int C_BUY = 1;
   public static final int S_SHOP = 1;
   public static final int S_MAP = 2;
   private static final Set<String> SMOKES = Set.of("minecraft:paper", "tobacco_seed", "minecraft:glass_bottle", "pipe_blank", "vape");
   private static FLPVWeedDealer.FileState state;
   private static int ticks;
   private static final TicketType<ChunkPos> LOAD = TicketType.create("flpv_weed_dealer", Comparator.comparingLong(ChunkPos::toLong), 600);
   static final String LOADING = "~loading";

   static long periodMs() {
      return WeedConfig.dealerPeriodMs();
   }

   static long stayMs() {
      return WeedConfig.dealerStayMs();
   }

   private static List<FLPVWeedDealer.Good> goods() {
      ArrayList var0 = new ArrayList();
      WeedConfig.get()
         .goods
         .forEach(
            (var1, var2) -> {
               boolean var3 = var1.startsWith("weed_") || SMOKES.contains(var1);
               Item var4 = !var3
                  ? null
                  : (Item)ForgeRegistries.ITEMS.getValue(var1.indexOf(58) < 0 ? new ResourceLocation("flpv", var1) : new ResourceLocation(var1));
               if (var4 != null && var2 != null && var2 > 0) {
                  var0.add(new FLPVWeedDealer.Good(() -> var4, FLPVPriceBook.scaleInt(var2.intValue())));
               }
            }
         );
      return var0;
   }

   private FLPVWeedDealer() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("weed.json");
   }

   private static synchronized FLPVWeedDealer.FileState st() {
      if (state == null) {
         FLPVWeedDealer.FileState var0 = FLPVJson.read(file(), FLPVWeedDealer.FileState.class);
         if (var0 == null) {
            var0 = new FLPVWeedDealer.FileState();
         }

         if (var0.points == null) {
            var0.points = new LinkedHashMap<>();
         }

         if (var0.active == null) {
            var0.active = "";
         }

         if (var0.last == null) {
            var0.last = "";
         }

         if (var0.entity == null) {
            var0.entity = "";
         }

         if (var0.pending == null) {
            var0.pending = "";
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

   public static boolean present() {
      return !st().active.isEmpty();
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 20 == 0) {
         try {
            MinecraftServer var1 = var0.getServer();
            FLPVWeedDealer.FileState var2 = st();
            long var3 = now();
            if (present()) {
               if (var3 >= var2.leaveAt || !var2.points.containsKey(var2.active)) {
                  leave(var1);
               }
            } else if (var3 >= var2.nextAt && !var2.points.isEmpty()) {
               arrive(var1, !var2.pending.isEmpty() && var2.points.containsKey(var2.pending) ? var2.pending : null);
            }
         } catch (Exception var5) {
            FLPV.LOGGER.warn("Weed dealer tick failed", var5);
         }
      }
   }

   private static synchronized String arrive(MinecraftServer var0, String var1) {
      FLPVWeedDealer.FileState var2 = st();
      if (present()) {
         leave(var0);
      }

      ArrayList var3 = new ArrayList<>(var2.points.keySet());
      if (var1 == null) {
         if (var3.size() > 1) {
            var3.remove(var2.last);
         }

         var1 = var3.isEmpty() ? null : (String)var3.get(ThreadLocalRandom.current().nextInt(var3.size()));
      }

      FLPVWeedDealer.Point var4 = var1 == null ? null : var2.points.get(var1);
      ServerLevel var5 = var4 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var4.dim)));
      if (var5 == null) {
         var2.nextAt = now() + 60000L;
         save();
         return null;
      } else {
         int var6 = (int)Math.floor(var4.x) >> 4;
         int var7 = (int)Math.floor(var4.z) >> 4;
         if (var5.getChunkSource().getChunkNow(var6, var7) == null) {
            ChunkPos var11 = new ChunkPos(var6, var7);
            var5.getChunkSource().addRegionTicket(LOAD, var11, 1, var11);
            var2.pending = var1;
            var2.nextAt = now() + 2000L;
            save();
            return "~loading";
         } else {
            var2.pending = "";
            FLPVDummyEntity var8 = new FLPVDummyEntity((EntityType<? extends LivingEntity>)FLPVEntities.DUMMY_ENTITY.get(), var5);
            var8.moveTo(var4.x, var4.y, var4.z, var4.yaw, 0.0F);
            var8.setYHeadRot(var4.yaw);
            var8.setYBodyRot(var4.yaw);
            var8.setSkinName("Торговец");
            var8.setNpcRole(9);
            var8.setFactionId(FLPVTeam.NONE.id());
            var8.setCustomName(Component.literal("§8§l[ТОРГОВЕЦ] §fТорговец"));
            var2.entity = var8.getUUID().toString();
            var5.addFreshEntity(var8);
            long var9 = now();
            var2.active = var1;
            var2.last = var1;
            var2.leaveAt = var9 + stayMs();
            var2.nextAt = var9 + periodMs();
            save();
            sendMapAll(var0);
            FLPVActionLog.log("server", "Чёрный торговец", "появился", var1 + " " + cellCode(var4.x, var4.z));
            return var1;
         }
      }
   }

   private static synchronized void leave(MinecraftServer var0) {
      FLPVWeedDealer.FileState var1 = st();
      if (!var1.entity.isEmpty()) {
         UUID var2 = UUID.fromString(var1.entity);

         for (ServerLevel var4 : var0.getAllLevels()) {
            Entity var5 = var4.getEntity(var2);
            if (var5 != null) {
               var5.discard();
            }
         }
      }

      var1.active = "";
      var1.entity = "";
      var1.leaveAt = 0L;
      save();
      sendMapAll(var0);
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && var0.getEntity() instanceof FLPVDummyEntity var1 && var1.npcRole() == 9) {
         if (!var1.getUUID().toString().equals(st().entity)) {
            if (var0.getLevel() instanceof ServerLevel var4) {
               var4.getServer().execute(var1::discard);
            }
         }
      }
   }

   private static String cellCode(double var0, double var2) {
      return FLPVGrid.inside(var0, var2) ? FLPVGrid.cellAt(var0, var2).code() : "?";
   }

   private static void sendMap(ServerPlayer var0) {
      FLPVWeedDealer.FileState var1 = st();
      FLPVWeedDealer.Point var2 = present() ? var1.points.get(var1.active) : null;
      boolean var3 = var2 != null && FLPVGrid.inside(var2.x, var2.z);
      String var4 = var3 ? FLPVGrid.cellAt(var2.x, var2.z).code() : "";
      double[] var5 = var3 ? FLPVGrid.area(FLPVGrid.cellAt(var2.x, var2.z)) : null;
      long var6 = Math.max(0L, var1.leaveAt - now());
      FLPVApps.send(var0, "weed", 2, var5x -> {
         var5x.writeBoolean(var3);
         if (var3) {
            var5x.writeUtf(var4, 8);

            for (double var9 : var5) {
               var5x.writeDouble(var9);
            }

            var5x.writeLong(var6);
         }
      });
   }

   private static void sendMapAll(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         sendMap(var2);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         sendMap(var1);
      }
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (WeedGuard.allowed(var0)) {
         sendShop(var0, var1, "");
      }
   }

   private static void sendShop(ServerPlayer var0, FLPVDummyEntity var1, String var2) {
      FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      int var4 = var3 == null ? 0 : var3.dollars;
      FLPVApps.send(var0, "weed", 1, var3x -> {
         var3x.writeInt(var1.getId());
         var3x.writeVarInt(var4);
         List<FLPVWeedDealer.Good> var4x = goods();
         var3x.writeVarInt(var4x.size());

         for (FLPVWeedDealer.Good var6 : var4x) {
            var3x.writeUtf(String.valueOf(ForgeRegistries.ITEMS.getKey(var6.item().get())), 80);
            var3x.writeVarInt(var6.price());
         }

         var3x.writeUtf(var2, 120);
      });
   }

   private static boolean closes(int var0) {
      return var0 == 11 || var0 == 18 || var0 == 14 || var0 == 16 || var0 == 24;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (!closes(var1) && WeedGuard.refusal(var0) != null) {
         WeedFarm.abandon(var0);
         WeedTable.abandon(var0);
      } else if (var1 >= 30) {
         WeedOrders.handle(var0, var1, var2);
      } else if (var1 >= 20) {
         WeedTable.handle(var0, var1, var2);
      } else if (var1 >= 10) {
         WeedFarm.handle(var0, var1, var2);
      } else {
         int var3 = var2.readInt();
         if (var0.level().getEntity(var3) instanceof FLPVDummyEntity var4 && var4.npcRole() == 9 && !(var0.distanceToSqr(var4) > 49.0)) {
            if (FLPVPacketLimiter.allow(var0, "weed", 4.0, 8.0)) {
               if (var1 == 1) {
                  int var8 = var2.readVarInt();
                  int var6 = var2.readVarInt();
                  List var7 = goods();
                  if (var8 >= 0 && var8 < var7.size() && var6 >= 1 && var6 <= WeedConfig.get().maxBuyCount) {
                     sendShop(var0, var4, buy(var0, (FLPVWeedDealer.Good)var7.get(var8), var6));
                  }
               }
            }
         }
      }
   }

   private static synchronized String buy(ServerPlayer var0, FLPVWeedDealer.Good var1, int var2) {
      String var3 = var0.getGameProfile().getName();
      if (FLPVUserDataManager.isProfileSyncPending(var3)) {
         return "Погоди минуту, бумаги не готовы.";
      } else {
         long var4 = (long)var1.price() * var2;
         FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var0.getUUID(), var3);
         if (var6 != null && var6.dollars >= var4) {
            if (!FLPVRecruitPath.credit(var0, -var4, "Чёрный торговец")) {
               return "Не вышло, попробуй ещё раз.";
            } else {
               Item var7 = var1.item().get();
               int var8 = var2;

               while (var8 > 0) {
                  ItemStack var9 = new ItemStack(var7, Math.min(var8, var7.getMaxStackSize()));
                  var8 -= var9.getCount();
                  if (!var0.getInventory().add(var9)) {
                     var0.drop(var9, false);
                  }
               }

               FLPVActionLog.log(var3, "Чёрный торговец", "купил", var7.getDescription().getString() + " x" + var2 + ", " + var4 + " $");
               return "Держи: " + var7.getDescription().getString() + " ×" + var2 + ". С тебя " + var4 + " $.";
            }
         } else {
            return "Не хватает " + Math.max(0L, var4 - (var6 == null ? 0 : var6.dollars)) + " $.";
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("weeddealer")
                              .then(
                                 ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("point")
                                          .then(
                                             Commands.literal("add")
                                                .then(
                                                   Commands.argument("id", StringArgumentType.greedyString())
                                                      .executes(var0x -> pointAdd((CommandSourceStack)var0x.getSource(), WeedAdmin.idOf(var0x)))
                                                )
                                          ))
                                       .then(
                                          Commands.literal("remove")
                                             .then(
                                                Commands.argument("id", StringArgumentType.greedyString())
                                                   .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(st().points.keySet(), var1))
                                                   .executes(var0x -> pointRemove((CommandSourceStack)var0x.getSource(), WeedAdmin.idOf(var0x)))
                                             )
                                       ))
                                    .then(Commands.literal("list").executes(var0x -> pointList((CommandSourceStack)var0x.getSource())))
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("spawn").executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), null)))
                                 .then(
                                    Commands.argument("id", StringArgumentType.greedyString())
                                       .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(st().points.keySet(), var1))
                                       .executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), WeedAdmin.idOf(var0x)))
                                 )
                           ))
                        .then(Commands.literal("leave").executes(var0x -> {
                           if (!present()) {
                              return fail((CommandSourceStack)var0x.getSource(), "Торговца сейчас нет.");
                           } else {
                              leave(((CommandSourceStack)var0x.getSource()).getServer());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(() -> Component.literal("§aТорговец ушёл. Следующий раз: " + in(st().nextAt)), true);
                              return 1;
                           }
                        })))
                     .then(Commands.literal("status").executes(var0x -> status((CommandSourceStack)var0x.getSource())))
               )
         );
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal(var1));
      return 0;
   }

   private static String in(long var0) {
      long var2 = Math.max(0L, (var0 - now()) / 60000L);
      return var2 / 60L + " ч " + var2 % 60L + " мин";
   }

   private static int pointAdd(CommandSourceStack var0, String var1) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         FLPVWeedDealer.Point var7 = new FLPVWeedDealer.Point();
         var7.dim = var2.level().dimension().location().toString();
         var7.x = var2.getX();
         var7.y = var2.getY();
         var7.z = var2.getZ();
         var7.yaw = var2.getYRot();
         synchronized (FLPVWeedDealer.class) {
            st().points.put(var1, var7);
            save();
         }

         boolean var8 = FLPVGrid.inside(var7.x, var7.z);
         var0.sendSuccess(
            () -> Component.literal(
               "§aТочка торговца §f"
                  + var1
                  + "§a: "
                  + Math.round(var7.x)
                  + " "
                  + Math.round(var7.y)
                  + " "
                  + Math.round(var7.z)
                  + (var8 ? ", квадрат §f" + cellCode(var7.x, var7.z) : " §c(вне сетки карты: квадрат не покажется)")
            ),
            true
         );
         return 1;
      } else {
         return fail(var0, "Только игроком: точка ставится там, где ты стоишь.");
      }
   }

   private static int pointRemove(CommandSourceStack var0, String var1) {
      synchronized (FLPVWeedDealer.class) {
         if (st().points.remove(var1) == null) {
            return fail(var0, "Нет точки " + var1);
         }

         save();
      }

      if (var1.equals(st().active)) {
         leave(var0.getServer());
      }

      var0.sendSuccess(() -> Component.literal("§aТочка §f" + var1 + " §aудалена."), true);
      return 1;
   }

   private static int pointList(CommandSourceStack var0) {
      Map<String, FLPVWeedDealer.Point> var1 = st().points;
      if (var1.isEmpty()) {
         return fail(var0, "Точек нет: /fp weeddealer point add <id>");
      } else {
         StringBuilder var2 = new StringBuilder("§6Точки торговца (" + var1.size() + "):");
         var1.forEach(
            (var1x, var2x) -> var2.append("\n§f")
               .append(var1x)
               .append(" §7")
               .append(Math.round(var2x.x))
               .append(' ')
               .append(Math.round(var2x.y))
               .append(' ')
               .append(Math.round(var2x.z))
               .append(" ")
               .append(cellCode(var2x.x, var2x.z))
               .append(var1x.equals(st().active) ? " §a← сейчас здесь" : "")
         );
         var0.sendSuccess(() -> Component.literal(var2.toString()), false);
         return var1.size();
      }
   }

   private static int spawn(CommandSourceStack var0, String var1) {
      if (st().points.isEmpty()) {
         return fail(var0, "Точек нет: /fp weeddealer point add <id>");
      } else if (var1 != null && !st().points.containsKey(var1)) {
         return fail(var0, "Нет точки " + var1);
      } else {
         String var2 = arrive(var0.getServer(), var1);
         if ("~loading".equals(var2)) {
            return fail(var0, "Чанк точки грузится: торговец встанет сам через пару секунд.");
         } else if (var2 == null) {
            return fail(var0, "Не удалось поставить торговца (мир точки не найден).");
         } else {
            var0.sendSuccess(() -> Component.literal("§aТорговец стоит на точке §f" + var2 + "§a, уйдёт через " + in(st().leaveAt)), true);
            return 1;
         }
      }
   }

   private static int status(CommandSourceStack var0) {
      FLPVWeedDealer.FileState var1 = st();
      String var2 = present()
         ? "§aТорговец стоит на §f"
            + var1.active
            + " §a("
            + cellCode(var1.points.get(var1.active).x, var1.points.get(var1.active).z)
            + "), уйдёт через "
            + in(var1.leaveAt)
         : "§7Торговца нет. Придёт через " + in(var1.nextAt) + (var1.points.isEmpty() ? " §c(нет точек)" : "");
      var0.sendSuccess(() -> Component.literal(var2), false);
      return 1;
   }

   private static final class FileState {
      Map<String, FLPVWeedDealer.Point> points = new LinkedHashMap<>();
      long nextAt;
      long leaveAt;
      String active = "";
      String last = "";
      String entity = "";
      String pending = "";
   }

   private record Good(Supplier<Item> item, int price) {
   }

   public static final class Point {
      String dim = "minecraft:overworld";
      double x;
      double y;
      double z;
      float yaw;
   }
}
