package com.flpv.inbound.strike;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.mc120.ServerTickEvent;
import com.flpv.inbound.defense.DefenseWorld;
import com.flpv.inbound.defense.Interceptor;
import com.flpv.inbound.defense.InterceptorSpec;
import com.flpv.inbound.entity.BomberEntity;
import com.flpv.inbound.entity.BunkerBusterEntity;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ChunkMap.TrackedEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FarFlights {
   static final int LIMIT = 64;

   private FarFlights() {
   }

   public static void onServerTick(ServerTickEvent.Post var0) {
      int var1 = var0.getServer().getTickCount();
      if (var1 % 2 == 0) {
         boolean var2 = var1 % 4 == 0;

         for (ServerLevel var4 : var0.getServer().getAllLevels()) {
            if (!var4.players().isEmpty()) {
               List<StrikeProjectile> var5 = flights(var4);
               List<Interceptor> var6 = DefenseWorld.get(var4).flights();
               if (!var5.isEmpty() || !var6.isEmpty()) {
                  for (ServerPlayer var8 : var4.players()) {
                     List<S2C.FarFlight> var9 = sample(var4, var5, var8.position(), var8, var2);
                     var9.addAll(sampleInterceptors(var4, var6, var8.position(), var8, var2));
                     if (var9.size() > 64) {
                        Vec3 var10 = var8.position();
                        var9.sort(Comparator.comparingDouble(var1x -> var1x.pos().subtract(var10).horizontalDistanceSqr()));
                        var9 = var9.subList(0, 64);
                     }

                     if (!var9.isEmpty()) {
                        InboundNetwork.sendToPlayer(var8, new S2C.FarFlights(var9));
                     }
                  }
               }
            }
         }
      }
   }

   public static List<StrikeProjectile> flights(ServerLevel var0) {
      List<StrikeProjectile> var1 = StrikeWorld.projectiles(var0);
      var1.removeIf(var0x -> !var0x.isActive());
      return var1;
   }

   public static double range() {
      return ((Integer)InboundConfig.SERVER.farRange.get()).intValue();
   }

   public static List<S2C.FarFlight> sample(ServerLevel var0, List<StrikeProjectile> var1, Vec3 var2, @Nullable ServerPlayer var3, boolean var4) {
      double var5 = var4 ? range() : 0.0;
      Propagation.Weather var7 = Air.weather(var0);
      List<FarFlights.Candidate> var8 = new ArrayList<>();

      for (StrikeProjectile var10 : var1) {
         if (var3 == null || var10.isVirtual() || !seenBy(var0, var10, var3)) {
            double var11 = var10.position().subtract(var2).horizontalDistanceSqr();
            boolean var13 = Hearing.audible(var10, var2, var7);
            if (var13 || !(var11 > var5 * var5)) {
               var8.add(new FarFlights.Candidate(var10, var11, var13));
            }
         }
      }

      if (var8.size() > 64) {
         var8.sort(Comparator.comparingDouble(FarFlights.Candidate::d2));
         var8 = var8.subList(0, 64);
      }

      ArrayList<S2C.FarFlight> var14 = new ArrayList<>(var8.size());

      for (FarFlights.Candidate var16 : var8) {
         var14.add(sample(var16.p, var16.audible));
      }

      return var14;
   }

   public static List<S2C.FarFlight> sampleInterceptors(ServerLevel var0, List<Interceptor> var1, Vec3 var2, @Nullable ServerPlayer var3, boolean var4) {
      ArrayList<S2C.FarFlight> var5 = new ArrayList<>();
      if (!var4) {
         return var5;
      } else {
         double var6 = range() * range();

         for (Interceptor var9 : var1) {
            if (!var9.done() && !(var9.position().subtract(var2).horizontalDistanceSqr() > var6)) {
               if (var3 != null && var9.view() != null) {
                  TrackedEntity var10 = (TrackedEntity)var0.getChunkSource().chunkMap.entityMap.get(var9.view().getId());
                  if (var10 != null && var10.seenBy.contains(var3.connection)) {
                     continue;
                  }
               }

               var5.add(interceptor(var0, var9, var9.position(), false));
            }
         }

         if (var5.size() > 64) {
            var5.sort(Comparator.comparingDouble(var1x -> var1x.pos().subtract(var2).horizontalDistanceSqr()));
            return new ArrayList<>(var5.subList(0, 64));
         } else {
            return var5;
         }
      }
   }

   public static void endInterceptor(ServerLevel var0, Interceptor var1, Vec3 var2) {
      S2C.FarFlights var3 = new S2C.FarFlights(List.of(interceptor(var0, var1, var2, true)));
      double var4 = range() * range();

      for (ServerPlayer var7 : var0.players()) {
         if (var7.position().subtract(var2).horizontalDistanceSqr() <= var4) {
            InboundNetwork.sendToPlayer(var7, var3);
         }
      }
   }

   private static S2C.FarFlight interceptor(ServerLevel var0, Interceptor var1, Vec3 var2, boolean var3) {
      int var4 = var1.age();
      int var5 = InterceptorSpec.SAM.boostTicks();
      boolean var6 = var4 <= var5;
      Vec3 var7 = var1.direction().scale(var1.speed());
      float[] var8 = FlightController.anglesTo(Vec3.ZERO, var1.direction());
      Terrain.Surface var9 = var6
         ? Terrain.estimate(var0, Types.MOTION_BLOCKING, Mth.floor(var2.x), Mth.floor(var2.z), Terrain.Allowed.CHUNK)
         : null;
      float var10 = var9 != null && var9.source() == Terrain.Source.CHUNK ? var9.y() : Float.NaN;
      return new S2C.FarFlight(
         var1.id(),
         -1,
         false,
         false,
         false,
         var2,
         var7,
         var8[0],
         var8[1],
         0.0F,
         (var6 ? FlightPhase.BOOST : FlightPhase.CRUISE).ordinal(),
         var6 ? var4 : var4 - var5,
         var2.add(var7.scale(1200.0)),
         var10,
         var3
      );
   }

   private static boolean seenBy(ServerLevel var0, StrikeProjectile var1, ServerPlayer var2) {
      TrackedEntity var3 = (TrackedEntity)var0.getChunkSource().chunkMap.entityMap.get(var1.getId());
      return var3 != null && var3.seenBy.contains(var2.connection);
   }

   private static S2C.FarFlight sample(StrikeProjectile var0, boolean var1) {
      boolean var2 = var0 instanceof BunkerBusterEntity var3 && var3.isDrilling();
      return new S2C.FarFlight(
         var0.getUUID(),
         var0.weapon().id(),
         var0 instanceof BomberEntity,
         var2,
         var1,
         var0.position(),
         var0.velocity(),
         var0.getYRot(),
         var0.getXRot(),
         var0.roll(),
         var0.flightPhase().ordinal(),
         var0.phaseAge(),
         var0.aimPoint(),
         ground(var0)
      );
   }

   private static float ground(StrikeProjectile var0) {
      if (!var0.flightPhase().boosterLit()) {
         return Float.NaN;
      } else {
         Terrain.Surface var1 = Terrain.estimate(
            var0.level(), Types.MOTION_BLOCKING, Mth.floor(var0.getX()), Mth.floor(var0.getZ()), Terrain.Allowed.CHUNK
         );
         return var1.source() == Terrain.Source.CHUNK ? var1.y() : Float.NaN;
      }
   }

   private record Candidate(StrikeProjectile p, double d2, boolean audible) {
   }
}
