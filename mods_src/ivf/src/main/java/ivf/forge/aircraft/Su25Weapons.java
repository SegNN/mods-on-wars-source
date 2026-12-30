package ivf.forge.aircraft;

import ivf.aircraft.Su25Points;
import ivf.aircraft.stores.BombFuze;
import ivf.aircraft.stores.GunAmmunition;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreRack;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.Rocket;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class Su25Weapons {
   private static final int INPUT_TIMEOUT = 10;
   private final Su25Entity entity;
   private StoreType selected;
   private ReleaseMode mode = ReleaseMode.PAIR;
   private BombFuze.Setting fuze = BombFuze.Setting.INSTANT;
   private int flares = 64;
   private AircraftLock.Lock lock;
   private boolean gun;
   private boolean store;
   private boolean held;
   private long sequence = -1L;
   private long lastInput;
   private float lookYaw;
   private float lookPitch;
   private double gunCarry;
   private int ripple;
   private int gunFired;
   private int belt;
   private long lastLaunch = -1L;
   private AircraftWeaponNetwork.Status sent;
   private int sinceSent;
   private int radarSweep;
   public static final int PRESS_TICKS = 4;
   private static final int RELEASE = 0;
   private static final int FLARES = 1;
   private static final int LOCK = 2;
   private final long[] pressedAt = new long[]{-4611686018427387904L, -4611686018427387904L, -4611686018427387904L};
   private final boolean[] pressQueued = new boolean[3];
   private boolean cannonVoice;
   private boolean podVoice;
   private Vec3 podMuzzle;

   Su25Weapons(Su25Entity entity) {
      this.entity = entity;
   }

   public StoreType selected() {
      return this.selected;
   }

   public ReleaseMode mode() {
      return this.mode;
   }

   public BombFuze.Setting fuze() {
      return this.fuze;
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
            this.store = in.store();

            for (int i = 0; i < in.select(); i++) {
               this.cycle();
            }

            for (int i = 0; i < in.mode(); i++) {
               this.mode = this.mode.next();
            }

            for (int i = 0; i < in.fuze(); i++) {
               this.fuze = this.fuze.next();
            }

            if (in.lock()) {
               this.press(2);
            }

            if (in.flares()) {
               this.press(1);
            }
         }
      }
   }

   void pressRelease() {
      this.press(0);
   }

   private void press(int kind) {
      long now = this.entity.level().getGameTime();
      if (now - this.pressedAt[kind] >= 4L) {
         this.pressedAt[kind] = now;
         this.pressQueued[kind] = false;
         this.run(kind);
      } else {
         this.pressQueued[kind] = true;
      }
   }

   private void run(int kind) {
      switch (kind) {
         case 0:
            this.release();
            break;
         case 1:
            this.dropFlares();
            break;
         default:
            this.toggleLock();
      }
   }

   public void cycle() {
      List<StoreType> kinds = Su25Armament.selectable(this.entity.loadout());
      int i = this.selected == null ? -1 : kinds.indexOf(this.selected);
      this.select(i + 1 < kinds.size() ? kinds.get(i + 1) : null);
   }

   public void select(StoreType type) {
      this.selected = type;
      if (this.lock != null && this.lock.air() != (type != null && Su25Armament.use(type) == Su25Armament.Use.GUIDED_AIR)) {
         this.lock = null;
      }
   }

   public void mode(ReleaseMode mode) {
      this.mode = mode;
   }

   public void fuze(BombFuze.Setting fuze) {
      this.fuze = fuze;
   }

   public void hold(boolean gun, boolean store) {
      this.gun = gun;
      this.store = store;
      this.held = gun || store;
   }

   public void lockPoint(Vec3 point) {
      this.lock = AircraftLock.Lock.point(point);
   }

   public void lock(AircraftLock.Lock lock) {
      this.lock = lock;
   }

   public boolean toggleLock() {
      if (this.lock != null) {
         this.lock = null;
         return false;
      } else if (!(this.entity.level() instanceof ServerLevel level)) {
         return false;
      } else {
         BodyState root = this.fuselage();
         Vec3 eye = eye(root);
         boolean air = this.selected != null && Su25Armament.use(this.selected) == Su25Armament.Use.GUIDED_AIR;
         if (air) {
            this.lock = AircraftLock.air(
               level, this.entity, eye, root.rotation().rotate(Vec3.Z), Su25Armament.AIR_LOCK_CONE, 3000.0, Su25Armament.seeker(this.selected)
            );
         } else {
            Quat look = Quat.axisAngle(Vec3.Y, -Math.toRadians(this.lookYaw)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(this.lookPitch)));
            this.lock = AircraftLock.ground(level, this.entity, eye, root.rotation().multiply(look).rotate(Vec3.Z), 4000.0);
         }

         if (this.lock != null) {
            Su25Assembly.LOG
               .info(
                  "SU25 {} locked {} at ({}, {}, {})",
                  new Object[]{
                     this.entity.physicsId(),
                     this.lock.air() ? "an aircraft" : (this.lock.entity() != null ? "a target" : "a point"),
                     Math.round(this.lock.point().x()),
                     Math.round(this.lock.point().y()),
                     Math.round(this.lock.point().z())
                  }
               );
         }

         return this.lock != null;
      }
   }

   public int dropFlares() {
      return this.dropFlares(2);
   }

   public int dropFlares(int requested) {
      if (this.flares > 0 && this.entity.level() instanceof ServerLevel level) {
         int var7 = Math.min(this.flares, Math.max(1, Math.min(16, requested)));
         this.flares -= var7;
         BodyState root = this.fuselage();
         ArrayList points = new ArrayList();

         for (int v = 0; v < var7; v++) {
            points.add(root.worldPoint(new Vec3(v % 2 == 0 ? 0.7 : -0.7, 0.3, -5.5)));
         }

         Vec3 v = root.linearVelocity().multiply(0.85).add(root.rotation().rotate(new Vec3(0.0, -6.0, 0.0)));
         return LaunchedWeapons.flares(level, this.entity, points, v);
      } else {
         return 0;
      }
   }

   void tick() {
      if (this.entity.level() instanceof ServerLevel level) {
         this.flares = this.entity.flaresRefilled(this.flares, 64);
         LivingEntity pilot = this.entity.getControllingPassenger();
         boolean able = pilot != null && !this.entity.wreckStage().destroyed() && !(pilot instanceof Player p && !this.entity.canActFromSeat(p));
         if (!this.held && level.getGameTime() - this.lastInput > 10L) {
            this.gun = false;
            this.store = false;
         }

         if (!able) {
            this.gun = false;
            this.store = false;
            Arrays.fill(this.pressQueued, false);
         }

         for (int k = 0; k < this.pressQueued.length; k++) {
            if (this.pressQueued[k] && level.getGameTime() - this.pressedAt[k] >= 4L) {
               this.pressedAt[k] = level.getGameTime();
               this.pressQueued[k] = false;
               this.run(k);
            }
         }

         if (this.lock != null) {
            BodyState root = this.fuselage();
            if (!AircraftLock.holds(level, this.lock, eye(root), root.rotation().rotate(Vec3.Z), Su25Armament.AIR_TRACK_CONE, 3900.0)
               || this.selected != null && !AircraftLock.seen(level, this.lock, eye(root), Su25Armament.seeker(this.selected))) {
               this.lock = null;
            }
         }

         if (able && this.selected != null && Su25Armament.use(this.selected) == Su25Armament.Use.GUIDED_AIR && Su25Armament.seeker(this.selected) == null) {
            if (this.lock != null && AircraftLock.entity(level, this.lock) instanceof AircraftEntity target) {
               target.warnings().radar(1);
            } else if (++this.radarSweep % 10 == 0) {
               BodyState root = this.fuselage();
               AircraftLock.Lock seen = AircraftLock.air(level, this.entity, eye(root), root.rotation().rotate(Vec3.Z), Su25Armament.AIR_LOCK_CONE, 3000.0);
               if (seen != null && AircraftLock.entity(level, seen) instanceof AircraftEntity target) {
                  target.warnings().radar(0);
               }
            }
         }

         boolean cannon = false;
         boolean pods = false;
         if (this.gun && !Preflight.fireAllowed(this.entity)) {
            this.gun = false;
         }

         if (this.gun) {
            cannon = this.fireGun(level);
         } else {
            this.gunCarry = 0.0;
         }

         if (this.store && this.selected != null) {
            Su25Armament.Use use = Su25Armament.use(this.selected);
            if (use == Su25Armament.Use.GUN_POD) {
               pods = Preflight.fireAllowed(this.entity) && this.firePods(level);
            } else if (use == Su25Armament.Use.ROCKET && this.mode == ReleaseMode.SALVO && ++this.ripple >= 2) {
               this.ripple = 0;

               for (int s : Su25Armament.stations(this.entity.loadout(), this.selected, ReleaseMode.SALVO)) {
                  this.launch(level, s);
               }
            }
         } else {
            this.ripple = 2;
         }

         this.cannonVoice = this.voice(
            level, VehicleAcoustics.Kind.GSH30, 6970928L, cannon, this.cannonVoice, this.fuselage().worldPoint(Su25Points.CANNON), 25.0
         );
         this.podVoice = this.voice(
            level, VehicleAcoustics.Kind.GSH23, 6970915L, pods, this.podVoice, this.podMuzzle == null ? this.fuselage().position() : this.podMuzzle, 20.0
         );
         this.sync(level);
      }
   }

   private boolean voice(ServerLevel level, VehicleAcoustics.Kind kind, long tag, boolean firing, boolean was, Vec3 at, double rate) {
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
               kind,
               at,
               1.0F,
               level.random.nextLong(),
               new UUID(id.getMostSignificantBits() ^ tag, id.getLeastSignificantBits()),
               (float)rate,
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
      if (!(this.entity.level() instanceof ServerLevel level && !this.entity.wreckStage().destroyed())) {
         return 0;
      } else if (!Preflight.fireAllowed(this.entity)) {
         return 0;
      } else if (this.selected == null) {
         return this.entity.assembly().releaseNext();
      } else {
         Su25Armament.Use use = Su25Armament.use(this.selected);
         if (use == Su25Armament.Use.GUN_POD) {
            return 0;
         } else {
            List<Integer> stations = Su25Armament.stations(this.entity.loadout(), this.selected, this.mode);
            int n = 0;

            for (int s : stations) {
               switch (use) {
                  case BOMB:
                  case GUIDED_BOMB:
                  case DROP_TANK:
                     if (this.entity.assembly().release(s, this.fuze, this.lock)) {
                        n++;
                     }
                     break;
                  default:
                     if (this.launch(level, s)) {
                        n++;
                     }
               }
            }

            if (use == Su25Armament.Use.ROCKET && this.mode == ReleaseMode.SALVO) {
               this.ripple = 0;
            }

            return n;
         }
      }
   }

   private BodyState fuselage() {
      return this.entity.assembly().owner().physics().state(this.entity.assembly().fuselage());
   }

   BodyState aim() {
      VehicleWorld world = VehicleWorld.find(this.entity.level());
      BodyState pose = world == null ? null : world.driverPose(this.entity, this.entity.getControllingPassenger());
      return pose != null ? pose : this.fuselage();
   }

   private Vec3 carried(Vec3 point, BodyState root) {
      BodyState held = this.fuselage();
      return point != null && root != held ? VehicleWorld.carried(held, root, point) : point;
   }

   private static Vec3 eye(BodyState root) {
      return root.worldPoint(Su25Points.SEAT.add(new Vec3(0.0, 0.95, 0.0)));
   }

   private boolean fireGun(ServerLevel level) {
      GunAmmunition ammunition = this.entity.assembly().gun();
      this.gunCarry++;
      boolean fired = false;
      PhysicsWorld world = this.entity.assembly().owner().physics();
      BodyState root = this.fuselage();
      BodyState shot = this.aim();

      while (this.gunCarry >= 1.0 && ammunition.rounds() > 0) {
         this.gunCarry--;
         Vec3 muzzle = root.worldPoint(Su25Points.CANNON);
         Vec3 axis = root.rotation().rotate(Su25Armament.GUN_AXIS);
         MountedWeapons.AircraftGun round = (this.belt++ & 1) == 0 ? MountedWeapons.GSH30_HE : MountedWeapons.GSH30_AP;
         Vec3 from = shot.worldPoint(Su25Points.CANNON);
         if (MountedWeapons.fireAircraft(
               this.entity, this.entity.getControllingPassenger(), round, from, shot.rotation().rotate(Su25Armament.GUN_AXIS), shot.pointVelocity(from), 0.002, null, 1.0F
            )
            < 0L) {
            break;
         }

         ammunition.fire(1);
         this.gunFired++;
         fired = true;
         world.addImpulse(this.entity.assembly().fuselage(), axis.multiply(-550.0), muzzle);
      }

      if (ammunition.rounds() == 0) {
         this.gunCarry = 0.0;
      }

      return fired;
   }

   private boolean firePods(ServerLevel level) {
      StoreRack rack = this.entity.assembly().aircraft().rack();
      BodyState root = this.fuselage();
      Vec3 axis = root.rotation().rotate(Vec3.Z);
      PhysicsWorld world = this.entity.assembly().owner().physics();
      boolean fired = false;
      BodyState shot = this.aim();
      Vec3 along = shot.rotation().rotate(Vec3.Z);

      for (int s : Su25Armament.stations(this.entity.loadout(), this.selected, ReleaseMode.SALVO)) {
         Vec3 muzzle = this.front(s);
         if (muzzle != null && rack.fire(s, 1) != 0) {
            MountedWeapons.AircraftGun round = (this.belt++ & 1) == 0 ? MountedWeapons.GSH23_HE : MountedWeapons.GSH23_AP;
            Vec3 from = this.carried(muzzle, shot);
            MountedWeapons.fireAircraft(this.entity, this.entity.getControllingPassenger(), round, from, along, shot.pointVelocity(from), 0.003, null, 1.0F);
            world.addImpulse(this.entity.assembly().aircraft().airframe().carrier(Su25Points.PYLONS.get(s)), axis.multiply(-250.0), muzzle);
            fired = true;
            this.podMuzzle = muzzle;
         }
      }

      return fired;
   }

   private Vec3 front(int s) {
      Loadout.Slot slot = this.entity.loadout().slot(s);
      if (slot.empty()) {
         return null;
      } else {
         StoreType type = slot.type();
         Vec3 local = Su25Points.PYLONS.get(s).add(type.hang()).add(new Vec3(0.0, 0.0, type.length() / 2.0 + 0.3));
         return this.entity.assembly().aircraft().airframe().toWorld(local);
      }
   }

   private boolean launch(ServerLevel level, int s) {
      if (Preflight.pinned(this.entity, s, true)) {
         return false;
      } else {
         Loadout.Slot slot = this.entity.loadout().slot(s);
         if (!slot.empty() && slot.rounds() > 0) {
            StoreType type = slot.type();
            Rocket rocket = Su25Armament.rocket(type);
            if (rocket == null) {
               return false;
            } else {
               BodyState root = this.aim();
               Vec3 from = this.carried(this.front(s), root);
               if (this.entity.assembly().aircraft().rack().fire(s, 1) == 0) {
                  return false;
               } else {
                  AircraftLock.Lock target = rocket.guided() ? this.lock : null;
                  if (target != null && target.air() != (Su25Armament.use(type) == Su25Armament.Use.GUIDED_AIR)) {
                     target = null;
                  }

                  this.lastLaunch = LaunchedWeapons.launch(
                     level,
                     new LaunchedWeapons.Launch(
                        this.entity,
                        this.entity.getControllingPassenger(),
                        rocket,
                        Su25Armament.blast(type),
                        from,
                        root.rotation().rotate(Vec3.Z),
                        root.pointVelocity(from),
                        target,
                        Su25Armament.seeker(type)
                     )
                  );
                  Su25Assembly.LOG
                     .info(
                        "SU25 {} launched {} from station {}{}", new Object[]{this.entity.physicsId(), type.id(), s + 1, target == null ? "" : " at its lock"}
                     );
                  return true;
               }
            }
         } else {
            return false;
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
         this.selected == null ? 0 : Su25Armament.count(this.entity.loadout(), this.selected),
         this.mode.ordinal(),
         this.fuze.ordinal(),
         this.entity.assembly().gun().rounds(),
         this.flares,
         kind,
         at,
         at != null && this.lock.entity() != null ? this.lock.entityId() : -1
      );
   }

   private void sync(ServerLevel level) {
      if (!(this.entity.getControllingPassenger() instanceof ServerPlayer player)) {
         this.sent = null;
      } else {
         AircraftWeaponNetwork.Status var6 = this.status();
         this.sinceSent++;
         boolean moved = this.sent != null && this.sent.lockPoint() != null && var6.lockPoint() != null && !var6.lockPoint().equals(this.sent.lockPoint());
         boolean changed = this.sent == null || !var6.equals(this.sent);
         if (changed && (!moved || this.sinceSent >= 2 || !sameBut(var6, this.sent)) || this.sinceSent >= 40) {
            AircraftWeaponNetwork.status(player, var6);
            this.sent = var6;
            this.sinceSent = 0;
         }
      }
   }

   private static boolean sameBut(AircraftWeaponNetwork.Status a, AircraftWeaponNetwork.Status b) {
      return a.selected().equals(b.selected())
         && a.count() == b.count()
         && a.mode() == b.mode()
         && a.fuze() == b.fuze()
         && a.gunRounds() == b.gunRounds()
         && a.flares() == b.flares()
         && a.lockKind() == b.lockKind()
         && a.lockEntity() == b.lockEntity();
   }

   void save(CompoundTag tag) {
      CompoundTag t = new CompoundTag();
      t.putInt("Gun", this.entity.assembly().gun().rounds());
      t.putInt("Flares", this.flares);
      t.putByte("Mode", (byte)this.mode.ordinal());
      t.putByte("Fuze", (byte)this.fuze.ordinal());
      if (this.selected != null) {
         t.putString("Selected", this.selected.id());
      }

      tag.put("Weapons", t);
   }

   static int savedGun(CompoundTag tag) {
      return tag.contains("Weapons") ? Math.max(0, Math.min(250, tag.getCompound("Weapons").getInt("Gun"))) : 250;
   }

   void load(CompoundTag tag) {
      if (tag.contains("Weapons")) {
         CompoundTag t = tag.getCompound("Weapons");
         this.flares = Math.max(0, Math.min(64, t.getInt("Flares")));
         this.mode = ReleaseMode.byId(t.getByte("Mode"));
         this.fuze = BombFuze.Setting.byId(t.getByte("Fuze"));
         String id = t.getString("Selected");
         this.selected = StoreCatalog.exists(id) ? StoreCatalog.byId(id) : null;
      }
   }

   public static int next(Loadout loadout, StoreType type, ReleaseMode mode) {
      List<Integer> list = type == null ? List.of() : Su25Armament.stations(loadout, type, mode);
      return list.isEmpty() ? -1 : list.get(0);
   }
}
