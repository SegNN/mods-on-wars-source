package com.flpv.inbound.client.map;

import com.flpv.inbound.strike.Waypoints;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MapTarget {
   @Nullable
   private static ResourceKey<Level> dimension;
   @Nullable
   private static MapTarget.Place point;
   private static final List<MapTarget.Place> route = new ArrayList<>();
   @Nullable
   private static MapTarget.Place launch;

   private MapTarget() {
   }

   public static void set(ClientLevel var0, MapTarget.Place var1) {
      bind(var0);
      point = var1;
   }

   public static Optional<MapTarget.Place> get(@Nullable ClientLevel var0) {
      return here(var0) ? Optional.ofNullable(point) : Optional.empty();
   }

   public static List<MapTarget.Place> route(@Nullable ClientLevel var0) {
      return here(var0) ? List.copyOf(route) : List.of();
   }

   public static Waypoints waypoints(@Nullable ClientLevel var0) {
      return new Waypoints(route(var0).stream().map(var0x -> new Vec3(var0x.x(), 0.0, var0x.z())).toList());
   }

   public static boolean add(ClientLevel var0, MapTarget.Place var1) {
      bind(var0);
      if (route.size() >= 5) {
         return false;
      } else {
         route.add(var1);
         return true;
      }
   }

   public static void move(ClientLevel var0, int var1, MapTarget.Place var2) {
      if (here(var0) && var1 >= 0 && var1 < route.size()) {
         route.set(var1, var2);
      }
   }

   public static void remove(ClientLevel var0, int var1) {
      if (here(var0) && var1 >= 0 && var1 < route.size()) {
         route.remove(var1);
      }
   }

   public static void clearRoute() {
      route.clear();
   }

   public static Optional<MapTarget.Place> launch(@Nullable ClientLevel var0) {
      return here(var0) ? Optional.ofNullable(launch) : Optional.empty();
   }

   public static Optional<Vec3> launchPoint(@Nullable ClientLevel var0) {
      return launch(var0).map(var0x -> new Vec3(var0x.x(), 0.0, var0x.z()));
   }

   public static void setLaunch(ClientLevel var0, MapTarget.Place var1) {
      bind(var0);
      launch = var1;
   }

   public static void clearLaunch() {
      launch = null;
   }

   public static void reset() {
      dimension = null;
      point = null;
      route.clear();
      launch = null;
   }

   private static boolean here(@Nullable ClientLevel var0) {
      return var0 != null && var0.dimension().equals(dimension);
   }

   private static void bind(ClientLevel var0) {
      if (!here(var0)) {
         reset();
         dimension = var0.dimension();
      }
   }

   public record Place(double x, double z) {
   }
}
