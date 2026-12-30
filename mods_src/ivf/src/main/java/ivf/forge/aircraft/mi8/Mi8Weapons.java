package ivf.forge.aircraft.mi8;

import ivf.aircraft.mi8.Mi8Loadout;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreBallistics;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.Blast;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.Rocket;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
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

public final class Mi8Weapons {
   private static final int INPUT_TIMEOUT = 10;
   private static final int PRESS_TICKS = 4;
   public static final int ROCKET_TICKS = 5;
   public static final int FLARES = 128;
   public static final double BOMB_ARMING = 2.0;
   public static final Rocket BOMB = bomb(StoreCatalog.FAB_250);
   public static final Rocket HEAVY_BOMB = bomb(StoreCatalog.FAB_500);
   private final Mi8Entity entity;
   private StoreType selected;
   private ReleaseMode mode = ReleaseMode.PAIR;
   private int flares = 128;
   private boolean fire;
   private boolean held;
   private long sequence = -1L;
   private long lastInput;
   private int ripple;
   private int belt;
   private double[] podCarry = new double[Mi8Loadout.SLOTS];
   private final long[] pressedAt = new long[]{-4611686018427387904L, -4611686018427387904L};
   private final boolean[] queued = new boolean[2];
   private AircraftWeaponNetwork.Status sent;
   private int sinceSent;
   private boolean podVoice;
   private Vec3 podMuzzle;
   private long lastLaunch = -1L;
   private static final int RELEASE = 0;
   private static final int FLARE = 1;

   private static Rocket bomb(StoreType type) {
      return StoreBallistics.spec(type, 2.0, 0.0);
   }

   Mi8Weapons(Mi8Entity entity) {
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

   public long lastLaunch() {
      return this.lastLaunch;
   }

   public void input(ServerPlayer player, AircraftWeaponNetwork.Input in) {
      if (player.getVehicle() == this.entity && this.entity.crewMember(0) == player && in.sequence() > this.sequence) {
         this.sequence = in.sequence();
         this.lastInput = this.entity.level().getGameTime();
         this.held = false;
         if (!this.entity.canActFromSeat(player)) {
            this.fire = false;
         } else {
            boolean was = this.fire;
            this.fire = in.store() || in.gun();

            for (int i = 0; i < in.select(); i++) {
               this.cycle();
            }

            for (int i = 0; i < in.mode(); i++) {
               this.mode = this.mode.next();
            }

            if (in.flares()) {
               this.press(1);
            }

            if (this.fire && !was) {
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
      if (kind == 0) {
         this.release();
      } else {
         this.dropFlares(2);
      }
   }

   public void cycle() {
      List<StoreType> kinds = this.entity.loadout().selectable();
      int i = this.selected == null ? -1 : kinds.indexOf(this.selected);
      this.selected = i + 1 < kinds.size() ? kinds.get(i + 1) : null;
   }

   public void select(StoreType type) {
      this.selected = type;
   }

   public void mode(ReleaseMode mode) {
      this.mode = mode;
   }

   public void hold(boolean fire) {
      boolean was = this.fire;
      this.fire = fire;
      this.held = fire;
      if (fire && !was) {
         this.release();
      }
   }

   public int dropFlares(int requested) {
      if (this.flares > 0 && this.entity.level() instanceof ServerLevel level && !this.entity.wrecked()) {
         int n = Math.min(this.flares, Math.max(1, Math.min(16, requested)));
         this.flares -= n;
         BodyState root = this.fuselage();
         ArrayList<Vec3> points = new ArrayList<>();

         for (int i = 0; i < n; i++) {
            points.add(root.worldPoint(new Vec3(i % 2 == 0 ? 1.75 : -1.75, 2.85, -3.1)));
         }

         Vec3 v = root.linearVelocity().multiply(0.85).add(root.rotation().rotate(new Vec3(0.0, -4.0, 0.0)));
         return LaunchedWeapons.flares(level, this.entity, points, v);
      } else {
         return 0;
      }
   }

   void tick() {
      if (this.entity.level() instanceof ServerLevel level) {
         this.flares = this.entity.flaresRefilled(this.flares, 128);
         LivingEntity man = this.entity.crewMember(0);
         boolean able = man != null && !this.entity.wrecked() && !(man instanceof Player p && !this.entity.canActFromSeat(p));
         if (!this.held && level.getGameTime() - this.lastInput > 10L) {
            this.fire = false;
         }

         if (!able) {
            this.fire = false;
            Arrays.fill(this.queued, false);
         }

         for (int k = 0; k < this.queued.length; k++) {
            if (this.queued[k] && level.getGameTime() - this.pressedAt[k] >= 4L) {
               this.pressedAt[k] = level.getGameTime();
               this.queued[k] = false;
               this.run(k);
            }
         }

         if (this.selected != null && this.entity.loadout().count(this.selected) == 0) {
            this.cycle();
         }

         boolean pods = false;
         if (this.fire && this.selected != null) {
            Su25Armament.Use use = Su25Armament.use(this.selected);
            if (use == Su25Armament.Use.GUN_POD) {
               pods = this.firePods(level);
            } else if (use == Su25Armament.Use.ROCKET && ++this.ripple >= 5) {
               this.ripple = 0;

               for (int s : this.entity.loadout().stations(this.selected, this.mode)) {
                  this.launch(level, s);
               }
            }
         } else {
            this.ripple = 0;
            Arrays.fill(this.podCarry, 0.0);
         }

         this.podVoice = this.voice(level, pods, this.podVoice, this.podMuzzle == null ? this.fuselage().position() : this.podMuzzle);
         this.sync();
      }
   }

   public int release() {
      if (this.entity.level() instanceof ServerLevel level && !this.entity.wrecked() && this.selected != null) {
         Su25Armament.Use use = Su25Armament.use(this.selected);
         int n = 0;

         for (int s : this.entity.loadout().stations(this.selected, this.mode)) {
            switch (use) {
               case ROCKET:
                  if (this.launch(level, s)) {
                     n++;
                  }
                  break;
               case BOMB:
                  if (this.drop(level, s)) {
                     n++;
                  }
            }
         }

         this.ripple = 0;
         return n;
      } else {
         return 0;
      }
   }

   private BodyState fuselage() {
      return this.entity.assembly().owner().physics().state(this.entity.assembly().fuselage());
   }

   private BodyState aim() {
      VehicleWorld world = VehicleWorld.find(this.entity.level());
      BodyState pose = world == null ? null : world.driverPose(this.entity, this.entity.crewMember(0));
      return pose != null ? pose : this.fuselage();
   }

   private boolean launch(ServerLevel level, int s) {
      Mi8Loadout loadout = this.entity.loadout();
      Loadout.Slot slot = loadout.slot(s);
      if (!slot.empty() && slot.rounds() > 0) {
         StoreType type = slot.type();
         Rocket rocket = Su25Armament.rocket(type);
         if (rocket == null) {
            return false;
         } else {
            BodyState root = this.aim();
            Vec3 from = root.worldPoint(loadout.front(s));
            this.entity.spend(s, 1);
            this.lastLaunch = LaunchedWeapons.launch(
               level,
               new LaunchedWeapons.Launch(
                  this.entity,
                  this.entity.crewMember(0),
                  rocket,
                  Su25Armament.blast(type),
                  from,
                  root.rotation().rotate(Vec3.Z),
                  root.pointVelocity(from),
                  null
               )
            );
            return true;
         }
      } else {
         return false;
      }
   }

   private boolean drop(ServerLevel level, int s) {
      if (this.entity.standsOnWheels()) {
         return false;
      } else {
         Mi8Loadout loadout = this.entity.loadout();
         Loadout.Slot slot = loadout.slot(s);
         if (!slot.empty() && slot.rounds() > 0) {
            StoreType type = slot.type();
            Blast blast = Su25Armament.blast(type);
            if (blast == null) {
               return false;
            } else {
               BodyState root = this.aim();
               Vec3 at = root.worldPoint(loadout.center(s));
               this.entity.spend(s, 1);
               int visual = type == StoreCatalog.FAB_500 ? 4 : 3;
               this.lastLaunch = LaunchedWeapons.drop(
                  level,
                  new LaunchedWeapons.Launch(
                     this.entity,
                     this.entity.crewMember(0),
                     type == StoreCatalog.FAB_500 ? HEAVY_BOMB : BOMB,
                     blast,
                     at,
                     root.rotation().rotate(Vec3.Z),
                     root.pointVelocity(at),
                     null
                  ),
                  visual
               );
               Mi8Assembly.LOG.info("MI8 {} dropped {} from station {}", new Object[]{this.entity.physicsId(), type.id(), s + 1});
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private boolean firePods(ServerLevel level) {
      Mi8Loadout loadout = this.entity.loadout();
      BodyState root = this.fuselage();
      Vec3 axis = root.rotation().rotate(Vec3.Z);
      PhysicsWorld world = this.entity.assembly().owner().physics();
      boolean fired = false;
      BodyState shot = this.aim();
      Vec3 along = shot.rotation().rotate(Vec3.Z);

      for (int s : loadout.stations(this.selected, ReleaseMode.SALVO)) {
         this.podCarry[s]++;

         while (this.podCarry[s] >= 1.0 && loadout.slot(s).rounds() > 0) {
            this.podCarry[s]--;
            Vec3 muzzle = root.worldPoint(loadout.front(s));
            MountedWeapons.AircraftGun round = (this.belt++ & 1) == 0 ? MountedWeapons.GSH23_HE : MountedWeapons.GSH23_AP;
            Vec3 from = shot.worldPoint(loadout.front(s));
            MountedWeapons.fireAircraft(this.entity, this.entity.crewMember(0), round, from, along, shot.pointVelocity(from), 0.003, null, 1.0F);
            world.addImpulse(this.entity.assembly().fuselage(), axis.multiply(-250.0), muzzle);
            this.entity.spend(s, 1);
            fired = true;
            this.podMuzzle = muzzle;
         }
      }

      return fired;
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
               VehicleAcoustics.Kind.GSH23,
               at,
               1.0F,
               level.random.nextLong(),
               new UUID(id.getMostSignificantBits() ^ 6970915L, id.getLeastSignificantBits()),
               20.0F,
               firing,
               step < 0L ? null : id,
               step,
               this.fuselage().linearVelocity()
            )
         );
         return firing;
      }
   }

   public AircraftWeaponNetwork.Status status() {
      return new AircraftWeaponNetwork.Status(
         this.entity.getId(),
         this.selected == null ? "" : this.selected.id(),
         this.selected == null ? 0 : this.entity.loadout().count(this.selected),
         this.mode.ordinal(),
         0,
         0,
         this.flares,
         0,
         null,
         -1
      );
   }

   private void sync() {
      if (!(this.entity.crewMember(0) instanceof ServerPlayer player)) {
         this.sent = null;
      } else {
         AircraftWeaponNetwork.Status var3 = this.status();
         this.sinceSent++;
         if (!var3.equals(this.sent) || this.sinceSent >= 40) {
            AircraftWeaponNetwork.status(player, var3);
            this.sent = var3;
            this.sinceSent = 0;
         }
      }
   }

   void save(CompoundTag tag) {
      CompoundTag t = new CompoundTag();
      t.putInt("Flares", this.flares);
      t.putByte("Mode", (byte)this.mode.ordinal());
      if (this.selected != null) {
         t.putString("Selected", this.selected.id());
      }

      tag.put("Weapons", t);
   }

   void load(CompoundTag tag) {
      if (tag.contains("Weapons")) {
         CompoundTag t = tag.getCompound("Weapons");
         this.flares = Math.max(0, Math.min(128, t.getInt("Flares")));
         this.mode = ReleaseMode.byId(t.getByte("Mode"));
         this.selected = Mi8Stores.byId(t.getString("Selected"));
      }
   }
}
