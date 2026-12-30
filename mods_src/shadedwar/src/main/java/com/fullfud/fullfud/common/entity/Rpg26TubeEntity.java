package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.FullfudRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Rpg26TubeEntity extends Entity implements IEntityAdditionalSpawnData, GeoEntity {
   private static final double GRAVITY = 0.04;
   private static final double AIR_DRAG = 0.98;
   private static final int GROUND_TICKS = 1200;
   private static final int MAX_FALL_TICKS = 1200;
   private float heading;
   private float tumble;
   private float tumbleO;
   private float tumbleRate;
   private boolean landed;
   private int landedTicks;
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

   public Rpg26TubeEntity(EntityType<? extends Rpg26TubeEntity> type, Level level) {
      super(type, level);
   }

   public static void release(ServerLevel level, Vec3 at, Vec3 motion, float heading, float pitch) {
      Rpg26TubeEntity tube = new Rpg26TubeEntity((EntityType<? extends Rpg26TubeEntity>)FullfudRegistries.RPG26_TUBE_ENTITY.get(), level);
      tube.setPos(at);
      tube.setDeltaMovement(motion.x, Math.min(motion.y, 0.0) - 0.15, motion.z);
      tube.heading = heading;
      tube.tumble = pitch;
      tube.tumbleO = pitch;
      tube.tumbleRate = 4.0F + level.random.nextFloat() * 5.0F;
      level.addFreshEntity(tube);
   }

   public float getHeading() {
      return this.heading;
   }

   public float getTumble(float partialTick) {
      return this.tumbleO + (this.tumble - this.tumbleO) * partialTick;
   }

   protected void defineSynchedData() {
   }

   public void tick() {
      super.tick();
      this.tumbleO = this.tumble;
      if (!this.landed) {
         this.setDeltaMovement(this.getDeltaMovement().scale(0.98).subtract(0.0, 0.04, 0.0));
         this.tumble = this.tumble + this.tumbleRate;
      }

      this.move(MoverType.SELF, this.getDeltaMovement());
      if (this.onGround() && !this.landed) {
         this.landed = true;
         this.tumble = this.tumbleO = Math.round(this.tumble / 180.0F) * 180.0F;
         this.setDeltaMovement(this.getDeltaMovement().multiply(0.3, 0.0, 0.3));
         if (!this.level().isClientSide()) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.NETHERITE_BLOCK_FALL, SoundSource.NEUTRAL, 0.7F, 1.4F);
         }
      } else if (this.landed) {
         this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6).subtract(0.0, 0.04, 0.0));
      }

      if (this.landed) {
         this.landedTicks++;
      }

      if (!this.level().isClientSide() && (this.landedTicks > 1200 || this.tickCount > 1200)) {
         this.discard();
      }
   }

   public boolean isPickable() {
      return false;
   }

   public void writeSpawnData(FriendlyByteBuf buffer) {
      Vec3 motion = this.getDeltaMovement();
      buffer.writeDouble(motion.x);
      buffer.writeDouble(motion.y);
      buffer.writeDouble(motion.z);
      buffer.writeFloat(this.heading);
      buffer.writeFloat(this.tumble);
      buffer.writeFloat(this.tumbleRate);
   }

   public void readSpawnData(FriendlyByteBuf buffer) {
      this.setDeltaMovement(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
      this.heading = buffer.readFloat();
      this.tumble = buffer.readFloat();
      this.tumbleO = this.tumble;
      this.tumbleRate = buffer.readFloat();
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.heading = tag.getFloat("Heading");
      this.tumble = this.tumbleO = tag.getFloat("Tumble");
      this.landed = true;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("Heading", this.heading);
      tag.putFloat("Tumble", this.tumble);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 65536.0;
   }

   public boolean isPushable() {
      return false;
   }

   public void push(Entity entity) {
   }
}
