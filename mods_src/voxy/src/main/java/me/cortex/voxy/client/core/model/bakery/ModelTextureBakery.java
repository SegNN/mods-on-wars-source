package me.cortex.voxy.client.core.model.bakery;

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
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL45;

public class ModelTextureBakery {
   private static final Matrix4f[] VIEWS = new Matrix4f[6];
   private final GlViewCapture capture;
   private final ReuseVertexConsumer vc = new ReuseVertexConsumer();
   private final int width;
   private final int height;

   public ModelTextureBakery(int width, int height) {
      this.capture = new GlViewCapture(width, height);
      this.width = width;
      this.height = height;
   }

   public static int getMetaFromLayer(RenderType layer) {
      boolean hasDiscard = layer == RenderType.cutout() || layer == RenderType.cutoutMipped() || layer == RenderType.tripwire();
      boolean isMipped = layer == RenderType.cutoutMipped()
         || layer == RenderType.solid()
         || layer == RenderType.translucent()
         || layer == RenderType.tripwire();
      int meta = hasDiscard ? 1 : 0;
      return meta | (isMipped ? 2 : 0);
   }

   private void bakeBlockModel(BlockState state, RenderType layer) {
      if (state.getRenderShape() != RenderShape.INVISIBLE) {
         BakedModel model = Minecraft.getInstance().getModelManager().getBlockModelShaper().getBlockModel(state);
         int meta = getMetaFromLayer(layer);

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
               this.vc.quad(quad, meta | (quad.isTinted() ? 4 : 0));
            }
         }
      }
   }

   private void bakeFluidState(BlockState state, RenderType layer, int face) {
      int metadata = getMetaFromLayer(layer);
      metadata |= 4;
      this.vc.setDefaultMeta(metadata);
      Minecraft.getInstance().getBlockRenderer().renderLiquid(BlockPos.ZERO, new BlockAndTintGetter() {
         public float getShade(Direction direction, boolean shaded) {
            return 0.0F;
         }

         public LevelLightEngine getLightEngine() {
            return null;
         }

         public int getBrightness(LightLayer type, BlockPos pos) {
            return 0;
         }

         public int getBlockTint(BlockPos pos, ColorResolver colorResolver) {
            return 0;
         }

         @Nullable
         public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
         }

         public BlockState getBlockState(BlockPos pos) {
            return ModelTextureBakery.shouldReturnAirForFluid(pos, face) ? Blocks.AIR.defaultBlockState() : state;
         }

         public FluidState getFluidState(BlockPos pos) {
            return ModelTextureBakery.shouldReturnAirForFluid(pos, face) ? Blocks.AIR.defaultBlockState().getFluidState() : state.getFluidState();
         }

         public int getHeight() {
            return 0;
         }

         public int getMinBuildHeight() {
            return 0;
         }
      }, this.vc, state, state.getFluidState());
      this.vc.setDefaultMeta(0);
   }

   private static boolean shouldReturnAirForFluid(BlockPos pos, int face) {
      Vec3i fv = Direction.from3DDataValue(face).getNormal();
      int dot = fv.getX() * pos.getX() + fv.getY() * pos.getY() + fv.getZ() * pos.getZ();
      return dot >= 1;
   }

   public void free() {
      this.capture.free();
      this.vc.free();
   }

   public void renderToStream(BlockState state, int streamBuffer, int streamOffset) {
      this.capture.clear();
      boolean isBlock = true;
      RenderType layer;
      if (state.getBlock() instanceof LiquidBlock) {
         layer = ItemBlockRenderTypes.getRenderLayer(state.getFluidState());
         isBlock = false;
      } else if (state.getBlock() instanceof LeavesBlock) {
         layer = RenderType.solid();
      } else {
         layer = ItemBlockRenderTypes.getChunkRenderType(state);
      }

      BakedBlockEntityModel bbem = null;
      if (state.hasBlockEntity()) {
         bbem = BakedBlockEntityModel.bake(state);
      }

      int[] viewdat = new int[4];
      GL30.glEnable(2960);
      GL30.glEnable(2929);
      GL30.glEnable(2884);
      if (layer == RenderType.translucent()) {
         GL30.glEnable(3042);
         GL14C.glBlendFuncSeparate(773, 772, 1, 771);
      } else {
         GL30.glDisable(3042);
      }

      GL30.glStencilOp(7680, 7680, 7682);
      GL30.glStencilFunc(519, 1, 255);
      GL30.glStencilMask(255);
      GL30.glGetIntegerv(2978, viewdat);
      GL30.glBindFramebuffer(36160, this.capture.framebuffer.id);
      int blockTextureId = Minecraft.getInstance().getTextureManager().getTexture(new ResourceLocation("minecraft", "textures/atlas/blocks.png")).getId();
      if (isBlock) {
         this.vc.reset();
         this.bakeBlockModel(state, layer);
         if (!this.vc.isEmpty()) {
            BudgetBufferRenderer.setup(this.vc.getAddress(), this.vc.quadCount(), blockTextureId);
            Matrix4f mat = new Matrix4f();

            for (int i = 0; i < VIEWS.length; i++) {
               if (i != 1 && i != 2 && i != 4) {
                  GL30.glCullFace(1029);
               } else {
                  GL30.glCullFace(1028);
               }

               GL30.glViewport(i % 3 * this.width, i / 3 * this.height, this.width, this.height);
               mat.set(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, -1.0F, -1.0F, 0.0F, 1.0F).mul(VIEWS[i]);
               BudgetBufferRenderer.render(mat);
            }
         }

         GL30.glBindVertexArray(0);
      } else {
         if (!(state.getBlock() instanceof LiquidBlock)) {
            throw new IllegalStateException();
         }

         Matrix4f mat = new Matrix4f();

         for (int i = 0; i < VIEWS.length; i++) {
            if (i != 1 && i != 2 && i != 4) {
               GL30.glCullFace(1029);
            } else {
               GL30.glCullFace(1028);
            }

            this.vc.reset();
            this.bakeFluidState(state, layer, i);
            if (!this.vc.isEmpty()) {
               BudgetBufferRenderer.setup(this.vc.getAddress(), this.vc.quadCount(), blockTextureId);
               GL30.glViewport(i % 3 * this.width, i / 3 * this.height, this.width, this.height);
               mat.set(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, -1.0F, -1.0F, 0.0F, 1.0F).mul(VIEWS[i]);
               BudgetBufferRenderer.render(mat);
            }
         }

         GL30.glBindVertexArray(0);
      }

      if (bbem != null) {
         Matrix4f mat = new Matrix4f();

         for (int i = 0; i < VIEWS.length; i++) {
            if (i != 1 && i != 2 && i != 4) {
               GL30.glCullFace(1029);
            } else {
               GL30.glCullFace(1028);
            }

            GL30.glViewport(i % 3 * this.width, i / 3 * this.height, this.width, this.height);
            mat.set(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, -1.0F, -1.0F, 0.0F, 1.0F).mul(VIEWS[i]);
            bbem.render(mat, blockTextureId);
         }

         GL30.glBindVertexArray(0);
         bbem.release();
      }

      GL30.glViewport(viewdat[0], viewdat[1], viewdat[2], viewdat[3]);
      GL30.glDisable(2960);
      GL30.glDisable(3042);
      GL45.glTextureBarrier();
      this.capture.emitToStream(streamBuffer, streamOffset);
      GL30.glBindFramebuffer(36160, this.capture.framebuffer.id);
      GL30.glClearDepth(1.0);
      GL30.glClear(256);
      if (layer == RenderType.translucent()) {
         GL14.glBlendFuncSeparate(770, 771, 1, 771);
      }
   }

   private static void addView(int i, float pitch, float yaw, float rotation, int flip) {
      PoseStack stack = new PoseStack();
      stack.translate(0.5F, 0.5F, 0.5F);
      stack.mulPose(makeQuatFromAxisExact(new Vector3f(0.0F, 0.0F, 1.0F), rotation));
      stack.mulPose(makeQuatFromAxisExact(new Vector3f(1.0F, 0.0F, 0.0F), pitch));
      stack.mulPose(makeQuatFromAxisExact(new Vector3f(0.0F, 1.0F, 0.0F), yaw));
      stack.mulPoseMatrix(new Matrix4f().scale((float)(1 - 2 * (flip & 1)), (float)(1 - (flip & 2)), (float)(1 - (flip >> 1 & 2))));
      stack.translate(-0.5F, -0.5F, -0.5F);
      VIEWS[i] = new Matrix4f(stack.last().pose());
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
