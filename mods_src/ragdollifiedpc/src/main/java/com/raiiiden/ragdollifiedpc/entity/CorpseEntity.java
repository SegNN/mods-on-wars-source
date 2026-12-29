package com.raiiiden.ragdollifiedpc.entity;

import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollified.compat.CuriosCompat.WornCurio;
import com.raiiiden.ragdollifiedpc.compat.RummageCompat;
import com.raiiiden.ragdollifiedpc.config.CorpseConfig;
import com.raiiiden.ragdollifiedpc.menu.CorpseMenu;
import com.raiiiden.ragdollifiedpc.server.PendingCorpse;
import com.raiiiden.ragdollifiedpc.server.PendingCorpseStore;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class CorpseEntity extends Entity {
    public static final int VANILLA_SLOTS = 41;
    private static final EntityDataAccessor<CompoundTag> RENDER_DATA = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private SimpleContainer inventory = RummageCompat.createCorpseContainer(41, this);
    private final List<String> curioSlotIds = new ArrayList<>();
    private int storedXp = 0;
    private UUID ownerUUID;
    private UUID corpseId;
    private String ownerName = "";
    private int ragdollEntityId = -1;
    private RagdollTransform[] cachedPose = null;
    private CompoundTag cachedPoseSource = null;
    private List<WornCurio> cachedCurios = null;
    private CompoundTag cachedCuriosSource = null;
    private boolean suppressPersistentSync = false;

    public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
        this.setNoGravity(false);
    }

    public void initCorpse(
        UUID owner,
        UUID corpseId,
        String name,
        int ragdollEntityId,
        List<ItemStack> vanillaItems,
        List<ItemStack> curioStacks,
        List<String> curioIds,
        int xp,
        ItemStack helmet,
        ItemStack chest,
        ItemStack legs,
        ItemStack boots
    ) {
        this.ownerUUID = owner;
        this.corpseId = corpseId;
        this.ownerName = name != null ? name : "";
        this.ragdollEntityId = ragdollEntityId;
        this.storedXp = xp;
        this.curioSlotIds.clear();
        this.curioSlotIds.addAll(curioIds);
        this.inventory = RummageCompat.createCorpseContainer(41 + curioStacks.size(), this);

        for (int i = 0; i < 41 && i < vanillaItems.size(); i++) {
            ItemStack s = vanillaItems.get(i);
            this.inventory.setItem(i, s == null ? ItemStack.EMPTY : s);
        }

        for (int i = 0; i < curioStacks.size(); i++) {
            ItemStack s = curioStacks.get(i);
            this.inventory.setItem(41 + i, s == null ? ItemStack.EMPTY : s);
        }

        this.attachInventoryListener();
        this.rebuildRenderData(false, null, helmet, chest, legs, boots);
    }

    public void applyPose(RagdollTransform[] relativeTransforms) {
        CompoundTag data = ((CompoundTag)this.getEntityData().get(RENDER_DATA)).copy();
        ListTag pose = new ListTag();

        for (int i = 0; i < 10; i++) {
            RagdollTransform t = relativeTransforms != null && i < relativeTransforms.length ? relativeTransforms[i] : null;
            CompoundTag c = new CompoundTag();
            if (t != null) {
                c.putFloat("px", t.position.x);
                c.putFloat("py", t.position.y);
                c.putFloat("pz", t.position.z);
                c.putFloat("qx", t.rotation.x);
                c.putFloat("qy", t.rotation.y);
                c.putFloat("qz", t.rotation.z);
                c.putFloat("qw", t.rotation.w);
            }

            pose.add(c);
        }

        data.put("Pose", pose);
        data.putBoolean("Posed", true);
        this.getEntityData().set(RENDER_DATA, data);
    }

    public void addStoredXp(int amount) {
        if (amount > 0) {
            this.storedXp += amount;
            this.syncPersistentRecord();
        }
    }

    public void markPosedFlat() {
        CompoundTag data = this.getRenderData().copy();
        data.putBoolean("Posed", true);
        data.remove("Pose");
        this.getEntityData().set(RENDER_DATA, data);
    }

    private void rebuildRenderData(boolean posed, @Nullable ListTag pose, ItemStack helmet, ItemStack chest, ItemStack legs, ItemStack boots) {
        CompoundTag data = new CompoundTag();
        if (this.ownerUUID != null) {
            data.putUUID("Owner", this.ownerUUID);
        }

        if (this.corpseId != null) {
            data.putUUID("CorpseId", this.corpseId);
        }

        data.putString("Name", this.ownerName);
        data.putInt("RagdollId", this.ragdollEntityId);
        data.putBoolean("Posed", posed);
        if (pose != null) {
            data.put("Pose", pose);
        }

        data.put("Helmet", saveStack(helmet));
        data.put("Chest", saveStack(chest));
        data.put("Legs", saveStack(legs));
        data.put("Boots", saveStack(boots));
        data.put("Curios", this.buildCuriosTag());
        this.getEntityData().set(RENDER_DATA, data);
    }

    private void refreshRenderEquipment() {
        if (!this.level().isClientSide) {
            CompoundTag data = this.getRenderData().copy();
            boolean changed = false;
            changed |= putStackIfChanged(data, "Helmet", this.inventory.getItem(39));
            changed |= putStackIfChanged(data, "Chest", this.inventory.getItem(38));
            changed |= putStackIfChanged(data, "Legs", this.inventory.getItem(37));
            changed |= putStackIfChanged(data, "Boots", this.inventory.getItem(36));
            ListTag curios = this.buildCuriosTag();
            if (!curios.equals(data.getList("Curios", 10))) {
                data.put("Curios", curios);
                changed = true;
            }

            if (changed) {
                this.getEntityData().set(RENDER_DATA, data);
            }
        }
    }

    private static boolean putStackIfChanged(CompoundTag data, String key, ItemStack stack) {
        CompoundTag saved = saveStack(stack);
        if (saved.equals(data.getCompound(key))) {
            return false;
        } else {
            data.put(key, saved);
            return true;
        }
    }

    private ListTag buildCuriosTag() {
        ListTag curios = new ListTag();

        for (int i = 0; i < this.curioSlotIds.size(); i++) {
            ItemStack stack = this.inventory.getItem(41 + i);
            if (!stack.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putString("Id", this.curioSlotIds.get(i));
                entry.put("Item", saveStack(stack));
                curios.add(entry);
            }
        }

        return curios;
    }

    private static CompoundTag saveStack(ItemStack stack) {
        return (stack == null ? ItemStack.EMPTY : stack).save(new CompoundTag());
    }

    public CompoundTag getRenderData() {
        return (CompoundTag)this.getEntityData().get(RENDER_DATA);
    }

    public boolean isPosed() {
        return this.getRenderData().getBoolean("Posed");
    }

    @Nullable
    public UUID getOwnerUUID() {
        CompoundTag d = this.getRenderData();
        return d.hasUUID("Owner") ? d.getUUID("Owner") : this.ownerUUID;
    }

    @Nullable
    public UUID getCorpseId() {
        CompoundTag d = this.getRenderData();
        return d.hasUUID("CorpseId") ? d.getUUID("CorpseId") : this.corpseId;
    }

    public int getRagdollEntityId() {
        CompoundTag d = this.getRenderData();
        return d.contains("RagdollId") ? d.getInt("RagdollId") : -1;
    }

    public ItemStack getArmor(String key) {
        CompoundTag d = this.getRenderData();
        return d.contains(key) ? ItemStack.of(d.getCompound(key)) : ItemStack.EMPTY;
    }

    public List<WornCurio> getWornCurios() {
        CompoundTag d = this.getRenderData();
        if (this.cachedCurios != null && d.equals(this.cachedCuriosSource)) {
            return this.cachedCurios;
        } else {
            List<WornCurio> out = new ArrayList<>();
            ListTag list = d.getList("Curios", 10);

            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                ItemStack stack = ItemStack.of(entry.getCompound("Item"));
                if (!stack.isEmpty()) {
                    out.add(new WornCurio(entry.getString("Id"), 0, false, true, stack));
                }
            }

            this.cachedCurios = List.copyOf(out);
            this.cachedCuriosSource = d.copy();
            return this.cachedCurios;
        }
    }

    @Nullable
    public RagdollTransform[] getCorpsePose() {
        CompoundTag d = this.getRenderData();
        if (!d.getBoolean("Posed") || !d.contains("Pose")) {
            return null;
        } else if (this.cachedPose != null && d.equals(this.cachedPoseSource)) {
            return this.cachedPose;
        } else {
            ListTag pose = d.getList("Pose", 10);
            RagdollTransform[] out = new RagdollTransform[10];

            for (int i = 0; i < 10 && i < pose.size(); i++) {
                CompoundTag c = pose.getCompound(i);
                if (!c.isEmpty()) {
                    out[i] = new RagdollTransform(
                        i,
                        new Vector3f(c.getFloat("px"), c.getFloat("py"), c.getFloat("pz")),
                        new Quat4f(c.getFloat("qx"), c.getFloat("qy"), c.getFloat("qz"), c.getFloat("qw"))
                    );
                }
            }

            this.cachedPose = out;
            this.cachedPoseSource = d.copy();
            return out;
        }
    }

    public SimpleContainer getInventory() {
        return this.inventory;
    }

    public List<String> getCurioSlotIds() {
        return this.curioSlotIds;
    }

    public int getCurioCount() {
        return this.curioSlotIds.size();
    }

    protected void defineSynchedData() {
        this.getEntityData().define(RENDER_DATA, new CompoundTag());
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        } else {
            if (player instanceof ServerPlayer sp) {
                NetworkHooks.openScreen(
                    sp,
                    new SimpleMenuProvider((id, playerInv, p) -> new CorpseMenu(id, playerInv, this.inventory, this.curioSlotIds), this.getDisplayName()),
                    buf -> {
                        buf.writeVarInt(this.curioSlotIds.size());

                        for (String slotId : this.curioSlotIds) {
                            buf.writeUtf(slotId);
                        }
                    }
                );
            }

            return InteractionResult.CONSUME;
        }
    }

    public Component getDisplayName() {
        String name = this.getRenderData().getString("Name");
        return name != null && !name.isEmpty()
            ? Component.translatable("gui.ragdollifiedpc.corpse_compass.title", new Object[]{name})
            : Component.translatable("entity.ragdollifiedpc.corpse");
    }

    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            if (this.corpseId != null && this.level() instanceof ServerLevel server) {
                PendingCorpseStore store = PendingCorpseStore.get(server.getServer().overworld());
                if (store.removedCorpseIds.contains(this.corpseId)) {
                    this.discard();
                    return;
                }

                if (!store.materialized.containsKey(this.corpseId)) {
                    this.syncPersistentRecord();
                }
            }

            this.tickPhysics();
            if (this.tickCount >= CorpseConfig.getExpiryTicks()) {
                this.dropLoot();
                this.releaseXpAndDiscard();
            } else {
                if (this.inventory.isEmpty()) {
                    this.releaseXpAndDiscard();
                }
            }
        }
    }

    private void tickPhysics() {
        Vec3 m = this.getDeltaMovement();
        if (this.isInWater()) {
            double lift = this.isUnderWater() ? 0.03 : -0.004;
            m = new Vec3(m.x, Math.min(m.y + lift, 0.06), m.z).multiply(0.9, 0.9, 0.9);
        } else if (!this.isNoGravity()) {
            m = m.add(0.0, -0.04, 0.0);
        }

        this.setDeltaMovement(m);
        this.move(MoverType.SELF, this.getDeltaMovement());
        m = this.getDeltaMovement();
        if (this.onGround()) {
            m = new Vec3(m.x * 0.6, Math.max(m.y, 0.0), m.z * 0.6);
        }

        m = m.multiply(0.98, 0.98, 0.98);
        double eps = 0.001;
        m = new Vec3(
            Math.abs(m.x) < eps ? 0.0 : m.x, Math.abs(m.y) < eps ? 0.0 : m.y, Math.abs(m.z) < eps ? 0.0 : m.z
        );
        this.setDeltaMovement(m);
    }

    private void dropLoot() {
        if (!this.level().isClientSide) {
            Containers.dropContents(this.level(), this, this.inventory);
        }
    }

    public void retrieveInto(ServerPlayer target) {
        if (!this.level().isClientSide) {
            this.suppressPersistentSync = true;

            for (int i = 0; i < this.inventory.getContainerSize(); i++) {
                ItemStack s = this.inventory.getItem(i);
                if (!s.isEmpty()) {
                    ItemStack give = s.copy();
                    if (!target.getInventory().add(give)) {
                        target.drop(give, false);
                    }

                    this.inventory.setItem(i, ItemStack.EMPTY);
                }
            }

            if (this.storedXp > 0) {
                target.giveExperiencePoints(this.storedXp);
                this.storedXp = 0;
            }

            this.markPersistentRemoved();
            this.discard();
        }
    }

    private void releaseXpAndDiscard() {
        if (this.storedXp > 0 && this.level() instanceof ServerLevel server) {
            ExperienceOrb.award(server, this.position(), this.storedXp);
            this.storedXp = 0;
        }

        this.markPersistentRemoved();
        this.discard();
    }

    public boolean isPickable() {
        return !this.isRemoved();
    }

    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(1.5);
    }

    public boolean isPushable() {
        return false;
    }

    protected boolean canRide(Entity vehicle) {
        return false;
    }

    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.dropLoot();
            this.releaseXpAndDiscard();
            return true;
        } else {
            return false;
        }
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUUID = tag.getUUID("Owner");
        }

        if (tag.hasUUID("CorpseId")) {
            this.corpseId = tag.getUUID("CorpseId");
        }

        this.ownerName = tag.getString("Name");
        this.storedXp = tag.getInt("StoredXp");
        this.curioSlotIds.clear();
        ListTag ids = tag.getList("CurioIds", 8);

        for (int i = 0; i < ids.size(); i++) {
            this.curioSlotIds.add(ids.getString(i));
        }

        this.inventory = RummageCompat.createCorpseContainer(41 + this.curioSlotIds.size(), this);
        this.inventory.fromTag(tag.getList("Items", 10));
        RummageCompat.load(tag, this.inventory);
        this.attachInventoryListener();
        if (tag.contains("RenderData")) {
            this.getEntityData().set(RENDER_DATA, tag.getCompound("RenderData"));
        }

        if (!this.isPosed()) {
            this.markPosedFlat();
        }
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUUID != null) {
            tag.putUUID("Owner", this.ownerUUID);
        }

        if (this.corpseId != null) {
            tag.putUUID("CorpseId", this.corpseId);
        }

        tag.putString("Name", this.ownerName);
        tag.putInt("StoredXp", this.storedXp);
        tag.put("Items", this.inventory.createTag());
        ListTag ids = new ListTag();

        for (String slotId : this.curioSlotIds) {
            ids.add(StringTag.valueOf(slotId));
        }

        tag.put("CurioIds", ids);
        tag.put("RenderData", this.getRenderData().copy());
        RummageCompat.save(tag, this.inventory);
    }

    private void attachInventoryListener() {
        this.inventory.addListener(container -> {
            this.refreshRenderEquipment();
            this.syncPersistentRecord();
        });
    }

    private void syncPersistentRecord() {
        if (!this.suppressPersistentSync && this.corpseId != null && this.ownerUUID != null && this.level() instanceof ServerLevel server) {
            PendingCorpseStore store = PendingCorpseStore.get(server.getServer().overworld());
            if (!store.removedCorpseIds.contains(this.corpseId)) {
                PendingCorpse record = new PendingCorpse();
                record.owner = this.ownerUUID;
                record.corpseId = this.corpseId;
                record.name = this.ownerName;
                record.dimension = this.level().dimension();
                record.deathPos = this.position();
                record.deathEntityId = this.getRagdollEntityId();
                record.storedXp = this.storedXp;

                for (int i = 0; i < 41; i++) {
                    record.items.add(this.inventory.getItem(i).copy());
                }

                for (int i = 41; i < this.inventory.getContainerSize(); i++) {
                    record.curioStacks.add(this.inventory.getItem(i).copy());
                }

                record.curioIds.addAll(this.curioSlotIds);
                record.helmet = this.getArmor("Helmet").copy();
                record.chest = this.getArmor("Chest").copy();
                record.legs = this.getArmor("Legs").copy();
                record.boots = this.getArmor("Boots").copy();
                store.materialized.put(this.corpseId, record);
                store.lastDeaths.putIfAbsent(this.ownerUUID, this.corpseId);
                store.setDirty();
            }
        }
    }

    private void markPersistentRemoved() {
        if (this.corpseId != null && this.level() instanceof ServerLevel server) {
            PendingCorpseStore store = PendingCorpseStore.get(server.getServer().overworld());
            store.materialized.remove(this.corpseId);
            store.removedCorpseIds.add(this.corpseId);
            store.setDirty();
        }
    }
}
