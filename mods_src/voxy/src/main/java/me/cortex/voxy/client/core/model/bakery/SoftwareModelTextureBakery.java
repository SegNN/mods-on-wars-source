package me.cortex.voxy.client.core.model.bakery;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.concurrent.CompletableFuture;
import me.cortex.voxy.common.util.UnsafeUtil;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

public class SoftwareModelTextureBakery {
   private static final Matrix4f[] VIEWS = new Matrix4f[6];
   private final ReuseVertexConsumer opaqueVC = new ReuseVertexConsumer();
   private final ReuseVertexConsumer translucentVC = new ReuseVertexConsumer(1);
   private final SoftwareRasterizer rasterizer = new SoftwareRasterizer();
   private static final long SINGLE_FACE_OUTPUT_SIZE = 2048L;

   public void setupTexture() {
      AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(new ResourceLocation("minecraft", "textures/atlas/blocks.png"));
      int textureId = texture.getId();
      if (!RenderSystem.isOnRenderThread()) {
         CompletableFuture<Void> future = new CompletableFuture<>();
         RenderSystem.recordRenderCall(() -> {
            try {
               this._doSetupTexture(textureId);
               future.complete(null);
            } catch (Exception var4) {
               future.completeExceptionally(var4);
            }
         });
         future.join();
      } else {
         this._doSetupTexture(textureId);
      }
   }

   private void _doSetupTexture(int glId) {
      GL11.glBindTexture(3553, glId);
      int width = GL11.glGetTexLevelParameteri(3553, 0, 4096);
      int height = GL11.glGetTexLevelParameteri(3553, 0, 4097);
      int[] pixels = new int[width * height];
      GL11.glGetTexImage(3553, 0, 6408, 5121, pixels);
      this.rasterizer.setSamplerTexture(pixels, width, height);
   }

   private void bakeBlockModel(BlockState state, RenderType layer) {
      if (state.getRenderShape() != RenderShape.INVISIBLE) {
         BakedModel model = Minecraft.getInstance().getModelManager().getBlockModelShaper().getBlockModel(state);

         for (Direction direction : new Direction[]{
            Direction.DOWN,
            Direction.UP,
            Direction.NORTH,
            Direction.SOUTH,
            Direction.WEST,
            Direction.EAST,
            null
         }) {
            for (BakedQuad quad : model.getQuads(state, direction, new SingleThreadedRandomSource(42L))) {
               (layer == RenderType.translucent() ? this.translucentVC : this.opaqueVC).quad(quad, state.is(BlockTags.LEAVES), layer);
            }
         }
      }
   }

   private void bakeFluidState(BlockState state, int face, RenderType layer) {
      BlockAndTintGetter getter = new BlockAndTintGetter() {
         public LevelLightEngine getLightEngine() {
            return null;
         }

         public int getBrightness(LightLayer type, BlockPos pos) {
            return 0;
         }

         public int getBlockTint(BlockPos pos, ColorResolver colorResolver) {
            SoftwareModelTextureBakery.this.translucentVC.setDefaultMeta(SoftwareModelTextureBakery.this.translucentVC.getDefaultMeta() | 4);
            SoftwareModelTextureBakery.this.opaqueVC.setDefaultMeta(SoftwareModelTextureBakery.this.opaqueVC.getDefaultMeta() | 4);
            return -1;
         }

         @Nullable
         public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
         }

         public BlockState getBlockState(BlockPos pos) {
            return SoftwareModelTextureBakery.shouldReturnAirForFluid(pos, face) ? Blocks.AIR.defaultBlockState() : state;
         }

         public FluidState getFluidState(BlockPos pos) {
            return SoftwareModelTextureBakery.shouldReturnAirForFluid(pos, face) ? Blocks.AIR.defaultBlockState().getFluidState() : state.getFluidState();
         }

         public int getHeight() {
            return 0;
         }

         public int getMinBuildHeight() {
            return 0;
         }

         public float getShade(Direction direction, boolean bl) {
            return 0.0F;
         }
      };
      VertexConsumer vc = this.opaqueVC;
      if (layer == RenderType.translucent()) {
         vc = this.translucentVC;
      }

      if (layer == RenderType.cutout()) {
         this.opaqueVC.setDefaultMeta(this.opaqueVC.getDefaultMeta() | 1);
      } else {
         this.opaqueVC.setDefaultMeta(this.opaqueVC.getDefaultMeta() & -2);
      }

      Minecraft.getInstance().getBlockRenderer().renderLiquid(BlockPos.ZERO, getter, vc, state, state.getFluidState());
      this.translucentVC.setDefaultMeta(0);
      this.opaqueVC.setDefaultMeta(0);
   }

   private static boolean shouldReturnAirForFluid(BlockPos pos, int face) {
      Vec3i fv = Direction.from3DDataValue(face).getNormal();
      int dot = fv.getX() * pos.getX() + fv.getY() * pos.getY() + fv.getZ() * pos.getZ();
      return dot >= 1;
   }

   public void free() {
      this.opaqueVC.free();
      this.translucentVC.free();
   }

   public int renderToOutput(BlockState state, long outputBuffer) {
      MemoryUtil.memSet(outputBuffer, 0, 12288L);
      boolean isBlock = true;
      if (state.getBlock() instanceof LiquidBlock) {
         isBlock = false;
      }

      RenderType blockRenderLayer = null;
      if (state.getBlock() instanceof LiquidBlock) {
         blockRenderLayer = ItemBlockRenderTypes.getRenderLayer(state.getFluidState());
      } else if (state.getBlock() instanceof LeavesBlock) {
         blockRenderLayer = RenderType.solid();
      } else {
         blockRenderLayer = ItemBlockRenderTypes.getChunkRenderType(state);
      }

      if (state.hasBlockEntity()) {
      }

      boolean isAnyShaded = false;
      boolean isAnyDarkend = false;
      boolean anyTranslucent = false;
      boolean anyDiscard = false;
      if (isBlock) {
         this.opaqueVC.reset();
         this.translucentVC.reset();
         this.bakeBlockModel(state, blockRenderLayer);
         isAnyShaded |= this.opaqueVC.anyShaded | this.translucentVC.anyShaded;
         isAnyDarkend |= this.opaqueVC.anyDarkendTex | this.translucentVC.anyDarkendTex;
         anyTranslucent |= !this.translucentVC.isEmpty();
         anyDiscard |= this.opaqueVC.anyDiscard;
         if (!this.opaqueVC.isEmpty() || !this.translucentVC.isEmpty()) {
            for (int i = 0; i < VIEWS.length; i++) {
               this.rasterizer.setFaceCull(i == 1 || i == 2 || i == 4);
               this.rasterizer.clear();
               this.rasterizer.setBlending(false);
               this.rasterizer.raster(VIEWS[i], this.opaqueVC);
               this.rasterizer.setBlending(true);
               this.rasterizer.raster(VIEWS[i], this.translucentVC);
               UnsafeUtil.memcpy(this.rasterizer.getRawFramebuffer(), outputBuffer + 2048L * (long)i);
            }
         }
      } else {
         if (!(state.getBlock() instanceof LiquidBlock)) {
            throw new IllegalStateException();
         }

         for (int i = 0; i < VIEWS.length; i++) {
            this.opaqueVC.reset();
            this.translucentVC.reset();
            this.bakeFluidState(state, i, blockRenderLayer);
            if (!this.opaqueVC.isEmpty() || !this.translucentVC.isEmpty()) {
               isAnyShaded |= this.opaqueVC.anyShaded | this.translucentVC.anyShaded;
               isAnyDarkend |= this.opaqueVC.anyDarkendTex | this.translucentVC.anyDarkendTex;
               anyTranslucent |= !this.translucentVC.isEmpty();
               anyDiscard |= this.opaqueVC.anyDiscard;
               this.rasterizer.setFaceCull(i == 1 || i == 2 || i == 4);
               this.rasterizer.clear();
               this.rasterizer.setBlending(false);
               this.rasterizer.raster(VIEWS[i], this.opaqueVC);
               this.rasterizer.setBlending(true);
               this.rasterizer.raster(VIEWS[i], this.translucentVC);
               UnsafeUtil.memcpy(this.rasterizer.getRawFramebuffer(), outputBuffer + 2048L * (long)i);
            }
         }
      }

      return (isAnyShaded ? 1 : 0) | (isAnyDarkend ? 2 : 0) | (anyTranslucent ? 4 : 0) | (anyDiscard ? 8 : 0);
   }

   private static void addView(int i, float pitch, float yaw, float rotation, int flip) {
      PoseStack stack = new PoseStack();
      stack.translate(0.5F, 0.5F, 0.5F);
      stack.mulPose(makeQuatFromAxisExact(new Vector3f(0.0F, 0.0F, 1.0F), rotation));
      stack.mulPose(makeQuatFromAxisExact(new Vector3f(1.0F, 0.0F, 0.0F), pitch));
      stack.mulPose(makeQuatFromAxisExact(new Vector3f(0.0F, 1.0F, 0.0F), yaw));
      stack.mulPoseMatrix(new Matrix4f().scale((float)(1 - 2 * (flip & 1)), (float)(1 - (flip & 2)), (float)(1 - (flip >> 1 & 2))));
      stack.translate(-0.5F, -0.5F, -0.5F);
      Matrix4f mat = new Matrix4f(stack.last().pose());
      mat = new Matrix4f().set(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -2.0F, 0.0F, -1.0F, -1.0F, 1.0F, 1.0F).mul(mat);
      VIEWS[i] = mat;
   }

   private static Quaternionf makeQuatFromAxisExact(Vector3f vec, float angle) {
      angle = (float)Math.toRadians((double)angle);
      float hangle = angle / 2.0F;
      float sinAngle = (float)Math.sin((double)hangle);
      float invVLength = (float)(1.0 / Math.sqrt((double)vec.lengthSquared()));
      return new Quaternionf(
         (double)(vec.x * invVLength * sinAngle), (double)(vec.y * invVLength * sinAngle), (double)(vec.z * invVLength * sinAngle), Math.cos((double)hangle)
      );
   }

   static {
      addView(0, -90.0F, 0.0F, 0.0F, 0);
      addView(1, 90.0F, 0.0F, 0.0F, 4);
      addView(2, 0.0F, 180.0F, 0.0F, 1);
      addView(3, 0.0F, 0.0F, 0.0F, 0);
      addView(4, 0.0F, 90.0F, 270.0F, 4);
      addView(5, 0.0F, 270.0F, 270.0F, 0);
   }
}
