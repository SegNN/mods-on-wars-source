package ivf.forge.api;

import ivf.aircraft.mi8.Mi8Definition;
import ivf.aircraft.mi8.Mi8Variant;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8CrashFlight;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.light.GlowLights;
import ivf.forge.client.particle.BlastClient;
import ivf.forge.fire.OilFires;
import ivf.forge.launcher.LauncherNetwork;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.Kitted;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.Paintable;
import ivf.forge.vehicle.ThrownObjects;
import ivf.forge.vehicle.VehicleCages;
import ivf.forge.vehicle.VehicleCustomization;
import ivf.forge.vehicle.VehicleMarkings;
import ivf.forge.vehicle.VehicleSafeZones;
import ivf.forge.vehicle.VehicleTrunk;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponDamage;
import ivf.forge.vehicle.WheelContact;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleCatalog;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import ivf.humvee.VehicleProfile;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.WheeledVehicle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public final class IvfFleetApi {
   public static final int API_VERSION = 29;
   public static final int WEAPON_ANY = 0;
   public static final int WEAPON_LIGHT = 1;
   public static final int WEAPON_HEAVY = 2;
   public static final String SU25 = "su25:su25";
   public static final String F16 = "f16:f16";
   public static final String MI8 = "mi8:mi8";
   public static final String MI8SH = "mi8:mi8amtsh";
   public static final String AH1Z = "ah1z:ah1z";

   private static boolean su25(String modelId) {
      return "su25:su25".equals(modelId);
   }

   private static boolean f16(String modelId) {
      return "f16:f16".equals(modelId);
   }

   private static boolean jet(String modelId) {
      return su25(modelId) || f16(modelId);
   }

   private static boolean mi8(String modelId) {
      return "mi8:mi8".equals(modelId) || "mi8:mi8amtsh".equals(modelId);
   }

   private static boolean ah1z(String modelId) {
      return "ah1z:ah1z".equals(modelId);
   }

   private static boolean heli(String modelId) {
      return mi8(modelId) || ah1z(modelId);
   }

   private IvfFleetApi() {
   }

   public static List<String> modelIds() {
      ArrayList<String> ids = new ArrayList<>(VehicleCatalog.modelIds());
      ids.addAll(TrackedSpec.modelIds());
      ids.add("su25:su25");
      ids.add("mi8:mi8");
      ids.add("ah1z:ah1z");
      ids.add("f16:f16");
      ids.add("mi8:mi8amtsh");
      return List.copyOf(ids);
   }

   private static Optional<TrackedSpec> trackedSpec(String modelId) {
      return TrackedSpec.byModelId(modelId);
   }

   public static String name(String modelId) {
      if (su25(modelId)) {
         return "Су-25";
      } else if (f16(modelId)) {
         return "F-16C";
      } else if ("mi8:mi8amtsh".equals(modelId)) {
         return "Ми-8АМТШ";
      } else if (mi8(modelId)) {
         return "Ми-8";
      } else {
         return ah1z(modelId) ? "AH-1Z Вайпер" : trackedSpec(modelId).map(TrackedSpec::nameRu).orElseGet(() -> VehicleCatalog.name(modelId));
      }
   }

   public static String family(String modelId) {
      if (su25(modelId)) {
         return "su25";
      } else if (f16(modelId)) {
         return "f16";
      } else if (mi8(modelId)) {
         return "mi8";
      } else {
         return ah1z(modelId) ? "ah1z" : trackedSpec(modelId).map(TrackedSpec::family).orElseGet(() -> VehicleCatalog.family(modelId));
      }
   }

   public static String vehicleClass(String modelId) {
      return !jet(modelId) && !heli(modelId)
         ? trackedSpec(modelId).map(TrackedSpec::vehicleClass).orElseGet(() -> VehicleCatalog.vehicleClass(modelId))
         : "AIRCRAFT";
   }

   public static String side(String modelId) {
      if (su25(modelId) || mi8(modelId)) {
         return "red";
      } else {
         return !ah1z(modelId) && !f16(modelId) ? trackedSpec(modelId).map(TrackedSpec::side).orElseGet(() -> VehicleCatalog.side(modelId)) : "blue";
      }
   }

   public static int seats(String modelId) {
      if (jet(modelId)) {
         return 1;
      } else if (mi8(modelId)) {
         return Mi8Definition.INSTANCE.crew().size();
      } else {
         return ah1z(modelId) ? 2 : trackedSpec(modelId).map(s -> s.seats().size()).orElseGet(() -> VehicleCatalog.seats(modelId));
      }
   }

   public static double[] size(String modelId) {
      if (su25(modelId)) {
         return new double[]{14.4, 4.8, 15.4};
      } else if (f16(modelId)) {
         return new double[]{11.5, 6.4, 17.9};
      } else if (mi8(modelId)) {
         return new double[]{21.3, 5.6, 25.2};
      } else {
         return ah1z(modelId) ? new double[]{17.8, 4.4, 14.6} : trackedSpec(modelId).map(TrackedSpec::size).orElseGet(() -> VehicleCatalog.size(modelId));
      }
   }

   public static String icon(String modelId) {
      if (su25(modelId)) {
         return "ivf:textures/item/su25.png";
      } else if (f16(modelId)) {
         return "ivf:textures/item/f16.png";
      } else if ("mi8:mi8amtsh".equals(modelId)) {
         return "ivf:textures/item/mi8amtsh.png";
      } else if (mi8(modelId)) {
         return "ivf:textures/item/mi8.png";
      } else {
         return ah1z(modelId) ? "ivf:textures/item/ah1z.png" : trackedSpec(modelId).map(TrackedSpec::icon).orElseGet(() -> VehicleCatalog.icon(modelId));
      }
   }

   public static List<String> paintIds(String modelId) {
      return !jet(modelId) && !heli(modelId)
         ? trackedSpec(modelId)
            .map(s -> VehiclePaints.of(s.paintFamily()).stream().map(VehiclePaints.Paint::id).toList())
            .orElseGet(() -> VehicleCatalog.paintIds(modelId))
         : List.of("green");
   }

   public static String paintName(String modelId, String paintId) {
      return !jet(modelId) && !heli(modelId)
         ? trackedSpec(modelId).map(s -> trackedPaint(s, paintId).nameRu()).orElseGet(() -> VehicleCatalog.paintName(modelId, paintId))
         : "Заводская";
   }

   public static String paintTexture(String modelId, String paintId) {
      if (su25(modelId)) {
         return "ivf:textures/qmp/su25/su25_green.png";
      } else if (f16(modelId)) {
         return "ivf:textures/f16/f16_grey.png";
      } else if (mi8(modelId)) {
         return "ivf:textures/mi8/mi8_camo.png";
      } else {
         return ah1z(modelId)
            ? "ivf:textures/qmp/ah1z/ah1z_marine.png"
            : trackedSpec(modelId).map(s -> trackedPaint(s, paintId).texture()).orElseGet(() -> VehicleCatalog.paintTexture(modelId, paintId));
      }
   }

   private static VehiclePaints.Paint trackedPaint(TrackedSpec spec, String paintId) {
      return VehiclePaints.paint(spec.paintFamily(), paintId)
         .orElseThrow(() -> new IllegalArgumentException("Paint " + paintId + " does not exist for " + spec.modelId()));
   }

   public static List<String> kitIds(String modelId) {
      return !jet(modelId) && !heli(modelId)
         ? trackedSpec(modelId)
            .map(s -> VehicleKit.forFamily(s.modelId()).stream().map(VehicleKit::id).toList())
            .orElseGet(() -> VehicleCatalog.kitIds(modelId))
         : List.of();
   }

   public static boolean tracked(String modelId) {
      return TrackedSpec.byModelId(modelId).isPresent();
   }

   public static String vehicleRole(String modelId) {
      return !jet(modelId) && !heli(modelId) ? trackedSpec(modelId).map(TrackedSpec::role).orElseGet(() -> VehicleCatalog.vehicleClass(modelId)) : "AIRCRAFT";
   }

   public static List<String> seatRoles(String modelId) {
      if (jet(modelId)) {
         return List.of("DRIVER");
      } else if (heli(modelId)) {
         ArrayList<String> roles = new ArrayList<>();

         for (int i = 0; i < seats(modelId); i++) {
            roles.add(i == 0 ? "DRIVER" : (i == 1 ? "GUNNER" : "PASSENGER"));
         }

         return List.copyOf(roles);
      } else {
         Optional<TrackedSpec> spec = TrackedSpec.byModelId(modelId);
         if (spec.isPresent()) {
            return spec.get().seatRoles().stream().map(Enum::name).toList();
         } else {
            HumveeVariant v = VehicleCatalog.variant(modelId).orElseThrow(() -> new IllegalArgumentException("Unknown IVF model id: " + modelId));
            ArrayList<String> roles = new ArrayList<>();

            for (int seat = 0; seat < v.seats().size(); seat++) {
               roles.add(seat == 0 ? "DRIVER" : (seat == v.gunnerSeat() ? "GUNNER" : "PASSENGER"));
            }

            return List.copyOf(roles);
         }
      }
   }

   public static String kitName(String kitId) {
      return VehicleCatalog.kitName(kitId);
   }

   public static String kitIvPartId(String kitId) {
      return VehicleCatalog.kitIvPartId(kitId);
   }

   public static Entity spawn(
      ServerLevel level, String modelId, String paintId, Collection<String> kitIds, double x, double y, double z, float yawDegrees, CompoundTag savedState
   ) {
      return spawn(level, modelId, paintId, kitIds, x, y, z, yawDegrees, savedState, false);
   }

   public static Entity spawnExhibit(
      ServerLevel level, String modelId, String paintId, Collection<String> kitIds, double x, double y, double z, float yawDegrees
   ) {
      if (!jet(modelId) && !heli(modelId)) {
         Entity vehicle = spawn(level, modelId, paintId, kitIds, x, y, z, yawDegrees, null, true);
         if (vehicle != null) {
            setDisplayMode(vehicle, true);
         }

         return vehicle;
      } else {
         return null;
      }
   }

   public static List<ItemStack> trunkItems(Entity e) {
      if (e instanceof HumveeEntity h) {
         VehicleTrunk trunk = h.level().isClientSide ? null : h.trunk();
         ArrayList<ItemStack> out = new ArrayList<>();
         if (trunk != null) {
            for (int i = 0; i < trunk.getContainerSize(); i++) {
               if (!trunk.getItem(i).isEmpty()) {
                  out.add(trunk.getItem(i).copy());
               }
            }
         }

         return out;
      } else {
         return null;
      }
   }

   public static boolean isExhibit(Entity e) {
      return e instanceof HumveeEntity h && h.exhibit() || e instanceof Bmp2Entity b && b.exhibit();
   }

   private static Entity spawn(
      ServerLevel level,
      String modelId,
      String paintId,
      Collection<String> kitIds,
      double x,
      double y,
      double z,
      float yawDegrees,
      CompoundTag savedState,
      boolean exhibit
   ) {
      if (su25(modelId)) {
         return level == null ? null : Su25Entity.spawn(level, x, y, z, yawDegrees);
      } else if (f16(modelId)) {
         return level == null ? null : F16Entity.spawn(level, x, y, z, yawDegrees);
      } else if ("mi8:mi8amtsh".equals(modelId)) {
         return level == null ? null : Mi8Entity.spawn(level, x, y, z, yawDegrees, null, Mi8Variant.AMTSH);
      } else if (mi8(modelId)) {
         return level == null ? null : Mi8Entity.spawn(level, x, y, z, yawDegrees);
      } else if (ah1z(modelId)) {
         return level == null ? null : Ah1zEntity.spawn(level, x, y, z, yawDegrees);
      } else {
         TrackedSpec trackedSpec = TrackedSpec.byModelId(modelId).orElse(null);
         if (trackedSpec != null) {
            if (level == null) {
               return null;
            } else {
               Bmp2Entity vehicle = Bmp2Entity.spawn(level, x, y + 0.05, z, yawDegrees, trackedSpec, exhibit);
               if (vehicle == null) {
                  return null;
               } else {
                  if (savedState != null) {
                     vehicle.restoreStored(savedState);
                  }

                  if (paintId != null) {
                     VehiclePaints.paint(trackedSpec.paintFamily(), paintId).ifPresent(p -> vehicle.setPaint(p.slot()));
                  }

                  if (kitIds != null) {
                     vehicle.setKits(parseKits(kitIds));
                  }

                  return vehicle;
               }
            }
         } else {
            HumveeVariant variant = VehicleCatalog.variant(modelId).orElse(null);
            if (variant != null && level != null) {
               HumveeLivery paint = savedState == null
                  ? VehiclePaints.of(variant.family()).get(0).slot()
                  : VehicleCustomization.paintOf(variant.family(), savedState);
               if (paintId != null) {
                  paint = VehiclePaints.paint(variant.family(), paintId).map(VehiclePaints.Paint::slot).orElse(paint);
               }

               HumveeEntity vehicle = HumveeEntity.spawn(level, x, y + variant.rootGround() + 0.1, z, yawDegrees, variant, paint, null, exhibit);
               if (vehicle == null) {
                  return null;
               } else {
                  if (savedState != null) {
                     vehicle.restoreStored(savedState);
                  }

                  if (paintId != null) {
                     vehicle.setPaint(paint);
                  }

                  if (kitIds != null) {
                     vehicle.setKits(parseKits(kitIds));
                  }

                  return vehicle;
               }
            } else {
               return null;
            }
         }
      }
   }

   public static CompoundTag save(Entity vehicle) {
      if (vehicle instanceof Su25Entity) {
         CompoundTag tag = new CompoundTag();
         tag.putString("IvfModel", "su25:su25");
         tag.putInt("IvfApi", 29);
         return tag;
      } else if (vehicle instanceof Mi8Entity || vehicle instanceof Ah1zEntity || vehicle instanceof F16Entity) {
         CompoundTag tag = new CompoundTag();
         tag.putString("IvfModel", modelId(vehicle));
         tag.putInt("IvfApi", 29);
         return tag;
      } else if (vehicle instanceof Bmp2Entity b) {
         CompoundTag tag = b.storedState();
         tag.putString("IvfModel", b.spec().modelId());
         tag.putInt("IvfApi", 29);
         return tag;
      } else if (vehicle instanceof HumveeEntity h) {
         CompoundTag tag = h.storedState();
         tag.putString("IvfModel", h.variant().modelId());
         tag.putInt("IvfApi", 29);
         return tag;
      } else {
         return null;
      }
   }

   public static boolean isIvfVehicle(Entity e) {
      return e instanceof HumveeEntity
         || e instanceof Bmp2Entity
         || e instanceof Su25Entity
         || e instanceof Mi8Entity
         || e instanceof Ah1zEntity
         || e instanceof F16Entity;
   }

   public static String modelId(Entity e) {
      return e instanceof HumveeEntity h
         ? h.variant().modelId()
         : (
            e instanceof Bmp2Entity b
               ? b.spec().modelId()
               : (
                  e instanceof Su25Entity
                     ? "su25:su25"
                     : (
                        e instanceof Mi8Entity m
                           ? (m.variant() == Mi8Variant.AMTSH ? "mi8:mi8amtsh" : "mi8:mi8")
                           : (e instanceof Ah1zEntity ? "ah1z:ah1z" : (e instanceof F16Entity ? "f16:f16" : null))
                     )
               )
         );
   }

   public static String paintId(Entity e) {
      return !(e instanceof HumveeEntity) && !(e instanceof Bmp2Entity)
         ? (!(e instanceof Su25Entity) && !(e instanceof Mi8Entity) && !(e instanceof Ah1zEntity) && !(e instanceof F16Entity) ? null : "green")
         : ((Paintable)e).livery().id();
   }

   public static void setPaint(Entity e, String paintId) {
      if (e instanceof HumveeEntity h) {
         VehiclePaints.paint(h.variant().family(), paintId).ifPresent(p -> h.setPaint(p.slot()));
      } else if (e instanceof Bmp2Entity b) {
         VehiclePaints.paint(b.paintFamily(), paintId).ifPresent(p -> b.setPaint(p.slot()));
      }
   }

   public static Set<String> kitIds(Entity e) {
      LinkedHashSet<String> result = new LinkedHashSet<>();
      if (e instanceof Kitted k && isIvfVehicle(e)) {
         for (VehicleKit kit : k.kits()) {
            result.add(kit.id());
         }
      }

      return result;
   }

   public static void setKits(Entity e, Collection<String> kitIds) {
      if (e instanceof Kitted k && isIvfVehicle(e) && kitIds != null) {
         k.setKits(parseKits(kitIds));
      }
   }

   public static boolean isDestroyed(Entity e) {
      return e instanceof HumveeEntity h && (h.isRemoved() || h.hullHealth() <= 0.0F)
         || e instanceof Bmp2Entity b && (b.isRemoved() || b.hullHealth() <= 0.0F)
         || e instanceof Su25Entity s && (s.isRemoved() || s.wreckStage().destroyed())
         || e instanceof Mi8Entity m && (m.isRemoved() || m.wrecked())
         || e instanceof Ah1zEntity v && (v.isRemoved() || v.wrecked())
         || e instanceof F16Entity f && (f.isRemoved() || f.wreckStage().destroyed());
   }

   public static UUID lastAttacker(Entity e) {
      return e instanceof HumveeEntity h ? h.lastAttacker() : (e instanceof Bmp2Entity b ? b.lastAttacker() : null);
   }

   public static boolean isWreck(Entity e) {
      return e instanceof HumveeEntity h && h.hullHealth() <= 0.0F
         || e instanceof Bmp2Entity b && b.hullHealth() <= 0.0F
         || e instanceof Su25Entity s && s.wreckStage().destroyed()
         || e instanceof Mi8Entity m && m.wrecked()
         || e instanceof Ah1zEntity v && v.wrecked()
         || e instanceof F16Entity f && f.wreckStage().destroyed();
   }

   public static boolean hasOccupants(Entity e) {
      return isIvfVehicle(e) && !e.getPassengers().isEmpty();
   }

   public static boolean isOverturned(Entity e) {
      return e instanceof HumveeEntity h && !h.isRemoved() && h.isOverturned() || e instanceof Bmp2Entity b && !b.isRemoved() && b.overturned();
   }

   public static int startFire(ServerLevel level, double x, double y, double z, int power, int seconds, boolean weak) {
      return OilFires.start(level, x, y, z, power, seconds, weak);
   }

   public static boolean stopFire(ServerLevel level, int id) {
      return OilFires.stop(level, id);
   }

   public static int stopFiresNear(ServerLevel level, double x, double z, double radius) {
      return OilFires.stopNear(level, x, z, radius);
   }

   public static List<double[]> glowLights() {
      return GlowLights.snapshot();
   }

   public static List<double[]> fires(ServerLevel level) {
      ArrayList<double[]> out = new ArrayList<>();

      for (OilFires.Fire f : OilFires.list(level)) {
         out.add(new double[]{f.id(), f.x(), f.y(), f.z(), f.power(), f.weak() ? 1.0 : 0.0, OilFires.secondsLeft(level, f)});
      }

      return out;
   }

   public static int crashFlight(ServerLevel level, double fromX, double fromZ, double toX, double toZ, double height, double speed) {
      return level == null ? -1 : Mi8CrashFlight.start(level, fromX, fromZ, toX, toZ, height, speed);
   }

   public static double[] crashFlightState(int id) {
      return Mi8CrashFlight.state(id);
   }

   public static Entity crashFlightEntity(int id) {
      return Mi8CrashFlight.entity(id);
   }

   public static boolean stopCrashFlight(int id) {
      return Mi8CrashFlight.stop(id);
   }

   public static void remove(Entity e) {
      if (isIvfVehicle(e) && !e.level().isClientSide && !e.isRemoved()) {
         e.discard();
      }
   }

   public static Entity find(ServerLevel level, UUID entityUuid) {
      if (level != null && entityUuid != null) {
         Entity e = level.getEntity(entityUuid);
         return isIvfVehicle(e) ? e : null;
      } else {
         return null;
      }
   }

   public static void setDisplayMode(Entity e, boolean on) {
      if (e instanceof HumveeEntity h) {
         h.setDisplayMode(on);
      } else if (e instanceof Bmp2Entity b) {
         b.setDisplayMode(on);
      } else if (e instanceof Su25Entity s) {
         s.setDisplayMode(on);
      }
   }

   public static boolean seatDriver(Entity vehicle, ServerPlayer player) {
      if (vehicle instanceof Su25Entity s) {
         if (player != null && !s.isRemoved() && !s.level().isClientSide) {
            if (s.getPassengers().contains(player)) {
               return true;
            } else {
               player.stopRiding();
               return s.mount(player);
            }
         } else {
            return false;
         }
      } else if (vehicle instanceof AircraftEntity a) {
         if (player != null && !a.isRemoved() && !a.level().isClientSide) {
            if (a.getPassengers().contains(player)) {
               return true;
            } else {
               player.stopRiding();
               return a.mount(player);
            }
         } else {
            return false;
         }
      } else if (vehicle instanceof Bmp2Entity b) {
         if (player != null && !b.isRemoved() && !b.level().isClientSide) {
            if (b.getPassengers().contains(player)) {
               if (b.seat(player) == 0) {
                  b.shutAllHatches();
                  return true;
               }

               player.stopRiding();
            }

            for (int seat = 0; seat < b.spec().seats().size(); seat++) {
               if (b.mount(player, seat)) {
                  b.shutAllHatches();
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      } else if (vehicle instanceof HumveeEntity h && player != null && !h.isRemoved() && !h.level().isClientSide) {
         if (h.getPassengers().contains(player)) {
            if (h.seat(player) == 0) {
               h.shutAllPanels();
               return true;
            }

            player.stopRiding();
         }

         for (int seatx = 0; seatx < h.variant().seats().size(); seatx++) {
            if (h.mount(player, seatx)) {
               h.shutAllPanels();
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean seatBot(Entity vehicle, LivingEntity bot, int seat) {
      if (bot == null || bot instanceof Player) {
         return false;
      } else if (vehicle instanceof HumveeEntity h) {
         return h.mountBot(bot, seat);
      } else {
         return vehicle instanceof Bmp2Entity b ? b.mountBot(bot, seat) : false;
      }
   }

   public static void driveBot(Entity vehicle, double throttle, double steer, double brake, boolean parking) {
      if (Double.isFinite(throttle) && Double.isFinite(steer) && Double.isFinite(brake)) {
         double gas = Math.max(0.0, Math.min(1.0, throttle));
         double turn = Math.max(-1.0, Math.min(1.0, steer));
         double stop = Math.max(0.0, Math.min(1.0, brake));
         if (vehicle instanceof HumveeEntity h) {
            h.driveBot(gas, -turn, stop, parking);
         } else if (vehicle instanceof Bmp2Entity b) {
            b.driveBot((float)gas, (float)turn, parking || stop > 0.05);
         }
      }
   }

   public static boolean driveBotReverse(Entity vehicle, boolean reverse) {
      return vehicle instanceof HumveeEntity h ? h.driveBotReverse(reverse) : vehicle instanceof Bmp2Entity b && b.driveBotReverse(reverse);
   }

   public static double[] driveInfo(Entity vehicle) {
      if (vehicle instanceof Bmp2Entity b) {
         if (!b.isRemoved() && !b.level().isClientSide) {
            TrackedSpec.Gear gear = b.spec().gear();
            TrackedSpec.Drive drive = b.spec().drive();
            double base = Math.abs(gear.rollers().get(gear.frontEnd()).center().z() - gear.rollers().get(gear.rearEnd()).center().z());
            return new double[]{b.rig().speed(), headingYaw(b), base, 0.0, b.spec().size()[2], drive.forward(), 0.0, b.spec().mass(), drive.turnRadius()};
         } else {
            return null;
         }
      } else if (vehicle instanceof HumveeEntity h && !h.isRemoved() && !h.level().isClientSide) {
         HumveeRig rig = h.rig();
         WheeledVehicle car = rig.car();
         double front = 0.0;
         double rear = 0.0;
         int nf = 0;
         int nr = 0;

         for (WheeledVehicle.Wheel wheel : car.wheels()) {
            double z = wheel.definition().hub().z();
            if (wheel.steering() != null) {
               front += z;
               nf++;
            } else {
               rear += z;
               nr++;
            }
         }

         double base = nf > 0 && nr > 0 ? front / nf - rear / nr : 0.0;
         double limit = nf > 0 ? car.maximumSteeringAngle() : 0.0;
         double speed = rig.speed();
         VehicleProfile profile = h.variant().profile();
         double now = nf > 0 ? profile.steeringAuthority(speed, limit) : 0.0;
         return new double[]{
            speed,
            headingYaw(h),
            base,
            limit,
            size(h.variant().modelId())[2],
            profile.powertrain().governorSpeed(),
            now,
            h.variant().curbMass(),
            now > 1.0E-6 ? base / Math.tan(now) : 0.0
         };
      } else {
         return null;
      }
   }

   public static void unseatBot(Entity vehicle, LivingEntity bot) {
      if (bot != null && vehicle != null && !(bot instanceof Player) && !bot.level().isClientSide && bot.getVehicle() == vehicle && isIvfVehicle(vehicle)) {
         Vec3 at = vehicle instanceof HumveeEntity h ? h.getDismountLocationForPassenger(bot) : (vehicle instanceof Bmp2Entity b ? b.getDismountLocationForPassenger(bot) : null);
         bot.stopRiding();
         if (at != null) {
            bot.moveTo(at.x, at.y, at.z, bot.getYRot(), bot.getXRot());
         }
      }
   }

   public static boolean botFire(Entity vehicle, LivingEntity bot, double x, double y, double z, boolean trigger) {
      return bot != null && vehicle != null && !bot.level().isClientSide && isIvfVehicle(vehicle)
         ? vehicle instanceof HumveeEntity h && h.botFire(bot, x, y, z, trigger)
         : false;
   }

   public static void launcherBurst(ServerLevel level, String round, double x, double y, double z, double dx, double dy, double dz) {
      if (level != null && round != null && round.matches("[a-z0-9_]{1,40}")) {
         Vec3 dir = new Vec3(dx, dy, dz);
         dir = dir.lengthSqr() < 1.0E-8 ? new Vec3(0.0, -1.0, 0.0) : dir.normalize();
         BlockState state = level.getBlockState(BlockPos.containing(x + dir.x * 0.3, y + dir.y * 0.3, z + dir.z * 0.3));
         int hit = !state.isAir() ? 0 : 3;
         LauncherNetwork.CHANNEL
            .send(
               PacketDistributor.NEAR.with(() -> new TargetPoint(x, y, z, 320.0, level.dimension())),
               new LauncherNetwork.Burst(
                  "launcher_ammo_" + round, x, y, z, (float)dir.x, (float)dir.y, (float)dir.z, Block.getId(state), hit, false
               )
            );
      }
   }

   public static boolean blast(Level level, double x, double y, double z, double kg, String kind, boolean air) {
      return level != null && level.isClientSide && BlastClient.api(x, y, z, kg, kind, air);
   }

   public static boolean mortarBomb(ServerLevel level, LivingEntity shooter, boolean heavy, double x, double y, double z) {
      return level != null && MountedWeapons.dropBomb(level, shooter, heavy, new ivf.physics.math.Vec3(x, y, z)) >= 0L;
   }

   public static double[] hull(Entity vehicle, double fx, double fy, double fz, double tx, double ty, double tz) {
      return ThrownObjects.hull(vehicle, new ivf.physics.math.Vec3(fx, fy, fz), new ivf.physics.math.Vec3(tx, ty, tz));
   }

   public static double[] pointMotion(Entity vehicle, double x, double y, double z) {
      return ThrownObjects.motion(vehicle, new ivf.physics.math.Vec3(x, y, z));
   }

   public static double fragment(
      Entity vehicle, DamageSource source, float amount, double x, double y, double z, double dx, double dy, double dz, boolean strike
   ) {
      return ThrownObjects.fragment(vehicle, source, amount, new ivf.physics.math.Vec3(x, y, z), new ivf.physics.math.Vec3(dx, dy, dz), strike);
   }

   public static List<Entity> vehicles(ServerLevel level) {
      return level == null ? List.of() : VehicleWorld.vehicles(level);
   }

   public static boolean wheelOver(Entity vehicle, double x, double y, double z, double radius, double height) {
      return WheelContact.over(vehicle, new ivf.physics.math.Vec3(x, y, z), radius, height);
   }

   public static boolean weaponReloading(Entity vehicle) {
      return vehicle instanceof Bmp2Entity b ? b.weaponReloading() : vehicle instanceof HumveeEntity h && h.weaponReloading();
   }

   public static boolean botFire(Entity vehicle, LivingEntity bot, double x, double y, double z, int weaponKind, boolean trigger) {
      if (bot == null || vehicle == null || bot.level().isClientSide || !isIvfVehicle(vehicle)) {
         return false;
      } else {
         return vehicle instanceof Bmp2Entity b
            ? b.botFire(bot, x, y, z, weaponKind, trigger)
            : vehicle instanceof HumveeEntity h && h.botFire(bot, x, y, z, weaponKind, trigger);
      }
   }

   public static int wheelsLost(Entity vehicle) {
      if (vehicle instanceof HumveeEntity h && !h.isRemoved()) {
         return h.wheelsLost();
      } else {
         return vehicle instanceof Bmp2Entity b && !b.isRemoved() ? b.tracksLost() : 0;
      }
   }

   public static boolean driveLost(Entity vehicle) {
      return vehicle instanceof HumveeEntity h && !h.isRemoved() ? h.driveLost() : vehicle instanceof Bmp2Entity b && !b.isRemoved() && b.driveLost();
   }

   public static Entity vehicleOf(Entity ridden) {
      for (Entity e = ridden; e != null; e = e.getVehicle()) {
         if (isIvfVehicle(e)) {
            return e;
         }
      }

      return null;
   }

   public static boolean forbidsHandheldWeapon(Entity rider) {
      if (rider != null && rider.getVehicle() instanceof AircraftEntity) {
         return true;
      } else if (rider != null && rider.getVehicle() instanceof Bmp2Entity b) {
         return !b.isRemoved() && b.seat(rider) >= 0;
      } else if (rider != null && rider.getVehicle() instanceof HumveeEntity h && !h.isRemoved()) {
         int seat = h.seat(rider);
         return seat >= 0 && !h.variant().weaponsAllowed(seat);
      } else {
         return false;
      }
   }

   public static double[] cargoBed(Entity e) {
      return e instanceof HumveeEntity h && !h.isRemoved() ? h.variant().cargoBed() : null;
   }

   public static Vec3 worldPoint(Entity e, double x, double y, double z) {
      if (e instanceof Bmp2Entity b) {
         if (!b.isRemoved() && !b.level().isClientSide) {
            ivf.physics.math.Vec3 p = b.hullPose().worldPoint(new ivf.physics.math.Vec3(x, y, z));
            return new Vec3(p.x(), p.y(), p.z());
         } else {
            return null;
         }
      } else if (e instanceof HumveeEntity h && !h.isRemoved() && !h.level().isClientSide) {
         ivf.physics.math.Vec3 p = VehicleWorld.get(h.level()).root(h).worldPoint(new ivf.physics.math.Vec3(x, y, z));
         return new Vec3(p.x(), p.y(), p.z());
      } else {
         return null;
      }
   }

   public static float headingYaw(Entity e) {
      if (e instanceof Bmp2Entity b) {
         if (!b.isRemoved() && !b.level().isClientSide) {
            ivf.physics.math.Vec3 forward = b.hullPose().rotation().rotate(ivf.physics.math.Vec3.Z);
            return (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
         } else {
            return Float.NaN;
         }
      } else if (e instanceof HumveeEntity h && !h.isRemoved() && !h.level().isClientSide) {
         ivf.physics.math.Vec3 forward = VehicleWorld.get(h.level()).root(h).rotation().rotate(ivf.physics.math.Vec3.Z);
         return (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
      } else {
         return Float.NaN;
      }
   }

   public static double[] renderedPose(Entity e, float partial) {
      if (e instanceof HumveeEntity h && !h.isRemoved() && h.level().isClientSide && h.poseBuffer.ready()) {
         BodyState root = VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id());
         if (root == null) {
            return null;
         } else {
            ivf.physics.math.Vec3 p = root.position();
            Quat q = root.rotation();
            return new double[]{p.x(), p.y(), p.z(), q.x(), q.y(), q.z(), q.w()};
         }
      } else {
         return null;
      }
   }

   public static double speed(Entity e) {
      if (e instanceof Bmp2Entity b) {
         return !b.isRemoved() && !b.level().isClientSide ? Math.abs(b.rig().speed()) : 0.0;
      } else {
         return e instanceof HumveeEntity h && !h.isRemoved() && !h.level().isClientSide ? Math.abs(h.rig().speed()) : 0.0;
      }
   }

   public static void setCargo(Entity e, int crates) {
      if (e instanceof HumveeEntity h && !h.level().isClientSide && h.variant().cargoBed() != null) {
         h.setCargo(crates);
      }
   }

   public static void resupply(Entity e) {
      if (e instanceof HumveeEntity h && !h.level().isClientSide) {
         h.resupply();
      } else if (e instanceof Bmp2Entity b && !b.level().isClientSide) {
         b.resupply();
      }
   }

   public static boolean setFuel(Entity e, double fraction) {
      if (e instanceof Bmp2Entity b) {
         if (!b.level().isClientSide && !b.isRemoved() && Double.isFinite(fraction)) {
            b.setFuelFraction(fraction);
            return true;
         } else {
            return false;
         }
      } else if (e instanceof HumveeEntity h && !h.level().isClientSide && !h.isRemoved() && Double.isFinite(fraction)) {
         h.setFuelFraction(fraction);
         return true;
      } else {
         return false;
      }
   }

   public static boolean alarm(Entity e, int ticks) {
      if (e instanceof HumveeEntity h && !h.level().isClientSide && !h.isRemoved() && ticks > 0) {
         h.alarm(ticks);
         return true;
      } else {
         return false;
      }
   }

   public static CompoundTag markings(Entity e) {
      return e instanceof VehicleMarkings.Carrier c ? c.markings().tag() : null;
   }

   public static boolean setMarkings(Entity e, CompoundTag signs) {
      return e != null && !e.level().isClientSide && VehicleMarkings.set(e, VehicleMarkings.fromTag(signs));
   }

   public static String openMarkingEditor(ServerPlayer player, Entity e) {
      return player != null && e != null ? VehicleMarkings.open(player, e, true) : "message.ivf.markings.cannot";
   }

   public static void setSafeZoneGate(Predicate<Entity> gate) {
      VehicleSafeZones.gate = gate;
   }

   public static void setMarkingGate(BiFunction<ServerPlayer, Entity, String> gate) {
      VehicleMarkings.gate = gate;
   }

   public static void setMarkingListener(BiConsumer<Entity, CompoundTag> listener) {
      VehicleMarkings.listener = listener;
   }

   public static void setMarkingCharge(BiFunction<ServerPlayer, Integer, String> charge) {
      VehicleMarkings.charge = charge;
   }

   public static CompoundTag cages(Entity e) {
      return e instanceof VehicleCages.Carrier c ? c.cages().tag() : null;
   }

   public static boolean setCages(Entity e, CompoundTag panels) {
      return e != null && !e.level().isClientSide && VehicleCages.set(e, VehicleCages.fromTag(panels));
   }

   public static String openCageEditor(ServerPlayer player, Entity e) {
      return player != null && e != null ? VehicleCages.open(player, e, true) : "message.ivf.cages.cannot";
   }

   public static void setCageGate(BiFunction<ServerPlayer, Entity, String> gate) {
      VehicleCages.gate = gate;
   }

   public static void setCageListener(BiConsumer<Entity, CompoundTag> listener) {
      VehicleCages.listener = listener;
   }

   public static void setCageCharge(BiFunction<ServerPlayer, Integer, String> charge) {
      VehicleCages.charge = charge;
   }

   public static Entity weaponCarrier(DamageSource source) {
      return source instanceof WeaponDamage.Source s ? s.carrier() : null;
   }

   public static double weaponCalibre(DamageSource source) {
      return source instanceof WeaponDamage.Source s ? s.calibre() : 0.0;
   }

   public static String weaponMunition(DamageSource source) {
      return source instanceof WeaponDamage.Source s ? s.munition() : "";
   }

   private static List<VehicleKit> parseKits(Collection<String> ids) {
      ArrayList<VehicleKit> kits = new ArrayList<>();

      for (String id : ids) {
         VehicleKit.parse(id).filter(k -> !kits.contains(k)).ifPresent(kits::add);
      }

      return kits;
   }
}
