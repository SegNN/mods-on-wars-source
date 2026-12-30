package com.flpv.server;

import com.flpv.data.AirstrikeTrack;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.entity.AirstrikeMissileEntity;
import com.flpv.entity.FLPVEntities;
import com.flpv.network.FLPVAirstrikeSyncPacket;
import com.flpv.network.FLPVNetwork;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVAirstrike {
   public static final long COOLDOWN_MS = 1500000L;
   public static final int SUPPLY_COST = 500;
   public static final float MIN_RADIUS = 8.0F;
   public static final float MAX_RADIUS = 60.0F;
   private static final double LAUNCH_ALTITUDE = 110.0;
   private static final int SYNC_INTERVAL_TICKS = 5;
   private static final Map<FLPVTeam, Long> LAST_STRIKE = new EnumMap<>(FLPVTeam.class);
   private static final List<FLPVAirstrike.PendingStrike> PENDING = new CopyOnWriteArrayList<>();
   private static int nextId = 1;
   private static boolean lastSyncHadTracks = false;

   private FLPVAirstrike() {
   }

   public static void resetMatch() {
      LAST_STRIKE.clear();
      PENDING.clear();
      lastSyncHadTracks = false;
   }

   public static long cooldownRemaining(FLPVTeam var0) {
      if (var0 == null) {
         return 0L;
      } else {
         Long var1 = LAST_STRIKE.get(var0);
         if (var1 == null) {
            return 0L;
         } else {
            long var2 = System.currentTimeMillis() - var1;
            return Math.max(0L, 1500000L - var2);
         }
      }
   }

   public static boolean isOp(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else {
         return !var0.hasPermissions(2) && !var0.isCreative() ? var0.server != null && var0.server.getPlayerList().isOp(var0.getGameProfile()) : true;
      }
   }

   public static void request(ServerPlayer var0, double var1, double var3, float var5) {
      boolean var6 = FLPVTeamLeaderManager.isTeamLeader(var0.getUUID());
      boolean var7 = isOp(var0);
      if (!var6 && !var7) {
         reject(var0, "АВИАУДАР ДОСТУПЕН ТОЛЬКО ЛИДЕРУ СТОРОНЫ!");
      } else {
         FLPVTeam var8 = FLPVTeams.teamOf(var0);
         if (!var8.isPlayable()) {
            reject(var0, "ВЫ НЕ В СОСТАВЕ СТОРОНЫ.");
         } else if (!Double.isFinite(var1) || !Double.isFinite(var3) || Math.abs(var1) > 3.0E7 || Math.abs(var3) > 3.0E7) {
            reject(var0, "НЕКОРРЕКТНЫЕ КООРДИНАТЫ ЦЕЛИ.");
         } else if (!Float.isFinite(var5)) {
            reject(var0, "НЕКОРРЕКТНЫЙ РАДИУС.");
         } else {
            float var9 = Math.max(8.0F, Math.min(60.0F, var5));
            if (isTargetInsideBase(var1, var3)) {
               reject(var0, "ЗАПРЕЩЕНО НАНОСИТЬ АВИАУДАР ПО БАЗЕ!");
            } else {
               if (!var7) {
                  long var10 = cooldownRemaining(var8);
                  if (var10 > 0L) {
                     long var18 = var10 / 60000L;
                     long var20 = var10 % 60000L / 1000L;
                     reject(var0, "АВИАУДАР ПЕРЕЗАРЯЖАЕТСЯ: " + (var18 > 0L ? var18 + " МИН " : "") + var20 + " СЕК.");
                     return;
                  }
               }

               ServerLevel var17 = var0.serverLevel();
               Vec3 var11 = resolveLaunchPos(var17, var8);
               if (var11 == null) {
                  var11 = new Vec3(var0.getX() - 250.0, var0.getY() + 110.0, var0.getZ() - 250.0);
               }

               String var12 = FLPVSupply.baseKey(var8);
               if (!var7) {
                  int var13 = FLPVSupply.get(var12);
                  if (var13 < 500) {
                     reject(var0, "НЕДОСТАТОЧНО СНАБЖЕНИЯ: НУЖНО 500, ЕСТЬ " + var13 + ".");
                     return;
                  }

                  if (!FLPVSupply.spend(var12, 500)) {
                     reject(var0, "НЕ УДАЛОСЬ СПИСАТЬ СНАБЖЕНИЕ, ПОПРОБУЙТЕ СНОВА.");
                     return;
                  }
               }

               Vec3 var19 = pickImpactPoint(var17, var1, var3, var9);
               AirstrikeMissileEntity var14 = (AirstrikeMissileEntity)((EntityType)FLPVEntities.AIRSTRIKE_MISSILE.get()).create(var17);
               if (var14 == null) {
                  if (!var7) {
                     FLPVSupply.setBaseSupply(var8, FLPVSupply.get(var12) + 500);
                  }

                  reject(var0, "ВНУТРЕННЯЯ ОШИБКА ПУСКА.");
               } else {
                  int var15 = nextId++;
                  int var16 = flightTicksFor(var11, var19);
                  var14.configure(var11, var19, var16, var8, var15);
                  var17.addFreshEntity(var14);
                  PENDING.add(
                     new FLPVAirstrike.PendingStrike(
                        var15,
                        var17.dimension().location().toString(),
                        var11,
                        var19,
                        var8,
                        var9,
                        var16,
                        var0.server.getTickCount(),
                        var0.getGameProfile().getName(),
                        var0.getUUID(),
                        var14
                     )
                  );
                  if (!var7) {
                     LAST_STRIKE.put(var8, System.currentTimeMillis());
                  }

                  syncToClients(var0.server, var0.server.getTickCount());
                  announce(var0, var8, var19, var9, var16);
               }
            }
         }
      }
   }

   public static void tick(MinecraftServer var0) {
      int var1 = var0.getTickCount();
      FLPVAirstrikeBlast.tick(var0);
      if (!PENDING.isEmpty()) {
         ArrayList var2 = null;

         for (FLPVAirstrike.PendingStrike var4 : PENDING) {
            if (!var4.detonated && var1 >= var4.impactTick()) {
               var4.detonated = true;
               ServerLevel var5 = resolveLevel(var0, var4.dimension);
               if (var5 != null) {
                  if (var4.missile != null && var4.missile.isAlive()) {
                     var4.missile.discard();
                  }

                  ServerPlayer var6 = var0.getPlayerList().getPlayer(var4.ownerUuid);
                  FLPVAirstrikeBlast.detonate(var5, var4.target, var4.team, var4.missile, var6);
               }
            }

            if (var1 >= var4.expireTick()) {
               if (var2 == null) {
                  var2 = new ArrayList(2);
               }

               var2.add(var4);
            }
         }

         if (var2 != null) {
            PENDING.removeAll(var2);
         }
      }

      if (var1 % 5 == 0) {
         boolean var7 = !PENDING.isEmpty();
         if (var7 || lastSyncHadTracks) {
            syncToClients(var0, var1);
         }

         lastSyncHadTracks = var7;
      }
   }

   public static void triggerEarlyDetonation(int var0, ServerLevel var1, Vec3 var2, Entity var3) {
      if (var1 != null && var2 != null) {
         FLPVAirstrike.PendingStrike var4 = null;

         for (FLPVAirstrike.PendingStrike var6 : PENDING) {
            if (var6.id == var0) {
               var4 = var6;
               break;
            }
         }

         if (var4 != null && !var4.detonated) {
            var4.detonated = true;
            var4.actualImpactPos = var2;
            ServerPlayer var7 = var1.getServer().getPlayerList().getPlayer(var4.ownerUuid);
            FLPVAirstrikeBlast.detonate(var1, var2, var4.team, var3, var7);
            syncToClients(var1.getServer(), var1.getServer().getTickCount());
         }
      }
   }

   private static void syncToClients(MinecraftServer var0, int var1) {
      ArrayList var2 = new ArrayList();

      for (FLPVAirstrike.PendingStrike var4 : PENDING) {
         var2.add(var4.toTrack(var1));
      }

      for (ServerPlayer var6 : var0.getPlayerList().getPlayers()) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var6), new FLPVAirstrikeSyncPacket(var2));
      }
   }

   public static void syncToPlayer(ServerPlayer var0) {
      if (var0 != null && var0.server != null) {
         int var1 = var0.server.getTickCount();
         ArrayList var2 = new ArrayList();

         for (FLPVAirstrike.PendingStrike var4 : PENDING) {
            var2.add(var4.toTrack(var1));
         }

         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAirstrikeSyncPacket(var2));
      }
   }

   private static ServerLevel resolveLevel(MinecraftServer var0, String var1) {
      for (ServerLevel var3 : var0.getAllLevels()) {
         if (var3.dimension().location().toString().equals(var1)) {
            return var3;
         }
      }

      return var0.overworld();
   }

   private static int flightTicksFor(Vec3 var0, Vec3 var1) {
      double var2 = var1.x - var0.x;
      double var4 = var1.z - var0.z;
      double var6 = Math.sqrt(var2 * var2 + var4 * var4);
      return (int)Math.max(75L, Math.min(220L, Math.round(var6 / 11.0)));
   }

   public static double getGroundYAt(ServerLevel var0, int var1, int var2) {
      return getRealGroundY(var0, var1, var2);
   }

   private static double getRealGroundY(ServerLevel var0, int var1, int var2) {
      int var3 = SectionPos.blockToSectionCoord(var1);
      int var4 = SectionPos.blockToSectionCoord(var2);

      try {
         ChunkAccess var5 = var0.getChunk(var3, var4, ChunkStatus.FULL, true);
         if (var5 != null) {
            int var6 = var5.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var1 & 15, var2 & 15);
            if (var6 > var0.getMinBuildHeight() + 5) {
               return var6;
            }
         }
      } catch (Throwable var8) {
      }

      try {
         int var9 = var0.getChunkSource().getGenerator().getFirstFreeHeight(var1, var2, Types.MOTION_BLOCKING_NO_LEAVES, var0, var0.getChunkSource().randomState());
         if (var9 > var0.getMinBuildHeight() + 5) {
            return var9;
         }
      } catch (Throwable var7) {
      }

      return 64.0;
   }

   private static Vec3 resolveLaunchPos(ServerLevel var0, FLPVTeam var1) {
      double var2 = 55.0;
      FLPVSpawns.SpawnPos var4 = FLPVSpawns.getBaseSpawn(var1.name());
      if (var4 != null) {
         return new Vec3(var4.x(), var4.y() + var2, var4.z());
      } else {
         for (MapBase var6 : FLPVBases.all()) {
            boolean var7 = var1 == FLPVTeam.RED && var6.team() == MapBase.Team.RED || var1 == FLPVTeam.BLUE && var6.team() == MapBase.Team.BLUE;
            if (var7) {
               double var8 = var6.centerX();
               double var10 = var6.centerZ();
               double var12 = getRealGroundY(var0, (int)Math.floor(var8), (int)Math.floor(var10));
               return new Vec3(var8, var12 + var2, var10);
            }
         }

         return null;
      }
   }

   private static Vec3 pickImpactPoint(ServerLevel var0, double var1, double var3, float var5) {
      double var6 = getRealGroundY(var0, (int)Math.floor(var1), (int)Math.floor(var3));
      return new Vec3(var1, var6 + 1.0, var3);
   }

   private static void announce(ServerPlayer var0, FLPVTeam var1, Vec3 var2, float var3, int var4) {
      String var5 = var0.getGameProfile().getName();
      int var6 = var4 / 20;
      boolean var7 = isOp(var0);
      MutableComponent var8 = Component.literal("⚠ АВИАУДАР ВЫЗВАН").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
      String var9 = var7 ? "" : ", -500 СНАБЖЕНИЯ";
      MutableComponent var10 = Component.literal(
            " "
               + var5.toUpperCase()
               + " › X "
               + (int)var2.x
               + ", Z "
               + (int)var2.z
               + "  (РАДИУС "
               + (int)var3
               + " М, ПОДЛЁТ "
               + var6
               + " СЕК"
               + var9
               + ")"
         )
         .withStyle(ChatFormatting.GOLD);
      MutableComponent var11 = Component.empty().append(var8).append(var10);

      for (ServerPlayer var13 : var0.server.getPlayerList().getPlayers()) {
         if (FLPVTeams.teamOf(var13) == var1) {
            var13.sendSystemMessage(var11);
         }
      }
   }

   private static void reject(ServerPlayer var0, String var1) {
      var0.sendSystemMessage(Component.literal(var1).withStyle(ChatFormatting.RED));
   }

   public static boolean isTargetInsideBase(double var0, double var2) {
      for (MapBase var5 : FLPVBases.all()) {
         if (var0 >= var5.minX() - 5.0 && var0 <= var5.maxX() + 5.0 && var2 >= var5.minZ() - 5.0 && var2 <= var5.maxZ() + 5.0) {
            return true;
         }
      }

      return false;
   }

   private static final class PendingStrike {
      final int id;
      final String dimension;
      final Vec3 launchPos;
      final Vec3 target;
      final FLPVTeam team;
      final float radius;
      final int flightTicks;
      final int launchTick;
      final String owner;
      final UUID ownerUuid;
      final Entity missile;
      boolean detonated = false;
      Vec3 actualImpactPos = null;

      PendingStrike(int var1, String var2, Vec3 var3, Vec3 var4, FLPVTeam var5, float var6, int var7, int var8, String var9, UUID var10, Entity var11) {
         this.id = var1;
         this.dimension = var2;
         this.launchPos = var3;
         this.target = var4;
         this.team = var5;
         this.radius = var6;
         this.flightTicks = var7;
         this.launchTick = var8;
         this.owner = var9;
         this.ownerUuid = var10;
         this.missile = var11;
         this.detonated = false;
      }

      int impactTick() {
         return this.launchTick + this.flightTicks;
      }

      int expireTick() {
         return this.launchTick + this.flightTicks + 300;
      }

      AirstrikeTrack toTrack(int var1) {
         int var2 = this.detonated ? this.flightTicks : Math.max(0, var1 - this.launchTick);
         Vec3 var3 = this.actualImpactPos != null ? this.actualImpactPos : this.target;
         return new AirstrikeTrack(
            this.id,
            this.launchPos.x,
            this.launchPos.y,
            this.launchPos.z,
            var3.x,
            var3.y,
            var3.z,
            this.radius,
            this.flightTicks,
            var2,
            this.owner,
            this.team.ordinal()
         );
      }
   }
}
