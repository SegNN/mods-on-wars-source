package me.cortex.voxy.client.core.model.bakery;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.cortex.voxy.common.Logger;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.RenderType.CompositeRenderType;
import org.joml.Matrix4f;

public class BakedBlockEntityModel {
   private final List<BakedBlockEntityModel.LayerConsumer> layers;

   private BakedBlockEntityModel(List<BakedBlockEntityModel.LayerConsumer> layers) {
      this.layers = layers;
   }

   public void render(Matrix4f matrix, int texId) {
      for (BakedBlockEntityModel.LayerConsumer layer : this.layers) {
         if (!layer.consumer.isEmpty()) {
            RenderType textureId = layer.layer;
            if (textureId instanceof CompositeRenderType) {
               CompositeRenderType mp = (CompositeRenderType)textureId;
               ResourceLocation textureIdx = (ResourceLocation)mp.state.textureState.cutoutTexture().orElse(null);
               if (textureIdx == null) {
                  Logger.error("ERROR: Empty texture id for layer: " + layer);
               } else {
                  texId = Minecraft.getInstance().getTextureManager().getTexture(textureIdx).getId();
               }
            }

            if (texId != 0) {
               BudgetBufferRenderer.setup(layer.consumer.getAddress(), layer.consumer.quadCount(), texId);
               BudgetBufferRenderer.render(matrix);
            }
         }
      }
   }

   public void release() {
      this.layers.forEach(layer -> layer.consumer.free());
   }

   private static int getMetaFromLayer(RenderType layer) {
      boolean hasDiscard = layer == RenderType.cutout() || layer == RenderType.cutoutMipped() || layer == RenderType.tripwire();
      boolean isMipped = layer == RenderType.cutoutMipped()
         || layer == RenderType.solid()
         || layer == RenderType.translucent()
         || layer == RenderType.tripwire();
      int meta = hasDiscard ? 1 : 0;
      return meta | (isMipped ? 2 : 0);
   }

   public static BakedBlockEntityModel bake(BlockState state) {
      Map<RenderType, BakedBlockEntityModel.LayerConsumer> map = new HashMap<>();
      BlockEntity entity = ((EntityBlock)state.getBlock()).newBlockEntity(BlockPos.ZERO, state);
      if (entity == null) {
         return null;
      } else {
         BlockEntityRenderer<BlockEntity> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity);
         entity.setLevel(Minecraft.getInstance().level);
         if (renderer != null) {
         }

         entity.setRemoved();
         if (map.isEmpty()) {
            return null;
         } else {
            for (BakedBlockEntityModel.LayerConsumer i : new ArrayList<>(map.values())) {
               if (i.consumer.isEmpty()) {
                  map.remove(i.layer);
                  i.consumer.free();
               }
            }

            return map.isEmpty() ? null : new BakedBlockEntityModel(new ArrayList<>(map.values()));
         }
      }
   }

   private static record LayerConsumer(RenderType layer, ReuseVertexConsumer consumer) {
   }
}
