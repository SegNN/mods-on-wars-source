package com.flpv.client.look;

import com.flpv.client.diag.ClientFaults;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

public final class LockerGuard {
   private LockerGuard() {
   }

   public static boolean draw(String var0, GuiGraphics var1, Runnable var2, Runnable var3) {
      PoseStack var4 = var1 == null ? null : var1.pose();
      PoseStack var5 = RenderSystem.getModelViewStack();
      Pose var6 = var4 == null ? null : var4.last();
      Pose var7 = var5.last();
      Matrix4f var8 = RenderSystem.getProjectionMatrix();
      VertexSorting var9 = RenderSystem.getVertexSorting();

      try {
         var2.run();
         return true;
      } catch (Throwable var13) {
         ClientFaults.caught(var0, var13);

         try {
            unwind(var4, var6);
            unwind(var5, var7);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(var8, var9);
            settle();
            if (var3 != null) {
               var3.run();
            } else {
               Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
            }
         } catch (Throwable var12) {
            ClientFaults.caught(var0 + ".after", var12);
         }

         return false;
      }
   }

   private static void unwind(PoseStack var0, Pose var1) {
      for (int var2 = 0; var0 != null && var2 < 64 && var0.last() != var1 && !var0.clear(); var2++) {
         var0.popPose();
      }
   }

   private static void settle() {
      BufferBuilder var0 = Tesselator.getInstance().getBuilder();
      if (var0.building()) {
         RenderedBuffer var1 = var0.endOrDiscardIfEmpty();
         if (var1 != null) {
            var1.release();
         }
      }

      Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
      RenderSystem.disableScissor();
      RenderSystem.colorMask(true, true, true, true);
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.enableCull();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.defaultBlendFunc();
   }

   static boolean act(String var0, BooleanSupplier var1) {
      try {
         return var1.getAsBoolean();
      } catch (Throwable var3) {
         ClientFaults.caught(var0, var3);
         return true;
      }
   }

   static void act(String var0, Runnable var1) {
      try {
         var1.run();
      } catch (Throwable var3) {
         ClientFaults.caught(var0, var3);
      }
   }

   public static boolean press(String var0, BooleanSupplier var1) {
      return act(var0, var1);
   }

   public static void step(String var0, Runnable var1) {
      act(var0, var1);
   }

   public static void shut(Screen var0) {
      Minecraft var1 = Minecraft.getInstance();
      var1.tell(() -> {
         if (var1.screen == var0) {
            step("locker.shut", () -> var1.setScreen(null));
            if (var1.screen == var0) {
               var1.screen = null;
            }

            if (var1.player != null) {
               var1.player.displayClientMessage(Component.translatable("flpv.locker.fault"), false);
            }
         }
      });
   }
}
