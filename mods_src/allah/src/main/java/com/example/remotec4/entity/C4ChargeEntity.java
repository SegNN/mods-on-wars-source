package com.example.remotec4.entity;

import com.example.remotec4.AllahMod;
import com.example.remotec4.api.collision.C4OBBAttachmentPose;
import com.example.remotec4.api.collision.C4OBBCollisionProviders;
import com.example.remotec4.api.collision.C4OBBHit;
import com.example.remotec4.item.C4Explosion;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class C4ChargeEntity extends ThrowableItemProjectile implements GeoEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ARMED = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STUCK_ENTITY = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> SUPPORT_BLOCK = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Byte> SUPPORT_FACE = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> OFFSET_X = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OFFSET_Y = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OFFSET_Z = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VEHICLE_NORMAL_X = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VEHICLE_NORMAL_Y = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VEHICLE_NORMAL_Z = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STUCK_YAW = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STUCK_PITCH = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<UUID>> VEHICLE_TARGET = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> VEHICLE_OBJECT = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> VEHICLE_PROVIDER = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Quaternionf> VEHICLE_ROTATION = SynchedEntityData.defineId(C4ChargeEntity.class, EntityDataSerializers.QUATERNION);
    private static final double SURFACE_OFFSET = 0.11177083333333333;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int missingVehicleTicks;
    private long detonationTime = -1L;

    public C4ChargeEntity(EntityType<? extends C4ChargeEntity> type, Level level) {
        super(type, level);
    }

    public C4ChargeEntity(Level level) {
        this((EntityType<? extends C4ChargeEntity>)AllahMod.C4_CHARGE_ENTITY.get(), level);
    }

    public C4ChargeEntity(Level level, LivingEntity owner) {
        this((EntityType<? extends C4ChargeEntity>)AllahMod.C4_CHARGE_ENTITY.get(), level);
        this.setPlacerUUID(owner.getUUID());
        this.setOwner(owner);
    }

    public void setPlacerUUID(UUID owner) {
        this.entityData.set(OWNER, Optional.ofNullable(owner));
    }

    public UUID getPlacerUUID() {
        return (UUID)((Optional)this.entityData.get(OWNER)).orElse(null);
    }

    public boolean isStuck() {
        return (Boolean)this.entityData.get(STUCK);
    }

    public boolean isArmed() {
        return (Boolean)this.entityData.get(ARMED);
    }

    public boolean isPickable() {
        return this.isStuck() && this.isAlive();
    }

    public float getStuckPitch() {
        return (Float)this.entityData.get(STUCK_PITCH);
    }

    public float getStuckYaw() {
        return (Float)this.entityData.get(STUCK_YAW);
    }

    public boolean isAttachedToEntity() {
        return this.isStuck() && (Integer)this.entityData.get(STUCK_ENTITY) >= 0;
    }

    @Nullable
    public Vec3 getEntityAttachmentRenderOffset(float partialTick) {
        if (!this.isAttachedToEntity()) {
            return null;
        } else {
            Entity target = this.level().getEntity((Integer)this.entityData.get(STUCK_ENTITY));
            if (target != null && target.isAlive()) {
                Vec3 targetPosition = new Vec3(
                    Mth.lerp(partialTick, target.xOld, target.getX()),
                    Mth.lerp(partialTick, target.yOld, target.getY()),
                    Mth.lerp(partialTick, target.zOld, target.getZ())
                );
                float targetYaw = Mth.rotLerp(partialTick, target.yRotO, target.getYRot());
                Vec3 chargePosition = new Vec3(
                    Mth.lerp(partialTick, this.xOld, this.getX()),
                    Mth.lerp(partialTick, this.yOld, this.getY()),
                    Mth.lerp(partialTick, this.zOld, this.getZ())
                );
                return targetPosition.add(rotateEntityLocalOffset(this.getAttachmentOffset(), targetYaw)).subtract(chargePosition);
            } else {
                return null;
            }
        }
    }

    public float getAttachedEntityYaw(float partialTick) {
        if (!this.isAttachedToEntity()) {
            return this.getStuckYaw();
        } else {
            Entity target = this.level().getEntity((Integer)this.entityData.get(STUCK_ENTITY));
            return target == null
                ? this.getStuckYaw()
                : Mth.rotLerp(partialTick, target.yRotO + this.getStuckYaw(), target.getYRot() + this.getStuckYaw());
        }
    }

    public boolean isVehicleAttached() {
        return ((Optional)this.entityData.get(VEHICLE_TARGET)).isPresent();
    }

    public boolean armForDetonation(long gameTime) {
        if (!this.level().isClientSide && this.isAlive() && (this.detonationTime < 0L || this.detonationTime > gameTime)) {
            this.detonationTime = gameTime;
            this.entityData.set(ARMED, true);
            return true;
        } else {
            return false;
        }
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && source.is(DamageTypeTags.IS_EXPLOSION)) {
            this.armForDetonation(this.level().getGameTime() + 1L);
            return false;
        } else {
            return super.hurt(source, amount);
        }
    }

    @Nullable
    public C4OBBAttachmentPose getVehicleAttachmentPose(float partialTick) {
        return this.entityData.get(VEHICLE_TARGET)
            .<C4OBBAttachmentPose>map(
                id -> C4OBBCollisionProviders.getPose(
                    ((String)this.entityData.get(VEHICLE_PROVIDER)).isEmpty() ? "immersive_vehicles" : (String)this.entityData.get(VEHICLE_PROVIDER),
                    this.level(),
                    id,
                    this.getAttachmentOffset(),
                    this.getVehicleNormal(),
                    (String)this.entityData.get(VEHICLE_OBJECT),
                    partialTick
                )
            )
            .orElse(null);
    }

    public Quaternionf getVehicleRotation(float partialTick) {
        C4OBBAttachmentPose pose = this.getVehicleAttachmentPose(partialTick);
        return pose != null ? pose.rotation() : new Quaternionf((Quaternionfc)this.entityData.get(VEHICLE_ROTATION));
    }

    private Vec3 getAttachmentOffset() {
        return new Vec3(
            ((Float)this.entityData.get(OFFSET_X)).floatValue(),
            ((Float)this.entityData.get(OFFSET_Y)).floatValue(),
            ((Float)this.entityData.get(OFFSET_Z)).floatValue()
        );
    }

    private Vec3 getVehicleNormal() {
        return new Vec3(
            ((Float)this.entityData.get(VEHICLE_NORMAL_X)).floatValue(),
            ((Float)this.entityData.get(VEHICLE_NORMAL_Y)).floatValue(),
            ((Float)this.entityData.get(VEHICLE_NORMAL_Z)).floatValue()
        );
    }

    protected Item getDefaultItem() {
        return (Item)AllahMod.C4_ITEM.get();
    }

    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER, Optional.empty());
        this.entityData.define(STUCK, false);
        this.entityData.define(ARMED, false);
        this.entityData.define(STUCK_ENTITY, -1);
        this.entityData.define(SUPPORT_BLOCK, BlockPos.ZERO);
        this.entityData.define(SUPPORT_FACE, (byte)-1);
        this.entityData.define(OFFSET_X, 0.0F);
        this.entityData.define(OFFSET_Y, 0.0F);
        this.entityData.define(OFFSET_Z, 0.0F);
        this.entityData.define(VEHICLE_NORMAL_X, 0.0F);
        this.entityData.define(VEHICLE_NORMAL_Y, 1.0F);
        this.entityData.define(VEHICLE_NORMAL_Z, 0.0F);
        this.entityData.define(STUCK_YAW, 0.0F);
        this.entityData.define(STUCK_PITCH, 0.0F);
        this.entityData.define(VEHICLE_TARGET, Optional.empty());
        this.entityData.define(VEHICLE_OBJECT, "");
        this.entityData.define(VEHICLE_PROVIDER, "");
        this.entityData.define(VEHICLE_ROTATION, new Quaternionf().rotationY((float) Math.PI));
    }

    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Placer")) {
            this.setPlacerUUID(tag.getUUID("Placer"));
        }

        this.detonationTime = tag.contains("DetonationTime") ? tag.getLong("DetonationTime") : -1L;
        this.entityData.set(ARMED, this.detonationTime >= 0L);
        this.entityData.set(STUCK, tag.getBoolean("Stuck"));
        this.entityData.set(STUCK_ENTITY, -1);
        this.entityData.set(SUPPORT_BLOCK, tag.contains("SupportBlock") ? BlockPos.of(tag.getLong("SupportBlock")) : BlockPos.ZERO);
        this.entityData.set(SUPPORT_FACE, tag.contains("SupportFace") ? tag.getByte("SupportFace") : -1);
        this.entityData.set(OFFSET_X, tag.getFloat("OffsetX"));
        this.entityData.set(OFFSET_Y, tag.getFloat("OffsetY"));
        this.entityData.set(OFFSET_Z, tag.getFloat("OffsetZ"));
        this.entityData.set(VEHICLE_NORMAL_X, tag.contains("VehicleNormalX") ? tag.getFloat("VehicleNormalX") : 0.0F);
        this.entityData.set(VEHICLE_NORMAL_Y, tag.contains("VehicleNormalY") ? tag.getFloat("VehicleNormalY") : 1.0F);
        this.entityData.set(VEHICLE_NORMAL_Z, tag.contains("VehicleNormalZ") ? tag.getFloat("VehicleNormalZ") : 0.0F);
        this.entityData.set(STUCK_YAW, tag.contains("StuckYaw") ? tag.getFloat("StuckYaw") : this.getYRot());
        this.entityData.set(STUCK_PITCH, tag.contains("StuckPitch") ? tag.getFloat("StuckPitch") : this.getXRot());
        this.entityData.set(VEHICLE_TARGET, tag.hasUUID("ImmersiveVehicle") ? Optional.of(tag.getUUID("ImmersiveVehicle")) : Optional.empty());
        this.entityData.set(VEHICLE_OBJECT, tag.getString("VehicleObject"));
        this.entityData.set(VEHICLE_PROVIDER, tag.getString("VehicleProvider"));
        if (tag.contains("VehicleRotation")) {
            CompoundTag rotation = tag.getCompound("VehicleRotation");
            Quaternionf quaternion = new Quaternionf(rotation.getFloat("X"), rotation.getFloat("Y"), rotation.getFloat("Z"), rotation.getFloat("W"));
            if (quaternion.lengthSquared() > 1.0E-6F) {
                this.entityData.set(VEHICLE_ROTATION, quaternion.normalize());
            }
        }

        this.noPhysics = (Boolean)this.entityData.get(STUCK);
        this.setNoGravity(this.noPhysics);
    }

    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.getPlacerUUID() != null) {
            tag.putUUID("Placer", this.getPlacerUUID());
        }

        if (this.detonationTime >= 0L) {
            tag.putLong("DetonationTime", this.detonationTime);
        }

        tag.putBoolean("Stuck", (Boolean)this.entityData.get(STUCK));
        if ((Byte)this.entityData.get(SUPPORT_FACE) >= 0) {
            tag.putLong("SupportBlock", ((BlockPos)this.entityData.get(SUPPORT_BLOCK)).asLong());
            tag.putByte("SupportFace", (Byte)this.entityData.get(SUPPORT_FACE));
        }

        tag.putFloat("OffsetX", (Float)this.entityData.get(OFFSET_X));
        tag.putFloat("OffsetY", (Float)this.entityData.get(OFFSET_Y));
        tag.putFloat("OffsetZ", (Float)this.entityData.get(OFFSET_Z));
        tag.putFloat("StuckYaw", (Float)this.entityData.get(STUCK_YAW));
        tag.putFloat("StuckPitch", (Float)this.entityData.get(STUCK_PITCH));
        this.entityData.get(VEHICLE_TARGET)
            .ifPresent(
                id -> {
                    tag.putUUID("ImmersiveVehicle", id);
                    if (!((String)this.entityData.get(VEHICLE_OBJECT)).isEmpty()) {
                        tag.putString("VehicleObject", (String)this.entityData.get(VEHICLE_OBJECT));
                    }

                    tag.putString(
                        "VehicleProvider",
                        ((String)this.entityData.get(VEHICLE_PROVIDER)).isEmpty()
                            ? "immersive_vehicles"
                            : (String)this.entityData.get(VEHICLE_PROVIDER)
                    );
                    tag.putFloat("VehicleNormalX", (Float)this.entityData.get(VEHICLE_NORMAL_X));
                    tag.putFloat("VehicleNormalY", (Float)this.entityData.get(VEHICLE_NORMAL_Y));
                    tag.putFloat("VehicleNormalZ", (Float)this.entityData.get(VEHICLE_NORMAL_Z));
                    Quaternionf quaternion = (Quaternionf)this.entityData.get(VEHICLE_ROTATION);
                    CompoundTag rotation = new CompoundTag();
                    rotation.putFloat("X", quaternion.x());
                    rotation.putFloat("Y", quaternion.y());
                    rotation.putFloat("Z", quaternion.z());
                    rotation.putFloat("W", quaternion.w());
                    tag.put("VehicleRotation", rotation);
                }
            );
    }

    public void tick() {
        if (!this.level().isClientSide && this.detonationTime >= 0L && this.level().getGameTime() >= this.detonationTime) {
            if (this.isVehicleAttached()) {
                this.updateVehicleAttachment();
            }

            C4Explosion.detonate(this);
        } else {
            if (!this.isStuck() && !this.level().isClientSide) {
                Vec3 start = this.position();
                Vec3 end = start.add(this.getDeltaMovement());
                HitResult ordinaryHit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (ordinaryHit instanceof EntityHitResult entityHit) {
                    end = entityHit.getEntity().getBoundingBox().inflate(0.3).clip(start, end).orElse(start);
                } else if (ordinaryHit.getType() != Type.MISS) {
                    end = ordinaryHit.getLocation();
                }

                C4OBBHit vehicleHit = C4OBBCollisionProviders.findHit(this.level(), start, end, 0.11177083333333333);
                if (vehicleHit != null) {
                    this.attachToVehicle(vehicleHit);
                }
            }

            if ((Boolean)this.entityData.get(STUCK)
                && !this.level().isClientSide
                && !this.isVehicleAttached()
                && (Integer)this.entityData.get(STUCK_ENTITY) < 0
                && !this.hasValidBlockSupport()) {
                this.entityData.set(STUCK, false);
                this.entityData.set(SUPPORT_FACE, (byte)-1);
                this.noPhysics = false;
                this.setNoGravity(false);
            }

            if ((Boolean)this.entityData.get(STUCK)) {
                this.noPhysics = true;
                this.setNoGravity(true);
                this.setDeltaMovement(Vec3.ZERO);
                super.tick();
                this.setRot((Float)this.entityData.get(STUCK_YAW), (Float)this.entityData.get(STUCK_PITCH));
                this.setDeltaMovement(0.0, 0.0, 0.0);
                if (this.isVehicleAttached()) {
                    this.updateVehicleAttachment();
                } else {
                    int targetId = (Integer)this.entityData.get(STUCK_ENTITY);
                    if (targetId >= 0) {
                        Entity target = this.level().getEntity(targetId);
                        if (target != null && target.isAlive()) {
                            Vec3 offset = rotateEntityLocalOffset(this.getAttachmentOffset(), target.getYRot());
                            this.setPos(target.getX() + offset.x, target.getY() + offset.y, target.getZ() + offset.z);
                        } else if (!this.level().isClientSide) {
                            this.entityData.set(STUCK_ENTITY, -1);
                        }
                    }
                }
            } else {
                super.tick();
            }
        }
    }

    private void attachToVehicle(C4OBBHit hit) {
        this.entityData.set(STUCK, true);
        this.entityData.set(STUCK_ENTITY, -1);
        this.entityData.set(SUPPORT_BLOCK, BlockPos.ZERO);
        this.entityData.set(SUPPORT_FACE, (byte)-1);
        this.entityData.set(OFFSET_X, (float)hit.localOffset().x);
        this.entityData.set(OFFSET_Y, (float)hit.localOffset().y);
        this.entityData.set(OFFSET_Z, (float)hit.localOffset().z);
        this.entityData.set(VEHICLE_NORMAL_X, (float)hit.localNormal().x);
        this.entityData.set(VEHICLE_NORMAL_Y, (float)hit.localNormal().y);
        this.entityData.set(VEHICLE_NORMAL_Z, (float)hit.localNormal().z);
        this.entityData.set(VEHICLE_TARGET, Optional.of(hit.targetId()));
        this.entityData.set(VEHICLE_OBJECT, hit.subTarget());
        this.entityData.set(VEHICLE_PROVIDER, hit.providerId());
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.missingVehicleTicks = 0;
        this.updateVehicleAttachment();
    }

    private void updateVehicleAttachment() {
        C4OBBAttachmentPose pose = this.getVehicleAttachmentPose(1.0F);
        if (pose != null) {
            this.missingVehicleTicks = 0;
            this.setPos(pose.position());
            if (!this.level().isClientSide) {
                this.entityData.set(VEHICLE_ROTATION, pose.rotation());
            }
        } else if (!this.level().isClientSide && ++this.missingVehicleTicks > 100) {
            this.entityData.set(VEHICLE_TARGET, Optional.empty());
            this.entityData.set(STUCK, false);
            this.noPhysics = false;
            this.setNoGravity(false);
            this.setDeltaMovement(0.0, -0.03, 0.0);
        }
    }

    protected boolean canHitEntity(Entity target) {
        return !this.isStuck() && !C4OBBCollisionProviders.isProxy(target) && super.canHitEntity(target);
    }

    protected void onHit(HitResult result) {
        if (!this.isStuck() && result.getType() != Type.MISS) {
            super.onHit(result);
            if (result instanceof BlockHitResult blockHit) {
                Vec3 normal = Vec3.atLowerCornerOf(blockHit.getDirection().getNormal());
                Vec3 anchor = blockHit.getLocation().add(normal.scale(0.11177083333333333));
                this.stick(anchor.x, anchor.y, anchor.z, normal, null, blockHit.getBlockPos(), blockHit.getDirection());
            } else if (result instanceof EntityHitResult entityHit) {
                Entity target = entityHit.getEntity();
                C4ChargeEntity.SurfaceContact contact = findSurfaceContact(target.getBoundingBox(), entityHit.getLocation());
                Vec3 anchor = contact.position().add(contact.normal().scale(0.11177083333333333));
                Vec3 normal = contact.normal();
                this.stick(anchor.x, anchor.y, anchor.z, normal, target, null, null);
            }
        }
    }

    private static C4ChargeEntity.SurfaceContact findSurfaceContact(AABB bounds, Vec3 hitLocation) {
        double x = Mth.clamp(hitLocation.x, bounds.minX, bounds.maxX);
        double y = Mth.clamp(hitLocation.y, bounds.minY, bounds.maxY);
        double z = Mth.clamp(hitLocation.z, bounds.minZ, bounds.maxZ);
        double[] distances = new double[]{
            x - bounds.minX, bounds.maxX - x, y - bounds.minY, bounds.maxY - y, z - bounds.minZ, bounds.maxZ - z
        };
        int face = 0;

        for (int i = 1; i < distances.length; i++) {
            if (distances[i] < distances[face]) {
                face = i;
            }
        }

        Vec3 position;
        Vec3 normal;
        switch (face) {
            case 0:
                normal = new Vec3(-1.0, 0.0, 0.0);
                position = new Vec3(bounds.minX, y, z);
                break;
            case 1:
                normal = new Vec3(1.0, 0.0, 0.0);
                position = new Vec3(bounds.maxX, y, z);
                break;
            case 2:
                normal = new Vec3(0.0, -1.0, 0.0);
                position = new Vec3(x, bounds.minY, z);
                break;
            case 3:
                normal = new Vec3(0.0, 1.0, 0.0);
                position = new Vec3(x, bounds.maxY, z);
                break;
            case 4:
                normal = new Vec3(0.0, 0.0, -1.0);
                position = new Vec3(x, y, bounds.minZ);
                break;
            default:
                normal = new Vec3(0.0, 0.0, 1.0);
                position = new Vec3(x, y, bounds.maxZ);
        }

        return new C4ChargeEntity.SurfaceContact(position, normal);
    }

    private static Vec3 rotateEntityLocalOffset(Vec3 offset, float yawDegrees) {
        return offset.yRot((float)Math.toRadians(-yawDegrees));
    }

    private boolean hasValidBlockSupport() {
        byte face = (Byte)this.entityData.get(SUPPORT_FACE);
        if (face >= 0 && face < Direction.values().length) {
            BlockPos support = (BlockPos)this.entityData.get(SUPPORT_BLOCK);
            Direction direction = Direction.values()[face];
            return this.level().getBlockState(support).isFaceSturdy(this.level(), support, direction);
        } else {
            return true;
        }
    }

    private void stick(double x, double y, double z, Vec3 normal, Entity target, @Nullable BlockPos supportBlock, @Nullable Direction supportFace) {
        this.setPos(x, y, z);
        this.setDeltaMovement(0.0, 0.0, 0.0);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.entityData.set(STUCK, true);
        this.entityData.set(VEHICLE_TARGET, Optional.empty());
        this.entityData.set(VEHICLE_OBJECT, "");
        this.entityData.set(VEHICLE_PROVIDER, "");
        this.entityData.set(STUCK_ENTITY, target == null ? -1 : target.getId());
        this.entityData.set(SUPPORT_BLOCK, supportBlock == null ? BlockPos.ZERO : supportBlock);
        this.entityData.set(SUPPORT_FACE, supportFace == null ? -1 : (byte)supportFace.ordinal());
        if (target != null) {
            Vec3 worldOffset = new Vec3(x - target.getX(), y - target.getY(), z - target.getZ());
            Vec3 localOffset = worldOffset.yRot((float)Math.toRadians(target.getYRot()));
            this.entityData.set(OFFSET_X, (float)localOffset.x);
            this.entityData.set(OFFSET_Y, (float)localOffset.y);
            this.entityData.set(OFFSET_Z, (float)localOffset.z);
        }

        Vec3 facing = normal.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : normal.normalize();
        float pitch = facing.y > 0.5 ? 0.0F : (facing.y < -0.5 ? 180.0F : 90.0F);
        float yaw = Math.abs(facing.y) > 0.5 ? 0.0F : (float)Math.toDegrees(Math.atan2(facing.x, -facing.z));
        if (target != null && Math.abs(facing.y) <= 0.5) {
            yaw = Mth.wrapDegrees(yaw - target.getYRot());
        }

        this.entityData.set(STUCK_YAW, yaw);
        this.entityData.set(STUCK_PITCH, pitch);
        this.setRot(yaw, pitch);
    }

    protected void onHitEntity(EntityHitResult result) {
    }

    protected void onHitBlock(BlockHitResult result) {
    }

    public void registerControllers(ControllerRegistrar controllers) {
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    private record SurfaceContact(Vec3 position, Vec3 normal) {
    }
}
