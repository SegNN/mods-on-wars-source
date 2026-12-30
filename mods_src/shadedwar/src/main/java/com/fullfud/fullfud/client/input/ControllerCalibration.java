package com.fullfud.fullfud.client.input;

import java.util.Arrays;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

public class ControllerCalibration {
   public static final int AXIS_ROLL = 0;
   public static final int AXIS_PITCH = 1;
   public static final int AXIS_YAW = 2;
   public static final int AXIS_THROTTLE = 3;
   public static final int AXIS_COUNT = 4;
   public static final int NO_ARM_BINDING = Integer.MIN_VALUE;
   private static final int DEFAULT_RANGE_AXIS_COUNT = 16;
   private static final int DEFAULT_ARM_BUTTON = 0;
   private static final float DEFAULT_ARM_THRESHOLD = 0.1F;
   private static final String[] AXIS_NAMES = new String[]{"Roll", "Pitch", "Yaw", "Throttle"};
   private static final int[] DEFAULT_AXIS_MAPPING = new int[]{2, 3, 0, 1};
   private static final float[] DEFAULT_RC_RATE = new float[]{1.15F, 1.15F, 1.15F, 1.0F};
   private static final float[] DEFAULT_SUPER_RATE = new float[]{0.67F, 0.67F, 0.67F, 0.7F};
   private static final float[] DEFAULT_EXPO = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
   private static final float[] SLOW_RC_RATE = new float[]{0.7F, 0.7F, 0.7F, 1.0F};
   private static final float[] SLOW_SUPER_RATE = new float[]{0.5F, 0.5F, 0.5F, 0.7F};
   private static final float[] SLOW_EXPO = new float[]{0.2F, 0.2F, 0.2F, 0.0F};
   private static final float[] FAST_RC_RATE = new float[]{1.0F, 1.0F, 1.0F, 1.0F};
   private static final float[] FAST_SUPER_RATE = new float[]{0.7F, 0.7F, 0.7F, 0.7F};
   private static final float[] FAST_EXPO = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
   private final int[] axisMapping = new int[4];
   private final boolean[] axisInverted = new boolean[4];
   private final float[] rcRate = new float[4];
   private final float[] superRate = new float[4];
   private final float[] expo = new float[4];
   private float[] rangeMin = new float[0];
   private float[] rangeMax = new float[0];
   private float[] rangeCenter = new float[0];
   private float[] sampleStart = new float[0];
   private float[] sampleMin = new float[0];
   private float[] sampleMax = new float[0];
   private boolean sampling;
   private int armBinding = Integer.MIN_VALUE;
   private boolean armInverted;
   private boolean armSwitch;
   private float armThreshold = 0.1F;
   private String controllerName = "";
   private String controllerGuid = "";
   private boolean rangeCalibrated;

   public ControllerCalibration() {
      this.reset();
   }

   public ControllerCalibration copy() {
      ControllerCalibration copy = new ControllerCalibration();
      copy.load(this.save());
      return copy;
   }

   public void copyFrom(ControllerCalibration other) {
      if (other == null) {
         this.reset();
      } else {
         this.load(other.save());
      }
   }

   public void reset() {
      System.arraycopy(DEFAULT_AXIS_MAPPING, 0, this.axisMapping, 0, 4);
      Arrays.fill(this.axisInverted, false);
      System.arraycopy(DEFAULT_RC_RATE, 0, this.rcRate, 0, 4);
      System.arraycopy(DEFAULT_SUPER_RATE, 0, this.superRate, 0, 4);
      System.arraycopy(DEFAULT_EXPO, 0, this.expo, 0, 4);
      this.rangeMin = new float[16];
      this.rangeMax = new float[16];
      Arrays.fill(this.rangeMin, -1.0F);
      Arrays.fill(this.rangeMax, 1.0F);
      this.rangeCenter = new float[0];
      this.sampleStart = new float[0];
      this.sampleMin = new float[0];
      this.sampleMax = new float[0];
      this.sampling = false;
      this.armBinding = 0;
      this.armInverted = false;
      this.armSwitch = false;
      this.armThreshold = 0.1F;
      this.controllerName = "";
      this.controllerGuid = "";
      this.rangeCalibrated = false;
   }

   public void setControllerName(String name) {
      if (!this.controllerName.equals(name)) {
         this.controllerGuid = "";
         this.rangeCalibrated = false;
      }

      this.controllerName = name == null ? "" : name;
   }

   public void setController(String name, String guid) {
      boolean keepRanges = this.rangeCalibrated
         && (!this.controllerGuid.isBlank() ? this.controllerGuid.equalsIgnoreCase(guid) : this.controllerName.equalsIgnoreCase(name));
      this.setControllerName(name);
      this.controllerGuid = guid == null ? "" : guid;
      this.rangeCalibrated = keepRanges;
   }

   public String getControllerGuid() {
      return this.controllerGuid;
   }

   public boolean matchesController(String name, String guid) {
      return this.controllerGuid.isBlank() ? this.matchesController(name) : this.controllerGuid.equalsIgnoreCase(guid);
   }

   public String getControllerName() {
      return this.controllerName;
   }

   public void setAxisMapping(int logicalAxis, int physicalAxis) {
      if (logicalAxis >= 0 && logicalAxis < 4) {
         this.axisMapping[logicalAxis] = Math.max(-1, physicalAxis);
      }
   }

   public int getAxisMapping(int logicalAxis) {
      return logicalAxis >= 0 && logicalAxis < 4 ? this.axisMapping[logicalAxis] : -1;
   }

   public void setAxisInverted(int logicalAxis, boolean inverted) {
      if (logicalAxis >= 0 && logicalAxis < 4) {
         this.axisInverted[logicalAxis] = inverted;
      }
   }

   public boolean isAxisInverted(int logicalAxis) {
      return logicalAxis >= 0 && logicalAxis < 4 && this.axisInverted[logicalAxis];
   }

   public float getRcRate(int logicalAxis) {
      return logicalAxis >= 0 && logicalAxis < 4 ? this.rcRate[logicalAxis] : 1.0F;
   }

   public void setRcRate(int logicalAxis, float value) {
      if (logicalAxis >= 0 && logicalAxis < 4) {
         this.rcRate[logicalAxis] = clampRate(value);
      }
   }

   public float getSuperRate(int logicalAxis) {
      return logicalAxis >= 0 && logicalAxis < 4 ? this.superRate[logicalAxis] : 0.0F;
   }

   public void setSuperRate(int logicalAxis, float value) {
      if (logicalAxis >= 0 && logicalAxis < 4) {
         this.superRate[logicalAxis] = clampUnit(value);
      }
   }

   public float getExpo(int logicalAxis) {
      return logicalAxis >= 0 && logicalAxis < 4 ? this.expo[logicalAxis] : 0.0F;
   }

   public void setExpo(int logicalAxis, float value) {
      if (logicalAxis >= 0 && logicalAxis < 4) {
         this.expo[logicalAxis] = clampUnit(value);
      }
   }

   public void applySlowPreset() {
      System.arraycopy(SLOW_RC_RATE, 0, this.rcRate, 0, 4);
      System.arraycopy(SLOW_SUPER_RATE, 0, this.superRate, 0, 4);
      System.arraycopy(SLOW_EXPO, 0, this.expo, 0, 4);
   }

   public void applyFastPreset() {
      System.arraycopy(FAST_RC_RATE, 0, this.rcRate, 0, 4);
      System.arraycopy(FAST_SUPER_RATE, 0, this.superRate, 0, 4);
      System.arraycopy(FAST_EXPO, 0, this.expo, 0, 4);
   }

   public void setArmBinding(int binding, boolean inverted) {
      if (binding != this.armBinding) {
         this.armSwitch = binding < 0 && binding != Integer.MIN_VALUE;
      }

      this.armBinding = binding;
      this.armInverted = inverted;
   }

   public void setArmAxis(int physicalAxis, float offValue, float onValue) {
      this.setArmBinding(-physicalAxis - 1, onValue < offValue);
      this.armThreshold = (offValue + onValue) * 0.5F;
   }

   public boolean isArmSwitch() {
      return this.armSwitch;
   }

   public void setArmSwitch(boolean maintained) {
      this.armSwitch = maintained;
   }

   public boolean isArmActive(float[] axes, byte[] buttons) {
      if (!this.hasArmBinding()) {
         return false;
      } else if (this.isArmBindingAxis()) {
         int axisIndex = this.getArmAxisIndex();
         if (axes != null && axisIndex < axes.length && Float.isFinite(axes[axisIndex])) {
            return this.armInverted ? axes[axisIndex] < this.armThreshold : axes[axisIndex] > this.armThreshold;
         } else {
            return false;
         }
      } else {
         int buttonIndex = this.getArmButtonIndex();
         return buttons != null && buttonIndex < buttons.length && buttons[buttonIndex] != 0;
      }
   }

   public boolean isStickAxis(int physicalAxis) {
      for (int mapping : this.axisMapping) {
         if (mapping >= 0 && mapping == physicalAxis) {
            return true;
         }
      }

      return false;
   }

   public int getArmBinding() {
      return this.armBinding;
   }

   public boolean hasArmBinding() {
      return this.armBinding != Integer.MIN_VALUE;
   }

   public boolean isArmBindingAxis() {
      return this.armBinding < 0 && this.armBinding != Integer.MIN_VALUE;
   }

   public int getArmButtonIndex() {
      return this.armBinding >= 0 ? this.armBinding : -1;
   }

   public int getArmAxisIndex() {
      return this.isArmBindingAxis() ? -this.armBinding - 1 : -1;
   }

   public boolean isArmInverted() {
      return this.armInverted;
   }

   public boolean hasCompleteAxisMapping() {
      for (int mapping : this.axisMapping) {
         if (mapping < 0) {
            return false;
         }
      }

      return true;
   }

   public boolean hasRangeCalibration() {
      return this.rangeMin.length > 0 && this.rangeMin.length == this.rangeMax.length;
   }

   public int getRangeAxisCount() {
      return this.rangeMin.length;
   }

   public boolean hasRangeForAxis(int physicalAxis) {
      return physicalAxis >= 0 && physicalAxis < this.rangeMin.length && physicalAxis < this.rangeMax.length
         ? this.rangeMax[physicalAxis] - this.rangeMin[physicalAxis] > 1.0E-4F
         : false;
   }

   public boolean isReady() {
      if (this.rangeCalibrated && this.hasCompleteAxisMapping() && this.hasArmBinding()) {
         for (int mapping : this.axisMapping) {
            if (!this.hasRangeForAxis(mapping)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean matchesController(String name) {
      if (this.controllerName == null || this.controllerName.isBlank() || name == null || name.isBlank()) {
         return false;
      } else {
         return this.controllerName.equalsIgnoreCase(name) ? true : normalizeControllerName(this.controllerName).equals(normalizeControllerName(name));
      }
   }

   public boolean isReadyForController(String name) {
      return this.isReady() && this.matchesController(name);
   }

   public void startRangeSampling(int axisCount, float[] currentAxes) {
      if (axisCount <= 0) {
         this.sampleMin = new float[0];
         this.sampleMax = new float[0];
         this.sampling = false;
      } else {
         this.sampleStart = new float[axisCount];
         this.sampleMin = new float[axisCount];
         this.sampleMax = new float[axisCount];

         for (int i = 0; i < axisCount; i++) {
            float value = currentAxes != null && i < currentAxes.length && Float.isFinite(currentAxes[i]) ? currentAxes[i] : 0.0F;
            this.sampleStart[i] = value;
            this.sampleMin[i] = value;
            this.sampleMax[i] = value;
         }

         this.sampling = true;
      }
   }

   public void sampleAxes(float[] rawAxes) {
      if (this.sampling && rawAxes != null) {
         int count = Math.min(rawAxes.length, this.sampleMin.length);

         for (int i = 0; i < count; i++) {
            float value = Float.isFinite(rawAxes[i]) ? rawAxes[i] : 0.0F;
            if (value < this.sampleMin[i]) {
               this.sampleMin[i] = value;
            }

            if (value > this.sampleMax[i]) {
               this.sampleMax[i] = value;
            }
         }
      }
   }

   public void finishRangeSampling() {
      if (this.sampling) {
         this.rangeMin = (float[])this.sampleMin.clone();
         this.rangeMax = (float[])this.sampleMax.clone();
         this.rangeCenter = new float[this.rangeMin.length];

         for (int i = 0; i < this.rangeMin.length; i++) {
            float span = this.rangeMax[i] - this.rangeMin[i];
            float start = i < this.sampleStart.length ? this.sampleStart[i] : this.rangeMin[i] + span * 0.5F;
            this.rangeCenter[i] = start > this.rangeMin[i] + span * 0.3F && start < this.rangeMax[i] - span * 0.3F ? start : this.rangeMin[i] + span * 0.5F;
         }

         this.sampling = false;
         this.rangeCalibrated = this.hasCompleteAxisMapping();

         for (int mapping : this.axisMapping) {
            this.rangeCalibrated = this.rangeCalibrated & this.hasRangeForAxis(mapping);
         }
      }
   }

   public void cancelRangeSampling() {
      this.sampling = false;
   }

   public boolean isSampling() {
      return this.sampling;
   }

   public int getSamplingAxisCount() {
      return this.sampleMin.length;
   }

   public float readMappedAxis(float[] rawAxes, int logicalAxis) {
      int physicalAxis = this.getAxisMapping(logicalAxis);
      if (rawAxes != null && physicalAxis >= 0 && physicalAxis < rawAxes.length) {
         float value = rawAxes[physicalAxis];
         return Float.isFinite(value) ? value : 0.0F;
      } else {
         return 0.0F;
      }
   }

   public float normalizeMappedAxis(float[] rawAxes, int logicalAxis) {
      int physicalAxis = this.getAxisMapping(logicalAxis);
      float raw = this.readMappedAxis(rawAxes, logicalAxis);
      float normalized = this.normalizePhysicalAxis(raw, physicalAxis, logicalAxis != 3);
      if (this.isAxisInverted(logicalAxis)) {
         normalized = -normalized;
      }

      return normalized;
   }

   public float normalizeMappedThrottle(float[] rawAxes) {
      float value = this.normalizeMappedAxis(rawAxes, 3);
      return Math.max(0.0F, Math.min(1.0F, (value + 1.0F) * 0.5F));
   }

   public float computeRateDegrees(int logicalAxis, float input) {
      return logicalAxis >= 0 && logicalAxis < 4 ? shapeRate(input, this.rcRate[logicalAxis], this.superRate[logicalAxis], this.expo[logicalAxis]) : 0.0F;
   }

   public float getRangeMin(int physicalAxis) {
      return physicalAxis >= 0 && physicalAxis < this.rangeMin.length ? this.rangeMin[physicalAxis] : -1.0F;
   }

   public float getRangeMax(int physicalAxis) {
      return physicalAxis >= 0 && physicalAxis < this.rangeMax.length ? this.rangeMax[physicalAxis] : 1.0F;
   }

   public float getSampleStart(int physicalAxis) {
      return physicalAxis >= 0 && physicalAxis < this.sampleStart.length ? this.sampleStart[physicalAxis] : 0.0F;
   }

   public float getSampleMin(int physicalAxis) {
      return physicalAxis >= 0 && physicalAxis < this.sampleMin.length ? this.sampleMin[physicalAxis] : -1.0F;
   }

   public float getSampleMax(int physicalAxis) {
      return physicalAxis >= 0 && physicalAxis < this.sampleMax.length ? this.sampleMax[physicalAxis] : 1.0F;
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putString("ControllerName", this.controllerName);
      tag.putString("ControllerGuid", this.controllerGuid);
      tag.putBoolean("RangeCalibrated", this.rangeCalibrated);
      tag.putInt("ArmBinding", this.armBinding);
      tag.putBoolean("ArmInverted", this.armInverted);
      tag.putBoolean("ArmSwitch", this.armSwitch);
      tag.putFloat("ArmThreshold", this.armThreshold);

      for (int i = 0; i < 4; i++) {
         tag.putInt("Mapping" + i, this.axisMapping[i]);
         tag.putBoolean("Inverted" + i, this.axisInverted[i]);
         tag.putFloat("RcRate" + i, this.rcRate[i]);
         tag.putFloat("SuperRate" + i, this.superRate[i]);
         tag.putFloat("Expo" + i, this.expo[i]);
      }

      tag.putInt("RangeAxisCount", this.rangeMin.length);

      for (int i = 0; i < this.rangeMin.length; i++) {
         tag.putFloat("RangeMin" + i, this.rangeMin[i]);
         tag.putFloat("RangeMax" + i, this.rangeMax[i]);
         if (i < this.rangeCenter.length) {
            tag.putFloat("RangeCenter" + i, this.rangeCenter[i]);
         }
      }

      return tag;
   }

   public void load(CompoundTag tag) {
      this.reset();
      if (tag != null) {
         if (tag.contains("ControllerName")) {
            this.controllerName = tag.getString("ControllerName");
         }

         this.controllerGuid = tag.getString("ControllerGuid");
         this.rangeCalibrated = tag.contains("RangeCalibrated") ? tag.getBoolean("RangeCalibrated") : !this.controllerName.isBlank();
         if (tag.contains("ArmBinding")) {
            this.armBinding = tag.getInt("ArmBinding");
         }

         if (tag.contains("ArmInverted")) {
            this.armInverted = tag.getBoolean("ArmInverted");
         }

         this.armSwitch = tag.contains("ArmSwitch") ? tag.getBoolean("ArmSwitch") : this.isArmBindingAxis();
         this.armThreshold = tag.contains("ArmThreshold") ? tag.getFloat("ArmThreshold") : (this.armInverted ? -0.1F : 0.1F);

         for (int i = 0; i < 4; i++) {
            if (tag.contains("Mapping" + i)) {
               this.axisMapping[i] = tag.getInt("Mapping" + i);
            }

            if (tag.contains("Inverted" + i)) {
               this.axisInverted[i] = tag.getBoolean("Inverted" + i);
            }

            if (tag.contains("RcRate" + i)) {
               this.rcRate[i] = clampRate(tag.getFloat("RcRate" + i));
            }

            if (tag.contains("SuperRate" + i)) {
               this.superRate[i] = clampUnit(tag.getFloat("SuperRate" + i));
            }

            if (tag.contains("Expo" + i)) {
               this.expo[i] = clampUnit(tag.getFloat("Expo" + i));
            }
         }

         if (tag.contains("RangeAxisCount")) {
            int axisCount = Math.max(0, tag.getInt("RangeAxisCount"));
            this.rangeMin = new float[axisCount];
            this.rangeMax = new float[axisCount];
            this.rangeCenter = new float[axisCount];

            for (int i = 0; i < axisCount; i++) {
               this.rangeMin[i] = tag.contains("RangeMin" + i) ? tag.getFloat("RangeMin" + i) : -1.0F;
               this.rangeMax[i] = tag.contains("RangeMax" + i) ? tag.getFloat("RangeMax" + i) : 1.0F;
               this.rangeCenter[i] = tag.contains("RangeCenter" + i) ? tag.getFloat("RangeCenter" + i) : (this.rangeMin[i] + this.rangeMax[i]) * 0.5F;
            }
         } else {
            int maxMappedAxis = -1;

            for (int mapping : this.axisMapping) {
               maxMappedAxis = Math.max(maxMappedAxis, mapping);
            }

            if (maxMappedAxis >= 0) {
               this.rangeMin = new float[maxMappedAxis + 1];
               this.rangeMax = new float[maxMappedAxis + 1];
               Arrays.fill(this.rangeMin, -1.0F);
               Arrays.fill(this.rangeMax, 1.0F);

               for (int logicalAxis = 0; logicalAxis < 4; logicalAxis++) {
                  int physicalAxis = this.axisMapping[logicalAxis];
                  if (physicalAxis >= 0 && physicalAxis < this.rangeMin.length) {
                     if (tag.contains("Min" + logicalAxis)) {
                        this.rangeMin[physicalAxis] = tag.getFloat("Min" + logicalAxis);
                     }

                     if (tag.contains("Max" + logicalAxis)) {
                        this.rangeMax[physicalAxis] = tag.getFloat("Max" + logicalAxis);
                     }
                  }
               }
            }
         }
      }
   }

   public static byte armAction(FpvControllerInput.State state, boolean armed) {
      if (!state.present()) {
         return 0;
      } else if (!state.armSwitch()) {
         return (byte)(state.armClicked() ? (armed ? 2 : 1) : 0);
      } else {
         return (byte)(state.armClicked() && !armed ? 1 : (state.armReleased() && armed ? 2 : 0));
      }
   }

   public static String getAxisName(int logicalAxis) {
      return logicalAxis >= 0 && logicalAxis < 4 ? AXIS_NAMES[logicalAxis] : "Unknown";
   }

   private float normalizePhysicalAxis(float raw, int physicalAxis, boolean centred) {
      if (!Float.isFinite(raw)) {
         return 0.0F;
      } else if (!this.hasRangeForAxis(physicalAxis)) {
         return Math.max(-1.0F, Math.min(1.0F, raw));
      } else {
         float min = this.rangeMin[physicalAxis];
         float max = this.rangeMax[physicalAxis];
         if (raw <= min) {
            return -1.0F;
         } else if (raw >= max) {
            return 1.0F;
         } else {
            if (centred && physicalAxis < this.rangeCenter.length) {
               float center = this.rangeCenter[physicalAxis];
               if (center > min && center < max) {
                  return raw < center ? (raw - center) / (center - min) : (raw - center) / (max - center);
               }
            }

            return (raw - min) / (max - min) * 2.0F - 1.0F;
         }
      }
   }

   private static String normalizeControllerName(String name) {
      return name != null && !name.isBlank() ? name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{Nd}]+", "") : "";
   }

   private static float clampRate(float value) {
      return Math.max(0.0F, Math.min(2.55F, value));
   }

   private static float clampUnit(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   private static float shapeRate(float input, float rate, float superRate, float expo) {
      input = Math.max(-1.0F, Math.min(1.0F, input));
      float absInput = Math.abs(input);
      if (rate > 2.0F) {
         rate += 14.54F * (rate - 2.0F);
      }

      if (expo != 0.0F) {
         input = input * absInput * absInput * expo + input * (1.0F - expo);
      }

      float degPerSecond = 200.0F * rate * input;
      if (superRate != 0.0F) {
         float superFactor = 1.0F / Math.max(0.01F, Math.min(1.0F, 1.0F - absInput * superRate));
         degPerSecond *= superFactor;
      }

      return degPerSecond;
   }
}
