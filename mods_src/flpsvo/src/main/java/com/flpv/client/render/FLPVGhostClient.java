package com.flpv.client.render;

import com.flpv.FLPV;
import com.flpv.network.FLPVGhostS2CPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.InflaterInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVGhostClient {
   private static final float ALPHA = 0.42F;
   private static final double DRAW_RANGE = 220.0;
   private static final Map<Integer, FLPVGhostClient.Ghost> GHOSTS = new HashMap<>();
   private static BufferBuilder bakeBuffer;

   private FLPVGhostClient() {
   }

   public static void accept(FLPVGhostS2CPacket var0) {
      switch (var0.type()) {
         case 0:
            FLPVGhostClient.Ghost var4 = GHOSTS.remove(var0.jobId());
            if (var4 != null) {
               var4.close();
            }

            FLPVGhostClient.Ghost var2 = decode(var0);
            if (var2 != null) {
               GHOSTS.put(var2.id, var2);
            }
            break;
         case 1:
            FLPVGhostClient.Ghost var3 = GHOSTS.get(var0.jobId());
            if (var3 != null) {
               var3.placed = var0.placed();
            }
            break;
         case 2:
            FLPVGhostClient.Ghost var1 = GHOSTS.remove(var0.jobId());
            if (var1 != null) {
               var1.close();
            }
            break;
         default:
            clearAll();
      }
   }

   public static void clearAll() {
      for (FLPVGhostClient.Ghost var1 : GHOSTS.values()) {
         var1.close();
      }

      GHOSTS.clear();
   }

   public static int ghostCount() {
      return GHOSTS.size();
   }

   public static int bakedLayers() {
      int var0 = 0;

      for (FLPVGhostClient.Ghost var2 : GHOSTS.values()) {
         if (var2.baked != null) {
            for (boolean var6 : var2.baked) {
               if (var6) {
                  var0++;
               }
            }
         }
      }

      return var0;
   }

   public static int ghostPlaced(int var0) {
      FLPVGhostClient.Ghost var1 = GHOSTS.get(var0);
      return var1 == null ? -1 : var1.placed;
   }

   private static FLPVGhostClient.Ghost decode(FLPVGhostS2CPacket var0) {
      try {
         FLPVGhostClient.Ghost var14;
         try (DataInputStream var1 = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(var0.data())))) {
            FLPVGhostClient.Ghost var2 = new FLPVGhostClient.Ghost();
            var2.id = var0.jobId();
            var2.ox = var0.ox();
            var2.oy = var0.oy();
            var2.oz = var0.oz();
            var2.sx = var0.sx();
            var2.sy = var0.sy();
            var2.sz = var0.sz();
            var2.placed = var0.placed();
            int var3 = var1.readInt();
            var2.palette = new BlockState[var3];

            for (int var4 = 0; var4 < var3; var4++) {
               CompoundTag var5 = NbtIo.read(var1);
               var2.palette[var4] = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), var5);
            }

            int var11 = var1.readInt();
            var2.order = new int[var11];
            var2.pal = new short[var11];
            var2.cells = new int[var2.sx * var2.sy * var2.sz];

            for (int var12 = 0; var12 < var11; var12++) {
               var2.order[var12] = var1.readInt();
               var2.pal[var12] = var1.readShort();
               if (var2.order[var12] >= 0 && var2.order[var12] < var2.cells.length) {
                  var2.cells[var2.order[var12]] = var2.pal[var12] + 1;
               }
            }

            var2.layerStart = new int[var2.sy];
            var2.layerEnd = new int[var2.sy];
            Arrays.fill(var2.layerStart, -1);
            int var13 = Math.max(1, var2.sx * var2.sz);

            for (int var6 = 0; var6 < var11; var6++) {
               int var7 = Math.min(var2.sy - 1, var2.order[var6] / var13);
               if (var2.layerStart[var7] < 0) {
                  var2.layerStart[var7] = var6;
               }

               var2.layerEnd[var7] = var6 + 1;
            }

            var2.vbo = new VertexBuffer[var2.sy];
            var2.baked = new boolean[var2.sy];
            var14 = var2;
         }

         return var14;
      } catch (Exception var10) {
         FLPV.LOGGER.error("Cannot read the ghost of job {}", var0.jobId(), var10);
         return null;
      }
   }

   private static boolean bake(Minecraft var0, FLPVGhostClient.Ghost var1, int var2) {
      ClientLevel var3 = var0.level;
      if (var3 == null) {
         return false;
      } else {
         if (bakeBuffer == null) {
            bakeBuffer = new BufferBuilder(131072);
         }

         BufferBuilder var4 = bakeBuffer;
         var4.begin(Mode.QUADS, DefaultVertexFormat.BLOCK);
         FLPVGhostClient.View var5 = new FLPVGhostClient.View(var1, var3);
         PoseStack var6 = new PoseStack();
         RandomSource var7 = RandomSource.create();
         int var8 = Math.max(1, var1.sx * var1.sz);
         int var9 = 0;

         for (int var10 = var1.layerStart[var2]; var10 < var1.layerEnd[var2]; var10++) {
            int var11 = var1.order[var10];
            BlockState var12 = var1.palette[var1.pal[var10]];
            int var13 = var11 % var1.sx;
            int var14 = var11 / var1.sx % var1.sz;
            BlockPos var15 = new BlockPos(var1.ox + var13, var1.oy + var2, var1.oz + var14);
            if (var3.getBlockState(var15) != var12) {
               var6.pushPose();
               var6.translate(var13, var2, var14);
               var0.getBlockRenderer().renderBatched(var12, var15, var5, var6, var4, true, var7);
               var6.popPose();
               var9++;
            }
         }

         RenderedBuffer var16 = var4.end();
         if (var9 == 0) {
            var16.release();
            return false;
         } else {
            VertexBuffer var17 = new VertexBuffer(Usage.STATIC);
            var17.bind();
            var17.upload(var16);
            VertexBuffer.unbind();
            var1.vbo[var2] = var17;
            return true;
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && !GHOSTS.isEmpty()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            Vec3 var2 = var0.getCamera().getPosition();
            boolean var3 = false;
            RenderType var4 = RenderType.translucent();
            boolean var5 = false;

            for (FLPVGhostClient.Ghost var7 : GHOSTS.values()) {
               if (var7.vbo != null) {
                  double var8 = var7.ox + var7.sx / 2.0 - var2.x;
                  double var10 = var7.oz + var7.sz / 2.0 - var2.z;
                  if (!(var8 * var8 + var10 * var10 > 48400.0)) {
                     for (int var12 = 0; var12 < var7.sy; var12++) {
                        if (var7.layerStart[var12] >= 0 && var7.layerStart[var12] >= var7.placed) {
                           if (!var7.baked[var12]) {
                              if (var3) {
                                 continue;
                              }

                              var3 = true;
                              var7.baked[var12] = true;

                              try {
                                 bake(var1, var7, var12);
                              } catch (Throwable var15) {
                                 FLPV.LOGGER.error("Ghost layer {} of job {} failed", new Object[]{var12, var7.id, var15});
                              }
                           }

                           VertexBuffer var13 = var7.vbo[var12];
                           if (var13 != null) {
                              if (!var5) {
                                 var4.setupRenderState();
                                 var5 = true;
                              }

                              ShaderInstance var14 = RenderSystem.getShader();
                              if (var14 != null) {
                                 RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.42F);
                                 if (var14.CHUNK_OFFSET != null) {
                                    var14.CHUNK_OFFSET
                                       .set((float)(var7.ox - var2.x), (float)(var7.oy - var2.y), (float)(var7.oz - var2.z));
                                 }

                                 var13.bind();
                                 var13.drawWithShader(new Matrix4f(var0.getPoseStack().last().pose()), var0.getProjectionMatrix(), var14);
                                 VertexBuffer.unbind();
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (var5) {
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               var4.clearRenderState();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      clearAll();
   }

   private static final class Ghost {
      int id;
      int ox;
      int oy;
      int oz;
      int sx;
      int sy;
      int sz;
      volatile int placed;
      BlockState[] palette;
      int[] order;
      short[] pal;
      int[] cells;
      int[] layerStart;
      int[] layerEnd;
      VertexBuffer[] vbo;
      boolean[] baked;

      void close() {
         if (this.vbo != null) {
            for (VertexBuffer var4 : this.vbo) {
               if (var4 != null) {
                  var4.close();
               }
            }

            this.vbo = null;
         }
      }
   }

   private static final class View implements BlockAndTintGetter {
      private final FLPVGhostClient.Ghost g;
      private final ClientLevel level;

      View(FLPVGhostClient.Ghost var1, ClientLevel var2) {
         this.g = var1;
         this.level = var2;
      }

      public BlockState getBlockState(BlockPos var1) {
         int var2 = var1.getX() - this.g.ox;
         int var3 = var1.getY() - this.g.oy;
         int var4 = var1.getZ() - this.g.oz;
         if (var2 >= 0 && var3 >= 0 && var4 >= 0 && var2 < this.g.sx && var3 < this.g.sy && var4 < this.g.sz) {
            int var5 = this.g.cells[(var3 * this.g.sz + var4) * this.g.sx + var2];
            if (var5 > 0) {
               return this.g.palette[var5 - 1];
            }
         }

         return this.level.getBlockState(var1);
      }

      public BlockEntity getBlockEntity(BlockPos var1) {
         return null;
      }

      public FluidState getFluidState(BlockPos var1) {
         return Fluids.EMPTY.defaultFluidState();
      }

      public int getHeight() {
         return this.level.getHeight();
      }

      public int getMinBuildHeight() {
         return this.level.getMinBuildHeight();
      }

      public float getShade(Direction var1, boolean var2) {
         return this.level.getShade(var1, var2);
      }

      public LevelLightEngine getLightEngine() {
         return this.level.getLightEngine();
      }

      public int getBlockTint(BlockPos var1, ColorResolver var2) {
         return this.level.getBlockTint(var1, var2);
      }
   }
}
