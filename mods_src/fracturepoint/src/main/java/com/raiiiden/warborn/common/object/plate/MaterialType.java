package com.raiiiden.warborn.common.object.plate;

import com.raiiiden.warborn.common.util.Color;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MaterialType {
   private static final Logger LOGGER = LogManager.getLogger();
   private static final Map<String, MaterialType> REGISTRY = new HashMap<>();
   private static final String KEY_PREFIX_MATERIAL = "material.warborn.";
   public static final MaterialType DEFAULT = register(
      "default",
      "material.warborn.default",
      0,
      0.0F,
      (durability, damage) -> durability - damage,
      (damagePercent, baseProtection) -> baseProtection,
      Color.DEFAULT
   );
   public static final MaterialType SOFT_KEVLAR = register(
      "soft_kevlar",
      "material.warborn.soft_kevlar",
      51,
      -0.015F,
      (durability, damage) -> durability - damage,
      (damagePercent, baseProtection) -> baseProtection,
      Color.SOFT_KEVLAR
   );
   public static final MaterialType STEEL = register(
      "steel",
      "material.warborn.steel",
      90,
      -0.075F,
      (durability, damage) -> durability - damage,
      (damagePercent, baseProtection) -> baseProtection,
      Color.STEEL
   );
   public static final MaterialType CERAMIC = register(
      "ceramic",
      "material.warborn.ceramic",
      61,
      -0.05F,
      (durability, damage) -> durability - damage,
      (damagePercent, baseProtection) -> baseProtection,
      Color.CERAMIC
   );
   public static final MaterialType POLYETHYLENE = register(
      "polyethylene",
      "material.warborn.polyethylene",
      75,
      -0.025F,
      (durability, damage) -> durability - damage,
      (damagePercent, baseProtection) -> baseProtection,
      Color.POLYETHYLENE
   );
   public static final MaterialType COMPOSITE = register(
      "composite",
      "material.warborn.composite",
      124,
      -0.06F,
      (durability, damage) -> durability - damage,
      (damagePercent, baseProtection) -> baseProtection,
      Color.COMPOSITE
   );
   private final String internalName;
   private final String translationKey;
   private final int baseDurability;
   private final float speedModifier;
   private final BiFunction<Float, Float, Float> durabilityConsumer;
   private final BiFunction<Float, Float, Float> protectionConsumer;
   private final Color color;

   private MaterialType(
      String internalName,
      String translationKey,
      int baseDurability,
      float speedModifier,
      BiFunction<Float, Float, Float> durabilityConsumer,
      BiFunction<Float, Float, Float> protectionConsumer,
      Color color
   ) {
      this.internalName = internalName;
      this.translationKey = translationKey;
      this.baseDurability = baseDurability;
      this.speedModifier = speedModifier;
      this.durabilityConsumer = durabilityConsumer;
      this.protectionConsumer = protectionConsumer;
      this.color = color;
   }

   public static MaterialType valueOf(String name) {
      MaterialType material = REGISTRY.get(name.toLowerCase());
      if (material == null) {
         LOGGER.warn("Null material: {}, defaulting to STEEL", name);
         return STEEL;
      } else {
         return material;
      }
   }

   public static MaterialType register(
      String internalName,
      String translationKey,
      int baseDurability,
      float speedModifier,
      BiFunction<Float, Float, Float> durabilityConsumer,
      BiFunction<Float, Float, Float> protectionConsumer,
      Color color
   ) {
      String key = internalName.toLowerCase();
      if (REGISTRY.containsKey(key)) {
         throw new IllegalArgumentException("Already registered material with internal name: " + internalName + ", dummy...");
      } else {
         MaterialType material = new MaterialType(internalName, translationKey, baseDurability, speedModifier, durabilityConsumer, protectionConsumer, color);
         REGISTRY.put(key, material);
         return material;
      }
   }

   public int getBaseDurability() {
      return this.baseDurability;
   }

   public float getSpeedModifier() {
      return this.speedModifier;
   }

   public String getInternalName() {
      return this.internalName;
   }

   public Component getDisplayName() {
      Component textComponent = Component.translatable(this.translationKey);
      int rgbColor = this.color.getRGB();
      return textComponent.copy().withStyle(style -> style.withColor(TextColor.fromRgb(rgbColor)));
   }

   @Deprecated
   public String name() {
      return this.internalName.toUpperCase();
   }

   public Color getColor() {
      return this.color;
   }

   public float calculateRemainingDurability(float currentDurability, float damageAmount) {
      return this.durabilityConsumer.apply(currentDurability, damageAmount);
   }

   public float calculateEffectiveProtection(float currentDurability, float maxDurability, float baseProtection) {
      float damagePercent = 1.0F - currentDurability / maxDurability;
      return this.protectionConsumer.apply(damagePercent, baseProtection);
   }
}
