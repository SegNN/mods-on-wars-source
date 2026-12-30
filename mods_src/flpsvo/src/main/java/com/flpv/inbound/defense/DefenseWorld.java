package com.flpv.inbound.defense;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.entity.InterceptorEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.strike.FarFlights;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.strike.VirtualFlights;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class DefenseWorld {
   private final List<Interceptor> flights = new ArrayList<>();
   private final Map<UUID, Interceptor> engaged = new HashMap<>();
   private final Map<String, Map<UUID, Long>> alerted = new HashMap<>();
   private final Map<String, Long> alertSound = new HashMap<>();
   private long snapshotTick = Long.MIN_VALUE;
   private List<StrikeProjectile> snapshot = List.of();

   public static DefenseWorld get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.DEFENSE_WORLD);
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && ModAttachments.has(var2, ModAttachments.DEFENSE_WORLD)) {
         DefenseWorld var3 = get(var2);
         var3.snapshot = List.of();
         var3.snapshotTick = Long.MIN_VALUE;
         if (var2.getGameTime() % 200L == 0L) {
            var3.forget(var2.getGameTime());
         }

         var3.tick(var2);
      }
   }

   private void forget(long var1) {
      for (Map<UUID, Long> var4 : this.alerted.values()) {
         var4.values().removeIf(var2 -> var1 - var2 > 200L);
      }

      this.alerted.values().removeIf(Map::isEmpty);
      this.alertSound.values().removeIf(var2 -> var1 - var2 >= 100L);
   }

   List<StrikeProjectile> projectiles(ServerLevel var1) {
      long var2 = var1.getGameTime();
      if (var2 != this.snapshotTick) {
         this.snapshot = StrikeWorld.projectiles(var1);
         this.snapshotTick = var2;
      }

      return this.snapshot;
   }

   @Nullable
   StrikeProjectile find(ServerLevel var1, UUID var2) {
      if (var1.getEntity(var2) instanceof StrikeProjectile var4 && !var4.isRemoved()) {
         return var4;
      } else {
         for (StrikeProjectile var5 : VirtualFlights.get(var1).flights()) {
            if (var5.getUUID().equals(var2) && !var5.isRemoved()) {
               return var5;
            }
         }

         return null;
      }
   }

   public boolean engaged(UUID var1) {
      return this.engaged.containsKey(var1);
   }

   public List<Interceptor> flights() {
      return Collections.unmodifiableList(this.flights);
   }

   Map<UUID, Long> alerted(String var1) {
      return this.alerted.computeIfAbsent(var1, var0 -> new HashMap<>());
   }

   boolean alertSound(String var1, long var2, int var4) {
      Long var5 = this.alertSound.get(var1);
      if (var5 != null && var2 - var5 < var4) {
         return false;
      } else {
         this.alertSound.put(var1, var2);
         return true;
      }
   }

   Interceptor launch(ServerLevel var1, Vec3 var2, Radar.Track var3, @Nullable UUID var4, String var5, InterceptorSpec var6) {
      Interceptor var7 = new Interceptor(var6, var3.id(), var4, var5, var2, Interceptor.railDirection(var2, var3.position(), var6));
      this.flights.add(var7);
      this.engaged.put(var3.id(), var7);
      Inbound.LOG.debug("SAM {} fired at {} {}, range {} blocks", new Object[]{var5, var3.projectile().getType().getDescriptionId(), var3.id(), (int)var3.distance()});
      show(var1, var7);
      return var7;
   }

   private void tick(ServerLevel var1) {
      if (!this.flights.isEmpty()) {
         for (Interceptor var3 : new ArrayList<>(this.flights)) {
            try {
               var3.tick(var1, this);
            } catch (RuntimeException var5) {
               Inbound.LOG.error("Interceptor at {} failed with an exception and was removed", BlockPos.containing(var3.position()), var5);
               this.end(var3, Interceptor.End.LOST);
            }

            if (!var3.done()) {
               show(var1, var3);
            }
         }
      }
   }

   void burst(ServerLevel var1, Interceptor var2, Vec3 var3, @Nullable StrikeProjectile var4, Interceptor.End var5) {
      boolean var6 = var5 == Interceptor.End.KILL && var4 != null;
      if (var6) {
         var4.intercepted(var1, "SAM " + var2.launcher());
      }

      Inbound.LOG.debug("Interceptor from SAM {} against {}: {} at {}", new Object[]{var2.launcher(), var2.target(), var5, BlockPos.containing(var3)});
      InboundNetwork.sendToPlayersNear(
         var1,
         (ServerPlayer)null,
         var3.x,
         var3.y,
         var3.z,
         ((Integer)InboundConfig.SERVER.farRange.get()).intValue(),
         new S2C.Intercept(var3, var6, var6 ? Optional.of(var4.getUUID()) : Optional.empty(), var1.random.nextLong())
      );
      FarFlights.endInterceptor(var1, var2, var3);
      this.end(var2, var5);
   }

   private void end(Interceptor var1, Interceptor.End var2) {
      var1.finish(var2);
      this.flights.remove(var1);
      this.engaged.remove(var1.target(), var1);
      InterceptorEntity var3 = var1.view();
      if (var3 != null) {
         var3.discard();
      }

      var1.setView((InterceptorEntity)null);
   }

   private static void show(ServerLevel var0, Interceptor var1) {
      BlockPos var2 = BlockPos.containing(var1.position());
      boolean var3 = Terrain.ready(var0, var2) && var0.isPositionEntityTicking(var2);
      InterceptorEntity var4 = var1.view();
      if (var4 != null && (var4.isRemoved() || !var3)) {
         var4.discard();
         var1.setView((InterceptorEntity)null);
         var4 = null;
      }

      if (var3) {
         if (var4 != null) {
            var4.follow(var1);
         } else {
            var4 = InterceptorEntity.of(var0, var1);
            if (var0.addFreshEntity(var4)) {
               var1.setView(var4);
            }
         }
      }
   }

   public void clear() {
      for (Interceptor var2 : new ArrayList<>(this.flights)) {
         this.end(var2, Interceptor.End.LOST);
      }

      this.alerted.clear();
      this.alertSound.clear();
   }
}
