package com.flpv.client.view;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVTeam;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.raiiiden.warborn.client.shader.ClientVisionState;
import com.raiiiden.warborn.client.shader.ShaderRegistry;
import com.raiiiden.warborn.common.item.WBArmorItem;
import com.raiiiden.warborn.common.util.HelmetVisionHandler;
import com.tacz.guns.client.renderer.scope.ScopeThermalRenderer;
import com.tacz.guns.compat.oculus.OculusCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class ThermalHelmet {
   private static final String[] NIGHT = new String[]{"nvg", "nvg"};
   private static final String[] WARM = new String[]{"tvg", "thermal"};
   private static final double HEAT_RANGE = 80.0;
   private static ResourceLocation laidNight;
   private static ResourceLocation laidWarm;
   private static final ResourceLocation NATO = new ResourceLocation("fracturepoint", "shaders/post/thermal_nato.json");
   private static final ResourceLocation RU = new ResourceLocation("fracturepoint", "shaders/post/thermal_ru.json");
   private static DynamicTexture cold;
   private static boolean on;
   private static boolean broken;

   private ThermalHelmet() {
   }

   public static void tick(Minecraft var0) {
      if (!broken) {
         try {
            if (var0.player == null) {
               on = false;
               return;
            }

            ItemStack var1 = var0.player.getItemBySlot(EquipmentSlot.HEAD);
            boolean var2 = var1.getItem() instanceof WBArmorItem;
            on = var2 && !((WBArmorItem)var1.getItem()).isTopOpen(var1) && ClientVisionState.isActive(var0.player.getUUID(), WARM[1]);
            boolean var3 = HelmetVisionHandler.hasVisionType(var1, NIGHT[1]);
            boolean var4 = var2 && WBArmorItem.hasVisionMode(var1, WARM[1]);
            if (!var3 && !var4) {
               return;
            }

            ResourceLocation var5 = green(var1) ? RU : NATO;
            if (var3 && var5 != laidNight) {
               lay(NIGHT, var5);
               laidNight = var5;
            }

            if (var4 && var5 != laidWarm) {
               lay(WARM, var5);
               laidWarm = var5;
            }
         } catch (LinkageError var6) {
            broken = true;
            on = false;
            FLPV.LOGGER.warn("[FLPV] thermal helmet: the own picture is off: {}", var6.toString());
         }
      }
   }

   private static boolean green(ItemStack var0) {
      FLPVTeam var1 = FLPVClientData.localTeam();
      if (var1 == FLPVTeam.RED) {
         return true;
      } else if (var1 == FLPVTeam.BLUE) {
         return false;
      } else {
         ResourceLocation var2 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var2 != null && (var2.getPath().endsWith("_ru") || var2.getPath().startsWith("ru_") || var2.getPath().contains("6b"));
      }
   }

   private static void lay(String[] var0, ResourceLocation var1) {
      ShaderRegistry var2 = ShaderRegistry.getInstance();
      boolean var3 = var2.isShaderForceEnabled(var0[0]);
      var2.unregisterShader(var0[0]);
      var2.registerShader(
         var0[0], var1, var1x -> var1x.player != null && ClientVisionState.isActive(var1x.player.getUUID(), var0[1]), ThermalHelmet::addHeat
      );
      if (var3) {
         var2.setShaderEnabled(var0[0], true);
      }
   }

   private static void addHeat(PostChain var0) {
      for (PostPass var3 : ShaderRegistry.getPasses(var0)) {
         if ("flpv:tube".equals(var3.getName())) {
            var3.addAuxAsset("HeatSampler", ThermalHelmet::heatTexture, 1, 1);
         }
      }
   }

   private static int heatTexture() {
      if (cold == null) {
         NativeImage var0 = new NativeImage(1, 1, false);
         var0.setPixelRGBA(0, 0, -16777216);
         cold = new DynamicTexture(var0);
      }

      RenderTarget var1 = Minecraft.getInstance().getMainRenderTarget();
      return on ? ScopeThermalRenderer.textureOr(cold.getId(), var1.width, var1.height) : cold.getId();
   }

   public static boolean wantsMask() {
      if (!on) {
         return false;
      } else {
         Minecraft var0 = Minecraft.getInstance();
         return var0.level != null
            && var0.player != null
            && var0.getCameraEntity() == var0.player
            && var0.options.getCameraType().isFirstPerson()
            && (Boolean)RenderConfig.EXPERIMENTAL_SCOPE_LENS.get()
            && (Boolean)RenderConfig.SCOPE_THERMAL_ENABLE.get()
            && !OculusCompat.isRenderShadow();
      }
   }

   public static boolean tooFar(Entity var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.player == null || var0.distanceToSqr(var1.player) > 6400.0;
   }
}
