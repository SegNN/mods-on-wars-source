package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.DroneDamagePermissions;
import com.fullfud.fullfud.core.DroneExplosionEffects;
import com.fullfud.fullfud.core.ExplosionControl;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.SuperbWarfareCompat;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags.Blocks;
import net.minecraftforge.network.NetworkHooks;

public class ExplosionShrapnelEntity extends ThrowableItemProjectile {
   private static final int MAX_SPAWN_PER_EXPLOSION = 64;
   private static final int START_BLOCK_GRACE_TICKS = 2;
   private static final double START_BLOCK_GRACE_RANGE_SQR = 2.25;
   private float damage = 5.0F;
   private double maxRange = 50.0;
   private Vec3 startPos;
   private UUID damageOwner;

   public void setDamageOwner(UUID owner) {
      this.damageOwner = owner;
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.damageOwner = tag.hasUUID("DamageOwner") ? tag.getUUID("DamageOwner") : null;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      if (this.damageOwner != null) {
         tag.putUUID("DamageOwner", this.damageOwner);
      }
   }

   public ExplosionShrapnelEntity(EntityType<? extends ExplosionShrapnelEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
   }

   public ExplosionShrapnelEntity(EntityType<? extends ExplosionShrapnelEntity> type, double x, double y, double z, Level level) {
      super(type, x, y, z, level);
      this.startPos = new Vec3(x, y, z);
      this.noCulling = true;
   }

   public void setDamage(float damage) {
      this.damage = damage;
   }

   public void setMaxRange(double maxRange) {
      this.maxRange = maxRange;
   }

   public void setStartPos(Vec3 startPos) {
      this.startPos = startPos;
   }

   public static int allowedSpawnCount(ServerLevel level, int requested) {
      return level != null && requested > 0 ? Math.min(requested, 64) : 0;
   }

   protected Item getDefaultItem() {
      return Items.IRON_NUGGET;
   }

   public void tick() {
      super.tick();
      if (this.tickCount > 60) {
         this.discard();
      } else {
         Vec3 velocity = this.getDeltaMovement();
         this.setDeltaMovement(velocity.x * 0.992, velocity.y * 0.992, velocity.z * 0.992);
      }
   }

   protected void onHitEntity(EntityHitResult result) {
      super.onHitEntity(result);
      Entity target = result.getEntity();
      UUID ownerId = this.damageOwner != null ? this.damageOwner : (this.getOwner() instanceof Player owner ? owner.getUUID() : null);
      if (!DroneDamagePermissions.canDamage(target, ownerId)) {
         this.discard();
      } else if (!this.isSuperbWarfareVehicle(target) && !DroneExplosionEffects.isMtsVehicle(target)) {
         int previousInvulnerableTime = target.invulnerableTime;
         target.invulnerableTime = 0;
         if (!target.hurt(this.level().damageSources().thrown(this, this.getOwner()), this.calculateDamage())) {
            target.invulnerableTime = previousInvulnerableTime;
         }

         if (this.level() instanceof ServerLevel serverLevel) {
            this.spawnImpactEffects(serverLevel);
         }

         this.discard();
      } else {
         this.discard();
      }
   }

   protected boolean canHitEntity(Entity entity) {
      if (!super.canHitEntity(entity)) {
         return false;
      } else if (entity instanceof ExplosionShrapnelEntity || entity instanceof FallingBlockEntity || entity instanceof ItemEntity) {
         return false;
      } else {
         return entity == this.getOwner() ? false : !entity.getType().toShortString().contains("tnt");
      }
   }

   protected void onHitBlock(BlockHitResult result) {
      if (!this.isInStartBlockGrace()) {
         super.onHitBlock(result);
         if (this.level() instanceof ServerLevel serverLevel) {
            BlockPos blockPos = result.getBlockPos();
            BlockState blockState = serverLevel.getBlockState(blockPos);
            if (!ExplosionControl.isExplosionBlockDamageDisabled(serverLevel)
               && (blockState.is(Blocks.GLASS) || blockState.is(Blocks.GLASS_PANES))) {
               serverLevel.levelEvent(2001, blockPos, Block.getId(blockState));
               serverLevel.destroyBlock(blockPos, false, this);
            }

            this.spawnImpactEffects(serverLevel);
         }

         this.discard();
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   private float calculateDamage() {
      if (this.startPos == null) {
         return this.damage;
      } else {
         double distance = this.position().distanceTo(this.startPos);
         double falloff = Math.max(0.1, 1.0 - distance / this.maxRange);
         return (float)(this.damage * falloff);
      }
   }

   private boolean isInStartBlockGrace() {
      return this.startPos != null && this.tickCount <= 2 && this.position().distanceToSqr(this.startPos) <= 2.25;
   }

   private void spawnImpactEffects(ServerLevel serverLevel) {
      serverLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY(), this.getZ(), 3, 0.02, 0.02, 0.02, 0.001);
      serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 6, 0.04, 0.04, 0.04, 0.01);
      if (this.tickCount > 3 && serverLevel.random.nextFloat() < 0.02F) {
         float volume = 0.15F + serverLevel.random.nextFloat() * 0.15F;
         float pitch = 0.85F + serverLevel.random.nextFloat() * 0.3F;
         serverLevel.playSound(
            null, this.getX(), this.getY(), this.getZ(), (SoundEvent)FullfudRegistries.SHRAPNEL_HIT.get(), SoundSource.NEUTRAL, volume, pitch
         );
      }
   }

   private boolean isSuperbWarfareVehicle(Entity entity) {
      return SuperbWarfareCompat.isVehicle(entity);
   }
}
