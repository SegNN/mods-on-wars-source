package ivf.forge.aircraft.ah1z;

import ivf.aircraft.ah1z.Ah1zArmament;
import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.ah1z.Ah1zLoadout;
import ivf.aircraft.ah1z.Ah1zPart;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zTss;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;

public final class Ah1zWeapons {
   public static final int READY = 0;
   public static final int SAFE = 1;
   public static final int NO_LASER = 2;
   public static final int NO_TARGET = 3;
   public static final int RANGE = 4;
   public static final int INHIBIT = 5;
   public static final int EMPTY = 6;
   public static final int GIMBAL = 7;
   public static final int NO_CREW = 8;
   public static final int SYSTEM_FAILED = 9;
   public static final int FLARES = 64;
   private static final int PRESS_TICKS = 4;
   private static final Vec3 FLARE_LEFT = new Vec3(0.75, 1.9, -4.6);
   private static final Vec3 FLARE_RIGHT = new Vec3(-0.75, 1.9, -4.6);
   private int flares = 64;
   private long flaresAt = -4611686018427387904L;
   private boolean flaresNext;
   private final Ah1zEntity entity;
   private UUID owner;
   private long sequence = -1L;
   private long lastInput = -100L;
   private int gun = 750;
   private int gunFired;
   private int cooldown;
   private long lastLaunch = -1L;
   private Ah1zTss.Weapon weapon = Ah1zTss.Weapon.HELLFIRE;
   private boolean sensor;
   private boolean fire;
   private boolean fireWas;
   private boolean laser;
   private boolean armed;
   private boolean visible;
   private boolean limited;
   private boolean trackPress;
   private float yaw;
   private float pitch;
   private double spool;
   private double carry;
   private double azimuth;
   private double elevation;
   private double gunAzimuth;
   private double gunElevation;
   private AircraftLock.Lock track;
   private Vec3 point;
   private Vec3 lastSeen;
   private Vec3 lastVelocity = Vec3.ZERO;
   private int obscured;

   public Ah1zWeapons(Ah1zEntity entity) {
      this.entity = entity;
   }

   public LivingEntity operator() {
      LivingEntity gunner = this.entity.crewMember(1);
      return gunner != null && gunner.isAlive() && !this.entity.crewUnconscious(gunner) ? gunner : this.entity.crewMember(0);
   }

   public boolean owns(Player p) {
      return p != null && p.isAlive() && p.getVehicle() == this.entity && this.operator() == p && this.entity.canActFromSeat(p) && !this.entity.wrecked();
   }

   public void input(ServerPlayer p, Ah1zWeaponNetwork.Input in) {
      if (in.flares() && in.entity() == this.entity.getId() && p.isAlive() && p.getVehicle() == this.entity && this.entity.canActFromSeat(p)) {
         this.flaresNext = true;
      }

      if (this.owns(p) && in.entity() == this.entity.getId()) {
         if (!p.getUUID().equals(this.owner)) {
            this.stop();
            this.owner = p.getUUID();
            this.sequence = -1L;
         }

         if (in.sequence() > this.sequence) {
            this.sequence = in.sequence();
            this.lastInput = this.entity.level().getGameTime();
            if (this.weapon != Ah1zTss.Weapon.values()[in.weapon()]) {
               Ah1zTss.Weapon next = Ah1zTss.Weapon.values()[in.weapon()];
               if (this.weapon == Ah1zTss.Weapon.SIDEWINDER || next == Ah1zTss.Weapon.SIDEWINDER) {
                  this.track = null;
               }

               this.weapon = next;
               this.carry = 0.0;
            }

            if (in.cage()) {
               this.track = null;
               this.lastSeen = null;
               this.obscured = 0;
               this.laser = false;
            }

            this.yaw = in.yaw();
            this.pitch = in.pitch();
            this.sensor = in.sensor();
            this.fire = in.fire();
            this.trackPress = in.cage() ? false : this.trackPress || in.track();
            this.laser = in.laser() && this.sensor && !in.cage();
            this.armed = in.armed();
         }
      }
   }

   private BodyState root() {
      Ah1zAssembly a = this.entity.assembly();
      return a.owner().physics().state(a.fuselage());
   }

   public Vec3 sightDirection() {
      return this.root().rotation().rotate(Ah1zTss.axis(this.azimuth, this.elevation));
   }

   public boolean sensorActive() {
      return this.sensor && this.owner != null;
   }

   public double[] turretLook() {
      return new double[]{this.gunAzimuth, this.gunElevation};
   }

   public int gunRounds() {
      return this.gun;
   }

   public int gunFired() {
      return this.gunFired;
   }

   public long lastLaunch() {
      return this.lastLaunch;
   }

   public Vec3 designation() {
      return this.laser && this.visible ? this.point : null;
   }

   public int flares() {
      return this.flares;
   }

   public int dropFlares(int requested) {
      if (this.flares > 0 && this.entity.level() instanceof ServerLevel level && !this.entity.wrecked()) {
         int n = Math.min(this.flares, Math.max(1, Math.min(16, requested)));
         this.flares -= n;
         BodyState root = this.root();
         ArrayList<Vec3> points = new ArrayList<>();

         for (int i = 0; i < n; i++) {
            points.add(root.worldPoint(i % 2 == 0 ? FLARE_LEFT : FLARE_RIGHT));
         }

         return LaunchedWeapons.flares(level, this.entity, points, root.linearVelocity().multiply(0.85).add(root.rotation().rotate(new Vec3(0.0, -4.0, 0.0))));
      } else {
         return 0;
      }
   }

   public void rearmGun() {
      this.gun = 750;
      this.carry = 0.0;
      this.rounds();
   }

   public void shownRounds(int count) {
      if (this.gun != count) {
         this.gun = Math.max(0, Math.min(750, count));
         this.rounds();
      }
   }

   private void rounds() {
      Ah1zAssembly a = this.entity.loadedAssembly();
      if (a != null) {
         a.airframe().ammunition(this.gun);
      }
   }

   public double spool() {
      return this.spool;
   }

   public void stop() {
      this.spool = 0.0;
      this.fire = this.fireWas = this.laser = this.armed = this.sensor = this.trackPress = false;
      this.track = null;
      this.point = null;
      this.lastSeen = null;
      this.obscured = 0;
      this.visible = false;
      this.carry = 0.0;
      this.owner = null;
   }

   public void tick() {
      if (this.entity.level() instanceof ServerLevel level) {
         this.flares = this.entity.flaresRefilled(this.flares, 64);
         if (this.flaresNext && level.getGameTime() - this.flaresAt >= 4L) {
            this.flaresNext = false;
            this.flaresAt = level.getGameTime();
            this.dropFlares(2);
         }

         LivingEntity operator = this.operator();
         if (operator != null
            && operator.isAlive()
            && !this.entity.crewUnconscious(operator)
            && !this.entity.wrecked()
            && this.owner != null
            && operator.getUUID().equals(this.owner)
            && level.getGameTime() - this.lastInput <= 5L) {
            BodyState root = this.root();
            Vec3 eye = root.worldPoint(Ah1zTss.SENSOR);
            Ah1zTss.Aim aim = Ah1zTss.aim(root.rotation(), Ah1zTss.worldLook(this.yaw, this.pitch));
            this.azimuth = aim.azimuth();
            this.elevation = aim.elevation();
            this.limited = aim.limited();
            if (this.entity.damage().failed(Ah1zDamageModel.System.SENSOR)) {
               this.laser = false;
               this.track = null;
               this.point = null;
               this.visible = false;
               this.fireWas = this.fire;
               this.publish();
            } else {
               if (this.trackPress) {
                  this.trackPress = false;
                  this.track = this.track == null ? this.acquire(level, eye, this.sightDirection()) : null;
                  this.obscured = 0;
                  this.lastSeen = null;
               }

               Vec3 held = this.track == null ? null : AircraftLock.position(level, this.track);
               if (this.track != null && held == null) {
                  this.track = null;
               }

               boolean coast = false;
               if (held != null) {
                  Vec3 direction = held.subtract(eye);
                  Ah1zTss.Aim t = Ah1zTss.aim(root.rotation(), direction);
                  boolean inGate = this.lastSeen == null
                     || this.obscured == 0
                     || direction.normalized().dot(this.sightDirection()) > Math.cos(Math.toRadians(6.0));
                  if (!t.limited() && inGate && this.clear(level, eye, held)) {
                     this.lastSeen = held;
                     this.lastVelocity = AircraftLock.velocity(level, this.track);
                     this.obscured = 0;
                  } else {
                     coast = true;
                     this.obscured++;
                     held = this.lastSeen == null ? null : this.lastSeen.add(this.lastVelocity.multiply(Math.min(10, this.obscured) * 0.05));
                     if (this.obscured > 10) {
                        this.track = null;
                        held = null;
                     }
                  }

                  if (held != null) {
                     t = Ah1zTss.aim(root.rotation(), held.subtract(eye));
                     this.azimuth = t.azimuth();
                     this.elevation = t.elevation();
                     this.limited = t.limited();
                  }
               }

               AircraftLock.Lock looked = held == null ? this.acquire(level, eye, this.sightDirection()) : this.track;
               this.point = AircraftLock.position(level, looked);
               this.visible = this.point != null && !this.limited && this.point.subtract(eye).length() <= 8000.0 && this.clear(level, eye, this.point);
               if (coast) {
                  this.point = held;
                  this.visible = false;
               }

               this.gunAzimuth = this.azimuth;
               this.gunElevation = this.elevation;
               if (this.weapon == Ah1zTss.Weapon.M197 && this.visible) {
                  Vec3 muzzle = root.worldPoint(Ah1zPoints.TURRET_MUZZLE);
                  double time = this.point.subtract(muzzle).length() / 1030.0;
                  if (time <= 2.0) {
                     Vec3 velocity = AircraftLock.velocity(level, looked).subtract(root.pointVelocity(muzzle));
                     Vec3 corrected = this.point.add(velocity.multiply(time)).add(new Vec3(0.0, 4.903325 * time * time, 0.0)).subtract(muzzle);
                     Ah1zTss.Aim gunAim = Ah1zTss.aim(root.rotation(), corrected);
                     this.gunAzimuth = gunAim.azimuth();
                     this.gunElevation = gunAim.elevation();
                  }
               }

               if (this.cooldown > 0) {
                  this.cooldown--;
               }

               int refusal = this.refusal();
               boolean shooting = this.fire && refusal == 0 && this.weapon == Ah1zTss.Weapon.M197;
               this.spool = shooting ? Math.min(1.0, this.spool + 0.16666666666666666) : Math.max(0.0, this.spool - 0.16666666666666666);
               if (!this.fire || refusal != 0) {
                  this.carry = 0.0;
               } else if (this.weapon == Ah1zTss.Weapon.M197) {
                  this.fireGun(operator);
               } else if (!this.fireWas && this.cooldown == 0) {
                  this.launch(operator);
               }

               this.fireWas = this.fire;
               this.publish();
            }
         } else {
            this.stop();
            this.publish();
         }
      }
   }

   private AircraftLock.Lock acquire(ServerLevel level, Vec3 eye, Vec3 axis) {
      if (this.weapon == Ah1zTss.Weapon.SIDEWINDER) {
         return AircraftLock.air(level, this.entity, eye, axis, Math.toRadians(8.0), 3500.0, Ah1zArmament.AIM9_SEEKER);
      } else {
         double range = 8000.0;

         for (double distance = 8.0; distance < range; distance += 8.0) {
            Vec3 p = eye.add(axis.multiply(distance));
            if (!loaded(level, p)) {
               range = Math.max(0.0, distance - 8.0);
               break;
            }
         }

         return range > 0.0 ? AircraftLock.ground(level, this.entity, eye, axis, range) : null;
      }
   }

   public boolean clear(ServerLevel level, Vec3 from, Vec3 to) {
      Vec3 d = to.subtract(from);
      int steps = Math.max(1, (int)Math.ceil(Math.max(Math.abs(d.x()), Math.abs(d.z())) / 8.0));
      if (steps > 1100) {
         return false;
      } else {
         for (int n = 0; n <= steps; n++) {
            Vec3 p = from.lerp(to, (double)n / steps);
            if (!loaded(level, p)) {
               return false;
            }
         }

         net.minecraft.world.phys.Vec3 a = new net.minecraft.world.phys.Vec3(from.x(), from.y(), from.z());
         net.minecraft.world.phys.Vec3 b = new net.minecraft.world.phys.Vec3(to.x(), to.y(), to.z());
         BlockHitResult hit = level.clip(new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, this.entity));
         return hit.getType() == Type.MISS || hit.getLocation().distanceTo(b) < 0.35;
      }
   }

   private static boolean loaded(ServerLevel level, Vec3 p) {
      return Surface.chunk(level, (int)Math.floor(p.x()), (int)Math.floor(p.z())) != null;
   }

   public int refusal() {
      if (this.owner == null) {
         return 8;
      } else if (!this.entity.damage().failed(Ah1zDamageModel.System.SENSOR)
         && (this.weapon != Ah1zTss.Weapon.M197 || !this.entity.damage().failed(Ah1zDamageModel.System.GUN))) {
         if (!this.armed) {
            return 1;
         } else {
            int count = this.weapon == Ah1zTss.Weapon.M197 ? this.gun : this.usableMissiles();
            if (count <= 0) {
               return 6;
            } else if (this.limited) {
               return 7;
            } else if (this.weapon != Ah1zTss.Weapon.M197) {
               if (this.visible && this.point != null) {
                  double range = this.point.subtract(this.root().worldPoint(Ah1zTss.SENSOR)).length();
                  if (range < 50.0 || range > 8000.0) {
                     return 4;
                  } else {
                     return this.weapon == Ah1zTss.Weapon.HELLFIRE && !this.laser ? 2 : 0;
                  }
               } else {
                  return 3;
               }
            } else if (!(Math.abs(this.gunAzimuth) > 110.0) && !(this.gunElevation < -50.0) && !(this.gunElevation > Math.min(14.6, 20.9))) {
               Ah1zAssembly a = this.entity.assembly();
               return !(Math.abs(a.turretAzimuth() - this.gunAzimuth) > 3.0) && !(Math.abs(a.turretElevation() - this.gunElevation) > 3.0) ? 0 : 5;
            } else {
               return 5;
            }
         }
      } else {
         return 9;
      }
   }

   private void fireGun(LivingEntity shooter) {
      Ah1zAssembly a = this.entity.assembly();
      BodyState root = this.root();
      Quat turn = Ah1zTss.rotation(a.turretAzimuth(), a.turretElevation());
      Vec3 muzzle = root.worldPoint(Ah1zArmament.gunMuzzle(a.turretAzimuth(), a.turretElevation()));
      Vec3 axis = root.rotation().multiply(turn).rotate(Vec3.Z);
      this.carry = this.carry + Ah1zArmament.gunRate(this.spool);
      int before = this.gun;

      while (this.carry >= 1.0 && this.gun > 0) {
         this.carry--;
         if (MountedWeapons.fireAircraft(
               this.entity, shooter, MountedWeapons.M197_HE, muzzle, axis, root.pointVelocity(muzzle), 0.0025, VehicleAcoustics.Kind.M197, 1.0F
            )
            < 0L) {
            break;
         }

         this.gun--;
         this.gunFired++;
         a.owner().physics().addImpulse(a.fuselage(), axis.multiply(-150.0), muzzle);
      }

      if (this.gun != before) {
         this.rounds();
      }
   }

   private void launch(LivingEntity shooter) {
      Ah1zAssembly a = this.entity.assembly();
      BodyState root = this.root();

      for (int station : new int[]{1, 4, 2, 3, 0, 5}) {
         Loadout.Slot slot = this.entity.loadout().slot(station);
         if (Ah1zArmament.matches(slot, this.weapon) && slot.rounds() != 0) {
            Ah1zPart part = station < 3 ? Ah1zPart.WING_LEFT : Ah1zPart.WING_RIGHT;
            if (!a.airframe().broken(part)) {
               Vec3 pylon = Ah1zPoints.PYLONS.get(station);
               BodyState carrier = a.owner().physics().state(a.airframe().carrier(pylon));
               Quat rotation = Ah1zLoadout.rotation(station);
               Vec3 from = carrier.worldPoint(pylon.add(rotation.rotate(Ah1zArmament.rail(slot))));
               Vec3 axis = carrier.rotation().multiply(rotation).rotate(Vec3.Z);
               ServerLevel level = (ServerLevel)this.entity.level();
               AircraftLock.Lock lock = this.weapon == Ah1zTss.Weapon.SIDEWINDER
                  ? this.acquire(level, root.worldPoint(Ah1zTss.SENSOR), this.sightDirection())
                  : null;
               boolean hellfire = this.weapon == Ah1zTss.Weapon.HELLFIRE;
               this.lastLaunch = LaunchedWeapons.launch(
                  level,
                  new LaunchedWeapons.Launch(
                     this.entity,
                     shooter,
                     hellfire ? Ah1zArmament.HELLFIRE : Ah1zArmament.SIDEWINDER,
                     hellfire ? Ah1zArmament.HELLFIRE_BLAST : Ah1zArmament.AIM9_BLAST,
                     from,
                     axis,
                     carrier.pointVelocity(from),
                     lock,
                     hellfire ? null : Ah1zArmament.AIM9_SEEKER
                  ),
                  hellfire ? this::laserAim : null,
                  hellfire ? 1 : 2
               );
               this.entity.hang(station, new Loadout.Slot(slot.type(), slot.rounds() - 1, 0.0));
               this.cooldown = 12;
               return;
            }
         }
      }
   }

   private LaunchedWeapons.Aim laserAim(ServerLevel level, Vec3 missile) {
      Vec3 spot = this.designation();
      return spot != null && !this.entity.isRemoved() && !this.entity.wrecked() && this.clear(level, missile, spot)
         ? new LaunchedWeapons.Aim(spot, this.track == null ? Vec3.ZERO : AircraftLock.velocity(level, this.track))
         : null;
   }

   private int usableMissiles() {
      int n = 0;

      for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
         if (!this.entity.assembly().airframe().broken(i < 3 ? Ah1zPart.WING_LEFT : Ah1zPart.WING_RIGHT)) {
            Loadout.Slot slot = this.entity.loadout().slot(i);
            if (Ah1zArmament.matches(slot, this.weapon)) {
               n += slot.rounds();
            }
         }
      }

      return n;
   }

   public Ah1zWeaponNetwork.State state() {
      return new Ah1zWeaponNetwork.State(
         this.entity.getId(),
         this.owner,
         this.weapon.ordinal(),
         this.gun,
         this.usableMissiles(),
         this.laser,
         this.armed,
         this.track != null,
         this.visible,
         this.limited,
         this.point,
         (float)this.azimuth,
         (float)this.elevation,
         this.refusal(),
         this.flares
      );
   }

   private void publish() {
      if (this.entity.level().getGameTime() % 4L == 0L) {
         Ah1zWeaponNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this.entity), this.state());
      } else {
         for (int i = 0; i < 2; i++) {
            if (this.entity.crewMember(i) instanceof ServerPlayer p) {
               Ah1zWeaponNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), this.state());
            }
         }
      }
   }

   public CompoundTag save() {
      CompoundTag t = new CompoundTag();
      t.putInt("Gun", this.gun);
      t.putInt("Weapon", this.weapon.ordinal());
      t.putInt("Flares", this.flares);
      return t;
   }

   public void load(CompoundTag t) {
      if (t.contains("Gun")) {
         this.gun = Math.max(0, Math.min(750, t.getInt("Gun")));
      }

      this.rounds();
      if (t.contains("Flares")) {
         this.flares = Math.max(0, Math.min(64, t.getInt("Flares")));
      }

      int w = t.getInt("Weapon");
      this.weapon = w >= 0 && w < Ah1zTss.Weapon.values().length ? Ah1zTss.Weapon.values()[w] : Ah1zTss.Weapon.HELLFIRE;
      this.stop();
   }
}
