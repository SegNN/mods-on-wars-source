package dev.mcsrts.radio;

import dev.mcsrts.McsRts;
import dev.mcsrts.net.RtsNetwork;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = McsRts.MOD_ID)
public final class Radios {
    private static final String PLATFORM_NAME = "svo_radio";
    private static final ResourceLocation RADIO_ITEM_ID = new ResourceLocation(McsRts.MOD_ID, "svo_radio");
    private static final ResourceLocation PLATFORM_ENTITY_ID = new ResourceLocation("mcs", "platform");
    private static final double INTERACT_RANGE = 8.0;

    private static final Map<Entity, Boolean> RADIO_PLATFORM_CACHE = new WeakHashMap<>();
    private static final List<PendingCheck> PENDING_CHECKS = new ArrayList<>();
    private static final Map<UUID, PendingPlace> PENDING_PLACES = new ConcurrentHashMap<>();

    private Radios() {
    }

    public static boolean isRadioItem(ItemStack stack) {
        return !stack.isEmpty() && RADIO_ITEM_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static boolean isPlatformEntity(Entity entity) {
        return PLATFORM_ENTITY_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    private static boolean isRadioPlatform(Entity entity) {
        if (!isPlatformEntity(entity)) {
            return false;
        }
        Boolean cached = RADIO_PLATFORM_CACHE.get(entity);
        if (cached != null) {
            return cached;
        }
        String platformType = entity.saveWithoutId(new CompoundTag()).getString("PlatformType");
        if (platformType.isEmpty()) {
            return false;
        }
        boolean isRadio = platformType.equals(PLATFORM_NAME) || platformType.endsWith(":" + PLATFORM_NAME);
        RADIO_PLATFORM_CACHE.put(entity, isRadio);
        return isRadio;
    }

    private static RadioState getOrCreateState(Entity entity) {
        RadioState state = RadioState.fromNbt(entity.getPersistentData());
        if (state == null) {
            state = RadioState.empty();
            entity.getPersistentData().put(RadioState.NBT_KEY, state.toNbt());
        }
        return state;
    }

    private static void saveAndSync(Entity entity, RadioState state) {
        entity.getPersistentData().put(RadioState.NBT_KEY, state.toNbt());
        RtsNetwork.sendToTracking(entity, new RtsNetwork.RadioSyncPacket(entity.getId(), state));
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && isPlatformEntity(event.getEntity())) {
            PENDING_CHECKS.add(new PendingCheck(event.getEntity()));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Iterator<PendingCheck> iterator = PENDING_CHECKS.iterator();
        while (iterator.hasNext()) {
            PendingCheck check = iterator.next();
            Entity entity = check.entity;
            if (!entity.isRemoved() && ++check.ticks <= 10) {
                if (isRadioPlatform(entity)) {
                    RadioState placedState = consumePendingPlace(entity);
                    saveAndSync(entity, placedState != null ? placedState : getOrCreateState(entity));
                    iterator.remove();
                } else if (RADIO_PLATFORM_CACHE.containsKey(entity)) {
                    iterator.remove();
                }
            } else {
                iterator.remove();
            }
        }
        PENDING_PLACES.values().removeIf(pending -> pending.level.getGameTime() - pending.placedTick > 10L);
    }

    private static RadioState consumePendingPlace(Entity entity) {
        if (entity.tickCount > 10) {
            return null;
        }
        Iterator<PendingPlace> iterator = PENDING_PLACES.values().iterator();
        while (iterator.hasNext()) {
            PendingPlace pending = iterator.next();
            if (pending.level == entity.level() && pending.pos.distanceToSqr(entity.position()) < 16.0) {
                iterator.remove();
                ItemStack held = pending.player.getItemInHand(pending.hand);
                if (pending.player.getAbilities().instabuild && isRadioItem(held)) {
                    RadioState heldState = RadioState.fromNbt(held.getTag());
                    if (heldState != null && heldState.id().equals(pending.state.id())) {
                        pending.player.setItemInHand(pending.hand, ItemStack.EMPTY);
                    }
                }
                return pending.state;
            }
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide() && isRadioItem(event.getItemStack())) {
            RadioState state = RadioState.fromNbt(event.getItemStack().getTag());
            if (state != null) {
                Direction face = event.getFace() == null ? Direction.UP : event.getFace();
                Vec3 pos = Vec3.atCenterOf(event.getPos().relative(face));
                PENDING_PLACES.put(
                        event.getEntity().getUUID(),
                        new PendingPlace(
                                event.getLevel(),
                                pos,
                                state,
                                event.getLevel().getGameTime(),
                                event.getEntity(),
                                event.getHand()));
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && isRadioPlatform(event.getTarget())) {
            RadioState state = RadioState.fromNbt(event.getTarget().getPersistentData());
            if (state != null) {
                RtsNetwork.sendToPlayer(player, new RtsNetwork.RadioSyncPacket(event.getTarget().getId(), state));
            }
        }
    }

    public static void handleAction(ServerPlayer player, RtsNetwork.RadioActionPacket packet) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        long gameTime = player.level().getGameTime();
        if (packet.entityId() < 0) {
            ItemStack mainHand = player.getMainHandItem();
            if (isRadioItem(mainHand)) {
                RadioState current = RadioState.fromNbt(mainHand.getTag());
                RadioState next = applyAction(current == null ? RadioState.empty() : current, packet, gameTime);
                if (next != null) {
                    mainHand.getOrCreateTag().put(RadioState.NBT_KEY, next.toNbt());
                }
            }
            return;
        }

        Entity target = player.serverLevel().getEntity(packet.entityId());
        if (target == null
                || target.isRemoved()
                || !isRadioPlatform(target)
                || target.distanceToSqr(player) > INTERACT_RANGE * INTERACT_RANGE) {
            return;
        }

        if (packet.action() == Action.PICKUP) {
            pickupRadio(player, target);
        } else {
            RadioState next = applyAction(getOrCreateState(target), packet, gameTime);
            if (next != null) {
                saveAndSync(target, next);
            }
        }
    }

    private static void pickupRadio(ServerPlayer player, Entity target) {
        if (!player.getMainHandItem().isEmpty()) {
            return;
        }
        Item item = BuiltInRegistries.ITEM.get(RADIO_ITEM_ID);
        ItemStack stack = new ItemStack(item);
        if (!stack.isEmpty()) {
            stack.getOrCreateTag().put(RadioState.NBT_KEY, getOrCreateState(target).toNbt());
            target.discard();
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.level().playSound(
                    null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 0.8F);
        }
    }

    private static RadioState applyAction(RadioState state, RtsNetwork.RadioActionPacket packet, long gameTime) {
        return switch (packet.action()) {
            case LINK -> {
                String videoId = YouTubeLinks.extractVideoId(packet.url());
                yield videoId == null ? null : state.withTrack(videoId, gameTime);
            }
            case PLAY -> state.play(gameTime);
            case PAUSE -> state.pause(gameTime);
            case STOP -> state.stop();
            case RESTART -> state.restart(gameTime);
            case LOOP -> state.withLoop(packet.value() != 0);
            case VOLUME -> state.withVolume(packet.value());
            case PICKUP -> null;
        };
    }

    public enum Action {
        PICKUP,
        LINK,
        PLAY,
        PAUSE,
        STOP,
        RESTART,
        LOOP,
        VOLUME
    }

    private static final class PendingCheck {
        final Entity entity;
        int ticks;

        PendingCheck(Entity entity) {
            this.entity = entity;
        }
    }

    private record PendingPlace(
            Level level, Vec3 pos, RadioState state, long placedTick, Player player, InteractionHand hand) {}
}
