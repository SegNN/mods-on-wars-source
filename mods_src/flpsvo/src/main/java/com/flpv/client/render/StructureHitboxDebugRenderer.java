package com.flpv.client.render;

import com.flpv.data.StructureCollisionWorld;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class StructureHitboxDebugRenderer {
   private static final double RENDER_RADIUS = 96.0;
   private static volatile boolean enabled;

   private StructureHitboxDebugRenderer() {
   }

   public static void setEnabled(boolean var0) {
      enabled = var0;
   }

   public static boolean isEnabled() {
      return enabled;
   }

   public static void render(PoseStack var0, BufferSource var1, Vec3 var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (enabled && var3.level != null && var3.player != null) {
         AABB var4 = new AABB(
            var3.player.getX() - 96.0,
            var3.level.getMinBuildHeight(),
            var3.player.getZ() - 96.0,
            var3.player.getX() + 96.0,
            var3.level.getMaxBuildHeight(),
            var3.player.getZ() + 96.0
         );
         List<AABB> var5 = StructureCollisionWorld.debugMovementBoxes(var3.level, var4);
         List<AABB> var6 = StructureCollisionWorld.debugProjectileBoxes(var3.level, var4);
         if (!var5.isEmpty() || !var6.isEmpty()) {
            VertexConsumer var7 = var1.getBuffer(RenderType.lines());

            for (AABB var9 : var5) {
               AABB var10 = var9.inflate(0.001).move(-var2.x, -var2.y, -var2.z);
               LevelRenderer.renderLineBox(var0, var7, var10, 0.15F, 1.0F, 0.25F, 0.95F);
            }

            for (AABB var12 : var6) {
               AABB var13 = var12.inflate(0.002).move(-var2.x, -var2.y, -var2.z);
               LevelRenderer.renderLineBox(var0, var7, var13, 1.0F, 0.18F, 0.08F, 0.98F);
            }

            var1.endBatch(RenderType.lines());
         }
      }
   }
}
