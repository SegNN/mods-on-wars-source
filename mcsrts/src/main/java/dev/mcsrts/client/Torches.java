package dev.mcsrts.client;

import dev.mcsrts.McsRts;
import dev.mcsrts.Stances;
import dev.mcsrts.net.RtsNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;

@EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT)
public final class Torches {
    private static final ResourceLocation PLATFORM_ENTITY_ID = new ResourceLocation("mcs", "platform");
    private static final String TORCH_PLATFORM_TYPE = "mcsrts:torch_lamp";
    private static final int MAX_ACTIVE_LAMPS = 24;

    private static final Map<Integer, LampState> ACTIVE_LAMPS = new HashMap<>();
    private static ClientLevel lastLevel;

    private Torches() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != lastLevel) {
            ACTIVE_LAMPS.clear();
            lastLevel = mc.level;
        }
        if (lastLevel == null || mc.isPaused()) {
            return;
        }

        List<LivingEntity> litEntities = new ArrayList<>();
        if (ClientConfig.get().lamps) {
            for (int id : RtsNetwork.litTorches) {
                Entity entity = lastLevel.getEntity(id);
                if (entity instanceof LivingEntity living && living.isAlive() && Stances.isSquadMember(living)) {
                    litEntities.add(living);
                }
            }
        }
        if (litEntities.size() > MAX_ACTIVE_LAMPS) {
            Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
            litEntities.sort(Comparator.comparingDouble(e -> e.distanceToSqr(camPos)));
            litEntities = litEntities.subList(0, MAX_ACTIVE_LAMPS);
        }

        Map<Integer, LampState> stale = new HashMap<>(ACTIVE_LAMPS);
        for (LivingEntity soldier : litEntities) {
            stale.remove(soldier.getId());
            updateLamp(soldier, ACTIVE_LAMPS.computeIfAbsent(soldier.getId(), k -> new LampState()));
        }
        stale.forEach((id, state) -> {
            if (state.lampEntity != null) {
                lastLevel.removeEntity(state.lampEntity.getId(), RemovalReason.DISCARDED);
            }
            ACTIVE_LAMPS.remove(id);
        });
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RtsNetwork.litTorches.clear();
        ACTIVE_LAMPS.clear();
    }

    private static void updateLamp(LivingEntity soldier, LampState state) {
        float yaw = soldier.yHeadRot;
        float pitch = soldier.getXRot();
        Vec3 eyes = soldier.getEyePosition();
        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        Vec3 desiredPos = eyes.add(0.0, -0.22, 0.0)
                .add(look.scale(0.85))
                .add(Vec3.directionFromRotation(0.0F, yaw + 90.0F).scale(0.16));

        HitResult hit = lastLevel.clip(new ClipContext(eyes, desiredPos, Block.COLLIDER, Fluid.NONE, soldier));
        if (hit.getType() != Type.MISS) {
            desiredPos = hit.getLocation().subtract(look.scale(0.15));
        }

        boolean needsSpawn = state.lampEntity == null || state.lampEntity.isRemoved();
        if (!needsSpawn
                && state.pos.distanceToSqr(desiredPos) < 4.0E-4
                && Math.abs(Mth.wrapDegrees(yaw - state.yaw)) < 1.5F
                && Math.abs(pitch - state.pitch) < 1.5F) {
            return;
        }

        if (needsSpawn) {
            EntityType<?> platformType = BuiltInRegistries.ENTITY_TYPE.get(PLATFORM_ENTITY_ID);
            state.lampEntity = platformType.create(lastLevel);
            if (state.lampEntity == null) {
                return;
            }
        }

        CompoundTag tag = new CompoundTag();
        ListTag posList = new ListTag();
        posList.add(DoubleTag.valueOf(desiredPos.x));
        posList.add(DoubleTag.valueOf(desiredPos.y));
        posList.add(DoubleTag.valueOf(desiredPos.z));
        tag.put("Pos", posList);

        Quaternionf rot = new Quaternionf()
                .rotateY((180.0F - yaw) * ((float) Math.PI / 180.0F))
                .rotateX(-pitch * ((float) Math.PI / 180.0F));
        ListTag attList = new ListTag();
        for (float component : new float[]{rot.x, rot.y, rot.z, rot.w}) {
            attList.add(FloatTag.valueOf(component));
        }
        tag.put("Attitude", attList);
        tag.putString("PlatformType", TORCH_PLATFORM_TYPE);
        tag.putBoolean("NoGravity", true);

        state.lampEntity.load(tag);
        state.pos = desiredPos;
        state.yaw = yaw;
        state.pitch = pitch;

        if (needsSpawn) {
            int virtualId = -1000000 - soldier.getId();
            state.lampEntity.setId(virtualId);
            lastLevel.putNonPlayerEntity(virtualId, state.lampEntity);
        }
    }

    private static final class LampState {
        Entity lampEntity;
        Vec3 pos;
        float yaw;
        float pitch;
    }
}
