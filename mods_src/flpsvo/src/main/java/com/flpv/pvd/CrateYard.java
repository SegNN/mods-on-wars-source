package com.flpv.pvd;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.economy.FLPVShiftModes;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVEntities;
import com.flpv.haul.FLPVHaul;
import com.flpv.haul.FLPVLoaderJob;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class CrateYard {
   public static final String APP = "yard";
   public static final int S_NORM = 1;
   public static final int S_YARD = 2;
   public static final int S_CRATE = 3;
   public static final int CAPACITY = 120;
   public static final int LOW = 20;
   public static final double WANTED_PAY = 1.15;
   public static final double RADIUS = 6.0;
   private static final long MAKER_MS = 120000L;
   private static final long LYING_MS = 600000L;
   private static final int ARRIVED_DOLLARS = 15;
   private static final UUID NOBODY = new UUID(0L, 0L);
   private static CrateYard.Store store;
   private static boolean dirty;
   private static final Map<UUID, Object[]> TOLD = new HashMap<>();
   private static int ticks;
   private static int failedAt;

   private CrateYard() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("crateyard.json");
   }

   private static synchronized CrateYard.Store store() {
      if (store == null) {
         store = FLPVJson.read(file(), CrateYard.Store.class);
         if (store == null) {
            store = new CrateYard.Store();
         }

         if (store.places == null) {
            store.places = new HashMap<>();
         }

         if (store.npc == null) {
            store.npc = new HashMap<>();
         }

         if (store.crates == null) {
            store.crates = new HashMap<>();
         }

         if (store.owed == null) {
            store.owed = new LinkedHashMap<>();
         }
      }

      return store;
   }

   private static synchronized void save() {
      if (store != null && dirty) {
         dirty = false;
         FLPVJson.write(file(), store, true);
      }
   }

   private static boolean ours(String var0) {
      return PvdOwner.valid(var0);
   }

   private static String ownerOf(FLPVCrateEntity var0) {
      return var0.yard.isEmpty() ? var0.getSide().configName() : var0.yard;
   }

   private static List<UUID> crates(String var0, PvdCargo var1) {
      return store().crates.computeIfAbsent(var0 + "." + var1.name(), var0x -> new ArrayList<>());
   }

   public static synchronized int stock(String var0, PvdCargo var1) {
      return ours(var0) && var1 != null ? crates(var0, var1).size() : 0;
   }

   public static boolean wanted(String var0, PvdCargo var1) {
      return ours(var0) && stock(var0, var1) < 20;
   }

   public static boolean full(String var0, PvdCargo var1) {
      return stock(var0, var1) >= 120;
   }

   public static synchronized void add(String var0, PvdCargo var1, UUID var2) {
      if (ours(var0) && var1 != null) {
         crates(var0, var1).add(var2 == null ? NOBODY : var2);
         dirty = true;
      }
   }

   public static synchronized List<UUID> take(String var0, PvdCargo var1, int var2) {
      ArrayList var3 = new ArrayList();
      if (ours(var0) && var1 != null && var2 > 0) {
         List var4 = crates(var0, var1);
         List var5 = var4.subList(0, Math.min(var2, var4.size()));
         var3.addAll(var5);
         var5.clear();
         if (!var3.isEmpty()) {
            dirty = true;
         }

         return var3;
      } else {
         return var3;
      }
   }

   public static synchronized void reset() {
      store().crates.clear();
      store().owed.clear();
      dirty = true;
      save();
   }

   private static synchronized CrateYard.Place place(String var0) {
      if (!ours(var0)) {
         return null;
      } else {
         CrateYard.Place var1 = store().places.get(var0);
         if (var1 == null) {
            var1 = store().npc.get(var0);
         }

         if (var1 != null) {
            return var1;
         } else if (PvdOwner.org(var0) != null) {
            return null;
         } else {
            FLPVLoaderJob.Route var2 = FLPVLoaderJob.route(FLPVTeam.parse(var0));
            if (var2 != null && var2.drop != null) {
               var1 = new CrateYard.Place();
               var1.dim = var2.drop.dim;
               var1.x = var2.drop.x;
               var1.y = var2.drop.y;
               var1.z = var2.drop.z;
               return var1;
            } else {
               return null;
            }
         }
      }
   }

   public static Vec3 at(String var0) {
      CrateYard.Place var1 = place(var0);
      return var1 == null ? null : new Vec3(var1.x, var1.y, var1.z);
   }

   private static synchronized void findTruckers(MinecraftServer var0) {
      for (ServerLevel var2 : var0.getAllLevels()) {
         for (FLPVDummyEntity var4 : var2.getEntities(FLPVEntities.DUMMY_ENTITY.get(), FLPVDummyEntity::isTrucker)) {
            String var5 = var4.pmcOrg().isEmpty() ? FLPVTeam.byId(var4.getFactionId()).configName() : "pmc:" + var4.pmcOrg();
            if (ours(var5)) {
               String var6 = var2.dimension().location().toString();
               CrateYard.Place var7 = store().npc.get(var5);
               if (var7 == null
                  || !var7.dim.equals(var6)
                  || !(Math.abs(var7.x - var4.getX()) + Math.abs(var7.y - var4.getY()) + Math.abs(var7.z - var4.getZ()) < 1.0)) {
                  var7 = new CrateYard.Place();
                  var7.dim = var6;
                  var7.x = var4.getX();
                  var7.y = var4.getY();
                  var7.z = var4.getZ();
                  store().npc.put(var5, var7);
                  dirty = true;
               }
            }
         }
      }
   }

   public static boolean give(ServerPlayer var0, PvdCargo var1) {
      String var2 = PvdOwner.of(var0);
      if (var1 != null && ours(var2) && at(var2) != null) {
         ServerLevel var3 = var0.serverLevel();
         FLPVCrateEntity var4 = new FLPVCrateEntity((EntityType<? extends FLPVCrateEntity>)FLPVEntities.CRATE.get(), var3);
         var4.setPos(var0.getX(), var0.getY() + 0.2, var0.getZ());
         var4.setYRot(var0.getYRot());
         var4.setup(2, 0, FLPVTeams.teamOf(var0), false, false);
         var4.setCargo(var1);
         var4.yard = var2;
         var4.maker = var0.getUUID();
         var4.makerName = var0.getGameProfile().getName();
         var4.madeMs = System.currentTimeMillis();
         var4.lastHandler = var4.makerName;
         if (FLPVHaul.carriedBy(var0) == null && !var0.isPassenger()) {
            var4.setCarrierId(var0.getId());
         }

         var3.addFreshEntity(var4);
         var3.playSound(null, var0.getX(), var0.getY(), var0.getZ(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.0F, 0.8F);
         var0.sendSystemMessage(Component.literal("§a[Станок] §f" + var1.crate + " готов. Отнеси его на склад завода: там доплатят."));
         FLPVActionLog.log(var4.makerName, "Склад ящиков", "собрал ящик", var1.crate);
         return true;
      } else {
         return false;
      }
   }

   public static boolean mayTake(ServerPlayer var0, FLPVCrateEntity var1) {
      if (!PvdOwner.of(var0).equals(ownerOf(var1))) {
         var0.displayClientMessage(Component.literal("§c[Склад] Это ящик другой стороны."), true);
         return false;
      } else {
         long var2 = var1.madeMs + 120000L - System.currentTimeMillis();
         if (var2 > 0L && var1.maker != null && !var1.maker.equals(var0.getUUID())) {
            var0.displayClientMessage(Component.literal("§e[Склад] Ящик собрал " + var1.makerName + ": взять его можно через " + (var2 + 999L) / 1000L + " с."), true);
            return false;
         } else {
            return true;
         }
      }
   }

   public static void lost(FLPVCrateEntity var0, String var1) {
      MinecraftServer var2 = var0.level().getServer();
      ServerPlayer var3 = var2 != null && var0.maker != null ? var2.getPlayerList().getPlayer(var0.maker) : null;
      if (var3 != null) {
         var3.sendSystemMessage(Component.literal("§c[Склад] " + var0.cargo().crate + " уничтожен: " + var1 + "."));
      }
   }

   private static void handOver(ServerPlayer var0, FLPVCrateEntity var1) {
      PvdCargo var2 = var1.cargo();
      String var3 = ownerOf(var1);
      int var4 = FLPVFactoryPlant.payCrate(var0, wanted(var3, var2) ? 1.15 : 1.0);
      var1.discard();
      add(var3, var2, var1.maker);
      ServerLevel var5 = var0.serverLevel();
      var5.playSound(null, var0.getX(), var0.getY(), var0.getZ(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.0F, 0.7F);
      var0.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.0F);
      int var6 = stock(var3, var2);
      var0.sendSystemMessage(Component.literal("§a[Склад] §f" + var2.crate + " сдан: §e+" + var4 + " $§f. На складе " + var6 + " из 120."));
      FLPVJobUnits.task(var0, FLPVJobUnits.Job.BASE, 1);
      FLPVActionLog.log(var0.getGameProfile().getName(), "Склад ящиков", "сдал ящик", var2.crate + ", +" + var4 + " $, на складе " + var6);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 5 == 0) {
         MinecraftServer var1 = var0.getServer();

         try {
            tick(var1, System.currentTimeMillis());
         } catch (Throwable var3) {
            if (ticks - failedAt > 1200 || failedAt == 0) {
               FLPV.LOGGER.error("Crate yard tick failed", var3);
            }

            failedAt = ticks;
         }
      }
   }

   private static void tick(MinecraftServer var0, long var1) {
      boolean var3 = ticks % 20 == 0;
      HashMap var4 = var3 ? new HashMap() : null;
      HashMap var5 = var3 ? new HashMap() : null;

      for (FLPVCrateEntity var7 : FLPVHaul.crates()) {
         PvdCargo var8 = var7.cargo();
         if (var8 != null && !var7.isRemoved() && var7.level() instanceof ServerLevel var9) {
            if (var7.getCarrierId() >= 0) {
               var7.downMs = 0L;
               if (var9.getEntity(var7.getCarrierId()) instanceof ServerPlayer var14) {
                  if (inside(var14, ownerOf(var7))) {
                     handOver(var14, var7);
                  } else if (var3) {
                     var4.put(var14.getUUID(), var7);
                  }
               }
            } else {
               if (var7.downMs == 0L) {
                  var7.downMs = var1;
               }

               if (var1 - var7.downMs >= 600000L) {
                  add(ownerOf(var7), var8, var7.maker);
                  var7.discard();
                  ServerPlayer var15 = var7.maker == null ? null : var0.getPlayerList().getPlayer(var7.maker);
                  if (var15 != null) {
                     var15.sendSystemMessage(Component.literal("§e[Склад] " + var8.crate + " лежал 10 минут: его забрали на склад без оплаты."));
                  }
               } else if (var3 && var7.maker != null) {
                  var5.put(var7.maker, var7);
               }
            }
         }
      }

      if (var3) {
         if (ticks % 600 == 0 || ticks == 100) {
            findTruckers(var0);
         }

         for (ServerPlayer var13 : var0.getPlayerList().getPlayers()) {
            if (FLPVAuthStorage.isAuthenticated(var13.getUUID())) {
               tell(var13, (FLPVCrateEntity)var4.get(var13.getUUID()), (FLPVCrateEntity)var5.get(var13.getUUID()), var1);
               payOwed(var13);
            }
         }

         if (ticks % 200 == 0) {
            save();
         }
      }
   }

   private static boolean inside(ServerPlayer var0, String var1) {
      if (!PvdOwner.of(var0).equals(var1)) {
         return false;
      } else {
         CrateYard.Place var2 = place(var1);
         if (var2 != null && !(Math.abs(var0.getY() - var2.y) > 6.0) && var0.level().dimension().location().toString().equals(var2.dim)) {
            double var3 = var0.getX() - var2.x;
            double var5 = var0.getZ() - var2.z;
            return var3 * var3 + var5 * var5 <= 36.0;
         } else {
            return false;
         }
      }
   }

   public static void sendNorm(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      if (var1 != null) {
         Object[] var2 = TOLD.computeIfAbsent(var0.getUUID(), var0x -> new Object[3]);
         int var3 = FLPVShiftModes.clamp(var1.machineMode);
         int var4 = var1.machineShifts;
         Integer var5 = var3 << 8 | var4 & 0xFF;
         if (!var5.equals(var2[0])) {
            var2[0] = var5;
            FLPVApps.send(var0, "yard", 1, var2x -> {
               var2x.writeByte(var3);
               var2x.writeVarInt(var4);
               var2x.writeVarInt(FLPVShiftModes.quota(var3));
            });
         }
      }
   }

   private static void tell(ServerPlayer var0, FLPVCrateEntity var1, FLPVCrateEntity var2, long var3) {
      sendNorm(var0);
      Object[] var5 = TOLD.computeIfAbsent(var0.getUUID(), var0x -> new Object[3]);
      String var6 = PvdOwner.of(var0);
      CrateYard.Place var7 = place(var6);
      int var8 = stock(var6, PvdCargo.AMMO);
      int var9 = stock(var6, PvdCargo.SUPPLY);
      String var10 = var7 == null ? "" : var7.dim + "|" + var7.x + "|" + var7.y + "|" + var7.z + "|" + var8 + "|" + var9;
      if (!var10.equals(var5[1])) {
         var5[1] = var10;
         FLPVApps.send(var0, "yard", 2, var3x -> {
            var3x.writeBoolean(var7 != null);
            if (var7 != null) {
               var3x.writeUtf(var7.dim, 80);
               var3x.writeDouble(var7.x);
               var3x.writeDouble(var7.y);
               var3x.writeDouble(var7.z);
               var3x.writeVarInt(var8);
               var3x.writeVarInt(var9);
               var3x.writeVarInt(120);
            }
         });
      }

      FLPVCrateEntity var11 = var1 != null ? var1 : var2;
      if (var11 != null && var11.level() != var0.level()) {
         var11 = null;
      }

      FLPVCrateEntity var12 = var11;
      Object var13 = var12 == null ? "" : (var1 != null ? "h" + var12.cargo().ordinal() : var12.blockPosition().asLong());
      if (!var13.equals(var5[2])) {
         if (var5[2] == null && var12 == null) {
            var5[2] = var13;
         } else {
            var5[2] = var13;
            FLPVApps.send(var0, "yard", 3, var4 -> {
               var4.writeByte(var12 == null ? 0 : (var1 != null ? 1 : 2));
               if (var12 != null) {
                  var4.writeByte(var12.cargo().ordinal());
                  var4.writeDouble(var12.getX());
                  var4.writeDouble(var12.getY());
                  var4.writeDouble(var12.getZ());
                  var4.writeVarInt((int)Math.max(0L, (var12.downMs == 0L ? 600000L : var12.downMs + 600000L - var3) / 1000L));
               }
            });
         }
      }
   }

   public static void arrived(MinecraftServer var0, List<UUID> var1, PvdCargo var2, String var3) {
      LinkedHashMap<UUID, Integer> var4 = new LinkedHashMap<>();

      for (UUID var6 : var1) {
         if (var6 != null && !NOBODY.equals(var6)) {
            var4.merge(var6, 1, Integer::sum);
         }
      }

      synchronized (CrateYard.class) {
         for (Entry<UUID, Integer> var7 : var4.entrySet()) {
            CrateYard.Owed var8 = store().owed.computeIfAbsent(var7.getKey(), var0x -> new CrateYard.Owed());
            var8.crates = var8.crates + var7.getValue();
            var8.base = var3 == null ? "" : var3;
            dirty = true;
         }
      }

      for (UUID var14 : var4.keySet()) {
         ServerPlayer var15 = var0.getPlayerList().getPlayer(var14);
         if (var15 != null && FLPVAuthStorage.isAuthenticated(var14)) {
            payOwed(var15);
         }
      }
   }

   private static void payOwed(ServerPlayer var0) {
      String var1 = var0.getGameProfile().getName();
      CrateYard.Owed var2;
      synchronized (CrateYard.class) {
         if (!store().owed.containsKey(var0.getUUID()) || FLPVUserDataManager.isProfileSyncPending(var1)) {
            return;
         }

         FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var0.getUUID(), var1);
         if (var4 == null) {
            return;
         }

         var2 = store().owed.remove(var0.getUUID());
         dirty = true;
         int var5 = var2.crates * 15;
         FLPVBank.note(var1, "Ящик доехал до ПВД");
         var4.dollars = (int)Math.min(2147483647L, (long)var4.dollars + var5);
         FLPVUserDataManager.saveUserData(var0.getUUID(), var4);
         save();
      }

      FLPVUserDataManager.triggerSync(var0);
      String var8 = var2.base.isEmpty() ? "ПВД" : "ПВД «" + var2.base + "»";
      var0.sendSystemMessage(
         Component.literal(
            (var2.crates == 1 ? "§a[Склад] §fТвой ящик доехал до " + var8 : "§a[Склад] §fТвои ящики (" + var2.crates + ") доехали до " + var8)
               + ": §e+"
               + var2.crates * 15
               + " $"
         )
      );
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      TOLD.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      save();
      TOLD.clear();
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> side() {
      return PvdOwner.argument();
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("crateyard")
                        .requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        Commands.literal("here")
                           .then(side().executes(var0x -> move((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), true)))
                     ))
                  .then(
                     Commands.literal("clear")
                        .then(side().executes(var0x -> move((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), false)))
                  ))
               .then(
                  Commands.literal("add")
                     .then(
                        side()
                           .then(
                              Commands.argument("kind", StringArgumentType.word())
                                 .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("ammo", "supply"), var1))
                                 .then(
                                    Commands.argument("count", IntegerArgumentType.integer(1, 120))
                                       .executes(
                                          var0x -> put(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "side"),
                                             StringArgumentType.getString(var0x, "kind"),
                                             IntegerArgumentType.getInteger(var0x, "count")
                                          )
                                       )
                                 )
                           )
                     )
               ))
            .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource())))
      );
   }

   private static int move(CommandSourceStack var0, String var1, boolean var2) {
      String var3 = PvdOwner.parse(var1);
      if (!ours(var3) || var2 && !var0.isPlayer()) {
         var0.sendFailure(
            Component.literal(ours(var3) ? "§c[Склад] Только в игре: склад ставится на ваши координаты." : "§c[Склад] Чей склад: " + PvdOwner.words() + ".")
         );
         return 0;
      } else {
         synchronized (CrateYard.class) {
            if (var2) {
               Vec3 var5 = var0.getPosition();
               CrateYard.Place var6 = new CrateYard.Place();
               var6.dim = var0.getLevel().dimension().location().toString();
               var6.x = var5.x;
               var6.y = var5.y;
               var6.z = var5.z;
               store().places.put(var3, var6);
            } else {
               store().places.remove(var3);
            }

            dirty = true;
            save();
         }

         var0.sendSuccess(
            () -> Component.literal(
               "§a[Склад] " + PvdOwner.label(var3) + ": " + (var2 ? "склад ящиков поставлен здесь." : "склад ящиков снова у дальнобойщика.")
            ),
            true
         );
         return 1;
      }
   }

   private static int put(CommandSourceStack var0, String var1, String var2, int var3) {
      String var4 = PvdOwner.parse(var1);
      PvdCargo var5 = "ammo".equals(var2) ? PvdCargo.AMMO : ("supply".equals(var2) ? PvdCargo.SUPPLY : null);
      if (ours(var4) && var5 != null) {
         for (int var6 = 0; var6 < var3; var6++) {
            add(var4, var5, null);
         }

         var0.sendSuccess(
            () -> Component.literal("§a[Склад] " + PvdOwner.label(var4) + ": " + var5.title.toLowerCase(Locale.ROOT) + " " + stock(var4, var5) + " из 120."),
            true
         );
         return var3;
      } else {
         var0.sendFailure(Component.literal("§c[Склад] /fp crateyard add <чей> <ammo|supply> <штук>, чей: " + PvdOwner.words()));
         return 0;
      }
   }

   private static int list(CommandSourceStack var0) {
      StringBuilder var1 = new StringBuilder("§e[Склад] Склады ящиков:");

      for (String var3 : PvdOwner.all()) {
         CrateYard.Place var4 = place(var3);
         var1.append("\n§f")
            .append(PvdOwner.label(var3))
            .append("§7: ")
            .append(
               var4 == null
                  ? "нет места (поставьте дальнобойщика или /fp crateyard here)"
                  : Math.round(var4.x) + " " + Math.round(var4.y) + " " + Math.round(var4.z) + (store().places.containsKey(var3) ? " (поставлен рукой)" : "")
            );
         var1.append(", боеприпасы ").append(stock(var3, PvdCargo.AMMO)).append(", снабжение ").append(stock(var3, PvdCargo.SUPPLY));
      }

      String var5 = var1.toString();
      var0.sendSuccess(() -> Component.literal(var5), false);
      return 1;
   }

   private static final class Owed {
      int crates;
      String base = "";
   }

   private static final class Place {
      String dim;
      double x;
      double y;
      double z;
   }

   private static final class Store {
      int version = 1;
      Map<String, CrateYard.Place> places = new HashMap<>();
      Map<String, CrateYard.Place> npc = new HashMap<>();
      Map<String, List<UUID>> crates = new HashMap<>();
      Map<UUID, CrateYard.Owed> owed = new LinkedHashMap<>();
   }
}
