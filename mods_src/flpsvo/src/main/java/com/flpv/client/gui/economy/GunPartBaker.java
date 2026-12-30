package com.flpv.client.gui.economy;

import com.flpv.FLPV;
import com.flpv.economy.FLPVWeaponAssembly;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntFunction;
import java.util.regex.Pattern;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class GunPartBaker {
   private static final GunPartBaker.Spec[] SPECS = new GunPartBaker.Spec[12];
   private static final Set<String> SKIP_TREE = Set.of(
      "lefthand", "righthand", "additional_magazine", "bullet_in_barrel", "camera", "views", "view", "positioning"
   );
   private static final Pattern SKIP_OWN = Pattern.compile(
      "(?i)(lefthand|righthand)(_pos)?|.*_pos\\d*|muzzle_flash\\d*|shell\\d*|laser_beam|bullet_chain|constraint\\d*"
   );
   private static final int PICTURE_W = 1000;
   private static final int SS = 2;
   private static final int PAD = 8;
   private static final float YAW = 16.0F;
   private static final float PITCH = 12.0F;
   private static final GunPartBaker.Baked[] READY = new GunPartBaker.Baked[SPECS.length];
   private static final boolean[] FAILED = new boolean[SPECS.length];
   private static final boolean[] WANTED = new boolean[SPECS.length];
   private static final boolean[] BUSY = new boolean[SPECS.length];
   private static final int[] STAND_EAST = new int[]{6, 0, 3, 4, 7, 5, 1, 10, 8, 9, 11};
   private static final int[] STAND_WEST = new int[]{1, 10, 8, 9, 11, 6, 0, 3, 4, 7, 5};
   private static final GunPartBaker.Baked[] STAND = new GunPartBaker.Baked[SPECS.length];

   private GunPartBaker() {
   }

   private static boolean valid(int var0) {
      return var0 >= 0 && var0 < SPECS.length && SPECS[var0] != null;
   }

   public static GunPartBaker.Baked get(int var0) {
      if (!valid(var0)) {
         return null;
      } else {
         if (READY[var0] == null && !FAILED[var0] && !BUSY[var0]) {
            WANTED[var0] = true;
         }

         return READY[var0];
      }
   }

   public static boolean failed(int var0) {
      return !valid(var0) || FAILED[var0];
   }

   private static int[] standIns(int var0) {
      return var0 != 0 && var0 != 3 && var0 != 4 && var0 != 5 && var0 != 6 && var0 != 7 ? STAND_WEST : STAND_EAST;
   }

   public static GunPartBaker.Baked getOrStandIn(int var0) {
      if (!valid(var0)) {
         return null;
      } else {
         GunPartBaker.Baked var1 = get(var0);
         if (var1 == null && FAILED[var0]) {
            if (STAND[var0] != null) {
               return STAND[var0];
            } else {
               int var2 = SPECS[var0].names.length;

               for (int var6 : standIns(var0)) {
                  if (var6 != var0 && valid(var6) && SPECS[var6].names.length == var2) {
                     GunPartBaker.Baked var7 = get(var6);
                     if (var7 == null && !FAILED[var6]) {
                        return null;
                     }

                     if (var7 != null) {
                        STAND[var0] = new GunPartBaker.Baked(
                           var7.w(), var7.h(), (String[])SPECS[var0].names.clone(), var7.rects(), var7.seams(), var7.parts(), var7.ghosts()
                        );
                        return STAND[var0];
                     }
                  }
               }

               return null;
            }
         } else {
            return var1;
         }
      }
   }

   public static boolean hopeless(int var0) {
      if (!valid(var0)) {
         return true;
      } else if (FAILED[var0] && STAND[var0] == null) {
         int var1 = SPECS[var0].names.length;

         for (int var5 : standIns(var0)) {
            if (var5 != var0 && valid(var5) && SPECS[var5].names.length == var1 && !FAILED[var5]) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         Minecraft var1 = Minecraft.getInstance();

         for (int var2 = 0; var2 < SPECS.length; var2++) {
            if (WANTED[var2]) {
               WANTED[var2] = false;
               if (ModList.get().isLoaded("tacz")) {
                  try {
                     READY[var2] = bake(var1, var2);
                     if (READY[var2] == null && !BUSY[var2]) {
                        FAILED[var2] = true;
                     }
                  } catch (Throwable var7) {
                     FAILED[var2] = true;
                     FLPV.LOGGER.warn("FrontPole: the TaCZ model of the assembly {} could not be drawn", SPECS[var2].gunId, var7);
                  } finally {
                     var1.getMainRenderTarget().bindWrite(true);
                  }

                  return;
               }

               FAILED[var2] = true;
            }
         }
      }
   }

   private static void walk(BedrockPart var0, PoseStack var1, int var2, Map<String, Integer> var3, IntFunction<VertexConsumer> var4) {
      String var5 = var0.name;
      if (var0.visible && (var5 == null || !SKIP_TREE.contains(var5))) {
         Integer var6 = var5 == null ? null : (Integer)var3.get(var5);
         int var7 = var6 != null ? var6 : var2;
         var1.pushPose();
         var0.translateAndRotateAndScale(var1);
         if (!var0.cubes.isEmpty() && (var5 == null || !SKIP_OWN.matcher(var5).matches())) {
            VertexConsumer var8 = (VertexConsumer)var4.apply(var7);
            if (var8 != null) {
               var0.compile(var1.last(), var8, 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }
         }

         ObjectListIterator var10 = var0.children.iterator();

         while (var10.hasNext()) {
            BedrockPart var9 = (BedrockPart)var10.next();
            walk(var9, var1, var7, var3, var4);
         }

         var1.popPose();
      }
   }

   private static void walkAll(BedrockGunModel var0, PoseStack var1, Map<String, Integer> var2, IntFunction<VertexConsumer> var3) {
      for (BedrockPart var5 : var0.getShouldRender()) {
         walk(var5, var1, 0, var2, var3);
      }
   }

   private static void view(PoseStack var0, boolean var1, boolean var2, boolean var3, boolean var4) {
      if (var4) {
         var0.mulPose(Axis.XP.rotationDegrees(-12.0F));
         var0.mulPose(Axis.YP.rotationDegrees(16.0F));
      }

      if (var2) {
         var0.mulPose(Axis.YP.rotationDegrees(180.0F));
      }

      if (var3) {
         var0.mulPose(Axis.XP.rotationDegrees(180.0F));
      }

      var0.scale(1.0F, -1.0F, 1.0F);
      if (var1) {
         var0.mulPose(Axis.YP.rotationDegrees(90.0F));
      }
   }

   private static GunPartBaker.Bounds measure(BedrockGunModel var0, Map<String, Integer> var1, int var2, boolean var3, boolean var4, boolean var5, boolean var6) {
      GunPartBaker.Bounds var7 = new GunPartBaker.Bounds(var2);
      PoseStack var8 = new PoseStack();
      view(var8, var3, var4, var5, var6);
      walkAll(var0, var8, var1, var1x -> {
         var7.part = var1x;
         return var7;
      });
      return var7;
   }

   private static GunPartBaker.Baked bake(Minecraft var0, int var1) {
      GunPartBaker.Spec var2 = SPECS[var1];
      ResourceLocation var3 = ResourceLocation.tryParse(var2.gunId);
      if (var3 == null) {
         return null;
      } else {
         Optional var4 = TimelessAPI.getClientGunIndex(var3);
         if (var4.isEmpty()) {
            FLPV.LOGGER.info("FrontPole: no TaCZ gun {} on this client, the assembly keeps its pictures", var2.gunId);
            return null;
         } else {
            GunDisplayInstance var5 = ((ClientGunIndex)var4.get()).getDefaultDisplay();
            BedrockGunModel var6 = var5 == null ? null : var5.getGunModel();
            ResourceLocation var7 = var5 == null ? null : var5.getModelTexture();
            if (var6 != null && var7 != null) {
               int var8 = var2.names.length;
               if (var8 != FLPVWeaponAssembly.parts(var1)) {
                  return null;
               } else {
                  HashMap var9 = new HashMap();

                  for (int var10 = 1; var10 < var8; var10++) {
                     for (String var14 : var2.bones[var10 - 1]) {
                        var9.put(var14, var10);
                     }
                  }

                  RenderType var75 = RenderType.entityCutoutNoCull(var7);
                  ItemStack var76 = GunItemBuilder.create().setId(var3).setAmmoCount(30).forceBuild();
                  RenderTarget var77 = var0.getMainRenderTarget();
                  Matrix4f var78 = RenderSystem.getProjectionMatrix();
                  VertexSorting var79 = RenderSystem.getVertexSorting();
                  PoseStack var15 = RenderSystem.getModelViewStack();
                  var15.pushPose();
                  var15.setIdentity();
                  RenderSystem.applyModelViewMatrix();
                  RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                  BufferSource var16 = var0.renderBuffers().bufferSource();
                  boolean var17 = Boolean.getBoolean("flpv.smoke") || Boolean.getBoolean("flpv.assemblyDump");
                  ArrayList var18 = new ArrayList();

                  try {
                     TextureTarget var19 = new TextureTarget(4, 4, true, Minecraft.ON_OSX);

                     try {
                        var19.bindWrite(true);
                        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, 4.0F, 4.0F, 0.0F, -100.0F, 100.0F), VertexSorting.ORTHOGRAPHIC_Z);
                        var6.cleanAnimationTransform();
                        PoseStack var20 = new PoseStack();
                        var20.scale(1.0E-4F, 1.0E-4F, 1.0E-4F);

                        try {
                           var6.render(var20, var76, ItemDisplayContext.FIXED, var75, 15728880, OverlayTexture.NO_OVERLAY);
                        } catch (RuntimeException var72) {
                           FLPV.LOGGER.warn("FrontPole: the visibility pass of {} failed, the bones are drawn as TaCZ left them", var2.gunId, var72);
                        }

                        var16.endBatch();
                     } finally {
                        var19.destroyBuffers();
                     }

                     GunPartBaker.Bounds var80 = measure(var6, var9, var8, false, false, false, false);

                     for (int var21 = 0; var21 < var8; var21++) {
                        if (var80.count[var21] == 0) {
                           FLPV.LOGGER.warn("FrontPole: the part {} of {} has nothing to draw, the assembly keeps its pictures", var2.names[var21], var2.gunId);
                           return null;
                        }
                     }

                     GunPartBaker.Bounds var81 = measure(var6, var9, var8, true, false, false, false);
                     boolean var82 = var81.allMaxX() - var81.allMinX() >= var80.allMaxX() - var80.allMinX();
                     if (!var82) {
                        var81 = var80;
                     }

                     int var23 = var8 - 1;
                     byte var24 = 1;
                     byte var25 = 4;
                     boolean var26 = var81.cx(var23) < var81.cx(var24);
                     boolean var27 = var81.cy(var25) < var81.cy(0);
                     GunPartBaker.Bounds var28 = measure(var6, var9, var8, var82, var26, var27, true);
                     float var29 = var28.allMinX();
                     float var30 = var28.allMaxX();
                     float var31 = var28.allMinY();
                     float var32 = var28.allMaxY();
                     float var33 = 2000.0F / Math.max(0.001F, var30 - var29);
                     float var34 = 16.0F - var29 * var33;
                     float var35 = 16.0F - var31 * var33;
                     float var36 = (var28.minZ + var28.maxZ) / 2.0F;
                     short var37 = 1016;
                     int var38 = Math.round((var32 - var31) * var33 / 2.0F) + 16;
                     if (var38 > 4 * var37) {
                        var38 = 4 * var37;
                     }

                     if (var38 <= 16) {
                        return null;
                     } else {
                        int[][] var39 = new int[var8][];
                        NativeImage[] var40 = new NativeImage[var8];
                        Lighting.setupFor3DItems();

                        for (int var41 = 0; var41 < var8; var41++) {
                           int var42 = Math.max(0, (int)Math.floor((var28.minX[var41] * var33 + var34) / 2.0F) - 2);
                           int var43 = Math.max(0, (int)Math.floor((var28.minY[var41] * var33 + var35) / 2.0F) - 2);
                           int var44 = Math.min(var37, (int)Math.ceil((var28.maxX[var41] * var33 + var34) / 2.0F) + 2);
                           int var45 = Math.min(var38, (int)Math.ceil((var28.maxY[var41] * var33 + var35) / 2.0F) + 2);
                           int var46 = Math.max(1, var44 - var42);
                           int var47 = Math.max(1, var45 - var43);
                           int var48 = var46 * 2;
                           int var49 = var47 * 2;
                           TextureTarget var50 = new TextureTarget(var48, var49, true, Minecraft.ON_OSX);

                           NativeImage var51;
                           try {
                              var50.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                              var50.clear(Minecraft.ON_OSX);
                              var50.bindWrite(true);
                              RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, var48, var49, 0.0F, -6000.0F, 6000.0F), VertexSorting.ORTHOGRAPHIC_Z);
                              PoseStack var52 = new PoseStack();
                              var52.translate(var34 - var42 * 2, var35 - var43 * 2, -var36 * var33);
                              var52.scale(var33, var33, var33);
                              view(var52, var82, var26, var27, true);
                              VertexConsumer var53 = var16.getBuffer(var75);
                              int var54 = var41;
                              walkAll(var6, var52, var9, var2x -> var2x == var54 ? var53 : null);
                              var16.endBatch();
                              var51 = new NativeImage(var48, var49, false);
                              RenderSystem.bindTexture(var50.getColorTextureId());
                              var51.downloadTexture(0, false);
                              var51.flipY();
                           } finally {
                              var50.destroyBuffers();
                           }

                           var18.add(var51);
                           var40[var41] = var51;
                           var39[var41] = new int[]{var42, var43, var46, var47};
                        }

                        if (!var17) {
                           var18.clear();
                           BUSY[var1] = true;
                           CompletableFuture.<GunPartBaker.Cut>supplyAsync(() -> cut(var2, var40, var39), Util.backgroundExecutor())
                              .whenComplete((var3x, var4x) -> var0.execute(() -> {
                                 BUSY[var1] = false;
                                 Object var5x = var4x;
                                 if (var4x == null) {
                                    try {
                                       READY[var1] = textures(var0, var1, var2, var3x, false);
                                    } catch (OutOfMemoryError | RuntimeException var7x) {
                                       var5x = var7x;
                                    }
                                 }

                                 if (var5x != null) {
                                    FAILED[var1] = true;
                                    FLPV.LOGGER.warn("FrontPole: the TaCZ model of the assembly {} could not be cut into parts", var2.gunId, var5x);
                                 }
                              }));
                           return null;
                        } else {
                           var18.clear();
                           GunPartBaker.Cut var84 = cut(var2, var40, var39);
                           GunPartBaker.Baked var86 = textures(var0, var1, var2, var84, true);
                           FLPV.LOGGER
                              .info(
                                 "FrontPole: assembly {} baked {}x{} rects {} seams {}",
                                 new Object[]{var2.gunId, var84.w, var84.h, Arrays.deepToString(var84.rects), Arrays.deepToString(var84.seams)}
                              );
                           dumpWhole(
                              var0,
                              var6,
                              var9,
                              var75,
                              var16,
                              var1,
                              var84.w,
                              var84.h,
                              var33,
                              var34 + var84.shiftX * 2,
                              var35 + var84.shiftY * 2,
                              var36,
                              var82,
                              var26,
                              var27,
                              var84.seams
                           );
                           return var86;
                        }
                     }
                  } finally {
                     for (NativeImage var58 : (java.util.List<NativeImage>)var18) {
                        var58.close();
                     }

                     var15.popPose();
                     RenderSystem.applyModelViewMatrix();
                     RenderSystem.setProjectionMatrix(var78, var79);
                     var77.bindWrite(true);
                  }
               }
            } else {
               return null;
            }
         }
      }
   }

   private static GunPartBaker.Cut cut(GunPartBaker.Spec var0, NativeImage[] var1, int[][] var2) {
      int var3 = var1.length;
      ArrayList var4 = new ArrayList<>(Arrays.asList(var1));

      GunPartBaker.Cut var44;
      try {
         int[][] var5 = new int[var3][];
         NativeImage[] var6 = new NativeImage[var3];

         for (int var7 = 0; var7 < var3; var7++) {
            NativeImage var8 = var1[var7];
            int var9 = var2[var7][0];
            int var10 = var2[var7][1];
            int var11 = var2[var7][2];
            int var12 = var2[var7][3];
            int[] var13 = opaqueBox(var8);
            if (var13 == null) {
               throw new IllegalStateException("the part " + var0.names[var7] + " draws no pixel, the assembly keeps its pictures");
            }

            int var14 = Math.max(0, var13[0] / 2 - 1);
            int var15 = Math.max(0, var13[1] / 2 - 1);
            int var16 = Math.min(var11, (var13[2] + 2 - 1) / 2 + 1);
            int var17 = Math.min(var12, (var13[3] + 2 - 1) / 2 + 1);
            NativeImage var18 = new NativeImage((var16 - var14) * 2, (var17 - var15) * 2, true);
            var4.add(var18);

            for (int var19 = 0; var19 < var18.getHeight(); var19++) {
               for (int var20 = 0; var20 < var18.getWidth(); var20++) {
                  var18.setPixelRGBA(var20, var19, var8.getPixelRGBA(var14 * 2 + var20, var15 * 2 + var19));
               }
            }

            var4.remove(var8);
            var8.close();
            var6[var7] = var18;
            var5[var7] = new int[]{var9 + var14, var10 + var15, var16 - var14, var17 - var15};
         }

         int var26 = Integer.MAX_VALUE;
         int var27 = Integer.MAX_VALUE;
         int var28 = 0;
         int var29 = 0;

         for (int[] var36 : var5) {
            var26 = Math.min(var26, var36[0]);
            var27 = Math.min(var27, var36[1]);
            var28 = Math.max(var28, var36[0] + var36[2]);
            var29 = Math.max(var29, var36[1] + var36[3]);
         }

         int var31 = 8 - var26;
         int var33 = 8 - var27;
         int var35 = var28 - var26 + 16;
         int var37 = var29 - var27 + 16;
         boolean[][] var38 = new boolean[var3][];
         NativeImage[] var39 = new NativeImage[var3];

         for (int var40 = 0; var40 < var3; var40++) {
            var5[var40][0] = var5[var40][0] + var31;
            var5[var40][1] = var5[var40][1] + var33;
            NativeImage var42 = var6[var40];
            var38[var40] = mask(var42, var5[var40][0], var5[var40][1], var5[var40][2], var5[var40][3], var35, var37);
            var39[var40] = ghost(var42);
            var4.add(var39[var40]);
         }

         int[][] var41 = new int[var3 - 1][];

         for (int var43 = 1; var43 < var3; var43++) {
            var41[var43 - 1] = seam(var38, var43, var5[var43], var35, var37);
         }

         var4.clear();
         var44 = new GunPartBaker.Cut(var35, var37, var31, var33, var5, var41, var6, var39);
      } finally {
         for (NativeImage var23 : (java.util.List<NativeImage>)var4) {
            var23.close();
         }
      }

      return var44;
   }

   private static GunPartBaker.Baked textures(Minecraft var0, int var1, GunPartBaker.Spec var2, GunPartBaker.Cut var3, boolean var4) {
      int var5 = var3.parts.length;
      ResourceLocation[] var6 = new ResourceLocation[var5];
      ResourceLocation[] var7 = new ResourceLocation[var5];

      for (int var8 = 0; var8 < var5; var8++) {
         if (var4) {
            dump(var0, var3.parts[var8], "asm_" + var1 + "_" + var8 + ".png");
            dump(var0, var3.ghosts[var8], "asm_" + var1 + "_" + var8 + "_ghost.png");
         }

         var6[var8] = register(var0, "assembly/" + var1 + "/" + var8, var3.parts[var8]);
         var7[var8] = register(var0, "assembly/" + var1 + "/" + var8 + "_ghost", var3.ghosts[var8]);
      }

      return new GunPartBaker.Baked(var3.w, var3.h, (String[])var2.names.clone(), var3.rects, var3.seams, var6, var7);
   }

   private static int alpha(NativeImage var0, int var1, int var2) {
      return var0.getPixelRGBA(var1, var2) >>> 24 & 0xFF;
   }

   private static int[] opaqueBox(NativeImage var0) {
      int var1 = Integer.MAX_VALUE;
      int var2 = Integer.MAX_VALUE;
      int var3 = -1;
      int var4 = -1;

      for (int var5 = 0; var5 < var0.getHeight(); var5++) {
         for (int var6 = 0; var6 < var0.getWidth(); var6++) {
            if (alpha(var0, var6, var5) > 40) {
               var1 = Math.min(var1, var6);
               var2 = Math.min(var2, var5);
               var3 = Math.max(var3, var6 + 1);
               var4 = Math.max(var4, var5 + 1);
            }
         }
      }

      return var3 < 0 ? null : new int[]{var1, var2, var3, var4};
   }

   private static boolean[] mask(NativeImage var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      boolean[] var7 = new boolean[var5 * var6];

      for (int var8 = 0; var8 < var4; var8++) {
         for (int var9 = 0; var9 < var3; var9++) {
            boolean var10 = false;

            for (int var11 = 0; var11 < 2 && !var10; var11++) {
               for (int var12 = 0; var12 < 2 && !var10; var12++) {
                  var10 = alpha(var0, var9 * 2 + var12, var8 * 2 + var11) > 40;
               }
            }

            int var13 = var1 + var9;
            int var14 = var2 + var8;
            if (var10 && var13 < var5 && var14 < var6) {
               var7[var14 * var5 + var13] = true;
            }
         }
      }

      return var7;
   }

   private static NativeImage ghost(NativeImage var0) {
      int var1 = var0.getWidth();
      int var2 = var0.getHeight();
      byte var3 = 3;
      NativeImage var4 = new NativeImage(var1, var2, true);
      int[][] var5 = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

      for (int var6 = 0; var6 < var2; var6++) {
         for (int var7 = 0; var7 < var1; var7++) {
            if (alpha(var0, var7, var6) > 40) {
               boolean var8 = false;

               for (int[] var12 : var5) {
                  for (int var13 = 1; var13 <= var3 && !var8; var13++) {
                     int var14 = var7 + var12[0] * var13;
                     int var15 = var6 + var12[1] * var13;
                     var8 = var14 < 0 || var15 < 0 || var14 >= var1 || var15 >= var2 || alpha(var0, var14, var15) <= 40;
                  }

                  if (var8) {
                     break;
                  }
               }

               int var16 = var8 ? ((var7 / 10 + var6 / 10) % 2 == 0 ? 245 : 60) : 34;
               var4.setPixelRGBA(var7, var6, var16 << 24 | 16777215);
            }
         }
      }

      return var4;
   }

   private static int[] seam(boolean[][] var0, int var1, int[] var2, int var3, int var4) {
      int[] var5 = new int[var3 * var4];

      for (boolean[] var9 : var0) {
         for (int var10 = 0; var10 < var9.length; var10++) {
            if (var9[var10]) {
               var5[var10]++;
            }
         }
      }

      boolean[] var37 = var0[var1];
      ArrayList var38 = new ArrayList();
      byte var39 = 2;

      for (int var40 = var2[1]; var40 < var2[1] + var2[3] && var40 < var4; var40++) {
         for (int var42 = var2[0]; var42 < var2[0] + var2[2] && var42 < var3; var42++) {
            if (var37[var40 * var3 + var42]) {
               boolean var11 = false;

               for (int var12 = -var39; var12 <= var39 && !var11; var12++) {
                  for (int var13 = -var39; var13 <= var39 && !var11; var13++) {
                     int var14 = var42 + var13;
                     int var15 = var40 + var12;
                     if (var14 >= 0 && var15 >= 0 && var14 < var3 && var15 < var4) {
                        int var16 = var15 * var3 + var14;
                        var11 = !var37[var16] && var5[var16] > 0;
                     }
                  }
               }

               if (var11) {
                  var38.add(new int[]{var42, var40});
               }
            }
         }
      }

      double var17;
      double var19;
      double var41;
      double var43;
      double var44;
      double var45;
      if (var38.size() < 3) {
         var41 = var2[0] + var2[2] / 2.0;
         var43 = var2[1] + var2[3] / 2.0;
         boolean var21 = var2[2] >= var2[3];
         var44 = var21 ? 1.0 : 0.0;
         var45 = var21 ? 0.0 : 1.0;
         double var22 = (var21 ? var2[2] : var2[3]) * 0.3;
         var17 = -var22;
         var19 = var22;
      } else {
         double var46 = 0.0;
         double var23 = 0.0;

         for (int[] var26 : (java.util.List<int[]>)var38) {
            var46 += var26[0];
            var23 += var26[1];
         }

         var41 = var46 / var38.size();
         var43 = var23 / var38.size();
         double var49 = 0.0;
         double var27 = 0.0;
         double var29 = 0.0;

         for (int[] var32 : (java.util.List<int[]>)var38) {
            double var33 = var32[0] - var41;
            double var35 = var32[1] - var43;
            var49 += var33 * var33;
            var27 += var35 * var35;
            var29 += var33 * var35;
         }

         double var54 = 0.5 * Math.atan2(2.0 * var29, var49 - var27);
         var44 = Math.cos(var54);
         var45 = Math.sin(var54);
         double[] var55 = new double[var38.size()];

         for (int var34 = 0; var34 < var55.length; var34++) {
            var55[var34] = (((int[])var38.get(var34))[0] - var41) * var44 + (((int[])var38.get(var34))[1] - var43) * var45;
         }

         Arrays.sort(var55);
         var17 = var55[(int)(var55.length * 0.05)];
         var19 = var55[Math.min(var55.length - 1, (int)(var55.length * 0.95))];
         if (var19 - var17 < 16.0) {
            double var56 = (var19 + var17) / 2.0;
            var17 = var56 - 8.0;
            var19 = var56 + 8.0;
         }
      }

      double var47 = var41 + var44 * var17;
      double var48 = var43 + var45 * var17;
      double var50 = var41 + var44 * var19;
      double var51 = var43 + var45 * var19;
      if (var47 > var50 + 0.5 || Math.abs(var47 - var50) <= 0.5 && var48 > var51) {
         double var52 = var47;
         var47 = var50;
         var50 = var52;
         var52 = var48;
         var48 = var51;
         var51 = var52;
      }

      return new int[]{(int)Math.round(var47), (int)Math.round(var48), (int)Math.round(var50), (int)Math.round(var51)};
   }

   private static ResourceLocation register(Minecraft var0, String var1, NativeImage var2) {
      ResourceLocation var3 = new ResourceLocation("flpv", var1);
      DynamicTexture var4 = new DynamicTexture(var2);
      var0.getTextureManager().register(var3, var4);
      var4.setFilter(true, false);
      var4.setPixels(null);
      return var3;
   }

   private static void dumpWhole(
      Minecraft var0,
      BedrockGunModel var1,
      Map<String, Integer> var2,
      RenderType var3,
      BufferSource var4,
      int var5,
      int var6,
      int var7,
      float var8,
      float var9,
      float var10,
      float var11,
      boolean var12,
      boolean var13,
      boolean var14,
      int[][] var15
   ) {
      int var16 = var6 * 2;
      int var17 = var7 * 2;
      TextureTarget var18 = new TextureTarget(var16, var17, true, Minecraft.ON_OSX);

      try {
         NativeImage var19 = new NativeImage(var16, var17, false);

         try {
            var18.setClearColor(0.23F, 0.28F, 0.34F, 1.0F);
            var18.clear(Minecraft.ON_OSX);
            var18.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, var16, var17, 0.0F, -6000.0F, 6000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            PoseStack var20 = new PoseStack();
            var20.translate(var9, var10, -var11 * var8);
            var20.scale(var8, var8, var8);
            view(var20, var12, var13, var14, true);
            VertexConsumer var21 = var4.getBuffer(var3);
            walkAll(var1, var20, var2, var1x -> var21);
            var4.endBatch();
            RenderSystem.bindTexture(var18.getColorTextureId());
            var19.downloadTexture(0, false);
            var19.flipY();

            for (int[] var25 : var15) {
               for (int var26 = 0; var26 <= 200; var26++) {
                  int var27 = Math.round((var25[0] + (var25[2] - var25[0]) * var26 / 200.0F) * 2.0F);
                  int var28 = Math.round((var25[1] + (var25[3] - var25[1]) * var26 / 200.0F) * 2.0F);

                  for (int var29 = -1; var29 <= 1; var29++) {
                     if (var27 + var29 >= 0 && var27 + var29 < var16 && var28 >= 0 && var28 < var17) {
                        var19.setPixelRGBA(var27 + var29, var28, -16776961);
                     }

                     if (var27 >= 0 && var27 < var16 && var28 + var29 >= 0 && var28 + var29 < var17) {
                        var19.setPixelRGBA(var27, var28 + var29, -16776961);
                     }
                  }
               }
            }

            dump(var0, var19, "asm_" + var5 + "_all.png");
         } catch (Throwable var35) {
            try {
               var19.close();
            } catch (Throwable var34) {
               var35.addSuppressed(var34);
            }

            throw var35;
         }

         var19.close();
      } finally {
         var18.destroyBuffers();
      }
   }

   private static void dump(Minecraft var0, NativeImage var1, String var2) {
      try {
         File var3 = new File(var0.gameDirectory, "smoke");
         var3.mkdirs();
         var1.writeToFile(new File(var3, var2));
      } catch (Exception var4) {
         FLPV.LOGGER.warn("FrontPole: assembly dump {} failed: {}", var2, var4.toString());
      }
   }

   static {
      SPECS[0] = new GunPartBaker.Spec(
         "tacz:ak47",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "ПРИКЛАД", "КРЫШКА КОРОБКИ", "РУКОЯТКА", "МАГАЗИН", "ЦЕВЬЁ", "СТВОЛ С МУШКОЙ"},
         new String[][]{{"stock_default"}, {"upper2"}, {"grip2"}, {"mag_and_bullet"}, {"handguard2"}, {"barrel3", "muzzle_default", "iron_sight4"}}
      );
      SPECS[1] = new GunPartBaker.Spec(
         "tacz:m4a1",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "ПРИКЛАД", "ПЛАНКА С ЦЕЛИКОМ", "РУКОЯТКА", "МАГАЗИН", "ЦЕВЬЁ", "СТВОЛ С МУШКОЙ"},
         new String[][]{
            {"attachment_adapter", "buffer"},
            {"body_rail", "rear_sight"},
            {"grip2"},
            {"mag_and_bullet"},
            {"handguard_tactical", "handguard_default"},
            {"barrel", "muzzle_default", "fore_sight3", "fore_sights", "sight_folded", "sight2"}
         }
      );
      SPECS[2] = new GunPartBaker.Spec(
         "tacz:g36k",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "СКЛАДНОЙ ПРИКЛАД", "РУКОЯТКА С ПРИЦЕЛОМ", "РУКОЯТКА", "МАГАЗИН", "ЦЕВЬЁ С ПЛАМЕГАСИТЕЛЕМ"},
         new String[][]{
            {"stock_default", "attachment_adapter"},
            {"top_rail", "rear_sight", "fore_sight"},
            {"pistol_grip"},
            {"mag_and_bullet"},
            {"handguard", "barrel", "muzzle_default", "handguard_tactical"}
         }
      );
      SPECS[3] = new GunPartBaker.Spec(
         "maxstuff:ak12",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "ПРИКЛАД", "КРЫШКА С ПЛАНКОЙ", "РУКОЯТКА", "МАГАЗИН", "ЦЕВЬЁ", "СТВОЛ С ДТК"},
         new String[][]{
            {"attachment_adapter2"}, {"upper3", "rail2", "sight", "bone13"}, {"group21"}, {"mag_and_bullet"}, {"handguard"}, {"barrel2", "muzzle_default"}
         }
      );
      SPECS[4] = new GunPartBaker.Spec(
         "tacz:rpk",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "КРЫШКА КОРОБКИ", "ЦЕЛИК", "РУКОЯТКА", "МАГАЗИН", "ЦЕВЬЁ", "СТВОЛ С МУШКОЙ"},
         new String[][]{{"upper2"}, {"iron_sight"}, {"grip2", "trigger2"}, {"mag_and_bullet"}, {"handguard"}, {"barrel2", "iron_sight2"}}
      );
      SPECS[5] = new GunPartBaker.Spec(
         "tacz:sks_tactical",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "ЦЕЛИК", "ЗАТВОР", "СПУСКОВОЙ МЕХАНИЗМ", "МАГАЗИН", "ЦЕВЬЁ", "СТВОЛ С МУШКОЙ"},
         new String[][]{{"rearsight"}, {"bolt"}, {"trigger", "safety"}, {"mag_and_bullet"}, {"tacticalhandguard"}, {"barrel", "sight"}}
      );
      SPECS[6] = new GunPartBaker.Spec(
         "maxstuff:ak74m",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "КРЫШКА КОРОБКИ", "ЦЕЛИК", "РУКОЯТКА", "МАГАЗИН", "ЦЕВЬЁ С ГАЗОВОЙ ТРУБКОЙ", "СТВОЛ С ДТК"},
         new String[][]{
            {"upper2"},
            {"iron_sight3"},
            {"grip2", "trigger2"},
            {"mag_and_bullet"},
            {"handguard_default", "handguard2", "handguard_tactical", "gastube"},
            {"barrel3", "muzzle_default", "iron_sight4"}
         }
      );
      SPECS[7] = new GunPartBaker.Spec(
         "maxstuff:dragonuv_svd",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "ПРИКЛАД", "КРЫШКА КОРОБКИ", "СПУСКОВОЙ МЕХАНИЗМ", "МАГАЗИН", "ЦЕВЬЁ", "СТВОЛ С ПЛАМЕГАСИТЕЛЕМ"},
         new String[][]{{"stock"}, {"dustcover"}, {"trigger", "safety"}, {"mag_and_bullet"}, {"handguard"}, {"barrel", "muzzle_default"}}
      );
      SPECS[8] = new GunPartBaker.Spec(
         "tacz:hk416d",
         new String[]{"НИЖНИЙ РЕСИВЕР", "ТРУБА ПРИКЛАДА", "ВЕРХНИЙ РЕСИВЕР", "РУКОЯТКА", "МАГАЗИН", "ЦЕВЬЁ", "СТВОЛ С МУШКОЙ"},
         new String[][]{
            {"buffer"},
            {"upper", "charge_handle", "rear_sight"},
            {"Grip"},
            {"magazine_bullet"},
            {"handguard", "side_rail"},
            {"barrel", "muzzle_default", "fore_sight"}
         }
      );
      SPECS[9] = new GunPartBaker.Spec(
         "tacz:scar_l",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "СКЛАДНОЙ ПРИКЛАД", "ПЛАНКА С ПРИЦЕЛАМИ", "РУКОЯТКА", "МАГАЗИН", "ЦЕВЬЁ", "СТВОЛ С ПЛАМЕГАСИТЕЛЕМ"},
         new String[][]{
            {"stock_default"}, {"rails", "sights"}, {"grip", "trigger"}, {"mag_and_bullet"}, {"handguard_default"}, {"barrel", "barrel2", "muzzle_default"}
         }
      );
      SPECS[10] = new GunPartBaker.Spec(
         "tacz:m16a4",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "ПРИКЛАД", "ЗАТВОРНАЯ РАМА", "ПРИЦЕЛЫ", "МАГАЗИН", "ЦЕВЬЁ", "ПЛАМЕГАСИТЕЛЬ"},
         new String[][]{
            {"stock_default"}, {"pull2"}, {"sights", "fore_sight3"}, {"mag_and_bullet"}, {"handguard_default", "handguard_tactical"}, {"muzzle_default"}
         }
      );
      SPECS[11] = new GunPartBaker.Spec(
         "tacz:m249",
         new String[]{"СТВОЛЬНАЯ КОРОБКА", "ПРИКЛАД", "КРЫШКА КОРОБКИ", "РУКОЯТКА", "ПАТРОННЫЙ КОРОБ", "ЦЕВЬЁ", "СТВОЛ С МУШКОЙ"},
         new String[][]{{"stock"}, {"cap"}, {"grip2", "trigger", "guard"}, {"box"}, {"handguard", "front"}, {"barrel"}}
      );
   }

   public record Baked(int w, int h, String[] names, int[][] rects, int[][] seams, ResourceLocation[] parts, ResourceLocation[] ghosts) {
   }

   private static final class Bounds implements VertexConsumer {
      final float[] minX;
      final float[] maxX;
      final float[] minY;
      final float[] maxY;
      final double[] sumX;
      final double[] sumY;
      final int[] count;
      float minZ = Float.MAX_VALUE;
      float maxZ = -Float.MAX_VALUE;
      int part;

      Bounds(int var1) {
         this.minX = new float[var1];
         this.minY = new float[var1];
         this.maxX = new float[var1];
         this.maxY = new float[var1];
         Arrays.fill(this.minX, Float.MAX_VALUE);
         Arrays.fill(this.minY, Float.MAX_VALUE);
         Arrays.fill(this.maxX, -Float.MAX_VALUE);
         Arrays.fill(this.maxY, -Float.MAX_VALUE);
         this.sumX = new double[var1];
         this.sumY = new double[var1];
         this.count = new int[var1];
      }

      float allMinX() {
         float var1 = Float.MAX_VALUE;

         for (int var2 = 0; var2 < this.count.length; var2++) {
            if (this.count[var2] > 0) {
               var1 = Math.min(var1, this.minX[var2]);
            }
         }

         return var1;
      }

      float allMaxX() {
         float var1 = -Float.MAX_VALUE;

         for (int var2 = 0; var2 < this.count.length; var2++) {
            if (this.count[var2] > 0) {
               var1 = Math.max(var1, this.maxX[var2]);
            }
         }

         return var1;
      }

      float allMinY() {
         float var1 = Float.MAX_VALUE;

         for (int var2 = 0; var2 < this.count.length; var2++) {
            if (this.count[var2] > 0) {
               var1 = Math.min(var1, this.minY[var2]);
            }
         }

         return var1;
      }

      float allMaxY() {
         float var1 = -Float.MAX_VALUE;

         for (int var2 = 0; var2 < this.count.length; var2++) {
            if (this.count[var2] > 0) {
               var1 = Math.max(var1, this.maxY[var2]);
            }
         }

         return var1;
      }

      double cx(int var1) {
         return this.count[var1] == 0 ? 0.0 : this.sumX[var1] / this.count[var1];
      }

      double cy(int var1) {
         return this.count[var1] == 0 ? 0.0 : this.sumY[var1] / this.count[var1];
      }

      public VertexConsumer vertex(double var1, double var3, double var5) {
         float var7 = (float)var1;
         float var8 = (float)var3;
         float var9 = (float)var5;
         this.minX[this.part] = Math.min(this.minX[this.part], var7);
         this.maxX[this.part] = Math.max(this.maxX[this.part], var7);
         this.minY[this.part] = Math.min(this.minY[this.part], var8);
         this.maxY[this.part] = Math.max(this.maxY[this.part], var8);
         this.minZ = Math.min(this.minZ, var9);
         this.maxZ = Math.max(this.maxZ, var9);
         this.sumX[this.part] = this.sumX[this.part] + var1;
         this.sumY[this.part] = this.sumY[this.part] + var3;
         this.count[this.part]++;
         return this;
      }

      public VertexConsumer color(int var1, int var2, int var3, int var4) {
         return this;
      }

      public VertexConsumer uv(float var1, float var2) {
         return this;
      }

      public VertexConsumer overlayCoords(int var1, int var2) {
         return this;
      }

      public VertexConsumer uv2(int var1, int var2) {
         return this;
      }

      public VertexConsumer normal(float var1, float var2, float var3) {
         return this;
      }

      public void endVertex() {
      }

      public void defaultColor(int var1, int var2, int var3, int var4) {
      }

      public void unsetDefaultColor() {
      }
   }

   private record Cut(int w, int h, int shiftX, int shiftY, int[][] rects, int[][] seams, NativeImage[] parts, NativeImage[] ghosts) {
   }

   private record Spec(String gunId, String[] names, String[][] bones) {
   }
}
