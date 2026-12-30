package ivf.forge.vehicle;

import ivf.forge.IvfServerConfig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleRighting;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class VehicleFlipJobs {
   public static final int TICKS = 200;
   public static final int BEAT_TICKS = 14;
   private static final Map<UUID, VehicleFlipJobs.Job> JOBS = new HashMap<>();
   private static final Logger LOG = LoggerFactory.getLogger(VehicleFlipJobs.class);
   private static final Map<UUID, String> LAST_END = new HashMap<>();

   public static int ticks(HumveeVariant variant) {
      return (int)Math.round(VehicleRighting.seconds(variant) * 20.0);
   }

   public static void configure() {
      VehicleRighting.configure(IvfServerConfig.get(IvfServerConfig.FLIP_SECONDS), IvfServerConfig.get(IvfServerConfig.BIKE_FLIP_SECONDS));
   }

   private VehicleFlipJobs() {
   }

   public static boolean active(ServerPlayer player) {
      return JOBS.containsKey(player.getUUID());
   }

   public static int heldTicks(ServerPlayer player) {
      VehicleFlipJobs.Job job = JOBS.get(player.getUUID());
      return job == null ? -1 : job.held;
   }

   public static void hold(ServerPlayer player, int entityId) {
      hold(player, entityId, player.level().getGameTime());
   }

   public static void hold(ServerPlayer player, int entityId, long now) {
      VehicleFlipJobs.Job job = JOBS.get(player.getUUID());
      if (job != null && job.vehicle.getId() == entityId && job.vehicle.level() == player.level()) {
         job.lastBeat = now;
      } else {
         if (job != null) {
            stop(job, 2, 1);
         }

         if (player.level().getEntity(entityId) instanceof HumveeEntity vehicle) {
            int reason = startRefusal(player, vehicle);
            if (reason != 0) {
               send(player, entityId, 3, 0, reason);
            } else {
               JOBS.put(player.getUUID(), new VehicleFlipJobs.Job(player, vehicle, now));
               LOG.debug("flip job of {} on vehicle {} started", player.getGameProfile().getName(), vehicle.getId());
               send(player, entityId, 0, 0, 0);
            }
         } else {
            send(player, entityId, 3, 0, 8);
         }
      }
   }

   public static void release(ServerPlayer player) {
      VehicleFlipJobs.Job job = JOBS.get(player.getUUID());
      if (job != null && job.held < job.ticks) {
         stop(job, 2, 1);
      }
   }

   private static int startRefusal(ServerPlayer player, HumveeEntity vehicle) {
      if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
         return 9;
      } else if (vehicle.isRemoved()) {
         return 8;
      } else {
         VehicleWorld manager = VehicleWorld.find(vehicle.level());
         if (manager != null && manager.contains(vehicle)) {
            if (manager.held(vehicle)) {
               return 6;
            } else if (reach(player, vehicle) > IvfServerConfig.get(IvfServerConfig.FLIP_START_REACH)) {
               return 2;
            } else {
               for (VehicleFlipJobs.Job other : JOBS.values()) {
                  if (other.vehicle == vehicle) {
                     return 10;
                  }
               }

               if (!vehicle.getPassengers().isEmpty()) {
                  return 3;
               } else {
                  VehicleRighting.Refusal refusal = vehicle.rig().righting().begin();
                  return refusal == null ? 0 : reason(refusal);
               }
            }
         } else {
            return 8;
         }
      }
   }

   private static int reason(VehicleRighting.Refusal refusal) {
      return switch (refusal) {
         case OCCUPIED -> 3;
         case UPRIGHT -> 4;
         case MOVING -> 5;
         case HELD -> 6;
         case GONE -> 8;
      };
   }

   public static double reach(ServerPlayer player, HumveeEntity vehicle) {
      Vec3 eye = player.getEyePosition();
      AABB box = vehicle.getBoundingBox();
      double dx = Math.max(Math.max(box.minX - eye.x, 0.0), eye.x - box.maxX);
      double dy = Math.max(Math.max(box.minY - eye.y, 0.0), eye.y - box.maxY);
      double dz = Math.max(Math.max(box.minZ - eye.z, 0.0), eye.z - box.maxZ);
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         tick(level, level.getGameTime());
      }
   }

   public static void tick(ServerLevel level, long now) {
      if (!JOBS.isEmpty()) {
         for (VehicleFlipJobs.Job job : List.copyOf(JOBS.values())) {
            if (job.vehicle.level() == level && JOBS.get(job.player.getUUID()) == job) {
               int reason = check(job, now);
               if (reason != 0) {
                  stop(job, 2, reason);
               } else {
                  VehicleRighting righting = job.vehicle.rig().righting();
                  if (!righting.active()) {
                     VehicleRighting.Outcome outcome = righting.takeOutcome();
                     LAST_END.put(job.player.getUUID(), "controller " + outcome + " after " + job.held + " ticks");
                     LOG.debug(
                        "flip job of {} on vehicle {}: the controller ended with {} after {} ticks",
                        new Object[]{job.player.getGameProfile().getName(), job.vehicle.getId(), outcome, job.held}
                     );
                     JOBS.remove(job.player.getUUID());
                     if (outcome == VehicleRighting.Outcome.DONE) {
                        send(job.player, job.vehicle.getId(), 1, 1000, 0);
                     } else {
                        send(job.player, job.vehicle.getId(), 2, progress(righting), outcome == VehicleRighting.Outcome.BLOCKED ? 7 : 1);
                     }
                  } else {
                     job.held = Math.min(job.ticks, job.held + 1);
                     righting.target((double)job.held / job.ticks);
                     int progress = progress(righting);
                     if (job.sent < 0 || now - job.sentAt >= 4L || progress - job.sent >= 20) {
                        job.sent = progress;
                        job.sentAt = now;
                        send(job.player, job.vehicle.getId(), 0, progress, 0);
                     }
                  }
               }
            }
         }
      }
   }

   private static int progress(VehicleRighting righting) {
      return Math.max(0, Math.min(1000, (int)Math.round(righting.progress() * 1000.0)));
   }

   private static int check(VehicleFlipJobs.Job job, long now) {
      ServerPlayer player = job.player;
      HumveeEntity vehicle = job.vehicle;
      if (vehicle.isRemoved()) {
         return 8;
      } else {
         VehicleWorld manager = VehicleWorld.find(vehicle.level());
         if (manager == null || !manager.contains(vehicle)) {
            return 8;
         } else if (manager.held(vehicle)) {
            return 6;
         } else if (!vehicle.getPassengers().isEmpty()) {
            return 3;
         } else if (vehicle.rig().righting().blocked()) {
            return 7;
         } else if (job.held >= job.ticks) {
            return 0;
         } else if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.level() != vehicle.level()) {
            return 9;
         } else if (now - job.lastBeat > 14L) {
            return 1;
         } else {
            return reach(player, vehicle) > IvfServerConfig.get(IvfServerConfig.FLIP_KEEP_REACH) ? 2 : 0;
         }
      }
   }

   public static String lastEnd(ServerPlayer player) {
      return LAST_END.getOrDefault(player.getUUID(), "none");
   }

   private static void stop(VehicleFlipJobs.Job job, int state, int reason) {
      LAST_END.put(job.player.getUUID(), "state " + state + " reason " + reason + " after " + job.held + " ticks");
      LOG.debug(
         "flip job of {} on vehicle {} ended: state {} reason {} after {} ticks",
         new Object[]{job.player.getGameProfile().getName(), job.vehicle.getId(), state, reason, job.held}
      );
      JOBS.remove(job.player.getUUID());
      int progress = 0;
      VehicleWorld manager = VehicleWorld.find(job.vehicle.level());
      if (!job.vehicle.isRemoved() && manager != null && manager.contains(job.vehicle)) {
         VehicleRighting righting = job.vehicle.rig().righting();
         progress = progress(righting);
         righting.cancel();
      }

      send(job.player, job.vehicle.getId(), state, progress, reason);
   }

   private static void send(ServerPlayer player, int entity, int state, int progress, int reason) {
      FlipBackNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FlipBackNetwork.State(entity, state, progress, reason));
   }

   @SubscribeEvent
   public static void loggedOut(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         VehicleFlipJobs.Job job = JOBS.remove(player.getUUID());
         if (job != null) {
            VehicleWorld manager = VehicleWorld.find(job.vehicle.level());
            if (!job.vehicle.isRemoved() && manager != null && manager.contains(job.vehicle)) {
               job.vehicle.rig().righting().cancel();
            }
         }
      }
   }

   @SubscribeEvent
   public static void unloaded(Unload event) {
      JOBS.values().removeIf(job -> job.vehicle.level() == event.getLevel());
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent event) {
      JOBS.clear();
   }

   private static final class Job {
      final ServerPlayer player;
      final HumveeEntity vehicle;
      final int ticks;
      long lastBeat;
      int held;
      int sent = -1;
      long sentAt = Long.MIN_VALUE;

      Job(ServerPlayer player, HumveeEntity vehicle, long now) {
         this.player = player;
         this.vehicle = vehicle;
         this.lastBeat = now;
         this.ticks = VehicleFlipJobs.ticks(vehicle.variant());
      }
   }
}
