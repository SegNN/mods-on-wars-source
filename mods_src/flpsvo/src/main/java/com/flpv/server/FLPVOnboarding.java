package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.org.FLPVPmcZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.interaction.FLPVRecruiterVoice;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVOnboarding {
   private static final String FILE = "onboarding_pending.json";
   private static final double NEAR = 8.0;
   private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();
   private static volatile boolean loaded;
   private static final Set<UUID> RELEASE_ONCE = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();
   public static final String SEND_OFF_LINE = "Отправляю тебя на базу!";

   private FLPVOnboarding() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("onboarding_pending.json");
   }

   private static void ensureLoaded() {
      if (!loaded) {
         synchronized (PENDING) {
            if (!loaded) {
               try {
                  String[] var1 = FLPVJson.read(file(), String[].class);
                  if (var1 != null) {
                     for (String var5 : var1) {
                        try {
                           PENDING.add(UUID.fromString(var5));
                        } catch (IllegalArgumentException var8) {
                        }
                     }
                  }
               } catch (Throwable var9) {
                  FLPV.LOGGER.warn("Onboarding: cannot read {}: {}", "onboarding_pending.json", var9.toString());
               }

               loaded = true;
            }
         }
      }
   }

   private static void save() {
      ArrayList var0 = new ArrayList();

      for (UUID var2 : PENDING) {
         var0.add(var2.toString());
      }

      FLPVJson.write(file(), var0, true);
   }

   public static boolean isPending(UUID var0) {
      ensureLoaded();
      return var0 != null && PENDING.contains(var0);
   }

   public static void markPending(ServerPlayer var0) {
      ensureLoaded();
      if (PENDING.add(var0.getUUID())) {
         save();
      }
   }

   public static void clearPending(UUID var0) {
      ensureLoaded();
      if (var0 != null && PENDING.remove(var0)) {
         save();
      }
   }

   public static void resetForTests() {
      ensureLoaded();
      PENDING.clear();
      RELEASE_ONCE.clear();
      save();
   }

   public static boolean usesSpawnPoint(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      return var1 == FLPVTeam.NONE || var1 == FLPVTeam.ADM || isPending(var0.getUUID());
   }

   public static boolean confined(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return false;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return var1 == FLPVTeam.NONE
            || var1.isPlayable() && isPending(var0.getUUID())
            || FLPVWipeLaunch.waiting(var0.getUUID()) && FLPVWipeLaunch.beforeStart();
      }
   }

   static ServerLevel spawnLevel(MinecraftServer var0, FLPVSpawns.NewcomerSpawn var1) {
      ServerLevel var2 = null;

      try {
         var2 = var0.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var1.dimension())));
      } catch (Throwable var4) {
      }

      return var2 == null ? var0.overworld() : var2;
   }

   public static boolean nearSpawnPoint(ServerPlayer var0) {
      FLPVSpawns.NewcomerSpawn var1 = FLPVSpawns.getNewcomerSpawn();
      if (var1 == null) {
         return false;
      } else if (!var0.level().dimension().location().toString().equals(spawnLevel(var0.server, var1).dimension().location().toString())) {
         return false;
      } else {
         double var2 = var0.getX() - var1.x();
         double var4 = var0.getZ() - var1.z();
         return var2 * var2 + var4 * var4 <= 64.0 && Math.abs(var0.getY() - var1.y()) <= 2.0;
      }
   }

   public static boolean teleportToSpawn(ServerPlayer var0) {
      FLPVSpawns.NewcomerSpawn var1 = FLPVSpawns.getNewcomerSpawn();
      if (var1 == null) {
         return false;
      } else {
         ServerLevel var2 = spawnLevel(var0.server, var1);
         if (var0.isPassenger()) {
            var0.stopRiding();
         }

         Vec3 var3 = FLPVSpawnZone.spreadSpot(var2, var1, var0);
         var0.teleportTo(var2, var3.x, var3.y, var3.z, var1.yaw(), var1.pitch());
         var0.setDeltaMovement(0.0, 0.0, 0.0);
         var0.fallDistance = 0.0F;
         return true;
      }
   }

   public static void releaseAtSpawn(ServerPlayer var0) {
      boolean var1 = var0.isSpectator();
      if (!nearSpawnPoint(var0)) {
         teleportToSpawn(var0);
      }

      if (var0.gameMode.getGameModeForPlayer() != GameType.ADVENTURE) {
         var0.setGameMode(GameType.ADVENTURE);
      }

      var0.fallDistance = 0.0F;
      RELEASE_ONCE.remove(var0.getUUID());
      if (var1 && confined(var0)) {
         var0.sendSystemMessage(
            Component.literal(
               isPending(var0.getUUID())
                  ? "§e[Спавн] §fОформление не закончено: подойдите к вербовщику и нажмите на него (ПКМ) — он продолжит с того места, где вы остановились."
                  : "§e[Спавн] §fПодойдите к вербовщику (жёлтый «!») и нажмите на него (ПКМ), чтобы выбрать сторону и оформить документы."
            )
         );
      }
   }

   private static boolean spawnPointInZone(MinecraftServer var0) {
      FLPVSpawns.NewcomerSpawn var1 = FLPVSpawns.getNewcomerSpawn();
      return var1 != null && FLPVZones.hasSpawnZone() && FLPVSpawnZone.inZone(spawnLevel(var0, var1), var1.x(), var1.y() + 0.5, var1.z());
   }

   public static void noteArrival(ServerPlayer var0) {
      if (!var0.hasPermissions(2) && FLPVTeams.teamOf(var0) == FLPVTeam.ADM) {
         RELEASE_ONCE.add(var0.getUUID());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var0.isEndConquered()) {
         if (usesSpawnPoint(var1)) {
            if (FLPVAuthStorage.isAuthenticated(var1.getUUID())) {
               if (FLPVServerEvents.hasDeferredBase(var1.getUUID())) {
                  if (FLPVTeams.teamOf(var1) == FLPVTeam.ADM && !var1.hasPermissions(2)) {
                     RELEASE_ONCE.add(var1.getUUID());
                  }
               } else if (FLPVSpawns.getNewcomerSpawn() != null || !var1.hasPermissions(2)) {
                  if (FLPVSpawns.getNewcomerSpawn() != null) {
                     teleportToSpawn(var1);
                  }

                  if (var1.gameMode.getGameModeForPlayer() != GameType.ADVENTURE) {
                     var1.setGameMode(GameType.ADVENTURE);
                  }

                  RELEASE_ONCE.remove(var1.getUUID());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      RELEASE_ONCE.remove(var0.getEntity().getUUID());
      TOLD.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && var1.getTickCount() % 5 == 0) {
            boolean var2 = var1.getTickCount() % 10 == 0 && spawnPointInZone(var1);

            for (ServerPlayer var4 : var1.getPlayerList().getPlayers()) {
               try {
                  tickPlayer(var4, var2);
               } catch (Throwable var6) {
                  FLPV.LOGGER.debug("onboarding tick failed for {}", var4.getGameProfile().getName(), var6);
               }
            }
         }
      }
   }

   public static void tickPlayer(ServerPlayer var0, boolean var1) {
      if (var0.connection != null && !var0.hasPermissions(2) && var0.isAlive() && !var0.isDeadOrDying()) {
         if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
            if (!FLPVServerEvents.isPlayerKnocked(var0.getUUID())) {
               if (var0.isSpectator()) {
                  if (!FLPVServerEvents.hasDeferredBase(var0.getUUID())) {
                     if (confined(var0) || RELEASE_ONCE.contains(var0.getUUID())) {
                        releaseAtSpawn(var0);
                     }
                  }
               } else {
                  if (var1 && confined(var0) && !FLPVSpawnZone.inZone(var0)) {
                     teleportToSpawn(var0);
                     long var2 = System.currentTimeMillis();
                     Long var4 = TOLD.get(var0.getUUID());
                     if (var4 == null || var2 - var4 > 3000L) {
                        TOLD.put(var0.getUUID(), var2);
                        var0.displayClientMessage(
                           Component.literal(
                              FLPVWipeLaunch.waiting(var0.getUUID())
                                 ? "§6[Вайп] §fОжидайте начала вайпа: до старта из зоны спавна не выйти."
                                 : "§e[Вербовщик] §fБез оформления из спавна не выпущу. Сначала ко мне."
                           ),
                           false
                        );
                        if (!FLPVWipeLaunch.waiting(var0.getUUID())) {
                           FLPVRecruiterVoice.say(var0, "8_2");
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void sendToBase(ServerPlayer var0) {
      clearPending(var0.getUUID());
      RELEASE_ONCE.remove(var0.getUUID());
      if (!FLPVWipeLaunch.holdAtSpawn(var0)) {
         var0.sendSystemMessage(Component.literal("§6[Штабной Вербовщик] §fОтправляю тебя на базу!"));
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         double var2 = var0.getX();
         double var4 = var0.getY();
         double var6 = var0.getZ();
         ServerLevel var8 = var0.serverLevel();
         boolean var9 = false;
         FLPVBaseRegistry.Base var10 = FLPVBaseRegistry.getAssignedBase(var0.getUUID());
         if (var10 != null && var10.hasSpawn) {
            var2 = var10.spawnX;
            var4 = var10.spawnY + 1.0;
            var6 = var10.spawnZ;
            var8 = resolveLevel(var0, var10.dimension);
            var9 = true;
         }

         FLPVOrgs.Org var11 = FLPVPoi.pmcOf(var0);
         if (!var9) {
            double[] var12 = FLPVPmcZones.spawnOf(var0);
            if (var12 != null) {
               var2 = var12[0];
               var4 = var12[1];
               var6 = var12[2];
               var9 = true;
            }
         }

         boolean var22 = var11 != null;
         if (!var9 && !var22 && var1.isPlayable()) {
            FLPVSpawns.SpawnPos var13 = FLPVSpawns.getBaseSpawn(var1.name());
            if (var13 != null) {
               var2 = var13.x();
               var4 = var13.y() + 1.0;
               var6 = var13.z();
               var9 = true;
            }
         }

         if (!var9 && !var22) {
            boolean var23 = var1 == FLPVTeam.BLUE;
            boolean var14 = var1 == FLPVTeam.RED;
            Iterator var15 = FLPVBaseRegistry.all().iterator();

            label301:
            while (true) {
               FLPVBaseRegistry.Base var16;
               String var17;
               String var18;
               String var19;
               while (true) {
                  if (!var15.hasNext()) {
                     break label301;
                  }

                  var16 = (FLPVBaseRegistry.Base)var15.next();
                  if (var16 != null && var16.hasSpawn) {
                     var17 = var16.id != null ? var16.id.toLowerCase(Locale.ROOT) : "";
                     var18 = var16.name != null ? var16.name.toLowerCase(Locale.ROOT) : "";
                     var19 = var16.faction != null ? var16.faction.toLowerCase(Locale.ROOT) : "";
                     if (var19.isEmpty() || !FLPVTeam.parse(var19).isPlayable()) {
                        break;
                     }

                     if (FLPVTeam.parse(var19) == var1) {
                        var19 = var1 == FLPVTeam.BLUE ? "blue" : "red";
                        break;
                     }
                  }
               }

               boolean var20 = var23
                  && (
                     var17.contains("nato")
                        || var18.contains("nato")
                        || var18.contains("нато")
                        || var19.contains("nato")
                        || var19.contains("нато")
                        || var17.contains("blue")
                        || var17.contains("usa")
                        || var17.contains("сша")
                        || var17.contains("коалиц")
                        || var18.contains("blue")
                        || var18.contains("usa")
                        || var18.contains("сша")
                        || var18.contains("коалиц")
                        || var19.contains("blue")
                        || var19.contains("usa")
                        || var19.contains("коалиц")
                  );
               boolean var21 = var14
                  && (
                     var17.contains("russia")
                        || var18.contains("росси")
                        || var19.contains("росси")
                        || var17.contains("red")
                        || var17.contains("iraq")
                        || var17.contains("ирак")
                        || var17.contains("радикал")
                        || var17.contains("сопротив")
                        || var18.contains("red")
                        || var18.contains("iraq")
                        || var18.contains("ирак")
                        || var18.contains("радикал")
                        || var18.contains("сопротив")
                        || var19.contains("red")
                        || var19.contains("iraq")
                        || var19.contains("сопротив")
                  );
               if (var20 || var21) {
                  var2 = var16.spawnX;
                  var4 = var16.spawnY + 1.0;
                  var6 = var16.spawnZ;
                  var8 = resolveLevel(var0, var16.dimension);
                  var9 = true;
                  break;
               }
            }
         }

         if (!var9 && !var22 && var1.isPlayable()) {
            for (MapBase var28 : FLPVBases.all()) {
               if (var28.team().name().equalsIgnoreCase(var1.name())) {
                  var2 = var28.centerX();
                  var6 = var28.centerZ();
                  ServerLevel var30 = var0.serverLevel();
                  var4 = var30.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(var2), (int)Math.floor(var6)) + 1.0;
                  var9 = true;
                  break;
               }
            }
         }

         if (!var9 && !var22) {
            for (FLPVBaseRegistry.Base var29 : FLPVBaseRegistry.all()) {
               if ((var29 == null || var29.faction == null || !FLPVTeam.parse(var29.faction).isPlayable() || FLPVTeam.parse(var29.faction) == var1)
                  && var29 != null
                  && var29.hasSpawn) {
                  var2 = var29.spawnX;
                  var4 = var29.spawnY + 1.0;
                  var6 = var29.spawnZ;
                  var8 = resolveLevel(var0, var29.dimension);
                  var9 = true;
                  break;
               }
            }
         }

         if (!var9) {
            BlockPos var26 = var22 ? null : var0.getRespawnPosition();
            if (var26 == null) {
               var26 = var0.serverLevel().getSharedSpawnPos();
            }

            if (var22) {
               FLPVPmcFaction.noBase(var0, var11);
            }

            var2 = var26.getX() + 0.5;
            var4 = var26.getY() + 1.0;
            var6 = var26.getZ() + 0.5;
         }

         if (var0.isPassenger()) {
            var0.stopRiding();
         }

         var0.teleportTo(var8, var2, var4, var6, var0.getYRot(), var0.getXRot());
         var0.setDeltaMovement(0.0, 0.0, 0.0);
         var0.fallDistance = 0.0F;
         if (!var0.isCreative() && var0.gameMode.getGameModeForPlayer() != GameType.ADVENTURE) {
            var0.setGameMode(GameType.ADVENTURE);
         }

         var0.setRespawnPosition(var8.dimension(), BlockPos.containing(var2, var4, var6), var0.getYRot(), true, false);
         var8.playSound(null, var2, var4, var6, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
         String var27 = var11 != null ? "ЧВК «" + var11.name + "»" : var1.label();
         if (!var22 || var9) {
            var0.sendSystemMessage(Component.literal("§a[Штаб] Вы прибыли на базу фракции " + var27 + ". Здесь ваша точка возрождения."));
         }

         var0.sendSystemMessage(
            Component.literal("§e[Штаб] Откройте радиальное меню (КНОПКА ")
               .append(Component.keybind("key.flpv.quick_access").withStyle(ChatFormatting.GOLD))
               .append(Component.literal("§e) › Отчётная книга: там ваши нормативы для повышения."))
         );
         FLPVActionLog.log(var0.getGameProfile().getName(), "вербовщик", "отправлен на базу", var27);
      }
   }

   private static ServerLevel resolveLevel(ServerPlayer var0, String var1) {
      if (var1 != null && !var1.isBlank() && var0.server != null) {
         try {
            ResourceKey var2 = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var1));
            ServerLevel var3 = var0.server.getLevel(var2);
            if (var3 != null) {
               return var3;
            }
         } catch (Throwable var4) {
         }

         return var0.serverLevel();
      } else {
         return var0.serverLevel();
      }
   }
}
