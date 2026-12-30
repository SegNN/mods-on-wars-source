package com.raiiiden.warborn.common.object.plate;

import net.minecraft.nbt.CompoundTag;

public class Plate {
   private final ProtectionTier tier;
   private final MaterialType material;
   private final float maxDurability;
   private float currentDurability;

   public Plate(ProtectionTier tier, MaterialType material) {
      this.tier = tier;
      this.material = material;
      this.maxDurability = material.getBaseDurability();
      this.currentDurability = this.maxDurability;
   }

   public Plate(CompoundTag tag) {
      this.tier = ProtectionTier.valueOf(tag.getString("Tier"));
      this.material = MaterialType.valueOf(tag.getString("Material"));
      this.maxDurability = tag.getFloat("MaxDurability");
      this.currentDurability = tag.getFloat("CurrentDurability");
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putString("Tier", this.tier.name());
      tag.putString("Material", this.material.name());
      tag.putFloat("MaxDurability", this.maxDurability);
      tag.putFloat("CurrentDurability", this.currentDurability);
      return tag;
   }

   public ProtectionTier getTier() {
      return this.tier;
   }

   public MaterialType getMaterial() {
      return this.material;
   }

   public float getCurrentDurability() {
      return this.currentDurability;
   }

   public void setCurrentDurability(float durability) {
      this.currentDurability = Math.max(0.0F, Math.min(durability, this.maxDurability));
   }

   public float getMaxDurability() {
      return this.maxDurability;
   }

   public float getIntegrity() {
      return this.currentDurability / this.maxDurability;
   }

   public boolean isBroken() {
      return this.currentDurability <= 0.0F;
   }

   public float calculateDamageReduction(float incomingDamage) {
      if (this.isBroken()) {
         return 0.0F;
      } else {
         float durabilityRatio = this.getCurrentDurability() / this.getMaxDurability();
         float baseProtection;
         if (incomingDamage < this.tier.getLowerThreshold()) {
            baseProtection = this.tier.getThresholdProtection();
         } else if (incomingDamage < this.tier.getUpperThreshold()) {
            baseProtection = this.tier.getPartialProtection();
         } else {
            baseProtection = this.tier.getMinimalProtection();
         }

         return durabilityRatio >= 0.05F ? baseProtection : baseProtection * 0.2F;
      }
   }

   public void damage(float damageAmount) {
      if (!this.isBroken()) {
         this.currentDurability = Math.max(0.0F, this.material.calculateRemainingDurability(this.currentDurability, damageAmount));
      }
   }

   public float getSpeedModifier() {
      return this.material.getSpeedModifier();
   }
}
