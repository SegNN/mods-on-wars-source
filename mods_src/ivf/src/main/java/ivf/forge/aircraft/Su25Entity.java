package ivf.forge.aircraft;

import ivf.aircraft.Su25Aircraft;
import ivf.aircraft.Su25Airframe;
import ivf.aircraft.Su25Controls;
import ivf.aircraft.Su25Definition;
import ivf.aircraft.Su25Heat;
import ivf.aircraft.Su25Points;
import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.damage.Charring;
import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.gear.StandInAirframe;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Variant;
import ivf.aircraft.weapons.HeatSource;
import ivf.aircraft.weapons.TailpipeHit;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.loadout.LoadoutHost;
import ivf.forge.aircraft.loadout.LoadoutService;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.vehicle.DroneBlastWave;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleSafeZones;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class Su25Entity
   extends AircraftEntity
   implements ForgeAssemblyBinding.CullingTarget,
   IEntityAdditionalSpawnData,
   LoadoutHost,
   AircraftWeaponNetwork.Armed {
   public static final double SEATED_FEET = -0.67;
   public static final double EYE_ABOVE_SEAT = 0.95;
   private Su25Assembly assembly;
   private Su25Controls controls = Su25Controls.PARKED;
   private UUID pilot;
   private long lastInput;
   private long sequence = -1L;
   private boolean released = true;
   private final Loadout loadout = new Loadout(Su25Variant.SU25);
   private double[] fuelLevels;
   private double savedSpool = 0.33;
   private Map<String, BodyState> saved = Map.of();
   private CompoundTag savedTag = new CompoundTag();
   private Quat savedRotation;
   private AABB culling;
   private Su25Network.State shown;
   private final Su25DroppedStores droppedStores = new Su25DroppedStores();
   private static final EntityDataAccessor<Byte> WRECK = SynchedEntityData.defineId(Su25Entity.class, EntityDataSerializers.BYTE);
   private final Su25Wreck wreck = new Su25Wreck(this);
   private boolean unconscious;
   private static final EntityDataAccessor<Byte> EJECTION = SynchedEntityData.defineId(Su25Entity.class, EntityDataSerializers.BYTE);
   private final Su25Damage damage = new Su25Damage(this);
   private static final EntityDataAccessor<Integer> DAMAGE = SynchedEntityData.defineId(Su25Entity.class, EntityDataSerializers.INT);
   private final Su25Weapons weapons = new Su25Weapons(this);
   private int gunRounds = 250;
   public static final int PILOT = 0;
   private static final String ROOT = "/fuselage";

   public Su25Damage damage() {
      return this.damage;
   }

   public Su25Weapons weapons() {
      return this.weapons;
   }

   int savedGunRounds() {
      return this.gunRounds;
   }

   void gunRounds(int rounds) {
      this.gunRounds = rounds;
   }

   @Override
   public void weaponInput(ServerPlayer player, AircraftWeaponNetwork.Input input) {
      this.weapons.input(player, input);
   }

   @Override
   public void blast(Vec3 origin, double points, double radius, DamageSource source) {
      this.damage.explosion(origin, (float)points, radius, source);
   }

   @Override
   public void round(Vec3 point, Vec3 velocity, ArmorBallistics.Projectile profile, float points, DamageSource source) {
      this.damage.round(point, velocity, profile, points, source);
   }

   @Override
   public double crewProjectileShare(Entity rider, ArmorBallistics.Projectile profile, double speed) {
      return this.damage.pilotShare(profile, speed);
   }

   @Override
   public double crewBlastShare(Entity rider) {
      return this.damage.pilotBlastShare();
   }

   @Override
   public Vec3 trackPoint() {
      BodyState s = this.assembly().owner().physics().state(this.assembly().fuselage());
      return s.centerOfMass();
   }

   @Override
   public Vec3 trackVelocity() {
      return this.assembly().owner().physics().state(this.assembly().fuselage()).linearVelocity();
   }

   @Override
   public void tailpipeBurst(Vec3 origin, RandomSource random, DamageSource source) {
      if (!this.level().isClientSide && !this.wreckStage().destroyed()) {
         Su25Airframe airframe = this.assembly().aircraft().airframe();
         double left = origin.subtract(airframe.toWorld(Su25Geometry.ENGINE_LEFT.nozzle())).length();
         double right = origin.subtract(airframe.toWorld(Su25Geometry.ENGINE_RIGHT.nozzle())).length();
         int engine = left <= right ? 0 : 1;
         double d = Math.min(left, right);
         double chance = TailpipeHit.chance(d);
         boolean taken = random.nextDouble() < chance;
         Su25Assembly.LOG
            .info(
               "SU25 {} infrared missile burst {} m from the {} tailpipe: engine taken with a chance of {}: {}",
               new Object[]{this.physicsId(), Math.round(d * 10.0) / 10.0, engine == 0 ? "left" : "right", Math.round(chance * 100.0) / 100.0, taken}
            );
         if (taken) {
            this.damage.engineHit(engine, source);
         }
      }
   }

   @Override
   public void heat(List<HeatSource> out) {
      Su25Airframe airframe = this.assembly().aircraft().airframe();
      Quat q = this.assembly().owner().physics().state(this.assembly().fuselage()).rotation();
      Su25Wreck.Stage stage = this.wreckStage();

      for (HeatSource h : Su25Heat.sources(
         new double[]{airframe.engine(0).spool(), airframe.engine(1).spool()},
         new boolean[]{airframe.engine(0).destroyed(), airframe.engine(1).destroyed()},
         airframe.mach(),
         stage.fire()
      )) {
         out.add(new HeatSource(airframe.toWorld(h.position()), h.axis() == null ? null : q.rotate(h.axis()), h.intensity(), h.sharpness(), h.floor()));
      }
   }

   public int damageFlags() {
      return (Integer)this.entityData.get(DAMAGE);
   }

   void damageFlags(int flags) {
      if ((Integer)this.entityData.get(DAMAGE) != flags) {
         this.entityData.set(DAMAGE, flags);
      }
   }

   public Su25Entity(EntityType<? extends Su25Entity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   public static Su25Entity spawn(Level level, double x, double groundY, double z, float yaw) {
      return spawn(level, x, groundY, z, yaw, null);
   }

   public static Su25Entity spawn(Level level, double x, double groundY, double z, float yaw, CompoundTag packed) {
      Su25Entity e = (Su25Entity)((EntityType)Su25Registry.SU25.get()).create(level);
      if (e == null) {
         return null;
      } else {
         e.setPos(x, groundY + StandInAirframe.groundHeight() + 0.02, z);
         e.setYRot(yaw);
         e.restorePacked(packed);
         level.addFreshEntity(e);
         e.assembly();
         return e;
      }
   }

   @Override
   protected List<String> packedVolatile() {
      return List.of("Physics", "Stores", "Engines", "Spool");
   }

   @Override
   public String physicsId() {
      return "su25/" + this.getUUID();
   }

   public double mass() {
      return this.assembly().aircraft().totalMass();
   }

   public Su25Assembly assembly() {
      VehicleWorld owner = VehicleWorld.get(this.level());
      if (this.assembly == null || this.assembly.owner() != owner || !owner.hasAuxiliary(this)) {
         this.assembly = new Su25Assembly(this, owner);
      }

      return this.assembly;
   }

   public Quat initialRotation() {
      return this.savedRotation != null ? this.savedRotation : StandInAirframe.groundAttitude(-Math.toRadians(this.getYRot()));
   }

   double[] fuelLevels() {
      return this.fuelLevels == null ? null : (double[])this.fuelLevels.clone();
   }

   double savedSpool() {
      return this.savedSpool;
   }

   public void preflightFuel(boolean open) {
      if (open != this.controls.enginesOn()) {
         Su25Controls c = this.controls;
         this.controls = new Su25Controls(
            c.stickPitch(),
            c.stickRoll(),
            c.pedals(),
            c.throttleLeft(),
            c.throttleRight(),
            open,
            c.flaps(),
            c.airbrake(),
            c.gearDown(),
            c.wheelBrakes(),
            c.pitchTrim()
         );
      }
   }

   void openFuelCocks() {
      Su25Controls c = this.controls;
      this.controls = new Su25Controls(
         c.stickPitch(),
         c.stickRoll(),
         c.pedals(),
         c.throttleLeft(),
         c.throttleRight(),
         true,
         c.flaps(),
         c.airbrake(),
         c.gearDown(),
         c.wheelBrakes(),
         c.pitchTrim()
      );
   }

   public Su25DroppedStores droppedStores() {
      return this.droppedStores;
   }

   public Su25Controls controls() {
      if (!this.level().isClientSide && !this.released && (this.pilot == null || this.level().getGameTime() - this.lastInput > 10L)) {
         Su25Controls c = this.controls;
         boolean left = this.ejection() >= 2;
         this.controls = new Su25Controls(
            0.0,
            0.0,
            0.0,
            left ? c.throttleLeft() : 0.0,
            left ? c.throttleRight() : 0.0,
            c.enginesOn(),
            c.flaps(),
            c.airbrake(),
            c.gearDown(),
            left ? 0.0 : 1.0,
            c.pitchTrim()
         );
         this.released = true;
      }

      Su25Controls c = this.controls;
      boolean dead = this.wreckStage().destroyed();
      if (!this.level().isClientSide && (this.unconscious || dead)) {
         c = new Su25Controls(
            this.unconscious ? 0.0 : c.stickPitch(),
            this.unconscious ? 0.0 : c.stickRoll(),
            this.unconscious ? 0.0 : c.pedals(),
            dead ? 0.0 : c.throttleLeft(),
            dead ? 0.0 : c.throttleRight(),
            c.enginesOn() && !dead,
            c.flaps(),
            c.airbrake(),
            c.gearDown(),
            this.unconscious ? 0.0 : c.wheelBrakes(),
            c.pitchTrim()
         );
      }

      return c;
   }

   public Su25Wreck wreck() {
      return this.wreck;
   }

   public Su25Wreck.Stage wreckStage() {
      return Su25Wreck.Stage.of((Byte)this.entityData.get(WRECK));
   }

   void wreckStage(Su25Wreck.Stage stage) {
      this.entityData.set(WRECK, (byte)stage.ordinal());
   }

   void enginesDead() {
      Su25Controls c = this.controls;
      this.controls = new Su25Controls(
         c.stickPitch(), c.stickRoll(), c.pedals(), 0.0, 0.0, false, c.flaps(), c.airbrake(), c.gearDown(), c.wheelBrakes(), c.pitchTrim()
      );
   }

   @Override
   protected void controlsLost(boolean lost) {
      this.unconscious = lost;
   }

   @Override
   public LivingEntity crewMember(int station) {
      return station == 0 ? this.getControllingPassenger() : null;
   }

   @Override
   protected Charring.Heat wreckHeat() {
      return this.wreckStage().heat();
   }

   @Override
   public VehiclePoseBuffer timeline() {
      return this.assembly().timeline();
   }

   @Override
   protected void crashed(String reason, boolean disintegrates) {
      this.wreck.destroy(reason, disintegrates);
   }

   @Override
   protected boolean crashProtectionLost() {
      Su25Airframe a = this.assembly().aircraft().airframe();
      return this.wreckStage().destroyed()
         || a.integrity(Su25Part.FUSELAGE).failed()
         || a.broken(Su25Part.TAIL)
         || a.broken(Su25Part.WING_LEFT)
         || a.broken(Su25Part.WING_RIGHT);
   }

   public UUID pilotId() {
      return this.pilot;
   }

   public Su25Network.State shown() {
      return this.shown;
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(WRECK, (byte)0);
      this.entityData.define(EJECTION, (byte)0);
      this.entityData.define(DAMAGE, 0);
   }

   public int ejection() {
      return (Byte)this.entityData.get(EJECTION);
   }

   void ejection(int stage) {
      this.entityData.set(EJECTION, (byte)Math.max(this.ejection(), stage));
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.isRemoved()) {
         this.assembly();
         if (!this.level().isClientSide && this.pilot != null && this.getPassengers().stream().noneMatch(p -> p.getUUID().equals(this.pilot))) {
            this.pilot = null;
         }

         if (!this.level().isClientSide) {
            this.wreck.tick();
            this.damage.tick();
            if (!this.isRemoved()) {
               this.weapons.tick();
            }
         }

         if (!this.isRemoved()) {
            Preflight.tick(this);
         }
      }
   }

   public void control(Player player, Su25Network.Controls input) {
      if (player.getVehicle() == this && player.getUUID().equals(this.pilot) && input.sequence() > this.sequence) {
         this.sequence = input.sequence();
         this.lastInput = this.level().getGameTime();
         this.released = false;
         boolean engines = this.controls.enginesOn() ^ input.engines() && !this.wreckStage().destroyed();
         this.controls = new Su25Controls(
            input.stickPitch(),
            input.stickRoll(),
            input.pedals(),
            input.throttle(),
            input.throttle(),
            engines,
            input.flaps(),
            input.airbrake(),
            input.gearDown(),
            input.brakes(),
            input.trim()
         );
         if (this.canActFromSeat(player)) {
            if (input.jettison()) {
               this.assembly().jettisonAll();
            } else if (input.release()) {
               this.weapons.pressRelease();
            }
         }
      }
   }

   void receive(Su25Network.State state) {
      this.shown = state;
      this.pilot = state.pilot();
   }

   public LivingEntity getControllingPassenger() {
      return this.getPassengers()
         .stream()
         .filter(p -> p.getUUID().equals(this.pilot) && p instanceof LivingEntity)
         .map(LivingEntity.class::cast)
         .findFirst()
         .orElse(null);
   }

   protected boolean canAddPassenger(Entity p) {
      return this.getPassengers().isEmpty();
   }

   public boolean displayMode() {
      return this.getPersistentData().getBoolean("IvfDisplay");
   }

   public void setDisplayMode(boolean on) {
      if (on) {
         this.getPersistentData().putBoolean("IvfDisplay", true);
         this.ejectPassengers();
      } else {
         this.getPersistentData().remove("IvfDisplay");
      }
   }

   @Override
   public boolean mount(Player player) {
      if (!this.level().isClientSide && !this.displayMode() && this.getPassengers().isEmpty() && this.ejection() < 2) {
         this.pilot = player.getUUID();
         if (!player.startRiding(this)) {
            this.pilot = null;
            return false;
         } else {
            this.sequence = -1L;
            this.lastInput = this.level().getGameTime();
            return true;
         }
      } else {
         return false;
      }
   }

   public InteractionResult interactAt(Player player, net.minecraft.world.phys.Vec3 hit, InteractionHand hand) {
      return this.interact(player, hand);
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (player.getVehicle() == this) {
         return InteractionResult.PASS;
      } else if (this.wreckStage().destroyed()) {
         player.displayClientMessage(Component.translatable("message.ivf_su25.wreck"), true);
         return InteractionResult.FAIL;
      } else {
         ItemStack held = player.getMainHandItem();
         InteractionResult preflight = Preflight.interact(this, player);
         if (preflight != null) {
            return preflight;
         } else if (!(held.getItem() instanceof StoreItem) && !VehicleRegistry.isWrench(held)) {
            if (held.isEmpty()) {
               if (player.isShiftKeyDown()) {
                  return LoadoutService.interact(this, player, hand);
               }

               net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
               net.minecraft.world.phys.Vec3 look = player.getViewVector(1.0F);
               int station = LoadoutService.aimedStation(this, eye.x, eye.y, eye.z, look.x, look.y, look.z);
               if (station >= 0 && !this.loadout.slot(station).empty()) {
                  return LoadoutService.interact(this, player, hand);
               }
            }

            InteractionResult framed = this.interactFrame(player);
            if (framed != null) {
               return framed;
            } else if (this.mount(player)) {
               return InteractionResult.CONSUME;
            } else {
               player.displayClientMessage(Component.translatable(this.ejection() >= 2 ? "message.ivf_su25.seat_fired" : "message.ivf.seat_taken"), true);
               return InteractionResult.FAIL;
            }
         } else {
            return LoadoutService.interact(this, player, hand);
         }
      }
   }

   @Override
   public Loadout loadout() {
      return this.loadout;
   }

   @Override
   public net.minecraft.world.phys.Vec3 stationPosition(int station) {
      Vec3 p = this.assembly().stationPoint(station);
      return new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z());
   }

   @Override
   public LoadoutHost.StationPose stationPose(int station, double partial) {
      Su25Assembly a = this.assembly();
      Vec3 point = Su25Points.PYLONS.get(station);
      BodyHandle carrier = a.aircraft().airframe().carrier(point);
      BodyState body = this.level().isClientSide ? a.binding().renderFrame(partial).snapshot().bodies().get(carrier.id()) : a.owner().physics().state(carrier);
      return body == null ? null : new LoadoutHost.StationPose(body.worldPoint(point), body.rotation());
   }

   @Override
   public boolean standsOnWheels() {
      return this.assembly().gear().weightOnWheels();
   }

   @Override
   public double groundSpeed() {
      Vec3 v = this.assembly().owner().physics().state(this.assembly().fuselage()).linearVelocity();
      return Math.hypot(v.x(), v.z());
   }

   @Override
   public double baseMass() {
      return this.assembly().aircraft().totalMass() - this.loadout.storesMass();
   }

   @Override
   public Vec3 baseCenter() {
      Su25Aircraft a = this.assembly().aircraft();
      BodyState root = a.world().state(this.assembly().fuselage());
      Vec3 c = root.rotation().conjugate().rotate(a.centerOfMass().subtract(root.position()));
      double m = a.totalMass();
      double s = this.loadout.storesMass();
      return c.multiply(m).subtract(this.loadout.firstMoment()).multiply(1.0 / (m - s));
   }

   @Override
   public void hang(int station, Loadout.Slot slot) {
      this.assembly().aircraft().rack().hang(station, slot);
      this.damage.model().storeChanged(station);
   }

   @Override
   public Loadout.Slot unhang(int station) {
      this.damage.model().storeChanged(station);
      return this.assembly().aircraft().rack().unload(station);
   }

   @Override
   public int hostId() {
      return this.getId();
   }

   @Override
   public AircraftDefinition definition() {
      return Su25Definition.INSTANCE;
   }

   @Override
   protected void animationChanged(AnimatedObject object, boolean open) {
      if (this.level() instanceof ServerLevel server) {
         BodyState var5 = this.assembly().owner().physics().state(this.assembly().fuselage());
         Su25Sounds.canopy(server, var5.worldPoint(object.pivot()), open);
      }
   }

   @Override
   public boolean interactable() {
      return !this.wreckStage().destroyed();
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isControlledByLocalInstance() {
      return false;
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode() && !VehicleSafeZones.safe(this)) {
         if (!(source.getEntity() instanceof Player player && source.getDirectEntity() == player && player.isShiftKeyDown() && VehicleRegistry.isWrench(player.getMainHandItem()))) {
            Entity direct = source.getDirectEntity();
            return !source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.IS_PROJECTILE) && (direct == null || direct == source.getEntity())
               ? false
               : this.damage.hurt(source, DroneBlastWave.aircraft(this, source, amount, 300.0));
         } else if (!this.getPassengers().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ivf.pickup_occupied"), true);
            return false;
         } else if (this.wreckStage().destroyed()) {
            this.discard();
            return true;
         } else {
            for (int i = 0; i < 10; i++) {
               Loadout.Slot slot = this.loadout.slot(i);
               if (!slot.empty()) {
                  ItemStack store = StoreItem.stack(slot);
                  if (!player.getInventory().add(store)) {
                     player.drop(store, false);
                  }
               }
            }

            ItemStack item = new ItemStack((ItemLike)Su25Registry.SU25_ITEM.get());
            item.getOrCreateTag().put("IvfPacked", this.packedState());
            this.discard();
            if (!player.getInventory().add(item)) {
               player.drop(item, false);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public boolean shouldRiderSit() {
      return true;
   }

   @Override
   protected void removePassenger(Entity passenger) {
      super.removePassenger(passenger);
      if (passenger.getUUID().equals(this.pilot)) {
         this.pilot = null;
      }
   }

   public void positionPassengers() {
      for (Entity p : this.getPassengers()) {
         this.positionRider(p);
      }
   }

   public Vec3 seatPoint(BodyState fuselage) {
      return fuselage.worldPoint(Su25Points.SEAT);
   }

   protected void positionRider(Entity passenger, MoveFunction move) {
      if (passenger.getUUID().equals(this.pilot) || this.level().isClientSide) {
         BodyState root = this.assembly().owner().physics().state(this.assembly().fuselage());
         Vec3 foot = this.seatPoint(root).add(root.rotation().rotate(new Vec3(0.0, -0.67, 0.0)));
         move.accept(passenger, foot.x(), foot.y(), foot.z());
         passenger.fallDistance = 0.0F;
      }
   }

   public net.minecraft.world.phys.Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      BodyState root = this.assembly().owner().physics().state(this.assembly().fuselage());

      for (Vec3 local : new Vec3[]{new Vec3(2.2, -1.0, 3.6), new Vec3(-2.2, -1.0, 3.6), new Vec3(0.0, -1.0, 8.5)}) {
         Vec3 p = root.worldPoint(local);
         AABB box = passenger.getBoundingBox().move(p.x() - passenger.getX(), p.y() - passenger.getY(), p.z() - passenger.getZ());
         if (this.level().noCollision(passenger, box)) {
            return new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z());
         }
      }

      return new net.minecraft.world.phys.Vec3(this.getX(), this.getY() + 5.0, this.getZ());
   }

   @Override
   public void ivfCullingBox(AABB box) {
      this.culling = box;
   }

   public AABB getBoundingBoxForCulling() {
      return this.culling == null ? super.getBoundingBoxForCulling() : this.culling;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void writeSpawnData(FriendlyByteBuf b) {
      Su25Network.encodeState(this.assembly().packet(List.of()), b);
   }

   public void readSpawnData(FriendlyByteBuf b) {
      this.assembly().receive(Su25Network.decodeState(b));
   }

   void remember(Map<String, BodyState> poses, Su25Aircraft aircraft) {
      this.saved = Map.copyOf(poses);
      BodyState root = this.saved.get(this.physicsId() + "/fuselage");
      if (root != null) {
         this.savedRotation = root.rotation();
      }

      if (aircraft != null && !this.level().isClientSide) {
         double[] levels = new double[4];

         for (int i = 0; i < 4; i++) {
            levels[i] = aircraft.fuel().level(i);
         }

         this.fuelLevels = levels;
         this.savedSpool = Math.max(aircraft.airframe().engine(0).spool(), aircraft.airframe().engine(1).spool());
      }
   }

   void restorePhysics(PhysicsWorld world, List<BodyHandle> bodies, BodyHandle root) {
      if (this.saved.isEmpty() && !this.savedTag.isEmpty()) {
         LinkedHashMap<String, BodyState> map = new LinkedHashMap<>();

         for (BodyHandle b : bodies) {
            String key = b.id().substring(this.physicsId().length());
            if (this.savedTag.contains(key, 10)) {
               CompoundTag t = this.savedTag.getCompound(key);
               Vec3 p = vec(t, "p");
               Quat q = quat(t);
               Vec3 center = p.add(q.rotate(world.definition(b).mass().center()));
               map.put(b.id(), new BodyState(p, q, center, vec(t, "v"), vec(t, "w"), t.getBoolean("active")));
            }
         }

         this.saved = Map.copyOf(map);
      }

      BodyState old = this.saved.get(root.id());
      if (old != null) {
         BodyState base = world.state(root);
         Quat rotation = old.rotation().multiply(base.rotation().conjugate());

         for (BodyHandle bx : bodies) {
            BodyState s = world.state(bx);
            Vec3 p = old.position().add(rotation.rotate(s.position().subtract(base.position())));
            Quat q = rotation.multiply(s.rotation());
            Vec3 center = p.add(q.rotate(world.definition(bx).mass().center()));
            Vec3 v = old.linearVelocity().add(old.angularVelocity().cross(center.subtract(old.centerOfMass())));
            world.restoreLoosePose(bx, new BodyState(p, q, center, v, old.angularVelocity(), true));
         }
      }
   }

   @Override
   protected AirframeContacts structuralContacts() {
      return this.assembly != null && this.assembly.owner() == VehicleWorld.find(this.level()) && !this.assembly.owner().physics().faulted()
         ? this.assembly.aircraft().airframe().contacts()
         : null;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      this.saveStructure(tag);
      if (this.assembly != null) {
         Map<String, BodyState> poses = this.assembly.owner().posesToSave(this, this.assembly.bodies());
         if (poses != null) {
            this.remember(poses, this.assembly.aircraft());
         }
      }

      CompoundTag poses = new CompoundTag();
      BodyState root = this.saved.get(this.physicsId() + "/fuselage");
      if (root != null) {
         CompoundTag p = new CompoundTag();
         put(p, "p", root.position());
         put(p, "v", root.linearVelocity());
         put(p, "w", root.angularVelocity());
         p.putDouble("qx", root.rotation().x());
         p.putDouble("qy", root.rotation().y());
         p.putDouble("qz", root.rotation().z());
         p.putDouble("qw", root.rotation().w());
         p.putBoolean("active", root.active());
         poses.put("/fuselage", p);
      } else if (this.savedTag.contains("/fuselage")) {
         poses = this.savedTag.copy();
      }

      tag.put("Physics", poses);
      tag.putBoolean("Engines", this.controls.enginesOn());
      tag.putDouble("Spool", this.savedSpool);
      if (this.fuelLevels != null) {
         ListTag fuel = new ListTag();

         for (double v : this.fuelLevels) {
            fuel.add(DoubleTag.valueOf(v));
         }

         tag.put("Fuel", fuel);
      }

      ListTag stores = new ListTag();

      for (int i = 0; i < 10; i++) {
         Loadout.Slot slot = this.loadout.slot(i);
         CompoundTag t = new CompoundTag();
         if (!slot.empty()) {
            t.putString("id", slot.type().id());
            t.putInt("rounds", slot.rounds());
            t.putDouble("fuel", slot.fuel());
         }

         stores.add(t);
      }

      tag.put("Stores", stores);
      tag.putString("Variant", this.loadout.variant().packId());
      tag.putByte("Ejection", (byte)this.ejection());
      this.wreck.save(tag);
      this.damage.save(tag);
      if (this.assembly != null && this.assembly.owner() == VehicleWorld.find(this.level())) {
         this.gunRounds = this.assembly.gun().rounds();
      }

      this.weapons.save(tag);
      tag.getCompound("Weapons").putInt("Gun", this.gunRounds);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.loadStructure(tag);
      this.savedTag = tag.getCompound("Physics");
      if (this.savedTag.contains("/fuselage")) {
         this.savedRotation = quat(this.savedTag.getCompound("/fuselage"));
      }

      this.ejection(tag.getByte("Ejection"));
      this.wreck.load(tag);
      this.damage.load(tag);
      this.weapons.load(tag);
      this.gunRounds = Su25Weapons.savedGun(tag);
      this.controls = new Su25Controls(0.0, 0.0, 0.0, 0.0, 0.0, tag.getBoolean("Engines") && !this.wreckStage().destroyed(), 0.0, false, true, 1.0, 0.0);
      if (tag.contains("Spool", 6)) {
         this.savedSpool = tag.getDouble("Spool");
      }

      if (tag.contains("Fuel", 9)) {
         ListTag fuel = tag.getList("Fuel", 6);
         if (fuel.size() == 4) {
            this.fuelLevels = new double[4];

            for (int i = 0; i < 4; i++) {
               this.fuelLevels[i] = Math.max(0.0, fuel.getDouble(i));
            }
         }
      }

      ListTag stores = tag.getList("Stores", 10);

      for (int i = 0; i < Math.min(10, stores.size()); i++) {
         CompoundTag t = stores.getCompound(i);
         if (t.contains("id") && StoreCatalog.exists(t.getString("id"))) {
            StoreType type = StoreCatalog.byId(t.getString("id"));
            if (this.loadout.variant().accepts(i, type) && this.loadout.slot(i).empty()) {
               this.loadout
                  .set(
                     i,
                     new Loadout.Slot(
                        type,
                        Math.max(0, Math.min(type.rounds(), t.getInt("rounds"))),
                        Math.max(0.0, Math.min(Loadout.Slot.full(type).fuel(), t.getDouble("fuel")))
                     )
                  );
            }
         }
      }
   }

   private static void put(CompoundTag tag, String key, Vec3 v) {
      tag.putDouble(key + "x", v.x());
      tag.putDouble(key + "y", v.y());
      tag.putDouble(key + "z", v.z());
   }

   private static Vec3 vec(CompoundTag tag, String key) {
      return new Vec3(tag.getDouble(key + "x"), tag.getDouble(key + "y"), tag.getDouble(key + "z"));
   }

   private static Quat quat(CompoundTag t) {
      return new Quat(t.getDouble("qx"), t.getDouble("qy"), t.getDouble("qz"), t.getDouble("qw"));
   }

   public void remove(RemovalReason reason) {
      VehicleWorld owner = VehicleWorld.find(this.level());
      if (owner != null) {
         owner.detachAuxiliary(this);
      }

      super.remove(reason);
   }

   public void onRemovedFromWorld() {
      super.onRemovedFromWorld();
      this.detachPhysics();
   }

   public void onClientRemoval() {
      super.onClientRemoval();
      this.detachPhysics();
   }

   private void detachPhysics() {
      VehicleWorld owner = VehicleWorld.find(this.level());
      if (owner != null) {
         owner.detachAuxiliary(this);
      }
   }
}
