package com.flpv.inbound.entity;

import com.flpv.housing.FLPVHousing;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.warhead.SurfaceBlocks;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class DebrisEntity extends Entity {
   private static final EntityDataAccessor<BlockState> DATA_BLOCK = SynchedEntityData.defineId(DebrisEntity.class, EntityDataSerializers.BLOCK_STATE);
   private static final EntityDataAccessor<Boolean> DATA_HOT = SynchedEntityData.defineId(DebrisEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_CHIP = SynchedEntityData.defineId(DebrisEntity.class, EntityDataSerializers.BOOLEAN);
   private static final int MAX_AGE = 600;
   private int age;
   private boolean hurtsEntities = true;
   private boolean groundMaterial;
   private final IntSet hit = new IntOpenHashSet();
   public final float spinX;
   public final float spinZ;

   public DebrisEntity(EntityType<? extends DebrisEntity> var1, Level var2) {
      super(var1, var2);
      this.spinX = (var2.random.nextFloat() - 0.5F) * 40.0F;
      this.spinZ = (var2.random.nextFloat() - 0.5F) * 40.0F;
   }

   public static DebrisEntity create(ServerLevel var0, Vec3 var1, BlockState var2, boolean var3, boolean var4, Vec3 var5) {
      DebrisEntity var6 = new DebrisEntity((EntityType<? extends DebrisEntity>)ModEntities.DEBRIS.get(), var0);
      var6.setPos(var1.x, var1.y, var1.z);
      var6.xo = var1.x;
      var6.yo = var1.y;
      var6.zo = var1.z;
      var6.entityData.set(DATA_BLOCK, var2);
      var6.entityData.set(DATA_HOT, var3);
      var6.hurtsEntities = var4;
      var6.setDeltaMovement(var5);
      return var6;
   }

   public static DebrisEntity chip(ServerLevel var0, Vec3 var1, BlockState var2, boolean var3, boolean var4, Vec3 var5) {
      DebrisEntity var6 = create(var0, var1, var2, var3, var4, var5);
      var6.entityData.set(DATA_CHIP, true);
      return var6;
   }

   public static DebrisEntity ground(ServerLevel var0, Vec3 var1, BlockState var2, boolean var3, boolean var4, Vec3 var5, boolean var6) {
      DebrisEntity var7 = var6 ? chip(var0, var1, var2, var3, var4, var5) : create(var0, var1, var2, var3, var4, var5);
      var7.groundMaterial = true;
      return var7;
   }

   public boolean isChip() {
      return (Boolean)this.entityData.get(DATA_CHIP);
   }

   public BlockState blockState() {
      return (BlockState)this.entityData.get(DATA_BLOCK);
   }

   public boolean isHot() {
      return (Boolean)this.entityData.get(DATA_HOT);
   }

   public int age() {
      return this.age;
   }

   public double getDefaultGravity() {
      return 0.04;
   }

   public void tick() {
      if (this.blockState().isAir()) {
         this.discard();
      } else {
         this.age++;
         Vec3 var1 = this.getDeltaMovement();
         this.setDeltaMovement(this.getDeltaMovement().add(0.0, -this.getDefaultGravity(), 0.0));
         this.move(MoverType.SELF, this.getDeltaMovement());
         this.setDeltaMovement(this.getDeltaMovement().scale(0.98));
         if (!this.level().isClientSide) {
            ServerLevel var2 = (ServerLevel)this.level();
            if (!var2.isPositionEntityTicking(this.blockPosition())) {
               this.discard();
            } else {
               if (this.hurtsEntities && var1.lengthSqr() > 0.09) {
                  this.hurtWhoIsHit(var2, var1);
               }

               if (!this.onGround() && (!this.horizontalCollision || !(var1.y < 0.0) || !(this.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4))) {
                  if (this.age > 600 || this.getY() < var2.getMinBuildHeight() - 16) {
                     this.discard();
                  }
               } else {
                  this.land(var2, var1);
               }
            }
         }
      }
   }

   private void hurtWhoIsHit(ServerLevel var1, Vec3 var2) {
      for (Entity var4 : var1.getEntities(this, this.getBoundingBox().expandTowards(var2).inflate(0.2), var0 -> var0 instanceof LivingEntity && var0.isAlive())) {
         if (this.hit.add(var4.getId())) {
            float var5 = (float)Math.min(16.0, Math.max(2.0, this.fallDistance * 2.0F + var2.length() * 3.0));
            var4.hurt(ModDamageTypes.source(var1, ModDamageTypes.DEBRIS, this, (Entity)null), var5);
         }
      }
   }

   private void land(ServerLevel var1, Vec3 var2) {
      BlockPos var3 = this.blockPosition();
      if (var2.y <= -0.05) {
         SoundType var4 = this.blockState().getSoundType(var1, var3, this);
         var1.playSound((Player)null, var3, var4.getBreakSound(), SoundSource.BLOCKS, 2.0F * var4.getVolume(), 0.6F * var4.getPitch());
         var1.playSound((Player)null, var3, var4.getPlaceSound(), SoundSource.BLOCKS, 1.5F * var4.getVolume(), 0.7F * var4.getPitch());
         var1.sendParticles(ParticleTypes.POOF, this.getX(), this.getY(), this.getZ(), 5, 0.3, 0.1, 0.3, 0.03);
         if (this.isHot()) {
            var1.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY(), this.getZ(), 3, 0.2, 0.1, 0.2, 0.0);
         }
      }

      if ((Boolean)InboundConfig.SERVER.debrisStay.get()) {
         boolean var5 = !SurfaceBlocks.cohesive(var1.getBlockState(var3.below()));
         if (!this.isChip() && (!this.groundMaterial || var5)) {
            this.place(var1, var3);
         }
      }

      this.discard();
   }

   private void place(ServerLevel var1, BlockPos var2) {
      BlockState var3 = var1.getBlockState(var2);
      BlockState var4 = this.blockState();
      boolean var5 = var3.canBeReplaced(new DirectionalPlaceContext(var1, var2, Direction.DOWN, ItemStack.EMPTY, Direction.UP));
      boolean var6 = var4.canSurvive(var1, var2) && !FallingBlock.isFree(var1.getBlockState(var2.below()));
      if (var5 && var6 && (!var4.is(Blocks.FIRE) || (Boolean)InboundConfig.SERVER.fire.get() && touchesFuel(var1, var2))) {
         if (var4.hasProperty(BlockStateProperties.WATERLOGGED) && var1.getFluidState(var2).getType() == Fluids.WATER) {
            var4 = (BlockState)var4.setValue(BlockStateProperties.WATERLOGGED, true);
         }

         if (!FLPVHousing.blastKeeps(var1, var2)) {
            var1.setBlock(var2, var4, 3);
         }
      }
   }

   private static boolean touchesFuel(ServerLevel var0, BlockPos var1) {
      for (Direction var5 : Direction.values()) {
         BlockPos var6 = var1.relative(var5);
         if (var0.getBlockState(var6).isFlammable(var0, var6, var5.getOpposite())) {
            return true;
         }
      }

      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   public void defineSynchedData() {
      this.entityData.define(DATA_BLOCK, Blocks.GRAVEL.defaultBlockState());
      this.entityData.define(DATA_HOT, false);
      this.entityData.define(DATA_CHIP, false);
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      this.entityData.set(DATA_BLOCK, NbtUtils.readBlockState(this.level().holderLookup(Registries.BLOCK), var1.getCompound("block")));
      this.entityData.set(DATA_HOT, var1.getBoolean("hot"));
      this.hurtsEntities = var1.getBoolean("hurts");
      this.age = var1.getInt("age");
      this.entityData.set(DATA_CHIP, var1.getBoolean("chip"));
      this.groundMaterial = var1.getBoolean("ground_material");
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      var1.put("block", NbtUtils.writeBlockState(this.blockState()));
      var1.putBoolean("hot", this.isHot());
      var1.putBoolean("hurts", this.hurtsEntities);
      var1.putInt("age", this.age);
      var1.putBoolean("chip", this.isChip());
      var1.putBoolean("ground_material", this.groundMaterial);
   }

   @Nullable
   public ItemStack getPickResult() {
      return ItemStack.EMPTY;
   }
}
