package ivf.forge.aircraft.f16;

import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.damage.Charring;
import ivf.aircraft.f16.F110;
import ivf.aircraft.f16.F16Aircraft;
import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.f16.F16Controls;
import ivf.aircraft.f16.F16Definition;
import ivf.aircraft.f16.F16Heat;
import ivf.aircraft.f16.F16Loadout;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.HeatSource;
import ivf.aircraft.weapons.TailpipeHit;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.world.PhysicsWorld;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class F16Entity extends AircraftEntity implements ForgeAssemblyBinding.CullingTarget, IEntityAdditionalSpawnData, AircraftWeaponNetwork.Armed {
   public static final double SEATED_FEET = -0.67;
   public static final int PILOT = 0;
   private F16Assembly assembly;
   private F16Controls controls = F16Controls.PARKED;
   private UUID pilot;
   private long lastInput;
   private long sequence = -1L;
   private boolean released = true;
   private boolean unconscious;
   private Map<String, BodyState> saved = Map.of();
   private CompoundTag savedTag = new CompoundTag();
   private Quat savedRotation;
   private AABB culling;
   private double savedRpm;
   private double fuel = 3175.0;
   private F16Network.State shown;
   private final F16Wreck wreck = new F16Wreck(this);
   private final F16Loadout loadout = F16Loadout.standard();
   private final F16Weapons weapons = new F16Weapons(this);
   private int savedGun = 511;
   public static Consumer<F16Entity> openLoadout = e -> {};
   private final F16Ejection ejectionSequence = new F16Ejection(this);
   private static final EntityDataAccessor<Byte> WRECK = SynchedEntityData.defineId(F16Entity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Byte> EJECTION = SynchedEntityData.defineId(F16Entity.class, EntityDataSerializers.BYTE);
   private final F16Damage damage = new F16Damage(this);
   private static final EntityDataAccessor<Integer> DAMAGE = SynchedEntityData.defineId(F16Entity.class, EntityDataSerializers.INT);
   private static final String ROOT = "/fuselage";

   public F16Damage damage() {
      return this.damage;
   }

   public int damageFlags() {
      return (Integer)this.entityData.get(DAMAGE);
   }

   void damageFlags(int flags) {
      if ((Integer)this.entityData.get(DAMAGE) != flags) {
         this.entityData.set(DAMAGE, flags);
      }
   }

   public F16Entity(EntityType<? extends F16Entity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   public static F16Entity spawn(Level level, double x, double groundY, double z, float yaw) {
      return spawn(level, x, groundY, z, yaw, null);
   }

   public static F16Entity spawn(Level level, double x, double groundY, double z, float yaw, CompoundTag packed) {
      F16Entity e = (F16Entity)((EntityType)F16Registry.F16.get()).create(level);
      if (e == null) {
         return null;
      } else {
         e.setPos(x, groundY + F16Aircraft.groundHeight() + 0.02, z);
         e.setYRot(yaw);
         e.restorePacked(packed);
         level.addFreshEntity(e);
         e.assembly();
         return e;
      }
   }

   @Override
   protected List<String> packedVolatile() {
      return List.of("Physics", "Engine", "Rpm");
   }

   @Override
   public String physicsId() {
      return "f16/" + this.getUUID();
   }

   public F16Assembly assembly() {
      VehicleWorld owner = VehicleWorld.get(this.level());
      if (this.assembly == null || this.assembly.owner() != owner || !owner.hasAuxiliary(this)) {
         this.assembly = new F16Assembly(this, owner);
      }

      return this.assembly;
   }

   public Quat initialRotation() {
      return this.savedRotation != null ? this.savedRotation : F16Aircraft.groundAttitude(-Math.toRadians(this.getYRot()));
   }

   double savedRpm() {
      return this.savedRpm;
   }

   public double fuel() {
      return this.assembly != null && !this.level().isClientSide ? this.assembly.aircraft().fuel() : this.fuel;
   }

   void fuelBurnt() {
      this.fuel = 0.0;
      if (this.assembly != null && !this.level().isClientSide) {
         this.assembly.aircraft().setFuel(0.0);
      }
   }

   public F16Controls controls() {
      if (!this.level().isClientSide && !this.released && (this.pilot == null || this.level().getGameTime() - this.lastInput > 10L)) {
         F16Controls c = this.controls;
         boolean gone = this.ejection() >= 2;
         this.controls = new F16Controls(
            0.0,
            0.0,
            0.0,
            gone ? c.throttle() : 0.0,
            gone ? c.afterburner() : 0.0,
            c.engineOn(),
            c.speedbrake(),
            c.gearDown(),
            gone ? 0.0 : 1.0,
            false,
            c.pitchTrim(),
            c.rollTrim(),
            c.altFlaps()
         );
         this.released = true;
      }

      F16Controls c = this.controls;
      boolean dead = this.wreckStage().destroyed();
      if (!this.level().isClientSide && (this.unconscious || dead)) {
         c = new F16Controls(
            this.unconscious ? 0.0 : c.stickPitch(),
            this.unconscious ? 0.0 : c.stickRoll(),
            this.unconscious ? 0.0 : c.pedals(),
            dead ? 0.0 : c.throttle(),
            dead ? 0.0 : c.afterburner(),
            c.engineOn() && !dead,
            c.speedbrake(),
            c.gearDown(),
            this.unconscious ? 0.0 : c.wheelBrakes(),
            c.nwsEngaged() && !this.unconscious,
            c.pitchTrim(),
            c.rollTrim(),
            c.altFlaps()
         );
      }

      return c;
   }

   void engineDead() {
      F16Controls c = this.controls;
      this.controls = new F16Controls(
         c.stickPitch(),
         c.stickRoll(),
         c.pedals(),
         0.0,
         0.0,
         false,
         c.speedbrake(),
         c.gearDown(),
         c.wheelBrakes(),
         c.nwsEngaged(),
         c.pitchTrim(),
         c.rollTrim(),
         c.altFlaps()
      );
   }

   void militaryPower() {
      F16Controls c = this.controls;
      this.controls = new F16Controls(
         c.stickPitch(), c.stickRoll(), c.pedals(), 1.0, 0.0, true, c.speedbrake(), c.gearDown(), 0.0, false, c.pitchTrim(), c.rollTrim(), c.altFlaps()
      );
   }

   public void preflightFuel(boolean open) {
      if (open != this.controls.engineOn()) {
         F16Controls c = this.controls;
         this.controls = new F16Controls(
            c.stickPitch(),
            c.stickRoll(),
            c.pedals(),
            c.throttle(),
            c.afterburner(),
            open,
            c.speedbrake(),
            c.gearDown(),
            c.wheelBrakes(),
            c.nwsEngaged(),
            c.pitchTrim(),
            c.rollTrim(),
            c.altFlaps()
         );
      }
   }

   void engineRunning() {
      F16Controls c = this.controls;
      this.controls = new F16Controls(
         c.stickPitch(),
         c.stickRoll(),
         c.pedals(),
         c.throttle(),
         c.afterburner(),
         true,
         c.speedbrake(),
         c.gearDown(),
         c.wheelBrakes(),
         c.nwsEngaged(),
         c.pitchTrim(),
         c.rollTrim(),
         c.altFlaps()
      );
   }

   public F16Wreck wreck() {
      return this.wreck;
   }

   public Su25Wreck.Stage wreckStage() {
      return Su25Wreck.Stage.of((Byte)this.entityData.get(WRECK));
   }

   void wreckStage(Su25Wreck.Stage stage) {
      this.entityData.set(WRECK, (byte)stage.ordinal());
   }

   @Override
   protected Charring.Heat wreckHeat() {
      return this.wreckStage().heat();
   }

   @Override
   public VehiclePoseBuffer timeline() {
      return this.assembly().timeline();
   }

   public int ejection() {
      return (Byte)this.entityData.get(EJECTION);
   }

   void ejection(int stage) {
      this.entityData.set(EJECTION, (byte)Math.max(this.ejection(), stage));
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
   protected void crashed(String reason, boolean disintegrates) {
      this.wreck.destroy(reason, disintegrates);
   }

   @Override
   protected boolean crashProtectionLost() {
      return this.wreckStage().destroyed();
   }

   public UUID pilotId() {
      return this.pilot;
   }

   public F16Network.State shown() {
      return this.shown;
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(WRECK, (byte)0);
      this.entityData.define(EJECTION, (byte)0);
      this.entityData.define(DAMAGE, 0);
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.isRemoved()) {
         this.assembly();
         if (!this.level().isClientSide) {
            if (this.pilot != null && this.getPassengers().stream().noneMatch(p -> p.getUUID().equals(this.pilot)) && this.ejection() < 2) {
               this.pilot = null;
            }

            this.wreck.tick();
            this.damage.tick();
            this.ejectionSequence.tick();
            this.weapons.tick();
         }

         if (!this.isRemoved()) {
            Preflight.tick(this);
         }
      }
   }

   public void control(Player player, F16Network.Controls input) {
      if (player.getVehicle() == this && player.getUUID().equals(this.pilot) && input.sequence() > this.sequence) {
         this.sequence = input.sequence();
         this.lastInput = this.level().getGameTime();
         this.released = false;
         boolean engine = this.controls.engineOn() ^ input.engine() && !this.wreckStage().destroyed();
         this.controls = new F16Controls(
            input.stickPitch(),
            input.stickRoll(),
            input.pedals(),
            input.throttle(),
            input.afterburner(),
            engine,
            input.speedbrake(),
            input.gearDown(),
            input.brakes(),
            input.nws(),
            input.pitchTrim(),
            input.rollTrim(),
            input.altFlaps()
         );
         if (input.eject() && this.canActFromSeat(player)) {
            this.ejectionSequence.pull(player);
         }
      }
   }

   void receive(F16Network.State state) {
      this.shown = state;
      this.pilot = state.pilot();
   }

   public LivingEntity getControllingPassenger() {
      for (Entity p : this.getPassengers()) {
         if (p.getUUID().equals(this.pilot) && p instanceof LivingEntity man) {
            return man;
         }
      }

      return null;
   }

   protected boolean canAddPassenger(Entity p) {
      return this.getPassengers().isEmpty();
   }

   @Override
   public boolean mount(Player player) {
      if (!this.level().isClientSide && this.getPassengers().isEmpty() && this.ejection() < 2) {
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

   public InteractionResult interactAt(Player player, Vec3 hit, InteractionHand hand) {
      return this.interact(player, hand);
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else {
         boolean screen = player.isShiftKeyDown()
            && (player.getMainHandItem().isEmpty() || VehicleRegistry.isWrench(player.getMainHandItem()))
            && player.getVehicle() != this
            && !this.wreckStage().destroyed();
         if (this.level().isClientSide) {
            if (screen) {
               openLoadout.accept(this);
            }

            return InteractionResult.SUCCESS;
         } else if (player.getVehicle() == this) {
            return InteractionResult.PASS;
         } else if (screen) {
            return InteractionResult.CONSUME;
         } else if (this.wreckStage().destroyed()) {
            player.displayClientMessage(Component.translatable("message.ivf_f16.wreck"), true);
            return InteractionResult.FAIL;
         } else {
            InteractionResult preflight = Preflight.interact(this, player);
            if (preflight != null) {
               return preflight;
            } else {
               InteractionResult stores = F16GroundStores.interact(this, player);
               if (stores != InteractionResult.PASS) {
                  return stores;
               } else {
                  InteractionResult framed = this.interactFrame(player);
                  if (framed != null) {
                     return framed;
                  } else if (this.mount(player)) {
                     return InteractionResult.CONSUME;
                  } else {
                     player.displayClientMessage(Component.translatable(this.ejection() >= 2 ? "message.ivf_f16.seat_fired" : "message.ivf.seat_taken"), true);
                     return InteractionResult.FAIL;
                  }
               }
            }
         }
      }
   }

   @Override
   public boolean standsOnWheels() {
      return this.assembly().gear().weightOnWheels();
   }

   public F16Loadout loadout() {
      return this.loadout;
   }

   public F16Weapons weapons() {
      return this.weapons;
   }

   int savedGunRounds() {
      return this.savedGun;
   }

   public double baseMass() {
      return this.assembly().aircraft().totalMass() - this.loadout.storesMass();
   }

   public void hang(int station, Loadout.Slot slot) {
      this.assembly().aircraft().rack().hang(station, slot);
   }

   public Loadout.Slot unhang(int station) {
      return this.assembly().aircraft().rack().unload(station);
   }

   @Override
   public void weaponInput(ServerPlayer player, AircraftWeaponNetwork.Input input) {
      this.weapons.input(player, input);
   }

   @Override
   public double groundSpeed() {
      ivf.physics.math.Vec3 v = this.assembly().fuselagePose().linearVelocity();
      return Math.hypot(v.x(), v.z());
   }

   @Override
   public AircraftDefinition definition() {
      return F16Definition.INSTANCE;
   }

   @Override
   protected void animationChanged(AnimatedObject object, boolean open) {
      if (this.level() instanceof ServerLevel server) {
         F16Sounds.canopy(server, this.assembly().fuselagePose().worldPoint(object.pivot()), open);
      }
   }

   @Override
   public boolean interactable() {
      return !this.wreckStage().destroyed();
   }

   @Override
   public ivf.physics.math.Vec3 trackPoint() {
      return this.assembly().fuselagePose().centerOfMass();
   }

   @Override
   public ivf.physics.math.Vec3 trackVelocity() {
      return this.assembly().fuselagePose().linearVelocity();
   }

   @Override
   public void heat(List<HeatSource> out) {
      F16Airframe a = this.assembly().aircraft().airframe();
      Quat q = this.assembly().fuselagePose().rotation();
      F110 engine = a.engine();

      for (HeatSource h : F16Heat.sources(engine.spool(), engine.afterburner(), engine.running(), a.mach(), this.weapons.gunHeat(), this.wreckStage().fire())) {
         out.add(new HeatSource(a.toWorld(h.position()), h.axis() == null ? null : q.rotate(h.axis()), h.intensity(), h.sharpness(), h.floor()));
      }
   }

   @Override
   public void blast(ivf.physics.math.Vec3 origin, double points, double radius, DamageSource source) {
      this.damage.explosion(origin, (float)points, radius, source);
   }

   @Override
   public void round(ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 velocity, ArmorBallistics.Projectile profile, float points, DamageSource source) {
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
   public void tailpipeBurst(ivf.physics.math.Vec3 origin, RandomSource random, DamageSource source) {
      if (!this.level().isClientSide && !this.wreckStage().destroyed()) {
         double d = origin.subtract(this.assembly().aircraft().airframe().toWorld(F16Points.NOZZLE_EXIT)).length();
         double chance = TailpipeHit.chance(d);
         boolean taken = random.nextDouble() < chance;
         F16Assembly.LOG
            .info(
               "F16 {} infrared missile burst {} m from the nozzle: engine taken with a chance of {}: {}",
               new Object[]{this.physicsId(), Math.round(d * 10.0) / 10.0, Math.round(chance * 100.0) / 100.0, taken}
            );
         if (taken) {
            this.damage.engineHit(source);
         }
      }
   }

   @Override
   protected AirframeContacts structuralContacts() {
      return this.assembly != null && this.assembly.owner() == VehicleWorld.find(this.level()) && !this.assembly.owner().physics().faulted()
         ? this.assembly.aircraft().airframe().contacts()
         : null;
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
            Entity direct = source.getDirectEntity();
            return !source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.IS_PROJECTILE) && (direct == null || direct == source.getEntity())
               ? false
               : this.damage.hurt(source, amount);
         } else if (!this.getPassengers().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ivf.pickup_occupied"), true);
            return false;
         } else if (this.wreckStage().destroyed()) {
            this.discard();
            return true;
         } else {
            ItemStack item = new ItemStack((ItemLike)F16Registry.F16_ITEM.get());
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
      if (passenger.getUUID().equals(this.pilot) && this.ejection() < 2) {
         this.pilot = null;
      }
   }

   public void positionPassengers() {
      for (Entity p : this.getPassengers()) {
         this.positionRider(p);
      }
   }

   protected void positionRider(Entity passenger, MoveFunction move) {
      if (passenger.getUUID().equals(this.pilot) || this.level().isClientSide) {
         BodyState root = this.assembly().fuselagePose();
         ivf.physics.math.Vec3 foot = root.worldPoint(F16Points.SEAT).add(root.rotation().rotate(new ivf.physics.math.Vec3(0.0, -0.67, 0.0)));
         move.accept(passenger, foot.x(), foot.y(), foot.z());
         passenger.fallDistance = 0.0F;
      }
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      BodyState root = this.assembly().fuselagePose();

      for (ivf.physics.math.Vec3 local : new ivf.physics.math.Vec3[]{
         new ivf.physics.math.Vec3(2.0, -1.0, 6.0), new ivf.physics.math.Vec3(-2.0, -1.0, 6.0), new ivf.physics.math.Vec3(0.0, -1.0, 11.5)
      }) {
         ivf.physics.math.Vec3 p = root.worldPoint(local);
         AABB box = passenger.getBoundingBox().move(p.x() - passenger.getX(), p.y() - passenger.getY(), p.z() - passenger.getZ());
         if (this.level().noCollision(passenger, box)) {
            return new Vec3(p.x(), p.y(), p.z());
         }
      }

      return new Vec3(this.getX(), this.getY() + 5.0, this.getZ());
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
      F16Network.encodeState(this.assembly().packet(List.of()), b);
   }

   public void readSpawnData(FriendlyByteBuf b) {
      this.assembly().receive(F16Network.decodeState(b));
   }

   void remember(Map<String, BodyState> poses, F16Aircraft aircraft) {
      this.saved = Map.copyOf(poses);
      BodyState root = this.saved.get(this.physicsId() + "/fuselage");
      if (root != null) {
         this.savedRotation = root.rotation();
      }

      if (aircraft != null && !this.level().isClientSide) {
         this.savedRpm = aircraft.airframe().engine().spool();
         this.fuel = aircraft.fuel();
         this.savedGun = aircraft.gunRounds();
      }
   }

   void restorePhysics(PhysicsWorld world, List<BodyHandle> bodies, BodyHandle root) {
      BodyState old = this.saved.get(root.id());
      if (old == null && this.savedTag.contains("/fuselage")) {
         CompoundTag t = this.savedTag.getCompound("/fuselage");
         ivf.physics.math.Vec3 p = vec(t, "p");
         Quat q = quat(t);
         old = new BodyState(p, q, p.add(q.rotate(world.definition(root).mass().center())), vec(t, "v"), vec(t, "w"), true);
      }

      if (old != null) {
         BodyState base = world.state(root);
         Quat rotation = old.rotation().multiply(base.rotation().conjugate());

         for (BodyHandle b : bodies) {
            BodyState s = world.state(b);
            ivf.physics.math.Vec3 p = old.position().add(rotation.rotate(s.position().subtract(base.position())));
            Quat q = rotation.multiply(s.rotation());
            ivf.physics.math.Vec3 center = p.add(q.rotate(world.definition(b).mass().center()));
            ivf.physics.math.Vec3 v = old.linearVelocity().add(old.angularVelocity().cross(center.subtract(old.centerOfMass())));
            world.restoreLoosePose(b, new BodyState(p, q, center, v, old.angularVelocity(), true));
         }
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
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
         poses.put("/fuselage", p);
      } else if (this.savedTag.contains("/fuselage")) {
         poses = this.savedTag.copy();
      }

      tag.put("Physics", poses);
      tag.putBoolean("Engine", this.controls.engineOn());
      tag.putDouble("Rpm", this.savedRpm);
      tag.putDouble("Fuel", this.fuel);
      tag.putByte("Ejection", (byte)this.ejection());
      this.wreck.save(tag);
      this.damage.save(tag);
      this.saveStructure(tag);
      ListTag stores = new ListTag();

      for (int i = 0; i < 9; i++) {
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
      if (this.assembly != null && !this.level().isClientSide && this.assembly.owner() == VehicleWorld.find(this.level())) {
         this.savedGun = this.assembly.aircraft().gunRounds();
      }

      this.weapons.save(tag);
      tag.getCompound("Weapons").putInt("Gun", this.savedGun);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.savedTag = tag.getCompound("Physics");
      if (this.savedTag.contains("/fuselage")) {
         this.savedRotation = quat(this.savedTag.getCompound("/fuselage"));
      }

      this.ejection(tag.getByte("Ejection"));
      this.wreck.load(tag);
      this.damage.load(tag);
      this.loadStructure(tag);
      if (tag.contains("Stores", 9)) {
         ListTag stores = tag.getList("Stores", 10);

         for (int i = 0; i < 9; i++) {
            this.loadout.clear(i);
            if (i < stores.size()) {
               CompoundTag t = stores.getCompound(i);
               StoreType type = F16Stores.byId(t.getString("id"));
               if (type != null && F16Loadout.accepts(i, type)) {
                  Loadout.Slot full = Loadout.Slot.full(type);
                  this.loadout
                     .set(
                        i,
                        new Loadout.Slot(
                           type, Math.max(0, Math.min(type.rounds(), t.getInt("rounds"))), Math.max(0.0, Math.min(full.fuel(), t.getDouble("fuel")))
                        )
                     );
               }
            }
         }
      }

      this.savedGun = F16Weapons.savedGun(tag);
      this.weapons.load(tag);
      this.controls = new F16Controls(
         0.0, 0.0, 0.0, 0.0, 0.0, tag.getBoolean("Engine") && !this.wreckStage().destroyed(), 0.0, true, 1.0, false, 0.0, 0.0, false
      );
      if (tag.contains("Rpm", 6)) {
         this.savedRpm = tag.getDouble("Rpm");
      }

      if (tag.contains("Fuel", 6)) {
         this.fuel = Math.max(0.0, Math.min(3175.0, tag.getDouble("Fuel")));
      }
   }

   private static void put(CompoundTag tag, String key, ivf.physics.math.Vec3 v) {
      tag.putDouble(key + "x", v.x());
      tag.putDouble(key + "y", v.y());
      tag.putDouble(key + "z", v.z());
   }

   private static ivf.physics.math.Vec3 vec(CompoundTag tag, String key) {
      return new ivf.physics.math.Vec3(tag.getDouble(key + "x"), tag.getDouble(key + "y"), tag.getDouble(key + "z"));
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
