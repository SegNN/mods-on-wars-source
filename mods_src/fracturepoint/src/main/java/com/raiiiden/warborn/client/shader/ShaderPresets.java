package com.raiiiden.warborn.client.shader;

import java.util.function.Consumer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;

public class ShaderPresets {
   public static final ResourceLocation NIGHT_VISION = new ResourceLocation("fracturepoint", "shaders/post/night-vision.json");
   public static final ResourceLocation SIMPLE_NIGHT_VISION = new ResourceLocation("fracturepoint", "shaders/post/simple-night-vision.json");
   public static final ResourceLocation DIGITAL_GREEN_VISION = new ResourceLocation("fracturepoint", "shaders/post/digital-green-vision.json");
   public static final ResourceLocation DIGITAL_WHITE_VISION = new ResourceLocation("fracturepoint", "shaders/post/digital-white-vision.json");
   public static final ResourceLocation THERMAL_VISION = new ResourceLocation("fracturepoint", "shaders/post/thermal-vision.json");

   public static Consumer<PostChain> nightVision(float brightness, float redTint, float greenTint, float blueTint) {
      return shader -> {
         for (PostPass pass : ShaderRegistry.getPasses(shader)) {
            if (pass.getEffect().getUniform("NightVisionEnabled") != null) {
               pass.getEffect().safeGetUniform("NightVisionEnabled").set(1.0F);
               pass.getEffect().safeGetUniform("Brightness").set(brightness);
               pass.getEffect().safeGetUniform("RedValue").set(redTint);
               pass.getEffect().safeGetUniform("GreenValue").set(greenTint);
               pass.getEffect().safeGetUniform("BlueValue").set(blueTint);
            }
         }
      };
   }

   public static Consumer<PostChain> greenDigitalVision(float intensity) {
      return shader -> {
         for (PostPass pass : ShaderRegistry.getPasses(shader)) {
            pass.getEffect().safeGetUniform("Brightness").set(intensity);
            pass.getEffect().safeGetUniform("NoiseAmplification").set(intensity);
         }
      };
   }

   public static Consumer<PostChain> whitePhosphorVision(float intensity) {
      return shader -> {
         for (PostPass pass : ShaderRegistry.getPasses(shader)) {
            pass.getEffect().safeGetUniform("Brightness").set(intensity);
            pass.getEffect().safeGetUniform("NoiseAmplification").set(intensity);
         }
      };
   }

   public static Consumer<PostChain> thermalVision(float intensity) {
      return shader -> {
         for (PostPass pass : ShaderRegistry.getPasses(shader)) {
            pass.getEffect().safeGetUniform("Brightness").set(intensity);
            pass.getEffect().safeGetUniform("NoiseAmplification").set(intensity);
         }
      };
   }

   public static Consumer<PostChain> greenNightVision(float intensity) {
      return nightVision(0.6F * intensity, 0.2F, 1.0F, 0.2F);
   }

   public static Consumer<PostChain> blueNightVision(float intensity) {
      return nightVision(0.5F * intensity, 0.2F, 0.5F, 1.0F);
   }

   public static Consumer<PostChain> whiteNightVision(float intensity) {
      return nightVision(0.8F * intensity, 0.9F, 0.9F, 0.9F);
   }
}
