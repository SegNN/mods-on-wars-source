package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.client.atmo.FLPVShaderPack;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class SoftTex {
   private static ShaderInstance shader;
   private static ShaderInstance particle;

   private SoftTex() {
   }

   @SubscribeEvent
   public static void registerShaders(RegisterShadersEvent var0) {
      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), new ResourceLocation("flpv", "soft_tex_color"), DefaultVertexFormat.POSITION_TEX_COLOR),
            var0x -> shader = var0x
         );
      } catch (Exception var3) {
         FLPV.LOGGER.error("[FLPV] the soft texture shader did not load", var3);
      }

      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), new ResourceLocation("flpv", "soft_particle"), DefaultVertexFormat.PARTICLE),
            var0x -> particle = var0x
         );
      } catch (Exception var2) {
         FLPV.LOGGER.error("[FLPV] the soft particle shader did not load", var2);
      }
   }

   public static ShaderInstance get() {
      return shader != null ? shader : GameRenderer.getPositionTexColorShader();
   }

   public static ShaderInstance particle() {
      return particle != null && !FLPVShaderPack.running() ? particle : GameRenderer.getParticleShader();
   }
}
