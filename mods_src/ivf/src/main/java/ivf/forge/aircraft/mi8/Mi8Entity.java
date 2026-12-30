package ivf.forge.aircraft.mi8;

import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.damage.Charring;
import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.mi8.Mi8Airframe;
import ivf.aircraft.mi8.Mi8Definition;
import ivf.aircraft.mi8.Mi8Drive;
import ivf.aircraft.mi8.Mi8Flight;
import ivf.aircraft.mi8.Mi8Loadout;
import ivf.aircraft.mi8.Mi8Part;
import ivf.aircraft.mi8.Mi8Points;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.mi8.Mi8Variant;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.HeatSource;
import ivf.aircraft.weapons.TailpipeHit;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.AircraftInteraction;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.vehicle.DroneBlastWave;
import ivf.forge.vehicle.Paintable;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.VehiclePaints;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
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
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class Mi8Entity
   extends AircraftEntity
   implements ForgeAssemblyBinding.CullingTarget,
   ForgeAssemblyBinding.PickTarget,
   IEntityAdditionalSpawnData,
   Paintable,
   AircraftWeaponNetwork.Armed {
   public static final double SEATED_FEET = -0.67;
   public static final double EYE_ABOVE_SEAT = 0.95;
   public static final String PAINT_FAMILY = "mi8";
   private static final EntityDataAccessor<Byte> WRECK = SynchedEntityData.defineId(Mi8Entity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> DAMAGE = SynchedEntityData.defineId(Mi8Entity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> LIVERY = SynchedEntityData.defineId(Mi8Entity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> VARIANT = SynchedEntityData.defineId(Mi8Entity.class, EntityDataSerializers.BYTE);
   private Mi8Assembly assembly;
   private final UUID[] seats = new UUID[Mi8Network.CREW];
   private final Mi8Drive drive = new Mi8Drive();
   private double fuel = 2025.0;
   private Map<String, BodyState> saved = Map.of();
   private CompoundTag savedTag = new CompoundTag();
   private Quat savedRotation;
   private AABB culling;
   private Mi8Network.State shown;
   private final Mi8Damage damage = new Mi8Damage(this);
   private final Mi8Wreck wreck = new Mi8Wreck(this);
   private final Mi8Loadout loadout = new Mi8Loadout(Mi8Variant.AMT);
   private final Mi8Weapons weapons = new Mi8Weapons(this);
   private static final String ROOT = "/fuselage";

   public Mi8Entity(EntityType<? extends Mi8Entity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   public static Mi8Entity spawn(Level level, double x, double groundY, double z, float yaw) {
      return spawn(level, x, groundY, z, yaw, null);
   }

   public static Mi8Entity spawn(Level level, double x, double groundY, double z, float yaw, CompoundTag packed) {
      return spawn(level, x, groundY, z, yaw, packed, Mi8Variant.AMT);
   }

   public static Mi8Entity spawn(Level level, double x, double groundY, double z, float yaw, CompoundTag packed, Mi8Variant variant) {
      Mi8Entity e = (Mi8Entity)((EntityType)Mi8Registry.MI8.get()).create(level);
      if (e == null) {
         return null;
      } else {
         e.setPos(x, groundY - -0.1 + 0.02, z);
         e.setYRot(yaw);
         e.variant(variant);
         e.restorePacked(packed);
         level.addFreshEntity(e);
         e.assembly();
         return e;
      }
   }

   @Override
   protected List<String> packedVolatile() {
      return List.of("Physics", "Drive", "Stores");
   }

   @Override
   public String physicsId() {
      return "mi8/" + this.getUUID();
   }

   public Mi8Assembly assembly() {
      VehicleWorld owner = VehicleWorld.get(this.level());
      if (this.assembly == null || this.assembly.owner() != owner || !owner.hasAuxiliary(this)) {
         this.assembly = new Mi8Assembly(this, owner);
      }

      return this.assembly;
   }

   @Override
   public void heat(List<HeatSource> out) {
      Mi8Assembly a = this.assembly();
      Mi8Flight fm = a.flightModel();
      if (fm == null) {
         super.heat(out);
      } else {
         BodyState s = a.owner().physics().state(a.fuselage());

         for (int i = 0; i < 2; i++) {
            double ng = Math.max(0.0, Math.min(1.05, fm.model().engine(i).ng()));
            double side = i == 0 ? 1.0 : -1.0;
            out.add(
               new HeatSource(
                  s.worldPoint(i == 0 ? Mi8Points.EXHAUST_LEFT : Mi8Points.EXHAUST_RIGHT),
                  s.rotation().rotate(new Vec3(0.8 * side, -0.2, -0.55).normalized()),
                  this.damage.burning(i) ? 0.16 : 0.12 * ng * ng * ng,
                  2.0,
                  this.damage.burning(i) ? 1.0 : 0.3
               )
            );
         }

         out.add(HeatSource.glow(s.worldPoint(Mi8Points.GEARBOX), 0.04));
      }
   }

   @Override
   public AircraftDefinition definition() {
      return Mi8Definition.of(this.variant());
   }

   public Mi8Variant variant() {
      return Mi8Variant.of((Byte)this.entityData.get(VARIANT));
   }

   public void variant(Mi8Variant variant) {
      if (this.variant() != variant) {
         this.entityData.set(VARIANT, (byte)variant.ordinal());
      }

      List<Loadout.Slot> off = this.loadout.variant(variant);
      if (!this.level().isClientSide) {
         for (Loadout.Slot slot : off) {
            ItemStack item = StoreItem.stack(slot);
            this.spawnAtLocation(item);
         }
      }

      if (this.assembly != null) {
         this.assembly.variantChanged();
      }
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (VARIANT.equals(key) && this.level().isClientSide && this.loadout.variant() != this.variant()) {
         this.loadout.variant(this.variant());
         if (this.assembly != null) {
            this.assembly.variantChanged();
         }
      }
   }

   public Mi8Loadout loadout() {
      return this.loadout;
   }

   public Mi8Weapons weapons() {
      return this.weapons;
   }

   @Override
   public Loadout.Slot storeSlot(int station) {
      return station < this.loadout.stations() ? this.loadout.slot(station) : Loadout.Slot.EMPTY;
   }

   public void hang(int station, Loadout.Slot slot) {
      this.loadout.set(station, slot);
      this.assembly().storeChanged(station);
   }

   public Loadout.Slot unhang(int station) {
      Loadout.Slot old = this.loadout.clear(station);
      this.assembly().storeChanged(station);
      return old;
   }

   void spend(int station, int n) {
      Loadout.Slot s = this.loadout.slot(station);
      if (!s.empty()) {
         int left = Math.max(0, s.rounds() - n);
         this.loadout.set(station, left == 0 && s.type().dropsOnRelease() ? Loadout.Slot.EMPTY : new Loadout.Slot(s.type(), left, s.fuel()));
         this.assembly().storeChanged(station);
      }
   }

   @Override
   public void weaponInput(ServerPlayer player, AircraftWeaponNetwork.Input input) {
      this.weapons.input(player, input);
   }

   public Quat initialRotation() {
      return this.savedRotation != null ? this.savedRotation : Quat.axisAngle(Vec3.Y, -Math.toRadians(this.getYRot()));
   }

   public Mi8Drive drive() {
      return this.drive;
   }

   public Mi8Damage damage() {
      return this.damage;
   }

   public int damageFlags() {
      return (Integer)this.entityData.get(DAMAGE);
   }

   void damageFlags(int flags) {
      this.entityData.set(DAMAGE, flags);
   }

   @Override
   public void blast(Vec3 origin, double points, double radius, DamageSource source) {
      this.damage.explosion(origin, points, radius, source);
   }

   @Override
   public void round(Vec3 point, Vec3 velocity, ArmorBallistics.Projectile profile, float points, DamageSource source) {
      this.damage.round(point, velocity, profile, points, source);
   }

   @Override
   public double crewProjectileShare(Entity rider, ArmorBallistics.Projectile profile, double speed) {
      return this.damage.crewShare(this.crewStation(rider), profile, speed);
   }

   @Override
   public double crewBlastShare(Entity rider) {
      return this.damage.crewShare(this.crewStation(rider), null, 0.0);
   }

   @Override
   public void tailpipeBurst(Vec3 origin, RandomSource random, DamageSource source) {
      if (!this.level().isClientSide && !this.wrecked()) {
         BodyState root = this.assembly().owner().physics().state(this.assembly().fuselage());
         double left = origin.subtract(root.worldPoint(Mi8Points.EXHAUST_LEFT)).length();
         double right = origin.subtract(root.worldPoint(Mi8Points.EXHAUST_RIGHT)).length();
         if (random.nextDouble() < TailpipeHit.chance(Math.min(left, right))) {
            this.damage.engineHit(left <= right ? 0 : 1);
         }
      }
   }

   double fuel() {
      return this.assembly != null ? this.assembly.airframe().fuel() : this.fuel;
   }

   public Mi8Network.State shown() {
      return this.shown;
   }

   public double mass() {
      return this.assembly().airframe().totalMass();
   }

   @Override
   public String paintFamily() {
      return "mi8";
   }

   @Override
   public HumveeLivery livery() {
      int i = (Integer)this.entityData.get(LIVERY);
      HumveeLivery[] all = HumveeLivery.values();
      return i >= 0 && i < all.length ? all[i] : VehiclePaints.of("mi8").get(0).slot();
   }

   @Override
   public void setPaint(HumveeLivery paint) {
      this.entityData.set(LIVERY, VehiclePaints.resolve("mi8", paint).ordinal());
   }

   public String texture() {
      return VehiclePaints.paint("mi8", this.livery()).orElse(VehiclePaints.of("mi8").get(0)).texture();
   }

   @Override
   public LivingEntity crewMember(int station) {
      if (station >= 0 && station < this.seats.length && this.seats[station] != null) {
         for (Entity p : this.getPassengers()) {
            if (p.getUUID().equals(this.seats[station]) && p instanceof LivingEntity man) {
               return man;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public LivingEntity getControllingPassenger() {
      return this.crewMember(0);
   }

   protected boolean canAddPassenger(Entity p) {
      return this.getPassengers().size() < this.seats.length;
   }

   @Override
   public boolean mount(Player player) {
      for (int i = 0; i < this.seats.length; i++) {
         if (this.seatFree(i)) {
            return this.mount(player, i);
         }
      }

      return false;
   }

   public boolean mount(Player player, int station) {
      if (!this.level().isClientSide && station >= 0 && station < this.seats.length && this.seatFree(station) && !this.wrecked() && player.getVehicle() != this) {
         this.seats[station] = player.getUUID();
         if (!player.startRiding(this)) {
            this.seats[station] = null;
            return false;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   protected int canopyFor(int seat) {
      return seat >= 0 ? 0 : -1;
   }

   @Override
   protected void removePassenger(Entity passenger) {
      super.removePassenger(passenger);
      if (!this.level().isClientSide) {
         for (int i = 0; i < this.seats.length; i++) {
            if (passenger.getUUID().equals(this.seats[i])) {
               this.seats[i] = null;
            }
         }
      }
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.isRemoved()) {
         this.assembly();
         if (!this.level().isClientSide) {
            for (int i = 0; i < this.seats.length; i++) {
               if (this.seats[i] != null && this.crewMember(i) == null) {
                  this.seats[i] = null;
               }
            }

            this.wreck.tick();
            this.weapons.tick();
         }
      }
   }

   void receive(Mi8Network.State state) {
      this.shown = state;

      for (int i = 0; i < this.seats.length; i++) {
         this.seats[i] = state.crew(i);
      }

      this.drive.rotor(state.rotorRpm() / Mi8Drive.ROTOR_RPM);
      this.drive.flapping(state.flapLongitudinal(), state.flapLateral());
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

   public void structureFailed() {
      this.structureFailed("fuselage crushed");
   }

   public void structureFailed(String why) {
      if (!this.wrecked()) {
         this.wreck.destroy(why, false);
      }
   }

   public Mi8Wreck wreck() {
      return this.wreck;
   }

   public Su25Wreck.Stage wreckStage() {
      return Su25Wreck.Stage.of((Byte)this.entityData.get(WRECK));
   }

   void wreckStage(Su25Wreck.Stage stage) {
      this.entityData.set(WRECK, (byte)stage.ordinal());
   }

   public boolean wrecked() {
      return this.wreckStage().destroyed();
   }

   @Override
   protected boolean crashProtectionLost() {
      Mi8Airframe a = this.assembly().airframe();
      return this.wrecked() || a.integrity(Mi8Part.FUSELAGE).failed() || a.broken(Mi8Part.TAIL_BOOM);
   }

   @Override
   public boolean interactable() {
      return !this.wrecked();
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(WRECK, (byte)0);
      this.entityData.define(DAMAGE, 0);
      this.entityData.define(LIVERY, VehiclePaints.of("mi8").get(0).slot().ordinal());
      this.entityData.define(VARIANT, (byte)0);
   }

   @Override
   public boolean standsOnWheels() {
      Mi8Assembly a = this.assembly();
      BodyState root = a.owner().physics().state(a.fuselage());

      for (Vec3 wheel : new Vec3[]{Mi8Points.WHEEL_LEFT, Mi8Points.WHEEL_RIGHT, Mi8Points.WHEEL_NOSE}) {
         Vec3 p = root.worldPoint(new Vec3(wheel.x(), -0.1, wheel.z()));
         AABB box = new AABB(p.x() - 0.1, p.y() - 0.12, p.z() - 0.1, p.x() + 0.1, p.y() + 0.03, p.z() + 0.1);

         for (VoxelShape shape : this.level().getBlockCollisions(null, box)) {
            if (!shape.isEmpty()) {
               return true;
            }
         }
      }

      return false;
   }

   @Override
   public double groundSpeed() {
      Vec3 v = this.assembly().owner().physics().state(this.assembly().fuselage()).linearVelocity();
      return Math.hypot(v.x(), v.z());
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
      } else if (this.wrecked()) {
         player.displayClientMessage(Component.translatable("message.ivf_mi8.wreck"), true);
         return InteractionResult.FAIL;
      } else {
         InteractionResult stores = Mi8GroundStores.interact(this, player);
         if (stores != InteractionResult.PASS) {
            return stores;
         } else {
            InteractionResult framed = this.interactFrame(player);
            if (framed != null) {
               return framed;
            } else if (VehicleRegistry.isWrench(player.getMainHandItem())) {
               return InteractionResult.PASS;
            } else {
               AircraftHitboxes.Hit hit = AircraftInteraction.target(this, player);
               int want = this.seatFree(0) ? 0 : (hit != null && hit.region().kind() == HitboxSpec.Kind.SEAT ? hit.region().spec().index() : -1);
               boolean seated = want >= 0 ? this.mount(player, want) : this.mount(player);
               if (seated) {
                  int st = this.crewStation(player);
                  player.displayClientMessage(
                     Component.translatable(
                        "message.ivf_mi8.seat." + (st == 0 ? "commander" : (st == 1 ? "copilot" : (st == 2 ? "engineer" : "troop"))), new Object[]{st - 3 + 1}
                     ),
                     true
                  );
                  return InteractionResult.CONSUME;
               } else {
                  player.displayClientMessage(Component.translatable("message.ivf.seat_taken"), true);
                  return InteractionResult.FAIL;
               }
            }
         }
      }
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
      if (!this.level().isClientSide && !this.isRemoved()) {
         if (!(source.getEntity() instanceof Player player && source.getDirectEntity() == player && player.isShiftKeyDown() && VehicleRegistry.isWrench(player.getMainHandItem()))) {
            return this.damage.hurt(source, DroneBlastWave.aircraft(this, source, amount, 300.0));
         } else if (!this.getPassengers().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ivf.pickup_occupied"), true);
            return false;
         } else if (this.wrecked()) {
            this.discard();
            return true;
         } else {
            for (int i = 0; i < this.loadout.stations(); i++) {
               Loadout.Slot slot = this.loadout.slot(i);
               if (!slot.empty()) {
                  ItemStack store = StoreItem.stack(slot);
                  if (!player.getInventory().add(store)) {
                     player.drop(store, false);
                  }
               }
            }

            ItemStack item = new ItemStack(
               this.variant() == Mi8Variant.AMTSH ? (ItemLike)Mi8Registry.MI8AMTSH_ITEM.get() : (ItemLike)Mi8Registry.MI8_ITEM.get()
            );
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

   @Override
   protected void animationChanged(AnimatedObject object, boolean open) {
      if (this.level() instanceof ServerLevel server) {
         boolean var7 = object.object().startsWith("zaddoor");
         Vec3 at = object.object().equals("door2")
            ? new Vec3(-Mi8Points.DOOR.x(), Mi8Points.DOOR.y(), Mi8Points.DOOR.z())
            : (var7 ? object.pivot() : Mi8Points.DOOR);
         BodyState root = this.assembly().owner().physics().state(this.assembly().fuselage());
         VehicleAudioNetwork.emit(
            server,
            var7
               ? (open ? VehicleAcoustics.Kind.MI8_RAMP_OPEN : VehicleAcoustics.Kind.MI8_RAMP_CLOSE)
               : (open ? VehicleAcoustics.Kind.MI8_DOOR_OPEN : VehicleAcoustics.Kind.MI8_DOOR_CLOSE),
            root.worldPoint(at),
            0.96F + server.random.nextFloat() * 0.08F
         );
      }
   }

   public boolean shouldRiderSit() {
      return true;
   }

   public void positionPassengers() {
      for (Entity p : this.getPassengers()) {
         this.positionRider(p);
      }
   }

   public Vec3 seatPoint(BodyState fuselage, int station) {
      return fuselage.worldPoint(Mi8Definition.INSTANCE.crew().get(station).seat());
   }

   protected void positionRider(Entity passenger, MoveFunction move) {
      int station = this.crewStation(passenger);
      if (station >= 0) {
         BodyState root = this.assembly().owner().physics().state(this.assembly().fuselage());
         Vec3 foot = this.seatPoint(root, station).add(root.rotation().rotate(new Vec3(0.0, -0.67, 0.0)));
         move.accept(passenger, foot.x(), foot.y(), foot.z());
         passenger.fallDistance = 0.0F;
      }
   }

   public net.minecraft.world.phys.Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      BodyState root = this.assembly().owner().physics().state(this.assembly().fuselage());

      for (Vec3 local : new Vec3[]{new Vec3(2.6, 0.2, 2.2), new Vec3(0.0, 0.2, -8.2), new Vec3(-2.6, 0.2, 1.0), new Vec3(0.0, 0.2, 8.0)}) {
         Vec3 p = root.worldPoint(local);
         AABB box = passenger.getBoundingBox().move(p.x() - passenger.getX(), p.y() - passenger.getY(), p.z() - passenger.getZ());
         if (this.level().noCollision(passenger, box)) {
            return new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z());
         }
      }

      return new net.minecraft.world.phys.Vec3(this.getX(), this.getY() + 7.0, this.getZ());
   }

   @Override
   public AABB ivfPickBox(AABB box, BodyState r) {
      if (this.variant() != Mi8Variant.AMTSH) {
         return box;
      } else {
         for (double x : new double[]{-4.45, 4.45}) {
            for (double y : new double[]{0.55, 3.4}) {
               for (double z : new double[]{-1.8, 0.75}) {
                  Vec3 p = r.worldPoint(new Vec3(x, y, z));
                  box = box.minmax(new AABB(p.x(), p.y(), p.z(), p.x(), p.y(), p.z()));
               }
            }
         }

         return box;
      }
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
      Mi8Network.encodeState(this.assembly().packet(List.of()), b);
   }

   public void readSpawnData(FriendlyByteBuf b) {
      this.assembly().receive(Mi8Network.decodeState(b));
   }

   void remember(Map<String, BodyState> poses) {
      this.saved = Map.copyOf(poses);
      BodyState root = this.saved.get(this.physicsId() + "/fuselage");
      if (root != null) {
         this.savedRotation = root.rotation();
      }

      if (this.assembly != null) {
         this.fuel = this.assembly.airframe().fuel();
      }
   }

   void restorePhysics(PhysicsWorld world, List<BodyHandle> bodies, BodyHandle root) {
      if (this.saved.isEmpty() && this.savedTag.contains("/fuselage", 10)) {
         CompoundTag t = this.savedTag.getCompound("/fuselage");
         Vec3 p = vec(t, "p");
         Quat q = quat(t);
         Vec3 center = p.add(q.rotate(world.definition(root).mass().center()));
         this.saved = Map.of(root.id(), new BodyState(p, q, center, vec(t, "v"), vec(t, "w"), t.getBoolean("active")));
      }

      BodyState old = this.saved.get(root.id());
      if (old != null) {
         BodyState base = world.state(root);
         Quat rotation = old.rotation().multiply(base.rotation().conjugate());

         for (BodyHandle b : bodies) {
            BodyState s = world.state(b);
            Vec3 p = old.position().add(rotation.rotate(s.position().subtract(base.position())));
            Quat q = rotation.multiply(s.rotation());
            Vec3 center = p.add(q.rotate(world.definition(b).mass().center()));
            Vec3 v = old.linearVelocity().add(old.angularVelocity().cross(center.subtract(old.centerOfMass())));
            world.restoreLoosePose(b, new BodyState(p, q, center, v, old.angularVelocity(), true));
         }
      }
   }

   @Override
   protected AirframeContacts structuralContacts() {
      return this.assembly != null && this.assembly.owner() == VehicleWorld.find(this.level()) && !this.assembly.owner().physics().faulted()
         ? this.assembly.airframe().contacts()
         : null;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      this.saveStructure(tag);
      if (this.assembly != null) {
         Map<String, BodyState> poses = this.assembly.owner().posesToSave(this, this.assembly.bodies());
         if (poses != null) {
            this.remember(poses);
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
      tag.putDouble("Fuel", this.fuel());
      ListTag d = new ListTag();

      for (double v : this.drive.save()) {
         d.add(DoubleTag.valueOf(v));
      }

      tag.put("Drive", d);
      this.wreck.save(tag);
      tag.put("CombatDamage", this.damage.save());
      tag.putString("Paint", this.livery().id());
      tag.putString("Variant", this.variant().id);
      this.weapons.save(tag);
      ListTag stores = new ListTag();

      for (int i = 0; i < Mi8Loadout.SLOTS; i++) {
         Loadout.Slot slot = this.loadout.slot(i);
         CompoundTag t = new CompoundTag();
         if (!slot.empty()) {
            t.putString("id", slot.type().id());
            t.putInt("rounds", slot.rounds());
         }

         stores.add(t);
      }

      tag.put("Stores", stores);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.loadStructure(tag);
      this.damage.load(tag.getCompound("CombatDamage"));
      this.savedTag = tag.getCompound("Physics");
      if (this.savedTag.contains("/fuselage")) {
         this.savedRotation = quat(this.savedTag.getCompound("/fuselage"));
      }

      if (tag.contains("Fuel", 6)) {
         this.fuel = Math.max(0.0, Math.min(2025.0, tag.getDouble("Fuel")));
      }

      if (tag.contains("Drive", 9)) {
         ListTag d = tag.getList("Drive", 6);
         double[] v = new double[d.size()];

         for (int i = 0; i < v.length; i++) {
            v[i] = d.getDouble(i);
         }

         this.drive.load(v);
      }

      if (tag.contains("Paint", 8)) {
         VehiclePaints.paint("mi8", tag.getString("Paint")).ifPresent(p -> this.setPaint(p.slot()));
      }

      this.wreck.load(tag);
      if (tag.contains("Variant", 8)) {
         this.variant(Mi8Variant.byId(tag.getString("Variant")));
      }

      this.weapons.load(tag);
      ListTag stores = tag.getList("Stores", 10);

      for (int i = 0; i < Math.min(Mi8Loadout.SLOTS, stores.size()); i++) {
         CompoundTag t = stores.getCompound(i);
         StoreType type = t.contains("id") ? Mi8Stores.byId(t.getString("id")) : null;
         if (type != null && this.loadout.accepts(i, type)) {
            this.loadout.set(i, new Loadout.Slot(type, Math.max(0, Math.min(type.rounds(), t.getInt("rounds"))), 0.0));
            if (this.assembly != null) {
               this.assembly.storeChanged(i);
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
