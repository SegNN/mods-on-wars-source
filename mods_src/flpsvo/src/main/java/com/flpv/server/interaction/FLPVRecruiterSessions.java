package com.flpv.server.interaction;

import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVTriggerDialogueS2CPacket;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVOnboarding;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVRecruiterSessions {
   public static final boolean ALLOW_REREGISTRATION = true;
   private static final int TTL_TICKS = 6000;
   private static final double MAX_DIST_REGISTER = 10.0;
   private static final double MAX_DIST_TELEPORT = 16.0;
   private static final int REGISTER_COOLDOWN_TICKS = 60;
   private static final Map<UUID, FLPVRecruiterSessions.Session> SESSIONS = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> SKIPS = new ConcurrentHashMap<>();
   public static final int LAST_CHANCE = 5;
   public static final String KICK_TEXT = "Вы так и не выбрали сторону. Зайдите снова и пройдите оформление у вербовщика с самого начала.";

   private FLPVRecruiterSessions() {
   }

   public static boolean isRegistered(UUID var0, String var1) {
      FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0, var1);
      return var2 != null && var2.firstName != null && !var2.firstName.isBlank() && var2.lastName != null && !var2.lastName.isBlank();
   }

   public static void begin(ServerPlayer var0, FLPVDummyEntity var1) {
      long var2 = var0.server.getTickCount();
      purgeExpired(var2);
      boolean var4 = isRegistered(var0.getUUID(), var0.getGameProfile().getName());
      FLPVTeam var5 = FLPVTeams.teamOf(var0);
      FLPVRecruiterSessions.Session var6 = SESSIONS.get(var0.getUUID());
      if (var6 != null && var6.expireTick >= var2 && var6.pos.distanceToSqr(var1.position()) < 1.0) {
         var6.expireTick = var2 + 6000L;
      } else {
         SESSIONS.put(var0.getUUID(), new FLPVRecruiterSessions.Session(var1.position(), var4, var2 + 6000L));
      }

      if (!var5.isPlayable() && FLPVPmcFaction.autoJoin(var0)) {
         var5 = FLPVTeams.teamOf(var0);
      }

      boolean var7 = var5.isPlayable() && FLPVOnboarding.isPending(var0.getUUID());
      if (var4) {
      }

      boolean var8 = true;
      byte var9;
      if (!var5.isPlayable()) {
         var9 = 0;
      } else if (var7 && var4) {
         var9 = 4;
         FLPVRecruiterSessions.Session var10 = SESSIONS.get(var0.getUUID());
         if (var10 != null) {
            var10.canTeleport = true;
         }
      } else if (var8) {
         var9 = 1;
      } else {
         var9 = 2;
      }

      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVTriggerDialogueS2CPacket("recruiter", var1.getX(), var1.getY(), var1.getZ(), var9, var4 && !var7, var8, skips(var0.getUUID()))
         );
   }

   public static boolean inSession(ServerPlayer var0) {
      FLPVRecruiterSessions.Session var1 = SESSIONS.get(var0.getUUID());
      return var1 != null && var1.expireTick >= var0.server.getTickCount();
   }

   public static int skips(UUID var0) {
      return SKIPS.getOrDefault(var0, 0);
   }

   public static void onTeamChosen(UUID var0) {
      SKIPS.remove(var0);
   }

   public static int onSkip(ServerPlayer var0) {
      FLPVRecruiterSessions.Session var1 = SESSIONS.get(var0.getUUID());
      if (var1 == null || var1.expireTick < var0.server.getTickCount()) {
         return 0;
      } else if (!FLPVTeams.teamOf(var0).isPlayable() && !var0.hasPermissions(2)) {
         int var2 = SKIPS.merge(var0.getUUID(), 1, Integer::sum);
         if (var2 > 5) {
            SKIPS.remove(var0.getUUID());
            SESSIONS.remove(var0.getUUID());
            FLPVActionLog.log(var0.getGameProfile().getName(), "вербовщик", "выкинут с сервера", "не выбрал сторону " + var2 + " раз");
            var0.connection.disconnect(Component.literal("Вы так и не выбрали сторону. Зайдите снова и пройдите оформление у вербовщика с самого начала."));
            return var2;
         } else {
            var0.sendSystemMessage(
               Component.literal(
                  var2 >= 5
                     ? "§c[Вербовщик] Вы уже " + var2 + " раз не выбрали сторону. Это последний шанс: следующий отказ — и вас выкинет с сервера."
                     : "§e[Вербовщик] Вы не выбрали сторону — попробуйте ещё раз!"
               )
            );
            FLPVNetwork.CHANNEL
               .send(
                  PacketDistributor.PLAYER.with(() -> var0),
                  new FLPVTriggerDialogueS2CPacket("recruiter", var1.pos.x, var1.pos.y, var1.pos.z, 3, false, true, var2)
               );
            return var2;
         }
      } else {
         var0.sendSystemMessage(Component.literal("§e[Вербовщик] Вы не выбрали сторону — попробуйте ещё раз!"));
         FLPVNetwork.CHANNEL
            .send(
               PacketDistributor.PLAYER.with(() -> var0),
               new FLPVTriggerDialogueS2CPacket("recruiter", var1.pos.x, var1.pos.y, var1.pos.z, 3, false, true, 1)
            );
         return 0;
      }
   }

   public static void resetForTests() {
      SESSIONS.clear();
      SKIPS.clear();
   }

   public static FLPVRecruiterSessions.Result checkRegister(ServerPlayer var0) {
      FLPVRecruiterSessions.Session var1 = SESSIONS.get(var0.getUUID());
      long var2 = var0.server.getTickCount();
      if (var1 != null && var1.expireTick >= var2) {
         if (var0.position().distanceToSqr(var1.pos) > 100.0) {
            return FLPVRecruiterSessions.Result.TOO_FAR;
         } else {
            boolean var4 = var0.hasPermissions(2);
            if (!var4 && !FLPVTeams.teamOf(var0).isPlayable()) {
               return FLPVRecruiterSessions.Result.NO_TEAM;
            } else {
               if (!var4) {
               }

               if (var2 - var1.lastRegisterTick < 60L) {
                  return FLPVRecruiterSessions.Result.COOLDOWN;
               } else {
                  var1.lastRegisterTick = var2;
                  return FLPVRecruiterSessions.Result.OK;
               }
            }
         }
      } else {
         SESSIONS.remove(var0.getUUID());
         return FLPVRecruiterSessions.Result.NO_SESSION;
      }
   }

   public static void onRegistered(ServerPlayer var0) {
      FLPVRecruiterSessions.Session var1 = SESSIONS.get(var0.getUUID());
      if (var1 != null) {
         var1.canTeleport = !var1.registeredAtStart || FLPVOnboarding.isPending(var0.getUUID());
         var1.expireTick = var0.server.getTickCount() + 6000;
      }
   }

   public static boolean consumeTeleport(ServerPlayer var0) {
      FLPVRecruiterSessions.Session var1 = SESSIONS.get(var0.getUUID());
      long var2 = var0.server.getTickCount();
      if (var1 != null && var1.expireTick >= var2 && var1.canTeleport) {
         if (var0.position().distanceToSqr(var1.pos) > 256.0) {
            return false;
         } else {
            var1.canTeleport = false;
            SESSIONS.remove(var0.getUUID());
            return true;
         }
      } else {
         return false;
      }
   }

   public static void clear(UUID var0) {
      SESSIONS.remove(var0);
   }

   private static void purgeExpired(long var0) {
      Iterator var2 = SESSIONS.entrySet().iterator();

      while (var2.hasNext()) {
         if (((FLPVRecruiterSessions.Session)((Entry)var2.next()).getValue()).expireTick < var0) {
            var2.remove();
         }
      }
   }

   public static enum Result {
      OK,
      NO_SESSION,
      TOO_FAR,
      ALREADY_REGISTERED,
      NO_TEAM,
      COOLDOWN;
   }

   private static final class Session {
      final Vec3 pos;
      final boolean registeredAtStart;
      long expireTick;
      long lastRegisterTick = -4611686018427387904L;
      boolean canTeleport;

      Session(Vec3 var1, boolean var2, long var3) {
         this.pos = var1;
         this.registeredAtStart = var2;
         this.expireTick = var3;
      }
   }
}
