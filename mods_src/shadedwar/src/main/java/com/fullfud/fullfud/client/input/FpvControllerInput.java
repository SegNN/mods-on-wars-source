package com.fullfud.fullfud.client.input;

import com.fullfud.fullfud.core.config.FullfudClientConfig;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

public final class FpvControllerInput {
   private static final GLFWGamepadState GAMEPAD_STATE = GLFWGamepadState.create();
   private static int lastJid = -1;
   private static boolean lastArmPressed = false;
   private static FpvControllerInput.DebugState lastDebugState = new FpvControllerInput.DebugState(
      false, 0, -1, "", "off", "", false, false, false, false, "-", 0.0F, 0.0F, 0.0F, 0.0F
   );

   private FpvControllerInput() {
   }

   public static FpvControllerInput.DebugState getLastDebugState() {
      return lastDebugState;
   }

   public static List<FpvControllerInput.ConnectedController> listConnectedControllers() {
      List<FpvControllerInput.ConnectedController> controllers = new ArrayList<>();

      for (int i = 0; i <= 15; i++) {
         int jid = 0 + i;
         if (GLFW.glfwJoystickPresent(jid)) {
            FloatBuffer axes = GLFW.glfwGetJoystickAxes(jid);
            ByteBuffer buttons = GLFW.glfwGetJoystickButtons(jid);
            controllers.add(
               new FpvControllerInput.ConnectedController(
                  jid,
                  safeJoystickName(jid),
                  GLFW.glfwJoystickIsGamepad(jid),
                  axes == null ? 0 : axes.remaining(),
                  buttons == null ? 0 : buttons.remaining(),
                  safeJoystickGuid(jid)
               )
            );
         }
      }

      return controllers;
   }

   public static FpvControllerInput.State poll(ControllerCalibration calibration) {
      int connectedControllers = countConnectedJoysticks();
      int jid = resolveJoystickId(calibration);
      String controllerName = jid >= 0 ? safeJoystickName(jid) : "";
      boolean calibrationReady = calibration != null && calibration.isReady();
      boolean calibrationMatches = calibration != null && calibration.matchesController(controllerName, jid < 0 ? "" : safeJoystickGuid(jid));
      boolean inputEnabled = isControllerInputEnabled(calibration);
      String calibrationControllerName = calibration != null ? calibration.getControllerName() : "";
      String armBinding = calibration != null ? describeArmBinding(calibration, jid) : "-";
      if (!inputEnabled) {
         lastJid = -1;
         lastArmPressed = false;
         lastDebugState = new FpvControllerInput.DebugState(
            false,
            connectedControllers,
            jid,
            controllerName,
            "off",
            calibrationControllerName,
            calibrationReady,
            calibrationMatches,
            false,
            false,
            armBinding,
            0.0F,
            0.0F,
            0.0F,
            0.0F
         );
         return new FpvControllerInput.State(false, 0.0F, 0.0F, 0.0F, 0.0F, false, false, false, false);
      } else if (jid < 0) {
         lastJid = -1;
         lastArmPressed = false;
         lastDebugState = new FpvControllerInput.DebugState(
            true, connectedControllers, -1, "", "none", calibrationControllerName, calibrationReady, false, false, false, armBinding, 0.0F, 0.0F, 0.0F, 0.0F
         );
         return new FpvControllerInput.State(false, 0.0F, 0.0F, 0.0F, 0.0F, false, false, false, false);
      } else {
         if (lastJid != jid) {
            lastArmPressed = false;
         }

         lastJid = jid;
         if (calibrationReady && calibrationMatches) {
            return pollCalibratedRawJoystick(jid, calibration, connectedControllers);
         } else {
            return FullfudClientConfig.CLIENT.fpvControllerPreferGamepadMapping.get()
                  && GLFW.glfwJoystickIsGamepad(jid)
                  && GLFW.glfwGetGamepadState(jid, GAMEPAD_STATE)
               ? pollGamepad(jid, GAMEPAD_STATE, connectedControllers)
               : pollRawJoystick(jid, connectedControllers);
         }
      }
   }

   public static int findJoystickId() {
      return resolveJoystickId(null);
   }

   public static int findJoystickId(ControllerCalibration calibration) {
      return resolveJoystickId(calibration);
   }

   public static FpvControllerInput.RawJoystickState snapshotRawState() {
      return snapshotRawState((ControllerCalibration)null);
   }

   public static FpvControllerInput.RawJoystickState snapshotRawState(ControllerCalibration calibration) {
      int jid = resolveJoystickId(calibration);
      return snapshotRawState(jid);
   }

   public static FpvControllerInput.RawJoystickState snapshotRawState(int jid) {
      if (jid >= 0 && GLFW.glfwJoystickPresent(jid)) {
         FloatBuffer axes = GLFW.glfwGetJoystickAxes(jid);
         if (axes == null) {
            return null;
         } else {
            float[] axisValues = new float[axes.remaining()];
            axes.duplicate().get(axisValues);
            ByteBuffer buttons = GLFW.glfwGetJoystickButtons(jid);
            byte[] buttonValues;
            if (buttons == null) {
               buttonValues = new byte[0];
            } else {
               buttonValues = new byte[buttons.remaining()];
               buttons.duplicate().get(buttonValues);
            }

            return new FpvControllerInput.RawJoystickState(jid, safeJoystickName(jid), axisValues, buttonValues, safeJoystickGuid(jid));
         }
      } else {
         return null;
      }
   }

   public static String formatChannelLabel(int channelIndex) {
      return channelIndex < 0 ? "-" : "CH " + (channelIndex + 1);
   }

   public static String formatButtonLabel(int buttonIndex) {
      return buttonIndex < 0 ? "-" : "BTN " + (buttonIndex + 1);
   }

   public static String describeArmBinding(ControllerCalibration calibration, int jid) {
      if (calibration == null || !calibration.hasArmBinding()) {
         return "-";
      } else {
         return calibration.isArmBindingAxis() ? formatChannelLabel(calibration.getArmAxisIndex()) : formatButtonLabel(calibration.getArmButtonIndex());
      }
   }

   private static int resolveJoystickId(ControllerCalibration calibration) {
      List<ControllerDeviceSelection.Device> devices = new ArrayList<>();

      for (int jid = 0; jid <= 15; jid++) {
         if (GLFW.glfwJoystickPresent(jid)) {
            devices.add(new ControllerDeviceSelection.Device(jid, safeJoystickName(jid), safeJoystickGuid(jid), GLFW.glfwJoystickIsGamepad(jid)));
         }
      }

      return ControllerDeviceSelection.choose(
         devices,
         calibration == null ? "" : calibration.getControllerGuid(),
         calibration == null ? "" : calibration.getControllerName(),
         (Integer)FullfudClientConfig.CLIENT.fpvControllerJoystickId.get(),
         lastJid
      );
   }

   private static String safeJoystickGuid(int jid) {
      String guid = GLFW.glfwGetJoystickGUID(jid);
      return guid == null ? "" : guid;
   }

   private static int countConnectedJoysticks() {
      int count = 0;

      for (int i = 0; i <= 15; i++) {
         int jid = 0 + i;
         if (GLFW.glfwJoystickPresent(jid)) {
            count++;
         }
      }

      return count;
   }

   private static boolean isControllerInputEnabled(ControllerCalibration calibration) {
      return (Boolean)FullfudClientConfig.CLIENT.fpvControllerEnabled.get()
         || calibration != null && calibration.isReady() && !calibration.getControllerName().isBlank();
   }

   private static FpvControllerInput.State pollCalibratedRawJoystick(int jid, ControllerCalibration calibration, int connectedControllers) {
      FpvControllerInput.RawJoystickState rawState = snapshotRawState(jid);
      if (rawState == null) {
         lastArmPressed = false;
         lastDebugState = new FpvControllerInput.DebugState(
            true,
            connectedControllers,
            jid,
            safeJoystickName(jid),
            "calibrated-missing",
            calibration != null ? calibration.getControllerName() : "",
            calibration != null && calibration.isReady(),
            calibration != null && calibration.matchesController(safeJoystickName(jid), safeJoystickGuid(jid)),
            false,
            false,
            describeArmBinding(calibration, jid),
            0.0F,
            0.0F,
            0.0F,
            0.0F
         );
         return new FpvControllerInput.State(false, 0.0F, 0.0F, 0.0F, 0.0F, false, false, false, false);
      } else {
         float deadzone = configuredDeadzone();
         float pitch = applyDeadzone(calibration.normalizeMappedAxis(rawState.axes(), 1), deadzone);
         float roll = applyDeadzone(calibration.normalizeMappedAxis(rawState.axes(), 0), deadzone);
         float yaw = applyDeadzone(calibration.normalizeMappedAxis(rawState.axes(), 2), deadzone);
         float throttle = Mth.clamp(calibration.normalizeMappedThrottle(rawState.axes()), 0.0F, 1.0F);
         boolean armPressed = calibration.isArmActive(rawState.axes(), rawState.buttons());
         boolean armClicked = armPressed && !lastArmPressed;
         boolean armReleased = !armPressed && lastArmPressed;
         lastArmPressed = armPressed;
         lastDebugState = new FpvControllerInput.DebugState(
            true,
            connectedControllers,
            jid,
            rawState.name(),
            "calibrated",
            calibration != null ? calibration.getControllerName() : "",
            calibration != null && calibration.isReady(),
            calibration != null && calibration.matchesController(rawState.name(), rawState.guid()),
            armPressed,
            armClicked,
            describeArmBinding(calibration, jid),
            pitch,
            roll,
            yaw,
            throttle
         );
         return new FpvControllerInput.State(true, pitch, roll, yaw, throttle, true, armClicked, armReleased, calibration.isArmSwitch());
      }
   }

   private static FpvControllerInput.State pollGamepad(int jid, GLFWGamepadState state, int connectedControllers) {
      float deadzone = configuredDeadzone();
      float rightX = applyDeadzone(state.axes(2), deadzone);
      float rightY = applyDeadzone(state.axes(3), deadzone);
      float leftX = applyDeadzone(state.axes(0), deadzone);
      float leftY = applyDeadzone(state.axes(1), deadzone);
      float pitch = invert(rightY, (Boolean)FullfudClientConfig.CLIENT.fpvControllerInvertPitch.get());
      float roll = invert(-rightX, (Boolean)FullfudClientConfig.CLIENT.fpvControllerInvertRoll.get());
      float yaw = invert(leftX, (Boolean)FullfudClientConfig.CLIENT.fpvControllerInvertYaw.get());
      float throttleTarget;
      if (FullfudClientConfig.CLIENT.fpvControllerGamepadThrottleMode.get() == FullfudClientConfig.GamepadThrottleMode.RIGHT_TRIGGER) {
         throttleTarget = axisToThrottle01(state.axes(5));
      } else {
         float axis = invert(leftY, (Boolean)FullfudClientConfig.CLIENT.fpvControllerInvertThrottle.get());
         throttleTarget = axisToThrottle01(axis);
      }

      boolean armPressed = state.buttons(0) == 1;
      boolean armClicked = armPressed && !lastArmPressed;
      lastArmPressed = armPressed;
      lastDebugState = new FpvControllerInput.DebugState(
         true,
         connectedControllers,
         jid,
         safeJoystickName(jid),
         "gamepad",
         "",
         false,
         false,
         armPressed,
         armClicked,
         "button A",
         pitch,
         roll,
         yaw,
         throttleTarget
      );
      return new FpvControllerInput.State(true, pitch, roll, yaw, throttleTarget, true, armClicked, false, false);
   }

   private static FpvControllerInput.State pollRawJoystick(int jid, int connectedControllers) {
      FloatBuffer axes = GLFW.glfwGetJoystickAxes(jid);
      ByteBuffer buttons = GLFW.glfwGetJoystickButtons(jid);
      if (axes == null) {
         lastArmPressed = false;
         lastDebugState = new FpvControllerInput.DebugState(
            true,
            connectedControllers,
            jid,
            safeJoystickName(jid),
            "raw-missing",
            "",
            false,
            false,
            false,
            false,
            "button " + FullfudClientConfig.CLIENT.fpvControllerArmButton.get(),
            0.0F,
            0.0F,
            0.0F,
            0.0F
         );
         return new FpvControllerInput.State(false, 0.0F, 0.0F, 0.0F, 0.0F, false, false, false, false);
      } else {
         float deadzone = configuredDeadzone();
         int rollAxis = (Integer)FullfudClientConfig.CLIENT.fpvControllerRawRollAxis.get();
         int pitchAxis = (Integer)FullfudClientConfig.CLIENT.fpvControllerRawPitchAxis.get();
         int yawAxis = (Integer)FullfudClientConfig.CLIENT.fpvControllerRawYawAxis.get();
         int throttleAxis = (Integer)FullfudClientConfig.CLIENT.fpvControllerRawThrottleAxis.get();
         float roll = -getAxis(axes, rollAxis);
         float pitch = getAxis(axes, pitchAxis);
         float yaw = getAxis(axes, yawAxis);
         float throttleAxisValue = getAxis(axes, throttleAxis);
         roll = applyDeadzone(roll, deadzone);
         pitch = applyDeadzone(pitch, deadzone);
         yaw = applyDeadzone(yaw, deadzone);
         pitch = invert(pitch, (Boolean)FullfudClientConfig.CLIENT.fpvControllerInvertPitch.get());
         roll = invert(roll, (Boolean)FullfudClientConfig.CLIENT.fpvControllerInvertRoll.get());
         yaw = invert(yaw, (Boolean)FullfudClientConfig.CLIENT.fpvControllerInvertYaw.get());
         throttleAxisValue = invert(throttleAxisValue, (Boolean)FullfudClientConfig.CLIENT.fpvControllerInvertThrottle.get());
         float throttle = axisToThrottle01(throttleAxisValue);
         boolean armPressed = false;
         if (buttons != null) {
            int armButton = (Integer)FullfudClientConfig.CLIENT.fpvControllerArmButton.get();
            if (armButton >= 0 && armButton < buttons.limit()) {
               armPressed = buttons.get(armButton) == 1;
            }
         }

         boolean armClicked = armPressed && !lastArmPressed;
         lastArmPressed = armPressed;
         lastDebugState = new FpvControllerInput.DebugState(
            true,
            connectedControllers,
            jid,
            safeJoystickName(jid),
            "raw",
            "",
            false,
            false,
            armPressed,
            armClicked,
            "button " + FullfudClientConfig.CLIENT.fpvControllerArmButton.get(),
            pitch,
            roll,
            yaw,
            throttle
         );
         return new FpvControllerInput.State(true, pitch, roll, yaw, throttle, true, armClicked, false, false);
      }
   }

   private static float configuredDeadzone() {
      return (float)Mth.clamp((Double)FullfudClientConfig.CLIENT.fpvControllerDeadzone.get(), 0.0, 0.5);
   }

   private static String safeJoystickName(int jid) {
      String name = GLFW.glfwGetJoystickName(jid);
      return name == null ? "" : name;
   }

   private static float getAxis(FloatBuffer axes, int index) {
      if (axes != null && index >= 0 && index < axes.limit()) {
         float value = axes.get(index);
         return Float.isFinite(value) ? value : 0.0F;
      } else {
         return 0.0F;
      }
   }

   private static float invert(float value, boolean invert) {
      return invert ? -value : value;
   }

   private static float applyDeadzone(float value, float deadzone) {
      float abs = Math.abs(value);
      if (abs <= deadzone) {
         return 0.0F;
      } else {
         float scaled = (abs - deadzone) / (1.0F - deadzone);
         return Math.copySign(scaled, value);
      }
   }

   private static float axisToThrottle01(float axisMinus1To1) {
      return Mth.clamp((axisMinus1To1 + 1.0F) * 0.5F, 0.0F, 1.0F);
   }

   public record ConnectedController(int jid, String name, boolean gamepad, int axisCount, int buttonCount, String guid) {
   }

   public record DebugState(
      boolean inputEnabled,
      int connectedControllers,
      int joystickId,
      String joystickName,
      String mode,
      String calibrationControllerName,
      boolean calibrationReady,
      boolean calibrationMatches,
      boolean armPressed,
      boolean armClicked,
      String armBinding,
      float pitch,
      float roll,
      float yaw,
      float throttle
   ) {
   }

   public record RawJoystickState(int jid, String name, float[] axes, byte[] buttons, String guid) {
   }

   public record State(
      boolean present, float pitch, float roll, float yaw, float throttle, boolean hasThrottle, boolean armClicked, boolean armReleased, boolean armSwitch
   ) {
   }
}
