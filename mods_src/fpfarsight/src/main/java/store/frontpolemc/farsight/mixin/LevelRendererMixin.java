package store.frontpolemc.farsight.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import store.frontpolemc.farsight.ClientFarPlayers;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Unique
    private Entity fpfarsight$entity;

    @Redirect(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z"
        )
    )
    private boolean fpfarsight$shouldRender(EntityRenderDispatcher dispatcher, Entity entity, Frustum frustum, double x, double y, double z) {
        boolean visible = dispatcher.shouldRender(entity, frustum, x, y, z);
        this.fpfarsight$entity = visible ? entity : null;
        return visible;
    }

    @Redirect(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;isChunkCompiled(Lnet/minecraft/core/BlockPos;)Z"
        )
    )
    private boolean fpfarsight$chunkReady(LevelRenderer levelRenderer, BlockPos pos) {
        Entity entity = this.fpfarsight$entity;
        this.fpfarsight$entity = null;
        return levelRenderer.isChunkCompiled(pos) || (entity != null && ClientFarPlayers.isFarRemotePlayer(entity) && ClientFarPlayers.recordDraw());
    }
}
