package com.fullfud.fullfud.common.entity.drone;

import java.util.Set;
import net.minecraft.nbt.CompoundTag;

public final class FpvDroneConfig {
   public static final int CHANNEL_THROTTLE = 0;
   public static final int CHANNEL_YAW = 1;
   public static final int CHANNEL_PITCH = 2;
   public static final int CHANNEL_ROLL = 3;
   public static final int CHANNEL_COUNT = 4;
   private static final String TAG_RATES = "Rates";
   private static final String TAG_PHYSICS = "Physics";
   private final float[] rcRate = new float[]{1.0F, 1.15F, 1.15F, 1.15F};
   private final float[] superRate = new float[]{0.7F, 0.67F, 0.67F, 0.67F};
   private final float[] expo = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
   private float motorKv = 1350.0F;
   private float propDiameterInch = 7.0F;
   private float propPitchInch = 4.0F;
   private float dragCoefficient = 1.08F;
   private float thrustMultiplier = 1.0F;
   private boolean flightMode3d;
   private String droneName = "7 Inch 6S";

   public static FpvDroneConfig defaults() {
      return new FpvDroneConfig();
   }

   public static FpvDroneConfig fromPreset(DronePreset preset) {
      FpvDroneConfig config = new FpvDroneConfig();
      if (preset == null) {
         return config;
      } else {
         config.setRcRate(0, 1.0F);
         config.setSuperRate(0, 0.7F);
         config.setExpo(0, 0.0F);
         config.setRcRate(1, preset.yawRate);
         config.setSuperRate(1, preset.yawSuper);
         config.setExpo(1, preset.yawExpo);
         config.setRcRate(2, preset.pitchRate);
         config.setSuperRate(2, preset.pitchSuper);
         config.setExpo(2, preset.pitchExpo);
         config.setRcRate(3, preset.rollRate);
         config.setSuperRate(3, preset.rollSuper);
         config.setExpo(3, preset.rollExpo);
         config.setMotorKv(preset.motorKv);
         config.setPropDiameterInch(preset.propDiameterInch);
         config.setPropPitchInch(preset.propPitchInch);
         config.setDragCoefficient(preset.dragCoefficient);
         config.setThrustMultiplier(preset.thrustMultiplier);
         config.setFlightMode3d(preset.flightMode3d);
         config.setDroneName(preset.displayName);
         return config;
      }
   }

   public FpvDroneConfig copy() {
      FpvDroneConfig copy = new FpvDroneConfig();
      copy.load(this.save());
      return copy;
   }

   public float getRcRate(int channel) {
      return channel >= 0 && channel < 4 ? this.rcRate[channel] : 1.0F;
   }

   public void setRcRate(int channel, float value) {
      if (channel >= 0 && channel < 4) {
         this.rcRate[channel] = clamp(value, 0.0F, 2.55F, this.rcRate[channel]);
      }
   }

   public float getSuperRate(int channel) {
      return channel >= 0 && channel < 4 ? this.superRate[channel] : 0.7F;
   }

   public void setSuperRate(int channel, float value) {
      if (channel >= 0 && channel < 4) {
         this.superRate[channel] = clamp(value, 0.0F, 1.0F, this.superRate[channel]);
      }
   }

   public float getExpo(int channel) {
      return channel >= 0 && channel < 4 ? this.expo[channel] : 0.0F;
   }

   public void setExpo(int channel, float value) {
      if (channel >= 0 && channel < 4) {
         this.expo[channel] = clamp(value, 0.0F, 1.0F, this.expo[channel]);
      }
   }

   public float getMotorKv() {
      return this.motorKv;
   }

   public void setMotorKv(float value) {
      this.motorKv = clamp(value, 500.0F, 30000.0F, this.motorKv);
   }

   public float getPropDiameterInch() {
      return this.propDiameterInch;
   }

   public void setPropDiameterInch(float value) {
      this.propDiameterInch = clamp(value, 1.0F, 12.0F, this.propDiameterInch);
   }

   public float getPropPitchInch() {
      return this.propPitchInch;
   }

   public void setPropPitchInch(float value) {
      this.propPitchInch = clamp(value, 0.8F, 8.0F, this.propPitchInch);
   }

   public float getDragCoefficient() {
      return this.dragCoefficient;
   }

   public void setDragCoefficient(float value) {
      this.dragCoefficient = clamp(value, 0.5F, 2.0F, this.dragCoefficient);
   }

   public float getThrustMultiplier() {
      return this.thrustMultiplier;
   }

   public void setThrustMultiplier(float value) {
      this.thrustMultiplier = clamp(value, 0.5F, 2.0F, this.thrustMultiplier);
   }

   public boolean isFlightMode3d() {
      return this.flightMode3d;
   }

   public void setFlightMode3d(boolean value) {
      this.flightMode3d = value;
   }

   public String getDroneName() {
      return this.droneName;
   }

   public void setDroneName(String value) {
      if (value == null) {
         this.droneName = "7 Inch 6S";
      } else {
         String trimmed = value.trim();
         if (trimmed.isEmpty()) {
            this.droneName = "7 Inch 6S";
         } else {
            this.droneName = trimmed.length() > 20 ? trimmed.substring(0, 20) : trimmed;
         }
      }
   }

   public void applyTurnPresetSlow() {
      this.applyTurnProfile(0.7F, 0.5F, 0.2F);
   }

   public void applyTurnPresetBalanced() {
      this.applyTurnProfile(1.15F, 0.67F, 0.0F);
   }

   public void applyTurnPresetFast() {
      this.applyTurnProfile(1.35F, 0.78F, 0.0F);
   }

   public void applyTurnPresetExtreme() {
      this.applyTurnProfile(1.6F, 0.85F, 0.0F);
   }

   public void resetTurnRatesToDefaults() {
      this.setRcRate(1, defaults().getRcRate(1));
      this.setRcRate(2, defaults().getRcRate(2));
      this.setRcRate(3, defaults().getRcRate(3));
      this.setSuperRate(1, defaults().getSuperRate(1));
      this.setSuperRate(2, defaults().getSuperRate(2));
      this.setSuperRate(3, defaults().getSuperRate(3));
      this.setExpo(1, defaults().getExpo(1));
      this.setExpo(2, defaults().getExpo(2));
      this.setExpo(3, defaults().getExpo(3));
   }

   public void resetToDefaults() {
      this.load(defaults().save());
   }

   private void applyTurnProfile(float rcRateValue, float superRateValue, float expoValue) {
      this.setRcRate(1, rcRateValue);
      this.setRcRate(2, rcRateValue);
      this.setRcRate(3, rcRateValue);
      this.setSuperRate(1, superRateValue);
      this.setSuperRate(2, superRateValue);
      this.setSuperRate(3, superRateValue);
      this.setExpo(1, expoValue);
      this.setExpo(2, expoValue);
      this.setExpo(3, expoValue);
   }

   public CompoundTag save() {
      CompoundTag root = new CompoundTag();
      CompoundTag rates = new CompoundTag();

      for (int i = 0; i < 4; i++) {
         rates.putFloat("RcRate" + i, this.rcRate[i]);
         rates.putFloat("SuperRate" + i, this.superRate[i]);
         rates.putFloat("Expo" + i, this.expo[i]);
      }

      root.put("Rates", rates);
      CompoundTag physics = new CompoundTag();
      physics.putFloat("MotorKv", this.motorKv);
      physics.putFloat("PropDiameterInch", this.propDiameterInch);
      physics.putFloat("PropPitchInch", this.propPitchInch);
      physics.putFloat("DragCoefficient", this.dragCoefficient);
      physics.putFloat("ThrustMultiplier", this.thrustMultiplier);
      physics.putBoolean("FlightMode3d", this.flightMode3d);
      physics.putString("DroneName", this.droneName);
      root.put("Physics", physics);
      return root;
   }

   public static FpvDroneConfig fromTag(CompoundTag tag) {
      FpvDroneConfig config = new FpvDroneConfig();
      config.load(tag);
      return config;
   }

   public void load(CompoundTag root) {
      FpvDroneConfig defaults = defaults();

      for (int i = 0; i < 4; i++) {
         this.rcRate[i] = defaults.rcRate[i];
         this.superRate[i] = defaults.superRate[i];
         this.expo[i] = defaults.expo[i];
      }

      this.motorKv = defaults.motorKv;
      this.propDiameterInch = defaults.propDiameterInch;
      this.propPitchInch = defaults.propPitchInch;
      this.dragCoefficient = defaults.dragCoefficient;
      this.thrustMultiplier = defaults.thrustMultiplier;
      this.flightMode3d = defaults.flightMode3d;
      this.droneName = defaults.droneName;
      if (root != null) {
         if (root.contains("Rates", 10)) {
            CompoundTag rates = root.getCompound("Rates");

            for (int i = 0; i < 4; i++) {
               if (rates.contains("RcRate" + i)) {
                  this.setRcRate(i, rates.getFloat("RcRate" + i));
               }

               if (rates.contains("SuperRate" + i)) {
                  this.setSuperRate(i, rates.getFloat("SuperRate" + i));
               }

               if (rates.contains("Expo" + i)) {
                  this.setExpo(i, rates.getFloat("Expo" + i));
               }
            }
         }

         if (root.contains("Physics", 10)) {
            CompoundTag physics = root.getCompound("Physics");
            if (physics.contains("MotorKv")) {
               this.setMotorKv(physics.getFloat("MotorKv"));
            }

            if (physics.contains("PropDiameterInch")) {
               this.setPropDiameterInch(physics.getFloat("PropDiameterInch"));
            }

            if (physics.contains("PropPitchInch")) {
               this.setPropPitchInch(physics.getFloat("PropPitchInch"));
            }

            if (physics.contains("DragCoefficient")) {
               this.setDragCoefficient(physics.getFloat("DragCoefficient"));
            }

            if (physics.contains("ThrustMultiplier")) {
               this.setThrustMultiplier(physics.getFloat("ThrustMultiplier"));
            }

            if (physics.contains("FlightMode3d")) {
               this.setFlightMode3d(physics.getBoolean("FlightMode3d"));
            }

            if (physics.contains("DroneName")) {
               this.setDroneName(physics.getString("DroneName"));
            }
         }
      }
   }

   public static float shapeRate(float input, float rate, float superRate, float expo) {
      float absInput = Math.abs(input);
      if (rate > 2.0F) {
         rate += 14.54F * (rate - 2.0F);
      }

      if (expo != 0.0F) {
         input = input * absInput * absInput * expo + input * (1.0F - expo);
      }

      float degPerSecond = 200.0F * rate * input;
      if (superRate != 0.0F) {
         float superFactor = 1.0F / Math.max(0.01F, 1.0F - absInput * superRate);
         degPerSecond *= superFactor;
      }

      return degPerSecond;
   }

   public static boolean isValidNetworkTag(CompoundTag root) {
      if (root != null && root.getAllKeys().equals(Set.of("Rates", "Physics")) && root.contains("Rates", 10) && root.contains("Physics", 10)) {
         CompoundTag rates = root.getCompound("Rates");
         if (rates.size() != 12) {
            return false;
         } else {
            for (int i = 0; i < 4; i++) {
               if (!validFloat(rates, "RcRate" + i, 0.0F, 2.55F)
                  || !validFloat(rates, "SuperRate" + i, 0.0F, 1.0F)
                  || !validFloat(rates, "Expo" + i, 0.0F, 1.0F)) {
                  return false;
               }
            }

            CompoundTag physics = root.getCompound("Physics");
            return physics.size() == 7
               && validFloat(physics, "MotorKv", 500.0F, 30000.0F)
               && validFloat(physics, "PropDiameterInch", 1.0F, 12.0F)
               && validFloat(physics, "PropPitchInch", 0.8F, 8.0F)
               && validFloat(physics, "DragCoefficient", 0.5F, 2.0F)
               && validFloat(physics, "ThrustMultiplier", 0.5F, 2.0F)
               && physics.contains("FlightMode3d", 1)
               && (physics.getByte("FlightMode3d") == 0 || physics.getByte("FlightMode3d") == 1)
               && physics.contains("DroneName", 8)
               && physics.getString("DroneName").length() <= 20;
         }
      } else {
         return false;
      }
   }

   private static boolean validFloat(CompoundTag tag, String key, float min, float max) {
      if (!tag.contains(key, 5)) {
         return false;
      } else {
         float value = tag.getFloat(key);
         return Float.isFinite(value) && value >= min && value <= max;
      }
   }

   private static float clamp(float value, float min, float max, float fallback) {
      return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
   }
}
