package com.raiiiden.warborn.common.util;

import com.raiiiden.warborn.client.shader.ClientVisionState;
import com.raiiiden.warborn.client.shader.ShaderRegistry;
import com.raiiiden.warborn.common.item.WBArmorItem;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HelmetVisionHandler {
   private static final Logger LOGGER = LogManager.getLogger();
   private static final String NVG_SHADER_ID = "nvg";
   private static final String SIMPLE_NVG_SHADER_ID = "snvg";
   private static final String THERMAL_SHADER_ID = "tvg";
   private static final String DIGITAL_SHADER_ID = "dvg";
   private static final boolean DEBUG_MODE = false;

   public static boolean isAllowedHelmet(ItemStack helmet) {
      return WBArmorItem.hasVisionCapability(helmet);
   }

   public static String getShaderIdFromVisionType(String visionType) {
      return switch (visionType) {
         case "nvg" -> "nvg";
         case "simple_nvg" -> "snvg";
         case "thermal" -> "tvg";
         case "digital" -> "dvg";
         default -> "";
      };
   }

   public static String getActiveVisionType(ItemStack helmet) {
      Player player = Minecraft.getInstance().player;
      return player == null ? "" : ClientVisionState.getActive(player.getUUID());
   }

   public static void setActiveVisionType(ItemStack helmet, String visionType) {
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         ClientVisionState.setActive(player.getUUID(), visionType);
      }
   }

   public static boolean hasVisionType(ItemStack helmet, String visionType) {
      if (!isAllowedHelmet(helmet)) {
         return false;
      } else if (helmet.getTag() != null && helmet.getTag().contains(visionType)) {
         return true;
      } else if (!helmet.isEmpty() && helmet.getItem() instanceof ArmorItem) {
         ResourceLocation tagId = new ResourceLocation("fracturepoint", "has_" + visionType);
         return helmet.is(TagKey.create(Registries.ITEM, tagId));
      } else {
         return false;
      }
   }

   public static boolean toggleVision(Player player) {
      ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
      LOGGER.info("TOGGLE VISION called with helmet: {}", helmet);
      if (!isAllowedHelmet(helmet)) {
         LOGGER.debug("No suitable helmet equipped");
         return false;
      } else {
         String currentType = getActiveVisionType(helmet);
         if (!currentType.isEmpty()) {
            LOGGER.info("Disabling vision mode: {}", currentType);
            disableVisionShader(currentType);
            setActiveVisionType(helmet, "");
            return true;
         } else {
            String primaryVisionType = getPrimaryVisionType(helmet);
            if (!primaryVisionType.isEmpty()) {
               LOGGER.info("*** ACTIVATING VISION: {} ***", primaryVisionType);
               enableVisionShader(primaryVisionType);
               setActiveVisionType(helmet, primaryVisionType);
               LOGGER.info("Enabled vision mode: {}", primaryVisionType);
               String shaderId = visionTypeToShaderId(primaryVisionType);
               boolean enabled = ShaderRegistry.getInstance().isShaderForceEnabled(shaderId);
               LOGGER.info("Shader {} force enabled: {}", shaderId, enabled);
               return true;
            } else {
               LOGGER.debug("No vision types available on helmet");
               return false;
            }
         }
      }
   }

   private static String getPrimaryVisionType(ItemStack helmet) {
      if (hasVisionType(helmet, "digital")) {
         LOGGER.info("Helmet has digital vision capability");
         return "digital";
      } else if (hasVisionType(helmet, "thermal")) {
         LOGGER.info("Helmet has thermal vision capability");
         return "thermal";
      } else if (hasVisionType(helmet, "nvg")) {
         LOGGER.info("Helmet has standard NVG capability");
         return "nvg";
      } else if (hasVisionType(helmet, "simple_nvg")) {
         LOGGER.info("Helmet has simple NVG capability");
         return "simple_nvg";
      } else {
         LOGGER.warn("Helmet has no vision capabilities");
         return "";
      }
   }

   private static String visionTypeToShaderId(String visionType) {
      return switch (visionType) {
         case "nvg" -> "nvg";
         case "simple_nvg" -> "snvg";
         case "thermal" -> "tvg";
         case "digital" -> "dvg";
         default -> "";
      };
   }

   private static void enableVisionShader(String visionType) {
      disableAllShaders();
      String shaderId = visionTypeToShaderId(visionType);
      boolean result = ShaderRegistry.getInstance().setShaderEnabled(shaderId, true);
      Set<String> allShaders = ShaderRegistry.getInstance().getRegisteredShaderIds();
      if (allShaders.contains(shaderId)) {
         boolean shaderActive = ShaderRegistry.getInstance().isShaderForceEnabled(shaderId);
         LOGGER.info("After enabling: shader {} is force enabled: {}", shaderId, shaderActive);
      } else {
         LOGGER.error("SHADER NOT FOUND: {} is not registered!", shaderId);
      }
   }

   private static void disableVisionShader(String visionType) {
      String shaderId = visionTypeToShaderId(visionType);
      ShaderRegistry.getInstance().setShaderEnabled(shaderId, false);
   }

   private static void disableAllShaders() {
      ShaderRegistry.getInstance().setShaderEnabled("nvg", false);
      ShaderRegistry.getInstance().setShaderEnabled("snvg", false);
      ShaderRegistry.getInstance().setShaderEnabled("tvg", false);
      ShaderRegistry.getInstance().setShaderEnabled("dvg", false);
   }

   public static boolean isVisionActive(Minecraft mc, String visionType) {
      return mc.player == null ? false : ClientVisionState.isActive(mc.player.getUUID(), visionType);
   }

   public static String getDebugInfo(Player player) {
      StringBuilder info = new StringBuilder();
      info.append("=== Vision System Debug ===\n");
      ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
      info.append("Current helmet: ").append(helmet.isEmpty() ? "NONE" : helmet.getDisplayName().getString()).append("\n");
      if (!helmet.isEmpty()) {
         info.append("Is allowed helmet: ").append(isAllowedHelmet(helmet)).append("\n");
         info.append("Has NVG: ").append(hasVisionType(helmet, "nvg")).append("\n");
         info.append("Has Simple NVG: ").append(hasVisionType(helmet, "simple_nvg")).append("\n");
         info.append("Has Thermal: ").append(hasVisionType(helmet, "thermal")).append("\n");
         info.append("Has Digital: ").append(hasVisionType(helmet, "digital")).append("\n");
         String activeType = getActiveVisionType(helmet);
         info.append("Active vision: ").append(activeType.isEmpty() ? "NONE" : activeType).append("\n");
      }

      info.append("\nRegistered shaders:\n");

      for (String id : ShaderRegistry.getInstance().getRegisteredShaderIds()) {
         boolean active = ShaderRegistry.getInstance().isShaderActive(id);
         info.append("- ").append(id).append(": ").append(active ? "ACTIVE" : "inactive").append("\n");
      }

      return info.toString();
   }
}
