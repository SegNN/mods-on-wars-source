package ivf.forge.aircraft.f16;

import ivf.aircraft.f16.F16Aircraft;
import ivf.aircraft.f16.F16Armament;
import ivf.aircraft.f16.F16Definition;
import ivf.aircraft.f16.F16Heat;
import ivf.aircraft.f16.F16Loadout;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.Homing;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class F16Weapons {
   private static final int INPUT_TIMEOUT = 10;
   public static final int PRESS_TICKS = 4;
   private static final int RELEASE = 0;
   private static final int FLARES = 1;
   private static final int LOCK = 2;
   private final F16Entity entity;
   private StoreType selected;
   private ReleaseMode mode = ReleaseMode.SINGLE;
   private int flares = 60;
   private AircraftLock.Lock lock;
   private boolean gun;
   private boolean store;
   private boolean held;
   private long sequence = -1L;
   private long lastInput;
   private float lookYaw;
   private float lookPitch;
   private double gunCarry;
   private double gunHeat;
   private int gunFired;
   private int radarSweep;
   private long lastLaunch = -1L;
   private final long[] pressedAt = new long[]{-4611686018427387904L, -4611686018427387904L, -4611686018427387904L};
   private final boolean[] queued = new boolean[3];
   private AircraftWeaponNetwork.Status sent;
   private int sinceSent;
   private boolean gunVoice;
   private boolean irLock;

   F16Weapons(F16Entity entity) {
      this.entity = entity;
   }

   public StoreType selected() {
      return this.selected;
   }

   public ReleaseMode mode() {
      return this.mode;
   }

   public int flares() {
      return this.flares;
   }

   public AircraftLock.Lock lock() {
      return this.lock;
   }

   public int gunFired() {
      return this.gunFired;
   }

   public long lastLaunch() {
      return this.lastLaunch;
   }

   public double gunHeat() {
      return this.gunHeat;
   }

   private F16Loadout loadout() {
      return this.entity.loadout();
   }

   public void input(ServerPlayer player, AircraftWeaponNetwork.Input in) {
      if (player.getVehicle() == this.entity && player.getUUID().equals(this.entity.pilotId()) && in.sequence() > this.sequence) {
         this.sequence = in.sequence();
         this.lastInput = this.entity.level().getGameTime();
         this.held = false;
         this.lookYaw = in.lookYaw();
         this.lookPitch = in.lookPitch();
         if (!this.entity.canActFromSeat(player)) {
            this.gun = this.store = false;
         } else {
            this.gun = in.gun();
            boolean was = this.store;
            this.store = in.store();

            for (int i = 0; i < in.select(); i++) {
               this.cycle();
            }

            for (int i = 0; i < in.mode(); i++) {
               this.mode = this.mode.next();
            }

            if (in.lock()) {
               this.press(2);
            }

            if (in.flares()) {
               this.press(1);
            }

            if (this.store && !was) {
               this.press(0);
            }
         }
      }
   }

   private void press(int kind) {
      long now = this.entity.level().getGameTime();
      if (now - this.pressedAt[kind] >= 4L) {
         this.pressedAt[kind] = now;
         this.queued[kind] = false;
         this.run(kind);
      } else {
         this.queued[kind] = true;
      }
   }

   private void run(int kind) {
      switch (kind) {
         case 0:
            this.release();
            break;
         case 1:
            this.dropFlares(2);
            break;
         default:
            this.toggleLock();
      }
   }

   public void cycle() {
      List<StoreType> kinds = this.loadout().selectable();
      int i = this.selected == null ? -1 : kinds.indexOf(this.selected);
      this.select(i + 1 < kinds.size() ? kinds.get(i + 1) : null);
   }

   public void select(StoreType type) {
      boolean air = type == null || F16Armament.airToAir(type);
      this.selected = type;
      if (this.lock != null && this.lock.air() != air) {
         this.lock = null;
      }

      if (this.lock != null && type != F16Stores.AIM9M && this.lock.air() && this.irLock) {
         this.lock = null;
      }
   }

   public void mode(ReleaseMode mode) {
      this.mode = mode;
   }

   public void hold(boolean gun, boolean store) {
      boolean was = this.store;
      this.gun = gun;
      this.store = store;
      this.held = gun || store;
      if (store && !was) {
         this.release();
      }
   }

   public void lock(AircraftLock.Lock lock) {
      this.lock = lock;
      this.irLock = false;
   }

   public boolean toggleLock() {
      if (this.lock != null) {
         this.lock = null;
         return false;
      } else if (this.entity.level() instanceof ServerLevel level) {
         BodyState root = this.fuselage();
         Vec3 eye = root.worldPoint(F16Definition.EYE);
         Vec3 nose = root.rotation().rotate(Vec3.Z);
         this.irLock = this.selected == F16Stores.AIM9M;
         if (this.irLock) {
            this.lock = AircraftLock.air(level, this.entity, eye, nose, F16Armament.IR_CONE, 3500.0, F16Armament.AIM9_SEEKER);
         } else if (this.selected != null && !F16Armament.airToAir(this.selected)) {
            Quat look = Quat.axisAngle(Vec3.Y, -Math.toRadians(this.lookYaw)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(this.lookPitch)));
            this.lock = AircraftLock.ground(level, this.entity, eye, root.rotation().multiply(look).rotate(Vec3.Z), 5000.0);
         } else {
            this.lock = this.radarLock(level, eye, nose);
         }

         if (this.lock != null) {
            F16Assembly.LOG
               .info(
                  "F16 {} locked {} at ({}, {}, {})",
                  new Object[]{
                     this.entity.physicsId(),
                     this.lock.air()
                        ? (this.irLock ? "an aircraft by its heat" : "a target by radar")
                        : (this.lock.entity() != null ? "a ground target" : "a point"),
                     Math.round(this.lock.point().x()),
                     Math.round(this.lock.point().y()),
                     Math.round(this.lock.point().z())
                  }
               );
         }

         return this.lock != null;
      } else {
         return false;
      }
   }

   private AircraftLock.Lock radarLock(ServerLevel level, Vec3 eye, Vec3 nose) {
      AircraftLock.Lock air = AircraftLock.air(level, this.entity, eye, nose, F16Armament.RADAR_CONE, 8000.0);
      if (air != null) {
         return air;
      } else {
         double range = 8000.0;
         AABB box = new AABB(eye.x() - range, eye.y() - range, eye.z() - range, eye.x() + range, eye.y() + range, eye.z() + range);
         LivingEntity best = null;
         double bestAngle = Double.MAX_VALUE;

         for (LivingEntity e : level.getEntitiesOfClass(
            LivingEntity.class, box, ex -> ex.isAlive() && ex.getRootVehicle() != this.entity && !ex.onGround() && !(ex instanceof Player px && px.isSpectator())
         )) {
            Vec3 p = AircraftLock.centre((Entity)(e.getRootVehicle() == e ? e : e.getRootVehicle()));
            if (Homing.inCone(eye, nose, p, F16Armament.RADAR_CONE, range)) {
               double angle = Homing.offAngle(nose, p.subtract(eye));
               if (angle < bestAngle) {
                  bestAngle = angle;
                  best = e;
               }
            }
         }

         return best == null ? null : AircraftLock.Lock.of((Entity)(best.getRootVehicle() instanceof AircraftEntity a ? a : best), true);
      }
   }

   public int dropFlares(int requested) {
      if (this.flares > 0 && this.entity.level() instanceof ServerLevel level && !this.entity.wreckStage().destroyed()) {
         int n = Math.min(this.flares, Math.max(1, Math.min(16, requested)));
         this.flares -= n;
         BodyState root = this.fuselage();
         ArrayList<Vec3> points = new ArrayList<>();

         for (int i = 0; i < n; i++) {
            points.add(root.worldPoint(i % 2 == 0 ? F16Armament.FLARE_LEFT : F16Armament.FLARE_RIGHT));
         }

         Vec3 v = root.linearVelocity().multiply(0.85).add(root.rotation().rotate(new Vec3(0.0, -6.0, 0.0)));
         return LaunchedWeapons.flares(level, this.entity, points, v);
      } else {
         return 0;
      }
   }

   void tick() {
      if (this.entity.level() instanceof ServerLevel level) {
         this.flares = this.entity.flaresRefilled(this.flares, 60);
         LivingEntity pilot = this.entity.getControllingPassenger();
         boolean able = pilot != null
            && !this.entity.wreckStage().destroyed()
            && this.entity.ejection() < 2
            && !(pilot instanceof Player p && !this.entity.canActFromSeat(p));
         if (!this.held && level.getGameTime() - this.lastInput > 10L) {
            this.gun = false;
            this.store = false;
         }

         if (!able) {
            this.gun = false;
            this.store = false;
            Arrays.fill(this.queued, false);
         }

         for (int k = 0; k < this.queued.length; k++) {
            if (this.queued[k] && level.getGameTime() - this.pressedAt[k] >= 4L) {
               this.pressedAt[k] = level.getGameTime();
               this.queued[k] = false;
               this.run(k);
            }
         }

         if (this.selected != null && this.loadout().count(this.selected) == 0) {
            this.select(null);
         }

         if (this.lock != null) {
            BodyState root = this.fuselage();
            Vec3 eye = root.worldPoint(F16Definition.EYE);
            Vec3 nose = root.rotation().rotate(Vec3.Z);
            double range = (this.irLock ? 3500.0 : (this.lock.air() ? 8000.0 : 5000.0)) * 1.3;
            if (!AircraftLock.holds(level, this.lock, eye, nose, F16Armament.TRACK_CONE, range)
               || this.irLock && !AircraftLock.seen(level, this.lock, eye, F16Armament.AIM9_SEEKER)) {
               this.lock = null;
            }
         }

         if (able && !this.irLock && (this.selected == null || this.selected == F16Stores.AIM120C)) {
            if (this.lock != null && this.lock.air() && AircraftLock.entity(level, this.lock) instanceof AircraftEntity target) {
               target.warnings().radar(1);
            } else if (this.selected == F16Stores.AIM120C && ++this.radarSweep % 10 == 0) {
               BodyState root = this.fuselage();
               AircraftLock.Lock seen = AircraftLock.air(
                  level, this.entity, root.worldPoint(F16Definition.EYE), root.rotation().rotate(Vec3.Z), F16Armament.RADAR_CONE, 8000.0
               );
               if (seen != null && AircraftLock.entity(level, seen) instanceof AircraftEntity target) {
                  target.warnings().radar(0);
               }
            }
         }

         if (this.gun && !Preflight.fireAllowed(this.entity)) {
            this.gun = false;
         }

         int fired = this.gun ? this.fireGun(level) : 0;
         if (!this.gun) {
            this.gunCarry = 0.0;
         }

         this.gunHeat = F16Heat.gunHeat(this.gunHeat, fired, 0.05);
         BodyState root = this.fuselage();
         this.gunVoice = this.voice(level, fired > 0, this.gunVoice, root.worldPoint(F16Points.GUN_MUZZLE));
         this.sync();
      }
   }

   private int fireGun(ServerLevel level) {
      F16Aircraft aircraft = this.entity.assembly().aircraft();
      PhysicsWorld world = this.entity.assembly().owner().physics();
      BodyState root = this.fuselage();
      BodyState shot = this.aim();
      this.gunCarry += 2.5;
      int n = 0;

      while (this.gunCarry >= 1.0 && aircraft.gunRounds() > 0) {
         this.gunCarry--;
         Vec3 muzzle = root.worldPoint(F16Points.GUN_MUZZLE);
         Vec3 axis = root.rotation().rotate(F16Armament.GUN_AXIS);
         Vec3 from = shot.worldPoint(F16Points.GUN_MUZZLE);
         if (MountedWeapons.fireAircraft(
               this.entity,
               this.entity.getControllingPassenger(),
               MountedWeapons.M197_HE,
               from,
               shot.rotation().rotate(F16Armament.GUN_AXIS),
               shot.pointVelocity(from),
               0.0028,
               null,
               1.0F
            )
            < 0L) {
            break;
         }

         aircraft.fireGun(1);
         this.gunFired++;
         n++;
         world.addImpulse(this.entity.assembly().fuselage(), axis.multiply(-120.0), muzzle);
      }

      if (aircraft.gunRounds() == 0) {
         this.gunCarry = 0.0;
      }

      return n;
   }

   private boolean voice(ServerLevel level, boolean firing, boolean was, Vec3 at) {
      if (!firing && !was) {
         return false;
      } else {
         UUID id = this.entity.getUUID();
         VehicleWorld world = VehicleWorld.find(level);
         long step = world == null ? -1L : world.physics().stepIndex();
         VehicleAudioNetwork.emit(
            level,
            new VehicleAudioNetwork.Cue(
               level.dimension().location(),
               VehicleAcoustics.Kind.GSH30,
               at,
               1.1F,
               level.random.nextLong(),
               new UUID(id.getMostSignificantBits() ^ 6970977L, id.getLeastSignificantBits()),
               50.0F,
               firing,
               step < 0L ? null : id,
               step,
               this.fuselage().linearVelocity()
            )
         );
         return firing;
      }
   }

   public int release() {
      if (!(this.entity.level() instanceof ServerLevel level && !this.entity.wreckStage().destroyed() && this.selected != null)) {
         return 0;
      } else if (!Preflight.fireAllowed(this.entity)) {
         return 0;
      } else {
         int n = 0;
         F16Armament.Use use = F16Armament.use(this.selected);

         for (int s : this.loadout().stations(this.selected, this.mode)) {
            switch (use) {
               case IR_MISSILE:
               case RADAR_MISSILE:
                  if (this.launch(level, s)) {
                     n++;
                  }
                  break;
               case BOMB:
               case GUIDED_BOMB:
                  if (this.drop(level, s)) {
                     n++;
                  }
                  break;
               case DROP_TANK:
                  if (this.jettison(s)) {
                     n++;
                  }
            }
         }

         return n;
      }
   }

   private BodyState fuselage() {
      return this.entity.assembly().owner().physics().state(this.entity.assembly().fuselage());
   }

   private BodyState aim() {
      VehicleWorld world = VehicleWorld.find(this.entity.level());
      BodyState pose = world == null ? null : world.driverPose(this.entity, this.entity.getControllingPassenger());
      return pose != null ? pose : this.fuselage();
   }

   private Vec3 carried(Vec3 point, BodyState shot) {
      return VehicleWorld.carried(this.fuselage(), shot, point);
   }

   private Vec3 front(int s) {
      Loadout.Slot slot = this.loadout().slot(s);
      StoreType type = slot.type();
      Vec3 local = F16Points.PYLONS.get(s).add(type.hang()).add(new Vec3(0.0, 0.0, type.length() * 1.216931216931217 / 2.0 + 0.3));
      return this.entity.assembly().aircraft().airframe().toWorld(local);
   }

   private boolean launch(ServerLevel level, int s) {
      if (Preflight.pinned(this.entity, s, true)) {
         return false;
      } else {
         Loadout.Slot slot = this.loadout().slot(s);
         if (!slot.empty() && slot.rounds() > 0) {
            StoreType type = slot.type();
            BodyState root = this.aim();
            Vec3 from = this.carried(this.front(s), root);
            if (this.entity.assembly().aircraft().rack().fire(s, 1) == 0) {
               return false;
            } else {
               AircraftLock.Lock target = this.lock != null && this.lock.air() ? this.lock : null;
               this.lastLaunch = LaunchedWeapons.launch(
                  level,
                  new LaunchedWeapons.Launch(
                     this.entity,
                     this.entity.getControllingPassenger(),
                     F16Armament.flight(type),
                     F16Armament.blast(type),
                     from,
                     root.rotation().rotate(Vec3.Z),
                     root.pointVelocity(from),
                     target,
                     F16Armament.seeker(type)
                  ),
                  null,
                  type == F16Stores.AIM9M ? 2 : 0
               );
               F16Assembly.LOG
                  .info("F16 {} launched {} from station {}{}", new Object[]{this.entity.physicsId(), type.id(), s + 1, target == null ? "" : " at its lock"});
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private boolean drop(ServerLevel level, int s) {
      if (Preflight.pinned(this.entity, s, true)) {
         return false;
      } else if (this.entity.standsOnWheels()) {
         return false;
      } else {
         Loadout.Slot slot = this.loadout().slot(s);
         if (!slot.empty() && slot.rounds() > 0) {
            StoreType type = slot.type();
            BodyState root = this.aim();
            Vec3 at = this.carried(this.entity.assembly().aircraft().airframe().toWorld(this.loadout().center(s)), root);
            Vec3 velocity = root.pointVelocity(at);
            if (this.entity.assembly().aircraft().rack().fire(s, 1) == 0) {
               return false;
            } else {
               AircraftLock.Lock target = type == F16Stores.GBU12 && this.lock != null && !this.lock.air() ? this.lock : null;
               this.lastLaunch = LaunchedWeapons.drop(
                  level,
                  new LaunchedWeapons.Launch(
                     this.entity,
                     this.entity.getControllingPassenger(),
                     F16Armament.flight(type),
                     F16Armament.blast(type),
                     at,
                     root.rotation().rotate(Vec3.Z),
                     velocity,
                     target
                  ),
                  3
               );
               F16Assembly.LOG
                  .info(
                     "F16 {} dropped {} from station {}{}", new Object[]{this.entity.physicsId(), type.id(), s + 1, target == null ? "" : " at the laser spot"}
                  );
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private boolean jettison(int s) {
      if (Preflight.pinned(this.entity, s, true)) {
         return false;
      } else if (this.entity.standsOnWheels()) {
         return false;
      } else {
         Loadout.Slot old = this.entity.assembly().aircraft().rack().unload(s);
         if (old.empty()) {
            return false;
         } else {
            F16Assembly.LOG
               .info(
                  "F16 {} jettisoned the {} from station {} with {} kg of fuel",
                  new Object[]{this.entity.physicsId(), old.type().id(), s + 1, Math.round(old.fuel())}
               );
            return true;
         }
      }
   }

   public AircraftWeaponNetwork.Status status() {
      ServerLevel level = this.entity.level() instanceof ServerLevel l ? l : null;
      Vec3 at = level != null && this.lock != null ? AircraftLock.position(level, this.lock) : null;
      int kind = at == null ? 0 : this.lock.kind();
      return new AircraftWeaponNetwork.Status(
         this.entity.getId(),
         this.selected == null ? "" : this.selected.id(),
         this.selected == null ? 0 : this.loadout().count(this.selected),
         this.mode.ordinal(),
         0,
         this.entity.assembly().aircraft().gunRounds(),
         this.flares,
         kind,
         at,
         at != null && this.lock.entity() != null ? this.lock.entityId() : -1
      );
   }

   private void sync() {
      if (!(this.entity.getControllingPassenger() instanceof ServerPlayer player)) {
         this.sent = null;
      } else {
         AircraftWeaponNetwork.Status var4 = this.status();
         this.sinceSent++;
         boolean moved = this.sent != null && var4.lockPoint() != null && !var4.lockPoint().equals(this.sent.lockPoint());
         if (this.sent == null || !var4.equals(this.sent) && (!moved || this.sinceSent >= 2) || this.sinceSent >= 40) {
            AircraftWeaponNetwork.status(player, var4);
            this.sent = var4;
            this.sinceSent = 0;
         }
      }
   }

   void save(CompoundTag tag) {
      CompoundTag t = new CompoundTag();
      t.putInt("Gun", this.entity.assembly().aircraft().gunRounds());
      t.putInt("Flares", this.flares);
      t.putByte("Mode", (byte)this.mode.ordinal());
      if (this.selected != null) {
         t.putString("Selected", this.selected.id());
      }

      tag.put("Weapons", t);
   }

   static int savedGun(CompoundTag tag) {
      return tag.contains("Weapons") ? Math.max(0, Math.min(511, tag.getCompound("Weapons").getInt("Gun"))) : 511;
   }

   void load(CompoundTag tag) {
      if (tag.contains("Weapons")) {
         CompoundTag t = tag.getCompound("Weapons");
         this.flares = Math.max(0, Math.min(60, t.getInt("Flares")));
         this.mode = ReleaseMode.byId(t.getByte("Mode"));
         this.selected = F16Stores.byId(t.getString("Selected"));
      }
   }
}
