package com.fpsvo.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class Footprints {
   private static final int CAP = 4096;
   private static final int CHECK_PER_TICK = 48;
   private static final long LIFE = 36000L;
   private static final long FADE_FROM = 12000L;
   private static final double STRIDE = 0.72;
   private static final double TRACK_DIST = 48.0;
   private static final double DRAW_DIST = 40.0;
   private static final double SIDE = 0.12;
   private static final float HALF_W = 0.075F;
   private static final float HALF_L = 0.15F;
   private static final byte SNOW = 1;
   private static final byte DIRT = 2;
   private static final byte TURF = 3;
   private static final Path FILE = Path.of("config", "flpv", "footprints.txt");
   private static final double[] PX = new double[4096];
   private static final double[] PY = new double[4096];
   private static final double[] PZ = new double[4096];
   private static final float[] SIN = new float[4096];
   private static final float[] COS = new float[4096];
   private static final long[] BORN = new long[4096];
   private static final int[] LIGHT = new int[4096];
   private static final int[] STATE = new int[4096];
   private static final byte[] KIND = new byte[4096];
   private static final boolean[] LEFT = new boolean[4096];
   private static int head;
   private static int count;
   private static int checkAt;
   private static final Map<Integer, double[]> WALKERS = new HashMap<>();
   private static ClientLevel levelSeen;
   private static ResourceLocation texture;
   private static Boolean enabled;

   private Footprints() {
   }

   public static void register() {
      MinecraftForge.EVENT_BUS.addListener(Footprints::tick);
      MinecraftForge.EVENT_BUS.addListener(Footprints::render);
   }

   public static boolean enabled() {
      if (enabled == null) {
         try {
            enabled = !Files.exists(FILE) || !Files.readString(FILE).trim().equals("on=false");
         } catch (Exception var1) {
            enabled = true;
         }
      }

      return enabled;
   }

   public static void setEnabled(boolean var0) {
      enabled = var0;
      if (!var0) {
         clear();
      }

      try {
         Files.createDirectories(FILE.getParent());
         Files.writeString(FILE, "on=" + var0);
      } catch (Exception var2) {
      }
   }

   private static void clear() {
      count = 0;
      Arrays.fill(KIND, (byte)0);
   }

   private static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         ClientLevel var2 = var1.level;
         if (var2 != levelSeen) {
            levelSeen = var2;
            clear();
            WALKERS.clear();
         }

         if (var2 != null && !var1.isPaused() && enabled()) {
            Entity var3 = var1.getCameraEntity();
            if (var3 != null) {
               double var4 = var3.getX();
               double var6 = var3.getZ();

               for (Entity var9 : var2.entitiesForRendering()) {
                  if (var9 instanceof Player || var9 instanceof Mob) {
                     double var10 = var9.getX() - var4;
                     double var12 = var9.getZ() - var6;
                     if (!(var10 * var10 + var12 * var12 > 2304.0)) {
                        step((LivingEntity)var9, var2);
                     }
                  }
               }

               if (var2.getGameTime() % 200L == 0L) {
                  Iterator var14 = WALKERS.keySet().iterator();

                  while (var14.hasNext()) {
                     Entity var15 = var2.getEntity((Integer)var14.next());
                     if (var15 == null || !var15.isAlive()) {
                        var14.remove();
                     }
                  }
               }

               recheck(var2);
            }
         }
      }
   }

   private static void step(LivingEntity var0, ClientLevel var1) {
      if (var0.isAlive() && var0.onGround() && !var0.isPassenger() && !var0.isSpectator() && !var0.isInWater() && !var0.isSwimming() && !var0.isFallFlying()) {
         if (!(var0 instanceof Mob) || !(var0.getBbWidth() > 0.9F) && !(var0.getBbHeight() < 1.4F)) {
            double[] var2 = WALKERS.computeIfAbsent(var0.getId(), var1x -> new double[]{var0.getX(), var0.getZ(), 0.0});
            double var3 = var0.getX() - var2[0];
            double var5 = var0.getZ() - var2[1];
            double var7 = var3 * var3 + var5 * var5;
            if (!(var7 < 0.5184)) {
               var2[0] = var0.getX();
               var2[1] = var0.getZ();
               if (!(var7 > 9.0)) {
                  BlockPos var9 = BlockPos.containing(var0.getX(), var0.getY() + 0.01, var0.getZ());
                  if (var1.isLoaded(var9)) {
                     BlockState var10 = var1.getBlockState(var9);
                     double var11;
                     if (var10.is(Blocks.SNOW)) {
                        var11 = var9.getY() + ((Integer)var10.getValue(SnowLayerBlock.LAYERS)).intValue() / 8.0;
                     } else {
                        var9 = BlockPos.containing(var0.getX(), var0.getY() - 0.02, var0.getZ());
                        var10 = var1.getBlockState(var9);
                        var11 = var0.getY();
                     }

                     byte var13 = kind(var10);
                     if (var13 != 0) {
                        var2[2] = var2[2] == 0.0 ? 1.0 : 0.0;
                        boolean var14 = var2[2] == 0.0;
                        float var15 = (float)Math.sqrt(var7);
                        float var16 = (float)(var3 / var15);
                        float var17 = (float)(var5 / var15);
                        double var18 = var14 ? -0.12 : 0.12;
                        double var20 = var0.getX() - var17 * var18;
                        double var22 = var0.getZ() + var16 * var18;
                        int var24 = head;
                        head = (head + 1) % 4096;
                        if (count < 4096) {
                           count++;
                        }

                        PX[var24] = var20;
                        PY[var24] = var11 + 0.012;
                        PZ[var24] = var22;
                        SIN[var24] = var16;
                        COS[var24] = var17;
                        BORN[var24] = var1.getGameTime();
                        LIGHT[var24] = LevelRenderer.getLightColor(var1, BlockPos.containing(var20, var11 + 0.1, var22));
                        STATE[var24] = Block.getId(var10);
                        KIND[var24] = var13;
                        LEFT[var24] = var14;
                     }
                  }
               }
            }
         }
      }
   }

   private static byte kind(BlockState var0) {
      if (var0.is(Blocks.SNOW) || var0.is(Blocks.SNOW_BLOCK) || var0.is(Blocks.POWDER_SNOW)) {
         return 1;
      } else if (var0.is(Blocks.GRASS_BLOCK) || var0.is(Blocks.PODZOL) || var0.is(Blocks.MYCELIUM)) {
         return 3;
      } else {
         return (byte)(!var0.is(BlockTags.DIRT)
               && !var0.is(Blocks.DIRT_PATH)
               && !var0.is(Blocks.FARMLAND)
               && !var0.is(Blocks.MUD)
            ? 0
            : 2);
      }
   }

   private static void recheck(ClientLevel var0) {
      if (count != 0) {
         long var1 = var0.getGameTime();
         MutableBlockPos var3 = new MutableBlockPos();

         for (int var4 = 0; var4 < 48; var4++) {
            checkAt = (checkAt + 1) % 4096;
            int var5 = checkAt;
            if (KIND[var5] != 0) {
               if (var1 - BORN[var5] > 36000L) {
                  KIND[var5] = 0;
               } else {
                  var3.set(PX[var5], PY[var5] - 0.05, PZ[var5]);
                  if (var0.isLoaded(var3) && Block.getId(var0.getBlockState(var3)) != STATE[var5]) {
                     KIND[var5] = 0;
                  }
               }
            }
         }
      }
   }

   private static void render(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_ENTITIES && count != 0 && enabled()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null) {
            Vec3 var2 = var0.getCamera().getPosition();
            long var3 = var1.level.getGameTime();
            float var5 = var0.getPartialTick();
            BufferSource var6 = var1.renderBuffers().bufferSource();
            VertexConsumer var7 = null;
            Matrix4f var8 = var0.getPoseStack().last().pose();
            Matrix3f var9 = var0.getPoseStack().last().normal();
            double var10 = 1600.0;

            for (int var12 = 0; var12 < 4096; var12++) {
               byte var13 = KIND[var12];
               if (var13 != 0) {
                  double var14 = PX[var12] - var2.x;
                  double var16 = PY[var12] - var2.y;
                  double var18 = PZ[var12] - var2.z;
                  if (!(var14 * var14 + var18 * var18 > var10) && !(var16 > 8.0) && !(var16 < -24.0)) {
                     float var20 = (float)(var3 - BORN[var12]) + var5;
                     if (!(var20 > 36000.0F)) {
                        float var21 = var20 <= 12000.0F ? 0.0F : (var20 - 12000.0F) / 24000.0F;
                        float var22 = 1.0F - var21 * var21 * (3.0F - 2.0F * var21);
                        var22 *= Math.min(1.0F, var20 / 5.0F);
                        byte var23;
                        byte var24;
                        short var25;
                        float var26;
                        switch (var13) {
                           case 1:
                              var23 = 110;
                              var24 = 124;
                              var25 = 144;
                              var26 = 0.55F;
                              break;
                           case 3:
                              var23 = 51;
                              var24 = 46;
                              var25 = 26;
                              var26 = 0.4F;
                              break;
                           default:
                              var23 = 42;
                              var24 = 30;
                              var25 = 20;
                              var26 = 0.42F;
                        }

                        int var27 = Math.round(255.0F * var26 * var22);
                        if (var27 >= 3) {
                           if (var7 == null) {
                              var7 = var6.getBuffer(RenderType.entityTranslucent(texture()));
                           }

                           float var28 = SIN[var12];
                           float var29 = COS[var12];
                           float var30 = var28 * 0.15F;
                           float var31 = var29 * 0.15F;
                           float var32 = -var29 * 0.075F;
                           float var33 = var28 * 0.075F;
                           float var34 = (float)var14;
                           float var35 = (float)var16;
                           float var36 = (float)var18;
                           float var37 = LEFT[var12] ? 1.0F : 0.0F;
                           float var38 = 1.0F - var37;
                           int var39 = LIGHT[var12];
                           var7.vertex(var8, var34 - var30 - var32, var35, var36 - var31 - var33)
                              .color(var23, var24, var25, var27)
                              .uv(var37, 1.0F)
                              .overlayCoords(OverlayTexture.NO_OVERLAY)
                              .uv2(var39)
                              .normal(var9, 0.0F, 1.0F, 0.0F)
                              .endVertex();
                           var7.vertex(var8, var34 - var30 + var32, var35, var36 - var31 + var33)
                              .color(var23, var24, var25, var27)
                              .uv(var38, 1.0F)
                              .overlayCoords(OverlayTexture.NO_OVERLAY)
                              .uv2(var39)
                              .normal(var9, 0.0F, 1.0F, 0.0F)
                              .endVertex();
                           var7.vertex(var8, var34 + var30 + var32, var35, var36 + var31 + var33)
                              .color(var23, var24, var25, var27)
                              .uv(var38, 0.0F)
                              .overlayCoords(OverlayTexture.NO_OVERLAY)
                              .uv2(var39)
                              .normal(var9, 0.0F, 1.0F, 0.0F)
                              .endVertex();
                           var7.vertex(var8, var34 + var30 - var32, var35, var36 + var31 - var33)
                              .color(var23, var24, var25, var27)
                              .uv(var37, 0.0F)
                              .overlayCoords(OverlayTexture.NO_OVERLAY)
                              .uv2(var39)
                              .normal(var9, 0.0F, 1.0F, 0.0F)
                              .endVertex();
                        }
                     }
                  }
               }
            }

            if (var7 != null) {
               var6.endBatch(RenderType.entityTranslucent(texture()));
            }
         }
      }
   }

   private static ResourceLocation texture() {
      if (texture != null) {
         return texture;
      } else {
         byte var0 = 32;
         byte var1 = 64;
         NativeImage var2 = new NativeImage(var0, var1, true);

         for (int var3 = 0; var3 < var1; var3++) {
            for (int var4 = 0; var4 < var0; var4++) {
               float var5 = (float)var3 / (var1 - 1);
               float var6 = (var4 + 0.5F) / var0;
               float var7 = 0.5F + (var5 < 0.6F ? 0.04F * (0.6F - var5) : 0.0F);
               float var8;
               if (var5 < 0.62F) {
                  var8 = 0.4F * (float)Math.sqrt(Math.max(0.0, 1.0 - Math.pow((var5 - 0.31F) / 0.33F, 2.0)));
               } else if (var5 < 0.7F) {
                  var8 = 0.26F;
               } else {
                  var8 = 0.33F * (float)Math.sqrt(Math.max(0.0, 1.0 - Math.pow((var5 - 0.85F) / 0.16F, 2.0)));
               }

               float var9 = var8 - Math.abs(var6 - var7);
               float var10 = Math.max(0.0F, Math.min(1.0F, var9 * 14.0F));
               boolean var11 = (int)(var5 * 18.0F) % 2 == 0;
               float var12 = var5 > 0.62F && var5 < 0.7F ? 0.55F : (var11 ? 1.0F : 0.72F);
               int var13 = Math.round(255.0F * var10 * var12);
               var2.setPixelRGBA(var4, var3, var13 << 24 | 16777215);
            }
         }

         DynamicTexture var14 = new DynamicTexture(var2);
         var14.setFilter(true, false);
         texture = new ResourceLocation("fpsvo", "dynamic/footprint");
         Minecraft.getInstance().getTextureManager().register(texture, var14);
         return texture;
      }
   }
}
