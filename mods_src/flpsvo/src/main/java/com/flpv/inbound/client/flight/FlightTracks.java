package com.flpv.inbound.client.flight;

import com.flpv.inbound.entity.BomberEntity;
import com.flpv.inbound.entity.InterceptorEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.strike.WeaponType;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

public final class FlightTracks {
   private static final Map<UUID, FlightTrack> TRACKS = new HashMap<>();
   private static final Map<UUID, FlightTrack> INTERCEPTORS = new HashMap<>();
   private static final int STALE = 40;
   public static final int RINGOUT = 1200;
   private static long tick;
   private static ClientLevel world;

   private FlightTracks() {
   }

   public static long now() {
      return tick;
   }

   public static void tick() {
      ClientLevel var0 = Minecraft.getInstance().level;
      if (var0 == null) {
         reset();
         world = null;
      } else {
         if (var0 != world) {
            reset();
            world = var0;
         }

         tick++;

         for (Entity var2 : var0.entitiesForRendering()) {
            if (var2 instanceof StrikeProjectile var3 && var3.isActive()) {
               track(var3.getUUID(), var3.weapon(), var3 instanceof BomberEntity).record(tick, var3);
            } else if (var2 instanceof InterceptorEntity var5 && !var5.isRemoved()) {
               FlightTrack var4 = INTERCEPTORS.get(var5.getUUID());
               if (var4 == null || !var4.confirmedEnd()) {
                  if (var4 == null || var4.isDead()) {
                     INTERCEPTORS.put(var5.getUUID(), var4 = FlightTrack.interceptor(var5.getUUID()));
                  }

                  var4.record(tick, var5);
               }
            }
         }

         expire(TRACKS, tick);
         expire(INTERCEPTORS, tick);
      }
   }

   static void expire(Map<UUID, FlightTrack> var0, long var1) {
      var0.values().removeIf(var2 -> {
         if (!var2.isDead() && var1 - var2.lastTick() > 40L) {
            var2.die(var1);
         }

         return var2.isDead() && var1 - var2.deathTick() > 1200L;
      });
   }

   public static void received(S2C.FarFlights var0) {
      if (Minecraft.getInstance().level != null) {
         for (S2C.FarFlight var2 : var0.flights()) {
            receive(var2, tick);
         }
      }
   }

   static void receive(S2C.FarFlight var0, long var1) {
      FlightTrack var3;
      if (var0.interceptor()) {
         var3 = INTERCEPTORS.get(var0.id());
         if (var3 != null && var3.confirmedEnd()) {
            return;
         }

         if (var3 == null || var3.isDead()) {
            INTERCEPTORS.put(var0.id(), var3 = FlightTrack.interceptor(var0.id()));
         }
      } else {
         var3 = track(var0.id(), WeaponType.byId(var0.weapon()), var0.bomber());
      }

      var3.record(var1, var0);
      if (var0.ended()) {
         var3.impact(var1);
      }
   }

   private static FlightTrack track(UUID var0, WeaponType var1, boolean var2) {
      FlightTrack var3 = TRACKS.get(var0);
      if (var3 == null || var3.isDead()) {
         var3 = new FlightTrack(var0, var1, var2);
         TRACKS.put(var0, var3);
      }

      return var3;
   }

   public static FlightTrack get(UUID var0) {
      return TRACKS.get(var0);
   }

   public static Collection<FlightTrack> all() {
      return Collections.unmodifiableCollection(TRACKS.values());
   }

   public static Collection<FlightTrack> interceptors() {
      return Collections.unmodifiableCollection(INTERCEPTORS.values());
   }

   public static FlightTrack interceptor(UUID var0) {
      return INTERCEPTORS.get(var0);
   }

   public static void impact(UUID var0) {
      FlightTrack var1 = TRACKS.get(var0);
      if (var1 != null) {
         var1.impact(tick);
      }
   }

   public static void cancelled(Collection<UUID> var0) {
      var0.forEach(TRACKS::remove);
   }

   public static void reset() {
      TRACKS.clear();
      INTERCEPTORS.clear();
   }

   public static void logout() {
      reset();
      world = null;
   }
}
