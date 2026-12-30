package com.flpv.haul;

import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.economy.FLPVMaterials;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVLoaderJob {
   private static FLPVLoaderJob.Config config;
   static long clockShift;
   private static final Map<Integer, Long> CARRIED_SINCE = new HashMap<>();
   public static final long RESPAWN_MS = 5000L;
   private static final Map<String, Long> NEXT_AT = new HashMap<>();
   private static final Map<UUID, FLPVTeam> SENT_SIDE = new HashMap<>();

   private FLPVLoaderJob() {
   }

   private static long now() {
      return System.currentTimeMillis() + clockShift;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("loader.json");
   }

   public static synchronized FLPVLoaderJob.Config config() {
      if (config == null) {
         FLPVLoaderJob.Config var0 = FLPVJson.read(file(), FLPVLoaderJob.Config.class);
         config = var0 == null ? new FLPVLoaderJob.Config() : var0;
         if (config.version < 2) {
            if (config.dollars == 1) {
               config.dollars = 2;
            }

            config.version = 2;
            FLPVJson.write(file(), config, true);
         }

         if (config.routes == null) {
            config.routes = new HashMap<>();
         }

         if (config.hours == null) {
            config.hours = new HashMap<>();
         }
      }

      return config;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), config(), true);
   }

   public static synchronized void resetForTests() {
      config = new FLPVLoaderJob.Config();
      clockShift = 0L;
      CARRIED_SINCE.clear();
      NEXT_AT.clear();
   }

   public static synchronized void shiftClockForTests(long var0) {
      clockShift += var0;
   }

   private static String key(FLPVTeam var0) {
      return var0 == FLPVTeam.RED ? "red" : (var0 == FLPVTeam.BLUE ? "blue" : null);
   }

   public static boolean isWork(FLPVCrateEntity var0) {
      return var0 != null && var0.workSide != null && !var0.workSide.isEmpty();
   }

   public static synchronized void setPoint(FLPVTeam var0, boolean var1, ServerLevel var2, Vec3 var3) {
      String var4 = key(var0);
      if (var4 == null) {
         throw new IllegalArgumentException("side " + var0);
      } else {
         FLPVLoaderJob.Route var5 = config().routes.computeIfAbsent(var4, var0x -> new FLPVLoaderJob.Route());
         if (var1) {
            var5.pile = new FLPVLoaderJob.Point(var2, var3);
         } else {
            var5.drop = new FLPVLoaderJob.Point(var2, var3);
         }

         save();
         SENT_SIDE.clear();
      }
   }

   public static synchronized void removeRoute(FLPVTeam var0) {
      config().routes.remove(key(var0));
      save();
      SENT_SIDE.clear();
   }

   public static synchronized List<FLPVLoaderJob.DropBox> dropsFor(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      SENT_SIDE.put(var0.getUUID(), var1);
      ArrayList var2 = new ArrayList();
      double var3 = config().dropRadius;

      for (Entry var6 : config().routes.entrySet()) {
         FLPVLoaderJob.Point var7 = var6.getValue() == null ? null : ((FLPVLoaderJob.Route)var6.getValue()).drop;
         if (var7 != null && (var1 == FLPVTeam.ADM || var1 == FLPVTeam.parse((String)var6.getKey()))) {
            var2.add(new FLPVLoaderJob.DropBox(var7.dim, var7.x - var3, var7.z - var3, var7.x + var3, var7.z + var3, (int)Math.floor(var7.y + 0.01)));
         }
      }

      return var2;
   }

   public static synchronized long nextSpawnIn(FLPVTeam var0) {
      Long var1 = NEXT_AT.get(key(var0));
      return var1 == null ? 0L : Math.max(0L, var1 - now());
   }

   private static synchronized void gone(FLPVCrateEntity var0) {
      CARRIED_SINCE.remove(var0.getId());
      if (var0.workSide != null) {
         NEXT_AT.put(var0.workSide, now() + 5000L);
      }

      var0.discard();
   }

   public static synchronized FLPVLoaderJob.Route route(FLPVTeam var0) {
      String var1 = key(var0);
      return var1 == null ? null : config().routes.get(var1);
   }

   private static ServerLevel levelOf(MinecraftServer var0, FLPVLoaderJob.Point var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1.dim);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   public static synchronized int used(UUID var0) {
      long[] var1 = config().hours.get(var0.toString());
      return var1 != null && now() - var1[0] < 3600000L ? (int)var1[1] : 0;
   }

   public static synchronized int waitSeconds(UUID var0) {
      long[] var1 = config().hours.get(var0.toString());
      if (var1 != null && var1.length >= 3) {
         long var2 = var1[2] + config().minSecondsBetween * 1000L - now();
         return var2 <= 0L ? 0 : (int)((var2 + 999L) / 1000L);
      } else {
         return 0;
      }
   }

   private static synchronized int minutesLeft(UUID var0) {
      long[] var1 = config().hours.get(var0.toString());
      return var1 == null ? 0 : (int)Math.max(1L, (var1[0] + 3600000L - now() + 59999L) / 60000L);
   }

   private static synchronized void count(UUID var0) {
      long var1 = now();
      long[] var3 = config().hours.get(var0.toString());
      if (var3 == null || var3.length < 3 || var1 - var3[0] >= 3600000L) {
         var3 = new long[]{var1, 0L, 0L};
      }

      var3[1]++;
      var3[2] = var1;
      config().hours.put(var0.toString(), var3);
      config().hours.values().removeIf(var2 -> var2 == null || var2.length < 3 || var1 - var2[0] >= 3600000L);
      save();
   }

   public static boolean onUse(ServerPlayer var0, FLPVCrateEntity var1) {
      if (!isWork(var1)) {
         return false;
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (var2 != FLPVTeam.parse(var1.workSide) && var2 != FLPVTeam.ADM) {
            var0.displayClientMessage(Component.literal("§c[Грузчик] Это ящики другой стороны."), true);
            return true;
         } else {
            return false;
         }
      }
   }

   public static boolean onPut(ServerPlayer var0, FLPVCrateEntity var1) {
      if (!isWork(var1)) {
         return false;
      } else {
         if (!deliver(var0, var1)) {
            var0.displayClientMessage(Component.literal("§e[Грузчик] Ящик вернулся на склад: положить его нужно в зелёной зоне сдачи."), true);
            gone(var1);
         }

         return true;
      }
   }

   private static boolean atDrop(FLPVCrateEntity var0, Vec3 var1) {
      FLPVLoaderJob.Route var2 = config().routes.get(var0.workSide);
      if (var2 != null && var2.drop != null && var0.level().dimension().location().toString().equals(var2.drop.dim)) {
         double var3 = var1.x - var2.drop.x;
         double var5 = var1.z - var2.drop.z;
         double var7 = config().dropRadius;
         return var3 * var3 + var5 * var5 <= var7 * var7 && Math.abs(var1.y - var2.drop.y) <= 3.0;
      } else {
         return false;
      }
   }

   public static boolean deliver(ServerPlayer var0, FLPVCrateEntity var1) {
      if (!atDrop(var1, var0.position()) && !atDrop(var1, var1.position())) {
         return false;
      } else {
         gone(var1);
         ServerLevel var2 = var0.serverLevel();
         var2.sendParticles(ParticleTypes.HAPPY_VILLAGER, var0.getX(), var0.getY() + 1.0, var0.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
         FLPVLoaderJob.Config var3 = config();
         UUID var4 = var0.getUUID();
         int var5 = waitSeconds(var4);
         if (used(var4) >= var3.hourlyCap) {
            var0.displayClientMessage(Component.literal("§c[Грузчик] Лимит за час: " + var3.hourlyCap + " ящиков. Новый час через " + minutesLeft(var4) + " мин."), true);
            return true;
         } else if (var5 > 0) {
            var0.displayClientMessage(Component.literal("§c[Грузчик] Слишком быстро: ящик принят без оплаты (не чаще раза в " + var3.minSecondsBetween + " с)."), true);
            return true;
         } else {
            count(var4);
            FLPVPromotion.addSide(var0, 34);
            FLPVJobUnits.task(var0, FLPVJobUnits.Job.LOADER, 1);
            int var6 = (int)FLPVJobIncome.scale(var4, "loader-mat", Math.max(0, var3.materials));
            int var7 = (int)FLPVJobIncome.scale(var4, "loader$", Math.max(0, var3.dollars));
            int var8 = FLPVMaterials.add(var0, var6);
            FLPVUserDataManager.UserData var9 = FLPVUserDataManager.getUserData(var4, var0.getGameProfile().getName());
            if (var9 != null && var7 > 0) {
               FLPVBank.note(var0.getGameProfile().getName(), "Грузчик");
               var9.dollars = (int)Math.min(2147483647L, (long)var9.dollars + var7);
               FLPVUserDataManager.saveUserData(var4, var9);
               FLPVPromotion.addEarnings(var4, var7);
            }

            FLPVUserDataManager.triggerSync(var0);
            FLPVMaterials.sync(var0);
            var2.playSound(null, var0.getX(), var0.getY(), var0.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.8F, 1.1F);
            int var10 = used(var4);
            var0.displayClientMessage(Component.literal("§a[Грузчик] +" + var7 + " $. Ящиков за час: " + var10 + "/" + var3.hourlyCap), true);
            if (var10 == 1 || var10 % 25 == 0) {
               FLPVActionLog.log(var0.getGameProfile().getName(), "Грузчик", "занёс ящик", "ящиков за час " + var10 + "/" + var3.hourlyCap);
            }

            return true;
         }
      }
   }

   private static boolean anyOut(String var0) {
      for (FLPVCrateEntity var2 : FLPVHaul.crates()) {
         if (!var2.isRemoved() && var0.equals(var2.workSide)) {
            return true;
         }
      }

      return false;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         int var2 = var1.getTickCount();
         FLPVLoaderJob.Config var3 = config();
         if (!var3.routes.isEmpty()) {
            if (var2 % 20 == 0) {
               for (FLPVCrateEntity var5 : new ArrayList<>(FLPVHaul.crates())) {
                  if (!var5.isRemoved() && isWork(var5) && var5.getCarrierId() >= 0 && var5.level().getEntity(var5.getCarrierId()) instanceof ServerPlayer var6
                     )
                   {
                     CARRIED_SINCE.putIfAbsent(var5.getId(), now());
                     hint(var6, var5);
                  }
               }

               for (ServerPlayer var17 : var1.getPlayerList().getPlayers()) {
                  FLPVTeam var19;
                  synchronized (FLPVLoaderJob.class) {
                     var19 = SENT_SIDE.get(var17.getUUID());
                  }

                  if (var19 != FLPVTeams.teamOf(var17)) {
                     FLPVCrateZone.syncTo(var17);
                  }
               }

               for (Entry var18 : new ArrayList<>(var3.routes.entrySet())) {
                  FLPVLoaderJob.Route var20 = (FLPVLoaderJob.Route)var18.getValue();
                  if (var20 != null && var20.pile != null) {
                     ServerLevel var22 = levelOf(var1, var20.pile);
                     if (var22 != null && var22.isLoaded(BlockPos.containing(var20.pile.vec()))) {
                        Vec3 var8 = var20.pile.vec();

                        for (FLPVCrateEntity var10 : new ArrayList<>(FLPVHaul.crates())) {
                           if (!var10.isRemoved()
                              && var10.level() == var22
                              && ((String)var18.getKey()).equals(var10.workSide)
                              && var10.getCarrierId() < 0
                              && var10.position().distanceToSqr(var8) > 4.0) {
                              gone(var10);
                           }
                        }

                        long var23;
                        synchronized (FLPVLoaderJob.class) {
                           var23 = NEXT_AT.getOrDefault(var18.getKey(), 0L);
                        }

                        if (!anyOut((String)var18.getKey()) && now() >= var23) {
                           FLPVCrateEntity var24 = FLPVHaul.spawn(var22, var8, 1, 0, FLPVTeam.parse((String)var18.getKey()), false, false);
                           if (var24 != null) {
                              var24.setWorkSide((String)var18.getKey());
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void hint(ServerPlayer var0, FLPVCrateEntity var1) {
      FLPVLoaderJob.Route var2 = config().routes.get(var1.workSide);
      if (var2 != null && var2.drop != null) {
         int var3 = (int)Math.round(Math.sqrt(Math.pow(var0.getX() - var2.drop.x, 2.0) + Math.pow(var0.getZ() - var2.drop.z, 2.0)));
         var0.displayClientMessage(
            Component.literal(
               var3 <= config().dropRadius
                  ? "§a[Грузчик] Ты в зоне сдачи: зажми Shift + ПКМ, чтобы положить ящик."
                  : "§e[Грузчик] Неси ящик в зону сдачи (зелёный круг) и положи его там: " + var3 + " м"
            ),
            true
         );
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("loader").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("side", StringArgumentType.word())
                           .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1))
                           .then(
                              Commands.literal("pile")
                                 .executes(var0x -> set((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), true))
                           ))
                        .then(
                           Commands.literal("drop")
                              .executes(var0x -> set((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), false))
                        ))
                     .then(
                        Commands.literal("remove")
                           .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side")))
                     )
               ))
            .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource())))
      );
   }

   private static FLPVTeam side(String var0) {
      FLPVTeam var1 = FLPVTeam.parse(var0);
      return var1 != FLPVTeam.RED && var1 != FLPVTeam.BLUE ? null : var1;
   }

   private static int set(CommandSourceStack var0, String var1, boolean var2) {
      FLPVTeam var3 = side(var1);
      if (var3 == null) {
         var0.sendFailure(Component.literal("§c[Грузчик] Сторона: red или blue."));
         return 0;
      } else if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("§c[Грузчик] Только в игре: точка ставится на ваши координаты."));
         return 0;
      } else {
         ServerPlayer var4 = var0.getPlayer();
         setPoint(var3, var2, var4.serverLevel(), var4.position());
         FLPVLoaderJob.Route var5 = route(var3);
         String var6 = (var2 ? "Склад (откуда брать)" : "Точка сдачи") + " для " + var3.label() + " поставлена.";
         if (var5.pile != null && var5.drop != null) {
            double var7 = Math.sqrt(Math.pow(var5.pile.x - var5.drop.x, 2.0) + Math.pow(var5.pile.z - var5.drop.z, 2.0));
            var6 = var6
               + " Расстояние "
               + Math.round(var7)
               + " м"
               + (var7 < 35.0 ? " — §eмало: советую около 40 м (тогда за час не выйдет больше 200 и без лимита)" : "")
               + "§a.";
         }

         String var9 = var6;
         var0.sendSuccess(() -> Component.literal("§a[Грузчик] " + var9), true);
         return 1;
      }
   }

   private static int remove(CommandSourceStack var0, String var1) {
      FLPVTeam var2 = side(var1);
      if (var2 != null && route(var2) != null) {
         removeRoute(var2);

         for (FLPVCrateEntity var4 : new ArrayList<>(FLPVHaul.crates())) {
            if (key(var2).equals(var4.workSide)) {
               var4.discard();
            }
         }

         var0.sendSuccess(() -> Component.literal("§a[Грузчик] Точки " + var2.label() + " убраны."), true);
         return 1;
      } else {
         var0.sendFailure(Component.literal("§c[Грузчик] Для этой стороны точек нет."));
         return 0;
      }
   }

   private static int list(CommandSourceStack var0) {
      FLPVLoaderJob.Config var1 = config();
      StringBuilder var2 = new StringBuilder(
         "§e[Грузчик] +" + var1.dollars + " $ за ящик, не чаще раза в " + var1.minSecondsBetween + " с, до " + var1.hourlyCap + " в час."
      );

      for (String var4 : List.of("red", "blue")) {
         FLPVLoaderJob.Route var5 = var1.routes.get(var4);
         var2.append("\n§7").append(var4).append(": ");
         if (var5 == null) {
            var2.append("нет");
         } else {
            var2.append("склад ")
               .append(var5.pile == null ? "—" : Math.round(var5.pile.x) + " " + Math.round(var5.pile.y) + " " + Math.round(var5.pile.z))
               .append(", сдача ")
               .append(var5.drop == null ? "—" : Math.round(var5.drop.x) + " " + Math.round(var5.drop.y) + " " + Math.round(var5.drop.z));
         }
      }

      String var6 = var2.toString();
      var0.sendSuccess(() -> Component.literal(var6), false);
      return 1;
   }

   public static final class Config {
      public int version = 1;
      public int dollars = 1;
      public int materials = 1;
      public int hourlyCap = 200;
      public int minSecondsBetween = 18;
      public double dropRadius = 2.5;
      public Map<String, FLPVLoaderJob.Route> routes = new HashMap<>();
      public Map<String, long[]> hours = new HashMap<>();
   }

   public record DropBox(String dim, double minX, double minZ, double maxX, double maxZ, int floorY) {
   }

   public static final class Point {
      public String dim = "minecraft:overworld";
      public double x;
      public double y;
      public double z;

      Point() {
      }

      Point(ServerLevel var1, Vec3 var2) {
         this.dim = var1.dimension().location().toString();
         this.x = var2.x;
         this.y = var2.y;
         this.z = var2.z;
      }

      Vec3 vec() {
         return new Vec3(this.x, this.y, this.z);
      }
   }

   public static final class Route {
      public FLPVLoaderJob.Point pile;
      public FLPVLoaderJob.Point drop;
   }
}
