package com.flpv.client.pvd;

import com.flpv.client.FLPVClientData;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.PvdModel;
import com.flpv.data.StructureCollisionGeometry;
import com.flpv.entity.FLPVEntities;
import com.flpv.entity.PvdBodyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class PvdBodies {
   private static final Map<Long, PvdBodyEntity> DRAWN = new HashMap<>();
   private static ClientLevel level;
   private static int nextId = -1610000000;
   private static int ticks;

   private PvdBodies() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 5 == 0) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != level) {
            DRAWN.clear();
            level = var1.level;
         }

         if (level != null) {
            if (FLPVEntities.PVD_BODY.isPresent()) {
               List<FLPVClientData.PlacedStructure> var2 = FLPVClientData.placedStructures();
               if (!var2.isEmpty() || !DRAWN.isEmpty()) {
                  FLPVStructures[] var3 = FLPVStructures.values();
                  HashSet var4 = new HashSet();

                  for (FLPVClientData.PlacedStructure var6 : var2) {
                     if (var6.structureOrdinal() >= 0 && var6.structureOrdinal() < var3.length && var3[var6.structureOrdinal()].mesh() != null) {
                        var4.add(var6.id());
                        PvdBodyEntity var7 = DRAWN.get(var6.id());
                        if (var7 == null || var7.isRemoved() || !(var7.body instanceof PvdBodies.Body var8 && var8.placed.equals(var6))) {
                           FLPVStructures var13 = var3[var6.structureOrdinal()];
                           PvdBodies.Body var14 = new PvdBodies.Body(var6, var13);
                           if (var7 != null && !var7.isRemoved() && var7.body instanceof PvdBodies.Body var10 && var10.kind == var13) {
                              var14.lights = var10.lights;
                              var14.net = var10.net;
                              var14.ground = var10.ground;
                              var14.groundAt = var10.groundAt;
                              var14.groundLight = var10.groundLight;
                              if (!var10.placed.complete() && var6.complete()) {
                                 var14.lights = null;
                              }

                              var7.body = var14;
                           } else {
                              if (var7 != null) {
                                 var7.discard();
                              }

                              var7 = new PvdBodyEntity((EntityType<?>)FLPVEntities.PVD_BODY.get(), level);
                              var7.setId(nextId++);
                              var7.setPos(var6.x(), var6.y(), var6.z());
                              var7.body = var14;
                              AABB var15 = StructureCollisionGeometry.worldBoundsFor(var13, var6.x(), var6.y(), var6.z(), var6.rotation()).inflate(1.0);
                              var7.seen = var15.setMaxY(var6.y() + var14.mesh.height + 0.5);
                              level.putNonPlayerEntity(var7.getId(), var7);
                              DRAWN.put(var6.id(), var7);
                           }
                        }
                     }
                  }

                  DRAWN.entrySet().removeIf(var1x -> {
                     if (var4.contains(var1x.getKey())) {
                        return false;
                     } else {
                        var1x.getValue().discard();
                        return true;
                     }
                  });
               }
            }
         }
      }
   }

   public static boolean is(Entity var0) {
      return var0 instanceof PvdBodyEntity;
   }

   static final class Body {
      final FLPVClientData.PlacedStructure placed;
      final FLPVStructures kind;
      final PvdMesh mesh;
      final PvdModel model;
      final ResourceLocation paint;
      final ResourceLocation shade;
      int[] lights;
      private int[] net = new int[0];
      private long litAt;
      private long groundAt;
      private float[] ground = new float[0];
      private int groundLight = 15728880;

      Body(FLPVClientData.PlacedStructure var1, FLPVStructures var2) {
         this.placed = var1;
         this.kind = var2;
         this.mesh = PvdMesh.of(var2.mesh());
         this.model = PvdModel.of(var2.mesh());
         this.paint = PvdMesh.paint(var2.mesh(), FLPVTeam.byId(var1.side()) == FLPVTeam.BLUE);
         this.shade = new ResourceLocation("flpv", "textures/pvd/" + var2.mesh() + "_shadow.png");
      }

      void light(ClientLevel var1, AABB var2, double var3) {
         long var5 = System.currentTimeMillis();
         if (this.lights == null || var5 - this.litAt >= (var3 < 48.0 ? 900L : 4000L)) {
            this.litAt = var5 + (this.placed.id() & 7L) * 20L;
            int var7 = Mth.floor(var2.minX) - 1;
            int var8 = Mth.floor(this.placed.y());
            int var9 = Mth.floor(var2.minZ) - 1;
            int var10 = (Mth.ceil(var2.maxX) - var7) / 2 + 2;
            int var11 = Math.min(5, (Mth.ceil(var2.maxY) - var8) / 2 + 2);
            int var12 = (Mth.ceil(var2.maxZ) - var9) / 2 + 2;
            int[] var13 = new int[var10 * var11 * var12];
            MutableBlockPos var14 = new MutableBlockPos();
            int var15 = 0;

            for (int var16 = 0; var15 < var10; var15++) {
               for (int var17 = 0; var17 < var11; var17++) {
                  for (int var18 = 0; var18 < var12; var16++) {
                     var14.set(var7 + var15 * 2, var8 + var17 * 2, var9 + var18 * 2);

                     for (int var19 = 0; var19 < 3 && var1.getBlockState(var14).isSolidRender(var1, var14); var19++) {
                        var14.move(0, 1, 0);
                     }

                     var13[var16] = LevelRenderer.getLightColor(var1, var14);
                     var18++;
                  }
               }
            }

            if (this.lights == null || !Arrays.equals(var13, this.net)) {
               this.net = var13;
               if (this.lights == null) {
                  this.lights = new int[this.mesh.faces * 4];
               }

               double[][] var45 = this.placed.complete() ? this.model.marks("lamp") : new double[0][];
               float var46 = (float)Math.toRadians(this.placed.rotation());
               float var47 = Mth.cos(var46);
               float var48 = Mth.sin(var46);

               for (PvdMesh.Group var20 : this.mesh.groups) {
                  float[] var21 = var20.at;
                  int var22 = var20.first * 4;

                  for (byte var23 = 0; var23 < var21.length; var23 += 23) {
                     for (byte var24 = 0; var24 < 20; var24 += 5) {
                        float var25 = var21[var23 + var24];
                        float var26 = var21[var23 + var24 + 1];
                        float var27 = var21[var23 + var24 + 2];
                        float var28 = (float)(this.placed.x() + var25 * var47 + var27 * var48 - var7 - 0.5) / 2.0F;
                        float var29 = (float)(this.placed.y() + var26 - var8 - 0.5) / 2.0F;
                        float var30 = (float)(this.placed.z() - var25 * var48 + var27 * var47 - var9 - 0.5) / 2.0F;
                        var28 = Mth.clamp(var28, 0.0F, var10 - 1.001F);
                        var29 = Mth.clamp(var29, 0.0F, var11 - 1.001F);
                        var30 = Mth.clamp(var30, 0.0F, var12 - 1.001F);
                        int var31 = (int)var28;
                        int var32 = (int)var29;
                        int var33 = (int)var30;
                        var28 -= var31;
                        var29 -= var32;
                        var30 -= var33;
                        float var34 = 0.0F;
                        float var35 = 0.0F;

                        for (int var36 = 0; var36 < 8; var36++) {
                           float var37 = ((var36 & 1) == 0 ? 1.0F - var28 : var28)
                              * ((var36 & 2) == 0 ? 1.0F - var29 : var29)
                              * ((var36 & 4) == 0 ? 1.0F - var30 : var30);
                           int var38 = var13[((var31 + (var36 & 1)) * var11 + var32 + (var36 >> 1 & 1)) * var12 + var33 + (var36 >> 2)];
                           var34 += var37 * (var38 & 65535);
                           var35 += var37 * (var38 >>> 16);
                        }

                        for (double[] var39 : var45) {
                           float var40 = (float)var39[0] - var25;
                           float var41 = (float)var39[1] - var26;
                           float var42 = (float)var39[2] - var27;
                           float var43 = Mth.sqrt(var40 * var40 + var41 * var41 + var42 * var42);
                           float var44 = (var40 * var21[var23 + 20] + var41 * var21[var23 + 21] + var42 * var21[var23 + 22]) / Math.max(0.1F, var43);
                           if (var44 > -0.05F) {
                              var34 = Math.max(var34, Math.min(1.0F, 0.55F + var44) * (232.0F - var43 * 24.0F));
                           }
                        }

                        this.lights[var22++] = Mth.clamp(Math.round(var34), 0, 240) | Mth.clamp(Math.round(var35), 0, 240) << 16;
                     }
                  }
               }
            }
         }
      }

      private void lay(ClientLevel var1) {
         float var2 = this.model.shadow[0];
         float var3 = this.model.shadow[1];
         float var4 = this.model.shadow[2];
         float var5 = this.model.shadow[3];
         if (!(var4 <= 0.0F)) {
            AABB var6 = PvdModel.turned(new AABB(var2, 0.0, var3, var2 + var4, 1.0, var3 + var5), this.placed.rotationQuarter());
            double var7 = this.placed.x() + var6.minX;
            double var9 = this.placed.z() + var6.minZ;
            double var11 = this.placed.x() + var6.maxX;
            double var13 = this.placed.z() + var6.maxZ;
            float[] var15 = new float[(Mth.ceil(var6.maxX - var6.minX) + 2) * (Mth.ceil(var6.maxZ - var6.minZ) + 2) * 20];
            int var16 = 0;
            MutableBlockPos var17 = new MutableBlockPos();
            int var18 = Mth.floor(this.placed.y());

            for (int var19 = Mth.floor(var7); var19 < var11; var19++) {
               for (int var20 = Mth.floor(var9); var20 < var13; var20++) {
                  double var21 = Double.NaN;

                  for (int var23 = var18 + 1; var23 >= var18 - 3; var23--) {
                     BlockState var24 = var1.getBlockState(var17.set(var19, var23, var20));
                     if (!var24.isAir()) {
                        VoxelShape var25 = var24.getShape(var1, var17);
                        if (!var25.isEmpty() && !(var25.max(Axis.X) - var25.min(Axis.X) < 0.9)) {
                           var21 = var23 + var25.max(Axis.Y);
                           break;
                        }
                     }
                  }

                  if (!Double.isNaN(var21) && !(var21 > this.placed.y() + 1.05)) {
                     double var42 = Math.max((double)var19, var7);
                     double var43 = Math.max((double)var20, var9);
                     double var27 = Math.min((double)(var19 + 1), var11);
                     double var29 = Math.min((double)(var20 + 1), var13);
                     float var31 = (float)(var21 - this.placed.y()) + 0.012F;

                     for (int var32 = 0; var32 < 4; var32++) {
                        double var33 = var32 < 2 ? var42 : var27;
                        double var35 = var32 != 0 && var32 != 3 ? var29 : var43;
                        AABB var37 = PvdModel.turned(
                           new AABB(var33 - this.placed.x(), 0.0, var35 - this.placed.z(), var33 - this.placed.x(), 0.0, var35 - this.placed.z()),
                           -this.placed.rotationQuarter()
                        );
                        var15[var16++] = (float)var37.minX;
                        var15[var16++] = var31;
                        var15[var16++] = (float)var37.minZ;
                        var15[var16++] = ((float)var37.minX - var2) / var4;
                        var15[var16++] = ((float)var37.minZ - var3) / var5;
                     }
                  }
               }
            }

            this.ground = Arrays.copyOf(var15, var16);
            this.groundLight = LevelRenderer.getLightColor(var1, var17.set(Mth.floor(var7), var18 + 1, Mth.floor(var9)));
         }
      }

      void shade(ClientLevel var1, PoseStack var2, MultiBufferSource var3) {
         long var4 = System.currentTimeMillis();
         if (var4 - this.groundAt > 3000L) {
            this.groundAt = var4 + (this.placed.id() & 7L) * 60L;
            this.lay(var1);
         }

         if (this.ground.length != 0) {
            VertexConsumer var6 = var3.getBuffer(RenderType.entityShadow(this.shade));
            Matrix4f var7 = var2.last().pose();
            float var8 = Math.min(1.0F, 0.35F + 0.65F * this.placed.constructionProgress());

            for (byte var9 = 0; var9 < this.ground.length; var9 += 5) {
               var6.vertex(var7, this.ground[var9], this.ground[var9 + 1], this.ground[var9 + 2])
                  .color(1.0F, 1.0F, 1.0F, var8)
                  .uv(this.ground[var9 + 3], this.ground[var9 + 4])
                  .overlayCoords(OverlayTexture.NO_OVERLAY)
                  .uv2(this.groundLight)
                  .normal(var2.last().normal(), 0.0F, 1.0F, 0.0F)
                  .endVertex();
            }
         }
      }
   }

   public static final class Renderer extends EntityRenderer<PvdBodyEntity> {
      public Renderer(Context var1) {
         super(var1);
         this.shadowRadius = 0.0F;
      }

      public ResourceLocation getTextureLocation(PvdBodyEntity var1) {
         return var1.body instanceof PvdBodies.Body var2 ? var2.paint : PvdMesh.paint("tent", false);
      }

      public boolean shouldRender(PvdBodyEntity var1, Frustum var2, double var3, double var5, double var7) {
         return var1.body != null && var2.isVisible(var1.seen);
      }

      public void render(PvdBodyEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
         if (var1.body instanceof PvdBodies.Body var7 && var7.mesh.faces != 0 && var1.level() instanceof ClientLevel var8) {
            boolean var14 = FLPVShaderPack.shadows();
            Matrix4f var10 = var4.last().pose();
            double var11 = Math.sqrt(var10.m30() * var10.m30() + var10.m31() * var10.m31() + var10.m32() * var10.m32());
            if (!var14 || var7.lights == null) {
               var7.light(var8, var1.seen, var11);
            }

            var4.pushPose();
            var4.mulPose(com.mojang.math.Axis.YP.rotationDegrees(var7.placed.rotation()));
            if (!var14 && var11 < 96.0 && !FLPVShaderPack.running()) {
               var7.shade(var8, var4, var5);
            }

            var7.mesh
               .draw(var4, var5, var7.paint, var6, var7.lights, var7.placed.constructionProgress(), 1.0F, PvdClient.pose(var7.placed, var7.kind, var3), var14);
            var4.popPose();
         }
      }
   }
}
