package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.input.ControllerCalibration;
import com.fullfud.fullfud.client.input.FpvControllerInput;
import com.fullfud.fullfud.client.screen.ControllerCalibrationScreen;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.item.FpvControllerItem;
import com.fullfud.fullfud.common.item.FpvGogglesItem;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.FpvControlPacket;
import com.fullfud.fullfud.core.network.packet.FpvReleasePacket;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class FpvPilotInput {
   static final float KEYBOARD_THROTTLE_MAX = 0.65F;
   static float throttleDemand;
   static float throttleDisplayMax = 1.0F;
   static boolean escRequested;
   static UUID wornGogglesDroneId;
   private static double lastMouseX;
   private static double lastMouseY;
   static boolean mouseInitialized = false;
   private static boolean lastControllerPresent = false;
   private static int calibrationScanTick = 0;
   private static int lowBatteryAlarmTicks;

   private FpvPilotInput() {
   }

   static void tickControls(Minecraft minecraft, FpvDroneEntity drone) {
      ControllerCalibration controllerCalibration = FpvClientHandler.controllerCalibration;
      boolean canProcessInput = minecraft.screen == null;
      FpvControllerInput.State controllerState = canProcessInput
         ? FpvControllerInput.poll(controllerCalibration)
         : new FpvControllerInput.State(false, 0.0F, 0.0F, 0.0F, 0.0F, false, false, false, false);
      boolean controllerActive = isControllerInputActive(controllerState);
      double curX = minecraft.mouseHandler.xpos();
      double curY = minecraft.mouseHandler.ypos();
      if (!mouseInitialized) {
         lastMouseX = curX;
         lastMouseY = curY;
         mouseInitialized = true;
      }

      float mousePitchDelta = 0.0F;
      float mouseRollDelta = 0.0F;
      if (canProcessInput && (Boolean)FullfudClientConfig.CLIENT.fpvCameraMouseLookEnabled.get()) {
         double dx = curX - lastMouseX;
         double dy = curY - lastMouseY;
         float vanillaSensitivity = (float)((Double)minecraft.options.sensitivity().get()).doubleValue();
         float legacyMultiplier = (float)((Double)FullfudClientConfig.CLIENT.fpvCameraMouseSensitivity.get() / 0.015);
         float mouseScale = vanillaSensitivity * 0.007F * legacyMultiplier;
         mousePitchDelta = Mth.clamp((float)dy * mouseScale, -2.5F, 2.5F);
         mouseRollDelta = Mth.clamp((float)dx * mouseScale, -2.5F, 2.5F);
      }

      lastMouseX = curX;
      lastMouseY = curY;
      Vec3 velocity = drone.getDeltaMovement();
      FpvOsdOverlay.speedMs = velocity.length() * 20.0;
      Vec3 horiz = new Vec3(velocity.x, 0.0, velocity.z);
      FpvOsdOverlay.groundSpeedKmh = horiz.length() * 20.0 * 3.6;
      FpvOsdOverlay.distanceToPilot = Math.sqrt(drone.distanceToSqr(minecraft.player));
      float keyPitch = axis(minecraft.options.keyDown.isDown(), minecraft.options.keyUp.isDown());
      float keyYawFromMovement = axis(minecraft.options.keyRight.isDown(), minecraft.options.keyLeft.isDown());
      float pitchInput = keyPitch;
      float rollInput = 0.0F;
      float yawInput = Mth.clamp(keyYawFromMovement + axis(FpvClientHandler.FPV_YAW_LEFT.isDown(), FpvClientHandler.FPV_YAW_RIGHT.isDown()), -1.0F, 1.0F);
      boolean jumpDown = minecraft.options.keyJump.isDown();
      if (controllerActive) {
         if ((Boolean)FullfudClientConfig.CLIENT.fpvCameraControllerPriority.get()) {
            pitchInput = controllerState.pitch();
            rollInput = controllerState.roll();
            yawInput = controllerState.yaw();
            mousePitchDelta = 0.0F;
            mouseRollDelta = 0.0F;
         } else {
            pitchInput = Mth.clamp(keyPitch + controllerState.pitch(), -1.0F, 1.0F);
            rollInput = Mth.clamp(rollInput + controllerState.roll(), -1.0F, 1.0F);
            yawInput = Mth.clamp(yawInput + controllerState.yaw(), -1.0F, 1.0F);
         }
      }

      if (jumpDown) {
         throttleDemand = 0.65F;
         throttleDisplayMax = 0.65F;
      } else if (controllerActive && controllerState.hasThrottle()) {
         double slew = (Double)FullfudClientConfig.CLIENT.fpvControllerThrottleSlew.get();
         float a = (float)Mth.clamp(1.0 - slew, 0.0, 1.0);
         throttleDemand = Mth.lerp(a, throttleDemand, Mth.clamp(controllerState.throttle(), 0.0F, 1.0F));
         throttleDisplayMax = 1.0F;
      } else {
         throttleDemand = 0.0F;
         throttleDisplayMax = 0.65F;
      }

      byte armAction = 0;
      if (FpvClientHandler.FPV_ARM.consumeClick()) {
         armAction = (byte)(drone.isArmed() ? 2 : 1);
      }

      byte controllerArm = ControllerCalibration.armAction(controllerState, drone.isArmed());
      if (controllerArm != 0) {
         armAction = controllerArm;
      }

      if (FpvClientHandler.FPV_FIRE.consumeClick() && armAction == 0 && drone.isRpgLoaded()) {
         armAction = 3;
      }

      if (armAction == 1) {
         if (drone.armBlock(throttleDemand) == null) {
            drone.setArmed(true);
         }
      } else if (armAction == 2) {
         drone.setArmed(false);
      }

      tickLowBatteryAlarm(minecraft, drone);
      FpvControlPacket control = new FpvControlPacket(
         drone.getUUID(),
         pitchInput,
         rollInput,
         yawInput,
         controllerCalibration.getRcRate(0),
         controllerCalibration.getSuperRate(0),
         controllerCalibration.getExpo(0),
         controllerCalibration.getRcRate(1),
         controllerCalibration.getSuperRate(1),
         controllerCalibration.getExpo(1),
         controllerCalibration.getRcRate(2),
         controllerCalibration.getSuperRate(2),
         controllerCalibration.getExpo(2),
         mousePitchDelta,
         mouseRollDelta,
         throttleDemand,
         armAction,
         drone.nextControlSequence()
      );
      if (drone.isArmed() && !drone.isTurtle() && FpvClientHandler.isDroneControlledByLocalPlayer(minecraft, drone)) {
         drone.rotateClient(control);
      }

      FullfudNetwork.getChannel().sendToServer(control);
      if ((Boolean)FullfudClientConfig.CLIENT.fpvCameraReleaseOnPause.get() && minecraft.screen instanceof PauseScreen && !escRequested) {
         escRequested = true;
         FullfudNetwork.getChannel().sendToServer(new FpvReleasePacket(drone.getUUID()));
      } else if (!(minecraft.screen instanceof PauseScreen)) {
         escRequested = false;
      }
   }

   static void selectControllerOnGoggles(Minecraft minecraft) {
      ItemStack head = minecraft.player.getItemBySlot(EquipmentSlot.HEAD);
      UUID worn = head.getItem() instanceof FpvGogglesItem ? FpvGogglesItem.getLinked(head).orElse(null) : null;
      UUID previous = wornGogglesDroneId;
      wornGogglesDroneId = worn;
      if (worn != null && !worn.equals(previous) && !holdsControllerFor(minecraft.player.getOffhandItem(), worn)) {
         Inventory inventory = minecraft.player.getInventory();
         if (!holdsControllerFor(inventory.getSelected(), worn)) {
            for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
               if (holdsControllerFor(inventory.getItem(slot), worn)) {
                  inventory.selected = slot;
                  return;
               }
            }
         }
      }
   }

   private static boolean holdsControllerFor(ItemStack stack, UUID drone) {
      return stack.getItem() instanceof FpvControllerItem && FpvControllerItem.getLinked(stack).filter(drone::equals).isPresent();
   }

   static void suppressSpectatorHotbarKeys(Minecraft minecraft) {
      if (minecraft != null && minecraft.options != null) {
         for (int i = 0; i < 9; i++) {
            KeyMapping mapping = minecraft.options.keyHotbarSlots[i];
            if (mapping != null) {
               mapping.setDown(false);

               while (mapping.consumeClick()) {
               }
            }
         }
      }
   }

   static void handleCalibration(Minecraft minecraft) {
      if (minecraft != null && minecraft.player != null) {
         boolean scan = ++calibrationScanTick >= 20;
         if (scan) {
            calibrationScanTick = 0;
         }

         FpvControllerInput.RawJoystickState rawState = scan ? FpvControllerInput.snapshotRawState() : null;
         boolean controllerNow = scan ? rawState != null : lastControllerPresent;
         if (controllerNow
            && !lastControllerPresent
            && rawState != null
            && !FpvClientHandler.controllerCalibration.isReady()
            && !(minecraft.screen instanceof ControllerCalibrationScreen)) {
            openCalibrationScreen(minecraft);
         }

         lastControllerPresent = controllerNow;
         if (FpvClientHandler.FPV_CALIBRATE.consumeClick() && !(minecraft.screen instanceof ControllerCalibrationScreen)) {
            openCalibrationScreen(minecraft);
         }
      }
   }

   private static void openCalibrationScreen(Minecraft minecraft) {
      if (minecraft != null) {
         minecraft.setScreen(new ControllerCalibrationScreen(FpvClientHandler.controllerCalibration));
      }
   }

   private static boolean isControllerInputActive(FpvControllerInput.State state) {
      if (state != null && state.present()) {
         float axisThreshold = 0.03F;
         if (!(Math.abs(state.pitch()) > 0.03F) && !(Math.abs(state.roll()) > 0.03F) && !(Math.abs(state.yaw()) > 0.03F)) {
            if (state.hasThrottle()) {
               float throttleNeutral = expectedThrottleNeutral();
               float throttleDelta = Math.abs(Mth.clamp(state.throttle(), 0.0F, 1.0F) - throttleNeutral);
               if (throttleDelta > 0.03F) {
                  return true;
               }
            }

            return state.armClicked();
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private static float expectedThrottleNeutral() {
      return FullfudClientConfig.CLIENT.fpvControllerGamepadThrottleMode.get() == FullfudClientConfig.GamepadThrottleMode.RIGHT_TRIGGER ? 0.0F : 0.5F;
   }

   private static float axis(boolean positive, boolean negative) {
      float pos = positive ? 1.0F : 0.0F;
      float neg = negative ? 1.0F : 0.0F;
      return Mth.clamp(pos - neg, -1.0F, 1.0F);
   }

   private static void tickLowBatteryAlarm(Minecraft minecraft, FpvDroneEntity drone) {
      if (drone.isArmed() && !(drone.getBatteryCharge() >= 0.2F)) {
         if (lowBatteryAlarmTicks-- <= 0) {
            lowBatteryAlarmTicks = 20;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)FullfudRegistries.FPV_GOGGLES_ALARM.get(), 1.0F, 0.5F));
         }
      } else {
         lowBatteryAlarmTicks = 0;
      }
   }

   static void requestControlOnArm(Minecraft minecraft, FpvDroneEntity drone) {
      ControllerCalibration controllerCalibration = FpvClientHandler.controllerCalibration;
      boolean armPressed = FpvClientHandler.FPV_ARM.consumeClick();
      if (minecraft.screen == null && drone.holdsLinkedController(minecraft.player)) {
         FpvControllerInput.State state = FpvControllerInput.poll(controllerCalibration);
         if (armPressed || state.present() && state.armClicked()) {
            float throttle = minecraft.options.keyJump.isDown()
               ? 0.65F
               : (state.present() && state.hasThrottle() ? Mth.clamp(state.throttle(), 0.0F, 1.0F) : 0.0F);
            FullfudNetwork.getChannel()
               .sendToServer(
                  new FpvControlPacket(
                     drone.getUUID(),
                     0.0F,
                     0.0F,
                     0.0F,
                     controllerCalibration.getRcRate(0),
                     controllerCalibration.getSuperRate(0),
                     controllerCalibration.getExpo(0),
                     controllerCalibration.getRcRate(1),
                     controllerCalibration.getSuperRate(1),
                     controllerCalibration.getExpo(1),
                     controllerCalibration.getRcRate(2),
                     controllerCalibration.getSuperRate(2),
                     controllerCalibration.getExpo(2),
                     0.0F,
                     0.0F,
                     throttle,
                     (byte)1,
                     drone.nextControlSequence()
                  )
               );
         }
      }
   }
}
