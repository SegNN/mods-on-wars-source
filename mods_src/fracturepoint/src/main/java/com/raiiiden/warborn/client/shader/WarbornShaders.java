package com.raiiiden.warborn.client.shader;

import com.raiiiden.warborn.common.util.HelmetVisionHandler;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class WarbornShaders {
   private static final String NVG_SHADER_ID = "nvg";
   private static final String SIMPLE_NVG_SHADER_ID = "snvg";
   private static final String DVG_SHADER_ID = "dvg";
   private static final String TVG_SHADER_ID = "tvg";
   private static final String GDVG_SHADER_ID = "dnvg";
   private static final Logger LOGGER = LogManager.getLogger();
   private static final boolean DEBUG = false;

   private static boolean isNvgEnabled(Minecraft mc) {
      boolean active = HelmetVisionHandler.isVisionActive(mc, "nvg");
      if (active) {
      }

      return active;
   }

   private static boolean isSimpleNvgEnabled(Minecraft mc) {
      boolean active = HelmetVisionHandler.isVisionActive(mc, "simple_nvg");
      if (active) {
      }

      return active;
   }

   private static boolean isThermalEnabled(Minecraft mc) {
      boolean active = HelmetVisionHandler.isVisionActive(mc, "thermal");
      if (active) {
      }

      return active;
   }

   private static boolean isDigitalEnabled(Minecraft mc) {
      boolean active = HelmetVisionHandler.isVisionActive(mc, "digital");
      if (active) {
      }

      return active;
   }

   private static boolean isNever(Minecraft minecraft) {
      return false;
   }

   @SubscribeEvent
   public static void renderNVG(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         ShaderRegistry.getInstance().processShaders();
      }
   }

   @EventBusSubscriber(
      modid = "fracturepoint",
      bus = Bus.MOD,
      value = {Dist.CLIENT}
   )
   public static class ClientInit {
      @SubscribeEvent
      public static void onClientSetup(FMLClientSetupEvent event) {
         event.enqueueWork(
            () -> {
               WarbornShaders.LOGGER.info("Registering NVG shader");
               WarbornShaders.LOGGER.info("Shader ID constants:");
               WarbornShaders.LOGGER.info("  NVG_SHADER_ID: {}", "nvg");
               WarbornShaders.LOGGER.info("  SIMPLE_NVG_SHADER_ID: {}", "snvg");
               WarbornShaders.LOGGER.info("  DVG_SHADER_ID: {}", "dvg");
               WarbornShaders.LOGGER.info("  TVG_SHADER_ID: {}", "tvg");
               WarbornShaders.LOGGER.info("  GDVG_SHADER_ID: {}", "dnvg");
               boolean nvgRegistered = ShaderRegistry.getInstance()
                  .registerShader("nvg", ShaderPresets.NIGHT_VISION, WarbornShaders::isNvgEnabled, ShaderPresets.greenNightVision(1.0F));
               WarbornShaders.LOGGER.info("NVG shader registered: {}", nvgRegistered);
               boolean simpleNvgRegistered = ShaderRegistry.getInstance()
                  .registerShader("snvg", ShaderPresets.SIMPLE_NIGHT_VISION, WarbornShaders::isSimpleNvgEnabled, postChain -> {});
               WarbornShaders.LOGGER.info("Simple NVG shader registered: {}", simpleNvgRegistered);
               boolean dvgRegistered = ShaderRegistry.getInstance()
                  .registerShader("dvg", ShaderPresets.DIGITAL_WHITE_VISION, WarbornShaders::isDigitalEnabled, ShaderPresets.whitePhosphorVision(0.7F));
               WarbornShaders.LOGGER.info("Digital shader registered: {}", dvgRegistered);
               boolean dvgGRegistered = ShaderRegistry.getInstance()
                  .registerShader("dnvg", ShaderPresets.DIGITAL_GREEN_VISION, WarbornShaders::isNever, ShaderPresets.greenDigitalVision(0.7F));
               WarbornShaders.LOGGER.info("Digital green shader registered: {}", dvgGRegistered);
               boolean tvgRegistered = ShaderRegistry.getInstance()
                  .registerShader("tvg", ShaderPresets.THERMAL_VISION, WarbornShaders::isThermalEnabled, ShaderPresets.thermalVision(0.7F));
               WarbornShaders.LOGGER.info("Thermal shader registered: {}", tvgRegistered);
               Set<String> registeredShaders = ShaderRegistry.getInstance().getRegisteredShaderIds();
               WarbornShaders.LOGGER.info("Total registered shaders: {}", registeredShaders.size());
               WarbornShaders.LOGGER.info("Registered shaders: {}", registeredShaders);
            }
         );
      }
   }
}
