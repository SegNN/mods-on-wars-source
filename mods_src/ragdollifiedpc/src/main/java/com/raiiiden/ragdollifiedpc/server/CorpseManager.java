package com.raiiiden.ragdollifiedpc.server;

import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollified.api.RagdollifiedServerApi;
import com.raiiiden.ragdollified.compat.CuriosCompat;
import com.raiiiden.ragdollified.compat.CuriosCompat.Captured;
import com.raiiiden.ragdollifiedpc.RagdollifiedPC;
import com.raiiiden.ragdollifiedpc.config.CorpseConfig;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.raiiiden.ragdollifiedpc.entity.ModEntities;
import com.raiiiden.ragdollifiedpc.item.CorpseCompassItem;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.Map.Entry;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
    modid = "ragdollifiedpc"
)
public class CorpseManager {
    private static final int SETTLE_QUIET_TICKS = 5;

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Level level = player.level();
            if (!level.isClientSide) {
                if (CorpseConfig.isEnabled()) {
                    if (!level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
                        Inventory inv = player.getInventory();
                        PendingCorpse p = new PendingCorpse();
                        p.owner = player.getUUID();
                        p.corpseId = UUID.randomUUID();
                        p.name = player.getGameProfile().getName();
                        p.dimension = level.dimension();
                        p.deathPos = player.position();
                        p.deathEntityId = player.getId();
                        p.boots = corpseCopy(inv.getItem(36));
                        p.legs = corpseCopy(inv.getItem(37));
                        p.chest = corpseCopy(inv.getItem(38));
                        p.helmet = corpseCopy(inv.getItem(39));
                        boolean hasLoot = false;

                        for (int i = 0; i < inv.getContainerSize(); i++) {
                            ItemStack s = corpseCopy(inv.getItem(i));
                            p.items.add(s);
                            if (!s.isEmpty()) {
                                hasLoot = true;
                            }
                        }

                        Captured captured = null;
                        if (CuriosCompat.isLoaded()) {
                            captured = CuriosCompat.capture(player, event.getSource());
                            p.curioStacks.addAll(captured.stacks);
                            p.curioIds.addAll(captured.ids);
                            if (!p.curioStacks.isEmpty()) {
                                hasLoot = true;
                            }
                        }

                        if (hasLoot) {
                            inv.clearContent();
                            if (captured != null) {
                                CuriosCompat.clearCaptured(player, captured);
                            }

                            p.deadlineTick = player.server.getTickCount() + CorpseConfig.getSettleTimeoutTicks();
                            PendingCorpseStore store = PendingCorpseStore.get(player.server.overworld());
                            PendingCorpse old = store.pending.remove(p.owner);
                            if (old != null) {
                                spawnFlat(player.server, old);
                            }

                            store.pending.put(p.owner, p);
                            store.lastDeaths.put(p.owner, p.corpseId);
                            if (CorpseConfig.isCompassEnabled()) {
                                store.deathTargets.put(p.owner, buildTarget(p, p.deathPos));
                            }

                            store.setDirty();
                            RagdollifiedPC.LOGGER.debug("Captured pending corpse for {} at {}", p.name, p.deathPos);
                        }
                    }
                }
            }
        }
    }

    private static ItemStack corpseCopy(ItemStack stack) {
        return !stack.isEmpty() && !EnchantmentHelper.hasVanishingCurse(stack) ? stack.copy() : ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onRespawn(PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PendingCorpseStore store = PendingCorpseStore.get(player.server.overworld());
            CompoundTag target = store.deathTargets.remove(player.getUUID());
            if (target != null) {
                store.setDirty();
                if (CorpseConfig.isCompassEnabled()) {
                    UUID corpseId = target.hasUUID("CorpseId") ? target.getUUID("CorpseId") : null;
                    Vec3 pos = new Vec3(target.getDouble("X"), target.getDouble("Y"), target.getDouble("Z"));
                    ResourceKey<Level> dim = null;
                    if (target.contains("Dim")) {
                        ResourceLocation loc = ResourceLocation.tryParse(target.getString("Dim"));
                        if (loc != null) {
                            dim = ResourceKey.create(Registries.DIMENSION, loc);
                        }
                    }

                    UUID ownerId = target.hasUUID("Owner") ? target.getUUID("Owner") : player.getUUID();
                    int ragdollEntityId = target.contains("DeathEntityId") ? target.getInt("DeathEntityId") : -1;
                    ItemStack compass = CorpseCompassItem.create(
                        corpseId,
                        ownerId,
                        ragdollEntityId,
                        pos,
                        dim,
                        target.getString("Name"),
                        readArmor(target, "Helmet"),
                        readArmor(target, "Chest"),
                        readArmor(target, "Legs"),
                        readArmor(target, "Boots")
                    );
                    if (!player.getInventory().add(compass)) {
                        player.drop(compass, false);
                    }
                }
            }
        }
    }

    private static CompoundTag buildTarget(PendingCorpse p, Vec3 pos) {
        CompoundTag t = new CompoundTag();
        if (p.corpseId != null) {
            t.putUUID("CorpseId", p.corpseId);
        }

        if (p.owner != null) {
            t.putUUID("Owner", p.owner);
        }

        if (p.deathEntityId >= 0) {
            t.putInt("DeathEntityId", p.deathEntityId);
        }

        t.putDouble("X", pos.x);
        t.putDouble("Y", pos.y);
        t.putDouble("Z", pos.z);
        if (p.dimension != null) {
            t.putString("Dim", p.dimension.location().toString());
        }

        if (p.name != null) {
            t.putString("Name", p.name);
        }

        writeArmor(t, "Helmet", p.helmet);
        writeArmor(t, "Chest", p.chest);
        writeArmor(t, "Legs", p.legs);
        writeArmor(t, "Boots", p.boots);
        return t;
    }

    private static void writeArmor(CompoundTag t, String key, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            t.put(key, stack.save(new CompoundTag()));
        }
    }

    private static ItemStack readArmor(CompoundTag t, String key) {
        return t.contains(key) ? ItemStack.of(t.getCompound(key)) : ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onXpDrop(LivingExperienceDropEvent event) {
        if (CorpseConfig.isEnabled() && CorpseConfig.shouldStoreXp()) {
            if (event.getEntity() instanceof ServerPlayer player) {
                PendingCorpseStore store = PendingCorpseStore.get(player.server.overworld());
                PendingCorpse p = store.pending.get(player.getUUID());
                if (p != null) {
                    p.storedXp = p.storedXp + event.getDroppedExperience();
                    store.setDirty();
                    event.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            MinecraftServer server = event.getServer();
            PendingCorpseStore store = PendingCorpseStore.get(server.overworld());
            if (!store.pending.isEmpty()) {
                long now = server.getTickCount();
                double physDist = RagdollifiedServerApi.getPhysicsDistance();
                boolean changed = false;
                Iterator<Entry<UUID, PendingCorpse>> it = store.pending.entrySet().iterator();

                while (it.hasNext()) {
                    PendingCorpse p = it.next().getValue();
                    if (p.settleOrigin != null) {
                        if (now >= p.settleReadyTick && p.settleRevision == p.impulseRevision) {
                            spawnCaptured(server, p, p.settleOrigin, p.settleTransforms);
                            it.remove();
                            changed = true;
                        }
                    } else {
                        ServerPlayer owner = server.getPlayerList().getPlayer(p.owner);
                        if (owner != null && owner.level().dimension().equals(p.dimension) && owner.position().distanceToSqr(p.deathPos) > physDist * physDist) {
                            p.deadlineTick = now + CorpseConfig.getSettleTimeoutTicks();
                        } else if (now >= p.deadlineTick) {
                            spawnFlat(server, p);
                            it.remove();
                            changed = true;
                        }
                    }
                }

                if (changed) {
                    store.setDirty();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        PendingCorpseStore store = PendingCorpseStore.get(server.overworld());
        if (!store.pending.isEmpty()) {
            List<PendingCorpse> restore = new ArrayList<>(store.pending.values());
            store.pending.clear();
            store.setDirty();

            for (PendingCorpse p : restore) {
                spawnFlat(server, p);
            }

            RagdollifiedPC.LOGGER.info("Restored {} corpse(s) from a previous session", restore.size());
        }
    }

    public static void handleSettle(
        ServerPlayer sender, UUID ownerUUID, int ragdollEntityId, int impulseRevision, double ox, double oy, double oz, RagdollTransform[] transforms
    ) {
        PendingCorpseStore store = PendingCorpseStore.get(sender.server.overworld());
        PendingCorpse p = store.pending.get(ownerUUID);
        if (p != null) {
            if (p.deathEntityId == ragdollEntityId) {
                if (p.impulseRevision == impulseRevision) {
                    if (RagdollifiedServerApi.isStreamOwner(sender, ragdollEntityId)) {
                        ServerLevel level = sender.server.getLevel(p.dimension);
                        if (level != null) {
                            if (sender.level().dimension().equals(p.dimension)) {
                                if (Double.isFinite(ox) && Double.isFinite(oy) && Double.isFinite(oz)) {
                                    Vec3 origin = new Vec3(ox, oy, oz);
                                    if (isSanePose(transforms)) {
                                        double maxHoriz = Math.max(64.0, RagdollifiedServerApi.getPhysicsDistance());
                                        double dx = origin.x - p.deathPos.x;
                                        double dz = origin.z - p.deathPos.z;
                                        double dy = origin.y - p.deathPos.y;
                                        if (dx * dx + dz * dz > maxHoriz * maxHoriz || dy > 16.0 || dy < -512.0) {
                                            origin = p.deathPos;
                                        }

                                        if (p.settleOrigin == null || p.settleRevision != impulseRevision) {
                                            p.settleOrigin = origin;
                                            p.settleTransforms = transforms;
                                            p.settleRevision = impulseRevision;
                                            p.settleReadyTick = sender.server.getTickCount() + 5;
                                        }

                                        store.setDirty();
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void spawnCaptured(MinecraftServer server, PendingCorpse p, Vec3 origin, RagdollTransform[] transforms) {
        ServerLevel level = server.getLevel(p.dimension);
        if (level == null) {
            level = server.overworld();
        }

        CorpseEntity corpse = build(level, p, origin);
        finishSpawn(level, corpse, p, origin, transforms);
    }

    private static boolean isSanePose(RagdollTransform[] transforms) {
        if (transforms != null && transforms.length >= 6) {
            for (int i = 0; i < Math.min(transforms.length, 10); i++) {
                RagdollTransform t = transforms[i];
                if (t != null
                    && (
                        t.partId != i
                            || !Float.isFinite(t.position.x)
                            || !Float.isFinite(t.position.y)
                            || !Float.isFinite(t.position.z)
                            || Math.abs(t.position.x) > 16.0F
                            || Math.abs(t.position.y) > 16.0F
                            || Math.abs(t.position.z) > 16.0F
                            || !Float.isFinite(t.rotation.x)
                            || !Float.isFinite(t.rotation.y)
                            || !Float.isFinite(t.rotation.z)
                            || !Float.isFinite(t.rotation.w)
                    )) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public static boolean retrieveByCorpseId(MinecraftServer server, UUID corpseId, ServerPlayer target) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (e instanceof CorpseEntity corpse && corpseId.equals(corpse.getCorpseId())) {
                    corpse.retrieveInto(target);
                    return true;
                }
            }
        }

        PendingCorpseStore store = PendingCorpseStore.get(server.overworld());
        UUID owner = null;

        for (Entry<UUID, PendingCorpse> en : store.pending.entrySet()) {
            if (corpseId.equals(en.getValue().corpseId)) {
                owner = en.getKey();
                break;
            }
        }

        if (owner != null) {
            givePendingTo(store.pending.remove(owner), target);
            store.deathTargets.remove(owner);
            store.setDirty();
            return true;
        } else {
            PendingCorpse indexed = store.materialized.remove(corpseId);
            if (indexed != null) {
                givePendingTo(indexed, target);
                store.removedCorpseIds.add(corpseId);
                store.setDirty();
                return true;
            } else {
                return false;
            }
        }
    }

    public static boolean retrieveLastDeath(MinecraftServer server, UUID owner, ServerPlayer target) {
        PendingCorpseStore store = PendingCorpseStore.get(server.overworld());
        UUID corpseId = store.lastDeaths.get(owner);
        return corpseId != null && retrieveByCorpseId(server, corpseId, target);
    }

    private static void givePendingTo(PendingCorpse p, ServerPlayer target) {
        giveOrDrop(p.items, target);
        giveOrDrop(p.curioStacks, target);
        if (p.storedXp > 0) {
            target.giveExperiencePoints(p.storedXp);
        }
    }

    private static void giveOrDrop(List<ItemStack> stacks, ServerPlayer target) {
        for (ItemStack s : stacks) {
            if (s != null && !s.isEmpty()) {
                ItemStack give = s.copy();
                if (!target.getInventory().add(give)) {
                    target.drop(give, false);
                }
            }
        }
    }

    private static void spawnFlat(MinecraftServer server, PendingCorpse p) {
        ServerLevel level = server.getLevel(p.dimension);
        if (level == null) {
            level = server.overworld();
        }

        CorpseEntity corpse = build(level, p, p.deathPos);
        finishSpawn(level, corpse, p, p.deathPos, null);
    }

    private static CorpseEntity build(ServerLevel level, PendingCorpse p, Vec3 pos) {
        CorpseEntity corpse = new CorpseEntity((EntityType<? extends CorpseEntity>)ModEntities.CORPSE.get(), level);
        corpse.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        corpse.initCorpse(p.owner, p.corpseId, p.name, p.deathEntityId, p.items, p.curioStacks, p.curioIds, p.storedXp, p.helmet, p.chest, p.legs, p.boots);
        return corpse;
    }

    private static void finishSpawn(ServerLevel level, CorpseEntity corpse, PendingCorpse p, Vec3 pos, RagdollTransform[] reportedPose) {
        RagdollifiedServerApi.stopRagdoll(p.deathEntityId);
        level.getChunkAt(BlockPos.containing(pos.x, pos.y, pos.z));
        corpse.move(MoverType.SELF, new Vec3(0.0, -4.0, 0.0));
        corpse.setDeltaMovement(Vec3.ZERO);
        corpse.setOldPosAndRot();
        Vec3 settledAnchor = corpse.position();
        if (reportedPose != null) {
            corpse.applyPose(translatePose(reportedPose, pos.subtract(settledAnchor)));
        } else {
            corpse.markPosedFlat();
        }

        PendingCorpseStore store = PendingCorpseStore.get(level.getServer().overworld());
        CompoundTag queued = store.deathTargets.get(p.owner);
        if (queued != null && p.corpseId != null && queued.hasUUID("CorpseId") && p.corpseId.equals(queued.getUUID("CorpseId"))) {
            store.deathTargets.put(p.owner, buildTarget(p, settledAnchor));
            store.setDirty();
        }

        if (!level.addFreshEntity(corpse)) {
            RagdollifiedPC.LOGGER.warn("Corpse for {} failed to spawn; dropping its loot at {}", p.name, settledAnchor);
            dropPendingLoot(level, p, settledAnchor);
            if (p.corpseId != null) {
                store.removedCorpseIds.add(p.corpseId);
            }

            store.setDirty();
        } else if (p.corpseId != null) {
            PendingCorpse indexed = p.copy();
            indexed.deathPos = settledAnchor;
            store.materialized.put(p.corpseId, indexed);
            store.setDirty();
        }
    }

    private static RagdollTransform[] translatePose(RagdollTransform[] pose, Vec3 offset) {
        RagdollTransform[] translated = new RagdollTransform[10];

        for (int i = 0; i < translated.length && i < pose.length; i++) {
            RagdollTransform t = pose[i];
            if (t != null) {
                translated[i] = new RagdollTransform(
                    i,
                    new Vector3f(t.position.x + (float)offset.x, t.position.y + (float)offset.y, t.position.z + (float)offset.z),
                    new Quat4f(t.rotation)
                );
            }
        }

        return translated;
    }

    private static void dropPendingLoot(ServerLevel level, PendingCorpse p, Vec3 pos) {
        for (ItemStack s : p.items) {
            if (s != null && !s.isEmpty()) {
                Containers.dropItemStack(level, pos.x, pos.y, pos.z, s);
            }
        }

        for (ItemStack sx : p.curioStacks) {
            if (sx != null && !sx.isEmpty()) {
                Containers.dropItemStack(level, pos.x, pos.y, pos.z, sx);
            }
        }

        if (p.storedXp > 0) {
            ExperienceOrb.award(level, pos, p.storedXp);
        }
    }
}
