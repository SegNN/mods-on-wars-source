package com.flpv.hangar;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVTeams;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import mcinterface1201.BuilderEntityExisting;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVHangarSessions {
   public static final String PERSONAL = "personal";
   public static final String FACTION = "faction";
   public static final String UNIT = "unit";
   private static final Map<UUID, FLPVHangarSessions.Session> SESSIONS = new ConcurrentHashMap<>();
   private static final Map<UUID, UUID> SHOWROOM_OWNERS = new ConcurrentHashMap<>();
   private static volatile UUID pendingOwner;
   private static final double STAGE_CLASH = 3.0;
   private static final Map<String, FLPVHangarSessions.Return> RETURNS = new HashMap<>();
   private static boolean returnsLoaded;
   private static final TicketType<ChunkPos> HALL = TicketType.create("flpv_hangar_hall", Comparator.comparingLong(ChunkPos::toLong), 600);
   private static final int PRELOAD_TICKS = 100;
   private static final int HALL_RADIUS = 3;
   public static boolean testNoPreload;
   private static final Map<UUID, FLPVHangarSessions.Pending> PENDING = new ConcurrentHashMap<>();
   private static final Set<UUID> PRELOADED = ConcurrentHashMap.newKeySet();
   private static final Map<String, Object[]> STAND_LEFTOVERS = new ConcurrentHashMap<>();

   private FLPVHangarSessions() {
   }

   private static Path returnsPath() {
      return FLPVJson.dir().resolve("hangar_returns.json");
   }

   private static synchronized void ensureReturns() {
      if (!returnsLoaded) {
         returnsLoaded = true;
         FLPVHangarSessions.ReturnsFile var0 = FLPVJson.read(returnsPath(), FLPVHangarSessions.ReturnsFile.class);
         if (var0 != null && var0.returns != null) {
            RETURNS.putAll(var0.returns);
         }
      }
   }

   private static synchronized void saveReturns() {
      FLPVHangarSessions.ReturnsFile var0 = new FLPVHangarSessions.ReturnsFile();
      var0.returns = new HashMap<>(RETURNS);
      FLPVJson.write(returnsPath(), var0, false);
   }

   public static synchronized void resetForTests() {
      returnsLoaded = true;
      RETURNS.clear();
      SESSIONS.clear();
      PENDING.clear();
      PRELOADED.clear();
      SHOWROOM_OWNERS.clear();
      pendingOwner = null;
      saveReturns();
   }

   public static FLPVHangarSessions.Session get(UUID var0) {
      return SESSIONS.get(var0);
   }

   public static boolean inSession(UUID var0) {
      return SESSIONS.containsKey(var0);
   }

   public static FLPVHangarSessions.Session sessionOfShowroom(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         for (FLPVHangarSessions.Session var2 : SESSIONS.values()) {
            if (var2.showroomEntity == var0) {
               return var2;
            }
         }

         return null;
      }
   }

   public static Set<UUID> players() {
      return new HashSet<>(SESSIONS.keySet());
   }

   public static void touch(FLPVHangarSessions.Session var0) {
      var0.lastAction = System.currentTimeMillis();
   }

   public static String open(ServerPlayer var0, FLPVBuild.PlacedStructureState var1) {
      return var1 == null
         ? openAt(var0, FLPVTeam.NONE, var0.getX(), var0.getY(), var0.getZ(), var0.getYRot())
         : openAt(var0, var1.team, var1.x, var1.y + 1.0, var1.z, var1.rotationQuarter * 90.0F);
   }

   public static String openAt(ServerPlayer var0, FLPVTeam var1, double var2, double var4, double var6, float var8) {
      return openAt(var0, var1 != null && var1.isPlayable() ? var1.configName() : "", var2, var4, var6, var8);
   }

   public static String openAt(ServerPlayer var0, String var1, double var2, double var4, double var6, float var8) {
      return openAt(var0, var1, var2, var4, var6, var8, false);
   }

   public static String openAt(ServerPlayer var0, String var1, double var2, double var4, double var6, float var8, boolean var9) {
      ensureReturns();
      if (!FLPVHangarVehicles.anyAvailable()) {
         return FLPVHangarVehicles.missingText();
      } else if (SESSIONS.containsKey(var0.getUUID())) {
         FLPVHangarNet.sendOpen(var0, SESSIONS.get(var0.getUUID()));
         return null;
      } else {
         FLPVTeam var10 = FLPVTeams.teamOf(var0);
         String var11 = FLPVHangar.groupOf(var0);
         String var12 = var1 != null && !var1.isEmpty() ? var1 : var11;
         boolean var13 = "pmc".equals(var12);
         FLPVTeam var14 = var13 ? var10 : FLPVTeam.parse(var12);
         if (!var14.isPlayable()) {
            return "Сначала вступите в сторону.";
         } else if (var10.isPlayable() && !var12.equals(var11) && !var0.hasPermissions(2)) {
            return var13
               ? "Это ангар ЧВК: им пользуются только её бойцы."
               : ("pmc".equals(var11) ? "Боец ЧВК пользуется ангаром своей ЧВК." : "Это ангар другой стороны.");
         } else if (var0.isPassenger()) {
            return "Сначала выйдите из техники.";
         } else if (!var0.isAlive()) {
            return "Вы мертвы.";
         } else {
            List<FLPVHangar.Bay> var15 = FLPVHangar.bays(var12);
            if (var15.isEmpty()) {
               return "Ангар «" + FLPVHangar.groupLabel(var12) + "» не настроен (/fp hangar bay add " + var12 + ").";
            } else {
               FLPVHangar.Bay var16 = null;
               int var17 = Integer.MAX_VALUE;

               for (FLPVHangar.Bay var19 : var15) {
                  int var20 = 0;

                  for (FLPVHangarSessions.Session var22 : SESSIONS.values()) {
                     if (var22.group.equals(var12) && var22.bay.id == var19.id
                        || var22.bay.dim.equals(var19.dim)
                           && Math.abs(var22.bay.sx - var19.sx) < 3.0
                           && Math.abs(var22.bay.sz - var19.sz) < 3.0
                           && Math.abs(var22.bay.sy - var19.sy) < 3.0) {
                        var20++;
                     }
                  }

                  if (var20 < var17) {
                     var17 = var20;
                     var16 = var19;
                  }
               }

               if (var16 == null) {
                  return "Ангар «" + FLPVHangar.groupLabel(var12) + "» не настроен (/fp hangar bay add " + var12 + ").";
               } else {
                  MinecraftServer var29 = var0.server;
                  ServerLevel var30 = FLPVHangar.levelOf(var29, var16.dim);
                  if (var30 == null) {
                     return "Мир ангара (" + var16.dim + ") не найден.";
                  } else if (!PRELOADED.remove(var0.getUUID()) && !holdChunks(var30, var16)) {
                     PENDING.put(var0.getUUID(), new FLPVHangarSessions.Pending(var1, var2, var4, var6, var8, var9, var16, var29.getTickCount() + 100));
                     var0.sendSystemMessage(Component.literal("§6[Ангар] §7Зал загружается, секунду..."));
                     return null;
                  } else {
                     String var31 = var0.level().dimension().location().toString();
                     FLPVHangarSessions.Session var32 = new FLPVHangarSessions.Session(
                        var0.getUUID(),
                        var14,
                        var16,
                        var31,
                        var0.getX(),
                        var0.getY(),
                        var0.getZ(),
                        var0.getYRot(),
                        var0.getXRot(),
                        var2,
                        var4,
                        var6,
                        var8
                     );
                     if (var13) {
                        var32.usePmc(var0.getUUID());
                     }

                     var32.air = var9;
                     FLPVGarageZones.Zone var33 = FLPVGarageZones.zoneOfTerminal(var31, var2, var4, var6, var32.group);
                     if (var33 != null && !var33.exitList().isEmpty()) {
                        var32.exitZone = var33.id;
                     }

                     FLPVHangarSessions.Return var23 = new FLPVHangarSessions.Return();
                     var23.dim = var31;
                     var23.x = var0.getX();
                     var23.y = var0.getY();
                     var23.z = var0.getZ();
                     var23.yaw = var0.getYRot();
                     var23.pitch = var0.getXRot();
                     synchronized (FLPVHangarSessions.class) {
                        RETURNS.put(var0.getUUID().toString(), var23);
                        saveReturns();
                     }

                     SESSIONS.put(var0.getUUID(), var32);
                     float var34 = (float)Math.toDegrees(Math.atan2(-(var16.sx - var16.vx), var16.sz - var16.vz));
                     var0.teleportTo(var30, var16.vx, var16.vy, var16.vz, var34, 10.0F);
                     retrack(var0);
                     var32.resendAt = var29.getTickCount() + 20;
                     var32.resendLeft = 2;
                     if (var9 || !FLPVGarageTerminals.hasAir(var32.group)) {
                        FLPVAirPads.hold(var29, var32.group);
                     }

                     List<FLPVHangarNet.Entry> var25 = FLPVHangarNet.entries(var0, var32);

                     for (FLPVHangarNet.Entry var27 : var25) {
                        if (var27.kind() == 0 || var27.kind() == 4 || var27.kind() == 5) {
                           FLPVHangarNet.select(var0, var32, var27.ref());
                           break;
                        }
                     }

                     if (var32.selected.isEmpty() && !var25.isEmpty()) {
                        FLPVHangarNet.select(var0, var32, ((FLPVHangarNet.Entry)var25.get(0)).ref());
                     }

                     FLPVHangarNet.sendOpen(var0, var32);
                     return null;
                  }
               }
            }
         }
      }
   }

   public static void close(ServerPlayer var0, boolean var1) {
      FLPVHangarSessions.Session var2 = SESSIONS.remove(var0.getUUID());
      if (var2 != null) {
         clearShowroom(var2);
         if (var1) {
            ServerLevel var3 = FLPVHangar.levelOf(var0.server, var2.retDim);
            if (var3 != null) {
               var0.teleportTo(var3, var2.retX, var2.retY, var2.retZ, var2.retYaw, var2.retPitch);
            }
         }

         retrack(var0);
         synchronized (FLPVHangarSessions.class) {
            RETURNS.remove(var0.getUUID().toString());
            saveReturns();
         }

         FLPVHangarNet.sendClosed(var0);
      }
   }

   public static void clearShowroom(FLPVHangarSessions.Session var0) {
      if (var0.showroom != null) {
         FLPVHangarIv.remove(var0.showroom);
         var0.showroom = null;
      }

      if (var0.showroomEntity != null) {
         if (IvfFleet.isIvfVehicle(var0.showroomEntity)) {
            IvfFleet.remove(var0.showroomEntity);
         }

         var0.showroomEntity = null;
      }

      var0.showroomUuid = "";
      SHOWROOM_OWNERS.values().removeIf(var1 -> var1.equals(var0.player));
      synchronized (FLPVHangarSessions.class) {
         FLPVHangarSessions.Return var2 = RETURNS.get(var0.player.toString());
         if (var2 != null) {
            var2.showroom = "";
            saveReturns();
         }
      }
   }

   public static boolean showOnStand(ServerPlayer var0, FLPVHangarSessions.Session var1, String var2, String var3) {
      return showOnStand(var0, var1, var2, var3, List.of());
   }

   public static boolean showOnStand(ServerPlayer var0, FLPVHangarSessions.Session var1, String var2, String var3, List<String> var4) {
      return showOnStand(var0, var1, var2, var3, "", var4);
   }

   public static boolean showOnStand(ServerPlayer var0, FLPVHangarSessions.Session var1, String var2, String var3, String var4, List<String> var5) {
      clearShowroom(var1);
      ServerLevel var6 = FLPVHangar.levelOf(var0.server, var1.bay.dim);
      if (var6 == null) {
         return false;
      } else {
         var6.getChunk(BlockPos.containing(var1.bay.sx, var1.bay.sy, var1.bay.sz));
         FLPVHangarVehicles.Live var7 = null;
         if (FLPVHangarVehicles.isIvf(var2) && IvfFleet.canExhibit()) {
            pendingOwner = var0.getUUID();

            try {
               var7 = FLPVHangarVehicles.spawnExhibit(
                  var6, var2, var3, var4, var5 == null ? List.of() : var5, var1.bay.sx, var1.bay.sy + 1.2, var1.bay.sz, var1.bay.syaw
               );
            } finally {
               pendingOwner = null;
            }

            if (var7 != null) {
               var1.lane = 0;
               var1.stageX = var1.bay.sx;
               var1.stageY = var1.bay.sy;
               var1.stageZ = var1.bay.sz;
            }
         }

         double[][] var8 = var7 != null ? new double[0][] : (shared(var1) ? lanes(var1.bay) : new double[][]{{0.0, 0.0}});
         int var9 = Math.max(0, Math.min(var1.lane, Math.max(0, var8.length - 1)));

         for (int var10 = 0; var10 < var8.length && var7 == null; var10++) {
            int var11 = (var9 + var10) % var8.length;
            double var12 = var1.bay.sx + var8[var11][0];
            double var14 = var1.bay.sz + var8[var11][1];
            var6.getChunk(BlockPos.containing(var12, var1.bay.sy, var14));
            pendingOwner = var0.getUUID();

            try {
               var7 = FLPVHangarVehicles.spawn(
                  var6, var0, var2, var3, var4, var5 == null ? List.of() : var5, "", var12, var1.bay.sy + 1.2, var14, var1.bay.syaw, false
               );
            } finally {
               pendingOwner = null;
            }

            if (var7 != null) {
               var1.lane = var11;
               var1.stageX = var12;
               var1.stageY = var1.bay.sy;
               var1.stageZ = var14;
            }
         }

         if (var7 == null) {
            return false;
         } else {
            if (var7.entity() != null) {
               SHOWROOM_OWNERS.put(var7.entity().getUUID(), var0.getUUID());
            }

            var1.showroomEntity = var7.entity();
            var1.showroom = FLPVHangarVehicles.ivOf(var7);
            var1.showroomUuid = var7.uuidText();
            FLPVHangarVehicles.lockForDisplay(var7);
            FLPVHangarGraffiti.markDirty();
            synchronized (FLPVHangarSessions.class) {
               FLPVHangarSessions.Return var28 = RETURNS.get(var1.player.toString());
               if (var28 != null) {
                  var28.showroom = var1.showroomUuid;
                  var28.showroomDim = var1.bay.dim;
                  saveReturns();
               }

               return true;
            }
         }
      }
   }

   public static boolean isShowroom(UUID var0) {
      return var0 != null && SHOWROOM_OWNERS.containsKey(var0);
   }

   public static boolean hiddenFrom(Entity var0, ServerPlayer var1) {
      if (SESSIONS.isEmpty() && SHOWROOM_OWNERS.isEmpty()) {
         return false;
      } else if (var0 instanceof ServerPlayer var2 && var2 != var1 && SESSIONS.containsKey(var2.getUUID()) && SESSIONS.containsKey(var1.getUUID())) {
         return true;
      } else if (SHOWROOM_OWNERS.isEmpty()) {
         return false;
      } else {
         UUID var3 = SHOWROOM_OWNERS.get(var0.getUUID());
         return var3 != null && !var3.equals(var1.getUUID());
      }
   }

   public static boolean isShowroomEntity(UUID var0) {
      return var0 != null && SHOWROOM_OWNERS.containsKey(var0);
   }

   private static boolean shared(FLPVHangarSessions.Session var0) {
      for (FLPVHangarSessions.Session var2 : SESSIONS.values()) {
         if (var2 != var0
            && var2.bay.dim.equals(var0.bay.dim)
            && (
               var2.bay.id == var0.bay.id && var2.group.equals(var0.group)
                  || Math.abs(var2.bay.sx - var0.bay.sx) < 3.0 && Math.abs(var2.bay.sz - var0.bay.sz) < 3.0 && Math.abs(var2.bay.sy - var0.bay.sy) < 3.0
            )) {
            return true;
         }
      }

      return false;
   }

   static double[][] lanes(FLPVHangar.Bay var0) {
      double var1 = Math.toRadians(var0.syaw);
      double var3 = -Math.sin(var1);
      double var5 = Math.cos(var1);
      double var7 = -var5;
      double var9 = var3;
      double[] var11 = new double[]{0.0, 7.0, -7.0, 14.0, -14.0, 21.0, -21.0};
      double[] var12 = new double[]{11.0, -11.0};
      double[][] var13 = new double[var11.length + var12.length][];

      for (int var14 = 0; var14 < var11.length; var14++) {
         var13[var14] = new double[]{var7 * var11[var14], var9 * var11[var14]};
      }

      for (int var15 = 0; var15 < var12.length; var15++) {
         var13[var11.length + var15] = new double[]{var3 * var12[var15], var5 * var12[var15]};
      }

      return var13;
   }

   public static boolean waitingForHall(UUID var0) {
      return PENDING.containsKey(var0);
   }

   static void holdSpot(ServerLevel var0, double var1, double var3) {
      ChunkPos var5 = new ChunkPos((int)Math.floor(var1) >> 4, (int)Math.floor(var3) >> 4);
      var0.getChunkSource().addRegionTicket(HALL, var5, 3, var5);
   }

   private static boolean holdChunks(ServerLevel var0, FLPVHangar.Bay var1) {
      if (testNoPreload) {
         return true;
      } else {
         boolean var2 = true;
         double[][] var3 = new double[][]{{var1.vx, var1.vz}, {var1.sx, var1.sz}};

         for (double[] var7 : var3) {
            ChunkPos var8 = new ChunkPos((int)Math.floor(var7[0]) >> 4, (int)Math.floor(var7[1]) >> 4);
            var0.getChunkSource().addRegionTicket(HALL, var8, 3, var8);
            if (var0.getChunkSource().getChunkNow(var8.x, var8.z) == null) {
               var2 = false;
            }
         }

         return var2;
      }
   }

   private static void tickPending(MinecraftServer var0) {
      if (var0.getTickCount() % 2 == 0) {
         for (Entry var2 : new ArrayList<>(PENDING.entrySet())) {
            FLPVHangarSessions.Pending var3 = (FLPVHangarSessions.Pending)var2.getValue();
            ServerPlayer var4 = var0.getPlayerList().getPlayer((UUID)var2.getKey());
            ServerLevel var5 = FLPVHangar.levelOf(var0, var3.bay().dim);
            if (var4 == null || var5 == null || SESSIONS.containsKey(var2.getKey())) {
               PENDING.remove(var2.getKey());
            } else if (holdChunks(var5, var3.bay()) || var0.getTickCount() >= var3.deadline()) {
               PENDING.remove(var2.getKey());
               PRELOADED.add((UUID)var2.getKey());
               String var6 = openAt(var4, var3.terminalGroup(), var3.padX(), var3.padY(), var3.padZ(), var3.padYaw(), var3.air());
               PRELOADED.remove(var2.getKey());
               if (var6 != null) {
                  var4.sendSystemMessage(Component.literal("§c[Ангар] " + var6));
               }
            }
         }
      }
   }

   private static void resendChunks(ServerPlayer var0) {
      try {
         ServerLevel var1 = var0.serverLevel();
         ChunkPos var2 = var0.chunkPosition();

         for (int var3 = -3; var3 <= 3; var3++) {
            for (int var4 = -3; var4 <= 3; var4++) {
               LevelChunk var5 = var1.getChunkSource().getChunkNow(var2.x + var3, var2.z + var4);
               if (var5 != null) {
                  var0.connection.send(new ClientboundLevelChunkWithLightPacket(var5, var1.getLightEngine(), null, null));
               }
            }
         }
      } catch (Throwable var6) {
         FLPV.LOGGER.debug("hangar chunk resend failed", var6);
      }
   }

   private static void retrack(ServerPlayer var0) {
      try {
         var0.serverLevel().getChunkSource().move(var0);
      } catch (Throwable var2) {
         FLPV.LOGGER.debug("hangar retrack failed", var2);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onShowroomEntityJoin(EntityJoinLevelEvent var0) {
      UUID var1 = pendingOwner;
      if (var1 != null && !var0.getLevel().isClientSide() && !(var0.getEntity() instanceof Player)) {
         SHOWROOM_OWNERS.put(var0.getEntity().getUUID(), var1);
      }
   }

   private static void adoptShowroomEntity(MinecraftServer var0, FLPVHangarSessions.Session var1) {
      ServerLevel var2 = FLPVHangar.levelOf(var0, var1.bay.dim);
      if (var2 != null) {
         BuilderEntityExisting var3 = FLPVHangarIv.builderOf(var2, var1.showroom, var1.stageX, var1.stageY, var1.stageZ);
         if (var3 != null) {
            var1.showroomEntity = var3;
            var1.showroomUuid = var3.getUUID().toString();
            SHOWROOM_OWNERS.put(var3.getUUID(), var1.player);
            synchronized (FLPVHangarSessions.class) {
               FLPVHangarSessions.Return var5 = RETURNS.get(var1.player.toString());
               if (var5 != null) {
                  var5.showroom = var1.showroomUuid;
                  var5.showroomDim = var1.bay.dim;
                  saveReturns();
               }
            }
         }
      }
   }

   private static void sweepLeftovers(MinecraftServer var0) {
      if (!STAND_LEFTOVERS.isEmpty() && var0.getTickCount() % 20 == 0) {
         for (Entry var2 : new ArrayList<>(STAND_LEFTOVERS.entrySet())) {
            ServerLevel var3 = FLPVHangar.levelOf(var0, (String)((Object[])var2.getValue())[0]);
            FLPVHangarVehicles.Live var4 = var3 == null ? null : FLPVHangarVehicles.find(var3, (String)var2.getKey());
            if (var4 != null) {
               FLPVHangarVehicles.remove(var4);
            }

            if (var4 != null || var0.getTickCount() > (Integer)((Object[])var2.getValue())[1]) {
               STAND_LEFTOVERS.remove(var2.getKey());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         sweepLeftovers(var0.getServer());
      }

      if (var0.phase == Phase.END && !PENDING.isEmpty()) {
         tickPending(var0.getServer());
      }

      if (var0.phase == Phase.END && !SESSIONS.isEmpty()) {
         MinecraftServer var1 = var0.getServer();
         long var2 = System.currentTimeMillis();

         for (FLPVHangarSessions.Session var5 : new ArrayList<>(SESSIONS.values())) {
            ServerPlayer var6 = var1.getPlayerList().getPlayer(var5.player);
            if (var6 == null) {
               SESSIONS.remove(var5.player);
               clearShowroom(var5);
            } else {
               FLPVHangar.Bay var7 = var5.bay;
               var6.setDeltaMovement(0.0, 0.0, 0.0);
               var6.fallDistance = 0.0F;
               double var8 = var6.getX() - var7.vx;
               double var10 = var6.getY() - var7.vy;
               double var12 = var6.getZ() - var7.vz;
               if (var8 * var8 + var10 * var10 + var12 * var12 > 0.04) {
                  ServerLevel var14 = FLPVHangar.levelOf(var1, var7.dim);
                  if (var14 != null) {
                     var6.teleportTo(var14, var7.vx, var7.vy, var7.vz, var6.getYRot(), var6.getXRot());
                  }
               }

               if (var5.showroom != null && var5.showroomEntity == null) {
                  adoptShowroomEntity(var1, var5);
               }

               if (var1.getTickCount() % 200 == 0) {
                  ServerLevel var15 = FLPVHangar.levelOf(var1, var7.dim);
                  if (var15 != null) {
                     holdChunks(var15, var7);
                  }

                  if (var5.air || !var5.fieldSpot && !FLPVGarageTerminals.hasAir(var5.group)) {
                     FLPVAirPads.hold(var1, var5.group);
                  }
               }

               if (var5.resendLeft > 0 && var1.getTickCount() >= var5.resendAt) {
                  resendChunks(var6);
                  var5.resendLeft--;
                  var5.resendAt = var1.getTickCount() + 60;
               }

               if (var2 - var5.lastSecond >= 1000L) {
                  var5.lastSecond = var2;
                  if (var2 - var5.lastAction > FLPVHangar.config().sessionSeconds * 1000L) {
                     var6.sendSystemMessage(Component.literal("§6[Ангар] §7Вы долго ничего не делали: ангар закрыт."));
                     close(var6, true);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onAttack(LivingAttackEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && SESSIONS.containsKey(var1.getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onHurt(LivingHurtEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && SESSIONS.containsKey(var1.getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         close(var1, true);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         ensureReturns();
         FLPVHangarSessions.Return var6;
         synchronized (FLPVHangarSessions.class) {
            var6 = RETURNS.remove(var1.getUUID().toString());
            if (var6 != null) {
               saveReturns();
            }
         }

         if (var6 != null) {
            if (var6.showroom != null && !var6.showroom.isEmpty()) {
               ServerLevel var7 = FLPVHangar.levelOf(var1.server, var6.showroomDim);
               FLPVHangarVehicles.Live var4 = FLPVHangarVehicles.find(var7, var6.showroom);
               if (var4 != null) {
                  FLPVHangarVehicles.remove(var4);
               } else {
                  STAND_LEFTOVERS.put(var6.showroom, new Object[]{var6.showroomDim, var1.server.getTickCount() + 36000});
               }
            }

            ServerLevel var8 = FLPVHangar.levelOf(var1.server, var6.dim);
            if (var8 != null) {
               var1.teleportTo(var8, var6.x, var6.y, var6.z, var6.yaw, var6.pitch);
            }
         }
      }
   }

   private record Pending(String terminalGroup, double padX, double padY, double padZ, float padYaw, boolean air, FLPVHangar.Bay bay, int deadline) {
   }

   private static final class Return {
      String dim = "";
      double x;
      double y;
      double z;
      float yaw;
      float pitch;
      String showroom = "";
      String showroomDim = "";
   }

   private static final class ReturnsFile {
      Map<String, FLPVHangarSessions.Return> returns = new HashMap<>();
   }

   public static final class Session {
      public final UUID player;
      public final FLPVTeam side;
      public final FLPVHangar.Bay bay;
      public String group;
      public String storeKey;
      public String mode = "personal";
      public String selected = "";
      public boolean payFaction;
      public String showroomUuid = "";
      public EntityVehicleF_Physics showroom;
      public Entity showroomEntity;
      public String previewSub = "";
      public final LinkedHashSet<String> previewKits = new LinkedHashSet<>();
      public final String retDim;
      public final double retX;
      public final double retY;
      public final double retZ;
      public final float retYaw;
      public final float retPitch;
      public final double padX;
      public final double padY;
      public final double padZ;
      public final float padYaw;
      public long lastAction = System.currentTimeMillis();
      public long lastSecond;
      public double stageX;
      public double stageY;
      public double stageZ;
      public int lane;
      public int exitZone = -1;
      public boolean fieldSpot;
      public boolean air;
      public int resendAt;
      public int resendLeft;

      Session(
         UUID var1,
         FLPVTeam var2,
         FLPVHangar.Bay var3,
         String var4,
         double var5,
         double var7,
         double var9,
         float var11,
         float var12,
         double var13,
         double var15,
         double var17,
         float var19
      ) {
         this.player = var1;
         this.side = var2;
         this.bay = var3;
         this.group = var2 == null ? "" : var2.configName();
         this.storeKey = this.group;
         this.retDim = var4;
         this.retX = var5;
         this.retY = var7;
         this.retZ = var9;
         this.retYaw = var11;
         this.retPitch = var12;
         this.padX = var13;
         this.padY = var15;
         this.padZ = var17;
         this.padYaw = var19;
         this.stageX = var3.sx;
         this.stageY = var3.sy;
         this.stageZ = var3.sz;
      }

      public void usePmc(UUID var1) {
         this.group = "pmc";
         this.storeKey = FLPVHangar.storeKeyOf(var1, "pmc");
      }

      public boolean isPmc() {
         return "pmc".equals(this.group);
      }
   }
}
