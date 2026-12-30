package ivf.forge.launcher;

import ivf.forge.ForgeGeometry;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleReconnect;
import ivf.forge.vehicle.WeaponItems;
import ivf.humvee.VehicleAcoustics;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class TowedGunEntity extends Entity {
   private static final EntityDataAccessor<Float> TURRET = SynchedEntityData.defineId(TowedGunEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(TowedGunEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> AMMO = SynchedEntityData.defineId(TowedGunEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SHOTS = SynchedEntityData.defineId(TowedGunEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(TowedGunEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> RELOAD = SynchedEntityData.defineId(TowedGunEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> CHARGE = SynchedEntityData.defineId(TowedGunEntity.class, EntityDataSerializers.INT);
   public static final Vec3 TOW_ON_BASE = new Vec3(0.0, 0.88141, 0.0);
   public static final Vec3 TOW_PIVOT = new Vec3(0.0, 0.34704, 0.03049);
   public static final Vec3 TOW_SIGHT = new Vec3(0.41304, 0.45909, 0.5356);
   public static final Vec3 MORTAR_GUNNER = new Vec3(0.65, 0.0, 0.0);
   public static final int DROP_TICKS = 12;
   public static final double MORTAR_SPREAD = 0.003;
   public static final float RECOIL = 0.06F;
   public static final float RECOIL_TICKS = 4.0F;
   private final TowedGunEntity.Kind kind;
   private boolean trigger;
   private boolean pressed;
   private int cooldown;
   private int dropTicks;
   private LivingEntity loader;
   private int seenShots = -1;
   private float kicked = -100.0F;
   public float turretO;
   public float pitchO;

   public TowedGunEntity(EntityType<? extends TowedGunEntity> type, Level level, TowedGunEntity.Kind kind) {
      super(type, level);
      this.kind = kind;
      this.blocksBuilding = true;
   }

   public TowedGunEntity.Kind kind() {
      return this.kind;
   }

   public boolean shouldBeSaved() {
      return VehicleReconnect.shouldSave(this);
   }

   protected void defineSynchedData() {
      this.entityData.define(TURRET, 0.0F);
      this.entityData.define(PITCH, 0.0F);
      this.entityData.define(AMMO, 0);
      this.entityData.define(SHOTS, 0);
      this.entityData.define(HEALTH, 100.0F);
      this.entityData.define(RELOAD, 0);
      this.entityData.define(CHARGE, 0);
   }

   public float turretYaw() {
      return (Float)this.entityData.get(TURRET);
   }

   public float pitch() {
      return (Float)this.entityData.get(PITCH);
   }

   public int ammo() {
      return (Integer)this.entityData.get(AMMO);
   }

   public int shots() {
      return (Integer)this.entityData.get(SHOTS);
   }

   public float health() {
      return (Float)this.entityData.get(HEALTH);
   }

   public int reloadTicks() {
      return (Integer)this.entityData.get(RELOAD);
   }

   public int charge() {
      return Mth.clamp((Integer)this.entityData.get(CHARGE), 0, Math.max(0, this.kind.charges.length - 1));
   }

   public double chargeSpeed() {
      return this.kind.mortar() ? this.kind.charges[this.charge()] : 0.0;
   }

   public double muzzleHeight() {
      return this.turretPoint(this.kind.muzzle(), true, 1.0F).y - this.getY();
   }

   public double tableRange() {
      return this.kind.mortar() ? MountedWeapons.lobRange(this.chargeSpeed(), this.pitch(), this.muzzleHeight()) : 0.0;
   }

   public void setAmmo(int n) {
      this.entityData.set(AMMO, Mth.clamp(n, 0, this.kind.mortar() ? 0 : 1));
   }

   public void setCharge(int n) {
      this.entityData.set(CHARGE, Mth.clamp(n, 0, Math.max(0, this.kind.charges.length - 1)));
   }

   public void mend(float points) {
      if (!this.level().isClientSide && !this.isRemoved() && Float.isFinite(points) && points > 0.0F) {
         this.entityData.set(HEALTH, Math.min(this.kind.maxHealth, this.health() + points));
      }
   }

   public void setTrigger(boolean down) {
      if (down && !this.trigger) {
         this.pressed = true;
      }

      this.trigger = down;
   }

   public void lay(float yaw, float pitch) {
      this.entityData.set(TURRET, Mth.wrapDegrees(this.limitYaw(yaw)));
      this.entityData.set(PITCH, Mth.clamp(pitch, this.kind.minPitch, this.kind.maxPitch));
      this.turretO = this.turretYaw();
      this.pitchO = this.pitch();
   }

   private float limitYaw(float want) {
      return this.kind.yawLimit >= 180.0F
         ? want
         : this.getYRot() + Mth.clamp(Mth.wrapDegrees(want - this.getYRot()), -this.kind.yawLimit, this.kind.yawLimit);
   }

   public float turretYawAt(float partial) {
      return partial >= 1.0F ? this.turretYaw() : Mth.rotLerp(partial, this.turretO, this.turretYaw());
   }

   public float pitchAt(float partial) {
      return partial >= 1.0F ? this.pitch() : Mth.lerp(partial, this.pitchO, this.pitch());
   }

   public Vec3 turretPoint(Vec3 local, boolean onGun, float partial) {
      Vec3 p = local;
      if (onGun) {
         Vec3 pivot = this.kind.pivot();
         Vec3 d = local.subtract(pivot);
         double a = Math.toRadians(this.pitchAt(partial) - this.kind.restPitch());
         double y = d.y * Math.cos(a) + d.z * Math.sin(a);
         double z = -d.y * Math.sin(a) + d.z * Math.cos(a);
         p = pivot.add(d.x, y, z);
      }

      if (this.kind == TowedGunEntity.Kind.TOW) {
         p = p.add(TOW_ON_BASE);
      }

      double yaw = Math.toRadians(-this.turretYawAt(partial));
      double x = p.x * Math.cos(yaw) + p.z * Math.sin(yaw);
      double z = -p.x * Math.sin(yaw) + p.z * Math.cos(yaw);
      return new Vec3(this.getX() + x, this.getY() + p.y, this.getZ() + z);
   }

   public Vec3 bore() {
      double yaw = Math.toRadians(this.turretYaw());
      double p = Math.toRadians(this.pitch());
      return new Vec3(-Math.sin(yaw) * Math.cos(p), Math.sin(p), Math.cos(yaw) * Math.cos(p));
   }

   public Vec3 sightPoint() {
      return this.turretPoint(this.kind == TowedGunEntity.Kind.TOW ? TOW_SIGHT : this.kind.muzzle(), true, 1.0F);
   }

   public void tick() {
      this.turretO = this.turretYaw();
      this.pitchO = this.pitch();
      super.tick();
      if (!this.onGround() && !this.isNoGravity()) {
         this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.04, 0.0).scale(0.98));
         this.move(MoverType.SELF, this.getDeltaMovement());
      } else {
         this.setDeltaMovement(Vec3.ZERO);
      }

      if (this.level().isClientSide) {
         int shots = this.shots();
         if (this.seenShots >= 0 && shots != this.seenShots) {
            this.kicked = (float)this.level().getGameTime();
         }

         this.seenShots = shots;
      } else {
         Entity rider = this.getFirstPassenger();
         if (rider instanceof LivingEntity gunner) {
            float yaw = this.turretYaw();
            float want = this.limitYaw(gunner.getYRot());
            this.entityData.set(TURRET, Mth.wrapDegrees(yaw + Mth.clamp(Mth.wrapDegrees(want - yaw), -this.kind.slewYaw, this.kind.slewYaw)));
            float view = -gunner.getXRot();
            float pitchWant = Mth.clamp(this.kind.mortar() ? this.kind.midPitch() + view : view, this.kind.minPitch, this.kind.maxPitch);
            this.entityData.set(PITCH, this.pitch() + Mth.clamp(pitchWant - this.pitch(), -this.kind.slewPitch, this.kind.slewPitch));
         } else {
            this.trigger = false;
            this.pressed = false;
         }

         int reload = this.reloadTicks();
         if (reload > 0) {
            this.entityData.set(RELOAD, reload - 1);
         }

         if (this.cooldown > 0) {
            this.cooldown--;
         }

         boolean pull = this.pressed;
         this.pressed = false;
         if (pull && rider instanceof LivingEntity gunner) {
            this.pull(gunner);
         }

         if (this.dropTicks > 0 && --this.dropTicks == 0) {
            this.launch(this.loader);
         }
      }
   }

   private void pull(LivingEntity gunner) {
      if (this.kind == TowedGunEntity.Kind.TOW) {
         if (this.ammo() <= 0) {
            if (gunner instanceof Player p) {
               p.displayClientMessage(Component.literal("§cНет ракеты: R — зарядить"), true);
            }
         } else if (this.reloadTicks() <= 0 && this.cooldown <= 0) {
            this.launch(gunner);
         }
      } else if (this.cooldown <= 0 && this.dropTicks <= 0) {
         if (!this.takeBomb(gunner)) {
            if (gunner instanceof Player p) {
               p.displayClientMessage(Component.literal(this.kind == TowedGunEntity.Kind.MORTAR_82 ? "§cНет мин 82 мм в инвентаре" : "§cНет мин 120 мм в инвентаре"), true);
            }
         } else {
            this.loader = gunner;
            this.dropTicks = 12;
            this.cooldown = this.kind.fireDelay;
            this.level()
               .playSound(
                  null,
                  this.getX(),
                  this.getY() + 1.0,
                  this.getZ(),
                  (SoundEvent)LauncherRegistry.MORTAR_DROP.get(),
                  SoundSource.PLAYERS,
                  1.0F,
                  this.kind == TowedGunEntity.Kind.MORTAR_120 ? 0.85F : 1.0F
               );
         }
      }
   }

   private void launch(LivingEntity gunner) {
      ivf.physics.math.Vec3 muzzle = ForgeGeometry.physics(this.turretPoint(this.kind.muzzle(), true, 1.0F));
      ivf.physics.math.Vec3 dir = ForgeGeometry.physics(this.bore());
      long fired = this.kind == TowedGunEntity.Kind.TOW
         ? MountedWeapons.fireTripodTow(this, gunner, muzzle, dir)
         : MountedWeapons.fireMortar(this, gunner, this.kind == TowedGunEntity.Kind.MORTAR_120, this.chargeSpeed(), muzzle, dir, 0.003);
      if (fired >= 0L) {
         this.entityData.set(SHOTS, this.shots() + 1);
         if (this.kind == TowedGunEntity.Kind.TOW) {
            this.setAmmo(0);
            this.cooldown = this.kind.fireDelay;
         }
      }
   }

   private boolean takeBomb(LivingEntity gunner) {
      if (gunner instanceof Player player) {
         if (player.getAbilities().instabuild) {
            return true;
         } else {
            Inventory inv = player.getInventory();
            Item bomb = (Item)(this.kind == TowedGunEntity.Kind.MORTAR_82 ? LauncherRegistry.MORTAR_82_BOMB : LauncherRegistry.MORTAR_120_BOMB).get();

            for (int i = 0; i < inv.getContainerSize(); i++) {
               ItemStack s = inv.getItem(i);
               if (s.is(bomb)) {
                  s.shrink(1);
                  inv.setChanged();
                  return true;
               }
            }

            if (this.kind != TowedGunEntity.Kind.MORTAR_82) {
               return false;
            } else {
               for (int ix = 0; ix < inv.getContainerSize(); ix++) {
                  ItemStack s = inv.getItem(ix);
                  if (s.is((Item)LauncherRegistry.MORTAR_82_CRATE.get())) {
                     s.setDamageValue(s.getDamageValue() + 1);
                     if (s.getDamageValue() >= s.getMaxDamage()) {
                        s.shrink(1);
                     }

                     inv.setChanged();
                     return true;
                  }
               }

               return false;
            }
         }
      } else {
         return false;
      }
   }

   public void reload(Player gunner) {
      if (this.getFirstPassenger() == gunner) {
         if (this.kind.mortar()) {
            this.setCharge((this.charge() + 1) % this.kind.charges.length);
            gunner.displayClientMessage(Component.literal(String.format(Locale.ROOT, "§eЗаряд %d: дальность по таблице %.0f м", this.charge(), this.tableRange())), true);
         } else if (this.reloadTicks() <= 0) {
            if (this.ammo() > 0) {
               gunner.displayClientMessage(Component.literal("§7Ракета в трубе"), true);
            } else {
               boolean taken = gunner.getAbilities().instabuild;
               Inventory inv = gunner.getInventory();

               for (int i = 0; i < inv.getContainerSize() && !taken; i++) {
                  ItemStack s = inv.getItem(i);
                  if (s.is((Item)WeaponItems.TOW_MISSILE.get())) {
                     s.shrink(1);
                     inv.setChanged();
                     taken = true;
                  }
               }

               if (!taken) {
                  gunner.displayClientMessage(Component.literal("§cНет ракеты TOW в инвентаре"), true);
               } else {
                  this.setAmmo(1);
                  this.entityData.set(RELOAD, this.kind.reloadTicks);
                  this.level()
                     .playSound(
                        null,
                        this.getX(),
                        this.getY() + 1.0,
                        this.getZ(),
                        (SoundEvent)LauncherRegistry.RELOAD.get(),
                        SoundSource.PLAYERS,
                        1.0F,
                        0.8F
                     );
                  gunner.displayClientMessage(Component.literal("§eЗаряжание ракеты"), true);
               }
            }
         }
      }
   }

   public float kick(float partial) {
      float age = (float)this.level().getGameTime() + partial - this.kicked;
      if (!(age < 0.0F) && !(age > 4.0F)) {
         return age < 0.5F ? age / 0.5F : 1.0F - (age - 0.5F) / 3.5F;
      } else {
         return 0.0F;
      }
   }

   public Item item() {
      return switch (this.kind) {
         case TOW -> (Item)LauncherRegistry.TOW_M220.get();
         case MORTAR_82 -> (Item)LauncherRegistry.MORTAR_2B14.get();
         case MORTAR_120 -> (Item)LauncherRegistry.MORTAR_2B11.get();
      };
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (player.isSecondaryUseActive()) {
         if (this.getPassengers().isEmpty() && player.getItemInHand(hand).isEmpty()) {
            if (!this.level().isClientSide) {
               ItemStack item = new ItemStack(this.item());
               item.getOrCreateTag().putInt("Ammo", this.ammo());
               item.getOrCreateTag().putFloat("Health", this.health());
               if (!player.addItem(item)) {
                  this.level().addFreshEntity(new ItemEntity(this.level(), this.getX(), this.getY() + 0.5, this.getZ(), item));
               }

               this.discard();
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide);
         } else {
            return InteractionResult.PASS;
         }
      } else if (this.getPassengers().isEmpty() && !player.isPassenger()) {
         if (!this.level().isClientSide) {
            player.startRiding(this);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }

   protected void positionRider(Entity rider, MoveFunction move) {
      if (this.hasPassenger(rider)) {
         if (this.kind == TowedGunEntity.Kind.TOW) {
            Vec3 eye = this.turretPoint(TOW_SIGHT.add(0.0, 0.04, -0.3), true, 1.0F);
            move.accept(rider, eye.x, eye.y - rider.getEyeHeight(), eye.z);
         } else {
            Vec3 stand = this.turretPoint(MORTAR_GUNNER, false, 1.0F);
            move.accept(rider, stand.x, this.getY(), stand.z);
         }
      }
   }

   public boolean shouldRiderSit() {
      return this.kind == TowedGunEntity.Kind.TOW;
   }

   public double getPassengersRidingOffset() {
      return 0.3;
   }

   protected boolean canAddPassenger(Entity passenger) {
      return this.getPassengers().isEmpty();
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      Vec3 back = this.turretPoint(this.kind == TowedGunEntity.Kind.TOW ? new Vec3(0.6, 0.0, -1.2) : MORTAR_GUNNER.add(0.3, 0.0, -0.4), false, 1.0F);
      return new Vec3(back.x, this.getY() + 0.1, back.z);
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.isInvulnerableTo(source) && !this.level().isClientSide && !this.isRemoved()) {
         float scale = source.is(DamageTypeTags.IS_EXPLOSION) ? 1.5F : (source.getDirectEntity() instanceof Player ? 0.05F : 0.5F);
         float left = this.health() - amount * scale;
         this.entityData.set(HEALTH, Math.max(0.0F, left));
         if (left <= 0.0F) {
            this.ejectPassengers();
            this.discard();
            VehicleAudioNetwork.emit(
               (ServerLevel)this.level(),
               VehicleAcoustics.Kind.EXPLOSION,
               new ivf.physics.math.Vec3(this.getX(), this.getY() + 0.6, this.getZ()),
               1.0F
            );
            this.level().explode(this, this.getX(), this.getY() + 0.6, this.getZ(), this.ammo() > 0 ? 2.0F : 1.0F, ExplosionInteraction.NONE);
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canBeCollidedWith() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(TURRET, tag.getFloat("Turret"));
      this.entityData.set(PITCH, Mth.clamp(tag.getFloat("Pitch"), this.kind.minPitch, this.kind.maxPitch));
      this.setAmmo(tag.getInt("Ammo"));
      this.setCharge(tag.getInt("Charge"));
      this.entityData.set(HEALTH, tag.contains("Health") ? tag.getFloat("Health") : this.kind.maxHealth);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("Turret", this.turretYaw());
      tag.putFloat("Pitch", this.pitch());
      tag.putInt("Ammo", this.ammo());
      tag.putInt("Charge", this.charge());
      tag.putFloat("Health", this.health());
   }

   public void place(float yaw, ItemStack item) {
      this.setYRot(yaw);
      this.entityData.set(TURRET, yaw);
      this.entityData.set(PITCH, this.kind.mortar() ? this.kind.midPitch() : 0.0F);
      this.entityData.set(HEALTH, this.kind.maxHealth);
      if (item.hasTag()) {
         this.setAmmo(item.getTag().getInt("Ammo"));
         if (item.getTag().contains("Health")) {
            this.entityData.set(HEALTH, Math.max(1.0F, item.getTag().getFloat("Health")));
         }
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public static enum Kind {
      TOW("tow_m220", -10.0F, 35.0F, 75.0F, 2.0F, 2.0F, 100.0F, 35, 46, 0, new double[0]),
      MORTAR_82("mortar_2b14", 45.0F, 85.0F, 180.0F, 0.75F, 0.5F, 80.0F, 50, 0, 82, new double[]{69.0, 77.3, 86.5, 96.9, 108.5}),
      MORTAR_120("mortar_2b11", 45.0F, 80.0F, 180.0F, 0.5F, 0.35F, 120.0F, 80, 0, 120, new double[]{117.0, 125.1, 133.8, 143.1, 153.0});

      public final String id;
      public final float minPitch;
      public final float maxPitch;
      public final float yawLimit;
      public final float slewYaw;
      public final float slewPitch;
      public final float maxHealth;
      public final int fireDelay;
      public final int reloadTicks;
      public final int calibre;
      public final double[] charges;

      private Kind(
         String id,
         float minPitch,
         float maxPitch,
         float yawLimit,
         float slewYaw,
         float slewPitch,
         float maxHealth,
         int fireDelay,
         int reloadTicks,
         int calibre,
         double[] charges
      ) {
         this.id = id;
         this.minPitch = minPitch;
         this.maxPitch = maxPitch;
         this.yawLimit = yawLimit;
         this.slewYaw = slewYaw;
         this.slewPitch = slewPitch;
         this.maxHealth = maxHealth;
         this.fireDelay = fireDelay;
         this.reloadTicks = reloadTicks;
         this.calibre = calibre;
         this.charges = charges;
      }

      public boolean mortar() {
         return this != TOW;
      }

      public float midPitch() {
         return (this.minPitch + this.maxPitch) / 2.0F;
      }

      public Vec3 pivot() {
         return switch (this) {
            case TOW -> TowedGunEntity.TOW_PIVOT;
            case MORTAR_82 -> new Vec3(0.0, 0.246689, 0.057375);
            case MORTAR_120 -> new Vec3(0.0, 0.07116, 0.01291);
         };
      }

      public Vec3 muzzle() {
         return switch (this) {
            case TOW -> new Vec3(0.0, 0.34704, 1.57815);
            case MORTAR_82 -> new Vec3(0.0, 1.58288, 0.993002);
            case MORTAR_120 -> new Vec3(-1.3E-4, 1.67864, 0.72475);
         };
      }

      public float restPitch() {
         return switch (this) {
            case TOW -> 0.0F;
            case MORTAR_82 -> 55.0F;
            case MORTAR_120 -> 66.11F;
         };
      }

      public Vec3 collar() {
         return this == MORTAR_120 ? new Vec3(-0.0031, 1.12973, 0.64995) : new Vec3(0.0, 0.86924, 0.713259);
      }

      public double feetY() {
         return this == MORTAR_120 ? -0.0482 : -0.0363;
      }

      public double feetZ() {
         return this == MORTAR_120 ? 0.9615 : 0.9559;
      }
   }
}
