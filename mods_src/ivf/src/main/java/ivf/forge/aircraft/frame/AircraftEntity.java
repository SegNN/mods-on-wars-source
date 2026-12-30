package ivf.forge.aircraft.frame;

import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.damage.Charring;
import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.frame.AnimationState;
import ivf.aircraft.frame.CanopyRule;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.weapons.HeatSource;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.airfield.AircraftAirfield;
import ivf.forge.aircraft.loadout.LoadoutHost;
import ivf.forge.vehicle.VehicleReconnect;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public abstract class AircraftEntity extends Entity {
   private AircraftWarnings warnings;
   private double[] structuralMemory = new double[0];
   public static final String PACKED_TAG = "IvfPacked";
   private static final String CANOPY_KEY = "IvfCanopyCrew";
   private static final String GONE_KEY = "IvfObjectsGone";
   private static final EntityDataAccessor<Integer>[] CREW = new EntityDataAccessor[12];
   private static final int LEVELS = 4095;
   private static final int GLOC_BIT = 16777216;
   private AnimationState animations;
   private CanopyRule[] canopies;
   private boolean loaded;
   private AircraftCrew crew;
   private long frameTicks;
   private static final EntityDataAccessor<Integer> WRECK_LOOK;
   private double soot;
   private boolean oldSave;
   private int lostPieces;
   private AircraftBreakup breakup;

   public final AircraftWarnings warnings() {
      if (this.warnings == null) {
         this.warnings = new AircraftWarnings(this);
      }

      return this.warnings;
   }

   protected AirframeContacts structuralContacts() {
      return null;
   }

   public final void restoreStructure(AirframeContacts contacts) {
      contacts.restore(this.structuralMemory);
   }

   public final void rememberStructure(AirframeContacts contacts) {
      if (!this.level().isClientSide) {
         this.structuralMemory = contacts.save();
      }
   }

   public final CompoundTag packedState() {
      CompoundTag tag = new CompoundTag();
      this.addAdditionalSaveData(tag);

      for (String key : this.packedVolatile()) {
         tag.remove(key);
      }

      tag.remove("Wreckage");
      if (this.getPersistentData().contains("IvfObjectsGone")) {
         tag.putInt("IvfObjectsGone", this.getPersistentData().getInt("IvfObjectsGone"));
      }

      return tag;
   }

   public final void restorePacked(CompoundTag tag) {
      if (tag != null && !tag.isEmpty()) {
         CompoundTag kept = tag.copy();

         for (String key : this.packedVolatile()) {
            kept.remove(key);
         }

         this.readAdditionalSaveData(kept);
         if (kept.contains("IvfObjectsGone")) {
            this.getPersistentData().putInt("IvfObjectsGone", kept.getInt("IvfObjectsGone"));
         }
      }
   }

   protected List<String> packedVolatile() {
      return List.of("Physics");
   }

   protected final void saveStructure(CompoundTag tag) {
      AirframeContacts c = this.structuralContacts();
      if (c != null) {
         this.structuralMemory = c.save();
      }

      ListTag values = new ListTag();

      for (double v : this.structuralMemory) {
         values.add(DoubleTag.valueOf(v));
      }

      tag.put("StructuralIntegrity", values);
      tag.putDouble("Soot", this.soot);
      if (this.lostPieces != 0) {
         tag.putInt("LostPieces", this.lostPieces);
      }

      if (this.breakup != null) {
         this.breakup.save(tag);
      }
   }

   protected final void loadStructure(CompoundTag tag) {
      this.oldSave = !tag.contains("Soot");
      this.soot = Math.max(0.0, Math.min(1.0, tag.getDouble("Soot")));
      this.lostPieces = tag.getInt("LostPieces") & 268435455;
      this.look();
      if (tag.contains("Wreckage")) {
         this.breakup().load(tag);
      }

      ListTag values = tag.getList("StructuralIntegrity", 6);
      if (values.size() <= 96) {
         this.structuralMemory = new double[values.size()];

         for (int n = 0; n < values.size(); n++) {
            this.structuralMemory[n] = values.getDouble(n);
         }
      }
   }

   protected AircraftEntity(EntityType<? extends AircraftEntity> type, Level level) {
      super(type, level);
   }

   public final AircraftBreakup breakup() {
      if (this.breakup == null) {
         this.breakup = new AircraftBreakup(this);
      }

      return this.breakup;
   }

   public final int soot() {
      return (Integer)this.entityData.get(WRECK_LOOK) & 15;
   }

   public final int lost() {
      return (Integer)this.entityData.get(WRECK_LOOK) >> 4;
   }

   public final boolean lost(Su25Debris.Kind kind) {
      return (this.lost() & kind.bit()) != 0;
   }

   final void lose(int bits) {
      this.lostPieces |= bits;
      this.look();
   }

   private void look() {
      int v = Charring.level(this.soot) | this.lostPieces << 4;
      if ((Integer)this.entityData.get(WRECK_LOOK) != v) {
         this.entityData.set(WRECK_LOOK, v);
      }
   }

   protected Charring.Heat wreckHeat() {
      return Charring.Heat.NONE;
   }

   public VehiclePoseBuffer timeline() {
      return null;
   }

   private void charTick() {
      Charring.Heat heat = this.wreckHeat();
      if (heat != Charring.Heat.NONE) {
         if (this.oldSave) {
            this.oldSave = false;
            if (heat != Charring.Heat.FIRE) {
               this.soot = 1.0;
            }
         }

         if (this.soot < 1.0) {
            this.soot = Charring.step(this.soot, heat, 0.05);
         }

         this.look();
      }
   }

   public boolean shouldBeSaved() {
      return VehicleReconnect.shouldSave(this);
   }

   public abstract AircraftDefinition definition();

   public abstract VehicleWorld.Airborne assembly();

   public abstract String physicsId();

   public abstract boolean standsOnWheels();

   public abstract double groundSpeed();

   public int flaresRefilled(int flares, int load) {
      return flares < load && this.tickCount % 10 == 0 && this.groundSpeed() < 0.5 && this.standsOnWheels() ? flares + 1 : flares;
   }

   public abstract boolean mount(Player var1);

   protected void animationChanged(AnimatedObject object, boolean open) {
   }

   public Loadout.Slot storeSlot(int station) {
      return this instanceof LoadoutHost host ? host.loadout().slot(station) : Loadout.Slot.EMPTY;
   }

   public boolean interactable() {
      return true;
   }

   protected boolean canWorkCanopyFromSeat(Player rider) {
      return this.canActFromSeat(rider);
   }

   public void blast(Vec3 origin, double points, double radius, DamageSource source) {
   }

   public void round(Vec3 point, Vec3 velocity, ArmorBallistics.Projectile profile, float points, DamageSource source) {
      this.hurt(source, points);
   }

   public double crewProjectileShare(Entity rider, ArmorBallistics.Projectile profile, double speed) {
      return 1.0;
   }

   public double crewBlastShare(Entity rider) {
      return 1.0;
   }

   public Vec3 trackPoint() {
      net.minecraft.world.phys.Vec3 c = this.getBoundingBox().getCenter();
      return new Vec3(c.x, c.y, c.z);
   }

   public void heat(List<HeatSource> out) {
      out.add(HeatSource.glow(this.trackPoint(), 0.1));
   }

   public void tailpipeBurst(Vec3 origin, RandomSource random, DamageSource source) {
   }

   public Vec3 trackVelocity() {
      net.minecraft.world.phys.Vec3 v = this.getDeltaMovement();
      return new Vec3(v.x * 20.0, v.y * 20.0, v.z * 20.0);
   }

   protected void defineSynchedData() {
      for (EntityDataAccessor<Integer> slot : CREW) {
         this.entityData.define(slot, 0);
      }

      this.entityData.define(WRECK_LOOK, 0);
   }

   public AircraftCrew crew() {
      if (this.level().isClientSide) {
         throw new IllegalStateException("the crew's physiology runs on the server");
      } else {
         if (this.crew == null) {
            this.crew = new AircraftCrew(this, VehicleWorld.get(this.level()).physics().config().fixedStep());
         }

         return this.crew;
      }
   }

   public LivingEntity crewMember(int station) {
      List<Entity> riders = this.getPassengers();
      if (station >= 0 && station < this.definition().crew().size() && station < riders.size()) {
         return riders.get(station) instanceof LivingEntity man ? man : null;
      } else {
         return null;
      }
   }

   public int crewStation(Entity rider) {
      if (rider == null) {
         return -1;
      } else {
         int i = 0;

         for (int n = this.definition().crew().size(); i < n; i++) {
            if (this.crewMember(i) == rider) {
               return i;
            }
         }

         return -1;
      }
   }

   public float crewVision(int station) {
      return station >= 0 && station < CREW.length ? ((Integer)this.entityData.get(CREW[station]) & 4095) / 4095.0F : 0.0F;
   }

   public float crewRedout(int station) {
      return station >= 0 && station < CREW.length ? ((Integer)this.entityData.get(CREW[station]) >> 12 & 4095) / 4095.0F : 0.0F;
   }

   public boolean crewUnconscious(int station) {
      return station >= 0 && station < CREW.length && ((Integer)this.entityData.get(CREW[station]) & 16777216) != 0;
   }

   public boolean crewUnconscious(Entity rider) {
      return this.crewUnconscious(this.crewStation(rider));
   }

   public boolean controllerUnconscious() {
      return this.crewUnconscious(this.getControllingPassenger());
   }

   public boolean canActFromSeat(Entity rider) {
      return !this.crewUnconscious(rider);
   }

   void crewState(int station, float vision, float redout, boolean out) {
      int old = (Integer)this.entityData.get(CREW[station]);
      float v = (old & 4095) / 4095.0F;
      float r = (old >> 12 & 4095) / 4095.0F;
      if (Math.abs(v - vision) > 0.004F || vision == 0.0F && v != 0.0F) {
         v = vision;
      }

      if (Math.abs(r - redout) > 0.004F || redout == 0.0F && r != 0.0F) {
         r = redout;
      }

      int packed = level(v) | level(r) << 12 | (out ? 16777216 : 0);
      if (packed != old) {
         this.entityData.set(CREW[station], packed);
      }
   }

   private static int level(float value) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, value)) * 4095.0F);
   }

   protected void controlsLost(boolean lost) {
   }

   protected void crashed(String reason, boolean disintegrates) {
   }

   protected boolean crashProtectionLost() {
      return false;
   }

   protected BodyHandle crewBody(String key) {
      String id = this.physicsId() + key;

      for (BodyHandle b : this.assembly().bodies()) {
         if (b.id().equals(id)) {
            return b;
         }
      }

      return null;
   }

   private void holdUnconscious() {
      for (Entity rider : this.getPassengers()) {
         if (rider instanceof Player man && man.isAlive() && man.isShiftKeyDown() && this.crewUnconscious(man)) {
            man.setShiftKeyDown(false);
         }
      }
   }

   public AnimationState animations() {
      if (this.animations == null) {
         this.animations = new AnimationState(this.definition().animatedObjects());
         List<CanopyRule.Spec> specs = this.definition().canopies();
         this.canopies = new CanopyRule[specs.size()];

         for (int i = 0; i < this.canopies.length; i++) {
            this.canopies[i] = new CanopyRule(specs.get(i));
         }
      }

      return this.animations;
   }

   public CanopyRule canopyRule() {
      this.animations();
      return this.canopies.length == 0 ? null : this.canopies[0];
   }

   public List<CanopyRule> canopyRules() {
      this.animations();
      return List.of(this.canopies);
   }

   protected int canopyFor(int seat) {
      this.animations();
      if (this.canopies.length == 1) {
         return 0;
      } else {
         for (int i = 0; i < this.canopies.length; i++) {
            if (this.canopies[i].spec().seat() == seat) {
               return i;
            }
         }

         return -1;
      }
   }

   private boolean canopyOccupied(int i) {
      return this.canopies.length == 1 ? !this.getPassengers().isEmpty() : this.crewMember(this.canopies[i].spec().seat()) != null;
   }

   public boolean seatFree(int seat) {
      return this.definition().crew().size() <= 1 ? this.getPassengers().isEmpty() : this.crewMember(seat) == null;
   }

   private static String canopyKey(int i) {
      return i == 0 ? "IvfCanopyCrew" : "IvfCanopyCrew" + i;
   }

   public double animationAmount(String object, double partial) {
      AnimationState a = this.animations();
      int i = a.index(object);
      return i < 0 ? 0.0 : a.amount(i, partial);
   }

   public void jettison(String object) {
      AnimationState a = this.animations();
      int i = a.index(object);
      if (i >= 0 && !this.level().isClientSide && a.jettison(i)) {
         this.getPersistentData().putInt("IvfObjectsGone", a.goneMask());
         AircraftNetwork.send(this);
      }
   }

   public void tick() {
      if (!this.level().isClientSide) {
         this.holdUnconscious();
      }

      super.tick();
      if (!this.isRemoved()) {
         this.frameTick();
      }

      this.airfieldTick();
   }

   private void airfieldTick() {
      if (!this.isRemoved()) {
         AircraftAirfield.tick(this);
      }
   }

   private void frameTick() {
      AnimationState a = this.animations();
      this.frameTicks++;
      if (!this.level().isClientSide) {
         if (this.loaded) {
            if (this.applyCanopy(true)) {
               AircraftNetwork.send(this);
            }
         } else {
            this.loaded = true;
            CompoundTag data = this.getPersistentData();

            for (int i = 0; i < this.canopies.length; i++) {
               if (data.contains(canopyKey(i))) {
                  this.canopies[i].manual(data.getInt(canopyKey(i)));
               }
            }

            if (data.contains("IvfObjectsGone")) {
               for (int ix = 0; ix < a.size(); ix++) {
                  if ((data.getInt("IvfObjectsGone") & 1 << ix) != 0) {
                     a.jettison(ix);
                  }
               }
            }

            this.applyCanopy(false);

            for (int ixx = 0; ixx < a.size(); ixx++) {
               a.settle(ixx);
            }

            AircraftNetwork.send(this);
         }

         this.charTick();
      }

      a.step(0.05);
   }

   private boolean applyCanopy(boolean announce) {
      boolean changed = false;

      for (int i = 0; i < this.canopies.length; i++) {
         changed |= this.applyCanopy(i, announce);
      }

      return changed;
   }

   private boolean applyCanopy(int rule, boolean announce) {
      if (!ForgeAssemblyBinding.inWorld(this)) {
         return false;
      } else if (!this.interactable()) {
         return false;
      } else {
         CanopyRule canopy = this.canopies[rule];
         AnimationState a = this.animations();
         int i = a.index(canopy.spec().object());
         if (i >= 0 && !a.gone(i)) {
            boolean open = canopy.target(this.frameTicks, this.canopyOccupied(rule), this.standsOnWheels(), this.groundSpeed());
            if (!a.set(i, open)) {
               return false;
            } else {
               if (announce) {
                  this.animationChanged(a.objects().get(i), open);
               }

               this.getPersistentData().putInt(canopyKey(rule), canopy.manual());
               return true;
            }
         } else {
            return false;
         }
      }
   }

   protected void addPassenger(Entity passenger) {
      super.addPassenger(passenger);
      if (!this.level().isClientSide && !this.canopyRules().isEmpty()) {
         int rule = this.canopyFor(this.crewStation(passenger));
         if (rule >= 0) {
            this.canopies[rule].boarded(this.frameTicks);
         }

         if (this.applyCanopy(true)) {
            AircraftNetwork.send(this);
         }
      }
   }

   protected void removePassenger(Entity passenger) {
      int rule = !this.level().isClientSide && !this.canopyRules().isEmpty() ? this.canopyFor(this.crewStation(passenger)) : -1;
      super.removePassenger(passenger);
      if (!this.level().isClientSide && this.canopies.length != 0) {
         if (rule >= 0) {
            this.canopies[rule].left();
         }

         if (this.applyCanopy(true)) {
            AircraftNetwork.send(this);
         }
      }
   }

   public InteractionResult interactFrame(Player player) {
      if (!this.level().isClientSide && this.interactable()) {
         AircraftHitboxes.Hit hit = AircraftInteraction.target(this, player);
         if (hit != null && hit.region().kind() == HitboxSpec.Kind.CANOPY && !this.canopyRules().isEmpty()) {
            int rule = -1;
            String object = hit.region().spec().animated();

            for (int i = 0; i < this.canopies.length; i++) {
               if (this.canopies[i].spec().object().equals(object)) {
                  rule = i;
               }
            }

            if (rule < 0 && this.canopies.length == 1) {
               rule = 0;
            }

            if (rule >= 0 && this.canopyOnBoard(rule)) {
               return this.workCanopy(player, rule) ? InteractionResult.CONSUME : InteractionResult.FAIL;
            } else {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public boolean pilotCanopy(Player player) {
      if (!this.level().isClientSide
         && !this.isRemoved()
         && this.interactable()
         && player.getVehicle() == this
         && player.isAlive()
         && !this.canopyRules().isEmpty()
         && this.canWorkCanopyFromSeat(player)) {
         int rule = this.canopyFor(this.crewStation(player));
         return rule >= 0 && this.canopyOnBoard(rule) ? this.workCanopy(player, rule) : false;
      } else {
         return false;
      }
   }

   private boolean canopyOnBoard(int rule) {
      AnimationState a = this.animations();
      int i = a.index(this.canopies[rule].spec().object());
      return i >= 0 && !a.gone(i);
   }

   private boolean workCanopy(Player player, int rule) {
      AnimationState a = this.animations();
      CanopyRule canopy = this.canopies[rule];
      int i = a.index(canopy.spec().object());
      if (!canopy.toggle(a.target(i), this.standsOnWheels(), this.groundSpeed())) {
         player.displayClientMessage(Component.translatable("message.ivf_aircraft.canopy_locked"), true);
         return false;
      } else {
         if (this.applyCanopy(rule, true)) {
            AircraftNetwork.send(this);
         }

         return true;
      }
   }

   public AircraftHitboxes.Hit hitboxCast(Vec3 start, Vec3 end) {
      return AircraftHitboxes.cast(this, VehicleWorld.get(this.level()).physics().snapshot().bodies(), 1.0, start, end, r -> r.kind() != HitboxSpec.Kind.SEAT);
   }

   static {
      for (int i = 0; i < CREW.length; i++) {
         CREW[i] = SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.INT);
      }

      WRECK_LOOK = SynchedEntityData.defineId(AircraftEntity.class, EntityDataSerializers.INT);
   }
}
