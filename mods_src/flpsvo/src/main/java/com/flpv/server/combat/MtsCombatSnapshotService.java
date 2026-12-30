package com.flpv.server.combat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.BoundingBoxHitResult;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityPlacedPart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONCollisionGroup;
import minecrafttransportsimulator.jsondefs.JSONCollisionGroup.CollisionType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

public final class MtsCombatSnapshotService {
   private static final long HISTORY_MS = 650L;
   private static final double CELL_SIZE = 32.0;
   private static final int MAX_QUERY_CELLS = 4096;
   private static final ExecutorService WORKERS = Executors.newFixedThreadPool(
      Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 2)), new MtsCombatSnapshotService.CombatThreadFactory()
   );
   private static final Map<ResourceKey<Level>, MtsCombatSnapshotService.Timeline> TIMELINES = new ConcurrentHashMap<>();
   private static final Map<UUID, MtsCombatSnapshotService.SnapshotHit> PENDING_TACZ_HITS = new ConcurrentHashMap<>();

   private MtsCombatSnapshotService() {
   }

   public static void capture(MinecraftServer var0) {
      if (ModList.get().isLoaded("mts")) {
         long var1 = System.currentTimeMillis();
         PENDING_TACZ_HITS.entrySet().removeIf(var2 -> var1 - var2.getValue().createdAt > 2000L);

         for (ServerLevel var4 : var0.getAllLevels()) {
            MtsCombatSnapshotService.Timeline var5 = TIMELINES.computeIfAbsent(var4.dimension(), var0x -> new MtsCombatSnapshotService.Timeline());
            if (var5.buildPending.compareAndSet(false, true)) {
               List var6 = captureBoxes(var4);
               WORKERS.execute(() -> {
                  try {
                     var5.publish(new MtsCombatSnapshotService.WorldSnapshot(var1, var6));
                  } finally {
                     var5.buildPending.set(false);
                  }
               });
            }
         }
      }
   }

   public static MtsCombatSnapshotService.SnapshotHit findTaczHit(Projectile var0, Vec3 var1, Vec3 var2) {
      if (!(var0.level() instanceof ServerLevel)) {
         return null;
      } else {
         MtsCombatSnapshotService.Timeline var3 = TIMELINES.get(var0.level().dimension());
         if (var3 == null) {
            return null;
         } else {
            long var4 = calculateRewindMs(var0);
            MtsCombatSnapshotService.WorldSnapshot var6 = var3.closestTo(System.currentTimeMillis() - var4);
            if (var6 == null) {
               return null;
            } else {
               AEntityF_Multipart var7 = getIgnoredMultipart(var0.getOwner());
               MtsCombatSnapshotService.SnapshotHit var8 = var6.raycast(var1, var2, var7);
               if (var8 != null) {
                  PENDING_TACZ_HITS.put(var0.getUUID(), var8);
               }

               return var8;
            }
         }
      }
   }

   public static Collection<BoundingBoxHitResult> consumeTaczHit(Projectile var0, AEntityF_Multipart<?> var1) {
      MtsCombatSnapshotService.SnapshotHit var2 = PENDING_TACZ_HITS.remove(var0.getUUID());
      return var2 != null && var2.multipart == var1 && var1.allCollisionBoxes.contains(var2.sourceBox)
         ? Collections.singletonList(
            new BoundingBoxHitResult(var2.sourceBox, new Point3D(var2.hitPosition.x, var2.hitPosition.y, var2.hitPosition.z), null)
         )
         : null;
   }

   public static Collection<BoundingBoxHitResult> consumeTaczHitChain(Projectile var0, AEntityF_Multipart<?> var1) {
      MtsCombatSnapshotService.SnapshotHit var2 = PENDING_TACZ_HITS.remove(var0.getUUID());
      if (var2 != null && var2.multipart == var1 && var1.allCollisionBoxes.contains(var2.sourceBox)) {
         List<MtsCombatSnapshotService.SnapshotHit> var3 = var2.chain != null && !var2.chain.isEmpty() ? var2.chain : Collections.singletonList(var2);
         ArrayList<BoundingBoxHitResult> var4 = new ArrayList<>(var3.size());

         for (MtsCombatSnapshotService.SnapshotHit var6 : var3) {
            if (var1.allCollisionBoxes.contains(var6.sourceBox)) {
               var4.add(
                  new BoundingBoxHitResult(var6.sourceBox, new Point3D(var6.hitPosition.x, var6.hitPosition.y, var6.hitPosition.z), null)
               );
            }
         }

         return var4.isEmpty() ? null : var4;
      } else {
         return null;
      }
   }

   private static List<MtsCombatSnapshotService.BoxSnapshot> captureBoxes(ServerLevel var0) {
      WrapperWorld var1 = WrapperWorld.getWrapperFor(var0);
      if (var1 == null) {
         return Collections.emptyList();
      } else {
         ArrayList var2 = new ArrayList();
         captureMultiparts(var2, var1.getEntitiesOfType(EntityVehicleF_Physics.class));
         captureMultiparts(var2, var1.getEntitiesOfType(EntityPlacedPart.class));
         return var2;
      }
   }

   private static void captureMultiparts(List<MtsCombatSnapshotService.BoxSnapshot> var0, Iterable<? extends AEntityF_Multipart<?>> var1) {
      for (AEntityF_Multipart<?> var3 : var1) {
         BuilderEntityExisting var4 = InterfaceInterface.toExternal(var3);
         if (var4 != null && var4.isAlive()) {
            for (BoundingBox var6 : var3.allCollisionBoxes) {
               if (var6.collisionTypes.contains(CollisionType.ATTACK) || var6.collisionTypes.contains(CollisionType.BULLET)) {
                  var0.add(
                     new MtsCombatSnapshotService.BoxSnapshot(
                        var3,
                        var4,
                        var6,
                        var6.globalCenter.x - var6.widthRadius,
                        var6.globalCenter.y - var6.heightRadius,
                        var6.globalCenter.z - var6.depthRadius,
                        var6.globalCenter.x + var6.widthRadius,
                        var6.globalCenter.y + var6.heightRadius,
                        var6.globalCenter.z + var6.depthRadius
                     )
                  );
               }
            }
         }
      }
   }

   private static long calculateRewindMs(Projectile var0) {
      if (var0.tickCount <= 2 && var0.getOwner() instanceof ServerPlayer) {
         ServerPlayer var1 = (ServerPlayer)var0.getOwner();
         long var2 = Math.max(0L, (long)Math.min(500, var1.latency));
         long var4 = 50L;
         long[] var6 = var1.server.tickTimes;
         if (var6 != null && var6.length > 0) {
            long var7 = 0L;

            for (long var12 : var6) {
               var7 += var12;
            }

            var4 = Math.max(0L, Math.min(100L, Math.round((double)var7 / var6.length / 1000000.0)));
         }

         return Math.min(500L, var2 / 2L + var4);
      } else {
         return 0L;
      }
   }

   private static AEntityF_Multipart<?> getIgnoredMultipart(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            AEntityB_Existing var1 = WrapperEntity.getWrapperFor(var0).getEntityRiding();
            if (var1 instanceof APart) {
               return ((APart)var1).masterEntity;
            } else {
               return var1 instanceof AEntityF_Multipart ? (AEntityF_Multipart)var1 : null;
            }
         } catch (Throwable var2) {
            return null;
         }
      }
   }

   private static int cell(double var0) {
      return (int)Math.floor(var0 / 32.0);
   }

   private static long cellKey(int var0, int var1, int var2) {
      return (var0 & 2097151L) << 42 | (var1 & 2097151L) << 21 | var2 & 2097151L;
   }

   private static final class BoxSnapshot {
      private final AEntityF_Multipart<?> multipart;
      private final Entity externalEntity;
      private final BoundingBox sourceBox;
      private final double minX;
      private final double minY;
      private final double minZ;
      private final double maxX;
      private final double maxY;
      private final double maxZ;

      private BoxSnapshot(
         AEntityF_Multipart<?> var1, Entity var2, BoundingBox var3, double var4, double var6, double var8, double var10, double var12, double var14
      ) {
         this.multipart = var1;
         this.externalEntity = var2;
         this.sourceBox = var3;
         this.minX = var4;
         this.minY = var6;
         this.minZ = var8;
         this.maxX = var10;
         this.maxY = var12;
         this.maxZ = var14;
      }

      private MtsCombatSnapshotService.SnapshotHit intersect(Vec3 var1, Vec3 var2) {
         double[] var3 = new double[]{0.0, 1.0};
         if (clip(var1.x, var2.x - var1.x, this.minX, this.maxX, var3)
            && clip(var1.y, var2.y - var1.y, this.minY, this.maxY, var3)
            && clip(var1.z, var2.z - var1.z, this.minZ, this.maxZ, var3)) {
            double var4 = var3[0];
            return new MtsCombatSnapshotService.SnapshotHit(this, var1.add(var2.subtract(var1).scale(var4)), var4);
         } else {
            return null;
         }
      }

      private static boolean clip(double var0, double var2, double var4, double var6, double[] var8) {
         if (!(Math.abs(var2) < 1.0E-9)) {
            double var9 = (var4 - var0) / var2;
            double var11 = (var6 - var0) / var2;
            if (var9 > var11) {
               double var13 = var9;
               var9 = var11;
               var11 = var13;
            }

            var8[0] = Math.max(var8[0], var9);
            var8[1] = Math.min(var8[1], var11);
            return var8[0] <= var8[1];
         } else {
            return var0 >= var4 && var0 <= var6;
         }
      }
   }

   private static final class CombatThreadFactory implements ThreadFactory {
      private int index;

      @Override
      public synchronized Thread newThread(Runnable var1) {
         Thread var2 = new Thread(var1, "FLPV-Combat-Worker-" + ++this.index);
         var2.setDaemon(true);
         var2.setPriority(4);
         return var2;
      }
   }

   public static final class SnapshotHit {
      private final AEntityF_Multipart<?> multipart;
      private final Entity externalEntity;
      private final BoundingBox sourceBox;
      private final Vec3 hitPosition;
      private final double distanceFactor;
      private final long createdAt;
      private List<MtsCombatSnapshotService.SnapshotHit> chain;

      private SnapshotHit(MtsCombatSnapshotService.BoxSnapshot var1, Vec3 var2, double var3) {
         this.multipart = var1.multipart;
         this.externalEntity = var1.externalEntity;
         this.sourceBox = var1.sourceBox;
         this.hitPosition = var2;
         this.distanceFactor = var3;
         this.createdAt = System.currentTimeMillis();
      }

      public Entity externalEntity() {
         return this.externalEntity;
      }

      public Vec3 hitPosition() {
         return this.hitPosition;
      }
   }

   private static final class Timeline {
      private final AtomicBoolean buildPending = new AtomicBoolean();
      private final Deque<MtsCombatSnapshotService.WorldSnapshot> snapshots = new ArrayDeque<>();

      private synchronized void publish(MtsCombatSnapshotService.WorldSnapshot var1) {
         this.snapshots.addLast(var1);
         long var2 = var1.timestamp - 650L;

         while (!this.snapshots.isEmpty() && this.snapshots.peekFirst().timestamp < var2) {
            this.snapshots.removeFirst();
         }
      }

      private synchronized MtsCombatSnapshotService.WorldSnapshot closestTo(long var1) {
         MtsCombatSnapshotService.WorldSnapshot var3 = null;
         long var4 = Long.MAX_VALUE;

         for (MtsCombatSnapshotService.WorldSnapshot var7 : this.snapshots) {
            long var8 = Math.abs(var7.timestamp - var1);
            if (var8 < var4) {
               var3 = var7;
               var4 = var8;
            }
         }

         return var3;
      }
   }

   private static final class WorldSnapshot {
      private final long timestamp;
      private final Map<Long, List<MtsCombatSnapshotService.BoxSnapshot>> cells = new HashMap<>();

      private WorldSnapshot(long var1, List<MtsCombatSnapshotService.BoxSnapshot> var3) {
         this.timestamp = var1;

         for (MtsCombatSnapshotService.BoxSnapshot var5 : var3) {
            for (int var6 = MtsCombatSnapshotService.cell(var5.minX); var6 <= MtsCombatSnapshotService.cell(var5.maxX); var6++) {
               for (int var7 = MtsCombatSnapshotService.cell(var5.minY); var7 <= MtsCombatSnapshotService.cell(var5.maxY); var7++) {
                  for (int var8 = MtsCombatSnapshotService.cell(var5.minZ); var8 <= MtsCombatSnapshotService.cell(var5.maxZ); var8++) {
                     this.cells.computeIfAbsent(MtsCombatSnapshotService.cellKey(var6, var7, var8), var0 -> new ArrayList<>()).add(var5);
                  }
               }
            }
         }
      }

      private static List<MtsCombatSnapshotService.SnapshotHit> chainOf(
         MtsCombatSnapshotService.SnapshotHit var0, List<MtsCombatSnapshotService.SnapshotHit> var1
      ) {
         ArrayList<MtsCombatSnapshotService.SnapshotHit> var2 = new ArrayList<>();

         for (MtsCombatSnapshotService.SnapshotHit var4 : var1) {
            if (var4.multipart == var0.multipart) {
               var2.add(var4);
            }
         }

         var2.sort(Comparator.comparingDouble(var0x -> var0x.distanceFactor));
         ArrayList var8 = new ArrayList();
         HashSet var9 = new HashSet();

         for (MtsCombatSnapshotService.SnapshotHit var6 : var2) {
            JSONCollisionGroup var7 = var6.sourceBox.groupDef;
            if (var7 == null || var9.add(var7)) {
               var8.add(var6);
            }
         }

         return var8;
      }

      private MtsCombatSnapshotService.SnapshotHit raycast(Vec3 var1, Vec3 var2, AEntityF_Multipart<?> var3) {
         int var4 = MtsCombatSnapshotService.cell(Math.min(var1.x, var2.x));
         int var5 = MtsCombatSnapshotService.cell(Math.min(var1.y, var2.y));
         int var6 = MtsCombatSnapshotService.cell(Math.min(var1.z, var2.z));
         int var7 = MtsCombatSnapshotService.cell(Math.max(var1.x, var2.x));
         int var8 = MtsCombatSnapshotService.cell(Math.max(var1.y, var2.y));
         int var9 = MtsCombatSnapshotService.cell(Math.max(var1.z, var2.z));
         long var10 = (long)(var7 - var4 + 1) * (var8 - var5 + 1) * (var9 - var6 + 1);
         if (var10 > 4096L) {
            return null;
         } else {
            HashSet<MtsCombatSnapshotService.BoxSnapshot> var12 = new HashSet<>();

            for (int var13 = var4; var13 <= var7; var13++) {
               for (int var14 = var5; var14 <= var8; var14++) {
                  for (int var15 = var6; var15 <= var9; var15++) {
                     List<MtsCombatSnapshotService.BoxSnapshot> var16 = this.cells.get(MtsCombatSnapshotService.cellKey(var13, var14, var15));
                     if (var16 != null) {
                        var12.addAll(var16);
                     }
                  }
               }
            }

            MtsCombatSnapshotService.SnapshotHit var18 = null;
            ArrayList<MtsCombatSnapshotService.SnapshotHit> var19 = new ArrayList<>();

            for (MtsCombatSnapshotService.BoxSnapshot var21 : var12) {
               if (var21.multipart != var3) {
                  MtsCombatSnapshotService.SnapshotHit var17 = var21.intersect(var1, var2);
                  if (var17 != null) {
                     var19.add(var17);
                     if (var18 == null || var17.distanceFactor < var18.distanceFactor) {
                        var18 = var17;
                     }
                  }
               }
            }

            if (var18 != null) {
               var18.chain = chainOf(var18, var19);
            }

            return var18;
         }
      }
   }
}
