package com.flpv.inbound.entity;

import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.strike.WeaponType;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class LauncherEntity extends Entity implements Launcher {
   private static final EntityDataAccessor<Byte> DATA_WEAPON = SynchedEntityData.defineId(LauncherEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Long> DATA_DEPLOYED = SynchedEntityData.defineId(LauncherEntity.class, EntityDataSerializers.LONG);
   private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(LauncherEntity.class, EntityDataSerializers.OPTIONAL_UUID);
   public static final int DEPLOY_TICKS = 40;
   private final LaunchQueue queue = new LaunchQueue();
   private boolean ordered;
   @Nullable
   private Vec3 mark;
   public static final int ROCKET_COLUMNS = 10;
   public static final int ROCKET_ROWS = 4;
   public static final float TUBE_PITCH = 0.3F;
   public static final float TUBE_LENGTH = 3.2F;

   public LauncherEntity(EntityType<? extends LauncherEntity> var1, Level var2) {
      super(var1, var2);
      this.setNoGravity(true);
   }

   public static LauncherEntity create(ServerLevel var0, Vec3 var1, float var2, WeaponType var3, @Nullable UUID var4, boolean var5) {
      return create(var0, var1, var2, var3, var4, var5, (Vec3)null);
   }

   public static LauncherEntity create(ServerLevel var0, Vec3 var1, float var2, WeaponType var3, @Nullable UUID var4, boolean var5, @Nullable Vec3 var6) {
      LauncherEntity var7 = new LauncherEntity((EntityType<? extends LauncherEntity>)ModEntities.LAUNCHER.get(), var0);
      var7.ordered = var5;
      var7.mark = var6 == null ? null : new Vec3(var6.x, 0.0, var6.z);
      var7.moveTo(var1.x, var1.y, var1.z, var2, 0.0F);
      var7.yRotO = var2;
      var7.entityData.set(DATA_WEAPON, (byte)var3.id());
      var7.entityData.set(DATA_DEPLOYED, var0.getGameTime());
      var7.entityData.set(DATA_OWNER, Optional.ofNullable(var4));
      return var7;
   }

   @Override
   public WeaponType weapon() {
      return WeaponType.byId((Byte)this.entityData.get(DATA_WEAPON));
   }

   @Nullable
   public UUID ownerId() {
      return (UUID)((Optional)this.entityData.get(DATA_OWNER)).orElse(null);
   }

   public boolean ordered() {
      return this.ordered;
   }

   @Nullable
   public Vec3 mark() {
      return this.mark;
   }

   public boolean serves(StrikeProjectile var1) {
      return var1.weapon() == this.weapon() && Objects.equals(var1.ownerId(), this.ownerId());
   }

   @Override
   public float yaw() {
      return this.getYRot();
   }

   @Override
   public LauncherMount mount() {
      return LauncherMount.TRAILER;
   }

   @Override
   public long deployedAt() {
      return (Long)this.entityData.get(DATA_DEPLOYED);
   }

   @Override
   public LaunchQueue queue() {
      return this.queue;
   }

   public static LauncherRack rack(WeaponType var0) {
      return LauncherRack.of(var0);
   }

   public static float elevation(WeaponType var0) {
      return rack(var0).elevation();
   }

   public static int slots(WeaponType var0) {
      return rack(var0).slots();
   }

   public static Vec3 railPoint(Vec3 var0, float var1, WeaponType var2, int var3) {
      return LauncherMount.TRAILER.railPoint(var0, var1, var2, var3);
   }

   public static float loiterLeft(int var0) {
      return var0 < 3 ? 0.83F - 0.83F * var0 : (var0 == 3 ? 0.415F : -0.415F);
   }

   public static float loiterUp(int var0) {
      return var0 < 3 ? 0.5F : 1.35F;
   }

   public static int spacing(WeaponType var0) {
      return rack(var0).spacing();
   }

   @Override
   public void turnTo(float var1, long var2) {
      if (this.turnedYaw(var1, var2) != this.getYRot()) {
         this.setYRot(var1);
         this.yRotO = var1;
         this.entityData.set(DATA_DEPLOYED, var2);
      }
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide && this.level().getGameTime() - this.deployedAt() < 40L) {
         Vec3 var1 = this.mount().pivot(this.position(), this.getYRot()).subtract(0.0, 0.6, 0.0);
         if (this.random.nextInt(3) == 0) {
            this.level().addParticle(ParticleTypes.CLOUD, var1.x, var1.y, var1.z, 0.0, 0.02, 0.0);
         }
      }
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean isAttackable() {
      return true;
   }

   public boolean ignoreExplosion() {
      return true;
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (!this.isRemoved() && !this.isInvulnerableTo(var1) && !var1.is(DamageTypes.IN_WALL)) {
         if (this.level() instanceof ServerLevel var4 && var1.getEntity() != null) {
            var4.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.2, this.getZ(), 20, 1.5, 0.8, 1.5, 0.02);
            var4.playSound((Player)null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.5F, 0.6F);
            this.discard();
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean shouldRenderAtSqrDistance(double var1) {
      return var1 < 65536.0;
   }

   public void defineSynchedData() {
      this.entityData.define(DATA_WEAPON, (byte)WeaponType.DRONE.id());
      this.entityData.define(DATA_DEPLOYED, 0L);
      this.entityData.define(DATA_OWNER, Optional.empty());
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      WeaponType var2 = WeaponType.parse(var1.getString("weapon"));
      this.entityData.set(DATA_WEAPON, (byte)(var2 == null ? WeaponType.DRONE : var2).id());
      this.entityData.set(DATA_DEPLOYED, var1.getLong("deployed"));
      this.entityData.set(DATA_OWNER, var1.hasUUID("owner") ? Optional.of(var1.getUUID("owner")) : Optional.empty());
      this.ordered = var1.getBoolean("ordered");
      this.mark = var1.contains("mark_x") ? new Vec3(var1.getDouble("mark_x"), 0.0, var1.getDouble("mark_z")) : null;
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      var1.putString("weapon", this.weapon().getSerializedName());
      var1.putLong("deployed", this.deployedAt());
      UUID var2 = this.ownerId();
      if (var2 != null) {
         var1.putUUID("owner", var2);
      }

      if (this.ordered) {
         var1.putBoolean("ordered", true);
      }

      if (this.mark != null) {
         var1.putDouble("mark_x", this.mark.x);
         var1.putDouble("mark_z", this.mark.z);
      }
   }
}
