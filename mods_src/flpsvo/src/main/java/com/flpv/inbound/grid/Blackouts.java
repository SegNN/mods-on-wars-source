package com.flpv.inbound.grid;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.world.WorkClock;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.warhead.Warheads;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.event.level.ChunkEvent.Load;
import net.minecraftforge.event.level.ChunkEvent.Unload;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

public final class Blackouts {
   static final double HIT = 6.0;
   static final double EQUIPMENT_PSI = 4.0;
   private static final double FAILURE_RANGE = 320.0;
   private static final double NUKE_SPEED = 50.0;
   private static final int COMMAND_RESTORE_SPREAD = 200;
   private static final float MIN_BLAST = 2.0F;

   private Blackouts() {
   }

   public static void onExplosion(Detonate var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && (Boolean)InboundConfig.SERVER.gridEnabled.get()) {
         double var3 = var0.getAffectedBlocks().stream().mapToDouble(var1 -> var1.distToCenterSqr(var0.getExplosion().getPosition())).max().orElse(0.0);
         var3 = Math.sqrt(var3);
         if (var0.getExplosion().interactsWithBlocks() && !(var3 < 2.0)) {
            Vec3 var5 = var0.getExplosion().getPosition();
            double var6 = Warheads.chargeOf(var0.getExplosion());
            double var8 = 6.0 + (var6 > 0.0 ? Warheads.breakReach(4.0, var6) : var3);
            ArrayList<Node> var10 = new ArrayList<>();

            for (Node var12 : PowerGrid.get(var2).nodes()) {
               if (Vec3.atCenterOf(var12.pos()).distanceToSqr(var5) <= var8 * var8) {
                  var10.add(var12);
               }
            }

            var10.forEach(var1 -> knockOut(var2, var1));
         }
      }
   }

   public static void knockOut(ServerLevel var0, Node var1) {
      PowerGrid var2 = PowerGrid.get(var0);
      long var3 = var0.getGameTime();
      var2.downOutage(var1.id(), var3)
         .ifPresentOrElse(
            var4 -> {
               if (var4.restoreAt() != Long.MAX_VALUE) {
                  Outage var5 = var4.restoring(restoreAt(var3), restoreSpread());
                  var2.replace(var5);
                  BlackoutWorld.get(var0).onRestore(var5);
               }
            },
            () -> {
               Vec3 var2x = Vec3.atCenterOf(var1.pos());
               blackout(var0, var2x, var1.radius(), speed(), var1.id());
               InboundNetwork.sendToPlayersNear(
                  var0, (ServerPlayer)null, var2x.x, var2x.y, var2x.z, 320.0, new S2C.GridFailure(var2x, var0.random.nextLong())
               );
            }
         );
      Substations.sync(var0, var2, var3);
   }

   public static void nuke(ServerLevel var0, Detonation var1) {
      double var2 = nukeRadius(var1);
      if (!(var2 <= 0.0)) {
         Outage var4 = blackout(var0, var1.burst(), var2, 50.0, -1);
         ArrayList<Node> var5 = new ArrayList<>();

         for (Node var7 : PowerGrid.get(var0).nodes()) {
            if (Math.hypot(var7.pos().getX() + 0.5 - var4.x(), var7.pos().getZ() + 0.5 - var4.z()) <= var4.radius()) {
               var5.add(var7);
            }
         }

         var5.forEach(var1x -> knockOut(var0, var1x));
      }
   }

   public static double nukeRadius(Detonation var0) {
      return InboundConfig.SERVER.gridEnabled.get() && InboundConfig.SERVER.gridNuke.get()
         ? Math.min(var0.radiusMax(), (double)((Integer)InboundConfig.SERVER.gridMaxRadius.get()).intValue())
         : 0.0;
   }

   public static Outage blackout(ServerLevel var0, Vec3 var1, double var2, double var4, int var6) {
      var2 = Math.min(var2, (double)((Integer)InboundConfig.SERVER.gridMaxRadius.get()).intValue());
      long var7 = var0.getGameTime();
      Outage var9 = PowerGrid.get(var0).addOutage(var1.x, var1.z, var2, var7, var4, restoreAt(var7), restoreSpread(), var6);
      BlackoutWorld.get(var0).onOutage(var9);
      Inbound.LOG
         .info(
            "Blackout #{} ({}): {} {}, radius {}, {}",
            new Object[]{
               var9.id(),
               var0.dimension().location(),
               Math.round(var1.x),
               Math.round(var1.z),
               Math.round(var2),
               var9.restoreAt() == Long.MAX_VALUE
                  ? "power will not come back by itself"
                  : String.format(Locale.ROOT, "power returns in %d min", (var9.restoreAt() - var7) / 1200L)
            }
         );
      return var9;
   }

   public static int restore(ServerLevel var0, @Nullable Vec3 var1, double var2) {
      return restore(var0, var1, var2, 200);
   }

   public static int restore(ServerLevel var0, @Nullable Vec3 var1, double var2, int var4) {
      PowerGrid var5 = PowerGrid.get(var0);
      long var6 = var0.getGameTime();
      int var8 = 0;

      for (Outage var10 : List.copyOf(var5.outages())) {
         if (var1 == null || !(Math.hypot(var10.x() - var1.x, var10.z() - var1.z) > var2)) {
            Outage var11;
            if (var10.restoreAt() > var6) {
               var11 = var10.restoring(var6, var4);
            } else {
               long var12 = Math.min((long)var10.restoreSpread(), var6 - var10.restoreAt() + var4);
               if (var12 >= var10.restoreSpread()) {
                  continue;
               }

               var11 = var10.restoring(var10.restoreAt(), (int)var12);
            }

            var5.replace(var11);
            var5.swept(var10.id(), true, Long.MIN_VALUE);
            BlackoutWorld.get(var0).onRestore(var11);
            Inbound.LOG.info("Blackout #{} ({}): power restored by command", var10.id(), var0.dimension().location());
            var8++;
         }
      }

      Substations.sync(var0, var5, var6);
      return var8;
   }

   private static double speed() {
      return (Double)InboundConfig.SERVER.gridCascadeSpeed.get() / 20.0;
   }

   private static long restoreAt(long var0) {
      int var2 = (Integer)InboundConfig.SERVER.gridRestoreMinutes.get();
      return var2 == 0 ? Long.MAX_VALUE : var0 + var2 * 1200L;
   }

   private static int restoreSpread() {
      return (Integer)InboundConfig.SERVER.gridRestoreSpread.get() * 20;
   }

   public static void work(MinecraftServer var0, List<ServerLevel> var1, WorkClock var2) {
      boolean var3 = var0.getTickCount() % 100 == 0 && ModList.get().isLoaded("sable");
      boolean var4 = var0.getTickCount() % 20 == 0;

      for (ServerLevel var6 : var1) {
         PowerGrid var7 = PowerGrid.get(var6);
         if (var4) {
            Substations.sync(var6, var7, var6.getGameTime());
         }

         List var8 = var3 ? SubLevels.all(var6) : List.of();
         if (!var8.isEmpty()) {
            BlackoutWorld.get(var6).relightPlots(var6, var8);
         }

         if (!var7.outages().isEmpty() || ModAttachments.has(var6, ModAttachments.BLACKOUT_WORLD) && BlackoutWorld.get(var6).busy()) {
            BlackoutWorld.get(var6).tick(var6, var2);
         }
      }
   }

   public static boolean pending(MinecraftServer var0) {
      for (ServerLevel var2 : var0.getAllLevels()) {
         if (ModAttachments.has(var2, ModAttachments.BLACKOUT_WORLD) && BlackoutWorld.get(var2).busy()) {
            return true;
         }
      }

      return false;
   }

   public static WorkClock clock(MinecraftServer var0) {
      return ModAttachments.get(var0.overworld(), ModAttachments.GRID_CLOCK);
   }

   public static WorkClock newClock() {
      return WorkClock.decaying(0.5);
   }

   public static void useClock(MinecraftServer var0, WorkClock var1) {
      ModAttachments.set(var0.overworld(), ModAttachments.GRID_CLOCK, var1);
   }

   public static void onChunkLoad(Load var0) {
      if (var0.getLevel() instanceof ServerLevel var2
         && var0.getChunk() instanceof LevelChunk var4
         && (
            ModAttachments.has(var4, ModAttachments.GRID_DARK)
               || PowerGrid.get(var2).covered(var4.getPos().x, var4.getPos().z)
               || ChunkLights.anyUnlit(var4.getSections())
         )) {
         BlackoutWorld.get(var2).enqueue(var4.getPos().toLong());
      }

      if (var0.getLevel() instanceof ServerLevel var6 && var0.getChunk() instanceof LevelChunk var8 && ModAttachments.has(var6, ModAttachments.BLACKOUT_WORLD)) {
         BlackoutWorld.get(var6).neighbourLoaded(var8.getPos());
      }
   }

   public static void onChunkUnload(Unload var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && ModAttachments.has(var2, ModAttachments.BLACKOUT_WORLD)) {
         BlackoutWorld.get(var2).forget(var0.getChunk().getPos().toLong());
      }
   }

   public static void onBlockPlaced(EntityPlaceEvent var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && GridLights.isLit(var0.getPlacedBlock())) {
         BlockPos var3 = var0.getPos();
         if (PowerGrid.get(var2).dark(var3.getX() >> 4, var3.getZ() >> 4, var2.getGameTime())) {
            BlackoutWorld.get(var2).lampPlaced(var2, var3);
         }
      }
   }
}
