package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.client.ShahedClientHandler;
import com.fullfud.fullfud.client.ShahedOsdHudRenderer;
import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.common.menu.ShahedMonitorMenu;
import com.fullfud.fullfud.core.DroneEntityIndex;
import com.fullfud.fullfud.core.Edition;
import com.fullfud.fullfud.core.ShahedLinkQuality;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.fullfud.fullfud.core.network.packet.DroneExplosionPacket;
import com.fullfud.fullfud.core.network.packet.ShahedStatusPacket;
import dev.lazurite.lattice.impl.client.LatticeClient;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class ShahedMonitorScreen extends AbstractContainerScreen<ShahedMonitorMenu> {
   private static final int HUD_MARGIN = 28;
   private final long osdStartMillis = System.currentTimeMillis();
   private boolean closingAfterDroneLoss;
   private boolean cameraReleaseRequested;
   private boolean jammerDisablesControls;
   private int controlTicker;
   private float cameraVibrationAmplitude;
   private Entity previousCamera;
   private boolean cameraOverridden;
   private boolean hudOverridden;
   private boolean previousHideGui;
   private boolean hasCameraFeed;
   private boolean ascendPressed;
   private boolean descendPressed;
   private boolean strafeLeftPressed;
   private boolean strafeRightPressed;
   private boolean increasePowerPressed;
   private boolean decreasePowerPressed;
   private boolean mouseInitialized;
   private double lastMouseX;
   private double lastMouseY;
   private boolean cursorModeOverridden;
   private int previousCursorMode = 212993;
   private final ShahedMonitorScreen.SmoothedStatus smoothedStatus = new ShahedMonitorScreen.SmoothedStatus();
   private CameraType previousCameraType;

   public ShahedMonitorScreen(ShahedMonitorMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.inventoryLabelX = Integer.MIN_VALUE;
      this.inventoryLabelY = Integer.MIN_VALUE;
   }

   protected void init() {
      super.init();
      this.imageWidth = this.width;
      this.imageHeight = this.height;
      if (this.minecraft != null) {
         this.previousCamera = this.minecraft.player;
         this.previousCameraType = this.minecraft.options.getCameraType();
         this.previousHideGui = this.minecraft.options.hideGui;
         this.minecraft.options.hideGui = true;
         this.hudOverridden = true;
      }

      this.cameraOverridden = false;
      this.hasCameraFeed = false;
      this.cameraVibrationAmplitude = 0.0F;
      this.jammerDisablesControls = false;
      this.captureControlCursor();
      this.resetMouseLookState();
      this.ensureCamera();
   }

   protected void containerTick() {
      super.containerTick();
      if (!this.closingAfterDroneLoss) {
         ShahedStatusPacket status = ShahedClientHandler.getLastStatus();
         boolean fresh = ShahedClientHandler.hasFreshStatus((Integer)FullfudClientConfig.CLIENT.shahedStatusFreshnessMs.get());
         if (status != null && fresh && !status.signalLost()) {
            this.ensureCamera();
            this.updateJammerOverlay();
            this.updateCameraVibration(status);
            int controlInterval = Math.max(1, (Integer)FullfudClientConfig.CLIENT.shahedMonitorControlIntervalTicks.get());
            if (++this.controlTicker >= controlInterval) {
               this.controlTicker = 0;
               this.sendControlInput();
            }
         } else {
            this.closeAfterDroneLoss();
         }
      }
   }

   public static void onDroneExplosion(DroneExplosionPacket packet) {
      if (packet.explosionType() == 2) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.screen instanceof ShahedMonitorScreen screen) {
            ShahedStatusPacket status = ShahedClientHandler.getLastStatus();
            if (status != null && status.droneId().equals(((ShahedMonitorMenu)screen.menu).getDroneId())) {
               double dx = status.x() - packet.x();
               double dy = status.y() - packet.y();
               double dz = status.z() - packet.z();
               if (dx * dx + dy * dy + dz * dz <= 64.0) {
                  screen.closeAfterDroneLoss();
               }
            }
         }
      }
   }

   public static void onDroneDestroyed(UUID droneId) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.screen instanceof ShahedMonitorScreen screen && droneId.equals(((ShahedMonitorMenu)screen.menu).getDroneId())) {
         screen.closeAfterDroneLoss();
      }
   }

   private void closeAfterDroneLoss() {
      if (!this.closingAfterDroneLoss) {
         this.closingAfterDroneLoss = true;
         this.restoreCamera();
         if (this.minecraft != null && this.minecraft.screen == this) {
            if (this.minecraft.player != null) {
               this.minecraft.player.closeContainer();
            } else {
               this.minecraft.setScreen(null);
            }
         }
      }
   }

   private void updateCameraVibration(ShahedStatusPacket status) {
      if (!(Boolean)FullfudClientConfig.CLIENT.shahedMonitorCameraShakeEnabled.get()) {
         this.cameraVibrationAmplitude = 0.0F;
         ShahedClientHandler.clearMonitorCameraVibration();
      } else if (this.minecraft != null && this.minecraft.cameraEntity instanceof ShahedDroneEntity drone) {
         float var7 = Mth.clamp(status.thrust(), 0.0F, 1.0F);
         float engineShakeScale = (float)((Double)FullfudClientConfig.CLIENT.shahedMonitorEngineShakeScale.get()).doubleValue();
         float motorFactor = drone instanceof Shahed238DroneEntity ? 0.65F : 1.0F;
         float target = 0.08F * engineShakeScale * motorFactor * var7 * var7;
         this.cameraVibrationAmplitude = this.cameraVibrationAmplitude + (target - this.cameraVibrationAmplitude) * 0.18F;
         ShahedClientHandler.setMonitorCameraVibration(this.cameraVibrationAmplitude);
      } else {
         this.cameraVibrationAmplitude = 0.0F;
         ShahedClientHandler.clearMonitorCameraVibration();
      }
   }

   public void removed() {
      super.removed();
      this.resetKeyStates();
      this.resetMouseLookState();
      this.restoreControlCursor();
      ShahedClientHandler.clearMonitorCameraVibration();
      this.requestCameraRelease();
      this.restoreCamera();
      ShahedClientHandler.releaseMonitorVideoShader();
   }

   public void onClose() {
      super.onClose();
      ShahedClientHandler.clearMonitorCameraVibration();
      this.requestCameraRelease();
      this.restoreCamera();
      this.resetKeyStates();
      this.resetMouseLookState();
      this.restoreControlCursor();
      ShahedClientHandler.releaseMonitorVideoShader();
   }

   protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
      this.drawFullPanel(graphics);
   }

   public void renderBackground(GuiGraphics graphics) {
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      this.drawStatusOverlay(graphics);
   }

   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
   }

   private void drawFullPanel(GuiGraphics graphics) {
      int monitorX = 0;
      int monitorY = 0;
      int monitorWidth = this.width;
      int monitorHeight = this.height;
      graphics.fill(0, 0, 0 + monitorWidth, 0 + monitorHeight, 0);
      ShahedStatusPacket status = ShahedClientHandler.getLastStatus();
      boolean liveSignal = this.hasLiveFeed(status);
      if (!liveSignal) {
         graphics.drawString(this.font, Component.translatable("screen.fullfud.monitor.no_signal"), 28, 28, -43691, false);
      }
   }

   public float videoNoiseStrength() {
      ShahedStatusPacket status = ShahedClientHandler.getLastStatus();
      if (status != null && this.minecraft != null && this.minecraft.player != null) {
         double dx = status.x() - this.minecraft.player.getX();
         double dy = status.y() - this.minecraft.player.getY();
         double dz = status.z() - this.minecraft.player.getZ();
         double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
         float noise = Math.max(status.noiseLevel(), this.computeNoiseOpacityByDistance(distance));
         return Mth.clamp(noise, 0.0F, 1.0F);
      } else {
         return 0.0F;
      }
   }

   private float computeNoiseOpacityByDistance(double distance) {
      if (distance <= 0.0) {
         return 0.0F;
      } else {
         double maxDistance = Math.max(1.0, (Double)FullfudClientConfig.CLIENT.shahedMonitorNoiseMaxDistance.get());
         double maxOpacity = Mth.clamp((Double)FullfudClientConfig.CLIENT.shahedMonitorNoiseMaxOpacity.get(), 0.0, 1.0);
         return (float)(ShahedLinkQuality.distanceDegradation(distance, maxDistance) * maxOpacity);
      }
   }

   private void updateJammerOverlay() {
      ShahedStatusPacket status = ShahedClientHandler.getLastStatus();
      this.jammerDisablesControls = status != null && status.noiseLevel() >= 0.999F;
   }

   private void drawStatusOverlay(GuiGraphics graphics) {
      ShahedStatusPacket status = ShahedClientHandler.getLastStatus();
      if (this.hasLiveFeed(status) && this.minecraft != null && this.minecraft.player != null) {
         ShahedMonitorScreen.SmoothedStatusSnapshot smoothed = this.smoothedStatus.sample(status);
         double dx = smoothed.x() - this.minecraft.player.getX();
         double dz = smoothed.z() - this.minecraft.player.getZ();
         double operatorDistance = Math.hypot(dx, dz);
         ShahedDroneEntity drone = this.resolveDrone();
         String craft = drone == null
            ? Edition.name("SHAHED", "CORVID")
            : (drone instanceof Shahed238DroneEntity ? Edition.name("SH-238", "CV-38") : Edition.name("SH-136", "CV-36"));
         ShahedOsdHudRenderer.render(
            graphics,
            this.width,
            this.height,
            status,
            new Vec3(smoothed.x(), smoothed.y(), smoothed.z()),
            smoothed.yaw(),
            operatorDistance,
            (System.currentTimeMillis() - this.osdStartMillis) / 1000L,
            craft,
            (Boolean)FullfudClientConfig.CLIENT.shahedMonitorReticleEnabled.get()
         );
      }
   }

   private void requestCameraRelease() {
      if (!this.cameraReleaseRequested && this.minecraft != null && ((ShahedMonitorMenu)this.menu).getDroneId() != null) {
         this.cameraReleaseRequested = true;
         ShahedClientHandler.sendControlPacket(((ShahedMonitorMenu)this.menu).getDroneId(), 0.0F, 0.0F, 0.0F, Float.NEGATIVE_INFINITY, 0.0F, 0.0F);
      }
   }

   private void sendControlInput() {
      ShahedStatusPacket st = ShahedClientHandler.getLastStatus();
      if (this.hasLiveFeed(st) && (st == null || !st.signalLost())) {
         if (this.minecraft != null && ((ShahedMonitorMenu)this.menu).getDroneId() != null && this.minecraft.player != null) {
            double dx = st.x() - this.minecraft.player.getX();
            double dy = st.y() - this.minecraft.player.getY();
            double dz = st.z() - this.minecraft.player.getZ();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double controlMaxDistance = Math.max(1.0, (Double)FullfudClientConfig.CLIENT.shahedMonitorControlMaxDistance.get());
            if (ShahedLinkQuality.isSignalLost(distance, controlMaxDistance)) {
               float vertical = -1.0F;
               float strafe = 0.0F;
               float thrustDelta = 0.0F;
               this.resetMouseLookState();
               ShahedClientHandler.sendControlPacket(((ShahedMonitorMenu)this.menu).getDroneId(), 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F);
            } else if (this.jammerDisablesControls) {
               this.resetMouseLookState();
            } else {
               float pitchInput = boolValue(this.ascendPressed) - boolValue(this.descendPressed);
               float strafe = boolValue(this.strafeRightPressed) - boolValue(this.strafeLeftPressed);
               ShahedMonitorScreen.MouseLookDelta mouseLookDelta = this.sampleMouseLookDelta();
               float thrustDelta = 0.0F;
               float thrustDeltaStep = (float)Mth.clamp((Double)FullfudClientConfig.CLIENT.shahedMonitorThrustDeltaStep.get(), 0.0, 1.0);
               if (this.increasePowerPressed) {
                  thrustDelta += thrustDeltaStep;
               }

               if (this.decreasePowerPressed) {
                  thrustDelta -= thrustDeltaStep;
               }

               ShahedClientHandler.sendControlPacket(
                  ((ShahedMonitorMenu)this.menu).getDroneId(), pitchInput, strafe, 0.0F, thrustDelta, mouseLookDelta.pitch(), mouseLookDelta.roll()
               );
            }
         }
      }
   }

   private static float boolValue(boolean down) {
      return down ? 1.0F : 0.0F;
   }

   private ShahedMonitorScreen.MouseLookDelta sampleMouseLookDelta() {
      if (this.minecraft != null && (Boolean)FullfudClientConfig.CLIENT.fpvCameraMouseLookEnabled.get()) {
         double currentX = this.minecraft.mouseHandler.xpos();
         double currentY = this.minecraft.mouseHandler.ypos();
         if (!this.mouseInitialized) {
            this.mouseInitialized = true;
            this.lastMouseX = currentX;
            this.lastMouseY = currentY;
            return ShahedMonitorScreen.MouseLookDelta.ZERO;
         } else {
            float vanillaSensitivity = (float)((Double)this.minecraft.options.sensitivity().get()).doubleValue();
            float legacyMultiplier = (float)((Double)FullfudClientConfig.CLIENT.fpvCameraMouseSensitivity.get() / 0.015);
            float mouseScale = vanillaSensitivity * 0.007F * legacyMultiplier;
            float mousePitchDelta = (float)(currentY - this.lastMouseY) * mouseScale;
            float mouseRollDelta = (float)(currentX - this.lastMouseX) * mouseScale;
            this.lastMouseX = currentX;
            this.lastMouseY = currentY;
            return new ShahedMonitorScreen.MouseLookDelta(mousePitchDelta, mouseRollDelta);
         }
      } else {
         this.resetMouseLookState();
         return ShahedMonitorScreen.MouseLookDelta.ZERO;
      }
   }

   private void resetMouseLookState() {
      this.mouseInitialized = false;
      this.lastMouseX = 0.0;
      this.lastMouseY = 0.0;
   }

   private void captureControlCursor() {
      if (this.minecraft != null) {
         long window = this.minecraft.getWindow().getWindow();
         this.previousCursorMode = GLFW.glfwGetInputMode(window, 208897);
         GLFW.glfwSetInputMode(window, 208897, 212995);
         double centerX = this.minecraft.getWindow().getWidth() * 0.5;
         double centerY = this.minecraft.getWindow().getHeight() * 0.5;
         GLFW.glfwSetCursorPos(window, centerX, centerY);
         this.cursorModeOverridden = true;
      }
   }

   private void restoreControlCursor() {
      if (this.cursorModeOverridden && this.minecraft != null) {
         GLFW.glfwSetInputMode(this.minecraft.getWindow().getWindow(), 208897, this.previousCursorMode);
         this.cursorModeOverridden = false;
      }
   }

   private void ensureCamera() {
      if (!this.closingAfterDroneLoss) {
         if (this.minecraft != null && this.minecraft.level != null) {
            ShahedDroneEntity drone = this.resolveDrone();
            if (drone != null) {
               if (!this.cameraOverridden) {
                  if (this.previousCamera == null) {
                     this.previousCamera = this.minecraft.player;
                  }

                  if (this.previousCameraType == null) {
                     this.previousCameraType = this.minecraft.options.getCameraType();
                  }
               }

               this.minecraft.setCameraEntity(drone);
               this.minecraft.options.setCameraType(CameraType.FIRST_PERSON);
               this.refreshSoundListener();
               this.cameraOverridden = true;
               this.hasCameraFeed = true;
            } else {
               this.hasCameraFeed = false;
               this.restoreCamera();
            }
         } else {
            this.hasCameraFeed = false;
         }
      }
   }

   private void restoreCamera() {
      if (this.minecraft != null) {
         Entity fallback = (Entity)(this.minecraft.player != null ? this.minecraft.player : this.previousCamera);
         if (this.cameraOverridden && fallback != null) {
            if (fallback == this.minecraft.player) {
               LatticeClient.resetViewPointToPlayer();
            } else {
               this.minecraft.setCameraEntity(fallback);
            }

            this.refreshSoundListener();
         }

         if (this.previousCameraType != null) {
            this.minecraft.options.setCameraType(this.previousCameraType);
         }

         if (this.hudOverridden) {
            this.minecraft.options.hideGui = this.previousHideGui;
            this.hudOverridden = false;
         }
      }

      this.cameraOverridden = false;
      this.previousCamera = null;
      this.previousCameraType = null;
   }

   private void refreshSoundListener() {
      if (this.minecraft != null) {
         try {
            this.minecraft.getSoundManager().updateSource(this.minecraft.gameRenderer.getMainCamera());
         } catch (Throwable var3) {
         }

         try {
            this.minecraft.getSoundManager().resume();
         } catch (Throwable var2) {
         }
      }
   }

   private ShahedDroneEntity resolveDrone() {
      if (this.minecraft != null && this.minecraft.level != null) {
         if (((ShahedMonitorMenu)this.menu).getDroneEntityId() > 0
            && this.minecraft.level.getEntity(((ShahedMonitorMenu)this.menu).getDroneEntityId()) instanceof ShahedDroneEntity drone
            && !drone.isRemoved()
            && drone.isAlive()
            && drone.getUUID().equals(((ShahedMonitorMenu)this.menu).getDroneId())) {
            return drone;
         } else if (((ShahedMonitorMenu)this.menu).getDroneId() == null) {
            return null;
         } else {
            ShahedDroneEntity drone = DroneEntityIndex.shahed(this.minecraft.level, ((ShahedMonitorMenu)this.menu).getDroneId());
            return drone != null && !drone.isRemoved() && drone.isAlive() ? drone : null;
         }
      } else {
         return null;
      }
   }

   private boolean hasLiveFeed(ShahedStatusPacket status) {
      return this.hasCameraFeed && ShahedClientHandler.hasFreshStatus((Integer)FullfudClientConfig.CLIENT.shahedStatusFreshnessMs.get()) && status != null;
   }

   private void resetKeyStates() {
      this.ascendPressed = false;
      this.descendPressed = false;
      this.strafeLeftPressed = false;
      this.strafeRightPressed = false;
      this.increasePowerPressed = false;
      this.decreasePowerPressed = false;
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.minecraft != null && this.minecraft.options.keyTogglePerspective.matches(keyCode, scanCode)) {
         return true;
      } else {
         return this.handleKeyChange(keyCode, scanCode, true) ? true : super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
      return this.handleKeyChange(keyCode, scanCode, false) ? true : super.keyReleased(keyCode, scanCode, modifiers);
   }

   private boolean handleKeyChange(int keyCode, int scanCode, boolean pressed) {
      if (this.minecraft == null) {
         return false;
      } else {
         Options options = this.minecraft.options;
         if (matches(options.keyUp, keyCode, scanCode)) {
            this.ascendPressed = pressed;
            return true;
         } else if (matches(options.keyDown, keyCode, scanCode)) {
            this.descendPressed = pressed;
            return true;
         } else if (matches(options.keyLeft, keyCode, scanCode)) {
            this.strafeLeftPressed = pressed;
            return true;
         } else if (matches(options.keyRight, keyCode, scanCode)) {
            this.strafeRightPressed = pressed;
            return true;
         } else if (matches(ShahedClientHandler.getPowerUpKey(), keyCode, scanCode)) {
            this.increasePowerPressed = pressed;
            return true;
         } else if (matches(ShahedClientHandler.getPowerDownKey(), keyCode, scanCode)) {
            this.decreasePowerPressed = pressed;
            return true;
         } else {
            return false;
         }
      }
   }

   private static boolean matches(KeyMapping mapping, int keyCode, int scanCode) {
      return mapping.matches(keyCode, scanCode);
   }

   private record MouseLookDelta(float pitch, float roll) {
      private static final ShahedMonitorScreen.MouseLookDelta ZERO = new ShahedMonitorScreen.MouseLookDelta(0.0F, 0.0F);
   }

   private static final class SmoothedStatus {
      private static final double MIN_DURATION_SEC = 0.05;
      private static final double EPSILON = 1.0E-4;
      private ShahedMonitorScreen.SmoothedStatus.Sample previous;
      private ShahedMonitorScreen.SmoothedStatus.Sample current;
      private long currentStartTimeNs;
      private double currentDurationSec = 0.05;

      ShahedMonitorScreen.SmoothedStatusSnapshot sample(ShahedStatusPacket packet) {
         if (packet == null) {
            return this.fallbackSnapshot();
         } else {
            long now = System.nanoTime();
            if (this.current == null) {
               this.current = ShahedMonitorScreen.SmoothedStatus.Sample.from(packet, Vec3.ZERO);
               this.previous = this.current;
               this.currentStartTimeNs = now;
               return this.current.snapshot();
            } else {
               if (this.hasNewData(packet)) {
                  double elapsedSec = Math.max(0.001, (now - this.currentStartTimeNs) / 1.0E9);
                  Vec3 velocity = computeVelocity(this.current.pos, new Vec3(packet.x(), packet.y(), packet.z()), elapsedSec);
                  this.previous = this.current;
                  this.current = ShahedMonitorScreen.SmoothedStatus.Sample.from(packet, velocity);
                  this.currentDurationSec = Math.max(0.05, elapsedSec);
                  this.currentStartTimeNs = now;
               }

               double elapsed = Math.max(0.0, (now - this.currentStartTimeNs) / 1.0E9);
               double t = this.currentDurationSec <= 0.0 ? 1.0 : Mth.clamp(elapsed / this.currentDurationSec, 0.0, 1.0);
               Vec3 interpolatedPos = hermite(
                  this.previous.pos,
                  this.current.pos,
                  this.previous.velocity.scale(this.currentDurationSec),
                  this.current.velocity.scale(this.currentDurationSec),
                  t
               );
               float yaw = lerpAngle(this.previous.yaw, this.current.yaw, t);
               float pitch = lerpAngle(this.previous.pitch, this.current.pitch, t);
               return new ShahedMonitorScreen.SmoothedStatusSnapshot(interpolatedPos.x, interpolatedPos.y, interpolatedPos.z, yaw, pitch);
            }
         }
      }

      private boolean hasNewData(ShahedStatusPacket packet) {
         return Math.abs(packet.x() - this.current.pos.x) > 1.0E-4
            || Math.abs(packet.y() - this.current.pos.y) > 1.0E-4
            || Math.abs(packet.z() - this.current.pos.z) > 1.0E-4
            || Math.abs(Mth.wrapDegrees(packet.yaw() - this.current.yaw)) > 0.01F
            || Math.abs(Mth.wrapDegrees(packet.pitch() - this.current.pitch)) > 0.01F;
      }

      private static Vec3 computeVelocity(Vec3 from, Vec3 to, double durationSec) {
         return durationSec <= 0.001 ? Vec3.ZERO : to.subtract(from).scale(1.0 / durationSec);
      }

      private static Vec3 hermite(Vec3 p0, Vec3 p1, Vec3 m0, Vec3 m1, double t) {
         double tt = t * t;
         double ttt = tt * t;
         double h00 = 2.0 * ttt - 3.0 * tt + 1.0;
         double h10 = ttt - 2.0 * tt + t;
         double h01 = -2.0 * ttt + 3.0 * tt;
         double h11 = ttt - tt;
         return new Vec3(
            h00 * p0.x + h10 * m0.x + h01 * p1.x + h11 * m1.x,
            h00 * p0.y + h10 * m0.y + h01 * p1.y + h11 * m1.y,
            h00 * p0.z + h10 * m0.z + h01 * p1.z + h11 * m1.z
         );
      }

      private static float lerpAngle(float from, float to, double t) {
         float delta = Mth.wrapDegrees(to - from);
         return (float)(from + delta * t);
      }

      private ShahedMonitorScreen.SmoothedStatusSnapshot fallbackSnapshot() {
         ShahedMonitorScreen.SmoothedStatus.Sample sample = this.current != null ? this.current : this.previous;
         return sample == null ? ShahedMonitorScreen.SmoothedStatusSnapshot.ZERO : sample.snapshot();
      }

      private record Sample(Vec3 pos, float yaw, float pitch, Vec3 velocity) {
         static ShahedMonitorScreen.SmoothedStatus.Sample from(ShahedStatusPacket packet, Vec3 velocity) {
            return new ShahedMonitorScreen.SmoothedStatus.Sample(new Vec3(packet.x(), packet.y(), packet.z()), packet.yaw(), packet.pitch(), velocity);
         }

         ShahedMonitorScreen.SmoothedStatusSnapshot snapshot() {
            return new ShahedMonitorScreen.SmoothedStatusSnapshot(this.pos.x, this.pos.y, this.pos.z, this.yaw, this.pitch);
         }
      }
   }

   private record SmoothedStatusSnapshot(double x, double y, double z, float yaw, float pitch) {
      static final ShahedMonitorScreen.SmoothedStatusSnapshot ZERO = new ShahedMonitorScreen.SmoothedStatusSnapshot(0.0, 0.0, 0.0, 0.0F, 0.0F);
   }
}
