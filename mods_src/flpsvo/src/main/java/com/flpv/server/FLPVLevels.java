package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.config.FLPVConfig;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.faction.FLPVRoster;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.server.admin.FLPVIdentityLog;
import com.flpv.server.network.ServerNetworkHelper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVLevels {
   private static final Map<UUID, Integer> persistentPlayerLevels = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> militaryRank = new ConcurrentHashMap<>();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path levelsFile;
   private static Path ranksFile;
   private static boolean loaded = false;
   private static final UUID HEALTH_BONUS_UUID = UUID.fromString("a7f3c2b1-4d5e-6f8a-9b0c-1d2e3f4a5b6c");
   public static final int MAX_LEVEL = 30;
   public static final int MAX_LEVEL_XP = 1800;
   public static final int[] LEVEL_XP_THRESHOLDS = new int[]{
      0, 0, 3, 13, 27, 47, 70, 98, 129, 164, 203, 245, 290, 339, 391, 446, 504, 566, 630, 698, 768, 842, 918, 997, 1079, 1164, 1252, 1342, 1435, 1531, 1800
   };
   private static volatile boolean xpDirty;
   private static boolean ranksUnreadable;

   private FLPVLevels() {
   }

   public static synchronized void load() {
      init();
   }

   public static synchronized void init() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         if (!Files.exists(var0)) {
            Files.createDirectories(var0);
         }

         levelsFile = var0.resolve("player_levels.json");
         ranksFile = var0.resolve("player_ranks.json");
         Path var1 = var0.resolve("levels_wiped_v7.flag");
         if (!Files.exists(var1)) {
            persistentPlayerLevels.clear();
            Files.deleteIfExists(levelsFile);

            try {
               Files.createFile(var1);
            } catch (Exception var9) {
            }
         } else if (Files.exists(levelsFile)) {
            try (BufferedReader var2 = Files.newBufferedReader(levelsFile, StandardCharsets.UTF_8)) {
               Map<String, Double> var3 = (Map<String, Double>)GSON.fromJson(var2, (new TypeToken<Map<String, Double>>() {}).getType());
               if (var3 != null) {
                  for (Entry<String, Double> var5 : var3.entrySet()) {
                     try {
                        persistentPlayerLevels.put(UUID.fromString((String)var5.getKey()), ((Double)var5.getValue()).intValue());
                     } catch (Exception var8) {
                     }
                  }
               }
            }
         }

         loadRanks();
         loaded = true;
      } catch (Exception var11) {
         FLPV.LOGGER.error("Failed to load FLPV player levels", var11);
         loaded = false;
      }
   }

   public static synchronized void save() {
      if (levelsFile != null) {
         if (loaded) {
            try {
               HashMap var0 = new HashMap();

               for (Entry var2 : persistentPlayerLevels.entrySet()) {
                  var0.put(((UUID)var2.getKey()).toString(), (Integer)var2.getValue());
               }

               FLPVJson.writeText(levelsFile, GSON.toJson(var0));
            } catch (Exception var3) {
               FLPV.LOGGER.error("Failed to save FLPV player levels", var3);
            }
         }
      }
   }

   public static synchronized int getPersistentLevelXp(UUID var0) {
      return var0 == null ? 0 : persistentPlayerLevels.getOrDefault(var0, 0);
   }

   public static int getLevelForXp(int var0) {
      if (var0 <= 0) {
         return 1;
      } else {
         for (int var1 = 30; var1 >= 1; var1--) {
            if (var0 >= LEVEL_XP_THRESHOLDS[var1]) {
               return var1;
            }
         }

         return 1;
      }
   }

   public static synchronized int getPlayerLevelNumber(UUID var0) {
      if (var0 == null) {
         return 1;
      } else {
         int var1 = getPersistentLevelXp(var0);
         return getLevelForXp(var1);
      }
   }

   public static synchronized void setPersistentLevelXp(UUID var0, int var1) {
      if (var0 != null) {
         persistentPlayerLevels.put(var0, Math.max(0, Math.min(1800, var1)));
         save();
         triggerLevelSync(var0);
      }
   }

   public static synchronized int resetAllPersistentLevelXp() {
      int var0 = 0;

      for (Entry var2 : persistentPlayerLevels.entrySet()) {
         if (var2.getValue() != null && (Integer)var2.getValue() != 0) {
            var2.setValue(0);
            var0++;
         }
      }

      if (var0 == 0) {
         return 0;
      } else {
         save();
         MinecraftServer var4 = ServerLifecycleHooks.getCurrentServer();
         if (var4 != null) {
            for (ServerPlayer var3 : var4.getPlayerList().getPlayers()) {
               applyHealthBonus(var3);
               ServerNetworkHelper.sendStatsTo(var3);
            }

            ServerNetworkHelper.sendPlayerLevelsToAll(var4);
         }

         return var0;
      }
   }

   public static synchronized void addPersistentLevelXp(UUID var0, int var1) {
      if (var0 != null && var1 > 0) {
         int var2 = getPersistentLevelXp(var0);
         if (var2 < 1800) {
            persistentPlayerLevels.put(var0, Math.max(0, Math.min(1800, var2 + var1)));
            xpDirty = true;
            triggerLevelSync(var0);
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && xpDirty && var0.getServer().getTickCount() % 600 == 0) {
         flushXp();
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      if (xpDirty) {
         flushXp();
      }
   }

   private static synchronized void flushXp() {
      xpDirty = false;
      save();
   }

   public static synchronized int awardRoundEndProgression(UUID var0, boolean var1, int var2, int var3, int var4) {
      if (var0 == null) {
         return 0;
      } else if (getPersistentLevelXp(var0) >= 1800) {
         return 0;
      } else {
         int var5 = var1 ? 30 : 15;
         int var6 = Math.max(0, var2 * 3);
         int var7 = Math.max(0, var3 * 8);
         int var8 = Math.max(0, var4 * 5);
         int var9 = Math.min(60, Math.max(0, var5 + var6 + var7 + var8));
         addPersistentLevelXp(var0, var9);
         return var9;
      }
   }

   public static synchronized int awardRoundEndProgression(UUID var0, boolean var1, int var2) {
      return awardRoundEndProgression(var0, var1, var2, 0, 0);
   }

   public static double getHealthBonusForLevel(int var0) {
      return 0.0;
   }

   public static float calculateHealthBonus(UUID var0) {
      if (var0 == null) {
         return 0.0F;
      } else {
         int var1 = getPlayerLevelNumber(var0);
         return (float)getHealthBonusForLevel(var1);
      }
   }

   public static void applyHealthBonus(ServerPlayer var0) {
      if (var0 != null) {
         float var1 = calculateHealthBonus(var0.getUUID());
         AttributeInstance var2 = var0.getAttribute(Attributes.MAX_HEALTH);
         if (var2 != null) {
            var2.removeModifier(HEALTH_BONUS_UUID);
            if (var1 > 0.0F) {
               var2.addPermanentModifier(new AttributeModifier(HEALTH_BONUS_UUID, "flpv_level_health_bonus", var1, Operation.ADDITION));
            }

            if (var0.getHealth() > var0.getMaxHealth()) {
               var0.setHealth(var0.getMaxHealth());
            }
         }
      }
   }

   private static void triggerLevelSync(UUID var0) {
      MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
      if (var1 != null) {
         ServerPlayer var2 = var1.getPlayerList().getPlayer(var0);
         if (var2 != null) {
            applyHealthBonus(var2);
            ServerNetworkHelper.sendStatsTo(var2);
         }

         ServerNetworkHelper.sendPlayerLevelsToAll(var1);
      }
   }

   public static synchronized Map<UUID, Integer> getAllPersistentLevels() {
      return new HashMap<>(persistentPlayerLevels);
   }

   private static synchronized void loadRanks() {
      if (ranksFile != null) {
         ranksUnreadable = false;
         if (Files.exists(ranksFile)) {
            try (BufferedReader var0 = Files.newBufferedReader(ranksFile, StandardCharsets.UTF_8)) {
               Map<String, Double> var1 = (Map<String, Double>)GSON.fromJson(var0, (new TypeToken<Map<String, Double>>() {}).getType());
               if (var1 != null) {
                  for (Entry<String, Double> var3 : var1.entrySet()) {
                     try {
                        int var4 = Math.max(0, Math.min(14, ((Double)var3.getValue()).intValue()));
                        militaryRank.put(UUID.fromString((String)var3.getKey()), var4);
                     } catch (Exception var6) {
                     }
                  }
               }
            } catch (Exception var8) {
               ranksUnreadable = true;
               FLPV.LOGGER.error("Failed to load FLPV military ranks: player_ranks.json is kept as it is and not overwritten until the next start", var8);
               FLPVIdentityLog.dataFail(
                  "player_ranks.json", "файл званий не прочитан (" + var8.getClass().getSimpleName() + "), звания не сохраняются до перезапуска"
               );
            }
         }
      }
   }

   public static synchronized void saveRanks() {
      if (ranksFile != null && !ranksUnreadable) {
         try {
            HashMap var0 = new HashMap();

            for (Entry var2 : militaryRank.entrySet()) {
               var0.put(((UUID)var2.getKey()).toString(), (Integer)var2.getValue());
            }

            FLPVJson.writeText(ranksFile, GSON.toJson(var0));
         } catch (Exception var3) {
            FLPV.LOGGER.error("Failed to save FLPV military ranks", var3);
         }
      }
   }

   public static synchronized int getRankLevel(UUID var0) {
      return var0 == null ? 0 : militaryRank.getOrDefault(var0, 0);
   }

   public static FLPVRanks.Rank getRank(UUID var0) {
      return FLPVRanks.Rank.byLevel(getRankLevel(var0));
   }

   public static synchronized void setRankLevel(UUID var0, int var1) {
      if (var0 != null) {
         int var2 = Math.max(0, Math.min(14, var1));
         int var3 = militaryRank.getOrDefault(var0, 0);
         militaryRank.put(var0, var2);
         if (var2 != var3) {
            FLPVTeam var4 = FLPVTeams.teamOf(var0);
            if (!var4.isPlayable()) {
               FLPVRoster.Member var5 = FLPVRoster.get(var0);
               if (var5 != null) {
                  var4 = FLPVTeam.parse(var5.team);
               }
            }

            FLPVFactionLog.record(
               var4,
               var2 > var3 ? FLPVFactionLog.Kind.PROMOTION : FLPVFactionLog.Kind.DEMOTION,
               FLPVFactionLog.actor(),
               FLPVFactionApp.nameOfPlayer(var0),
               FLPVRanks.Rank.byLevel(var3).getDisplayName() + " -> " + FLPVRanks.Rank.byLevel(var2).getDisplayName()
            );
            FLPVServiceRecord.add(var0, (var2 > var3 ? "Присвоено звание «" : "Понижен до звания «") + FLPVRanks.Rank.byLevel(var2).getDisplayName() + "»");
            FLPVIdentityLog.rank(var0, FLPVRanks.Rank.byLevel(var3).getDisplayName(), FLPVRanks.Rank.byLevel(var2).getDisplayName());
         }

         saveRanks();
         syncRank(var0);
         if (var2 > var3) {
            announcePromotion(var0, var3, var2);
         }
      }
   }

   private static void announcePromotion(UUID var0, int var1, int var2) {
      MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
      ServerPlayer var4 = var3 == null ? null : var3.getPlayerList().getPlayer(var0);
      if (var4 != null && var4.connection != null) {
         String var5 = FLPVRanks.Rank.byLevel(var1).getDisplayName();
         String var6 = FLPVRanks.Rank.byLevel(var2).getDisplayName();
         var4.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
         var4.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§a§lВЫ ПОВЫШЕНЫ!")));
         var4.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§7" + var5 + " §f› §e§l" + var6)));
         var4.sendSystemMessage(Component.literal("§a[Звание] §fВы повышены: §7" + var5 + " §f› §e" + var6));
         var4.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
      }
   }

   public static void setRank(UUID var0, FLPVRanks.Rank var1) {
      if (var1 != null) {
         setRankLevel(var0, var1.level());
      }
   }

   private static void syncRank(UUID var0) {
      MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
      if (var1 != null) {
         ServerPlayer var2 = var1.getPlayerList().getPlayer(var0);
         if (var2 != null) {
            var2.refreshTabListName();
         }

         ServerNetworkHelper.sendRanksToAll(var1);
      }
   }

   public static synchronized Map<UUID, Integer> getAllRankLevels() {
      return new HashMap<>(militaryRank);
   }

   @Deprecated
   public static synchronized int getRankXp(UUID var0) {
      return getRankLevel(var0);
   }

   @Deprecated
   public static synchronized void addRankXp(UUID var0, int var1, String var2) {
   }

   @Deprecated
   public static synchronized void resetMatchRanks() {
   }

   @Deprecated
   public static synchronized Map<UUID, Integer> getAllRanks() {
      return getAllRankLevels();
   }

   public static int getRankIndex(int var0) {
      return Math.max(0, Math.min(14, var0));
   }

   public static FLPVRanks.Rank getRankForXp(int var0) {
      return FLPVRanks.Rank.byLevel(getRankIndex(var0));
   }

   public static String getRankNameForIndex(int var0) {
      return FLPVRanks.Rank.byLevel(getRankIndex(var0)).getDisplayName();
   }

   public static String getRankShortName(int var0) {
      return FLPVRanks.Rank.byLevel(getRankIndex(var0)).getShortTag();
   }

   public static float getProgressRatio(int var0) {
      return 0.0F;
   }

   public static int getRequiredRankForVehicle(String var0) {
      if (var0 == null) {
         return 0;
      } else {
         var0 = var0.toLowerCase(Locale.ROOT);
         if (var0.contains("mi24")
            || var0.contains("su25")
            || var0.contains("heli")
            || var0.contains("plane")
            || var0.contains("ka50")
            || var0.contains("mi8")
            || var0.contains("mig")
            || var0.contains("air")) {
            return 4;
         } else if (var0.contains("t90") || var0.contains("abrams") || var0.contains("t14") || var0.contains("heavy")) {
            return 3;
         } else if (var0.contains("leopard")
            || var0.contains("leclerc")
            || var0.contains("t72")
            || var0.contains("t80")
            || var0.contains("t62")
            || var0.contains("bmp")
            || var0.contains("marder")
            || var0.contains("bradley")
            || var0.contains("cv90")) {
            return 2;
         } else {
            return !var0.contains("btr")
                  && !var0.contains("brdm")
                  && !var0.contains("bmd")
                  && !var0.contains("btr80")
                  && !var0.contains("btr90")
                  && !var0.contains("m113")
                  && !var0.contains("light")
               ? 0
               : 1;
         }
      }
   }

   public static int getXpPlayerKill() {
      try {
         return (Integer)FLPVConfig.XP_PLAYER_KILL.get();
      } catch (Exception var1) {
         return 15;
      }
   }

   public static int getXpPointCapture() {
      try {
         return (Integer)FLPVConfig.XP_POINT_CAPTURE.get();
      } catch (Exception var1) {
         return 35;
      }
   }

   public static int getXpVehicleDestroy() {
      try {
         return (Integer)FLPVConfig.XP_VEHICLE_DESTROY.get();
      } catch (Exception var1) {
         return 40;
      }
   }

   public static int getXpVehicleTransport() {
      try {
         int var0 = (Integer)FLPVConfig.XP_VEHICLE_TRANSPORT.get();
         return Math.max(1, (int)Math.round(var0 / 1.5));
      } catch (Exception var1) {
         return 7;
      }
   }

   public static int getXpMineKill() {
      try {
         return (Integer)FLPVConfig.XP_MINE_KILL.get();
      } catch (Exception var1) {
         return 20;
      }
   }

   public static int getXpShovelBuild() {
      try {
         return (Integer)FLPVConfig.XP_SHOVEL_BUILD.get();
      } catch (Exception var1) {
         return 10;
      }
   }

   public static synchronized int getLevel(UUID var0) {
      return getRankLevel(var0);
   }

   public static synchronized void setLevel(UUID var0, int var1) {
      setPersistentLevelXp(var0, var1 * 100);
   }

   public static synchronized void addLevel(UUID var0, int var1, String var2) {
      addPersistentLevelXp(var0, var1);
   }

   public static synchronized void addLevel(UUID var0, int var1) {
      addPersistentLevelXp(var0, var1);
   }

   public static synchronized void resetAll() {
   }

   public static synchronized Map<UUID, Integer> getAllLevels() {
      return getAllRankLevels();
   }
}
