package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.render.CameraDroneRenderer;
import com.fullfud.fullfud.client.sound.OpenALFilters;
import com.fullfud.fullfud.client.sound.SoundPropagation;
import com.fullfud.fullfud.common.entity.CameraDroneControl;
import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.common.entity.drone.CameraGimbal;
import com.fullfud.fullfud.common.entity.drone.CameraOptics;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.mixin.client.CameraAccessor;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.IEventBus;

@OnlyIn(Dist.CLIENT)
public final class CameraDroneClient {
   private static final double GIMBAL_FORWARD = 0.3375;
   private static final double GIMBAL_UP = 0.09375;
   private static final Map<UUID, CameraDroneClient.MotorSound> SOUNDS = new HashMap<>();
   private static double shownZoomO = 1.0;
   private static double shownZoom = 1.0;
   private static CameraOptics.View shownView = CameraOptics.View.WIDE;
   private static double mirrorLog = Double.NaN;
   private static int mirrorIdle;

   private CameraDroneClient() {
   }

   public static void registerClientEvents(IEventBus modEventBus) {
      modEventBus.addListener(CameraDroneClient::onRegisterRenderers);
   }

   public static void onClientSetup() {
      MinecraftForge.EVENT_BUS.addListener(CameraDroneClient::onCameraAngles);
      MinecraftForge.EVENT_BUS.addListener(CameraDroneClient::onFov);
      MinecraftForge.EVENT_BUS.addListener(CameraDroneClient::onRenderHand);
      MinecraftForge.EVENT_BUS.addListener(CameraDroneClient::onClientTick);
   }

   private static void onRegisterRenderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)FullfudRegistries.CAMERA_DRONE_ENTITY.get(), CameraDroneRenderer::new);
   }

   public static CameraDroneEntity viewedDrone() {
      return Minecraft.getInstance().getCameraEntity() instanceof CameraDroneEntity drone ? drone : null;
   }

   public static float cameraYaw(CameraDroneEntity drone, float partialTick) {
      return drone.getViewYRot(partialTick) + Mth.lerp(partialTick, drone.renderPanO, drone.getGimbalPan());
   }

   public static float cameraTilt(CameraDroneEntity drone, float partialTick) {
      return Mth.lerp(partialTick, drone.renderTiltO, drone.getGimbalTilt());
   }

   public static Vec3 cameraPosition(CameraDroneEntity drone, float partialTick) {
      Vec3 forward = Vec3.directionFromRotation(0.0F, drone.getViewYRot(partialTick));
      Vec3 base = drone.getPosition(partialTick);
      return base.add(forward.scale(0.3375)).add(0.0, 0.09375, 0.0);
   }

   public static double fieldOfView() {
      return CameraOptics.verticalFov(shownView, shownZoom());
   }

   public static double shownZoom() {
      return Math.exp(Mth.lerp(Minecraft.getInstance().getFrameTime(), Math.log(shownZoomO), Math.log(shownZoom)));
   }

   public static void predictZoom(CameraDroneEntity drone, CameraDroneControl control) {
      CameraOptics.View view = drone.getView();
      if (view != CameraOptics.View.WIDE && view == shownView && (control.zoomStep() != 0 || control.zoom() != 0.0F)) {
         double from = Double.isNaN(mirrorLog) ? Math.log(drone.viewZoom()) : mirrorLog;
         double zoom = control.zoomStep() != 0 ? CameraOptics.stepZoom(view, Math.exp(from), control.zoomStep()) : Math.exp(from + control.zoom() * 0.06);
         mirrorLog = Math.log(CameraOptics.clampZoom(view, zoom));
         mirrorIdle = 0;
      }
   }

   private static void onCameraAngles(ComputeCameraAngles event) {
      if (event.getCamera().getEntity() instanceof CameraDroneEntity drone) {
         float var4 = (float)event.getPartialTick();
         event.setYaw(cameraYaw(drone, var4));
         event.setPitch(-cameraTilt(drone, var4));
         event.setRoll(CameraGimbal.residualRoll(Mth.lerp(var4, drone.bodyRollO, drone.getBodyRoll())));
         Vec3 position = cameraPosition(drone, var4);
         ((CameraAccessor)event.getCamera()).fullfud$setPosition(position.x, position.y, position.z);
      }
   }

   private static void onFov(ComputeFov event) {
      if (event.getCamera().getEntity() instanceof CameraDroneEntity) {
         event.setFOV(fieldOfView());
      }
   }

   private static void onRenderHand(RenderHandEvent event) {
      if (viewedDrone() != null) {
         event.setCanceled(true);
      }
   }

   private static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         CameraDroneEntity viewed = viewedDrone();
         if (viewed == null) {
            mirrorLog = Double.NaN;
         } else {
            CameraOptics.View view = viewed.getView();
            if (view != shownView) {
               shownView = view;
               shownZoomO = shownZoom = viewed.viewZoom();
               mirrorLog = Double.NaN;
            } else {
               if (!Double.isNaN(mirrorLog) && ++mirrorIdle > 10) {
                  mirrorLog = Double.NaN;
               }

               double target = Double.isNaN(mirrorLog) ? Math.log(viewed.viewZoom()) : mirrorLog;
               shownZoomO = shownZoom;
               shownZoom = Math.exp(Mth.lerp(0.5, Math.log(shownZoom), target));
            }
         }

         if (minecraft.level == null) {
            SOUNDS.clear();
         } else {
            for (Entity entity : minecraft.level.entitiesForRendering()) {
               if (entity instanceof CameraDroneEntity drone && drone.rotorSpeed() > 0.05F && !SOUNDS.containsKey(drone.getUUID())) {
                  CameraDroneClient.MotorSound sound = new CameraDroneClient.MotorSound(drone);
                  SOUNDS.put(drone.getUUID(), sound);
                  minecraft.getSoundManager().play(sound);
               }
            }

            SOUNDS.values().removeIf(AbstractTickableSoundInstance::isStopped);
         }
      }
   }

   private static final class MotorSound extends AbstractTickableSoundInstance {
      private static final double REFERENCE_DISTANCE = 4.0;
      private static final double MAX_DISTANCE = 160.0;
      private static final double HF_DB_PER_BLOCK = 0.06;
      private final CameraDroneEntity drone;
      private final SoundPropagation.EmissionHistory history = new SoundPropagation.EmissionHistory(16, 2);
      private final double[] heard = new double[5];
      private double previousDelay = Double.NaN;
      private float doppler = 1.0F;
      private float gainHF = 1.0F;
      private float effort;

      private MotorSound(CameraDroneEntity drone) {
         super((SoundEvent)FullfudRegistries.CAMERA_DRONE_MOTOR_LOOP.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
         this.drone = drone;
         this.looping = true;
         this.delay = 0;
         this.volume = 0.0F;
         this.attenuation = Attenuation.NONE;
         this.x = drone.getX();
         this.y = drone.getY();
         this.z = drone.getZ();
      }

      public boolean canStartSilent() {
         return true;
      }

      public void tick() {
         if (!this.drone.isRemoved() && !(this.drone.rotorSpeed() <= 0.01F)) {
            float spool = this.drone.rotorSpeed();
            double tilt = Math.toRadians(Math.hypot(this.drone.getBodyPitch(), this.drone.getBodyRoll()));
            float wanted = (float)Mth.clamp(1.0 / Math.max(0.5, Math.cos(tilt)) - 1.0 + Math.max(0.0, this.drone.getDeltaMovement().y) * 2.5, 0.0, 1.0);
            this.effort = this.effort + (wanted - this.effort) * 0.12F;
            this.history.push(this.drone.getX(), this.drone.getY(), this.drone.getZ(), spool, this.effort);
            Minecraft minecraft = Minecraft.getInstance();
            Vec3 listener = minecraft.getCameraEntity() instanceof CameraDroneEntity && minecraft.player != null
               ? minecraft.player.getEyePosition()
               : minecraft.gameRenderer.getMainCamera().getPosition();
            double travel = SoundPropagation.travelDelayTicks(this.history, listener.x, listener.y, listener.z);
            this.history.sample(travel, this.heard);
            this.x = this.heard[0];
            this.y = this.heard[1];
            this.z = this.heard[2];
            float target = Double.isNaN(this.previousDelay) ? 1.0F : SoundPropagation.dopplerFactor(this.previousDelay, travel);
            this.previousDelay = travel;
            this.doppler = Mth.lerp(0.3F, this.doppler, target);
            double distance = listener.distanceTo(new Vec3(this.x, this.y, this.z));
            this.gainHF = Mth.lerp(0.2F, this.gainHF, SoundPropagation.airAbsorptionGainHF(distance, 0.06, 0.2F));
            float heardSpool = (float)this.heard[3];
            float heardLoad = (float)this.heard[4];
            float gain = SoundPropagation.distanceGain(distance, 4.0, 1.0, 160.0);
            this.volume = 0.7F * heardSpool * (0.9F + 0.25F * heardLoad) * gain;
            this.pitch = (0.6F + 0.4F * heardSpool + 0.14F * heardLoad) * this.doppler;
            if (OpenALFilters.isAvailable()) {
               OpenALFilters.applyFilterForInstance(this, 1.0F, this.gainHF);
            }
         } else {
            if (OpenALFilters.isAvailable()) {
               OpenALFilters.removeFilterForInstance(this);
            }

            this.stop();
         }
      }
   }
}
