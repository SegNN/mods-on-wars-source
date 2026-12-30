package com.flpv.inbound.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;

public final class PartModel {
   private final List<PartModel.Part> parts;
   private final QuadMesh.Cached<Map<RenderType, QuadMesh>> layers = new QuadMesh.Cached<>(this::compile);

   private PartModel(List<PartModel.Part> var1) {
      this.parts = List.copyOf(var1);
   }

   public static PartModel.Builder builder() {
      return new PartModel.Builder();
   }

   public void render(PoseStack var1, MultiBufferSource var2, int var3) {
      this.layers.get().forEach((var3x, var4) -> var4.draw(var1.last(), var2.getBuffer(var3x), QuadMesh.white(1.0F), var3, OverlayTexture.NO_OVERLAY));
   }

   private Map<RenderType, QuadMesh> compile() {
      Minecraft var1 = Minecraft.getInstance();
      LinkedHashMap<RenderType, QuadMesh.Builder> var2 = new LinkedHashMap<>();
      RandomSource var3 = RandomSource.create();

      for (PartModel.Part var5 : this.parts) {
         BakedModel var6 = var1.getBlockRenderer().getBlockModel(var5.state);
         int var7 = var1.getBlockColors().getColor(var5.state, (BlockAndTintGetter)null, (BlockPos)null, 0);
         ToIntFunction<BakedQuad> var8 = var1x -> var1x.isTinted() ? var7 : 16777215;
         Matrix4f var9 = new Matrix4f().translation(var5.tx, var5.ty, var5.tz).scale(var5.sx, var5.sy, var5.sz);
         var3.setSeed(42L);

         for (RenderType var11 : var6.getRenderTypes(var5.state, var3, ModelData.EMPTY)) {
            QuadMesh.Builder var12 = var2.computeIfAbsent(RenderTypeHelper.getEntityRenderType(var11, false), var0 -> QuadMesh.builder());

            for (Direction var16 : Direction.values()) {
               var3.setSeed(42L);
               var12.add(var6.getQuads(var5.state, var16, var3, ModelData.EMPTY, var11), var9, var8);
            }

            var3.setSeed(42L);
            var12.add(var6.getQuads(var5.state, (Direction)null, var3, ModelData.EMPTY, var11), var9, var8);
         }
      }

      LinkedHashMap<RenderType, QuadMesh> var17 = new LinkedHashMap<>();
      var2.forEach((var1x, var2x) -> var17.put(var1x, var2x.build()));
      return var17;
   }

   public static final class Builder {
      private final List<PartModel.Part> parts = new ArrayList<>();

      public PartModel.Builder block(Block var1, float var2, float var3, float var4, float var5, float var6, float var7) {
         this.parts.add(new PartModel.Part(var1.defaultBlockState(), var2, var3, var4, var5, var6, var7));
         return this;
      }

      public PartModel build() {
         return new PartModel(this.parts);
      }
   }

   private record Part(BlockState state, float tx, float ty, float tz, float sx, float sy, float sz) {
   }
}
