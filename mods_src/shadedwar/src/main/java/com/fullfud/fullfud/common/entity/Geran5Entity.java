package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.DroneExplosionEffects;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Geran5Entity extends Fp5FlamingoEntity {
   public static final float LENGTH = 6.5F;
   public static final float WINGSPAN = 3.2F;
   public static final double MIN_CRUISE_KMH = 225.0;
   public static final double CRUISE_KMH = 262.5;
   public static final double MAX_SPEED_KMH = 300.0;
   public static final double CRUISE_BLOCKS_PER_TICK = 3.6458333333333335;
   public static final double MAX_BLOCKS_PER_TICK = 4.166666666666667;
   public static final float MODEL_SCALE = 1.2574528F;
   public static final float LAUNCH_SOUND_RANGE = 80.0F;
   public static final float WIDTH = 3.2020001F;
   public static final float HEIGHT = 1.2743499F;
   private static final EntityDimensions SIZE = EntityDimensions.scalable(3.2020001F, 1.2743499F);
   private static final AABB MODEL_BOUNDS = new AABB(-1.2729, -0.28658, -2.74085, 1.2729, 0.72501, 2.42835);
   private static final EntityDataAccessor<Integer> DAMAGE_VARIANT = SynchedEntityData.defineId(Geran5Entity.class, EntityDataSerializers.INT);
   private final Geran5Damage wingDamage = new Geran5Damage();
   private Geran5Entity.Shot activeShot;
   private final Map<UUID, Geran5Entity.Shot> tracedShots = new LinkedHashMap<>();
   private final Geran5PoseHistory hitPoseHistory = new Geran5PoseHistory();
   private static final Vec3 BOOSTER_ROTATION = new Vec3(-0.10912, 2.49762, -2.50238);
   private static final Vec3 JET_ROTATION = new Vec3(-2.27914, -5.10425, -2.50757);
   private static final Vec3 DAMAGED_BOOSTER = AirframeGeometry.cubePoint(
      new Vec3(0.19729, -2.50184, 36.0), new Vec3(0.15638, -2.18893, 30.25), BOOSTER_ROTATION
   );
   private static final Vec3 DAMAGED_JET = AirframeGeometry.cubePoint(new Vec3(0.0, 9.1, 40.0), new Vec3(0.0, 8.6, 34.25), JET_ROTATION);

   public Geran5Entity(EntityType<? extends Geran5Entity> type, Level level) {
      super(type, level);
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(DAMAGE_VARIANT, 0);
   }

   @Override
   protected int getDetonationHits() {
      return 3;
   }

   @Override
   public int getDamageVariant() {
      return (Integer)this.entityData.get(DAMAGE_VARIANT);
   }

   @Override
   public void applyClientDamageVariant(int variant) {
      this.entityData.set(DAMAGE_VARIANT, this.getDamageHits() == 0 ? 0 : Mth.clamp(variant, 1, 4));
   }

   @Override
   protected void onDamageAccepted(Vec3 impact) {
      this.hitPoseHistory.remember(this.tickCount, Geran5RayTrace.Pose.of(this));
      this.wingDamage.hit(this.activeShot == null ? Geran5HitGeometry.Part.BODY : this.activeShot.hit.part());
      this.entityData.set(DAMAGE_VARIANT, this.wingDamage.variant());
   }

   public void rememberRayHit(Entity shooter, Vec3 start, Vec3 end) {
      if (shooter != null && !this.level().isClientSide) {
         Geran5HitGeometry.Hit hit = Geran5HitGeometry.clip(this, start, end);
         if (hit != null) {
            this.tracedShots.entrySet().removeIf(entry -> entry.getValue().tick != this.tickCount);
            if (this.tracedShots.size() >= 16) {
               this.tracedShots.clear();
            }

            this.tracedShots
               .put(shooter.getUUID(), new Geran5Entity.Shot(hit, shooter instanceof LivingEntity ? UUID.randomUUID() : shooter.getUUID(), this.tickCount));
         }
      }
   }

   public boolean hurtFromRay(DamageSource source, float amount, UUID shotId, Vec3 start, Vec3 end) {
      Geran5HitGeometry.Hit hit = Geran5HitGeometry.clip(this, start, end);
      return hit != null && this.hurtWithShot(source, amount, new Geran5Entity.Shot(hit, shotId, this.tickCount));
   }

   public boolean hurtFromVerifiedRay(DamageSource source, float amount, UUID shotId, Geran5RayTrace trace) {
      Geran5HitGeometry.Hit hit = this.hitPoseHistory.verify(this.tickCount, Geran5RayTrace.Pose.of(this), trace, this.getDeltaMovement());
      return hit != null && this.hurtWithShot(source, amount, new Geran5Entity.Shot(hit, shotId, this.tickCount));
   }

   public boolean hurtFromMtsRay(DamageSource source, float amount, UUID shotId, Vec3 start, Vec3 end) {
      Geran5HitGeometry.Hit hit = Geran5HitGeometry.clipMts(this, start, end);
      return hit != null && this.hurtWithShot(source, amount, new Geran5Entity.Shot(hit, shotId, this.tickCount));
   }

   public boolean hurtFromVerifiedMtsRay(DamageSource source, float amount, UUID shotId, Geran5RayTrace trace) {
      Geran5HitGeometry.Hit hit = this.hitPoseHistory.verifyMts(this.tickCount, Geran5RayTrace.Pose.of(this), trace, this.getDeltaMovement());
      return hit != null && this.hurtWithShot(source, amount, new Geran5Entity.Shot(hit, shotId, this.tickCount));
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.level().isClientSide && !this.isRemoved()) {
         this.hitPoseHistory.remember(this.tickCount, Geran5RayTrace.Pose.of(this));
      }
   }

   private boolean hurtWithShot(DamageSource source, float amount, Geran5Entity.Shot shot) {
      Geran5Entity.Shot previous = this.activeShot;
      this.activeShot = shot;

      boolean var5;
      try {
         var5 = super.hurt(source, amount);
      } finally {
         this.activeShot = previous;
      }

      return var5;
   }

   @Override
   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypeTags.IS_EXPLOSION)) {
         return this.hurtWithShot(source, amount, null);
      } else {
         Entity direct = source.getDirectEntity();
         Entity causing = source.getEntity();
         Entity actor = direct != null ? direct : causing;
         Geran5Entity.Shot shot = actor == null ? null : this.tracedShots.get(actor.getUUID());
         if (shot == null && causing != null) {
            shot = this.tracedShots.get(causing.getUUID());
         }

         if (shot != null && shot.tick == this.tickCount) {
            return this.hurtWithShot(source, amount, shot);
         } else {
            if (direct != null && direct != this && !(direct instanceof LivingEntity) && (direct instanceof Projectile || direct != causing)) {
               Vec3 motion = direct.getDeltaMovement();
               if (Geran5HitGeometry.finite(motion) && motion.lengthSqr() > 1.0E-10) {
                  return this.hurtFromRay(source, amount, direct.getUUID(), direct.position().subtract(motion), direct.position().add(motion));
               }
            }

            return this.hurtWithShot(source, amount, null);
         }
      }
   }

   @Override
   protected UUID damageProjectileId(DamageSource source, Entity direct) {
      if (this.activeShot != null) {
         return this.activeShot.id;
      } else {
         UUID context = Geran5ShotContext.current();
         return context == null ? super.damageProjectileId(source, direct) : context;
      }
   }

   @Override
   protected Vec3 damageImpactPosition(DamageSource source) {
      return this.activeShot == null ? this.position() : this.activeShot.hit.position();
   }

   @Override
   protected void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      this.wingDamage.save(tag);
   }

   @Override
   protected void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.loadWingDamage(tag);
   }

   private void loadWingDamage(CompoundTag tag) {
      this.wingDamage.load(tag, this.getDamageHits());
      this.entityData.set(DAMAGE_VARIANT, this.wingDamage.variant());
   }

   @Override
   public void restoreItemDamage(ItemStack stack) {
      if (stack.getTag() != null && stack.getTag().contains("Geran5Damage", 10)) {
         CompoundTag tag = stack.getTag().getCompound("Geran5Damage");
         this.loadDamageState(tag);
         this.loadWingDamage(tag);
      }
   }

   @Override
   protected Vec3 stepDamageFlight(Vec3 velocity) {
      return Geran5Damage.step(velocity, this.getDamageVariant());
   }

   @Override
   protected float damageFlightRoll(int ticks, float side) {
      return Geran5Damage.roll(this.getDamageVariant(), ticks, this.wingDamage.bankSide());
   }

   @Override
   public double getCruiseSpeedTarget() {
      return 3.6458333333333335;
   }

   @Override
   protected double getBoosterSpeedTarget(boolean kick) {
      return 3.125;
   }

   @Override
   protected double resolveTerminalSpeedTarget() {
      return Mth.lerp(Mth.clamp(this.getCoursePitch() / 25.0, 0.0, 1.0), 3.6458333333333335, 4.166666666666667);
   }

   @Override
   public float getLaunchSoundVolume() {
      return 0.0F;
   }

   @Override
   protected SoundEvent getLaunchSound() {
      return (SoundEvent)FullfudRegistries.GERAN_5_LAUNCH_BOOST.get();
   }

   @Override
   public float getEngineSoundGain(boolean booster) {
      return booster ? 0.75F : 0.7F;
   }

   @Override
   public SoundEvent getBoosterLoopSound() {
      return (SoundEvent)FullfudRegistries.GERAN_5_BOOSTER_LOOP.get();
   }

   @Override
   public SoundEvent getInletLoopSound() {
      return (SoundEvent)FullfudRegistries.GERAN_5_ENGINE_INLET.get();
   }

   @Override
   public SoundEvent getExhaustLoopSound() {
      return (SoundEvent)FullfudRegistries.GERAN_5_ENGINE_LOOP.get();
   }

   @Override
   public float getSoundRangeScale() {
      return 0.6F;
   }

   @Override
   public float getFlybySoundVolume() {
      return 0.55F;
   }

   @Override
   public float getModelScale() {
      return 1.2574528F;
   }

   @Override
   public float getModelBasePitch() {
      return 0.0F;
   }

   @Override
   protected double getLauncherMountHeight() {
      double angle = Math.toRadians(12.5);
      double railTop = (20.0 - 0.50261 * Math.cos(angle) + 6.0 * Math.sin(angle)) * 2.25 / 16.0;
      return railTop + 4.5 / Math.cos(angle) * 1.2574528F / 16.0 + 0.01;
   }

   @Override
   protected double getLauncherMountForwardOffset() {
      return 0.0;
   }

   @Override
   protected double getBoosterThrust() {
      return 0.11;
   }

   @Override
   public Vec3 getNozzleModelPosition(boolean booster) {
      if (this.getDamageVariant() > 0) {
         return booster ? DAMAGED_BOOSTER : DAMAGED_JET;
      } else {
         return new Vec3(0.0, (booster ? -2.5 : 9.5) / 16.0, -(booster ? 36.0 : 40.0) / 16.0);
      }
   }

   @Override
   public Vec3 getNozzleModelForward(boolean booster) {
      return this.getDamageVariant() > 0 ? AirframeGeometry.cubeForward(booster ? BOOSTER_ROTATION : JET_ROTATION) : new Vec3(0.0, 0.0, 1.0);
   }

   @Override
   public float getExhaustScale(boolean booster) {
      return booster ? 0.28F : 0.4F;
   }

   @Override
   public Vec3 getWingModelPosition(boolean left, boolean debris) {
      return Geran5HitGeometry.wingAnchor(this.getDamageVariant(), left, debris);
   }

   @Override
   protected void spawnTntEffect(@Nullable Vec3 explicitNormal) {
      if (this.level() instanceof ServerLevel serverLevel) {
         DroneExplosionEffects.afterGeran5Explosion(serverLevel, this, null, this.getDeltaMovement(), explicitNormal);
      }
   }

   @Override
   public ItemStack createItemStack() {
      ItemStack stack = new ItemStack((ItemLike)FullfudRegistries.GERAN_5_ITEM.get());
      if (this.isDamaged()) {
         CompoundTag damage = new CompoundTag();
         this.saveDamageState(damage);
         this.wingDamage.save(damage);
         stack.getOrCreateTag().put("Geran5Damage", damage);
      }

      return stack;
   }

   @Override
   public Component getMonitorTitle() {
      return Component.translatable("menu.fullfud.geran5_monitor");
   }

   @Override
   public EntityDimensions getDimensions(Pose pose) {
      return SIZE;
   }

   @Override
   protected void updateBoundingBox() {
      this.setBoundingBox(boundsAt(this.position(), this.getYRot(), this.getXRot(), this.getVisualRoll(1.0F)));
   }

   public static AABB boundsAt(Vec3 position, float yaw, float pitch, float roll) {
      AABB bounds = null;

      for (int i = 0; i < 8; i++) {
         Vec3 corner = new Vec3(
            (i & 1) == 0 ? MODEL_BOUNDS.minX : MODEL_BOUNDS.maxX,
            (i & 2) == 0 ? MODEL_BOUNDS.minY : MODEL_BOUNDS.maxY,
            (i & 4) == 0 ? MODEL_BOUNDS.minZ : MODEL_BOUNDS.maxZ
         );
         Vec3 transformed = position.add(AirframeGeometry.rotate(corner, 1.2574528F, yaw, pitch, roll));
         AABB point = new AABB(transformed, transformed);
         bounds = bounds == null ? point : bounds.minmax(point);
      }

      return bounds;
   }

   private record Shot(Geran5HitGeometry.Hit hit, UUID id, int tick) {
   }
}
