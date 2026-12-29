package com.irondrone.entity;

import com.google.common.collect.MapMaker;
import com.irondrone.client.ClientHooks;
import com.irondrone.menu.StoreMenu;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ContainerEntity extends Entity implements GeoEntity, Packable, Building, Nettable {
    public static final float LENGTH = 6.0625F;
    public static final float WIDTH = 2.4375F;
    public static final float HEIGHT = 2.5625F;
    public static final double DOORWAY = 4.5;
    public static final int MIN_RANGE = 32;
    public static final int MAX_RANGE = 2560;
    public static final int RANGE_STEP = 16;
    public static final int SUPPLY_RANGE = 512;
    public static final int SLOTS = 27;
    private static final float HEALTH = 40.0F;
    private static final float SETS_OFF = 4.0F;
    private static final int MOST_FELT = 256;
    private static final int COOK_TICKS = 160;
    public static final Set<ContainerEntity> LOADED = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    private static final float[] ALONG = new float[]{-1.8125F, 0.0F, 1.8125F};
    private static final EntityDataAccessor<Boolean> DATA_NET = SynchedEntityData.defineId(ContainerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_GOING_UP = SynchedEntityData.defineId(ContainerEntity.class, EntityDataSerializers.INT);
    private final HullPart<ContainerEntity>[] parts;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int netOff;
    private int seenGoingUp = -1;
    @Nullable
    private UUID owner;
    private int range = 512;
    private final SimpleContainer store = new SimpleContainer(27) {
        public boolean stillValid(Player player) {
            return !ContainerEntity.this.isRemoved() && ContainerEntity.this.cooking < 0 && player.distanceToSqr(ContainerEntity.this) < 100.0;
        }

        public void startOpen(Player player) {
            ContainerEntity.this.level()
                .playSound(
                    null,
                    ContainerEntity.this.getX(),
                    ContainerEntity.this.getY() + 1.0,
                    ContainerEntity.this.getZ(),
                    SoundEvents.IRON_DOOR_OPEN,
                    SoundSource.BLOCKS,
                    0.8F,
                    0.8F
                );
        }

        public void stopOpen(Player player) {
            ContainerEntity.this.level()
                .playSound(
                    null,
                    ContainerEntity.this.getX(),
                    ContainerEntity.this.getY() + 1.0,
                    ContainerEntity.this.getZ(),
                    SoundEvents.IRON_DOOR_CLOSE,
                    SoundSource.BLOCKS,
                    0.8F,
                    0.8F
                );
        }
    };
    private float damage;
    private int cooking = -1;
    private int burning;

    public ContainerEntity(EntityType<? extends ContainerEntity> type, Level level) {
        super(type, level);
        this.parts = new HullPart[ALONG.length];

        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i] = new HullPart<>(this, ALONG[i], 0.0, 2.4375F, 2.5625F);
        }

        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        this.noPhysics = true;
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_NET, false);
        builder.define(DATA_GOING_UP, -1);
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_NET.equals(key) && this.level().isClientSide && !this.netted()) {
            this.netOff = 24;
        }

        if (DATA_GOING_UP.equals(key) && this.level().isClientSide && (Integer)this.entityData.get(DATA_GOING_UP) >= 0 && this.seenGoingUp < 0) {
            this.seenGoingUp = 0;
            if (this.tickCount > 2) {
                ClientHooks.cookOffStart(this);
            }
        }
    }

    @Override
    public boolean netted() {
        return (Boolean)this.entityData.get(DATA_NET);
    }

    @Override
    public void setNetted(boolean on) {
        this.entityData.set(DATA_NET, on);
    }

    @Override
    public boolean netComingOff() {
        return this.netOff > 0;
    }

    public void tick() {
        super.tick();
        if (this.netOff > 0) {
            this.netOff--;
        }

        this.placeParts();
        if (this.level().isClientSide && this.seenGoingUp >= 0) {
            ClientHooks.cookOffTick(this, ++this.seenGoingUp);
        }

        if (this.level() instanceof ServerLevel server) {
            if (this.cooking >= 0) {
                this.cookOffTick();
                return;
            }

            if (this.tickCount % 20 == 0) {
                AirDefenceSites.get(server.getServer()).update(this, (byte)11, this.crates(), this.owner, this.range);
            }
        }
    }

    @Nullable
    public UUID owner() {
        return this.owner;
    }

    public int range() {
        return this.range;
    }

    public void setRange(int blocks) {
        this.range = Mth.clamp(Math.round(blocks / 16.0F) * 16, 32, 2560);
        if (this.level() instanceof ServerLevel server) {
            AirDefenceSites.get(server.getServer()).update(this, (byte)11, this.crates(), this.owner, this.range);
        }
    }

    @Override
    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public SimpleContainer store() {
        return this.store;
    }

    public int crates() {
        return this.store.countItem((Item)ModItems.AMMO_CRATE.get());
    }

    public void takeCrate() {
        for (int i = 26; i >= 0; i--) {
            if (this.store.getItem(i).is((Item)ModItems.AMMO_CRATE.get())) {
                this.store.removeItem(i, 1);
                return;
            }
        }
    }

    public void openStore(Player player) {
        if (this.cooking < 0) {
            ContainerData reach = new ContainerData() {
                public int get(int index) {
                    return ContainerEntity.this.range;
                }

                public void set(int index, int value) {
                    ContainerEntity.this.setRange(value);
                }

                public int getCount() {
                    return 1;
                }
            };
            player.openMenu(
                new SimpleMenuProvider(
                    (id, inventory, p) -> new StoreMenu(id, inventory, this.store, reach), Component.translatable("container.irondrone.depot")
                )
            );
        }
    }

    public float goingUpSize() {
        return (float)Math.sqrt(Math.min(Math.max((Integer)this.entityData.get(DATA_GOING_UP), 0), 256) / 256.0F);
    }

    public int goingUpTicks() {
        return 160 + Math.min(Math.max((Integer)this.entityData.get(DATA_GOING_UP), 0), 256) / 2;
    }

    public boolean cookingOff() {
        return this.cooking >= 0;
    }

    private void cookOff() {
        this.cooking = 0;
        this.burning = this.crates();
        this.store.removeItemType((Item)ModItems.AMMO_CRATE.get(), this.burning);
        this.entityData.set(DATA_GOING_UP, this.burning);
        float size = this.goingUpSize();
        this.crater(this.position(), 3.5 + 6.5 * size);
        this.blast(this.position().add(0.0, 1.3, 0.0), 4.0F + 2.0F * size, 4.0F + 3.0F * size);
    }

    private void crater(Vec3 at, double r) {
        BlockPos c = BlockPos.containing(at);
        int n = Mth.ceil(r);

        for (BlockPos p : BlockPos.betweenClosed(c.offset(-n, -n, -n), c.offset(n, n, n))) {
            double dx = p.getX() + 0.5 - at.x;
            double dy = p.getY() + 0.5 - at.y;
            double dz = p.getZ() + 0.5 - at.z;
            double d = Math.sqrt(dx * dx + dz * dz + dy * dy * (dy < 0.0 ? 4.0 : 2.25));
            if (!(d > r * (0.85 + 0.2 * this.random.nextDouble()))) {
                BlockState s = this.level().getBlockState(p);
                if (!s.isAir()
                    && s.getFluidState().isEmpty()
                    && !(s.getDestroySpeed(this.level(), p) < 0.0F)
                    && !(s.getBlock().getExplosionResistance() >= 600.0F)) {
                    this.level().setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private void cookOffTick() {
        this.cooking++;
        int felt = Math.min(this.burning, 256);
        int last = this.goingUpTicks();
        if (this.cooking < last) {
            float fade = 1.0F - (float)this.cooking / last;
            if (this.random.nextFloat() < (0.015F + felt * 1.0E-4F) * fade) {
                HullPart<ContainerEntity> part = this.parts[this.random.nextInt(this.parts.length)];
                float power = 1.0F + this.random.nextFloat() * 1.5F;
                this.blast(part.position().add(0.0, 0.8, 0.0), power, power);
            }
        } else {
            for (int i = 0; i < 27; i++) {
                this.spawnAtLocation(this.store.removeItemNoUpdate(i));
            }

            this.discard();
        }
    }

    private void blast(Vec3 c, float power, float seen) {
        this.level()
            .explode(
                this,
                null,
                new WarheadBlast(1.0F),
                c.x,
                c.y,
                c.z,
                power,
                true,
                ExplosionInteraction.TNT,
                (ParticleOptions)ModParticles.FLASH.get(),
                (ParticleOptions)ModParticles.FLASH.get(),
                ModSounds.SILENT
            );
        BlastWave.blast((ServerLevel)this.level(), c, power);
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.blast(c.x, c.y, c.z, seen, true), new CustomPacketPayload[0]
        );
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide) {
            LOADED.add(this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!this.level().isClientSide) {
            LOADED.remove(this);
        }

        if (this.getRemovalReason() != null && this.getRemovalReason().shouldDestroy() && this.level() instanceof ServerLevel server) {
            AirDefenceSites.get(server.getServer()).remove(this.getUUID());
        }
    }

    private void placeParts() {
        double a = Math.toRadians(90.0F - this.getYRot());
        double c = Math.cos(a);
        double s = Math.sin(a);

        for (int i = 0; i < this.parts.length; i++) {
            Vec3 p = new Vec3(this.getX() + ALONG[i] * c, this.getY(), this.getZ() - ALONG[i] * s);
            this.parts[i].setOldPosAndRot();
            this.parts[i].setPos(p.x, p.y, p.z);
        }
    }

    @Override
    public boolean hasRoom() {
        this.placeParts();

        for (HullPart<ContainerEntity> part : this.parts) {
            if (!this.level().noCollision(part.getBoundingBox().move(0.0, 0.5, 0.0).deflate(0.01))) {
                return false;
            }
        }

        return true;
    }

    public boolean isMultipartEntity() {
        return true;
    }

    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) {
            for (int i = 0; i < this.parts.length; i++) {
                this.parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public void packUp() {
        if (this.cooking < 0) {
            for (int i = 0; i < 27; i++) {
                this.spawnAtLocation(this.store.removeItemNoUpdate(i));
            }

            this.spawnAtLocation(new ItemStack((ItemLike)ModItems.CONTAINER_CAMO.get()));
            if (this.netted()) {
                this.spawnAtLocation(new ItemStack((ItemLike)ModItems.CAMO_NET.get()));
            }

            this.discard();
        }
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && this.cooking < 0 && !this.isRemoved() && this.crates() > 0) {
            boolean blast = source.is(DamageTypeTags.IS_EXPLOSION);
            if (!blast && !source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.IS_PROJECTILE)) {
                return false;
            } else {
                this.damage += amount;
                if (blast && amount >= 4.0F || this.damage >= 40.0F) {
                    this.cookOff();
                }

                return true;
            }
        } else {
            return false;
        }
    }

    public boolean isPickable() {
        return !this.isRemoved();
    }

    public ItemStack getPickResult() {
        return new ItemStack((ItemLike)ModItems.CONTAINER_CAMO.get());
    }

    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(3.53125, 2.0, 3.53125);
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 768.0 * getViewScale();
        return distance < range * range;
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_NET, tag.getBoolean("CamoNet"));
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.range = tag.contains("Range") ? Mth.clamp(tag.getInt("Range"), 32, 2560) : 512;
        this.store.clearContent();
        this.store.fromTag(tag.getList("Store", 10), this.registryAccess());
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("CamoNet", this.netted());
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }

        tag.putInt("Range", this.range);
        tag.put("Store", this.store.createTag(this.registryAccess()));
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(CamoNet.controller(this, "container_camo"));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
