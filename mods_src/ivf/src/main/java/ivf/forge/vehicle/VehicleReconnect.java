package ivf.forge.vehicle;

import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class VehicleReconnect {
   private static final String KEY = "IvfVehicleReturn";
   private static final int LOAD_TICKS = 100;
   private static final int LOAD_RADIUS = 4;
   private static final double RANGE_SQUARED = 2500.0;
   private static final TicketType<UUID> TICKET = TicketType.create("ivf_vehicle_return", UUID::compareTo, 100);
   private static final Map<UUID, VehicleReconnect.Attempt> PENDING = new HashMap<>();

   private VehicleReconnect() {
   }

   public static boolean supported(Entity entity) {
      return entity instanceof HumveeEntity
         || entity instanceof Bmp2Entity
         || entity instanceof AircraftEntity
         || entity instanceof Zu23Entity
         || entity instanceof TowedGunEntity;
   }

   public static boolean shouldSave(Entity entity) {
      return !entity.isPassenger() && (entity.getRemovalReason() == null || entity.getRemovalReason().shouldSave());
   }

   private static int seat(Entity vehicle, ServerPlayer player) {
      if (vehicle instanceof HumveeEntity h) {
         return h.seat(player);
      } else if (vehicle instanceof Bmp2Entity b) {
         return b.seat(player);
      } else if (vehicle instanceof AircraftEntity a) {
         return a.crewStation(player);
      } else {
         return (vehicle instanceof Zu23Entity || vehicle instanceof TowedGunEntity) && vehicle.hasPassenger(player) ? 0 : -1;
      }
   }

   private static CompoundTag snapshot(ServerPlayer player) {
      Entity vehicle = player.getVehicle();
      if (!supported(vehicle)) {
         return null;
      } else {
         int seat = seat(vehicle, player);
         if (seat < 0) {
            return null;
         } else {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Vehicle", vehicle.getUUID());
            tag.putInt("Seat", seat);
            tag.putString("Dimension", player.level().dimension().location().toString());
            tag.putDouble("X", player.getX());
            tag.putDouble("Y", player.getY());
            tag.putDouble("Z", player.getZ());
            return tag;
         }
      }
   }

   public static void save(ServerPlayer player, CompoundTag tag) {
      CompoundTag resume = snapshot(player);
      if (supported(player.getVehicle())) {
         tag.remove("RootVehicle");
      }

      if (resume == null && player.getPersistentData().contains("IvfVehicleReturn", 10)) {
         resume = player.getPersistentData().getCompound("IvfVehicleReturn").copy();
      }

      if (resume != null) {
         tag.put("IvfVehicleReturn", resume);
      }
   }

   public static void load(ServerPlayer player, CompoundTag tag) {
      player.getPersistentData().remove("IvfVehicleReturn");
      if (tag.contains("IvfVehicleReturn", 10)) {
         player.getPersistentData().put("IvfVehicleReturn", tag.getCompound("IvfVehicleReturn").copy());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void logout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         CompoundTag var4 = snapshot(player);
         VehicleReconnect.Attempt pending = PENDING.remove(player.getUUID());
         if (pending != null) {
            pending.release();
         }

         if (var4 != null) {
            player.getPersistentData().put("IvfVehicleReturn", var4);
         } else if (pending == null) {
            player.getPersistentData().remove("IvfVehicleReturn");
         }

         if (supported(player.getVehicle())) {
            player.stopRiding();
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         VehicleReconnect.Attempt previous = PENDING.remove(player.getUUID());
         if (previous != null) {
            previous.release();
         }

         CompoundTag data = player.getPersistentData();
         if (data.contains("IvfVehicleReturn", 10)) {
            CompoundTag tag = data.getCompound("IvfVehicleReturn");
            Vec3 origin = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
            if (tag.hasUUID("Vehicle")
               && tag.contains("Seat", 3)
               && tag.getInt("Seat") >= 0
               && tag.contains("X", 6)
               && tag.contains("Y", 6)
               && tag.contains("Z", 6)
               && Double.isFinite(origin.x)
               && Double.isFinite(origin.y)
               && Double.isFinite(origin.z)
               && !(Math.abs(origin.x) > 3.0E7)
               && !(Math.abs(origin.z) > 3.0E7)
               && !(Math.abs(origin.y) > 2.0E7)
               && tag.getString("Dimension").equals(player.level().dimension().location().toString())) {
               VehicleReconnect.Attempt attempt = new VehicleReconnect.Attempt(player, tag.getUUID("Vehicle"), tag.getInt("Seat"), origin);
               if (attempt.complete()) {
                  data.remove("IvfVehicleReturn");
               } else {
                  attempt.level.getChunkSource().addRegionTicket(TICKET, attempt.chunk, 4, player.getUUID());
                  PENDING.put(player.getUUID(), attempt);
               }
            } else {
               data.remove("IvfVehicleReturn");
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<VehicleReconnect.Attempt> it = PENDING.values().iterator();

         while (it.hasNext()) {
            VehicleReconnect.Attempt attempt = it.next();
            if (attempt.complete() || --attempt.ticks <= 0) {
               attempt.player.getPersistentData().remove("IvfVehicleReturn");
               attempt.release();
               it.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      PENDING.clear();
   }

   private static boolean mount(Entity vehicle, ServerPlayer player, int seat) {
      if (vehicle instanceof HumveeEntity h) {
         return h.restoreRider(player, seat);
      } else if (vehicle instanceof Bmp2Entity b) {
         return b.restoreRider(player, seat);
      } else if (vehicle instanceof Ah1zEntity a) {
         return a.mount(player, seat);
      } else if (vehicle instanceof Mi8Entity m) {
         return m.mount(player, seat);
      } else if (vehicle instanceof Su25Entity s) {
         return seat == 0 && s.mount(player);
      } else {
         return vehicle instanceof F16Entity f
            ? seat == 0 && f.mount(player)
            : (vehicle instanceof Zu23Entity || vehicle instanceof TowedGunEntity) && seat == 0 && vehicle.getPassengers().isEmpty() && player.startRiding(vehicle);
      }
   }

   private static final class Attempt {
      final ServerPlayer player;
      final ServerLevel level;
      final UUID vehicle;
      final int seat;
      final Vec3 origin;
      final ChunkPos chunk;
      int ticks = 100;

      Attempt(ServerPlayer player, UUID vehicle, int seat, Vec3 origin) {
         this.player = player;
         this.level = player.serverLevel();
         this.vehicle = vehicle;
         this.seat = seat;
         this.origin = origin;
         this.chunk = new ChunkPos(BlockPos.containing(origin));
      }

      boolean complete() {
         if (!this.player.isRemoved() && this.player.isAlive() && this.player.level() == this.level && !this.player.isPassenger()) {
            Entity entity = this.level.getEntity(this.vehicle);
            if (entity == null) {
               return false;
            } else {
               if (VehicleReconnect.supported(entity)
                  && !entity.isRemoved()
                  && entity.position().distanceToSqr(this.origin) <= 2500.0
                  && VehicleReconnect.mount(entity, this.player, this.seat)) {
                  entity.positionRider(this.player);
               }

               return true;
            }
         } else {
            return true;
         }
      }

      void release() {
         this.level.getChunkSource().removeRegionTicket(VehicleReconnect.TICKET, this.chunk, 4, this.player.getUUID());
      }
   }
}
