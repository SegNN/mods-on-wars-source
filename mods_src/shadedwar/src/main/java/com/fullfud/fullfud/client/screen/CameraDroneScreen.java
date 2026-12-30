package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.client.CameraDroneClient;
import com.fullfud.fullfud.client.CameraDroneHud;
import com.fullfud.fullfud.client.FpvClientHandler;
import com.fullfud.fullfud.client.input.FpvControllerInput;
import com.fullfud.fullfud.common.entity.CameraDroneControl;
import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.CameraDroneControlPacket;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.lazurite.lattice.api.point.ViewPoint;
import dev.lazurite.lattice.impl.ViewPointHelper;
import dev.lazurite.lattice.impl.api.player.InternalLatticeLocalPlayer;
import dev.lazurite.lattice.impl.client.LatticeClient;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class CameraDroneScreen extends Screen {
   private static final int HOLD_TICKS = 20;
   private static final float STICK_DEADBAND = 0.06F;
   public static volatile CameraDroneControl devSticks;
   private static final float GIMBAL_NOTCH_RATE = 0.3F;
   private static final float ZOOM_NOTCH = 1.5F;
   private static final float ZOOM_WHEEL_EASE = 0.35F;
   private static final float ZOOM_WHEEL_MAX = 8.0F;
   private final UUID droneId;
   private final CameraDroneHud hud = new CameraDroneHud();
   private Entity previousCamera;
   private CameraType previousCameraType;
   private boolean previousHideGui;
   private boolean cameraOverridden;
   private int pendingCommands;
   private int pendingZoomStep;
   private float pendingZoom;
   private int takeoffHold;
   private int homeHold;
   private boolean showHelp;
   private int helpHintTicks = 160;
   private boolean photoRequested;
   private long photoFlashUntil;
   private boolean released;
   private float gimbalNudge;
   private int gimbalNudgeTicks;
   private float zoomWheel;

   private CameraDroneScreen(UUID droneId) {
      super(Component.translatable("item.fullfud.camera_drone_controller"));
      this.droneId = droneId;
   }

   public static void open(UUID droneId) {
      Minecraft.getInstance().setScreen(new CameraDroneScreen(droneId));
   }

   protected void init() {
      if (this.minecraft != null && !this.cameraOverridden) {
         this.previousCamera = this.minecraft.getCameraEntity();
         this.previousCameraType = this.minecraft.options.getCameraType();
         this.previousHideGui = this.minecraft.options.hideGui;
         this.minecraft.options.hideGui = true;
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public CameraDroneEntity drone() {
      return this.resolveDrone();
   }

   private CameraDroneEntity resolveDrone() {
      if (this.minecraft != null && this.minecraft.level != null) {
         for (Entity entity : this.minecraft.level.entitiesForRendering()) {
            if (entity instanceof CameraDroneEntity drone && drone.getUUID().equals(this.droneId) && drone.isAlive()) {
               return drone;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public void tick() {
      if (this.minecraft != null && this.minecraft.player != null) {
         CameraDroneEntity drone = this.resolveDrone();
         if (drone != null) {
            this.attachCamera(drone);
            this.hud.tick(drone);
         }

         if (this.helpHintTicks > 0) {
            this.helpHintTicks--;
         }

         this.sendControl();
      }
   }

   private void sendControl() {
      long window = this.minecraft.getWindow().getWindow();
      float forward = axis(window, this.minecraft.options.keyUp, this.minecraft.options.keyDown);
      float right = axis(window, this.minecraft.options.keyRight, this.minecraft.options.keyLeft);
      float throttle = axis(window, this.minecraft.options.keyJump, this.minecraft.options.keyShift);
      float yaw = (down(window, 69) ? 1.0F : 0.0F) - (down(window, 81) ? 1.0F : 0.0F);
      float gimbal = (down(window, 82) ? 1.0F : 0.0F) - (down(window, 70) ? 1.0F : 0.0F);
      if (this.gimbalNudgeTicks > 0) {
         this.gimbalNudgeTicks--;
         gimbal = Mth.clamp(gimbal + this.gimbalNudge, -1.0F, 1.0F);
      }

      if (this.zoomWheel != 0.0F) {
         float left = Math.abs(this.zoomWheel);
         float spend = Math.copySign(Math.min(left, Mth.clamp(left * 0.35F, 0.1F, 1.0F)), this.zoomWheel);
         this.zoomWheel -= spend;
         this.pendingZoom = Mth.clamp(this.pendingZoom + spend, -1.0F, 1.0F);
      }

      FpvControllerInput.State stick = FpvControllerInput.poll(FpvClientHandler.getCalibration());
      if (stick.present()) {
         forward = combine(forward, -stick.pitch());
         right = combine(right, stick.roll());
         yaw = combine(yaw, stick.yaw());
         if (stick.hasThrottle()) {
            throttle = combine(throttle, stick.throttle() * 2.0F - 1.0F);
         }
      }

      CameraDroneControl dev = devSticks;
      if (dev != null) {
         forward = dev.forward();
         right = dev.right();
         throttle = dev.throttle();
         yaw = dev.yaw();
         gimbal = dev.gimbal();
         this.pendingCommands = this.pendingCommands | dev.commands();
         devSticks = dev.withoutOneShots();
      }

      this.takeoffHold = down(window, 84) ? this.takeoffHold + 1 : 0;
      if (this.takeoffHold == 20) {
         this.pendingCommands |= 1;
      }

      this.homeHold = down(window, 72) ? this.homeHold + 1 : 0;
      if (this.homeHold == 20) {
         this.pendingCommands |= 2;
      }

      CameraDroneControl control = new CameraDroneControl(forward, right, throttle, yaw, gimbal, this.pendingZoom, this.pendingZoomStep, this.pendingCommands);
      CameraDroneEntity drone = this.resolveDrone();
      int sequence = drone != null ? drone.nextControlSequence() : -1;
      FullfudNetwork.getChannel().sendToServer(new CameraDroneControlPacket(this.droneId, control, sequence));
      if (drone != null) {
         drone.predictControl(sequence, control);
         CameraDroneClient.predictZoom(drone, control);
      }

      this.pendingCommands = 0;
      this.pendingZoomStep = 0;
      this.pendingZoom = 0.0F;
   }

   private static float combine(float keys, float stick) {
      float s = Math.abs(stick) < 0.06F ? 0.0F : stick;
      return Mth.clamp(keys + s, -1.0F, 1.0F);
   }

   private static float axis(long window, KeyMapping positive, KeyMapping negative) {
      return (down(window, positive) ? 1.0F : 0.0F) - (down(window, negative) ? 1.0F : 0.0F);
   }

   private static boolean down(long window, KeyMapping mapping) {
      Key key = mapping.getKey();
      return key.getType() == Type.KEYSYM && InputConstants.isKeyDown(window, key.getValue());
   }

   private static boolean down(long window, int key) {
      return InputConstants.isKeyDown(window, key);
   }

   private void attachCamera(CameraDroneEntity drone) {
      if (this.minecraft.player instanceof InternalLatticeLocalPlayer lattice && lattice.getViewPointEntityId() != drone.getId()) {
         ViewPoint viewPoint = ViewPointHelper.resolveViewPoint(drone);
         if (viewPoint != null) {
            lattice.setViewPointEntityId(drone.getId());
            lattice.setViewPoint(viewPoint);
         }
      }

      if (this.minecraft.getCameraEntity() != drone) {
         this.minecraft.setCameraEntity(drone);
         this.minecraft.options.setCameraType(CameraType.FIRST_PERSON);
         this.cameraOverridden = true;
         this.minecraft.getSoundManager().updateSource(this.minecraft.gameRenderer.getMainCamera());
      }
   }

   private void restoreCamera() {
      if (this.minecraft != null) {
         if (this.cameraOverridden) {
            if (this.minecraft.player != null) {
               LatticeClient.resetViewPointToPlayer();
            } else if (this.previousCamera != null) {
               this.minecraft.setCameraEntity(this.previousCamera);
            }

            this.cameraOverridden = false;
         }

         if (this.previousCameraType != null) {
            this.minecraft.options.setCameraType(this.previousCameraType);
         }

         this.minecraft.options.hideGui = this.previousHideGui;
      }
   }

   public void removed() {
      if (!this.released) {
         this.released = true;
         FullfudNetwork.getChannel().sendToServer(new CameraDroneControlPacket(this.droneId, CameraDroneControl.NEUTRAL.withCommands(512), -1));
      }

      this.restoreCamera();
      super.removed();
   }

   public void renderBackground(GuiGraphics graphics) {
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      CameraDroneEntity drone = this.resolveDrone();
      if (this.photoRequested && drone != null && this.minecraft.getCameraEntity() == drone) {
         this.photoRequested = false;
         Screenshot.grab(
            this.minecraft.gameDirectory, this.minecraft.getMainRenderTarget(), message -> this.minecraft.execute(() -> this.minecraft.gui.getChat().addMessage(message))
         );
         this.photoFlashUntil = System.currentTimeMillis() + 120L;
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.8F, 0.4F));
      }

      if (drone != null && this.minecraft.getCameraEntity() == drone) {
         this.hud
            .render(
               graphics,
               this.font,
               this.width,
               this.height,
               new CameraDroneHud.Context(
                  drone,
                  this.minecraft.player,
                  this.minecraft.getFrameTime(),
                  this.showHelp,
                  this.takeoffHold / 20.0F,
                  this.homeHold / 20.0F,
                  this.photoFlashUntil,
                  this::command,
                  this::onClose,
                  () -> this.showHelp = !this.showHelp,
                  () -> this.photoRequested = true,
                  view -> this.pendingCommands = this.pendingCommands | CameraDroneControl.selectView(view)
               )
            );
         if (this.helpHintTicks > 0 && !this.showHelp) {
            Component hint = Component.translatable("hud.fullfud.camera_drone.help_hint");
            graphics.drawCenteredString(this.font, hint, this.width / 2, this.height - 80, -1056964609);
         }
      } else {
         graphics.fill(0, 0, this.width, this.height, -15855598);
         Component text = Component.translatable("hud.fullfud.camera_drone.connecting");
         graphics.drawCenteredString(this.font, text, this.width / 2, this.height / 2 - 4, -4933442);
      }
   }

   private void command(int command) {
      if (command == -1) {
         this.pendingZoomStep = 1;
      } else if (command == -2) {
         this.pendingZoomStep = -1;
      } else {
         this.pendingCommands |= command;
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0) {
         for (CameraDroneHud.Hotspot hotspot : this.hud.hotspots()) {
            if (hotspot.contains(mouseX, mouseY)) {
               hotspot.action().run();
               this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.6F, 0.25F));
               return true;
            }
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      if (Screen.hasControlDown()) {
         float direction = (float)Math.signum(delta);
         if (direction != Math.signum(this.gimbalNudge)) {
            this.gimbalNudgeTicks = 0;
         }

         this.gimbalNudge = direction * 0.3F;
         this.gimbalNudgeTicks = Math.min(this.gimbalNudgeTicks + 2, 12);
         return true;
      } else {
         this.zoomWheel = Mth.clamp(this.zoomWheel + (float)delta * 1.5F, -8.0F, 8.0F);
         return true;
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      switch (keyCode) {
         case 45:
         case 333:
            this.pendingZoomStep = -1;
            break;
         case 61:
         case 334:
            this.pendingZoomStep = 1;
            break;
         case 67:
            this.pendingCommands |= 8;
            break;
         case 71:
            this.pendingCommands |= 32;
            break;
         case 77:
            this.pendingCommands |= 4;
            break;
         case 80:
            this.pendingCommands |= 16;
            break;
         case 86:
            this.pendingCommands |= 128;
            break;
         case 88:
            this.pendingCommands |= 64;
            break;
         case 90:
            this.pendingCommands |= 256;
            break;
         case 257:
            this.photoRequested = true;
            break;
         case 290:
            this.showHelp = !this.showHelp;
            break;
         default:
            return super.keyPressed(keyCode, scanCode, modifiers);
      }

      return true;
   }
}
