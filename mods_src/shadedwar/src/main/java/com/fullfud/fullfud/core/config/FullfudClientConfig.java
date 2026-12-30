package com.fullfud.fullfud.core.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class FullfudClientConfig {
   public static final ForgeConfigSpec SPEC;
   public static final FullfudClientConfig.Client CLIENT;

   private FullfudClientConfig() {
   }

   static {
      Builder builder = new Builder();
      CLIENT = new FullfudClientConfig.Client(builder);
      SPEC = builder.build();
   }

   public static final class Client {
      public final BooleanValue fpvControllerEnabled;
      public final BooleanValue fpvControllerPreferGamepadMapping;
      public final IntValue fpvControllerJoystickId;
      public final DoubleValue fpvControllerDeadzone;
      public final DoubleValue fpvControllerThrottleSlew;
      public final EnumValue<FullfudClientConfig.GamepadThrottleMode> fpvControllerGamepadThrottleMode;
      public final IntValue fpvControllerRawRollAxis;
      public final IntValue fpvControllerRawPitchAxis;
      public final IntValue fpvControllerRawYawAxis;
      public final IntValue fpvControllerRawThrottleAxis;
      public final BooleanValue fpvControllerInvertRoll;
      public final BooleanValue fpvControllerInvertPitch;
      public final BooleanValue fpvControllerInvertYaw;
      public final BooleanValue fpvControllerInvertThrottle;
      public final IntValue fpvControllerArmButton;
      public final BooleanValue fpvCameraForceFirstPerson;
      public final BooleanValue fpvCameraForceFov;
      public final IntValue fpvCameraFov;
      public final DoubleValue fpvCameraMouseSensitivity;
      public final BooleanValue fpvCameraMouseLookEnabled;
      public final BooleanValue fpvCameraControllerPriority;
      public final BooleanValue fpvCameraReleaseOnPause;
      public final BooleanValue fpvSuppressSpectatorHotbarKeys;
      public final BooleanValue fpvPostShaderEnabled;
      public final DoubleValue fpvPostShaderTimeScale;
      public final BooleanValue fpvHudEnabled;
      public final BooleanValue fpvHideVanillaHud;
      public final BooleanValue fpvHideHand;
      public final IntValue fpvRenderDistanceCap;
      public final BooleanValue vfxEnabled;
      public final EnumValue<FullfudClientConfig.VfxQuality> vfxQuality;
      public final EnumValue<FullfudClientConfig.VfxLightingMode> vfxLightingMode;
      public final BooleanValue vfxCustomLightingEnabled;
      public final BooleanValue vfxVolumetricEnabled;
      public final BooleanValue vfxShadowsEnabled;
      public final BooleanValue vfxBloomEnabled;
      public final BooleanValue vfxExplosionFlashEnabled;
      public final DoubleValue vfxExplosionFlashStrength;
      public final DoubleValue vfxExplosionLightingStrength;
      public final IntValue vfxMaxLights;
      public final DoubleValue vfxAmbientStrength;
      public final IntValue vfxTrailLifetimeTicks;
      public final BooleanValue fpvUseLocalEntityAudio;
      public final BooleanValue fpvPilotHearsFromBody;
      public final DoubleValue fpvSoundMaxDistance;
      public final IntValue shahedRenderDistanceCap;
      public final BooleanValue shahedGhostRenderEnabled;
      public final DoubleValue shahedGhostRenderRange;
      public final IntValue shahedGhostTimeoutTicks;
      public final BooleanValue shahedGhostRenderFullBright;
      public final BooleanValue shahedUseLocalEntityAudio;
      public final DoubleValue shahedLocalAudioActiveThreshold;
      public final DoubleValue shahedSoundMaxDistance;
      public final IntValue shahedStatusFreshnessMs;
      public final IntValue shahedMonitorControlIntervalTicks;
      public final DoubleValue shahedMonitorControlMaxDistance;
      public final DoubleValue shahedMonitorNoiseMaxDistance;
      public final DoubleValue shahedMonitorNoiseMaxOpacity;
      public final DoubleValue shahedMonitorThrustDeltaStep;
      public final BooleanValue shahedMonitorCameraShakeEnabled;
      public final DoubleValue shahedMonitorEngineShakeScale;
      public final BooleanValue shahedMonitorPreviewEnabled;
      public final BooleanValue shahedMonitorReticleEnabled;
      public final BooleanValue droneAudioRemoteEnabled;
      public final BooleanValue droneAudioMuteRemoteFpvWhenLoaded;
      public final BooleanValue droneAudioMuteRemoteShahedWhenLoaded;
      public final DoubleValue droneAudioRemoteVolumeScale;
      public final IntValue droneAudioLoopTimeoutTicks;
      public final DoubleValue droneAudioLoopVolumeLerp;
      public final DoubleValue droneAudioLoopPitchLerp;
      public final DoubleValue droneAudioStopVolumeEpsilon;
      public final BooleanValue blastAudioSpeedOfSound;
      public final BooleanValue blastAudioDirectional;
      public final BooleanValue blastAudioConcussion;
      public final DoubleValue blastAudioRingingVolume;
      public final DoubleValue blastAudioLoudestReport;
      public final BooleanValue blastStunMuffle;
      public final BooleanValue blastStunVisual;
      public final BooleanValue blastStunCamera;

      private Client(Builder builder) {
         builder.push("fpv");
         builder.push("controller");
         this.fpvControllerEnabled = builder.comment("Enable joystick/gamepad input for FPV drone control. Keep disabled if you use only keyboard and mouse.")
            .define("enabled", false);
         this.fpvControllerPreferGamepadMapping = builder.comment(
               "If the device is recognized as a GLFW 'gamepad', use standard gamepad mapping; otherwise use raw joystick axes mapping."
            )
            .define("preferGamepadMapping", true);
         this.fpvControllerJoystickId = builder.comment("GLFW joystick id (0..15). Use -1 for auto-detect.").defineInRange("joystickId", -1, -1, 15);
         this.fpvControllerDeadzone = builder.comment("Deadzone for pitch/roll/yaw (0..0.5).").defineInRange("deadzone", 0.05, 0.0, 0.5);
         this.fpvControllerThrottleSlew = builder.comment("Throttle smoothing per tick (0 = instant, 1 = very slow).")
            .defineInRange("throttleSlew", 0.25, 0.0, 1.0);
         this.fpvControllerGamepadThrottleMode = builder.comment(
               "Gamepad throttle source. LEFT_STICK_Y mimics FPV Mode 2; RIGHT_TRIGGER mimics common game controls."
            )
            .defineEnum("gamepadThrottleMode", FullfudClientConfig.GamepadThrottleMode.RIGHT_TRIGGER);
         builder.pop();
         builder.push("rawMapping");
         this.fpvControllerRawRollAxis = builder.comment("Raw joystick axis index for roll.").defineInRange("rollAxis", 0, 0, 31);
         this.fpvControllerRawPitchAxis = builder.comment("Raw joystick axis index for pitch.").defineInRange("pitchAxis", 1, 0, 31);
         this.fpvControllerRawYawAxis = builder.comment("Raw joystick axis index for yaw.").defineInRange("yawAxis", 3, 0, 31);
         this.fpvControllerRawThrottleAxis = builder.comment("Raw joystick axis index for throttle.").defineInRange("throttleAxis", 2, 0, 31);
         this.fpvControllerInvertRoll = builder.comment("Invert roll axis.").define("invertRoll", false);
         this.fpvControllerInvertPitch = builder.comment("Invert pitch axis (typical when pushing stick up gives negative values).")
            .define("invertPitch", true);
         this.fpvControllerInvertYaw = builder.comment("Invert yaw axis (to match default keyboard mapping where positive yaw means 'left').")
            .define("invertYaw", true);
         this.fpvControllerInvertThrottle = builder.comment("Invert throttle axis before mapping [-1..1] -> [0..1].").define("invertThrottle", true);
         this.fpvControllerArmButton = builder.comment("Raw joystick button index used for arm/disarm toggle.").defineInRange("armButton", 0, 0, 63);
         builder.pop();
         builder.push("camera");
         this.fpvCameraForceFirstPerson = builder.comment("Force first person camera while controlling FPV drone.").define("forceFirstPerson", true);
         this.fpvCameraForceFov = builder.comment("Force custom FOV while controlling FPV drone.").define("forceFov", true);
         this.fpvCameraFov = builder.comment("FPV camera FOV when forceFov is enabled.").defineInRange("fov", 110, 30, 170);
         this.fpvCameraMouseSensitivity = builder.comment("Mouse sensitivity multiplier for FPV pitch and roll control.")
            .defineInRange("mouseSensitivity", 0.015, 0.001, 0.1);
         this.fpvCameraMouseLookEnabled = builder.comment("Enable mouse look input while controlling FPV drone.").define("mouseLookEnabled", true);
         this.fpvCameraControllerPriority = builder.comment("When controller is present, controller pitch/roll/yaw override keyboard and mouse.")
            .define("controllerPriority", true);
         this.fpvCameraReleaseOnPause = builder.comment("Send release packet when pause menu is opened.").define("releaseOnPause", true);
         this.fpvSuppressSpectatorHotbarKeys = builder.comment("Suppress hotbar keys while camera is attached to FPV drone.")
            .define("suppressSpectatorHotbarKeys", true);
         this.fpvPostShaderEnabled = builder.comment("Enable FPV post processing shader effects.").define("postShaderEnabled", true);
         this.fpvPostShaderTimeScale = builder.comment("FPV receiver animation speed: 0.02 is real time, 0 freezes interference.")
            .defineInRange("postShaderTimeScale", 0.02, 0.0, 1.0);
         this.fpvHudEnabled = builder.comment("Draw custom FPV HUD overlay.").define("hudEnabled", true);
         this.fpvHideVanillaHud = builder.comment("Hide vanilla HUD while controlling FPV drone.").define("hideVanillaHud", true);
         this.fpvHideHand = builder.comment("Hide hand rendering while controlling FPV drone.").define("hideHand", true);
         builder.pop();
         builder.push("render");
         this.fpvRenderDistanceCap = builder.comment("Additional FPV render distance cap in blocks when frustum fallback is used.")
            .defineInRange("renderDistanceCap", 256, 64, 10000);
         builder.pop();
         builder.push("audio");
         this.fpvUseLocalEntityAudio = builder.comment("Use local FPV entity audio with Doppler, low-pass filtering, and interior sound while controlling.")
            .define("useLocalEntityAudio", true);
         this.fpvPilotHearsFromBody = builder.comment(
               "While flying through the goggles, hear the world (and your own drone) from where you stand, not from the drone's camera."
            )
            .define("pilotHearsFromBody", true);
         this.fpvSoundMaxDistance = builder.comment("Maximum distance in blocks at which local FPV engine sound can be heard. Set to 0 for no limit.")
            .defineInRange("soundMaxDistance", 250.0, 0.0, 5000.0);
         builder.pop();
         builder.pop();
         builder.push("vfx");
         this.vfxEnabled = builder.comment("Enable the mod-owned FP-5/common VFX renderer and custom lighting pipeline.").define("enabled", true);
         this.vfxQuality = builder.comment("VFX quality profile. AUTO reduces light and trail work on low FPS clients.")
            .defineEnum("quality", FullfudClientConfig.VfxQuality.AUTO);
         this.vfxLightingMode = builder.comment(
               "Strength of the Forge-only custom HDR contribution over the already-rendered vanilla scene. CUSTOM_REPLACE is a calibrated full contribution, not a framebuffer replacement."
            )
            .defineEnum("lightingMode", FullfudClientConfig.VfxLightingMode.CUSTOM_REPLACE);
         this.vfxCustomLightingEnabled = builder.comment("Apply the custom floating point light field to visible scene surfaces.")
            .define("customLightingEnabled", true);
         this.vfxVolumetricEnabled = builder.comment("Render local engine and explosion light volumes.").define("volumetricEnabled", true);
         this.vfxShadowsEnabled = builder.comment("Render soft local contact shadows for VFX lights.").define("shadowsEnabled", true);
         this.vfxBloomEnabled = builder.comment("Enable the mod-owned emissive/bloom contribution.").define("bloomEnabled", true);
         this.vfxExplosionFlashEnabled = builder.comment("Brief camera overexposure on visible explosions; independent of the shader pack.")
            .define("explosionFlashEnabled", true);
         this.vfxExplosionFlashStrength = builder.comment("Camera flash strength. Does not change world illumination or explosion damage.")
            .defineInRange("explosionFlashStrength", 1.0, 0.0, 1.0);
         this.vfxExplosionLightingStrength = builder.comment("World-space explosion illumination strength; independent of camera glare and look direction.")
            .defineInRange("explosionLightingStrength", 3.0, 0.0, 8.0);
         this.vfxMaxLights = builder.comment("Maximum active custom lights uploaded to the VFX shader.").defineInRange("maxLights", 8, 1, 8);
         this.vfxAmbientStrength = builder.comment("Custom ambient contribution for the scene lighting pass.").defineInRange("ambientStrength", 0.7, 0.0, 2.0);
         this.vfxTrailLifetimeTicks = builder.comment("Maximum lifetime of a persistent FP-5 trail in client ticks.")
            .defineInRange("trailLifetimeTicks", 600, 60, 1200);
         builder.pop();
         builder.push("shahed");
         builder.push("render");
         this.shahedRenderDistanceCap = builder.comment("Additional Shahed render distance cap in blocks when frustum fallback is used.")
            .defineInRange("renderDistanceCap", 2000, 64, 10000);
         this.shahedGhostRenderEnabled = builder.comment("Enable client side Shahed ghost rendering outside normal entity tracking.")
            .define("ghostRenderEnabled", true);
         this.shahedGhostRenderRange = builder.comment("Maximum distance in blocks to draw Shahed ghost render.")
            .defineInRange("ghostRenderRange", 10000.0, 128.0, 20000.0);
         this.shahedGhostTimeoutTicks = builder.comment("How long to keep ghost state without updates.").defineInRange("ghostTimeoutTicks", 60, 1, 1200);
         this.shahedGhostRenderFullBright = builder.comment("Render Shahed ghost with full brightness.").define("ghostRenderFullBright", true);
         builder.pop();
         builder.push("audio");
         this.shahedUseLocalEntityAudio = builder.comment("Use local Shahed entity audio system on client. Disable to use only remote audio packets.")
            .define("useLocalEntityAudio", true);
         this.shahedLocalAudioActiveThreshold = builder.comment("Local Shahed engine activity threshold.")
            .defineInRange("localAudioActiveThreshold", 0.02, 0.0, 1.0);
         this.shahedSoundMaxDistance = builder.comment("Maximum distance in blocks at which local Shahed engine sound can be heard. Set to 0 for no limit.")
            .defineInRange("soundMaxDistance", 1000.0, 0.0, 5000.0);
         builder.pop();
         builder.push("monitor");
         this.shahedStatusFreshnessMs = builder.comment("How long status packets are considered fresh in Shahed monitor UI.")
            .defineInRange("statusFreshnessMs", 2000, 100, 30000);
         this.shahedMonitorControlIntervalTicks = builder.comment("Interval in ticks between Shahed monitor control packets.")
            .defineInRange("controlIntervalTicks", 1, 1, 20);
         this.shahedMonitorControlMaxDistance = builder.comment(
               "Maximum control distance from operator to Shahed in blocks; server radio range is 10000 blocks, inclusive."
            )
            .defineInRange("controlMaxDistance", 10000.0, 128.0, 20000.0);
         this.shahedMonitorNoiseMaxDistance = builder.comment("Distance in blocks at which digital video distance degradation reaches maximum.")
            .defineInRange("noiseMaxDistance", 10000.0, 128.0, 20000.0);
         this.shahedMonitorNoiseMaxOpacity = builder.comment(
               "Maximum additional digital degradation from the client distance model; server link quality and jamming also apply."
            )
            .defineInRange("noiseMaxOpacity", 1.0, 0.0, 1.0);
         this.shahedMonitorThrustDeltaStep = builder.comment("Thrust delta step applied each control tick.").defineInRange("thrustDeltaStep", 0.02, 0.0, 1.0);
         this.shahedMonitorCameraShakeEnabled = builder.comment("Enable subtle engine vibration in the Shahed monitor camera.")
            .define("cameraShakeEnabled", true);
         this.shahedMonitorEngineShakeScale = builder.comment("Engine shake multiplier.").defineInRange("engineShakeScale", 1.2, 0.0, 10.0);
         this.shahedMonitorPreviewEnabled = builder.comment("Draw mini drone preview in monitor overlay.").define("previewEnabled", true);
         this.shahedMonitorReticleEnabled = builder.comment("Draw center reticle in monitor overlay.").define("reticleEnabled", true);
         builder.pop();
         builder.pop();
         builder.push("droneAudio");
         this.droneAudioRemoteEnabled = builder.comment("Enable remote drone audio packets.").define("remoteEnabled", true);
         this.droneAudioMuteRemoteFpvWhenLoaded = builder.comment("Mute remote FPV audio when the FPV entity is locally loaded to avoid duplicates.")
            .define("muteRemoteFpvWhenLoaded", true);
         this.droneAudioMuteRemoteShahedWhenLoaded = builder.comment("Mute remote Shahed audio when the Shahed entity is locally loaded.")
            .define("muteRemoteShahedWhenLoaded", true);
         this.droneAudioRemoteVolumeScale = builder.comment("Volume scale multiplier for remote drone audio packets.")
            .defineInRange("remoteVolumeScale", 1.0, 0.0, 4.0);
         this.droneAudioLoopTimeoutTicks = builder.comment("Ticks after last remote loop update before sound stops.")
            .defineInRange("loopTimeoutTicks", 40, 1, 600);
         this.droneAudioLoopVolumeLerp = builder.comment("Smoothing factor for remote loop volume.").defineInRange("loopVolumeLerp", 0.35, 0.0, 1.0);
         this.droneAudioLoopPitchLerp = builder.comment("Smoothing factor for remote loop pitch.").defineInRange("loopPitchLerp", 0.25, 0.0, 1.0);
         this.droneAudioStopVolumeEpsilon = builder.comment("Stop remote loop when volume is below epsilon and target is zero.")
            .defineInRange("stopVolumeEpsilon", 0.001, 0.0, 1.0);
         builder.pop();
         builder.push("blastAudio");
         this.blastAudioSpeedOfSound = builder.comment("Explosion sound reaches the listener at the speed of sound (343 blocks/s) instead of instantly.")
            .define("speedOfSound", true);
         this.blastAudioDirectional = builder.comment(
               "Position explosion sounds in stereo/HRTF so the ear facing the blast hears it louder, with distance falloff and air absorption."
            )
            .define("directional", true);
         this.blastAudioConcussion = builder.comment(
               "A blast close to the player deafens the world for a few seconds and leaves a fading ringing, louder in the ear facing the blast."
            )
            .define("concussion", true);
         this.blastAudioRingingVolume = builder.comment("Volume of the concussion ear ringing.").defineInRange("ringingVolume", 0.6, 0.0, 1.0);
         this.blastAudioLoudestReport = builder.comment("How loud a close blast report may play, as a multiple of the normal ceiling (1 = vanilla ceiling).")
            .defineInRange("loudestReport", 2.2, 1.0, 3.0);
         this.blastStunMuffle = builder.comment("A concussion muffles the world (high frequencies come back last), not only lowers its volume.")
            .define("concussionMuffle", true);
         this.blastStunVisual = builder.comment("A strong concussion narrows and blurs the view, doubles the image and whites out the screen for a moment.")
            .define("concussionVisual", true);
         this.blastStunCamera = builder.comment("The blast wave jolts the head and punches the field of view.").define("concussionCamera", true);
         builder.pop();
      }
   }

   public static enum GamepadThrottleMode {
      LEFT_STICK_Y,
      RIGHT_TRIGGER;
   }

   public static enum VfxLightingMode {
      CUSTOM_REPLACE,
      CUSTOM_PLUS,
      CUSTOM_ONLY;
   }

   public static enum VfxQuality {
      AUTO,
      LOW,
      MEDIUM,
      HIGH,
      ULTRA;
   }
}
