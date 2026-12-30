package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.client.particle.DroneParticleManager;
import com.fullfud.fullfud.common.entity.drone.DronePreset;
import com.fullfud.fullfud.core.ChunkLoadManager;
import com.fullfud.fullfud.core.DroneDamagePermissions;
import com.fullfud.fullfud.core.DroneExplosionEffects;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.IvfVehicleCompat;
import com.fullfud.fullfud.core.Rpg26Ballistics;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Rpg26RocketEntity extends Projectile implements IEntityAdditionalSpawnData, GeoEntity {
   private UUID launcherId;
   private Vec3 origin = Vec3.ZERO;
   private Vec3 launcherMotion = Vec3.ZERO;
   private boolean launchShown;
   private double speedChangePerTick;
   private int age;
   private boolean detonated;
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
   public static final double TUBE_LENGTH = 0.8;
   private static final int CHUNK_TICKS = 50;

   public Rpg26RocketEntity(EntityType<? extends Rpg26RocketEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
   }

   public static Rpg26RocketEntity launch(ServerLevel level, Entity launcher, @Nullable Entity pilot, Vec3 muzzle, Vec3 heading) {
      Rpg26RocketEntity rocket = new Rpg26RocketEntity((EntityType<? extends Rpg26RocketEntity>)FullfudRegistries.RPG26_ROCKET_ENTITY.get(), level);
      Vec3 velocity = Rpg26Ballistics.launchVelocity(heading, launcher.getDeltaMovement());
      rocket.launcherId = launcher.getUUID();
      rocket.origin = muzzle;
      rocket.launcherMotion = launcher.getDeltaMovement();
      rocket.setOwner(pilot);
      rocket.setPos(muzzle);
      rocket.setDeltaMovement(velocity);
      rocket.speedChangePerTick = Rpg26Ballistics.speedChangePerTick(velocity);
      level.addFreshEntity(rocket);
      return rocket;
   }

   public int getAge() {
      return this.age;
   }

   protected void defineSynchedData() {
   }

   public void tick() {
      super.tick();
      this.age++;
      Vec3 from = this.position();
      Vec3 motion = Rpg26Ballistics.step(this.getDeltaMovement(), this.age, this.speedChangePerTick);
      this.setDeltaMovement(motion);
      Vec3 to = from.add(motion);
      if (this.level() instanceof ServerLevel serverLevel) {
         if (this.age > 100 || !this.level().getWorldBorder().isWithinBounds(to.x, to.z) || !this.keepsTicking(serverLevel, to, motion)) {
            this.discard();
            return;
         }

         Rpg26RocketEntity.Strike strike = this.findStrike(serverLevel, from, to);
         if (strike != null) {
            this.setPos(strike.point().subtract(motion.normalize().scale(0.1)));
            this.detonate(serverLevel, strike, from, motion);
            return;
         }
      } else {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            if (!this.launchShown) {
               this.launchShown = true;
               Vec3 heading = motion.subtract(this.launcherMotion).normalize();
               DroneParticleManager.spawnRpgLaunch(this.origin, this.origin.subtract(heading.scale(0.8)), heading, this.launcherMotion);
            }

            DroneParticleManager.spawnRpgTrail(from, to, motion, this.age);
         });
      }

      this.setPos(to);
   }

   private boolean keepsTicking(ServerLevel level, Vec3 to, Vec3 motion) {
      BlockPos ahead = BlockPos.containing(to.add(motion.scale(4.0)));
      if (level.isPositionEntityTicking(ahead)) {
         return true;
      } else if (this.age <= 50) {
         ChunkLoadManager.ensureChunksLoaded(level, this.getId(), new ChunkPos(ahead), 4);
         return true;
      } else {
         return level.isPositionEntityTicking(BlockPos.containing(to));
      }
   }

   public void remove(RemovalReason reason) {
      if (this.level() instanceof ServerLevel serverLevel) {
         ChunkLoadManager.releaseChunks(serverLevel, this.getId());
      }

      super.remove(reason);
   }

   @Nullable
   private Rpg26RocketEntity.Strike findStrike(ServerLevel level, Vec3 from, Vec3 to) {
      HitResult block = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, this));
      Rpg26RocketEntity.Strike strike = block.getType() == Type.MISS ? null : new Rpg26RocketEntity.Strike(block.getLocation(), null, false);
      strike = this.nearer(strike, from, to, 0.3F, false);
      strike = this.nearer(strike, from, to, -0.1F, true);
      IvfVehicleCompat.Skin skin = IvfVehicleCompat.skin(level, this, from, strike == null ? to : strike.point());
      return skin == null ? strike : new Rpg26RocketEntity.Strike(skin.point(), skin.vehicle(), true);
   }

   @Nullable
   private Rpg26RocketEntity.Strike nearer(@Nullable Rpg26RocketEntity.Strike strike, Vec3 from, Vec3 to, float margin, boolean crews) {
      Vec3 end = strike == null ? to : strike.point();
      AABB swept = this.getBoundingBox().expandTowards(end.subtract(from)).inflate(1.0);
      EntityHitResult entity = ProjectileUtil.getEntityHitResult(
         this.level(), this, from, end, swept, e -> this.canHitEntity(e) && !IvfVehicleCompat.takesRocket(e) && IvfVehicleCompat.ridesArmour(e) == crews, margin
      );
      if (entity == null) {
         return strike;
      } else {
         AABB box = entity.getEntity().getBoundingBox().inflate(margin);
         return new Rpg26RocketEntity.Strike(box.clip(from, end).orElse(from), entity.getEntity(), false);
      }
   }

   protected boolean canHitEntity(Entity entity) {
      if (entity.isAlive()
         && !entity.isSpectator()
         && !(entity instanceof ItemEntity)
         && !(entity instanceof Rpg26RocketEntity)
         && !(entity instanceof ExplosionShrapnelEntity)) {
         return this.launcherId != null && this.launcherId.equals(entity.getUUID()) ? false : entity != this.getOwner() || this.age > 3;
      } else {
         return false;
      }
   }

   private void detonate(ServerLevel serverLevel, Rpg26RocketEntity.Strike strike, Vec3 from, Vec3 motion) {
      if (!this.detonated) {
         this.detonated = true;
         Entity target = strike.target();
         LivingEntity attacker = this.getOwner() instanceof LivingEntity living ? living : null;
         Vec3 direction = motion.lengthSqr() > 1.0E-8 ? motion.normalize() : new Vec3(0.0, -1.0, 0.0);
         boolean pierced = (strike.hull() || target == null || IvfVehicleCompat.isAircraft(target))
            && IvfVehicleCompat.strike(serverLevel, this, attacker, from, strike.point(), motion);
         if (target != null && !pierced) {
            if (DroneExplosionEffects.isMtsVehicle(target) || DroneExplosionEffects.isSuperbWarfareVehicle(target)) {
               DroneExplosionEffects.applyDirectImpactVehicleDamage(serverLevel, this, attacker, target);
            } else if (DroneDamagePermissions.canDamage(target, DroneDamagePermissions.ownerId(this, attacker))) {
               int previousInvulnerableTime = target.invulnerableTime;
               target.invulnerableTime = 0;
               if (!target.hurt(serverLevel.damageSources().explosion(this, (Entity)(attacker != null ? attacker : this)), 115.0F)) {
                  target.invulnerableTime = previousInvulnerableTime;
               }
            }
         }

         DroneExplosionEffects.ImpactPresentation presentation = DroneExplosionEffects.presentFpvExplosion(
            serverLevel, this, attacker, DronePreset.RPG26_10INCH, direction
         );
         IvfVehicleCompat.burst(serverLevel, this, serverLevel.damageSources().explosion(this, (Entity)(attacker != null ? attacker : this)), this.position());
         DroneExplosionEffects.finishFpvExplosion(serverLevel, this, attacker, DronePreset.RPG26_10INCH, direction, presentation);
         this.discard();
      }
   }

   public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
      if (this.position().distanceToSqr(x, y, z) > 4.0) {
         this.setPos(x, y, z);
      }
   }

   public void lerpMotion(double x, double y, double z) {
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 262144.0;
   }

   public void writeSpawnData(FriendlyByteBuf buffer) {
      Vec3 motion = this.getDeltaMovement();
      buffer.writeDouble(motion.x);
      buffer.writeDouble(motion.y);
      buffer.writeDouble(motion.z);
      buffer.writeDouble(this.speedChangePerTick);
      buffer.writeVarInt(this.age);
      buffer.writeDouble(this.origin.x);
      buffer.writeDouble(this.origin.y);
      buffer.writeDouble(this.origin.z);
      buffer.writeDouble(this.launcherMotion.x);
      buffer.writeDouble(this.launcherMotion.y);
      buffer.writeDouble(this.launcherMotion.z);
   }

   public void readSpawnData(FriendlyByteBuf buffer) {
      this.setDeltaMovement(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
      this.speedChangePerTick = buffer.readDouble();
      this.age = buffer.readVarInt();
      this.origin = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
      this.launcherMotion = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.speedChangePerTick = tag.getDouble("SpeedChange");
      this.age = tag.getInt("Age");
      this.launcherId = tag.hasUUID("Launcher") ? tag.getUUID("Launcher") : null;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putDouble("SpeedChange", this.speedChangePerTick);
      tag.putInt("Age", this.age);
      if (this.launcherId != null) {
         tag.putUUID("Launcher", this.launcherId);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }

   private record Strike(Vec3 point, @Nullable Entity target, boolean hull) {
   }
}
