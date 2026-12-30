package com.flpv.explosives.entity;

import com.flpv.compat.MtsProjectileCompat;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.explosives.Explosives;
import com.flpv.explosives.GrenadeBalance;
import com.flpv.explosives.network.ExplosivesChannel;
import com.flpv.explosives.network.GrenadeExplosionS2CPacket;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVBases;
import com.flpv.server.FLPVExplosions;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.combat.FLPVDeathCause;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class GrenadeEntity extends ThrowableItemProjectile implements GeoEntity {
   private static final double MTS_BLAST_RADIUS = 4.0;
   private static final float MTS_VEHICLE_DAMAGE = 18.0F;
   private static final EntityDataAccessor<Integer> RIDES = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Vector3f> PLACE = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Boolean> IS_IMPACT = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private int fuse = 60;
   private int shrapnelCount = 50;
   private float shrapnelDamage = 10.0F;
   private double shrapnelRange = 20.0;
   private float shrapnelSpeedCap = 2.8F;
   private long lastBounceSoundGameTime = 0L;
   private float blastLethalRadius = 3.5F;
   private float blastMaxRadius = 15.0F;
   private boolean popSoundPlayed = false;
   public float spin;
   public float spinO;
   public float heading;
   private double toX;
   private double toY;
   private double toZ;
   private int steps;
   private boolean told;
   private int unheard;
   private Vector3f place;
   private Vector3f placeO;
   private Entity vehicle;
   private Vec3 local = Vec3.ZERO;
   private Vec3 own = Vec3.ZERO;
   private Vec3 vehicleMoved = Vec3.ZERO;
   private Entity letGoBy;
   private static final double AROUND = 0.3;
   private static final double JOLT = 0.12;

   public GrenadeEntity(EntityType<? extends ThrowableItemProjectile> var1, Level var2) {
      super(var1, var2);
   }

   public GrenadeEntity(EntityType<? extends ThrowableItemProjectile> var1, double var2, double var4, double var6, Level var8) {
      super(var1, var2, var4, var6, var8);
   }

   public GrenadeEntity(EntityType<? extends ThrowableItemProjectile> var1, LivingEntity var2, Level var3) {
      super(var1, var2, var3);
      this.setYRot(var3.random.nextFloat() * 360.0F);
   }

   protected Item getDefaultItem() {
      return (Item)Explosives.RGD_5.get();
   }

   public void setConfiguration(int var1, boolean var2, int var3, float var4, double var5, float var7, float var8, float var9) {
      this.fuse = var1;
      this.entityData.set(IS_IMPACT, var2);
      this.shrapnelCount = var3;
      this.shrapnelDamage = var4;
      this.shrapnelRange = var5;
      this.blastLethalRadius = var7;
      this.blastMaxRadius = var8;
      this.shrapnelSpeedCap = var9;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(RIDES, 0);
      this.entityData.define(PLACE, new Vector3f());
      this.entityData.define(IS_IMPACT, false);
   }

   public void letGoBy(Entity var1) {
      this.letGoBy = var1;
   }

   public void tick() {
      if (this.level().isClientSide) {
         this.follow();
         this.tumble();
      } else {
         this.baseTick();
         if (!this.isRemoved()) {
            boolean var1 = this.move();
            if (!this.isRemoved()) {
               if (var1 && (Boolean)this.entityData.get(IS_IMPACT)) {
                  this.explode();
               } else {
                  if (!this.popSoundPlayed && this.tickCount >= 5) {
                     this.level()
                        .playSound(
                           (Player)null,
                           this.getX(),
                           this.getY(),
                           this.getZ(),
                           (SoundEvent)Explosives.THROW_POP.get(),
                           SoundSource.NEUTRAL,
                           1.8F,
                           1.0F
                        );
                     this.popSoundPlayed = true;
                  }

                  if (this.fuse-- <= 0) {
                     this.explode();
                  }
               }
            }
         }
      }
   }

   private boolean move() {
      Vec3 var1 = this.position().add(0.0, 0.06, 0.0);
      GrenadeEntity.Frame var2 = this.vehicle != null && !this.vehicle.isRemoved() ? GrenadeEntity.Frame.of(this.vehicle) : null;
      Vec3 var3;
      if (var2 == null) {
         this.vehicle = null;
         var3 = this.getDeltaMovement();
         if (this.tickCount == 1 && this.letGoBy == null && this.getOwner() != null && IvfFleet.hasHull(this.getOwner().getRootVehicle())) {
            var3 = var3.add(IvfFleet.pointMotion(this.getOwner().getRootVehicle(), var1));
         }
      } else {
         var1 = var2.o.add(var2.turn(this.local));
         Vec3 var4 = IvfFleet.pointMotion(this.vehicle, var1);
         Vec3 var5 = var4.subtract(this.vehicleMoved);
         double var6 = var5.length();
         var3 = var2.turn(this.own).subtract(var6 > 0.12 ? var5.scale(0.12 / var6) : var5);
         this.vehicleMoved = var4;
      }

      var3 = var3.scale(this.isInWater() ? 0.8 : 0.99).subtract(0.0, 0.03, 0.0);
      boolean var33 = false;
      GrenadeMotion.Ground var34 = null;
      double var35 = 1.0;
      Entity var8 = this.vehicle;
      var1 = this.freed(var1);

      for (int var9 = 0; var9 < 6 && var35 > 1.0E-4 && var3.lengthSqr() > 1.0E-10; var9++) {
         Vec3 var10 = var3.scale(var35);
         double[] var11 = null;
         GrenadeMotion.Ground var12 = null;
         Entity var13 = null;
         Entity var14 = null;
         Vec3 var15 = Vec3.ZERO;
         BlockPos var16 = null;
         AABB var17 = new AABB(var1, var1.add(var10)).inflate(0.06);

         for (BlockPos var19 : BlockPos.betweenClosed(
            BlockPos.containing(var17.minX, var17.minY, var17.minZ), BlockPos.containing(var17.maxX, var17.maxY, var17.maxZ)
         )) {
            VoxelShape var20 = this.shape(var19);
            if (!var20.isEmpty()) {
               for (AABB var22 : var20.toAabbs()) {
                  double[] var23 = GrenadeMotion.sweep(var1, var10, var22.move(var19));
                  if (var23 != null && (var11 == null || var23[0] < var11[0])) {
                     var11 = var23;
                     var16 = var19.immutable();
                  }
               }
            }
         }

         for (Entity var39 : var8 != null ? List.of(var8) : IvfFleet.hullsNear(this, var17.inflate(1.5))) {
            if (var8 != null || this.tickCount >= 8 || this.getOwner() == null || this.getOwner().getRootVehicle() != var39) {
               Vec3 var42 = var8 != null ? Vec3.ZERO : IvfFleet.pointMotion(var39, var1).scale(var35);
               Vec3 var44 = var1.add(var42);
               Vec3 var45 = var10.subtract(var42);
               double var46 = var45.length();
               if (!(var46 < 1.0E-7)) {
                  double[] var25 = plate(var39, var44, var45.scale(1.0 + 0.06 / var46), var8 != null);
                  if (var25 != null) {
                     double var26 = -var45.dot(new Vec3(var25[4], var25[5], var25[6])) / var46;
                     double var28 = Math.max(0.0, var25[0] * (1.0 + 0.06 / var46) - 0.06 / var46 / Math.max(0.35, var26));
                     if (!(var26 <= 0.0) && !(var28 > 1.0) && (var11 == null || !(var28 >= var11[0]))) {
                        var11 = new double[]{var28, var25[4], var25[5], var25[6]};
                        var12 = var25[7] > 0.5 ? GrenadeMotion.Ground.GLASS : GrenadeMotion.Ground.METAL;
                        var13 = var39;
                        var15 = var42;
                        var16 = null;
                     }
                  }
               }
            }
         }

         if (var8 == null) {
            for (Entity var40 : this.level().getEntities(this, var17, this::canHitEntity)) {
               double[] var43 = GrenadeMotion.sweep(var1, var10, var40.getBoundingBox());
               if (var43 != null && (var11 == null || !(var43[0] >= var11[0]))) {
                  var11 = var43;
                  var12 = GrenadeMotion.Ground.BODY;
                  var14 = var40;
                  var13 = null;
                  var16 = null;
               }
            }
         }

         if (var11 == null) {
            var1 = var1.add(var10);
            break;
         }

         var33 = true;
         Vec3 var38 = new Vec3(var11[1], var11[2], var11[3]);
         var1 = var1.add(var13 == null ? var10.scale(var11[0]) : var15.add(var10.subtract(var15).scale(var11[0])))
            .add(var38.scale(0.001));
         var35 *= 1.0 - var11[0];
         if (var13 != null && var8 == null) {
            var8 = var13;
            this.vehicleMoved = IvfFleet.pointMotion(var13, var1);
            var3 = var3.subtract(this.vehicleMoved);
         } else if (var13 == null && var8 != null) {
            var3 = var3.add(this.vehicleMoved);
            var8 = null;
         }

         if (var16 != null) {
            var12 = this.ground(var16, var1);
         } else if (var13 != null && IvfFleet.hull(var13, var1, var1.add(0.0, 1.7, 0.0)) != null) {
            var12 = GrenadeMotion.Ground.CABIN;
         }

         if (var14 != null) {
            var3 = var3.multiply(0.4, 1.0, 0.4);
         }

         double var41 = -var3.dot(var38);
         this.sound(var12, var16, var41);
         var3 = GrenadeMotion.meet(var3, var38, var12);
         if (var38.y > 0.5 && var41 < 0.07) {
            var34 = var12;
         }
      }

      if (var34 != null) {
         var3 = GrenadeMotion.roll(var3, var34);
      }

      this.setOnGround(var34 != null);
      this.vehicle = var8;
      if (var8 != null) {
         var2 = GrenadeEntity.Frame.of(var8);
         if (var2 != null && var8.getBoundingBox().inflate(0.3).contains(var1)) {
            this.local = var2.back(var1.subtract(var2.o));
            this.own = var2.back(var3);
         } else {
            this.vehicle = null;
            var3 = var3.add(this.vehicleMoved);
         }
      }

      this.setPos(var1.x, var1.y - 0.06, var1.z);
      this.setDeltaMovement(this.vehicle == null ? var3 : var3.add(this.vehicleMoved));
      this.entityData.set(RIDES, this.vehicle == null ? 0 : this.vehicle.getId());
      if (this.vehicle != null) {
         this.entityData.set(PLACE, new Vector3f((float)this.local.x, (float)this.local.y, (float)this.local.z));
      }

      return var33;
   }

   private static double[] plate(Entity var0, Vec3 var1, Vec3 var2, boolean var3) {
      double[] var4 = IvfFleet.hull(var0, var1, var1.add(var2));
      if (!var3) {
         return var4;
      } else {
         Vec3 var5 = var2.normalize();
         Vec3 var6 = var5.cross(Math.abs(var5.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize().scale(0.048);
         Vec3 var7 = var6.cross(var5);

         for (Vec3 var11 : new Vec3[]{var6, var6.scale(-1.0), var7, var7.scale(-1.0)}) {
            double[] var12 = IvfFleet.hull(var0, var1.add(var11), var1.add(var11).add(var2));
            if (var12 != null && (var4 == null || var12[0] < var4[0])) {
               var4 = var12;
            }
         }

         return var4;
      }
   }

   private VoxelShape shape(BlockPos var1) {
      BlockState var2 = this.level().getBlockState(var1);
      if (var2.isAir()) {
         return Shapes.empty();
      } else {
         VoxelShape var3 = var2.getCollisionShape(this.level(), var1, CollisionContext.of(this));
         return !var3.isEmpty() && var3.max(Axis.Y) > 1.0 ? var2.getShape(this.level(), var1) : var3;
      }
   }

   private Vec3 freed(Vec3 var1) {
      BlockPos var2 = BlockPos.containing(var1);
      VoxelShape var3 = this.shape(var2);
      if (var3.isEmpty()) {
         return var1;
      } else {
         for (AABB var5 : var3.toAabbs()) {
            Vec3 var6 = GrenadeMotion.out(var1, var5.move(var2));
            if (var6 != Vec3.ZERO) {
               return var1.add(var6);
            }
         }

         return var1;
      }
   }

   private GrenadeMotion.Ground ground(BlockPos var1, Vec3 var2) {
      BlockState var3 = this.level().getBlockState(BlockPos.containing(var2));
      if (var3.getBlock() instanceof SnowLayerBlock) {
         return GrenadeMotion.Ground.SNOW;
      } else {
         BlockState var4 = this.level().getBlockState(var1);
         if (var4.getFriction(this.level(), var1, this) > 0.9F) {
            return GrenadeMotion.Ground.ICE;
         } else {
            SoundType var5 = var4.getSoundType();
            if (var5 == SoundType.SNOW
               || var5 == SoundType.POWDER_SNOW
               || var5 == SoundType.SAND
               || var5 == SoundType.WOOL
               || var5 == SoundType.SOUL_SAND
               || var5 == SoundType.SOUL_SOIL
               || var5 == SoundType.MUD
               || var5 == SoundType.HONEY_BLOCK) {
               return GrenadeMotion.Ground.SNOW;
            } else if (var5 == SoundType.GRASS
               || var5 == SoundType.GRAVEL
               || var5 == SoundType.MOSS
               || var5 == SoundType.MOSS_CARPET
               || var5 == SoundType.ROOTED_DIRT
               || var5 == SoundType.PACKED_MUD
               || var5 == SoundType.WET_GRASS
               || var5 == SoundType.CROP) {
               return GrenadeMotion.Ground.EARTH;
            } else if (var5 != SoundType.WOOD
               && var5 != SoundType.LADDER
               && var5 != SoundType.SCAFFOLDING
               && var5 != SoundType.BAMBOO_WOOD
               && var5 != SoundType.CHERRY_WOOD
               && var5 != SoundType.NETHER_WOOD) {
               return var5 == SoundType.GLASS
                  ? GrenadeMotion.Ground.GLASS
                  : (
                     var5 != SoundType.METAL && var5 != SoundType.CHAIN && var5 != SoundType.ANVIL
                        ? GrenadeMotion.Ground.HARD
                        : GrenadeMotion.Ground.METAL
                  );
            } else {
               return GrenadeMotion.Ground.WOOD;
            }
         }
      }
   }

   private void sound(GrenadeMotion.Ground var1, BlockPos var2, double var3) {
      if (var2 == null) {
         if (var1 != GrenadeMotion.Ground.BODY) {
            this.clank(var3, var1 == GrenadeMotion.Ground.GLASS);
         }
      } else {
         long var5 = this.level().getGameTime();
         if (!(var3 < 0.07) && var5 - this.lastBounceSoundGameTime >= 3L) {
            BlockState var7 = this.level().getBlockState(var2.above());
            SoundType var8 = (var1 == GrenadeMotion.Ground.SNOW && var7.getBlock() instanceof SnowLayerBlock ? var7 : this.level().getBlockState(var2)).getSoundType();
            this.level()
               .playSound(
                  (Player)null,
                  this.getX(),
                  this.getY(),
                  this.getZ(),
                  var8.getHitSound(),
                  SoundSource.BLOCKS,
                  Mth.clamp(0.2F + (float)var3 * 1.7F, 0.2F, 1.0F) * var8.getVolume(),
                  Mth.clamp(0.95F + this.random.nextFloat() * 0.2F, 0.8F, 1.3F) * var8.getPitch()
               );
            this.lastBounceSoundGameTime = var5;
         }
      }
   }

   public void lerpTo(double var1, double var3, double var5, float var7, float var8, int var9, boolean var10) {
      this.toX = var1;
      this.toY = var3;
      this.toZ = var5;
      this.steps = 2;
      this.told = true;
      if (++this.unheard > 2) {
         this.setPos(var1, var3, var5);
         this.setOldPosAndRot();
         this.steps = 0;
      }
   }

   public Entity carrier() {
      int var1 = (Integer)this.entityData.get(RIDES);
      return var1 == 0 ? null : this.level().getEntity(var1);
   }

   public Vec3 drawnInVehicle(float var1) {
      Entity var2 = this.place == null ? null : this.carrier();
      double[] var3 = var2 == null ? null : IvfFleet.renderedPose(var2, var1);
      if (var3 == null) {
         return null;
      } else {
         Vector3f var4 = new Quaternionf((float)var3[3], (float)var3[4], (float)var3[5], (float)var3[6])
            .transform(new Vector3f(this.placeO).lerp(this.place, var1));
         return new Vec3(var3[0] + var4.x, var3[1] + var4.y - 0.06, var3[2] + var4.z);
      }
   }

   private void follow() {
      this.unheard = 0;
      if ((Integer)this.entityData.get(RIDES) != 0) {
         Vector3f var1 = (Vector3f)this.entityData.get(PLACE);
         this.placeO = this.place == null ? var1 : this.place;
         this.place = new Vector3f(this.placeO).lerp(var1, 0.6F);
         Vec3 var2 = this.drawnInVehicle(1.0F);
         if (var2 != null) {
            this.setPos(var2);
            this.steps = 0;
            return;
         }
      } else {
         this.place = null;
      }

      if (this.steps > 0) {
         double var3 = 1.0 / this.steps--;
         this.setPos(
            Mth.lerp(var3, this.getX(), this.toX), Mth.lerp(var3, this.getY(), this.toY), Mth.lerp(var3, this.getZ(), this.toZ)
         );
      } else if (!this.told) {
         Vec3 var4 = this.getDeltaMovement().scale(0.99).subtract(0.0, 0.03, 0.0);
         this.setDeltaMovement(var4);
         this.setPos(this.position().add(var4));
      }
   }

   private void tumble() {
      boolean var1 = this.place != null;
      double var2 = var1 ? this.place.x - this.placeO.x : this.getX() - this.xo;
      double var4 = var1 ? this.place.y - this.placeO.y : this.getY() - this.yo;
      double var6 = var1 ? this.place.z - this.placeO.z : this.getZ() - this.zo;
      double var8 = Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
      this.spinO = this.spin;
      if (var8 > 0.02) {
         if (var2 * var2 + var6 * var6 > 4.0E-4) {
            float var10 = (float)(Mth.atan2(var2, var6) * 180.0F / (float)Math.PI);
            this.heading = this.tickCount < 3 ? var10 : this.heading + Mth.wrapDegrees(var10 - this.heading) * 0.5F;
         }

         this.spin = this.spin + (float)Math.min(38.0, var8 * 60.0);
      } else {
         float var11 = Math.round((this.spin - 90.0F) / 180.0F) * 180.0F + 90.0F;
         this.spin = this.spin + (var11 - this.spin) * 0.4F;
      }
   }

   private void clank(double var1, boolean var3) {
      long var4 = this.level().getGameTime();
      if (!(var1 < 0.08) && var4 - this.lastBounceSoundGameTime >= 3L) {
         SoundType var6 = var3 ? SoundType.GLASS : SoundType.METAL;
         this.level()
            .playSound(
               (Player)null,
               this.getX(),
               this.getY(),
               this.getZ(),
               var6.getHitSound(),
               SoundSource.BLOCKS,
               Mth.clamp(0.25F + (float)var1 * 1.7F, 0.25F, 1.0F),
               0.95F + this.random.nextFloat() * 0.25F
            );
         this.lastBounceSoundGameTime = var4;
      }
   }

   protected boolean canHitEntity(Entity var1) {
      return var1.isPickable() && var1 != this.letGoBy && !IvfFleet.hasHull(var1) && super.canHitEntity(var1);
   }

   private Vec3 burstPoint() {
      Vec3 var1 = this.position();
      double var2 = 0.5;

      for (Entity var5 : IvfFleet.hullsNear(this, this.getBoundingBox().inflate(0.5))) {
         double[] var6 = IvfFleet.hull(var5, var1.add(0.0, 0.02, 0.0), var1.add(0.0, 0.52, 0.0));
         if (var6 != null) {
            var2 = Math.min(var2, Math.max(0.03, var6[0] * 0.5 - 0.06));
         }
      }

      return var1.add(0.0, var2, 0.0);
   }

   private void explode() {
      Level var1 = this.level();
      if (!var1.isClientSide) {
         Vec3 var2 = this.position();
         if (var1 instanceof ServerLevel var3) {
            Object var4 = this.getOwner() != null ? this.getOwner() : this;
            GrenadeBalance.Config var5 = GrenadeBalance.config();
            float var6 = var5.centerDamage;
            float var7 = GrenadeBalance.soft(this.blastLethalRadius, var5.killRadiusCap, var5.beyondCapShare);
            float var8 = Math.max(var7 + 1.0F, GrenadeBalance.soft(this.blastMaxRadius, var5.reachCap, var5.beyondCapShare));
            AABB var9 = this.getBoundingBox().inflate(var8);
            List var10 = FLPVExplosions.off() ? List.of() : var1.getEntities(this, var9);
            Vec3 var11 = this.burstPoint();
            Iterator var12 = var10.iterator();

            label136:
            while (true) {
               Entity var13;
               while (true) {
                  if (!var12.hasNext()) {
                     MtsProjectileCompat.attackMultipartGrenadeBlast(this, this.getOwner(), var11, 4.0, 18.0F);
                     ExplosivesChannel.CHANNEL
                        .send(
                           PacketDistributor.NEAR.with(TargetPoint.p(var2.x, var2.y, var2.z, 320.0, var1.dimension())),
                           new GrenadeExplosionS2CPacket(var2.x, var2.y, var2.z, this.getExplosionProfile())
                        );
                     FLPVServerEvents.triggerExplosionSuppression(var3, var11, var8 * 2.5, 4.0F);
                     break label136;
                  }

                  var13 = (Entity)var12.next();
                  if (!var13.ignoreExplosion() && !this.isProtectedVehicle(var13)) {
                     if (!(var13 instanceof ServerPlayer var14)) {
                        break;
                     }

                     boolean var15 = var14 == this.getOwner();
                     boolean var16 = false;
                     if (this.getOwner() instanceof ServerPlayer var17) {
                        FLPVTeam var28 = FLPVTeams.teamOf(var14);
                        FLPVTeam var19 = FLPVTeams.teamOf(var17);
                        if (var28.isPlayable() && var28 == var19) {
                           var16 = true;
                        }
                     }

                     if (!var15 && !var16) {
                        break;
                     }

                     double var26 = var14.getX();
                     double var30 = var14.getZ();
                     boolean var21 = false;

                     for (MapBase var23 : FLPVBases.all()) {
                        if (var26 >= var23.minX() && var26 <= var23.maxX() && var30 >= var23.minZ() && var30 <= var23.maxZ()) {
                           var21 = true;
                           break;
                        }
                     }

                     if (!var21) {
                        break;
                     }
                  }
               }

               Vec3 var24 = var13.getBoundingBox().getCenter();
               double var25 = var24.distanceTo(var11);
               if (!(var25 > var8) && !MtsProjectileCompat.isExplosionShieldedByVehicle(var11, var13)) {
                  boolean var27 = false;
                  Vec3[] var29;
                  if (var13 instanceof LivingEntity var31) {
                     var29 = new Vec3[]{var31.position().add(0.0, 0.1, 0.0), var24, var31.position().add(0.0, var31.getEyeHeight(), 0.0)};
                  } else {
                     var29 = new Vec3[]{var24};
                  }

                  for (Vec3 var39 : var29) {
                     ClipContext var40 = new ClipContext(var11, var39, Block.COLLIDER, Fluid.NONE, this);
                     if (var1.clip(var40).getType() == Type.MISS) {
                        var27 = true;
                        break;
                     }
                  }

                  if (var27) {
                     float var33 = 0.0F;
                     if (var25 <= var7) {
                        var33 = var6;
                     } else {
                        float var35 = (float)((var25 - var7) / (var8 - var7));
                        var33 = var6 * (1.0F - var35);
                     }

                     if (var33 > 0.0F) {
                        var13.invulnerableTime = 0;
                        boolean var36 = var13.hurt(var1.damageSources().explosion(this, (Entity)var4), var33);
                        if (!var36 && var13.getRootVehicle() == var13) {
                           if (var4 instanceof Player var38 && FLPVDeathCause.calledAs(this).isEmpty()) {
                              var13.hurt(var1.damageSources().playerAttack(var38), var33);
                           } else {
                              var13.hurt(var1.damageSources().explosion(this, (Entity)var4), var33);
                           }
                        }
                     }
                  }
               }
            }
         }

         this.spawnShrapnel();
      }

      this.discard();
   }

   private byte getExplosionProfile() {
      Item var1 = this.getItem().getItem();
      if (var1 == Explosives.RGO.get() || var1 == Explosives.L109A2.get() || var1 == Explosives.F_1.get()) {
         return 2;
      } else {
         return (byte)(var1 != Explosives.RGN.get() && var1 != Explosives.M67.get() && var1 != Explosives.DM51A3.get() ? 0 : 1);
      }
   }

   private void spawnShrapnel() {
      Level var1 = this.level();
      Vec3 var2 = this.position();
      Vec3 var3 = this.burstPoint();
      Random var4 = new Random();
      if (var1 instanceof ServerLevel var5 && Explosives.debugMode) {
         var5.sendParticles(ParticleTypes.EXPLOSION, var2.x, var2.y, var2.z, 1, 0.0, 0.0, 0.0, 0.0);
      }

      for (int var24 = 0; var24 < this.shrapnelCount; var24++) {
         double var6 = var4.nextDouble();
         double var8 = var4.nextDouble();
         double var10 = (Math.PI * 2) * var6;
         double var12 = Math.acos(2.0 * var8 - 1.0);
         double var14 = Math.sin(var12) * Math.cos(var10);
         double var16 = Math.sin(var12) * Math.sin(var10);
         double var18 = Math.cos(var12);
         ShrapnelEntity var20 = new ShrapnelEntity(
            (EntityType<? extends ThrowableItemProjectile>)Explosives.SHRAPNEL_ENTITY.get(), var3.x, var3.y, var3.z, var1
         );
         if (this.getOwner() instanceof LivingEntity var22) {
            var20.setOwner(var22);
         }

         var20.setDamage(this.shrapnelDamage);
         var20.setMaxRange(this.shrapnelRange);
         var20.setStartPos(var2);
         float var25 = Math.max(0.4F, this.shrapnelSpeedCap);
         var20.shoot(var14, var16, var18, var25, 5.0F);
         FLPVDeathCause.passCalled(this, var20);
         var1.addFreshEntity(var20);
         if (var1 instanceof ServerLevel var23 && Explosives.debugMode) {
            var23.sendParticles(ParticleTypes.CRIT, var2.x, var2.y + 0.5, var2.z, 0, var14, var16, var18, 0.5);
         }
      }
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putInt("Fuse", this.fuse);
      var1.putBoolean("IsImpact", (Boolean)this.entityData.get(IS_IMPACT));
      var1.putInt("ShrapnelCount", this.shrapnelCount);
      var1.putFloat("ShrapnelDamage", this.shrapnelDamage);
      var1.putDouble("ShrapnelRange", this.shrapnelRange);
      var1.putFloat("ShrapnelSpeedCap", this.shrapnelSpeedCap);
      var1.putFloat("BlastLethal", this.blastLethalRadius);
      var1.putFloat("BlastMax", this.blastMaxRadius);
      var1.putBoolean("PopSoundPlayed", this.popSoundPlayed);
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      if (var1.contains("Fuse")) {
         this.fuse = var1.getInt("Fuse");
      }

      if (var1.contains("IsImpact")) {
         this.entityData.set(IS_IMPACT, var1.getBoolean("IsImpact"));
      }

      if (var1.contains("ShrapnelCount")) {
         this.shrapnelCount = var1.getInt("ShrapnelCount");
      }

      if (var1.contains("ShrapnelDamage")) {
         this.shrapnelDamage = var1.getFloat("ShrapnelDamage");
      }

      if (var1.contains("ShrapnelRange")) {
         this.shrapnelRange = var1.getDouble("ShrapnelRange");
      }

      if (var1.contains("ShrapnelSpeedCap")) {
         this.shrapnelSpeedCap = var1.getFloat("ShrapnelSpeedCap");
      }

      if (var1.contains("BlastLethal")) {
         this.blastLethalRadius = var1.getFloat("BlastLethal");
      }

      if (var1.contains("BlastMax")) {
         this.blastMaxRadius = var1.getFloat("BlastMax");
      }

      if (var1.contains("PopSoundPlayed")) {
         this.popSoundPlayed = var1.getBoolean("PopSoundPlayed");
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private boolean isProtectedVehicle(Entity var1) {
      if (var1 == null) {
         return false;
      } else {
         ResourceLocation var2 = ForgeRegistries.ENTITY_TYPES.getKey(var1.getType());
         if (var2 != null && var2.getNamespace().equals("mts") && var2.getPath().startsWith("builder_")) {
            return true;
         } else {
            try {
               for (Class var3 = var1.getClass(); var3 != null && var3 != Object.class; var3 = var3.getSuperclass()) {
                  String var4 = var3.getName().toLowerCase(Locale.ROOT);
                  if (var4.contains("superbwarfare") && var4.contains("vehicle")) {
                     return true;
                  }
               }
            } catch (Exception var5) {
            }

            return false;
         }
      }
   }

   private record Frame(Vec3 o, Vec3 x, Vec3 y, Vec3 z) {
      static GrenadeEntity.Frame of(Entity var0) {
         Vec3 var1 = IvfFleet.worldPoint(var0, 0.0, 0.0, 0.0);
         Vec3 var2 = IvfFleet.worldPoint(var0, 1.0, 0.0, 0.0);
         Vec3 var3 = IvfFleet.worldPoint(var0, 0.0, 1.0, 0.0);
         Vec3 var4 = IvfFleet.worldPoint(var0, 0.0, 0.0, 1.0);
         return var1 != null && var2 != null && var3 != null && var4 != null
            ? new GrenadeEntity.Frame(var1, var2.subtract(var1), var3.subtract(var1), var4.subtract(var1))
            : null;
      }

      Vec3 turn(Vec3 var1) {
         return this.x.scale(var1.x).add(this.y.scale(var1.y)).add(this.z.scale(var1.z));
      }

      Vec3 back(Vec3 var1) {
         return new Vec3(var1.dot(this.x), var1.dot(this.y), var1.dot(this.z));
      }
   }
}
