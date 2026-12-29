package com.irondrone.mixin;

import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionChunkLoader;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({ServerPlayer.class})
public abstract class ServerPlayerCameraMixin {
    @Unique
    private boolean irondrone$owed;

    @Unique
    private static boolean irondrone$landAt(ServerPlayer self, double x, double y, double z) {
        if (MunitionChunkLoader.loaded(self.serverLevel(), new AABB(x - 2.5, y, z - 2.5, x + 2.5, y, z + 2.5))) {
            return true;
        } else {
            self.serverLevel().getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, new ChunkPos(Mth.floor(x) >> 4, Mth.floor(z) >> 4), 1, self.getId());
            return false;
        }
    }

    @Redirect(
        method = {"setCamera(Lnet/minecraft/world/entity/Entity;)V"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z"
        ),
        require = 0
    )
    private boolean irondrone$openLoaded(
        ServerPlayer self, ServerLevel level, double x, double y, double z, Set<RelativeMovement> relative, float yRot, float xRot
    ) {
        this.irondrone$owed = self.getCamera() instanceof GuidedMunition && level == self.level() && !irondrone$landAt(self, x, y, z);
        if (this.irondrone$owed) {
            self.stopRiding();
            return true;
        } else {
            return self.teleportTo(level, x, y, z, relative, yRot, xRot);
        }
    }

    @Redirect(
        method = {"tick()V"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;absMoveTo(DDDFF)V"
        ),
        require = 0
    )
    private void irondrone$followLoaded(ServerPlayer self, double x, double y, double z, float yRot, float xRot) {
        if (self.getCamera() instanceof GuidedMunition) {
            if (!irondrone$landAt(self, x, y, z)) {
                self.absRotateTo(yRot, xRot);
                return;
            }

            if (this.irondrone$owed) {
                this.irondrone$owed = false;
                self.connection.teleport(x, y, z, self.getYRot(), self.getXRot(), Set.of(RelativeMovement.Y_ROT, RelativeMovement.X_ROT));
            }
        }

        self.absMoveTo(x, y, z, yRot, xRot);
    }
}
