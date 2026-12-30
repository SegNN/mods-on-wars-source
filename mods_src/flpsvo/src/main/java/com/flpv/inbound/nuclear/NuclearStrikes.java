package com.flpv.inbound.nuclear;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.entity.IcbmEntity;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.radiation.FlashEyes;
import com.flpv.inbound.nuclear.radiation.RadiationTicker;
import com.flpv.inbound.nuclear.world.NuclearWorld;
import com.flpv.inbound.nuclear.world.WorkClock;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.strike.AreaLoader;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.Local;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.warhead.Warheads;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.level.ChunkEvent.Load;
import net.minecraftforge.event.level.ChunkEvent.Unload;
import net.minecraftforge.event.level.ChunkWatchEvent.Watch;
import org.jetbrains.annotations.Nullable;

public final class NuclearStrikes {
   public static final int GIVE_UP_TICKS = 600;
   private static final int GROUND_AREA = 4;
   private static final TicketType<UUID> GROUND = TicketType.<UUID>create("inbound_nuclear_ground", Comparator.naturalOrder());
   private static final long SLOW_TICK_NS = 50000000L;
   private static final Set<ResourceKey<Level>> WIPED = new HashSet<>();

   private NuclearStrikes() {
   }

   public static boolean launch(ServerLevel var0, Vec3 var1, double var2, boolean var4, @Nullable ServerPlayer var5) {
      return launch(var0, var1, false, var2, var4, var5);
   }

   public static boolean launch(ServerLevel var0, Vec3 var1, boolean var2, double var3, boolean var5, @Nullable ServerPlayer var6) {
      return launch(var0, var1, var2, var3, var5, var6, (Integer)InboundConfig.SERVER.nukeFlightTime.get());
   }

   public static boolean launch(ServerLevel var0, Vec3 var1, boolean var2, double var3, boolean var5, @Nullable ServerPlayer var6, int var7) {
      return launch(var0, var1, var2, var3, var5, var6, var7, 0);
   }

   public static boolean launch(ServerLevel var0, Vec3 var1, boolean var2, double var3, boolean var5, @Nullable ServerPlayer var6, int var7, int var8) {
      return var6 == null
         ? launchFrom(var0, var1, var2, var3, var5, (Vec3)null, 0.0F, (UUID)null, var7, var8)
         : launchFrom(var0, var1, var2, var3, var5, var6.position(), var6.getYRot(), var6.getUUID(), var7, var8);
   }

   public static boolean launchFrom(ServerLevel var0, Vec3 var1, double var2, boolean var4, @Nullable Vec3 var5, float var6, @Nullable UUID var7) {
      return launchFrom(var0, var1, false, var2, var4, var5, var6, var7, (Integer)InboundConfig.SERVER.nukeFlightTime.get(), 0);
   }

   private static boolean launchFrom(
      ServerLevel var0, Vec3 var1, boolean var2, double var3, boolean var5, @Nullable Vec3 var6, float var7, @Nullable UUID var8, int var9, int var10
   ) {
      if ((Boolean)InboundConfig.SERVER.nukeEnabled.get() && var10 > 0) {
         var3 = Math.min(var3, (double)((Integer)InboundConfig.SERVER.nukeMaxYield.get()).intValue());
         if (var6 == null) {
            schedule(var0, var1, var2, var3, var5, var1, var8, var9, var10);
            return true;
         } else {
            Vec3 var11 = Local.horizontal(var7).scale(-30.0);
            int var12 = Mth.floor(var6.x + var11.x);
            int var13 = Mth.floor(var6.z + var11.z);
            Vec3 var14 = new Vec3(var12 + 0.5, Terrain.height(var0, Types.MOTION_BLOCKING_NO_LEAVES, var12, var13), var13 + 0.5);
            IcbmEntity var15 = (IcbmEntity)((EntityType)ModEntities.ICBM.get()).create(var0);
            if (var15 == null) {
               return false;
            } else {
               var15.prepare(var14, var1, var8);
               var15.conventional(var10 > 0);
               if (!var0.addFreshEntity(var15)) {
                  return false;
               } else {
                  schedule(var0, var1, var2, var3, var5, var14, var8, var9, var10);
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   private static void schedule(ServerLevel var0, Vec3 var1, boolean var2, double var3, boolean var5, Vec3 var6, @Nullable UUID var7, int var8, int var9) {
      NuclearEvents var10 = NuclearEvents.get(var0);
      long var11 = var0.getGameTime();
      NuclearEvents.ScheduledStrike var13 = new NuclearEvents.ScheduledStrike(
         var10.nextId(), var1, var3, var5, var11, var11 + var8, var6, Optional.ofNullable(var7), var2, var9
      );
      var10.schedule(var13);
      holdGround(var0, var13, true);
      Inbound.LOG
         .info(
            "ICBM #{}: {} kt at {} {} {}, detonation in {} s",
            new Object[]{
               var13.id(),
               Math.round(var3),
               Mth.floor(var1.x),
               Mth.floor(var1.y),
               Mth.floor(var1.z),
               (var13.detonateTime() - var11) / 20L
            }
         );
      if (var9 == 0) {
         for (ServerPlayer var15 : var0.players()) {
            InboundNetwork.sendToPlayer(var15, warning(var13, var15));
         }
      }
   }

   public static S2C.NukeWarning warning(NuclearEvents.ScheduledStrike var0, ServerPlayer var1) {
      double var2 = ((Integer)InboundConfig.SERVER.nukeWarningRadius.get()).intValue();
      boolean var4 = var1.position().distanceToSqr(var0.target()) <= var2 * var2;
      boolean var5 = var0.owner().map(var1.getUUID()::equals).orElse(false);
      return new S2C.NukeWarning(
         var0.id(),
         var0.target(),
         var0.launchPos(),
         var0.launchTime(),
         var0.detonateTime(),
         var0.yieldKt(),
         var0.airBurst(),
         var4,
         var5,
         (float)InboundConfig.SERVER.effectsScale()
      );
   }

   @Nullable
   public static Detonation detonateNow(ServerLevel var0, Vec3 var1, double var2, boolean var4, @Nullable UUID var5) {
      var2 = Math.min(var2, (double)((Integer)InboundConfig.SERVER.nukeMaxYield.get()).intValue());
      if (groundLoaded(var0, var1)) {
         return NuclearWarhead.detonate(var0, var1, var2, var4, var5);
      } else {
         NuclearEvents var6 = NuclearEvents.get(var0);
         long var7 = var0.getGameTime();
         var6.schedule(new NuclearEvents.ScheduledStrike(var6.nextId(), var1, var2, var4, var7, var7, var1, Optional.ofNullable(var5), false));
         return null;
      }
   }

   public static int clear(ServerLevel var0) {
      for (NuclearEvents.ScheduledStrike var2 : NuclearEvents.get(var0).scheduled()) {
         holdGround(var0, var2, false);
      }

      int var3 = NuclearEvents.get(var0).clear();
      NuclearWorld.get(var0).clear(var0);
      sync(var0);
      return var3;
   }

   private static boolean groundLoaded(ServerLevel var0, Vec3 var1) {
      return Terrain.ready(var0, BlockPos.containing(var1));
   }

   private static void holdGround(ServerLevel var0, NuclearEvents.ScheduledStrike var1, boolean var2) {
      AreaLoader.Area var3 = new AreaLoader.Area(GROUND, new ChunkPos(BlockPos.containing(var1.target())), 4, new UUID(0L, var1.id()), false);
      if (var2) {
         StrikeWorld.get(var0).areas().hold(var0, var3);
      } else {
         StrikeWorld.get(var0).areas().release(var0, var3);
      }
   }

   public static void work(List<ServerLevel> var0, WorkClock var1) {
      for (ServerLevel var3 : var0) {
         tick(var3, var1);
      }
   }

   public static boolean pending(MinecraftServer var0) {
      for (ServerLevel var2 : var0.getAllLevels()) {
         if (ModAttachments.has(var2, ModAttachments.NUCLEAR_WORLD) && NuclearWorld.get(var2).busy()) {
            return true;
         }
      }

      return false;
   }

   private static void tick(ServerLevel var0, WorkClock var1) {
      if (WIPED.add(var0.dimension())) {
         NuclearEvents var2 = NuclearEvents.get(var0);
         if (!var2.detonations().isEmpty() || !var2.scheduled().isEmpty() || !var2.past().isEmpty()) {
            int var3 = var2.past().size() + clear(var0);
            Inbound.LOG.info("FPSVO: the nuclear weapons are cut, {} old strikes/blasts of {} wiped", var3, var0.dimension().location());
         }
      }

      long var11 = System.nanoTime();
      NuclearEvents var4 = NuclearEvents.get(var0);
      long var5 = var0.getGameTime();
      ArrayList<NuclearEvents.ScheduledStrike> var7 = new ArrayList<>();

      for (NuclearEvents.ScheduledStrike var9 : var4.scheduled()) {
         boolean var10 = groundLoaded(var0, var9.target());
         holdGround(var0, var9, true);
         if (var5 >= var9.detonateTime() && (var10 || var5 - var9.detonateTime() > 600L)) {
            var7.add(var9);
         }
      }

      for (NuclearEvents.ScheduledStrike var13 : var7) {
         var4.unschedule(var13);
         holdGround(var0, var13, false);
         Vec3 var14 = var13.surface() ? NuclearWarhead.surfaceAt(var0, var13.target()) : var13.target();
         if (var13.highExplosiveKg() > 0) {
            if (groundLoaded(var0, var14)) {
               Warheads.heavyImpact(var0, var14, var13.highExplosiveKg(), var13.owner().orElse((UUID)null));
            }
         } else {
            NuclearWarhead.detonate(var0, var14, var13.yieldKt(), var13.airBurst(), var13.owner().orElse((UUID)null));
         }
      }
   }

   public static void onChunkLoad(Load var0) {
   }

   public static void onEntityJoin(EntityJoinLevelEvent var0) {
   }

   public static void onChunkUnload(Unload var0) {
   }

   public static void onChunkSent(Watch var0) {
   }

   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         sync(var2);
         RadiationTicker.sync(var2);
         FlashEyes.sync(var2);
      }
   }

   public static void onChangeDimension(PlayerChangedDimensionEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         sync(var2);
         RadiationTicker.sync(var2);
         FlashEyes.sync(var2);
      }
   }

   public static void onRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         sync(var2);
         RadiationTicker.sync(var2);
         FlashEyes.sync(var2);
      }
   }

   private static void sync(ServerPlayer var0) {
      NuclearEvents var1 = NuclearEvents.get(var0.serverLevel());
      InboundNetwork.sendToPlayer(
         var0,
         new S2C.NukeSync(
            List.copyOf(var1.detonations()),
            var1.scheduled().stream().filter(var0x -> var0x.highExplosiveKg() == 0).map(var1x -> warning(var1x, var0)).toList()
         )
      );
   }

   private static void sync(ServerLevel var0) {
      for (ServerPlayer var2 : var0.players()) {
         sync(var2);
      }
   }

   public static Vec3 ground(ServerLevel var0, Vec3 var1) {
      Terrain.Surface var2 = Terrain.estimate(
         var0, Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(var1.x), Mth.floor(var1.z), Terrain.Allowed.CHUNK
      );
      return var2.known() ? new Vec3(var1.x, Math.min(var1.y, (double)var2.y()), var1.z) : var1;
   }
}
