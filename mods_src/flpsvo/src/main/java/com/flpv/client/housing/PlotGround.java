package com.flpv.client.housing;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.level.ChunkEvent.Load;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.opengl.GL30;

final class PlotGround implements AutoCloseable {
   private static final int PX = 8;
   private static final int FINE = 16;
   static final int PHOTO_W = 44;
   static final int PHOTO_H = 28;
   private static final int KEEP = 420;
   private static final int JOBS = 5;
   private static final long READ_NANOS = 2500000L;
   private static final int FAR = 128;
   private static final Map<Long, int[]> SEEN = Collections.synchronizedMap(new LinkedHashMap<Long, int[]>(4096, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<Long, int[]> var1) {
         return this.size() > 60000;
      }
   });
   private static final PlotGround.Look NOTHING = new PlotGround.Look(null, null, -1, false);
   private final Minecraft mc = Minecraft.getInstance();
   private final Map<BlockState, PlotGround.Look> coarse = new IdentityHashMap<>();
   private final Map<BlockState, PlotGround.Look> fine = new IdentityHashMap<>();
   private final Map<Long, PlotGround.Tile> tiles = new HashMap<>();
   private final ConcurrentLinkedQueue<Runnable> ready = new ConcurrentLinkedQueue<>();
   private long[] order = new long[0];
   private int rx0 = 1;
   private int rz0;
   private int rx1;
   private int rz1;
   private int running;
   private volatile boolean closed;
   int read;
   private int far = -1;
   private int farCx;
   private int farCz;
   private int photo;
   private int photoCx;
   private int photoCz;
   private int askCx;
   private int askCz;
   private int askRead;
   private PlotGround.Top[] ask;
   private long photoBorn;

   private static int[] sample(ClientLevel var0, int var1, int var2) {
      if (!var0.getChunkSource().hasChunk(var1, var2)) {
         return null;
      } else {
         int[] var3 = new int[16];
         MutableBlockPos var4 = new MutableBlockPos();

         for (int var5 = 0; var5 < 16; var5++) {
            int var6 = (var1 << 4) + var5 % 4 * 4 + 2;
            int var7 = (var2 << 4) + var5 / 4 * 4 + 2;
            int var8 = var0.getHeight(Types.WORLD_SURFACE, var6, var7) - 1;
            var4.set(var6, var8, var7);
            MapColor var9 = var0.getBlockState(var4).getMapColor(var0, var4);
            int var10 = var9 != null && var9 != MapColor.NONE ? var9.col : 2893858;
            float var11 = Math.max(0.55F, Math.min(1.1F, 0.8F + (var8 - var0.getSeaLevel()) / 120.0F));
            var3[var5] = 0xFF000000 | bright(var10 >> 16 & 0xFF, var11) << 16 | bright(var10 >> 8 & 0xFF, var11) << 8 | bright(var10 & 0xFF, var11);
         }

         return var3;
      }
   }

   private static int bright(int var0, float var1) {
      return Math.min(255, Math.round(var0 * var1));
   }

   private PlotGround.Look look(BlockState var1, int var2) {
      Map var3 = var2 == 8 ? this.coarse : this.fine;
      PlotGround.Look var4 = (PlotGround.Look)var3.get(var1);
      if (var4 == null) {
         try {
            var4 = this.make(var1, var2);
         } catch (LinkageError | RuntimeException var6) {
            var4 = this.plain(var1, var2);
         }

         var3.put(var1, var4);
      }

      return var4;
   }

   private PlotGround.Look make(BlockState var1, int var2) {
      int var3 = var2 * var2;
      if (var1.getBlock() instanceof LiquidBlock) {
         boolean var17 = var1.getFluidState().is(FluidTags.LAVA);
         short[] var18 = new short[var3];
         int[] var19 = new int[var3];

         for (int var21 = 0; var21 < var3; var21++) {
            float var23 = 0.9F + 0.2F * ((var21 * 7919 ^ var21 / var2 * 104729) & 15) / 15.0F;
            var18[var21] = 14;
            var19[var21] = var17 ? abgr(205.0F * var23, 92.0F * var23, 20.0F * var23) : abgr(46.0F * var23, 72.0F * var23, 104.0F * var23);
         }

         return new PlotGround.Look(var19, var18, -1, false);
      } else if (var1.getRenderShape() == RenderShape.INVISIBLE) {
         return NOTHING;
      } else {
         List var4 = var1.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs();
         if (var4.isEmpty()) {
            return NOTHING;
         } else {
            short[] var5 = new short[var3];
            int var6 = 0;

            for (int var7 = 0; var7 < var2; var7++) {
               for (int var8 = 0; var8 < var2; var8++) {
                  double var9 = (var8 + 0.5) / var2;
                  double var11 = (var7 + 0.5) / var2;
                  double var13 = -1.0;

                  for (AABB var16 : (List<AABB>)var4) {
                     if (var9 > var16.minX && var9 < var16.maxX && var11 > var16.minZ && var11 < var16.maxZ) {
                        var13 = Math.max(var13, var16.maxY);
                     }
                  }

                  var5[var7 * var2 + var8] = (short)(var13 < 0.0 ? -1L : Math.min(24L, Math.round(var13 * 16.0)));
                  if (var13 >= 0.0) {
                     var6++;
                  }
               }
            }

            if (var6 < var3 * 0.9F && var1.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) {
               return NOTHING;
            } else {
               BakedModel var20 = this.mc.getBlockRenderer().getBlockModel(var1);
               TextureAtlasSprite var22 = null;
               int var24 = -1;

               for (Direction var27 : new Direction[]{Direction.UP, null}) {
                  for (BakedQuad var28 : var20.getQuads(var1, var27, RandomSource.create(42L), ModelData.EMPTY, null)) {
                     if (var22 == null && (var27 != null || var28.getDirection() == Direction.UP)) {
                        var22 = var28.getSprite();
                        var24 = var28.isTinted() ? var28.getTintIndex() : -1;
                     }
                  }
               }

               if (var22 == null) {
                  var22 = var20.getParticleIcon(ModelData.EMPTY);
               }

               int[] var25 = missing(var22) ? flat(var1, var3) : pixels(var22, var2, var1.is(BlockTags.LEAVES));
               return new PlotGround.Look(var25, var5, var24, road(var1));
            }
         }
      }
   }

   private PlotGround.Look plain(BlockState var1, int var2) {
      short[] var3 = new short[var2 * var2];
      Arrays.fill(var3, (short)16);

      int[] var4;
      try {
         TextureAtlasSprite var5 = this.mc.getBlockRenderer().getBlockModelShaper().getParticleIcon(var1);
         var4 = missing(var5) ? flat(var1, var2 * var2) : pixels(var5, var2, true);
      } catch (RuntimeException var6) {
         var4 = flat(var1, var2 * var2);
      }

      return new PlotGround.Look(var4, var3, -1, false);
   }

   private static boolean missing(TextureAtlasSprite var0) {
      return var0 == null || var0.contents().name().equals(MissingTextureAtlasSprite.getLocation());
   }

   private static int[] flat(BlockState var0, int var1) {
      int var2 = 7037528;

      try {
         MapColor var3 = var0.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
         if (var3 != null && var3 != MapColor.NONE) {
            var2 = var3.col;
         }
      } catch (RuntimeException var4) {
      }

      int[] var5 = new int[var1];
      Arrays.fill(var5, abgr(var2 >> 16 & 0xFF, var2 >> 8 & 0xFF, var2 & 0xFF));
      return var5;
   }

   private static int[] pixels(TextureAtlasSprite var0, int var1, boolean var2) {
      int var3 = var0.contents().width();
      int var4 = var0.contents().height();
      int[] var5 = new int[var1 * var1];

      for (int var6 = 0; var6 < var1; var6++) {
         for (int var7 = 0; var7 < var1; var7++) {
            int var8 = var7 * var3 / var1;
            int var9 = Math.max(var8 + 1, (var7 + 1) * var3 / var1);
            int var10 = var6 * var4 / var1;
            int var11 = Math.max(var10 + 1, (var6 + 1) * var4 / var1);
            float var12 = 0.0F;
            float var13 = 0.0F;
            float var14 = 0.0F;
            float var15 = 0.0F;

            for (int var16 = var10; var16 < var11; var16++) {
               for (int var17 = var8; var17 < var9; var17++) {
                  int var18 = var0.getPixelRGBA(0, Math.min(var17, var3 - 1), Math.min(var16, var4 - 1));
                  float var19 = (var18 >>> 24) / 255.0F;
                  var12 += (var18 & 0xFF) * var19;
                  var13 += (var18 >> 8 & 0xFF) * var19;
                  var14 += (var18 >> 16 & 0xFF) * var19;
                  var15 += var19;
               }
            }

            float var20 = var15 / ((var9 - var8) * (var11 - var10));
            if (var2) {
               float var21 = (1.0F - var20) * (var9 - var8) * (var11 - var10);
               float var22 = (var9 - var8) * (var11 - var10);
               var5[var6 * var1 + var7] = abgr((var12 + 34.0F * var21) / var22, (var13 + 44.0F * var21) / var22, (var14 + 38.0F * var21) / var22);
            } else {
               var5[var6 * var1 + var7] = var20 < 0.5F ? 0 : abgr(var12 / var15, var13 / var15, var14 / var15);
            }
         }
      }

      return var5;
   }

   private static boolean road(BlockState var0) {
      MapColor var1 = var0.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
      return var1 == MapColor.DIRT
         || var1 == MapColor.STONE
         || var1 == MapColor.PODZOL
         || var1 == MapColor.SAND
         || var1 == MapColor.COLOR_GRAY
         || var1 == MapColor.COLOR_LIGHT_GRAY
         || var1 == MapColor.COLOR_BLACK
         || var1 == MapColor.COLOR_BROWN
         || var1 == MapColor.DEEPSLATE;
   }

   private static int abgr(float var0, float var1, float var2) {
      return 0xFF000000 | clamp(var2) << 16 | clamp(var1) << 8 | clamp(var0);
   }

   private static int clamp(float var0) {
      return var0 <= 0.0F ? 0 : (var0 >= 255.0F ? 255 : Math.round(var0));
   }

   private PlotGround.Top read(LevelChunk var1, int var2) {
      PlotGround.Top var3 = new PlotGround.Top(var2);
      int var4 = var1.getPos().getMinBlockX();
      int var5 = var1.getPos().getMinBlockZ();
      int var6 = var1.getMinBuildHeight();
      int var7 = 16 * var2;
      MutableBlockPos var8 = new MutableBlockPos();

      for (int var9 = 0; var9 < 16; var9++) {
         for (int var10 = 0; var10 < 16; var10++) {
            int var11 = var1.getHeight(Types.WORLD_SURFACE, var10, var9);
            int var12 = var2 * var2;
            int var13 = var9 * var2 * var7 + var10 * var2;
            int var14 = var13 + var2 / 2 * var7 + var2 / 2;
            int var15 = -32768;

            for (int var16 = var11; var16 >= var6 && var12 > 0 && var16 > var11 - 48; var16--) {
               BlockState var17 = var1.getBlockState(var8.set(var4 + var10, var16, var5 + var9));
               if (!var17.isAir()) {
                  PlotGround.Look var18 = this.look(var17, var2);
                  if (var18.up != null) {
                     int var19 = var18.tint < 0 ? -1 : this.mc.getBlockColors().getColor(var17, var1.getLevel(), var8, var18.tint);
                     int var20 = 0;

                     for (int var21 = 0; var20 < var2; var20++) {
                        for (int var22 = 0; var22 < var2; var21++) {
                           int var23 = var13 + var20 * var7 + var22;
                           if (var3.color[var23] == 0 && var18.up[var21] >= 0 && var18.color[var21] != 0) {
                              int var24 = var18.color[var21];
                              int var25 = var16 * 16 + var18.up[var21];
                              var3.color[var23] = var19 == -1
                                 ? var24
                                 : abgr(
                                    (var24 & 0xFF) * (var19 >> 16 & 0xFF) / 255.0F,
                                    (var24 >> 8 & 0xFF) * (var19 >> 8 & 0xFF) / 255.0F,
                                    (var24 >> 16 & 0xFF) * (var19 & 0xFF) / 255.0F
                                 );
                              var3.high[var23] = (short)var25;
                              if (var25 > var15) {
                                 var15 = var25;
                              }

                              if (var23 == var14) {
                                 var3.road[var9 * 16 + var10] = var18.road;
                              }

                              var12--;
                           }

                           var22++;
                        }
                     }
                  }
               }
            }

            if (var12 > 0) {
               for (int var26 = 0; var26 < var2; var26++) {
                  for (int var27 = 0; var27 < var2; var27++) {
                     int var28 = var13 + var26 * var7 + var27;
                     if (var3.color[var28] == 0) {
                        var3.color[var28] = -15460324;
                        var3.high[var28] = (short)(var6 * 16);
                     }
                  }
               }
            }

            var3.walk[var9 * 16 + var10] = (short)var15;
         }
      }

      return var3;
   }

   private static int at(PlotGround.Top[] var0, int var1, int var2, int var3, boolean var4) {
      int var5 = 16 * var1;
      var2 = Math.max(-var5, Math.min(2 * var5 - 1, var2));
      var3 = Math.max(-var5, Math.min(2 * var5 - 1, var3));
      PlotGround.Top var6 = var0[(Math.floorDiv(var3, var5) + 1) * 3 + Math.floorDiv(var2, var5) + 1];
      if (var6 == null || var4 && var6.color == null) {
         if (var4) {
            return -15394532;
         }

         var6 = var0[4];
         var2 = Math.max(0, Math.min(var5 - 1, var2));
         var3 = Math.max(0, Math.min(var5 - 1, var3));
      }

      int var7 = Math.floorMod(var3, var5) * var5 + Math.floorMod(var2, var5);
      return var4 ? var6.color[var7] : var6.high[var7];
   }

   private static NativeImage shade(PlotGround.Top[] var0, int var1, int var2, int var3, int var4, int var5) {
      byte var6 = 2;
      int var7 = 13 * var1;
      int var8 = Math.round(1.6F * var1);
      int var9 = Math.max(var8, (int)(var7 * 0.82F)) + var6 + 1;
      int var10 = Math.max(var8, (int)(var7 * 0.57F)) + var6 + 1;
      int var11 = var8 + var6 + 1;
      int var12 = var4 + var9 + var11;
      int var13 = var5 + var10 + var11;
      float[] var14 = new float[var12 * var13];
      float var15 = -1000.0F;
      int var16 = 0;

      for (int var17 = 0; var16 < var13; var16++) {
         for (int var18 = 0; var18 < var12; var17++) {
            var14[var17] = at(var0, var1, var2 - var9 + var18, var3 - var10 + var16, false) / 16.0F;
            var15 = Math.max(var15, var14[var17]);
            var18++;
         }
      }

      double[] var40 = new double[(var12 + 1) * (var13 + 1)];

      for (int var41 = 0; var41 < var13; var41++) {
         double var43 = 0.0;

         for (int var20 = 0; var20 < var12; var20++) {
            var43 += var14[var41 * var12 + var20];
            var40[(var41 + 1) * (var12 + 1) + var20 + 1] = var40[var41 * (var12 + 1) + var20 + 1] + var43;
         }
      }

      int var42 = Math.max(1, var1 / 4);
      int var44 = var7 / var42;
      int[] var19 = new int[var44 + 1];
      float var45 = 0.837F / var1;

      for (int var21 = 1; var21 <= var44; var21++) {
         var19[var21] = Math.round(0.57F * var21 * var42) * var12 + Math.round(0.82F * var21 * var42);
      }

      int var46 = var4 + 2 * var6;
      int var22 = var5 + 2 * var6;
      float[] var23 = new float[var46 * var22];
      int var24 = 0;

      for (int var25 = 0; var24 < var22; var24++) {
         for (int var26 = 0; var26 < var46; var25++) {
            int var27 = (var24 + var10 - var6) * var12 + var26 + var9 - var6;
            float var28 = var14[var27];
            float var29 = 1.0F;
            int var30 = Math.min(var44, (int)((var15 - var28) / (var45 * var42)) + 1);

            for (int var31 = 1; var31 <= var30 && var29 > 0.0F; var31++) {
               float var32 = var14[var27 - var19[var31]] - var31 * var42 * var45 - var28;
               if (var32 > 0.0F) {
                  var29 = Math.min(var29, 1.0F - var32 * 2.2F);
               }
            }

            var23[var25] = Math.max(0.0F, var29);
            var26++;
         }
      }

      float[] var47 = new float[var46 * var22];

      for (int var48 = 0; var48 < 2; var48++) {
         for (int var50 = 0; var50 < var22; var50++) {
            for (int var53 = 0; var53 < var46; var53++) {
               float var55 = 0.0F;
               int var57 = 0;

               for (int var59 = Math.max(0, var50 - 1); var59 <= Math.min(var22 - 1, var50 + 1); var59++) {
                  for (int var61 = Math.max(0, var53 - 1); var61 <= Math.min(var46 - 1, var53 + 1); var57++) {
                     var55 += var23[var59 * var46 + var61];
                     var61++;
                  }
               }

               var47[var50 * var46 + var53] = var55 / var57;
            }
         }

         float[] var51 = var23;
         var23 = var47;
         var47 = var51;
      }

      NativeImage var49 = new NativeImage(var4, var5, false);
      float var52 = (2 * var8 + 1) * (2 * var8 + 1);

      for (int var54 = 0; var54 < var5; var54++) {
         for (int var56 = 0; var56 < var4; var56++) {
            int var58 = var56 + var9;
            int var60 = var54 + var10;
            int var62 = var60 * var12 + var58;
            float var63 = var14[var62];
            float var33 = (float)(
               (
                     var40[(var60 + var8 + 1) * (var12 + 1) + var58 + var8 + 1]
                        - var40[(var60 - var8) * (var12 + 1) + var58 + var8 + 1]
                        - var40[(var60 + var8 + 1) * (var12 + 1) + var58 - var8]
                        + var40[(var60 - var8) * (var12 + 1) + var58 - var8]
                  )
                  / var52
            );
            float var34 = Math.max(0.5F, 1.0F - Math.max(0.0F, Math.min(6.0F, var33 - var63)) * 0.085F);
            float var35 = (var14[var62 + 1] - var14[var62 - 1] + var14[var62 + var12] - var14[var62 - var12]) / 2.0F;
            float var36 = Math.max(0.8F, Math.min(1.1F, 1.0F - var35 * 0.1F));
            float var37 = var23[(var54 + var6) * var46 + var56 + var6];
            float var38 = var34 * var36 * 0.93F;
            int var39 = at(var0, var1, var2 + var56, var3 + var54, true);
            var49.setPixelRGBA(
               var56,
               var54,
               abgr(
                  (var39 & 0xFF) * var38 * (var37 + (1.0F - var37) * 0.47F),
                  (var39 >> 8 & 0xFF) * var38 * (var37 * 0.985F + (1.0F - var37) * 0.56F),
                  (var39 >> 16 & 0xFF) * var38 * (var37 * 0.955F + (1.0F - var37) * 0.74F)
               )
            );
         }
      }

      return var49;
   }

   private static int upload(NativeImage var0, int var1) {
      int var2 = TextureUtil.generateTextureId();
      TextureUtil.prepareImage(var2, var1, var0.getWidth(), var0.getHeight());
      var0.upload(0, 0, 0, 0, 0, var0.getWidth(), var0.getHeight(), true, true, var1 > 0, true);
      if (var1 > 0) {
         GL30.glGenerateMipmap(3553);
      }

      return var2;
   }

   void frame(double var1, double var3, double var5, double var7) {
      Runnable var9;
      for (int var10 = 0; var10 < 6 && (var9 = this.ready.poll()) != null; var10++) {
         var9.run();
      }

      ClientLevel var24 = this.mc.level;
      if (var24 != null) {
         int var11 = (int)Math.floor(var1 / 16.0) - 1;
         int var12 = (int)Math.floor(var3 / 16.0) - 1;
         int var13 = (int)Math.floor(var5 / 16.0) + 1;
         int var14 = (int)Math.floor(var7 / 16.0) + 1;
         if (var11 != this.rx0 || var12 != this.rz0 || var13 != this.rx1 || var14 != this.rz1) {
            this.rx0 = var11;
            this.rz0 = var12;
            this.rx1 = var13;
            this.rz1 = var14;
            ArrayList var15 = new ArrayList();
            double var16 = (var11 + var13) / 2.0;
            double var18 = (var12 + var14) / 2.0;

            for (int var20 = var12; var20 <= var14; var20++) {
               for (int var21 = var11; var21 <= var13; var21++) {
                  var15.add(
                     new long[]{ChunkPos.asLong(var21, var20), Math.round(((var21 - var16) * (var21 - var16) + (var20 - var18) * (var20 - var18)) * 16.0)}
                  );
               }
            }

            ((List<long[]>)var15).sort(Comparator.comparingLong(var0 -> var0[1]));
            this.order = ((List<long[]>)var15).stream().mapToLong(var0 -> var0[0]).toArray();
         }

         long var25 = System.nanoTime() + 2500000L;

         for (long var30 : this.order) {
            if (!this.tiles.containsKey(var30)) {
               LevelChunk var22 = var24.getChunkSource().getChunkNow(ChunkPos.getX(var30), ChunkPos.getZ(var30));
               if (var22 != null) {
                  PlotGround.Tile var23 = new PlotGround.Tile(ChunkPos.getX(var30), ChunkPos.getZ(var30));
                  var23.top = this.read(var22, 8);
                  this.tiles.put(var30, var23);
                  this.read++;
                  if (System.nanoTime() > var25) {
                     break;
                  }
               }
            }
         }

         for (long var31 : this.order) {
            if (this.running >= 5) {
               break;
            }

            PlotGround.Tile var32 = this.tiles.get(var31);
            if (var32 != null && !var32.busy && !var32.failed && var32.texture == 0) {
               PlotGround.Top[] var33 = this.around(var24, var32);
               if (var33 != null) {
                  this.start(var32, var33);
               }
            }
         }

         this.photoFrame(var24);
         if (this.tiles.size() > 420) {
            this.tiles.values().removeIf(var1x -> {
               boolean var2 = !var1x.busy && (var1x.cx < this.rx0 - 3 || var1x.cx > this.rx1 + 3 || var1x.cz < this.rz0 - 3 || var1x.cz > this.rz1 + 3);
               if (var2 && var1x.texture != 0) {
                  TextureUtil.releaseTextureId(var1x.texture);
               }

               return var2;
            });
         }
      }
   }

   private PlotGround.Top[] around(ClientLevel var1, PlotGround.Tile var2) {
      PlotGround.Top[] var3 = new PlotGround.Top[9];
      int var4 = -1;

      for (int var5 = 0; var4 <= 1; var4++) {
         for (int var6 = -1; var6 <= 1; var5++) {
            PlotGround.Tile var7 = this.tiles.get(ChunkPos.asLong(var2.cx + var6, var2.cz + var4));
            if (var7 != null) {
               var3[var5] = var7.top;
            } else if (var1.getChunkSource().getChunkNow(var2.cx + var6, var2.cz + var4) != null) {
               return null;
            }

            var6++;
         }
      }

      return var3;
   }

   private void start(PlotGround.Tile var1, PlotGround.Top[] var2) {
      var1.busy = true;
      this.running++;
      CompletableFuture.<NativeImage>supplyAsync(() -> shade(var2, 8, 0, 0, 128, 128), Util.backgroundExecutor()).whenComplete((var2x, var3) -> this.give(() -> {
         this.running--;
         var1.busy = false;
         var1.top.color = null;
         if (var2x == null) {
            var1.failed = true;
            FLPV.LOGGER.warn("The ground of the chunk {} {} is not drawn: {}", new Object[]{var1.cx, var1.cz, String.valueOf(var3)});
         } else if (this.closed) {
            var2x.close();
         } else {
            var1.texture = upload(var2x, 3);
            var1.born = System.nanoTime();
         }
      }, var2x));
   }

   private void give(Runnable var1, NativeImage var2) {
      if (this.closed) {
         if (var2 != null) {
            var2.close();
         }
      } else {
         this.ready.add(var1);
         if (this.closed) {
            RenderSystem.recordRenderCall(this::drain);
         }
      }
   }

   private void drain() {
      Runnable var1;
      while ((var1 = this.ready.poll()) != null) {
         var1.run();
      }

      this.release();
   }

   int texture(int var1, int var2) {
      PlotGround.Tile var3 = this.tiles.get(ChunkPos.asLong(var1, var2));
      return var3 == null ? 0 : var3.texture;
   }

   float alpha(int var1, int var2) {
      PlotGround.Tile var3 = this.tiles.get(ChunkPos.asLong(var1, var2));
      return var3 != null && var3.texture != 0 ? Math.min(1.0F, (float)(System.nanoTime() - var3.born) / 2.6E8F) : 0.0F;
   }

   Map<Long, PlotGround.Top> tops() {
      HashMap var1 = new HashMap(this.tiles.size() * 2);

      for (Entry var3 : this.tiles.entrySet()) {
         var1.put((Long)var3.getKey(), ((PlotGround.Tile)var3.getValue()).top);
      }

      return var1;
   }

   int far(int var1, int var2) {
      if (this.far >= 0) {
         return this.far;
      } else {
         this.farCx = var1 - 64;
         this.farCz = var2 - 64;
         NativeImage var3 = new NativeImage(512, 512, true);
         boolean var4 = false;
         synchronized (SEEN) {
            for (Entry var7 : SEEN.entrySet()) {
               int var8 = ChunkPos.getX((Long)var7.getKey()) - this.farCx;
               int var9 = ChunkPos.getZ((Long)var7.getKey()) - this.farCz;
               if (var8 >= 0 && var9 >= 0 && var8 < 128 && var9 < 128) {
                  int[] var10 = (int[])var7.getValue();

                  for (int var11 = 0; var11 < 16; var11++) {
                     var3.setPixelRGBA(var8 * 4 + var11 % 4, var9 * 4 + var11 / 4, abgr(var10[var11] >> 16 & 0xFF, var10[var11] >> 8 & 0xFF, var10[var11] & 0xFF));
                  }

                  var4 = true;
               }
            }
         }

         if (var4) {
            return this.far = upload(var3, 0);
         } else {
            var3.close();
            return this.far = 0;
         }
      }
   }

   int[] farBlocks() {
      return new int[]{this.farCx * 16, this.farCz * 16, (this.farCx + 128) * 16, (this.farCz + 128) * 16};
   }

   void ask(int var1, int var2) {
      if ((this.photo == 0 || this.photoCx != var1 || this.photoCz != var2) && (this.ask == null || this.askCx != var1 || this.askCz != var2)) {
         this.askCx = var1;
         this.askCz = var2;
         this.askRead = 0;
         this.ask = new PlotGround.Top[9];
      }
   }

   int photo(int var1, int var2) {
      return this.photo != 0 && this.photoCx == var1 && this.photoCz == var2 ? this.photo : 0;
   }

   float photoAlpha() {
      return Math.min(1.0F, (float)(System.nanoTime() - this.photoBorn) / 3.0E8F);
   }

   private void photoFrame(ClientLevel var1) {
      if (this.ask != null && this.askRead <= 9) {
         if (this.askRead < 9) {
            LevelChunk var5 = var1.getChunkSource().getChunkNow(this.askCx + this.askRead % 3 - 1, this.askCz + this.askRead / 3 - 1);
            if (var5 != null) {
               this.ask[this.askRead] = this.read(var5, 16);
            }

            this.askRead++;
         } else {
            this.askRead++;
            if (this.ask[4] != null) {
               PlotGround.Top[] var2 = this.ask;
               int var3 = this.askCx;
               int var4 = this.askCz;
               CompletableFuture.<NativeImage>supplyAsync(() -> shade(var2, 16, -224, -96, 704, 448), Util.backgroundExecutor())
                  .whenComplete((var4x, var5x) -> this.give(() -> {
                     if (var4x != null) {
                        if (this.ask != var2) {
                           var4x.close();
                        } else {
                           this.ask = null;
                           if (this.photo != 0) {
                              TextureUtil.releaseTextureId(this.photo);
                           }

                           this.photo = upload(var4x, 3);
                           this.photoCx = var3;
                           this.photoCz = var4;
                           this.photoBorn = System.nanoTime();
                        }
                     }
                  }, var4x));
            }
         }
      }
   }

   String state() {
      int var1 = 0;

      for (PlotGround.Tile var3 : this.tiles.values()) {
         if (var3.texture != 0) {
            var1++;
         }
      }

      return "chunks " + this.tiles.size() + ", pictures " + var1 + ", busy " + this.running + ", photo " + (this.photo != 0) + ", far " + (this.far > 0);
   }

   boolean settled() {
      if (this.running <= 0 && this.ready.isEmpty() && (this.ask == null || this.askRead > 9)) {
         for (long var4 : this.order) {
            int var6 = ChunkPos.getX(var4);
            int var7 = ChunkPos.getZ(var4);
            if (var6 != this.rx0
               && var6 != this.rx1
               && var7 != this.rz0
               && var7 != this.rz1
               && this.mc.level != null
               && this.mc.level.getChunkSource().getChunkNow(var6, var7) != null) {
               PlotGround.Tile var8 = this.tiles.get(var4);
               if (var8 == null || var8.texture == 0) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private void release() {
      for (PlotGround.Tile var2 : this.tiles.values()) {
         if (var2.texture != 0) {
            TextureUtil.releaseTextureId(var2.texture);
         }

         var2.texture = 0;
      }

      this.tiles.clear();
      if (this.far > 0) {
         TextureUtil.releaseTextureId(this.far);
      }

      if (this.photo != 0) {
         TextureUtil.releaseTextureId(this.photo);
      }

      this.far = this.photo = 0;
   }

   @Override
   public void close() {
      this.closed = true;
      this.ask = null;
      this.coarse.clear();
      this.fine.clear();
      this.drain();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class Loads {
      @SubscribeEvent
      public static void onChunkLoad(Load var0) {
         if (var0.getLevel() instanceof ClientLevel var1) {
            ChunkPos var4 = var0.getChunk().getPos();
            int[] var3 = PlotGround.sample(var1, var4.x, var4.z);
            if (var3 != null) {
               PlotGround.SEEN.put(var4.toLong(), var3);
            }
         }
      }

      @SubscribeEvent
      public static void onLogout(LoggingOut var0) {
         PlotGround.SEEN.clear();
      }
   }

   private record Look(int[] color, short[] up, int tint, boolean road) {
   }

   private static final class Tile {
      final int cx;
      final int cz;
      PlotGround.Top top;
      boolean busy;
      boolean failed;
      int texture;
      long born;

      Tile(int var1, int var2) {
         this.cx = var1;
         this.cz = var2;
      }
   }

   static final class Top {
      final int n;
      int[] color;
      final short[] high;
      final short[] walk = new short[256];
      final boolean[] road = new boolean[256];

      Top(int var1) {
         this.n = var1;
         this.color = new int[256 * var1 * var1];
         this.high = new short[256 * var1 * var1];
      }
   }
}
