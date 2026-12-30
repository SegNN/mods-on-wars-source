package ivf.forge.aircraft.frame;

import ivf.aircraft.Su25Airframe;
import ivf.aircraft.ah1z.Ah1zDrive;
import ivf.aircraft.crew.AircraftAlerts;
import ivf.aircraft.crew.MissileApproach;
import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.mi8.Mi8Drive;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AircraftWarnings {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf:aircraft_warnings"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<AircraftWarnings.State> receiver = s -> {};
   private static boolean registered;
   private final AircraftEntity entity;
   private int flags;
   private int sent = -1;
   private int ticks;
   private final boolean[] ran = new boolean[2];
   private Set<UUID> crew = Set.of();
   private final int[] radarUntil = new int[3];

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.messageBuilder(AircraftWarnings.State.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder((s, b) -> {
            b.writeVarInt(s.entity());
            b.writeVarInt(s.flags());
         }).decoder(b -> new AircraftWarnings.State(b.readVarInt(), b.readVarInt())).consumerMainThread((s, c) -> {
            receiver.accept(s);
            ((Context)c.get()).setPacketHandled(true);
         }).add();
      }
   }

   public AircraftWarnings(AircraftEntity entity) {
      this.entity = entity;
   }

   public int flags() {
      return this.flags;
   }

   public void radar(int mode) {
      if (mode >= 0 && mode <= 2) {
         this.radarUntil[mode] = this.ticks + 20;
      } else {
         throw new IllegalArgumentException("Radar mode");
      }
   }

   public void tick() {
      if (this.entity.level() instanceof ServerLevel level) {
         this.ticks++;
         PhysicsWorld world = VehicleWorld.get(level).physics();
         BodyState root = world.state(this.entity.assembly().binding().root());
         Vec3 v = root.linearVelocity();
         int x = (int)Math.floor(root.position().x());
         int z = (int)Math.floor(root.position().z());
         double height = Surface.chunk(level, x, z) != null ? root.position().y() - level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) : Double.NaN;
         boolean airborne = !this.entity.standsOnWheels();
         AircraftAlerts.Flight f;
         if (this.entity instanceof Su25Entity e) {
            Su25Airframe a = e.assembly().aircraft().airframe();

            for (int n = 0; n < 2; n++) {
               this.ran[n] = this.ran[n] | a.engine(n).spool() > 0.7;
            }

            f = new AircraftAlerts.Flight(
               false,
               airborne,
               a.indicatedAirspeed(),
               a.angleOfAttack(),
               a.loadFactor(),
               1.0,
               this.ran[0] && a.engine(0).destroyed(),
               this.ran[1] && a.engine(1).destroyed(),
               e.damage().fireTicks(0) > 0 && e.damage().fireTicks(0) < 1200,
               e.damage().fireTicks(1) > 0 && e.damage().fireTicks(1) < 1200,
               e.assembly().aircraft().fuel().total() / 3000.0,
               height,
               -v.y(),
               e.controls().gearDown(),
               this.entity.crashProtectionLost()
            );
         } else if (this.entity instanceof Ah1zEntity e) {
            Ah1zDrive d = e.drive();

            for (int n = 0; n < 2; n++) {
               this.ran[n] = this.ran[n] | d.phase(n) == Ah1zDrive.Phase.RUNNING;
            }

            f = new AircraftAlerts.Flight(
               true,
               airborne,
               v.length(),
               0.0,
               1.0,
               d.rotor(),
               this.ran[0] && !d.running(0),
               this.ran[1] && !d.running(1),
               e.damage().burning(0),
               e.damage().burning(1),
               e.assembly().airframe().fuel() / 1250.0,
               height,
               -v.y(),
               true,
               this.entity.crashProtectionLost()
            );
         } else if (this.entity instanceof Mi8Entity e) {
            Mi8Drive d = e.drive();

            for (int n = 0; n < 2; n++) {
               this.ran[n] = this.ran[n] | d.phase(n) == Mi8Drive.Phase.RUNNING;
            }

            f = new AircraftAlerts.Flight(
               true,
               airborne,
               v.length(),
               0.0,
               1.0,
               d.rotor(),
               this.ran[0] && !d.running(0),
               this.ran[1] && !d.running(1),
               e.damage().burning(0),
               e.damage().burning(1),
               e.assembly().airframe().fuel() / 2025.0,
               height,
               -v.y(),
               true,
               this.entity.crashProtectionLost()
            );
         } else {
            if (!(this.entity instanceof F16Entity e)) {
               return;
            }

            F16Airframe a = e.assembly().aircraft().airframe();
            this.ran[0] = this.ran[0] | a.engine().spool() > 0.9;
            Su25Wreck.Stage stage = e.wreckStage();
            f = new AircraftAlerts.Flight(
               false,
               airborne,
               a.indicatedAirspeed(),
               a.angleOfAttack(),
               a.loadFactor(),
               1.0,
               this.ran[0] && !a.engine().running() && airborne,
               false,
               stage.fire(),
               false,
               e.fuel() / 3175.0,
               height,
               -v.y(),
               e.controls().gearDown(),
               this.entity.crashProtectionLost()
            );
         }

         this.flags = AircraftAlerts.flight(f, this.flags);
         if (!world.frozen(this.entity.assembly().binding().root())) {
            for (LaunchedWeapons.Threat threat : LaunchedWeapons.threats(level)) {
               boolean targeted = this.entity.getUUID().equals(threat.target());
               if (threat.radar()
                  && targeted
                  && threat.position().subtract(this.entity.trackPoint()).lengthSquared() < 9000000.0
                  && visible(this.entity, threat.position())) {
                  this.flags = this.flags | AircraftAlerts.Alert.RADAR_LAUNCH.bit();
               }

               if (MissileApproach.threatening(this.entity.trackPoint(), this.entity.trackVelocity(), threat.position(), threat.velocity(), targeted)
                  && visible(this.entity, threat.position())) {
                  this.flags = this.flags | AircraftAlerts.Alert.MISSILE.bit();
               }
            }
         }

         for (int n = 0; n < 3; n++) {
            if (this.radarUntil[n] > this.ticks) {
               this.flags = this.flags | switch (n) {
                  case 0 -> AircraftAlerts.Alert.RADAR_SEARCH.bit();
                  case 1 -> AircraftAlerts.Alert.RADAR_LOCK.bit();
                  default -> AircraftAlerts.Alert.RADAR_LAUNCH.bit();
               };
            }
         }

         HashSet<UUID> riders = new HashSet<>();

         for (Entity man : this.entity.getPassengers()) {
            if (man instanceof ServerPlayer p && this.entity.crewStation(p) >= 0) {
               riders.add(p.getUUID());
            }
         }

         if (this.flags != this.sent || !riders.equals(this.crew) || this.ticks % 10 == 0) {
            AircraftWarnings.State state = new AircraftWarnings.State(this.entity.getId(), this.flags);

            for (Entity manx : this.entity.getPassengers()) {
               if (manx instanceof ServerPlayer p && riders.contains(p.getUUID())) {
                  CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), state);
               }
            }

            this.sent = this.flags;
            this.crew = Set.copyOf(riders);
         }
      }
   }

   public static boolean visible(AircraftEntity entity, Vec3 point) {
      Vec3 p = entity.trackPoint();
      int steps = (int)Math.ceil(point.subtract(p).length() / 8.0);

      for (int n = 0; n <= steps; n++) {
         Vec3 at = p.lerp(point, (double)n / Math.max(1, steps));
         if (Surface.chunk(entity.level(), (int)Math.floor(at.x()), (int)Math.floor(at.z())) == null) {
            return false;
         }
      }

      return entity.level()
            .clip(
               new ClipContext(
                  new net.minecraft.world.phys.Vec3(p.x(), p.y() + 1.0, p.z()),
                  new net.minecraft.world.phys.Vec3(point.x(), point.y(), point.z()),
                  Block.COLLIDER,
                  Fluid.NONE,
                  entity
               )
            )
            .getType()
         == Type.MISS;
   }

   public record State(int entity, int flags) {
      public State(int entity, int flags) {
         if ((flags & ~AircraftAlerts.ALL) != 0) {
            throw new IllegalArgumentException("Aircraft warning flags");
         } else {
            this.entity = entity;
            this.flags = flags;
         }
      }
   }
}
