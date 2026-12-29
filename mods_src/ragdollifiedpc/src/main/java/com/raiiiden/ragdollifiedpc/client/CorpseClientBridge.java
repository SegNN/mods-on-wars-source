package com.raiiiden.ragdollifiedpc.client;

import com.raiiiden.ragdollified.api.RagdollRenderApi;
import com.raiiiden.ragdollified.api.RagdollSettleEvent;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollifiedpc.config.CorpseConfig;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.raiiiden.ragdollifiedpc.network.CorpseNetwork;
import com.raiiiden.ragdollifiedpc.network.CorpseSettlePacket;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "ragdollifiedpc",
    bus = Bus.FORGE,
    value = {Dist.CLIENT}
)
public final class CorpseClientBridge {
    private static final int SETTLE_DEADLINE_TICKS = 600;
    private static boolean cullingSuppressed = false;

    private CorpseClientBridge() {
    }

    public static void register() {
        RagdollifiedApi.addSettleListener(CorpseClientBridge::onSettled);
        RagdollifiedApi.setSettleDeadlineTicks(600);
    }

    private static void onSettled(RagdollSettleEvent event) {
        if (CorpseConfig.isEnabledClientSide()) {
            CorpseNetwork.CHANNEL
                .sendToServer(
                    new CorpseSettlePacket(
                        event.origin().x,
                        event.origin().y,
                        event.origin().z,
                        event.pose(),
                        event.playerUUID(),
                        event.ragdollEntityId(),
                        event.impulseRevision()
                    )
                );
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(LoggingOut event) {
        CorpseConfig.clearServerValues();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                boolean enabled = CorpseConfig.isEnabledClientSide();
                if (enabled != cullingSuppressed) {
                    RagdollifiedApi.setPlayerRagdollCullingSuppressed(enabled);
                    cullingSuppressed = enabled;
                }

                if (enabled) {
                    for (Entity e : mc.level.entitiesForRendering()) {
                        if (e instanceof CorpseEntity corpse && corpse.isPosed()) {
                            int ragdollId = corpse.getRagdollEntityId();
                            if (ragdollId >= 0) {
                                UUID owner = corpse.getOwnerUUID();
                                RagdollifiedApi.handOffPlayerRagdoll(ragdollId, owner, corpse.getUUID());
                            }
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onCorpseLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            if (event.getEntity() instanceof CorpseEntity corpse) {
                RagdollRenderApi.releaseCachedTextures(corpse.getUUID());
            }
        }
    }
}
