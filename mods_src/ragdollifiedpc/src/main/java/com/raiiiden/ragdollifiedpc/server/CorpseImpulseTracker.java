package com.raiiiden.ragdollifiedpc.server;

import com.raiiiden.ragdollified.api.RagdollifiedServerApi;
import net.minecraft.server.level.ServerPlayer;

public final class CorpseImpulseTracker {
    private CorpseImpulseTracker() {
    }

    public static void register() {
        RagdollifiedServerApi.addImpulseListener(CorpseImpulseTracker::onImpulse);
    }

    private static void onImpulse(ServerPlayer sender, int ragdollEntityId, int revision) {
        if (sender != null) {
            PendingCorpseStore store = PendingCorpseStore.get(sender.server.overworld());

            for (PendingCorpse pending : store.pending.values()) {
                if (pending.deathEntityId == ragdollEntityId && pending.dimension != null && pending.dimension.equals(sender.level().dimension())) {
                    pending.impulseRevision = revision;
                    pending.invalidateSettleCandidate();
                    store.setDirty();
                    break;
                }
            }
        }
    }
}
