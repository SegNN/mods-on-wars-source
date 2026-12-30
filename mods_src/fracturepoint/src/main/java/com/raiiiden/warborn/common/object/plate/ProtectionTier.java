package com.raiiiden.warborn.common.object.plate;

import com.raiiiden.warborn.common.util.Color;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ProtectionTier {
   private static final Logger LOGGER = LogManager.getLogger();
   private static final Map<String, ProtectionTier> REGISTRY = new HashMap<>();
   private static final String KEY_PREFIX_TIER = "tier.warborn.";
   public static final ProtectionTier DEFAULT = register("default", "tier.warborn.default", 0, 0, 0.0F, 0.0F, 0.0F, Color.DEFAULT);
   public static final ProtectionTier LEVEL_IIA = register("level_iia", "tier.warborn.level_iia", 1, 3, 0.7F, 0.2F, 0.05F, Color.TIER_IIA);
   public static final ProtectionTier LEVEL_II = register("level_ii", "tier.warborn.level_ii", 3, 5, 0.8F, 0.35F, 0.12F, Color.TIER_II);
   public static final ProtectionTier LEVEL_IIIA = register("level_iiia", "tier.warborn.level_iiia", 5, 7, 0.88F, 0.6F, 0.22F, Color.TIER_IIIA);
   public static final ProtectionTier LEVEL_III = register("level_iii", "tier.warborn.level_iii", 7, 10, 0.95F, 0.8F, 0.4F, Color.TIER_III);
   public static final ProtectionTier LEVEL_IV = register("level_iv", "tier.warborn.level_iv", 10, 15, 1.0F, 0.95F, 0.5F, Color.TIER_IV);
   private final String internalName;
   private final String translationKey;
   private final int lowerThreshold;
   private final int upperThreshold;
   private final float thresholdProtection;
   private final float partialProtection;
   private final float minimalProtection;
   private final Color color;

   private ProtectionTier(
      String internalName,
      String translationKey,
      int lowerThreshold,
      int upperThreshold,
      float thresholdProtection,
      float partialProtection,
      float minimalProtection,
      Color color
   ) {
      this.internalName = internalName;
      this.translationKey = translationKey;
      this.lowerThreshold = lowerThreshold;
      this.upperThreshold = upperThreshold;
      this.thresholdProtection = thresholdProtection;
      this.partialProtection = partialProtection;
      this.minimalProtection = minimalProtection;
      this.color = color;
   }

   public static ProtectionTier valueOf(String name) {
      ProtectionTier tier = REGISTRY.get(name.toLowerCase());
      if (tier == null) {
         LOGGER.warn("Unknown ProtectionTier name: {}, defaulting to LEVEL_III", name);
         return LEVEL_III;
      } else {
         return tier;
      }
   }

   public static ProtectionTier register(
      String internalName,
      String translationKey,
      int lowerThreshold,
      int upperThreshold,
      float thresholdProtection,
      float partialProtection,
      float minimalProtection,
      Color color
   ) {
      String key = internalName.toLowerCase();
      if (REGISTRY.containsKey(key)) {
         throw new IllegalArgumentException("Already registered tier with internal name: " + internalName);
      } else {
         ProtectionTier tier = new ProtectionTier(
            internalName, translationKey, lowerThreshold, upperThreshold, thresholdProtection, partialProtection, minimalProtection, color
         );
         REGISTRY.put(key, tier);
         return tier;
      }
   }

   public String getInternalName() {
      return this.internalName;
   }

   @Deprecated
   public String name() {
      return this.internalName.toUpperCase();
   }

   public Component getDisplayName() {
      Component textComponent = Component.translatable(this.translationKey);
      int rgbColor = this.color.getRGB();
      return textComponent.copy().withStyle(style -> style.withColor(TextColor.fromRgb(rgbColor)));
   }

   public Color getColor() {
      return this.color;
   }

   public int getLowerThreshold() {
      return this.lowerThreshold;
   }

   public int getUpperThreshold() {
      return this.upperThreshold;
   }

   public float getThresholdProtection() {
      return this.thresholdProtection;
   }

   public float getPartialProtection() {
      return this.partialProtection;
   }

   public float getMinimalProtection() {
      return this.minimalProtection;
   }
}
