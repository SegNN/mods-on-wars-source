package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.entity.BomberEntity;
import com.flpv.inbound.entity.Launcher;
import com.flpv.inbound.entity.LauncherEntity;
import com.flpv.inbound.entity.LoiterEntity;
import com.flpv.inbound.entity.RocketEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.guidance.Route;
import com.flpv.inbound.launcher.FixedLauncherBlockEntity;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.NuclearStrikes;
import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.util.Local;
import com.flpv.inbound.util.Terrain;
import com.flpv.server.admin.FLPVActionLog;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class StrikeService {
   public static final double ALERT_RADIUS = 350.0;
   private static final float MAX_OFF_TARGET = 90.0F;

   private StrikeService() {
   }

   public static StrikeService.Result launch(
      ServerLevel var0,
      WeaponType var1,
      Target var2,
      Vec3 var3,
      float var4,
      @Nullable UUID var5,
      boolean var6,
      Loadout.Nuke var7,
      Waypoints var8,
      @Nullable LaunchOrigin var9
   ) {
      return launch(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, 0.0);
   }

   public static StrikeService.Result launch(
      ServerLevel var0,
      WeaponType var1,
      Target var2,
      Vec3 var3,
      float var4,
      @Nullable UUID var5,
      boolean var6,
      Loadout.Nuke var7,
      Waypoints var8,
      @Nullable LaunchOrigin var9,
      double var10
   ) {
      ServerPlayer var12 = var5 == null ? null : var0.getServer().getPlayerList().getPlayer(var5);
      return launch(var0, var1, var2, var3, var4, var5, var12, var6, var7, var8, var9, var10);
   }

   public static StrikeService.Result launchBy(
      ServerLevel var0,
      WeaponType var1,
      Target var2,
      Vec3 var3,
      float var4,
      ServerPlayer var5,
      boolean var6,
      Loadout.Nuke var7,
      Waypoints var8,
      @Nullable LaunchOrigin var9
   ) {
      return launch(var0, var1, var2, var3, var4, var5.getUUID(), var5, var6, var7, var8, var9, 0.0);
   }

   private static StrikeService.Result launch(
      ServerLevel var0,
      WeaponType var1,
      Target var2,
      Vec3 var3,
      float var4,
      @Nullable UUID var5,
      @Nullable ServerPlayer var6,
      boolean var7,
      Loadout.Nuke var8,
      Waypoints var9,
      @Nullable LaunchOrigin var10,
      double var11
   ) {
      if (var6 != null && var6.level() != var0) {
         var6 = null;
      }

      WeaponSpec var13 = var1.spec();
      FixedLauncherBlockEntity var14 = null;
      Munitions.Bill var15 = null;
      if (var10 instanceof LaunchOrigin.Fixed var16) {
         var14 = var16.launcher(var0);
         if (var14 == null || var13.rack() == null || !var14.hasRack() || var14.weapon() != var1) {
            return StrikeService.Result.FAILED;
         }

         var15 = new Munitions.Bill(var1, 1, 0);
         MutableComponent var17 = Munitions.pay(var14.store(), var15);
         if (var17 != null) {
            var14.report(var17);
            return StrikeService.Result.FAILED;
         }
      }

      boolean var22 = false;

      StrikeService.Result var23;
      try {
         StrikeService.Result var18 = launch(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var14, var11);
         var22 = var18.ok();
         var23 = var18;
      } finally {
         if (!var22 && var14 != null) {
            Munitions.refund(var14.store(), var15);
         }
      }

      return var23;
   }

   private static StrikeService.Result launch(
      ServerLevel var0,
      WeaponType var1,
      Target var2,
      Vec3 var3,
      float var4,
      @Nullable UUID var5,
      @Nullable ServerPlayer var6,
      boolean var7,
      Loadout.Nuke var8,
      Waypoints var9,
      @Nullable LaunchOrigin var10,
      @Nullable FixedLauncherBlockEntity var11,
      double var12
   ) {
      if (var7) {
         StrikeWorld.get(var0).newOrder(var5, var1);
      }

      WeaponSpec var14 = var1.spec();
      Vec3 var15 = var14.route().miss(var0.random);
      if (!var15.equals(Vec3.ZERO)) {
         var2 = var2.offset(var15);
         var3 = var3.add(var15);
      }

      if (var14.launch() == WeaponSpec.Launch.ICBM) {
         return launchIcbm(var0, var2, var3, var8, var6, (Integer)InboundConfig.SERVER.nukeFlightTime.get());
      } else {
         Loadout.Nuke var16 = var8.onCarrier() && Loadout.carriesNuke(var1) ? var8 : null;
         StrikeService.Stand var17 = var11 != null
            ? StrikeService.Stand.fixed(var11)
            : new StrikeService.Stand(post(var0, var6, var5, var10, var3), (FixedLauncherBlockEntity)null, var10 == null ? null : var10.at());

         StrikeProjectile var18 = switch (var14.launch()) {
            case GUIDED -> launchGuided(var0, var1, var2, var3, var4, var5, var6, var17, var9, var12);
            case ROCKET -> launchRocket(var0, var2, var3, var4, var5, var6, var17);
            case LOITER -> launchLoiter(var0, var2, var3, var4, var5, var6, var17, var9, var12);
            case BOMBER -> launchBomber(var0, var2, var3, var4, var5);
            case ICBM -> throw new IllegalStateException("ICBMs are launched by NuclearStrikes");
         };
         StrikeProjectile var19 = var18;
         if (var18 == null) {
            return StrikeService.Result.FAILED;
         } else {
            var18.setFlightClearance(var8.flightClearance());
            var18.setNuclear(var16);
            if (var7 && (Boolean)InboundConfig.SERVER.siren.get()) {
               var18.armSiren(var14.sirenLead());
            }

            int var20 = var18.etaTicks();
            if (!var18.isVirtual()) {
               var18.holdChunks(var0);
               boolean var21 = false;

               try {
                  var21 = var0.addFreshEntity(var19);
               } finally {
                  if (!var21) {
                     var18.discard();
                  }
               }

               if (!var21) {
                  return StrikeService.Result.FAILED;
               }
            }

            return new StrikeService.Result(true, var20);
         }
      }
   }

   public static StrikeService.Result launchIcbm(ServerLevel var0, Target var1, Vec3 var2, Loadout.Nuke var3, @Nullable ServerPlayer var4, int var5) {
      if (var4 != null && var4.level() != var0) {
         var4 = null;
      }

      Vec3 var6;
      if (var1 instanceof Target.Point var7 && var7.explicitAltitude()) {
         var6 = var2;
      } else {
         var6 = NuclearStrikes.ground(var0, var2);
      }

      boolean var8 = var1 instanceof Target.Ground
         ? NuclearStrikes.launch(var0, var2, true, var3.yieldKt(), var3.airBurst(), var4, var5, var3.highExplosiveKg())
         : NuclearStrikes.launch(var0, var6, false, var3.yieldKt(), var3.airBurst(), var4, var5, var3.highExplosiveKg());
      return new StrikeService.Result(var8, var5);
   }

   @Nullable
   private static LaunchSite.Post post(ServerLevel var0, @Nullable ServerPlayer var1, @Nullable UUID var2, @Nullable LaunchOrigin var3, Vec3 var4) {
      if (var3 != null) {
         return LaunchSite.Post.ordered(var0, var3.at(), var4, var2);
      } else {
         return var1 != null && InboundConfig.SERVER.launchNearPlayer.get() ? LaunchSite.Post.of(var1) : null;
      }
   }

   private static double pathLength(WeaponType var0) {
      return var0.spec().airframe().cruiseSpeed() * var0.spec().route().seconds() * 20.0;
   }

   private static double entryDistance(WeaponType var0, Vec3 var1, @Nullable Vec3 var2) {
      double var3 = var0.spec().finalLeg();
      if (var2 == null) {
         return var3;
      } else {
         double var5 = var1.x - var2.x;
         double var7 = var1.z - var2.z;
         return Math.max(var3, Math.sqrt(var5 * var5 + var7 * var7) + 150.0);
      }
   }

   @Nullable
   private static StrikeProjectile create(ServerLevel var0, WeaponType var1) {
      return (StrikeProjectile)var1.spec().airframe().entity().get().create(var0);
   }

   @Nullable
   private static StrikeProjectile launchGuided(
      ServerLevel var0,
      WeaponType var1,
      Target var2,
      Vec3 var3,
      float var4,
      @Nullable UUID var5,
      @Nullable ServerPlayer var6,
      StrikeService.Stand var7,
      Waypoints var8,
      double var9
   ) {
      Vec3 var11 = var7.from() != null ? var7.from() : (var6 != null ? var6.position() : null);
      StrikeService.Course var12 = (StrikeService.Course)(
         var8.isEmpty()
            ? new StrikeService.Loop(var3, Local.horizontal(var4), pathLength(var1), entryDistance(var1, var3, var11), var0.random.nextBoolean() ? 1.0 : -1.0)
            : new StrikeService.Through(var3, var8)
      );
      if (var7.fixed() != null) {
         int var14 = aimFixed(var0, var7.fixed(), var1, var3, var12);
         return var14 < 0 ? null : onLauncher(var0, var1, var2, var3, var12, var7.fixed(), var14, var5, var9);
      } else {
         if (var7.post() != null) {
            StrikeProjectile var13 = fromLauncher(var0, var1, var2, var3, var12, var7.post(), var6, var9);
            if (var13 != null) {
               return var13;
            }
         }

         return fromAfar(var0, var1, var2, var3, var12, var5, var7.from(), var9);
      }
   }

   @Nullable
   public static StrikeProjectile launchGuided(ServerLevel var0, WeaponType var1, Vec3 var2, float var3, ServerPlayer var4, Waypoints var5) {
      StrikeWorld.get(var0).newOrder(var4.getUUID(), var1);
      StrikeService.Stand var6 = new StrikeService.Stand(
         post(var0, var4, var4.getUUID(), (LaunchOrigin)null, var2), (FixedLauncherBlockEntity)null, (Vec3)null
      );
      return launchGuided(var0, var1, new Target.Point(var2), var2, var3, var4.getUUID(), var4, var6, var5, 0.0);
   }

   @Nullable
   private static StrikeProjectile fromLauncher(
      ServerLevel var0, WeaponType var1, Target var2, Vec3 var3, StrikeService.Course var4, LaunchSite.Post var5, @Nullable ServerPlayer var6, double var7
   ) {
      LaunchSite.Budget var9 = new LaunchSite.Budget();
      LauncherEntity var10 = LaunchSite.existing(var0, var5, var1, var3x -> LaunchSite.clearAhead(var0, var3x, var3, var9));
      int var11 = 0;
      if (var10 == null) {
         if (StrikeWorld.get(var0).noLaunchSite(var5.owner(), var1, var5.chunk())) {
            return null;
         }

         LaunchSite.Pick var12 = LaunchSite.findClear(var0, var5, var1, var4.heading(), var2x -> {
            float[] var3x = new float[var4.options()];

            for (int var4x = 0; var4x < var3x.length; var4x++) {
               Route var5x = var4.from(var2x, 0.0, var4x);
               var3x[var4x] = FlightController.anglesTo(var2x, var5x.current() == null ? var3 : var5x.current())[0];
            }

            return var3x;
         }, 90.0F, var9);
         if (var12 == null) {
            noLaunchSite(var0, var5, var6, var1, var9);
            return null;
         }

         var11 = Math.max(0, var12.preferred());
         var10 = LaunchSite.deploy(var0, var12.site(), var12.yaw(), var1, var5);
      }

      return onLauncher(var0, var1, var2, var3, var4, var10, var11, var5.owner(), var7);
   }

   @Nullable
   private static StrikeProjectile onLauncher(
      ServerLevel var0, WeaponType var1, Target var2, Vec3 var3, StrikeService.Course var4, Launcher var5, int var6, @Nullable UUID var7, double var8
   ) {
      StrikeProjectile var10 = create(var0, var1);
      if (var10 == null) {
         return null;
      } else {
         StrikeService.Slot var11 = StrikeService.Slot.reserve(var0, var5);
         var10.placeOnLauncher(var11.rail(), var5.yaw(), var5.elevation(), var11.ready(), var11.hidden(), var2, var3, var7);
         Vec3 var12 = gate(var11.rail(), var5.yaw());
         var10.setRoute(inLane(var4.from(var12, 96.0, var6), var1, var8, var3).after(var12, var11.rail()));
         return var10;
      }
   }

   private static int aimFixed(ServerLevel var0, FixedLauncherBlockEntity var1, WeaponType var2, Vec3 var3, StrikeService.Course var4) {
      long var5 = var0.getGameTime();
      Vec3 var7 = var1.position();
      float[] var8 = new float[var4.options()];
      int var9 = 0;

      for (int var10 = 0; var10 < var8.length; var10++) {
         Route var11 = var4.from(var7, 0.0, var10);
         var8[var10] = FlightController.anglesTo(var7, var11.current() == null ? var3 : var11.current())[0];
         if (Math.abs(Mth.wrapDegrees(var8[var10] - var1.yaw())) < Math.abs(Mth.wrapDegrees(var8[var9] - var1.yaw()))) {
            var9 = var10;
         }
      }

      LaunchSite.Budget var13 = new LaunchSite.Budget();
      boolean var14 = var1.queue().silent(var5);
      if (!var14 || Math.abs(Mth.wrapDegrees(var8[var9] - var1.yaw())) <= 15.0F) {
         if (LaunchSite.clearAhead(var0, var1, var3, var13)) {
            return var9;
         }

         if (!var14) {
            return sectorClosed(var1);
         }
      }

      LaunchSite.Pick var12 = LaunchSite.pickOn(var0, var1.mount(), var7, var2, var8, var4.heading(), 90.0F, var13);
      if (var12 == null) {
         return sectorClosed(var1);
      } else {
         var1.turnTo(var12.yaw(), var5);
         return var1.yaw() != var12.yaw() && !LaunchSite.clearAhead(var0, var1, var3, var13) ? sectorClosed(var1) : Math.max(0, var12.preferred());
      }
   }

   private static int sectorClosed(FixedLauncherBlockEntity var0) {
      var0.report(Component.translatable("inbound.fixed_launcher.sector"));
      return -1;
   }

   private static Vec3 gate(Vec3 var0, float var1) {
      return var0.add(Local.horizontal(var1).scale(96.0));
   }

   private static void noLaunchSite(ServerLevel var0, LaunchSite.Post var1, @Nullable ServerPlayer var2, WeaponType var3, LaunchSite.Budget var4) {
      if (StrikeWorld.get(var0).rememberNoLaunchSite(var1.owner(), var3, var1.chunk())) {
         String var5 = var4.out() ? "launch sector checks hit the limit of 20000 cells" : "no room, or the launch sector is blocked by buildings";
         String var6 = var2 != null ? var2.getGameProfile().getName() : "the console";
         Inbound.LOG
            .info(
               "Launch: {} — no place for a launcher {} ({}) at {}, {}",
               new Object[]{
                  var3.getSerializedName(),
                  var1.ordered() ? "at the ordered launch point" : "near " + var6,
                  var5,
                  BlockPos.containing(var1.center()),
                  var1.ordered() ? "launching from there without it" : "coming in from afar"
               }
            );
         if (var2 != null) {
            var2.displayClientMessage(Component.translatable(var1.ordered() ? "inbound.launch.no_site.ordered" : "inbound.launch.no_site").withStyle(ChatFormatting.GOLD), true);
         }
      }
   }

   @Nullable
   private static LauncherEntity aimedLauncher(ServerLevel var0, LaunchSite.Post var1, @Nullable ServerPlayer var2, WeaponType var3, Vec3 var4) {
      long var5 = var0.getGameTime();
      LaunchSite.Budget var7 = new LaunchSite.Budget();
      LauncherEntity var8 = LaunchSite.existing(
         var0,
         var1,
         var3,
         var6 -> LaunchSite.clearAhead(var0, var6.position(), var6.turnedYaw(FlightController.anglesTo(var6.position(), var4)[0], var5), var3, var4, var7)
      );
      if (var8 != null) {
         var8.turnTo(FlightController.anglesTo(var8.position(), var4)[0], var5);
         return var8;
      } else if (StrikeWorld.get(var0).noLaunchSite(var1.owner(), var3, var1.chunk())) {
         return null;
      } else {
         LaunchSite.Pick var9 = LaunchSite.findClear(var0, var1, var3, var4, var1x -> new float[]{FlightController.anglesTo(var1x, var4)[0]}, 0.0F, var7);
         if (var9 == null) {
            noLaunchSite(var0, var1, var2, var3, var7);
            return null;
         } else {
            return LaunchSite.deploy(var0, var9.site(), var9.yaw(), var3, var1);
         }
      }
   }

   @Nullable
   private static Launcher aimedFixed(ServerLevel var0, FixedLauncherBlockEntity var1, WeaponType var2, Vec3 var3) {
      long var4 = var0.getGameTime();
      float var6 = var1.turnedYaw(FlightController.anglesTo(var1.position(), var3)[0], var4);
      if (!LaunchSite.clearAhead(var0, var1.mount(), var1.position(), var6, var2, var3, new LaunchSite.Budget())) {
         sectorClosed(var1);
         return null;
      } else {
         var1.turnTo(var6, var4);
         return var1;
      }
   }

   @Nullable
   private static Launcher aimed(ServerLevel var0, StrikeService.Stand var1, @Nullable ServerPlayer var2, WeaponType var3, Vec3 var4) {
      if (var1.fixed() != null) {
         return aimedFixed(var0, var1.fixed(), var3, var4);
      } else {
         return var1.post() == null ? null : aimedLauncher(var0, var1.post(), var2, var3, var4);
      }
   }

   private static StrikeProjectile fromAfar(
      ServerLevel var0, WeaponType var1, Target var2, Vec3 var3, StrikeService.Course var4, @Nullable UUID var5, @Nullable Vec3 var6, double var7
   ) {
      StrikeProjectile var9 = create(var0, var1);
      if (var9 == null) {
         return null;
      } else {
         Vec3 var10 = var6 != null ? var6 : var4.afar(var1);
         Vec3 var11 = new Vec3(var10.x, var3.y + var1.spec().airframe().cruiseHeight(), var10.z);
         var9.launch(var11, var2, var3, var5);
         var9.setRoute(inLane(var4.from(var11, 0.0, 0), var1, var7, var3));
         startVirtual(var0, var9);
         return var9;
      }
   }

   @Nullable
   private static StrikeProjectile launchRocket(
      ServerLevel var0, Target var1, Vec3 var2, float var3, @Nullable UUID var4, @Nullable ServerPlayer var5, StrikeService.Stand var6
   ) {
      RocketEntity var7 = (RocketEntity)((EntityType)ModEntities.ROCKET.get()).create(var0);
      if (var7 == null) {
         return null;
      } else {
         Launcher var8 = aimed(var0, var6, var5, WeaponType.ROCKET, var2);
         if (var8 != null) {
            StrikeService.Slot var11 = StrikeService.Slot.reserve(var0, var8);
            var7.placeInTube(var11.rail(), var8.yaw(), var8.elevation(), var11.ready(), var11.hidden(), var1, var2, var4);
            var7.fireData(var0.random);
            return var7;
         } else if (var6.fixed() != null) {
            return null;
         } else {
            Vec3 var9 = var6.from();
            Vec3 var10 = var9 != null
               ? new Vec3(var9.x, var2.y, var9.z)
               : var2.subtract(Local.horizontal(var3).scale(WeaponType.ROCKET.spec().standoff()));
            var7.fireData(var0.random);
            var7.launchFrom(var10, var1, var2, var4);
            startVirtual(var0, var7);
            return var7;
         }
      }
   }

   @Nullable
   private static StrikeProjectile launchLoiter(
      ServerLevel var0,
      Target var1,
      Vec3 var2,
      float var3,
      @Nullable UUID var4,
      @Nullable ServerPlayer var5,
      StrikeService.Stand var6,
      Waypoints var7,
      double var8
   ) {
      LoiterEntity var10 = (LoiterEntity)((EntityType)ModEntities.LOITER.get()).create(var0);
      if (var10 == null) {
         return null;
      } else {
         Launcher var11 = aimed(var0, var6, var5, WeaponType.LOITER, var7.isEmpty() ? var2 : var7.points().get(0));
         if (var11 != null) {
            StrikeService.Slot var15 = StrikeService.Slot.reserve(var0, var11);
            var10.placeOnLauncher(var15.rail(), var11.yaw(), var11.elevation(), var15.ready(), var15.hidden(), var1, var2, var4);
            var10.setRoute(loiterRoute(var7, var15.rail(), var2, var8, gate(var15.rail(), var11.yaw())));
            return var10;
         } else if (var6.fixed() != null) {
            return null;
         } else {
            Vec3 var12 = var6.from();
            WeaponSpec var13 = WeaponType.LOITER.spec();
            Vec3 var14 = var12 != null
               ? new Vec3(var12.x, var2.y, var12.z)
               : (
                  var7.isEmpty()
                     ? var2.subtract(Local.horizontal(var3).scale(var13.standoff()))
                     : var7.afar(var2, var13.standoff()).add(0.0, var2.y, 0.0)
               );
            var14 = var14.add(0.0, var13.airframe().cruiseHeight(), 0.0);
            var10.launch(var14, var1, var2, var4);
            var10.setRoute(loiterRoute(var7, var14, var2, var8, (Vec3)null));
            startVirtual(var0, var10);
            return var10;
         }
      }
   }

   @Nullable
   static Route loiterRoute(Waypoints var0, Vec3 var1, Vec3 var2, double var3, @Nullable Vec3 var5) {
      Route var6 = var0.isEmpty() ? null : var0.route(var1);
      if (var3 == 0.0) {
         return var6;
      } else {
         Vec3 var7 = var5 != null ? var5 : var1;
         Vec3 var8 = var0.isEmpty() ? var2 : var0.points().get(0);
         if (var5 != null && Math.hypot(var8.x - var1.x, var8.z - var1.z) <= 96.0) {
            return var6;
         } else {
            WeaponSpec.Lanes var9 = WeaponType.LOITER.spec().lanes();
            if (var0.isEmpty() && Math.hypot(var2.x - var7.x, var2.z - var7.z) < var9.exit() + var9.converge()) {
               return var6;
            } else {
               Route var10 = inLane(var0.isEmpty() ? new Route(List.of(), var7) : var0.route(var7), WeaponType.LOITER, var3, var2);
               return var5 != null ? var10.after(var5, var1) : var10;
            }
         }
      }
   }

   private static Route inLane(Route var0, WeaponType var1, double var2, Vec3 var4) {
      if (var2 == 0.0) {
         return var0;
      } else {
         WeaponSpec.Lanes var5 = var1.spec().lanes();
         return var0.inLane(var2, var5.exit(), var5.converge(), var4);
      }
   }

   private static StrikeProjectile launchBomber(ServerLevel var0, Target var1, Vec3 var2, float var3, @Nullable UUID var4) {
      int var5 = Mth.floor(var2.x);
      int var6 = Mth.floor(var2.z);
      Terrain.Surface var7 = Terrain.estimate(
         var0, Types.MOTION_BLOCKING_NO_LEAVES, var5, var6, var1 instanceof Target.Ground ? Terrain.Allowed.CHUNK : Terrain.Allowed.ORDER
      );
      double var8 = var7.known() ? var7.y() : var2.y + 0.5;
      Vec3 var10 = new Vec3(var2.x, var8 - 0.5, var2.z);
      BlockPos var11 = !(var1 instanceof Target.Ground) && var10.y - var2.y >= 4.0 ? BlockPos.containing(var2) : null;
      BomberEntity var12 = (BomberEntity)((EntityType)ModEntities.BOMBER.get()).create(var0);
      if (var12 == null) {
         return null;
      } else {
         WeaponSpec var13 = WeaponType.BUNKER.spec();
         double var14 = var13.airframe().cruiseSpeed() * var13.route().seconds() * 20.0 + BomberEntity.releaseLine(var13.airframe().cruiseHeight());
         var12.launch(var10.subtract(Local.horizontal(var3).scale(var14)), var10, var11, var4);
         var12.setRoute((Route)null);
         startVirtual(var0, var12);
         return var12;
      }
   }

   private static void startVirtual(ServerLevel var0, StrikeProjectile var1) {
      VirtualFlights.launch(var0, var1);
   }

   public static void siren(ServerLevel var0, WeaponType var1, Vec3 var2) {
      if ((Boolean)InboundConfig.SERVER.siren.get()) {
         int var3 = var1.siren() == WeaponType.SirenKind.MISSILE ? 1 : 0;
         InboundNetwork.sendToPlayersNear(var0, (ServerPlayer)null, var2.x, var2.y, var2.z, 350.0, new S2C.Siren(var2, var3));
      }
   }

   public static void log(
      ServerLevel var0, String var1, WeaponType var2, int var3, int var4, Target var5, Vec3 var6, Waypoints var7, @Nullable LaunchOrigin var8
   ) {
      StringBuilder var9 = new StringBuilder();
      if (var8 instanceof LaunchOrigin.Place var10) {
         var9.append(", launch from ").append(Mth.floor(var10.at().x)).append(' ').append(Mth.floor(var10.at().z));
      } else if (var8 instanceof LaunchOrigin.Fixed var11) {
         var9.append(", from launcher ").append(var11.pos().toShortString());
      }

      for (int var12 = 0; var12 < var7.size(); var12++) {
         Vec3 var13 = var7.points().get(var12);
         var9.append(var12 == 0 ? ", route " : " → ").append(Mth.floor(var13.x)).append(' ').append(Mth.floor(var13.z));
      }

      Inbound.LOG
         .info(
            "Strike: {} ×{} spread {} at {} {} {} ({}{}) — {}",
            new Object[]{
               var2.getSerializedName(),
               var3,
               var4,
               Mth.floor(var6.x),
               Mth.floor(var6.y),
               Mth.floor(var6.z),
               describe(var0, var5),
               var9,
               var1
            }
         );
      journal(
         var1,
         "Удар Inbound: " + var2.getSerializedName() + " ×" + var3 + (var4 > 0 ? ", разброс " + var4 : ""),
         Mth.floor(var6.x) + " " + Mth.floor(var6.y) + " " + Mth.floor(var6.z) + " (" + describe(var0, var5) + var9 + ")"
      );
   }

   public static void journal(String var0, String var1, String var2) {
      try {
         FLPVActionLog.log(var0, "", var1, var2);
      } catch (RuntimeException var4) {
         Inbound.LOG.warn("FLPV journal: {}", var4.toString());
      }
   }

   private static String describe(ServerLevel var0, Target var1) {
      if (var1 instanceof Target.Point) {
         return "point";
      } else if (var1 instanceof Target.Ground) {
         return "map spot";
      } else if (var1 instanceof Target.OfEntity var5) {
         ServerPlayer var3 = var0.getServer().getPlayerList().getPlayer(var5.uuid());
         if (var3 != null) {
            return "player " + var3.getGameProfile().getName();
         } else {
            Entity var4 = var0.getEntity(var5.uuid());
            return var4 == null ? "entity " + var5.uuid() : "entity " + BuiltInRegistries.ENTITY_TYPE.getKey(var4.getType());
         }
      } else if (var1 instanceof Target.OfSubLevel) {
         return "aircraft";
      } else {
         Target.Sighted var2 = (Target.Sighted)var1;
         return describe(var0, var2.quarry()) + " at last seen place";
      }
   }

   public static void confirm(ServerPlayer var0, WeaponType var1, int var2) {
      var0.displayClientMessage(
         Component.translatable("inbound.launched." + var1.getSerializedName(), new Object[]{(var2 + 19) / 20, Component.keybind("key.inbound.camera")})
            .withStyle(ChatFormatting.RED),
         true
      );
      var0.playNotifySound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, 1.0F, var1.spec().confirmPitch());
   }

   private sealed interface Course permits StrikeService.Loop, StrikeService.Through {
      int options();

      Route from(Vec3 var1, double var2, int var4);

      Vec3 heading();

      Vec3 afar(WeaponType var1);
   }

   private record Loop(Vec3 point, Vec3 dir, double length, double entry, double side) implements StrikeService.Course {
      @Override
      public int options() {
         return 2;
      }

      @Override
      public Route from(Vec3 var1, double var2, int var4) {
         return Route.plan(var1, this.point, this.dir, Math.max(0.0, this.length - var2), this.entry, var4 == 0 ? this.side : -this.side);
      }

      @Override
      public Vec3 heading() {
         return this.point;
      }

      @Override
      public Vec3 afar(WeaponType var1) {
         double var2 = Math.max(this.length, this.entry);
         return new Vec3(this.point.x - this.dir.x * var2, 0.0, this.point.z - this.dir.z * var2);
      }
   }

   public record Result(boolean ok, int eta) {
      static final StrikeService.Result FAILED = new StrikeService.Result(false, 0);
   }

   private record Slot(Vec3 rail, int ready, int hidden) {
      static StrikeService.Slot reserve(ServerLevel var0, Launcher var1) {
         long var2 = var0.getGameTime();
         int[] var4 = var1.reserve(var2, var1.rack().minReady(), var1.rack().busyTicks());
         return new StrikeService.Slot(var1.railPoint(var4[0]), var4[1], var1.raisingTicks(var2));
      }
   }

   private record Stand(@Nullable LaunchSite.Post post, @Nullable FixedLauncherBlockEntity fixed, @Nullable Vec3 from) {
      static StrikeService.Stand fixed(FixedLauncherBlockEntity var0) {
         return new StrikeService.Stand((LaunchSite.Post)null, var0, var0.position());
      }
   }

   private record Through(Vec3 point, Waypoints via) implements StrikeService.Course {
      @Override
      public int options() {
         return 1;
      }

      @Override
      public Route from(Vec3 var1, double var2, int var4) {
         return this.via.route(var1);
      }

      @Override
      public Vec3 heading() {
         return this.via.points().get(0);
      }

      @Override
      public Vec3 afar(WeaponType var1) {
         return this.via.afar(this.point, var1.spec().finalLeg());
      }
   }
}
