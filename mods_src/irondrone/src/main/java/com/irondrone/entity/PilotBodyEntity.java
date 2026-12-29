package com.irondrone.entity;

import com.irondrone.mission.OrionCamera;
import com.irondrone.registry.ModEntities;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class PilotBodyEntity extends LivingEntity {
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(PilotBodyEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    public static final int AREA = 5;
    private static final TicketType<UUID> TICKET = TicketType.create("irondrone_pilot_body", Comparator.<UUID>naturalOrder());
    private final NonNullList<ItemStack> hands = NonNullList.withSize(2, ItemStack.EMPTY);
    private final NonNullList<ItemStack> armor = NonNullList.withSize(4, ItemStack.EMPTY);
    private long area = Long.MIN_VALUE;

    public PilotBodyEntity(EntityType<? extends PilotBodyEntity> type, Level level) {
        super(type, level);
    }

    public static Builder createAttributes() {
        return LivingEntity.createLivingAttributes();
    }

    @Nullable
    public static PilotBodyEntity standIn(ServerPlayer player, boolean flying) {
        ServerLevel level = player.serverLevel();
        PilotBodyEntity body = new PilotBodyEntity((EntityType<? extends PilotBodyEntity>)ModEntities.PILOT_BODY.get(), level);
        body.entityData.set(DATA_OWNER, Optional.of(player.getUUID()));
        body.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        body.yHeadRot = body.yHeadRotO = player.getYHeadRot();
        body.yBodyRot = body.yBodyRotO = player.yBodyRot;

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            body.setItemSlot(slot, player.getItemBySlot(slot).copy());
        }

        body.setCustomName(player.getName());
        body.setNoGravity(flying);
        if (!level.addFreshEntity(body)) {
            return null;
        } else {
            body.area = player.chunkPosition().toLong();
            level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(body.area), 5, player.getUUID());
            return body;
        }
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER, Optional.empty());
    }

    @Nullable
    public UUID ownerId() {
        return (UUID)((Optional)this.entityData.get(DATA_OWNER)).orElse(null);
    }

    @Nullable
    private ServerPlayer owner() {
        UUID id = this.ownerId();
        return id != null && this.level() instanceof ServerLevel server ? server.getServer().getPlayerList().getPlayer(id) : null;
    }

    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount % 20 == 0) {
            ServerPlayer player = this.owner();
            if (player == null || !OrionCamera.standsFor(player, this)) {
                this.discard();
            }
        }
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isRemoved() && !this.isInvulnerableTo(source)) {
            ServerPlayer player = this.owner();
            if (player == null) {
                this.discard();
                return false;
            } else if (source.getEntity() instanceof Player by && !by.canHarmPlayer(player)) {
                return false;
            } else {
                OrionCamera.leave(player);
                if (!source.is(DamageTypes.GENERIC_KILL)) {
                    player.hurt(source, amount);
                }

                return true;
            }
        } else {
            return false;
        }
    }

    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.level() instanceof ServerLevel server) {
            UUID id = this.ownerId();
            if (this.area != Long.MIN_VALUE && id != null) {
                server.getChunkSource().removeRegionTicket(TICKET, new ChunkPos(this.area), 5, id);
                this.area = Long.MIN_VALUE;
            }

            ServerPlayer player = this.owner();
            if (reason.shouldDestroy() && player != null && OrionCamera.standsFor(player, this)) {
                OrionCamera.leave(player);
            }
        }
    }

    public boolean shouldBeSaved() {
        return false;
    }

    public Iterable<ItemStack> getArmorSlots() {
        return this.armor;
    }

    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return switch (slot.getType()) {
            case HAND -> (ItemStack)this.hands.get(slot.getIndex());
            case HUMANOID_ARMOR -> (ItemStack)this.armor.get(slot.getIndex());
            default -> ItemStack.EMPTY;
        };
    }

    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        switch (slot.getType()) {
            case HAND:
                this.hands.set(slot.getIndex(), stack);
                break;
            case HUMANOID_ARMOR:
                this.armor.set(slot.getIndex(), stack);
        }
    }

    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
