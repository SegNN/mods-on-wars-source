package com.flpv.inbound.target;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.registry.ModItems;
import com.flpv.inbound.strike.CameraLink;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class Sightings {
   public static final int SCAN_PERIOD = 5;
   public static final int CURRENT = 10;
   public static final double FIELD_DEGREES = 60.0;
   private static final double FIELD_COS = Math.cos(Math.toRadians(60.0));
   private final Map<String, Map<UUID, Sightings.Contact>> sides = new HashMap<>();
   private static final Map<ServerLevel, long[]> CARRIED = new WeakHashMap<>();

   public static Sightings get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.SIGHTINGS.get());
   }

   public static long memory() {
      return ((Integer)InboundConfig.SERVER.sightMemory.get()).intValue() * 20L;
   }

   public static void spot(ServerLevel var0, String var1, Entity var2, Sightings.Source var3) {
      String var4;
      if (var2 instanceof Player var5) {
         var4 = var5.getGameProfile().getName();
      } else {
         var4 = var2.getName().getString();
      }

      get(var0).put(var1, new Sightings.Contact(var2.getUUID(), var4, Sightings.Kind.of(var2), var2.position(), var0.getGameTime(), var3));
   }

   public static void spot(ServerLevel var0, String var1, SubLevelAccess var2, Sightings.Source var3) {
      get(var0)
         .put(
            var1,
            new Sightings.Contact(
               var2.getUniqueId(), Objects.requireNonNullElse(SubLevels.name(var2), ""), Sightings.Kind.AIRCRAFT, SubLevels.center(var2), var0.getGameTime(), var3
            )
         );
   }

   @Nullable
   public static Sightings.Contact contact(ServerLevel var0, String var1, UUID var2) {
      Map var3 = get(var0).sides.get(var1);
      Sightings.Contact var4 = var3 == null ? null : (Sightings.Contact)var3.get(var2);
      return var4 != null && var4.age(var0.getGameTime()) <= memory() ? var4 : null;
   }

   public static List<Sightings.Contact> contacts(ServerLevel var0, String var1) {
      Map<UUID, Sightings.Contact> var2 = get(var0).sides.get(var1);
      if (var2 == null) {
         return List.of();
      } else {
         long var3 = var0.getGameTime();
         long var5 = memory();
         ArrayList<Sightings.Contact> var7 = new ArrayList<>(var2.size());

         for (Sightings.Contact var9 : var2.values()) {
            if (var9.age(var3) <= var5) {
               var7.add(var9);
            }
         }

         return var7;
      }
   }

   private void put(String var1, Sightings.Contact var2) {
      this.sides.computeIfAbsent(var1, var0 -> new HashMap<>()).put(var2.id(), var2);
   }

   @Nullable
   private static Sightings.View view(ServerPlayer var0) {
      CameraLink var1 = CameraLink.current(var0).orElse((CameraLink)null);
      return var1 != null && var0.serverLevel().getEntity(var1.projectile()) instanceof StrikeProjectile var3 && var3.isAlive()
         ? new Sightings.View(var3, var1)
         : null;
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && var2.getGameTime() % 5L == 0L) {
         if (!var2.players().isEmpty() || ModAttachments.has(var2, ModAttachments.SIGHTINGS.get())) {
            if (designatorCarried(var2)) {
               scan(var2, var2.players());
            }
         }
      }
   }

   private static boolean designatorCarried(ServerLevel var0) {
      long[] var1 = CARRIED.computeIfAbsent(var0, var0x -> new long[]{Long.MIN_VALUE, 0L});
      long var2 = var0.getGameTime();
      if (var2 - var1[0] >= 20L) {
         var1[0] = var2;
         var1[1] = 0L;

         for (ServerPlayer var5 : var0.players()) {
            if (var5.getInventory().hasAnyMatching(var0x -> var0x.is((Item)ModItems.DESIGNATOR.get()))) {
               var1[1] = 1L;
               break;
            }
         }
      }

      return var1[1] != 0L;
   }

   public static void scan(ServerLevel var0, List<? extends ServerPlayer> var1) {
      Sightings var2 = get(var0);
      long var3 = var0.getGameTime();
      long var5 = memory();
      var2.sides.values().removeIf(var4 -> {
         var4.values().removeIf(var4x -> var4x.age(var3) > var5);
         return var4.isEmpty();
      });

      for (ServerPlayer var8 : var1) {
         if (!var8.isSpectator() && var8.isAlive() && var8.level() == var0) {
            String var9 = Sides.side(var8);

            for (ServerPlayer var11 : var1) {
               if (var11 != var8 && !var11.isSpectator() && !Sides.friendly(var8, var11)) {
                  Sightings.Source var12 = seenBy(var8, var11);
                  if (var12 != null) {
                     var2.put(var9, new Sightings.Contact(var11.getUUID(), var11.getGameProfile().getName(), Sightings.Kind.PLAYER, var11.position(), var3, var12));
                  }
               }
            }

            if (SubLevels.mayHaveCraftNear(var0, var8.position(), Sight.viewRange(var8))) {
               for (SubLevelAccess var14 : SubLevels.near(var0, var8.position(), Sight.viewRange(var8))) {
                  if (seesCraft(var8, var14)) {
                     spot(var0, var9, var14, Sightings.Source.EYES);
                  }
               }
            }
         }
      }
   }

   public static boolean sees(ServerPlayer var0, Entity var1) {
      return seenBy(var0, var1) != null;
   }

   @Nullable
   private static Sightings.Source seenBy(ServerPlayer var0, Entity var1) {
      Vec3 var2 = var0.getEyePosition();
      if (facing(var2, var0.getViewVector(1.0F), var1.getBoundingBox().getCenter()) && Sight.sees(var0, var2, var1)) {
         return Sightings.Source.EYES;
      } else {
         Sightings.View var3 = view(var0);
         return var3 != null && var3.camera() != var1 && var3.link().frames(var3.eye(), var1.getBoundingBox().getCenter()) && Sight.sees(var0, var3.eye(), var1)
            ? Sightings.Source.CAMERA
            : null;
      }
   }

   public static boolean seesCraft(ServerPlayer var0, SubLevelAccess var1) {
      Vec3 var2 = SubLevels.center(var1);
      if (!Sight.within(var0, var2)) {
         return false;
      } else if (facing(var0.getEyePosition(), var0.getViewVector(1.0F), var2) && craftInSight(var0.serverLevel(), var0.getEyePosition(), var1, var2)) {
         return true;
      } else {
         Sightings.View var3 = view(var0);
         return var3 != null && var3.link().frames(var3.eye(), var2) && craftInSight(var0.serverLevel(), var3.eye(), var1, var2);
      }
   }

   private static boolean craftInSight(ServerLevel var0, Vec3 var1, SubLevelAccess var2, Vec3 var3) {
      if (!Terrain.readyAlong(var0, var1, var3)) {
         return false;
      } else {
         BlockHitResult var4 = var0.clip(new ClipContext(var1, var3, Block.VISUAL, Fluid.NONE, (Entity)null));
         if (var4.getType() == Type.MISS) {
            return true;
         } else {
            SubLevelAccess var5 = SubLevels.containing(var0, var4.getLocation());
            return var5 != null && var5.getUniqueId().equals(var2.getUniqueId());
         }
      }
   }

   static boolean facing(Vec3 var0, Vec3 var1, Vec3 var2) {
      Vec3 var3 = var2.subtract(var0);
      double var4 = var3.length();
      return var4 < 0.001 || var3.dot(var1) >= FIELD_COS * var4 * var1.length();
   }

   public record Contact(UUID id, String name, Sightings.Kind kind, Vec3 pos, long time, Sightings.Source source) {
      public long age(long var1) {
         return var1 - this.time;
      }
   }

   public static enum Kind {
      PLAYER,
      AIRCRAFT,
      PROJECTILE,
      OTHER;

      static Sightings.Kind of(Entity var0) {
         return var0 instanceof Player ? PLAYER : (var0 instanceof StrikeProjectile ? PROJECTILE : OTHER);
      }
   }

   public static enum Source {
      EYES,
      CAMERA,
      RADAR;
   }

   private record View(StrikeProjectile camera, CameraLink link) {
      Vec3 eye() {
         return this.camera.getEyePosition();
      }
   }
}
