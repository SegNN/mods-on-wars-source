package com.flpv.org;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVRoster;
import com.flpv.haul.FLPVCrateZone;
import com.flpv.server.FLPVLicenceGates;
import com.flpv.server.FLPVOnboarding;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTabList;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.interaction.FLPVRecruiterSessions;
import com.flpv.server.network.ServerNetworkHelper;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVPmcFaction {
   public static final String[] UNIFORMS = new String[]{"chvk_1", "chvk_2"};
   public static final String WOMAN_UNIFORM = "chvk_w";
   public static final String[] LOVE_UNIFORMS = new String[]{"love_1", "love_2"};
   private static final Map<UUID, Boolean> FEMALE = new ConcurrentHashMap<>();
   private static volatile boolean dirty;
   private static final Map<String, Long> NO_BASE_TOLD = new ConcurrentHashMap<>();

   private static String uniformOf(UUID var0, FLPVOrgs.Org var1) {
      if (var1 != null && var1.name != null && var1.name.toLowerCase(Locale.ROOT).contains("love")) {
         return LOVE_UNIFORMS[female(var0) ? 0 : 1];
      } else {
         return female(var0) ? "chvk_w" : UNIFORMS[Math.floorMod(var0.hashCode(), UNIFORMS.length)];
      }
   }

   private static boolean female(UUID var0) {
      try {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         if (var1 != null && var1.getPlayerList().getPlayer(var0) != null) {
            FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0, null);
            if (var2 != null) {
               boolean var3 = "ЖЕНСКИЙ".equalsIgnoreCase(var2.gender);
               if (Boolean.TRUE.equals(FEMALE.put(var0, var3)) != var3) {
                  dirty = true;
               }
            }
         }
      } catch (Throwable var4) {
      }

      return FEMALE.getOrDefault(var0, false);
   }

   private FLPVPmcFaction() {
   }

   public static boolean isMember(UUID var0) {
      FLPVOrgs.Org var1 = var0 == null ? null : FLPVOrgs.of(var0);
      return var1 != null && var1.isPmc();
   }

   public static String uniformIfMember(UUID var0) {
      return isMember(var0) ? uniformOf(var0, FLPVOrgs.of(var0)) : null;
   }

   public static void overlay(Map<UUID, String> var0) {
      for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
         if (var2.isPmc()) {
            for (String var4 : var2.members.keySet()) {
               try {
                  UUID var5 = UUID.fromString(var4);
                  var0.put(var5, uniformOf(var5, var2));
               } catch (IllegalArgumentException var6) {
               }
            }
         }
      }
   }

   public static void noBase(ServerPlayer var0, FLPVOrgs.Org var1) {
      if (var0 != null && var1 != null) {
         var0.sendSystemMessage(
            Component.literal(
               "§e[ЧВК] §fУ вашей ЧВК «" + var1.name + "» не задана база и точка возрождения: вы на общем спавне. Оператор должен выдать их командой."
            )
         );
         long var2 = System.currentTimeMillis();
         Long var4 = NO_BASE_TOLD.get(var1.id);
         if (var4 == null || var2 - var4 >= 600000L) {
            NO_BASE_TOLD.put(var1.id, var2);
            FLPV.LOGGER.warn("PmcFaction: the ЧВК «{}» has no base and no spawn point: {} stays at the common spawn", var1.name, var0.getGameProfile().getName());

            for (ServerPlayer var6 : var0.server.getPlayerList().getPlayers()) {
               if (var6.hasPermissions(2)) {
                  var6.sendSystemMessage(
                     Component.literal(
                        "§c[ЧВК] У ЧВК «"
                           + var1.name
                           + "» нет базы и точки возрождения ("
                           + var0.getGameProfile().getName()
                           + " ждёт на общем спавне). Поставьте: /fp org spawn "
                           + var1.name
                           + " (встаньте в нужное место) или /fp org zone set base ..."
                     )
                  );
               }
            }
         }
      }
   }

   public static void changed(ServerPlayer var0) {
      if (var0 != null) {
         try {
            FLPVTabList.applyTeam(var0, FLPVTeams.teamOf(var0));
            var0.refreshTabListName();
            FLPVLicenceGates.changed(var0.getUUID());
            FLPVCrateZone.syncTo(var0);
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("PmcFaction: tab list of {} failed: {}", var0.getGameProfile().getName(), var2.toString());
         }

         dirty = true;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && dirty) {
         dirty = false;
         MinecraftServer var1 = var0.getServer();

         try {
            ServerNetworkHelper.sendUniformsToAll(var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("PmcFaction: uniforms failed: {}", var3.toString());
         }
      }
   }

   public static FLPVTeam homeSide(UUID var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0);
      UUID var2 = var1 == null ? null : var1.leaderId();
      FLPVTeam var3 = var2 == null ? FLPVTeam.NONE : FLPVTeams.teamOf(var2);
      if (var3.isPlayable()) {
         return var3;
      } else {
         return FLPVRoster.count(FLPVTeam.RED) <= FLPVRoster.count(FLPVTeam.BLUE) ? FLPVTeam.RED : FLPVTeam.BLUE;
      }
   }

   public static boolean autoJoin(ServerPlayer var0) {
      return join(var0, false);
   }

   public static boolean join(ServerPlayer var0, boolean var1) {
      return join(var0, var1, false);
   }

   public static boolean assign(ServerPlayer var0) {
      return join(var0, true, true);
   }

   private static boolean join(ServerPlayer var0, boolean var1, boolean var2) {
      if (var0 != null && (!var0.hasPermissions(2) || var1) && isMember(var0.getUUID()) && FLPVTeams.canChangeTeam(var0)) {
         FLPVOrgs.Org var3 = FLPVOrgs.of(var0.getUUID());
         FLPVTeam var4 = homeSide(var0.getUUID());
         boolean var5 = !var2 && FLPVRecruiterSessions.inSession(var0);
         FLPVRecruiterSessions.onTeamChosen(var0.getUUID());
         FLPVTeams.setTeam(var0, var4);
         FLPVTeamLeaderManager.onPlayerTeamAssigned(var0, var4);
         if (var5) {
            FLPVOnboarding.markPending(var0);
            if (var0.isSpectator()) {
               var0.setGameMode(GameType.ADVENTURE);
            }
         } else if (var2) {
            FLPVOnboarding.sendToBase(var0);
         } else if (var0.gameMode.getGameModeForPlayer() != GameType.CREATIVE) {
            double[] var6 = FLPVPmcZones.spawnOf(var0);
            if (var6 != null) {
               var0.setGameMode(GameType.SPECTATOR);
               var0.teleportTo(var0.serverLevel(), var6[0], var6[1] + 2.0, var6[2], var0.getYRot(), var0.getXRot());
               FLPVServerEvents.lockSpectator(var0.getUUID(), var6[0], var6[1] + 2.0, var6[2]);
            } else {
               FLPVOnboarding.sendToBase(var0);
            }
         }

         var0.sendSystemMessage(Component.literal("§6[ЧВК] §fВы боец §e" + (var3 == null ? "ЧВК" : var3.name) + "§f: сторону выбирать не нужно, выбрана ваша ЧВК."));
         ServerNetworkHelper.sendTeamsToAll(var0.server);
         ServerNetworkHelper.sendUniformsToAll(var0.server);
         ServerNetworkHelper.sendSquadTo(var0);
         ServerNetworkHelper.sendMarkersAndLinesTo(var0);
         return true;
      } else {
         return false;
      }
   }
}
