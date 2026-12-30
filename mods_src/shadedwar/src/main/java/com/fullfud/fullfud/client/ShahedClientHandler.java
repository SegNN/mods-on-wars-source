package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.particle.RotatingSmokeEmitter;
import com.fullfud.fullfud.client.particle.Shahed136ClientVfx;
import com.fullfud.fullfud.client.particle.Shahed238ClientVfx;
import com.fullfud.fullfud.client.particle.ShahedDamageVfx;
import com.fullfud.fullfud.client.render.DistantModelRendering;
import com.fullfud.fullfud.client.render.Fp5FlamingoRenderer;
import com.fullfud.fullfud.client.render.Fp5LauncherRenderer;
import com.fullfud.fullfud.client.render.RebEmitterRenderer;
import com.fullfud.fullfud.client.render.Shahed238DroneRenderer;
import com.fullfud.fullfud.client.render.ShahedDroneRenderer;
import com.fullfud.fullfud.client.render.ShahedLauncherRenderer;
import com.fullfud.fullfud.client.screen.Fp5MonitorScreen;
import com.fullfud.fullfud.client.screen.ShahedMonitorScreen;
import com.fullfud.fullfud.client.sound.DroneSoundEffects;
import com.fullfud.fullfud.client.sound.Shahed238EngineLoopSoundInstance;
import com.fullfud.fullfud.client.sound.ShahedDiveLoopSoundInstance;
import com.fullfud.fullfud.client.sound.ShahedEngineLoopSoundInstance;
import com.fullfud.fullfud.client.vfx.LongRangeVisibility;
import com.fullfud.fullfud.client.vfx.ReusableVfxBuffer;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.common.entity.ClientFlightSmoothing;
import com.fullfud.fullfud.common.entity.RebEmitterEntity;
import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.common.item.MonitorItem;
import com.fullfud.fullfud.core.DroneEntityIndex;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.ShahedControlPacket;
import com.fullfud.fullfud.core.network.packet.ShahedGhostUpdatePacket;
import com.fullfud.fullfud.core.network.packet.ShahedLinkPacket;
import com.fullfud.fullfud.core.network.packet.ShahedStatusPacket;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent.AtEntity;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@OnlyIn(Dist.CLIENT)
public final class ShahedClientHandler {
   private static final KeyMapping POWER_UP = new KeyMapping("key.fullfud.power_up", Type.KEYSYM, 82, "key.categories.fullfud");
   private static final KeyMapping POWER_DOWN = new KeyMapping("key.fullfud.power_down", Type.KEYSYM, 70, "key.categories.fullfud");
   private static ShahedStatusPacket lastStatus;
   private static long lastStatusTimestamp;
   private static final Map<UUID, ShahedClientHandler.EngineAudioController> ENGINE_AUDIO = new HashMap<>();
   private static final Map<UUID, ShahedClientHandler.GhostState> GHOST_STATES = new HashMap<>();
   private static final Map<UUID, ShahedDroneEntity> GHOST_ENTITIES = new HashMap<>();
   private static final Map<UUID, Vec3> GHOST_NOZZLE_ANCHORS = new HashMap<>();
   private static final BufferBuilder REB_OVERLAY_BUFFER = new BufferBuilder(256);
   private static final byte BROKEN_WING_FLAGS = 6;
   private static boolean localPlayerStateCaptured;
   private static boolean localPlayerSilent;
   private static final long CAMERA_VIBRATION_EPOCH_NANOS = System.nanoTime();
   private static final long LINK_NOTICE_DURATION_MS = 3500L;
   private static long linkNoticeUntilMs;
   private static float monitorCameraVibration;
   private static Method cameraSetPositionMethod;

   private ShahedClientHandler() {
   }

   public static void registerClientEvents(IEventBus modEventBus) {
      modEventBus.addListener(ShahedClientHandler::onRegisterRenderers);
      modEventBus.addListener(ShahedClientHandler::onRegisterKeyMappings);
   }

   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         MenuScreens.register((MenuType)FullfudRegistries.SHAHED_MONITOR_MENU.get(), ShahedMonitorScreen::new);
         MenuScreens.register((MenuType)FullfudRegistries.FP5_MONITOR_MENU.get(), Fp5MonitorScreen::new);
         MinecraftForge.EVENT_BUS.addListener(ShahedClientHandler::onClientTick);
         MinecraftForge.EVENT_BUS.addListener(ShahedClientHandler::onRenderLevelStage);
         MinecraftForge.EVENT_BUS.addListener(ShahedClientHandler::onRenderGui);
         MinecraftForge.EVENT_BUS.addListener(DigitalVideoPostProcessor::render);
         MinecraftForge.EVENT_BUS.addListener(ShahedClientHandler::onComputeCameraAngles);
         MinecraftForge.EVENT_BUS.addListener(ShahedClientHandler::onRenderHand);
         MinecraftForge.EVENT_BUS.addListener(ShahedClientHandler::onPlayLevelSoundAtEntity);
         MinecraftForge.EVENT_BUS.addListener(ShahedClientHandler::onRenderGuiOverlayPre);
      });
   }

   public static void onRegisterRenderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)FullfudRegistries.SHAHED_ENTITY.get(), ShahedDroneRenderer::new);
      event.registerEntityRenderer((EntityType)FullfudRegistries.SHAHED_238_ENTITY.get(), Shahed238DroneRenderer::new);
      event.registerEntityRenderer((EntityType)FullfudRegistries.SHAHED_LAUNCHER_ENTITY.get(), ShahedLauncherRenderer::new);
      event.registerEntityRenderer((EntityType)FullfudRegistries.FP5_FLAMINGO_ENTITY.get(), Fp5FlamingoRenderer::new);
      event.registerEntityRenderer((EntityType)FullfudRegistries.GERAN_5_ENTITY.get(), Fp5FlamingoRenderer::new);
      event.registerEntityRenderer((EntityType)FullfudRegistries.FP5_LAUNCHER_ENTITY.get(), Fp5LauncherRenderer::new);
      event.registerEntityRenderer((EntityType)FullfudRegistries.REB_EMITTER_ENTITY.get(), RebEmitterRenderer::new);
   }

   public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
      event.register(POWER_UP);
      event.register(POWER_DOWN);
   }

   public static void handleStatusPacket(ShahedStatusPacket packet) {
      lastStatus = packet;
      lastStatusTimestamp = System.currentTimeMillis();
   }

   public static void handleGhostPacket(ShahedGhostUpdatePacket packet) {
      if (packet != null && packet.droneId() != null) {
         if (packet.removed()) {
            ShahedMonitorScreen.onDroneDestroyed(packet.droneId());
            GHOST_STATES.remove(packet.droneId());
            GHOST_ENTITIES.remove(packet.droneId());
            GHOST_NOZZLE_ANCHORS.remove(packet.droneId());
            Shahed238ClientVfx.forget(packet.droneId());
            Shahed136ClientVfx.forget(packet.droneId());
         } else if (!(Boolean)FullfudClientConfig.CLIENT.shahedGhostRenderEnabled.get()) {
            GHOST_STATES.remove(packet.droneId());
            GHOST_ENTITIES.remove(packet.droneId());
         } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null) {
               long nowTick = minecraft.level.getGameTime();
               GHOST_STATES.compute(packet.droneId(), (droneId, existing) -> {
                  if (existing == null) {
                     return ShahedClientHandler.GhostState.create(packet, nowTick);
                  } else {
                     existing.update(packet, nowTick);
                     return (ShahedClientHandler.GhostState)existing;
                  }
               });
            }
         }
      }
   }

   public static void onExplosion(double x, double y, double z, double radius) {
      double rSq = (radius + 12.0) * (radius + 12.0);
      GHOST_STATES.entrySet().removeIf(entry -> {
         ShahedClientHandler.GhostState state = entry.getValue();
         double dx = state.renderX - x;
         double dy = state.renderY - y;
         double dz = state.renderZ - z;
         return dx * dx + dy * dy + dz * dz <= rSq;
      });
      GHOST_ENTITIES.keySet().removeIf(id -> !GHOST_STATES.containsKey(id));
      GHOST_NOZZLE_ANCHORS.keySet().removeIf(id -> !GHOST_STATES.containsKey(id));
   }

   public static void handleLinkPacket(ShahedLinkPacket packet) {
      if (packet != null && packet.droneId() != null) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.player != null) {
            if (packet.linked()) {
               linkMonitorClientSide(minecraft.player, packet.droneId());
               linkNoticeUntilMs = System.currentTimeMillis() + 3500L;
            } else {
               unlinkMonitorsClientSide(minecraft.player, packet.droneId());
               linkNoticeUntilMs = 0L;
            }
         }
      }
   }

   public static ShahedStatusPacket getLastStatus() {
      return lastStatus;
   }

   public static void releaseMonitorVideoShader() {
      DigitalVideoPostProcessor.close();
   }

   public static KeyMapping getPowerUpKey() {
      return POWER_UP;
   }

   public static KeyMapping getPowerDownKey() {
      return POWER_DOWN;
   }

   public static boolean hasFreshStatus(int timeoutMs) {
      return lastStatus == null ? false : System.currentTimeMillis() - lastStatusTimestamp <= timeoutMs;
   }

   public static void sendControlPacket(
      UUID droneId, float forward, float strafe, float vertical, float thrustDelta, float mousePitchDelta, float mouseRollDelta
   ) {
      if (droneId != null) {
         FullfudNetwork.getChannel().sendToServer(new ShahedControlPacket(droneId, forward, strafe, vertical, thrustDelta, mousePitchDelta, mouseRollDelta));
      }
   }

   public static void setMonitorCameraVibration(float amplitude) {
      monitorCameraVibration = Mth.clamp(amplitude, 0.0F, 0.25F);
   }

   public static void clearMonitorCameraVibration() {
      monitorCameraVibration = 0.0F;
   }

   private static void onComputeCameraAngles(ComputeCameraAngles event) {
      if (event.getCamera().getEntity() instanceof ShahedDroneEntity drone) {
         float partialTick = (float)event.getPartialTick();
         float yaw = Mth.rotLerp(partialTick, drone.yRotO, drone.getYRot());
         float pitch = drone.getVisualPitch(partialTick);
         float roll = drone.getVisualRoll(partialTick);
         Vec3 bodyPosition = new Vec3(
            Mth.lerp(partialTick, drone.xo, drone.getX()),
            Mth.lerp(partialTick, drone.yo, drone.getY()),
            Mth.lerp(partialTick, drone.zo, drone.getZ())
         );
         setCameraPosition(event.getCamera(), ShahedCameraMount.position(bodyPosition, yaw, pitch, roll));
         double t = (System.nanoTime() - CAMERA_VIBRATION_EPOCH_NANOS) * 1.0E-9;
         float vibration = monitorCameraVibration;
         float pitchVibration = (float)(vibration * (Math.sin(t * 2.0 * Math.PI * 3.7) + 0.28 * Math.sin(t * 2.0 * Math.PI * 6.1 + 0.8)));
         float yawVibration = (float)(vibration * 0.55 * Math.sin(t * 2.0 * Math.PI * 3.2 + 1.3));
         event.setYaw(Mth.wrapDegrees(yaw + yawVibration));
         event.setPitch(pitch + pitchVibration);
         event.setRoll(roll);
      }
   }

   private static void setCameraPosition(Camera camera, Vec3 position) {
      try {
         if (cameraSetPositionMethod == null) {
            cameraSetPositionMethod = Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
            cameraSetPositionMethod.setAccessible(true);
         }

         cameraSetPositionMethod.invoke(camera, position.x, position.y, position.z);
      } catch (RuntimeException | ReflectiveOperationException var3) {
      }
   }

   private static void onRenderGuiOverlayPre(Pre event) {
      if (event.getOverlay() != null && "vignette".equals(event.getOverlay().id().getPath())) {
         event.setCanceled(true);
      }
   }

   private static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null) {
            if (!(minecraft.screen instanceof ShahedMonitorScreen)) {
               clearMonitorCameraVibration();
            }

            if (minecraft.level != null && !minecraft.isPaused()) {
               if (isOwnerShahedSessionActive(minecraft)) {
                  stabilizeLocalPlayer(minecraft.player);
               } else {
                  restoreLocalPlayerState();
               }

               if (!(Boolean)FullfudClientConfig.CLIENT.droneAudioRemoteEnabled.get() && (Boolean)FullfudClientConfig.CLIENT.shahedUseLocalEntityAudio.get()) {
                  ENGINE_AUDIO.values().forEach(controller -> controller.seen = false);

                  for (Entity entity : DroneEntityIndex.shaheds(minecraft.level)) {
                     if (entity instanceof ShahedDroneEntity drone) {
                        ENGINE_AUDIO.computeIfAbsent(drone.getUUID(), id -> new ShahedClientHandler.EngineAudioController(drone)).updateFromEntity();
                     }
                  }

                  ENGINE_AUDIO.entrySet().removeIf(entry -> entry.getValue().shouldRemove());
                  updateGhostState(minecraft);
               } else {
                  ENGINE_AUDIO.values().forEach(ShahedClientHandler.EngineAudioController::stop);
                  ENGINE_AUDIO.clear();
                  updateGhostState(minecraft);
               }
            } else {
               restoreLocalPlayerState();
               ENGINE_AUDIO.values().forEach(ShahedClientHandler.EngineAudioController::stop);
               ENGINE_AUDIO.clear();
               if (minecraft.level == null) {
                  clearGhostState();
               }
            }
         }
      }
   }

   private static void clearGhostState() {
      GHOST_STATES.clear();
      GHOST_ENTITIES.clear();
      GHOST_NOZZLE_ANCHORS.clear();
   }

   private static void updateGhostState(Minecraft minecraft) {
      if (!(Boolean)FullfudClientConfig.CLIENT.shahedGhostRenderEnabled.get()) {
         clearGhostState();
      } else {
         GHOST_STATES.values().forEach(ShahedClientHandler.GhostState::tickClient);
         cleanupGhostState(minecraft);
      }
   }

   private static void cleanupGhostState(Minecraft minecraft) {
      if (minecraft != null && minecraft.level != null) {
         long nowTick = minecraft.level.getGameTime();
         int ttlTicks = (Integer)FullfudClientConfig.CLIENT.shahedGhostTimeoutTicks.get();
         GHOST_STATES.entrySet().removeIf(entry -> nowTick - entry.getValue().lastUpdateTick > ttlTicks);
         GHOST_ENTITIES.entrySet()
            .removeIf(entry -> !GHOST_STATES.containsKey(entry.getKey()) || entry.getValue() == null || entry.getValue().level() != minecraft.level);
         GHOST_NOZZLE_ANCHORS.keySet().removeIf(key -> !GHOST_STATES.containsKey(key));
      } else {
         clearGhostState();
      }
   }

   private static void renderGhostShaheds(RenderLevelStageEvent event, Minecraft minecraft) {
      if ((Boolean)FullfudClientConfig.CLIENT.shahedGhostRenderEnabled.get()) {
         if (minecraft != null && minecraft.level != null && minecraft.player != null && !GHOST_STATES.isEmpty()) {
            double ghostRenderRange = (Double)FullfudClientConfig.CLIENT.shahedGhostRenderRange.get();
            if (!(ghostRenderRange <= 0.0)) {
               double maxRangeSqr = ghostRenderRange * ghostRenderRange;
               Vec3 cameraPos = event.getCamera().getPosition();
               LongRangeVisibility visibility = VfxRenderPipeline.isShaderShadowPass()
                  ? null
                  : new LongRangeVisibility(
                     event.getPoseStack().last().pose(), event.getProjectionMatrix(), cameraPos.x, cameraPos.y, cameraPos.z
                  );
               float partialTick = event.getPartialTick();
               BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
               Set<UUID> loadedShaheds = new HashSet<>();

               for (Entity entity : DroneEntityIndex.shaheds(minecraft.level)) {
                  if (entity instanceof ShahedDroneEntity drone) {
                     loadedShaheds.add(drone.getUUID());
                     ShahedClientHandler.GhostState knownGhost = GHOST_STATES.get(drone.getUUID());
                     if (knownGhost != null) {
                        knownGhost.damageFlags = (byte)(drone.getDamageFlags() | knownGhost.damageFlags & 6);
                     }
                  }
               }

               boolean renderedAny = false;

               for (Entry<UUID, ShahedClientHandler.GhostState> entry : GHOST_STATES.entrySet()) {
                  UUID droneId = entry.getKey();
                  ShahedClientHandler.GhostState state = entry.getValue();
                  if (!loadedShaheds.contains(droneId)) {
                     double x = state.x(partialTick);
                     double y = state.y(partialTick);
                     double z = state.z(partialTick);
                     float yaw = state.yaw(partialTick);
                     float pitch = state.pitch(partialTick);
                     float roll = state.roll(partialTick);
                     float thrust = state.thrust(partialTick);
                     double dx = x - cameraPos.x;
                     double dy = y - cameraPos.y;
                     double dz = z - cameraPos.z;
                     double distSq = dx * dx + dy * dy + dz * dz;
                     if (!(distSq > maxRangeSqr) && (visibility == null || visibility.visible(x, y, z, 8.0))) {
                        ShahedDroneEntity ghost = getOrCreateGhostEntity(minecraft, droneId);
                        ghost.applyClientGhostState(
                           x,
                           y,
                           z,
                           state.velocityX(partialTick),
                           state.velocityY(partialTick),
                           state.velocityZ(partialTick),
                           yaw,
                           pitch,
                           roll,
                           thrust,
                           state.colorId,
                           state.onLauncher,
                           state.damageFlags
                        );
                        int ghostLight = resolveGhostRenderLight(minecraft, x, y, z);
                        DistantModelRendering.renderPicture(event, ghost, dx, dy, dz, state.onLauncher ? 0.0F : 3.0F, bufferSource, ghostLight);
                        renderedAny = true;
                     }
                  }
               }

               if (renderedAny) {
                  bufferSource.endBatch();
               }
            }
         }
      }
   }

   private static void renderGhostShahedParticles(RenderLevelStageEvent event, Minecraft minecraft, Set<UUID> processedIds) {
      if (minecraft != null && minecraft.level != null && !GHOST_STATES.isEmpty()) {
         float partialTick = event.getPartialTick();

         for (Entry<UUID, ShahedClientHandler.GhostState> entry : GHOST_STATES.entrySet()) {
            UUID droneId = entry.getKey();
            if (processedIds == null || !processedIds.contains(droneId)) {
               ShahedClientHandler.GhostState state = entry.getValue();
               if (!state.onLauncher && state.damageFlags != 0) {
                  ShahedDroneEntity ghost = getOrCreateGhostEntity(minecraft, droneId);
                  ghost.applyClientGhostState(
                     state.x(partialTick),
                     state.y(partialTick),
                     state.z(partialTick),
                     state.velocityX(partialTick),
                     state.velocityY(partialTick),
                     state.velocityZ(partialTick),
                     state.yaw(partialTick),
                     state.pitch(partialTick),
                     state.roll(partialTick),
                     state.thrust(partialTick),
                     state.colorId,
                     state.onLauncher,
                     state.damageFlags
                  );
                  ShahedDamageVfx.emit(
                     ghost,
                     new RotatingSmokeEmitter.Pose(
                        new Vec3(state.x(partialTick), state.y(partialTick), state.z(partialTick)),
                        state.yaw(partialTick),
                        state.pitch(partialTick),
                        state.roll(partialTick)
                     ),
                     (double)minecraft.level.getGameTime() + partialTick
                  );
               }

               if (state.isJet) {
                  float thrust = state.thrust(partialTick);
                  if (!state.onLauncher && !(thrust <= 0.02F)) {
                     double x = state.x(partialTick);
                     double y = state.y(partialTick);
                     double z = state.z(partialTick);
                     float yaw = state.yaw(partialTick);
                     float pitch = state.pitch(partialTick);
                     float roll = state.roll(partialTick);
                     Vec3 forward = Vec3.directionFromRotation(pitch, yaw).normalize();
                     Vec3 localUp = Vec3.directionFromRotation(pitch - 90.0F, yaw).normalize();
                     Vec3 localRight = forward.cross(localUp).normalize();
                     double rollRad = Math.toRadians(roll);
                     double cosRoll = Math.cos(rollRad);
                     double sinRoll = Math.sin(rollRad);
                     Vec3 rolledUp = localUp.scale(cosRoll).add(localRight.scale(sinRoll));
                     Vec3 rolledDown = rolledUp.scale(-1.0);
                     double rearOffset = 2.1875;
                     double downOffset = 0.15625;
                     Vec3 currAnchor = new Vec3(x, y, z).subtract(forward.scale(2.1875)).add(rolledDown.scale(0.15625));
                     double vx = state.velocityX(partialTick);
                     double vy = state.velocityY(partialTick);
                     double vz = state.velocityZ(partialTick);
                     float speed = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
                     Shahed238ClientVfx.emitExhaust(droneId, currAnchor, forward, speed);
                  }
               }
            }
         }
      }
   }

   public static List<ShahedDroneEntity> manpadTargets() {
      Minecraft minecraft = Minecraft.getInstance();
      List<ShahedDroneEntity> targets = new ArrayList<>();
      if (minecraft.level == null) {
         return targets;
      } else {
         Set<UUID> loaded = new HashSet<>();

         for (Entity entity : DroneEntityIndex.shaheds(minecraft.level)) {
            if (entity instanceof ShahedDroneEntity drone) {
               targets.add(drone);
               loaded.add(drone.getUUID());
            }
         }

         for (Entry<UUID, ShahedClientHandler.GhostState> entry : GHOST_STATES.entrySet()) {
            if (!loaded.contains(entry.getKey())) {
               ShahedClientHandler.GhostState state = entry.getValue();
               ShahedDroneEntity ghost = getOrCreateGhostEntity(minecraft, entry.getKey());
               ghost.applyClientGhostState(
                  state.x(1.0F),
                  state.y(1.0F),
                  state.z(1.0F),
                  state.velocityX(1.0F),
                  state.velocityY(1.0F),
                  state.velocityZ(1.0F),
                  state.yaw(1.0F),
                  state.pitch(1.0F),
                  state.roll(1.0F),
                  state.thrust(1.0F),
                  state.colorId,
                  state.onLauncher,
                  state.damageFlags
               );
               targets.add(ghost);
            }
         }

         return targets;
      }
   }

   public static ShahedDroneEntity manpadTarget(UUID id) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level == null) {
         return null;
      } else {
         ShahedDroneEntity loaded = DroneEntityIndex.shahed(minecraft.level, id);
         if (loaded != null && loaded.isAlive() && !loaded.isRemoved()) {
            return loaded;
         } else {
            ShahedClientHandler.GhostState state = GHOST_STATES.get(id);
            if (state == null) {
               return null;
            } else {
               ShahedDroneEntity ghost = getOrCreateGhostEntity(minecraft, id);
               ghost.applyClientGhostState(
                  state.x(1.0F),
                  state.y(1.0F),
                  state.z(1.0F),
                  state.velocityX(1.0F),
                  state.velocityY(1.0F),
                  state.velocityZ(1.0F),
                  state.yaw(1.0F),
                  state.pitch(1.0F),
                  state.roll(1.0F),
                  state.thrust(1.0F),
                  state.colorId,
                  state.onLauncher,
                  state.damageFlags
               );
               return ghost;
            }
         }
      }
   }

   private static ShahedDroneEntity getOrCreateGhostEntity(Minecraft minecraft, UUID droneId) {
      ShahedDroneEntity ghost = GHOST_ENTITIES.get(droneId);
      if (ghost != null && ghost.level() == minecraft.level) {
         return ghost;
      } else {
         ShahedClientHandler.GhostState state = GHOST_STATES.get(droneId);
         boolean isJet = state != null && state.isJet;
         if (isJet) {
            ghost = new Shahed238DroneEntity((EntityType<? extends ShahedDroneEntity>)FullfudRegistries.SHAHED_238_ENTITY.get(), minecraft.level);
         } else {
            ghost = new ShahedDroneEntity((EntityType<? extends ShahedDroneEntity>)FullfudRegistries.SHAHED_ENTITY.get(), minecraft.level);
         }

         ghost.setUUID(droneId);
         ghost.noCulling = true;
         GHOST_ENTITIES.put(droneId, ghost);
         return ghost;
      }
   }

   private static int resolveGhostRenderLight(Minecraft minecraft, double x, double y, double z) {
      if ((Boolean)FullfudClientConfig.CLIENT.shahedGhostRenderFullBright.get()) {
         return 15728880;
      } else if (minecraft != null && minecraft.level != null) {
         BlockPos pos = BlockPos.containing(x, y, z);
         int block = Math.max(minecraft.level.getBrightness(LightLayer.BLOCK, pos), 4);
         int sky = Math.max(minecraft.level.getBrightness(LightLayer.SKY, pos), 11);
         return LightTexture.pack(block, sky);
      } else {
         return 15728880;
      }
   }

   private static void onRenderLevelStage(RenderLevelStageEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.player != null && minecraft.level != null) {
         if (event.getStage() == Stage.AFTER_ENTITIES) {
            DistantModelRendering.beginPictures();
            renderGhostShaheds(event, minecraft);
            Fp5GhostClientHandler.render(event, minecraft);
         } else if (event.getStage() == Stage.AFTER_LEVEL) {
            DistantModelRendering.renderThroughHaze(event);
         } else if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
            Set<UUID> processedIds = new HashSet<>();
            Shahed136ClientVfx.renderFrame(event.getPartialTick(), processedIds);
            Shahed238ClientVfx.renderFrame(event.getPartialTick(), processedIds);
            renderGhostShahedParticles(event, minecraft, processedIds);
            ShahedDamageVfx.prune((double)minecraft.level.getGameTime() + event.getPartialTick());
            if (isHoldingBattery(minecraft.player)) {
               if (minecraft.hitResult instanceof EntityHitResult entityHit) {
                  if (entityHit.getEntity() instanceof RebEmitterEntity emitter && !emitter.isRemoved() && !emitter.hasBattery()) {
                     PoseStack poseStack = event.getPoseStack();
                     poseStack.pushPose();
                     Vec3 cameraPos = event.getCamera().getPosition();
                     poseStack.translate(
                        emitter.getX() - cameraPos.x, emitter.getY() - cameraPos.y, emitter.getZ() - cameraPos.z
                     );
                     RenderSystem.enableBlend();
                     RenderSystem.defaultBlendFunc();
                     RenderSystem.disableDepthTest();
                     RenderSystem.setShader(GameRenderer::getPositionColorShader);
                     BufferBuilder builder = ReusableVfxBuffer.prepare(REB_OVERLAY_BUFFER);
                     float half = 0.25F;
                     float y = 0.5F;
                     builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                     builder.vertex(poseStack.last().pose(), -0.25F, 0.5F, -0.25F).color(32, 255, 96, 160).endVertex();
                     builder.vertex(poseStack.last().pose(), 0.25F, 0.5F, -0.25F).color(32, 255, 96, 160).endVertex();
                     builder.vertex(poseStack.last().pose(), 0.25F, 0.5F, 0.25F).color(32, 255, 96, 160).endVertex();
                     builder.vertex(poseStack.last().pose(), -0.25F, 0.5F, 0.25F).color(32, 255, 96, 160).endVertex();
                     RenderedBuffer renderedBuffer = builder.end();
                     BufferUploader.drawWithShader(renderedBuffer);
                     RenderSystem.enableDepthTest();
                     RenderSystem.disableBlend();
                     poseStack.popPose();
                  }
               }
            }
         }
      }
   }

   private static void onRenderGui(Post event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.player != null && minecraft.level != null) {
         if (minecraft.screen == null) {
            renderLinkNotice(event.getGuiGraphics(), minecraft);
            if (minecraft.hitResult instanceof EntityHitResult entityHit) {
               if (entityHit.getEntity() instanceof RebEmitterEntity emitter && !emitter.isRemoved()) {
                  Component statusText = resolveEmitterStatus(emitter);
                  Component chargeText = resolveEmitterCharge(emitter);
                  GuiGraphics graphics = event.getGuiGraphics();
                  Font font = minecraft.font;
                  int padding = 6;
                  int spacing = 2;
                  int width = Math.max(font.width(statusText), font.width(chargeText)) + 12;
                  int height = 9 * 2 + 2 + 12;
                  int screenWidth = minecraft.getWindow().getGuiScaledWidth();
                  int screenHeight = minecraft.getWindow().getGuiScaledHeight();
                  int x = (screenWidth - width) / 2;
                  int y = screenHeight / 2 + 20;
                  graphics.fill(x, y, x + width, y + height, -2013265920);
                  graphics.drawString(font, statusText, x + 6, y + 6, -1, false);
                  graphics.drawString(font, chargeText, x + 6, y + 6 + 9 + 2, -5197648, false);
               }
            }
         }
      }
   }

   private static void renderLinkNotice(GuiGraphics graphics, Minecraft minecraft) {
      if (!minecraft.options.hideGui && System.currentTimeMillis() < linkNoticeUntilMs) {
         Component text = Component.translatable("message.fullfud.monitor.linked_generic");
         Font font = minecraft.font;
         int width = minecraft.getWindow().getGuiScaledWidth();
         int height = minecraft.getWindow().getGuiScaledHeight();
         int textWidth = font.width(text);
         int x = (width - textWidth) / 2;
         int y = height - 90;
         graphics.fill(x - 6, y - 4, x + textWidth + 6, y + 9 + 4, -1342177280);
         graphics.drawString(font, text, x, y, -6488164, true);
      }
   }

   private static void onRenderHand(RenderHandEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.player != null) {
         if (isOwnerShahedSessionActive(minecraft)) {
            event.setCanceled(true);
         }
      }
   }

   private static void onPlayLevelSoundAtEntity(AtEntity event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.player != null && event != null && event.getEntity() != null) {
         if (isLocalOwnerEntity(minecraft, event.getEntity())) {
            if (isOwnerShahedSessionActive(minecraft)) {
               if (event.getSource() == SoundSource.PLAYERS) {
                  event.setCanceled(true);
               }
            }
         }
      }
   }

   private static boolean isHoldingBattery(Player player) {
      return player.getMainHandItem().is((Item)FullfudRegistries.REB_BATTERY_ITEM.get())
         || player.getOffhandItem().is((Item)FullfudRegistries.REB_BATTERY_ITEM.get());
   }

   private static boolean isOwnerShahedSessionActive(Minecraft minecraft) {
      if (minecraft != null && minecraft.player != null) {
         return !(minecraft.getCameraEntity() instanceof ShahedDroneEntity drone)
            ? minecraft.screen instanceof ShahedMonitorScreen
            : !drone.isRemoved() && drone.isAlive();
      } else {
         return false;
      }
   }

   private static boolean isLocalOwnerEntity(Minecraft minecraft, Entity entity) {
      return minecraft != null && minecraft.player != null && entity != null && minecraft.player.getUUID().equals(entity.getUUID());
   }

   private static void stabilizeLocalPlayer(LocalPlayer player) {
      if (player != null) {
         if (!localPlayerStateCaptured) {
            localPlayerSilent = player.isSilent();
            localPlayerStateCaptured = true;
         }

         player.setSilent(true);
      }
   }

   private static void restoreLocalPlayerState() {
      if (localPlayerStateCaptured) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.player != null) {
            minecraft.player.setSilent(localPlayerSilent);
            localPlayerStateCaptured = false;
         } else {
            localPlayerStateCaptured = false;
         }
      }
   }

   private static Component resolveEmitterStatus(RebEmitterEntity emitter) {
      if (!emitter.hasBattery()) {
         return Component.translatable("status.fullfud.reb.no_battery");
      } else if (!emitter.hasFinishedStartup()) {
         return Component.translatable("status.fullfud.reb.starting");
      } else {
         int chargeTicks = emitter.getChargeTicks();
         if (chargeTicks <= 0) {
            return Component.translatable("status.fullfud.reb.low_power");
         } else {
            float percent = chargeTicks / 4000.0F;
            return percent <= 0.05F ? Component.translatable("status.fullfud.reb.low_power") : Component.translatable("status.fullfud.reb.working");
         }
      }
   }

   private static Component resolveEmitterCharge(RebEmitterEntity emitter) {
      int chargeTicks = emitter.hasBattery() ? emitter.getChargeTicks() : 0;
      int percent = Mth.clamp(Math.round(chargeTicks / 4000.0F * 100.0F), 0, 100);
      return Component.translatable("status.fullfud.reb.charge", new Object[]{percent});
   }

   private static void linkMonitorClientSide(Player player, UUID droneId) {
      if (player != null && droneId != null && player.getInventory() != null) {
         ItemStack main = player.getMainHandItem();
         if (main.getItem() instanceof MonitorItem) {
            MonitorItem.setLinkedDrone(main, droneId);
         } else {
            ItemStack off = player.getOffhandItem();
            if (off.getItem() instanceof MonitorItem) {
               MonitorItem.setLinkedDrone(off, droneId);
            } else {
               for (ItemStack stack : player.getInventory().items) {
                  if (stack.getItem() instanceof MonitorItem) {
                     Optional<UUID> linked = MonitorItem.getLinkedDrone(stack);
                     if (linked.isEmpty() || linked.get().equals(droneId)) {
                        MonitorItem.setLinkedDrone(stack, droneId);
                        return;
                     }
                  }
               }
            }
         }
      }
   }

   private static void unlinkMonitorsClientSide(Player player, UUID droneId) {
      if (player != null && droneId != null && player.getInventory() != null) {
         clearLinkIfMatches(player.getMainHandItem(), droneId);
         clearLinkIfMatches(player.getOffhandItem(), droneId);

         for (ItemStack stack : player.getInventory().items) {
            clearLinkIfMatches(stack, droneId);
         }
      }
   }

   private static void clearLinkIfMatches(ItemStack stack, UUID droneId) {
      if (stack != null && stack.getItem() instanceof MonitorItem) {
         if (MonitorItem.getLinkedDrone(stack).filter(droneId::equals).isPresent()) {
            MonitorItem.clearLinkedDrone(stack);
         }
      }
   }

   private static final class EngineAudioController {
      private final ShahedDroneEntity drone;
      private boolean seen;
      private ShahedEngineLoopSoundInstance engine;
      private ShahedDiveLoopSoundInstance dive;
      private long lastSeenTick = -1L;
      private Vec3 prevDronePos;
      private Vec3 lastDroneVelocity = Vec3.ZERO;
      private Vec3 extrapolatedPos;
      private float lastEngineMix;

      private EngineAudioController(ShahedDroneEntity drone) {
         this.drone = drone;
      }

      private boolean isInvalid() {
         return this.drone.isRemoved() || !this.drone.isAlive();
      }

      private void stop() {
         if (this.engine != null) {
            this.engine.forceStop();
            this.engine = null;
         }

         if (this.dive != null) {
            this.dive.forceStop();
            this.dive = null;
         }
      }

      private void updateFromEntity() {
         this.seen = true;
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.level != null && !this.isInvalid()) {
            long nowTick = minecraft.level.getGameTime();
            this.lastSeenTick = nowTick;
            float activeThreshold = (float)Mth.clamp((Double)FullfudClientConfig.CLIENT.shahedLocalAudioActiveThreshold.get(), 0.0, 1.0);
            float engineMix = Mth.clamp(this.drone.getAudioEngineMix(), 0.0F, 1.0F);
            boolean active = engineMix > activeThreshold;
            if (!active) {
               if (this.engine != null) {
                  this.engine.requestFadeOut();
               }

               if (this.dive != null) {
                  this.dive.requestFadeOut();
               }

               this.prevDronePos = null;
               this.lastEngineMix = engineMix;
            } else {
               if (this.lastEngineMix <= activeThreshold && !(this.drone instanceof Shahed238DroneEntity)) {
                  this.playStartOneShot();
               }

               Vec3 dronePos = this.drone.position();
               Vec3 motion = this.drone.getDeltaMovement();
               double speed = motion.length();
               Vec3 droneVelocity = motion;
               if (this.prevDronePos != null) {
                  droneVelocity = dronePos.subtract(this.prevDronePos);
               }

               this.prevDronePos = dronePos;
               this.lastDroneVelocity = droneVelocity;
               this.extrapolatedPos = dronePos;
               float diveFactor = (float)Mth.clamp(-motion.y / 2.0, 0.0, 0.8);
               float climbFactor = (float)Mth.clamp(motion.y / 1.8, 0.0, 1.0);
               float speedFactor = (float)Mth.clamp(speed / 3.0, 0.0, 1.0);
               float turnFactor = (float)Mth.clamp(Math.abs(Mth.wrapDegrees(this.drone.getYRot() - this.drone.yRotO)) / 8.0F, 0.0, 1.0);
               Vec3 playerPos = dronePos;
               if (minecraft.getCameraEntity() != null) {
                  playerPos = minecraft.getCameraEntity().position();
               }

               double distance = dronePos.distanceTo(playerPos);
               double maxDistance = (Double)FullfudClientConfig.CLIENT.shahedSoundMaxDistance.get();
               float dopplerPitch = DroneSoundEffects.computeDopplerPitch(dronePos, droneVelocity, playerPos);
               DroneSoundEffects.SoundProfile profile = this.drone instanceof Shahed238DroneEntity
                  ? DroneSoundEffects.SoundProfile.SHAHED_238
                  : DroneSoundEffects.SoundProfile.SHAHED;
               float gainHF = DroneSoundEffects.computeCombinedGainHF(distance, dronePos.y, playerPos.y, maxDistance, profile);
               this.ensureEngine(minecraft, maxDistance);
               if (this.engine != null) {
                  this.engine
                     .update(
                        dronePos.x,
                        dronePos.y,
                        dronePos.z,
                        engineMix,
                        diveFactor,
                        climbFactor,
                        speedFactor,
                        turnFactor,
                        dopplerPitch,
                        gainHF,
                        nowTick
                     );
               }

               if (motion.y < -0.5 && !(this.drone instanceof Shahed238DroneEntity)) {
                  this.ensureDive(minecraft, maxDistance);
                  float diveIntensity = (float)Mth.clamp(-motion.y / 2.0, 0.0, 1.0);
                  if (this.dive != null) {
                     this.dive.update(dronePos.x, dronePos.y, dronePos.z, diveIntensity, speedFactor, dopplerPitch, gainHF, nowTick);
                  }
               } else if (this.dive != null) {
                  this.dive.requestFadeOut();
               }

               this.lastEngineMix = engineMix;
            }
         } else {
            this.stop();
         }
      }

      private void ensureEngine(Minecraft minecraft, double maxDistance) {
         if (this.engine == null || this.engine.isStopped()) {
            if (this.drone instanceof Shahed238DroneEntity) {
               this.engine = new Shahed238EngineLoopSoundInstance(
                  (SoundEvent)FullfudRegistries.SHAHED_238_ENGINE_LOOP.get(), maxDistance, DroneSoundEffects.SoundProfile.SHAHED_238
               );
            } else {
               this.engine = new ShahedEngineLoopSoundInstance(
                  (SoundEvent)FullfudRegistries.SHAHED_ENGINE_LOOP.get(), maxDistance, DroneSoundEffects.SoundProfile.SHAHED
               );
            }

            minecraft.getSoundManager().play(this.engine);
         }
      }

      private boolean shouldRemove() {
         if (this.isInvalid()) {
            this.stop();
            return true;
         } else {
            boolean engineStopped = this.engine == null || this.engine.isStopped();
            boolean diveStopped = this.dive == null || this.dive.isStopped();
            if (engineStopped && diveStopped) {
               return true;
            } else {
               if (!this.seen) {
                  Minecraft minecraft = Minecraft.getInstance();
                  if (minecraft == null || minecraft.level == null) {
                     this.stop();
                     return true;
                  }

                  long nowTick = minecraft.level.getGameTime();
                  long elapsed = this.lastSeenTick >= 0L ? nowTick - this.lastSeenTick : 0L;
                  if (elapsed > 500L) {
                     this.stop();
                     return true;
                  }

                  this.extrapolateAndUpdate(nowTick, elapsed);
               }

               return false;
            }
         }
      }

      private void ensureDive(Minecraft minecraft, double maxDistance) {
         if (this.dive == null || this.dive.isStopped()) {
            this.dive = new ShahedDiveLoopSoundInstance(
               (SoundEvent)FullfudRegistries.SHAHED_ENGINE_DIVE.get(), maxDistance, DroneSoundEffects.SoundProfile.SHAHED
            );
            minecraft.getSoundManager().play(this.dive);
         }
      }

      private void extrapolateAndUpdate(long nowTick, long elapsed) {
         if (this.extrapolatedPos == null) {
            if (this.engine != null && !this.engine.isStopped()) {
               this.engine.keepAlive(nowTick);
            }

            if (this.dive != null && !this.dive.isStopped()) {
               this.dive.keepAlive(nowTick);
            }
         } else {
            this.extrapolatedPos = this.extrapolatedPos.add(this.lastDroneVelocity);
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null) {
               Vec3 playerPos = this.extrapolatedPos;
               if (minecraft.getCameraEntity() != null) {
                  playerPos = minecraft.getCameraEntity().position();
               }

               double distance = this.extrapolatedPos.distanceTo(playerPos);
               double maxDistance = (Double)FullfudClientConfig.CLIENT.shahedSoundMaxDistance.get();
               float dopplerPitch = DroneSoundEffects.computeDopplerPitch(this.extrapolatedPos, this.lastDroneVelocity, playerPos);
               DroneSoundEffects.SoundProfile profile = this.drone instanceof Shahed238DroneEntity
                  ? DroneSoundEffects.SoundProfile.SHAHED_238
                  : DroneSoundEffects.SoundProfile.SHAHED;
               float gainHF = DroneSoundEffects.computeCombinedGainHF(distance, this.extrapolatedPos.y, playerPos.y, maxDistance, profile);
               if (this.engine != null && !this.engine.isStopped()) {
                  this.engine
                     .extrapolate(this.extrapolatedPos.x, this.extrapolatedPos.y, this.extrapolatedPos.z, dopplerPitch, gainHF, nowTick);
               }

               if (this.dive != null && !this.dive.isStopped()) {
                  this.dive
                     .extrapolate(this.extrapolatedPos.x, this.extrapolatedPos.y, this.extrapolatedPos.z, dopplerPitch, gainHF, nowTick);
               }

               double fadeDistance = maxDistance > 0.0 ? maxDistance : 3000.0;
               if (distance > fadeDistance || elapsed > 400L) {
                  if (this.engine != null) {
                     this.engine.requestFadeOut();
                  }

                  if (this.dive != null) {
                     this.dive.requestFadeOut();
                  }
               }
            }
         }
      }

      private void playStartOneShot() {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.level != null) {
            minecraft.level
               .playLocalSound(
                  this.drone.getX(),
                  this.drone.getY(),
                  this.drone.getZ(),
                  (SoundEvent)FullfudRegistries.SHAHED_ENGINE_START.get(),
                  SoundSource.NEUTRAL,
                  2.0F,
                  1.0F,
                  false
               );
         }
      }
   }

   private static final class GhostState {
      private double prevRenderX;
      private double prevRenderY;
      private double prevRenderZ;
      private double renderX;
      private double renderY;
      private double renderZ;
      private double targetX;
      private double targetY;
      private double targetZ;
      private double prevRenderVelocityX;
      private double prevRenderVelocityY;
      private double prevRenderVelocityZ;
      private double renderVelocityX;
      private double renderVelocityY;
      private double renderVelocityZ;
      private double targetVelocityX;
      private double targetVelocityY;
      private double targetVelocityZ;
      private float prevRenderYaw;
      private float prevRenderPitch;
      private float prevRenderRoll;
      private float prevRenderThrust;
      private float renderYaw;
      private float renderPitch;
      private float renderRoll;
      private float renderThrust;
      private float targetYaw;
      private float targetPitch;
      private float targetRoll;
      private float targetThrust;
      private int colorId;
      private boolean onLauncher;
      private boolean isJet;
      private byte damageFlags;
      private long lastUpdateTick;
      private int interpolationSteps;

      private static ShahedClientHandler.GhostState create(ShahedGhostUpdatePacket packet, long nowTick) {
         ShahedClientHandler.GhostState state = new ShahedClientHandler.GhostState();
         state.prevRenderX = packet.x();
         state.prevRenderY = packet.y();
         state.prevRenderZ = packet.z();
         state.renderX = packet.x();
         state.renderY = packet.y();
         state.renderZ = packet.z();
         state.targetX = packet.x();
         state.targetY = packet.y();
         state.targetZ = packet.z();
         state.prevRenderVelocityX = packet.velocityX();
         state.prevRenderVelocityY = packet.velocityY();
         state.prevRenderVelocityZ = packet.velocityZ();
         state.renderVelocityX = packet.velocityX();
         state.renderVelocityY = packet.velocityY();
         state.renderVelocityZ = packet.velocityZ();
         state.targetVelocityX = packet.velocityX();
         state.targetVelocityY = packet.velocityY();
         state.targetVelocityZ = packet.velocityZ();
         state.prevRenderYaw = packet.yaw();
         state.prevRenderPitch = packet.pitch();
         state.prevRenderRoll = packet.roll();
         state.prevRenderThrust = packet.thrust();
         state.renderYaw = packet.yaw();
         state.renderPitch = packet.pitch();
         state.renderRoll = packet.roll();
         state.renderThrust = packet.thrust();
         state.targetYaw = packet.yaw();
         state.targetPitch = packet.pitch();
         state.targetRoll = packet.roll();
         state.targetThrust = packet.thrust();
         state.colorId = packet.colorId();
         state.onLauncher = packet.onLauncher();
         state.isJet = packet.isJet();
         state.damageFlags = packet.damageFlags();
         state.lastUpdateTick = nowTick;
         return state;
      }

      private void update(ShahedGhostUpdatePacket packet, long nowTick) {
         this.targetX = packet.x();
         this.targetY = packet.y();
         this.targetZ = packet.z();
         this.targetVelocityX = packet.velocityX();
         this.targetVelocityY = packet.velocityY();
         this.targetVelocityZ = packet.velocityZ();
         this.targetYaw = packet.yaw();
         this.targetPitch = packet.pitch();
         this.targetRoll = packet.roll();
         this.targetThrust = packet.thrust();
         this.colorId = packet.colorId();
         this.onLauncher = packet.onLauncher();
         this.isJet = packet.isJet();
         this.damageFlags = (byte)(packet.damageFlags() | this.damageFlags & 6);
         this.interpolationSteps = 1;
         this.lastUpdateTick = nowTick;
      }

      private void tickClient() {
         this.prevRenderX = this.renderX;
         this.prevRenderY = this.renderY;
         this.prevRenderZ = this.renderZ;
         this.prevRenderVelocityX = this.renderVelocityX;
         this.prevRenderVelocityY = this.renderVelocityY;
         this.prevRenderVelocityZ = this.renderVelocityZ;
         this.prevRenderYaw = this.renderYaw;
         this.prevRenderPitch = this.renderPitch;
         this.prevRenderRoll = this.renderRoll;
         this.prevRenderThrust = this.renderThrust;
         boolean receivedPacket = this.interpolationSteps > 0;
         if (receivedPacket) {
            this.interpolationSteps--;
         }

         this.renderVelocityX = this.targetVelocityX;
         this.renderVelocityY = this.targetVelocityY;
         this.renderVelocityZ = this.targetVelocityZ;
         if (this.onLauncher) {
            this.renderX = this.targetX;
            this.renderY = this.targetY;
            this.renderZ = this.targetZ;
         } else {
            Vec3 next = ClientFlightSmoothing.advance(
               new Vec3(this.renderX, this.renderY, this.renderZ),
               new Vec3(this.targetX, this.targetY, this.targetZ),
               new Vec3(this.renderVelocityX, this.renderVelocityY, this.renderVelocityZ),
               receivedPacket
            );
            this.renderX = next.x;
            this.renderY = next.y;
            this.renderZ = next.z;
         }

         float diffYaw = Mth.wrapDegrees(this.targetYaw - this.renderYaw);
         float diffPitch = Mth.wrapDegrees(this.targetPitch - this.renderPitch);
         float diffRoll = Mth.wrapDegrees(this.targetRoll - this.renderRoll);
         this.renderYaw = Mth.wrapDegrees(this.renderYaw + 0.55F * diffYaw);
         this.renderPitch = Mth.clamp(this.renderPitch + 0.55F * diffPitch, -90.0F, 90.0F);
         this.renderRoll = Mth.wrapDegrees(this.renderRoll + 0.55F * diffRoll);
         this.renderThrust = Mth.lerp(0.55F, this.renderThrust, this.targetThrust);
      }

      private double x(float partialTick) {
         return Mth.lerp(partialTick, this.prevRenderX, this.renderX);
      }

      private double y(float partialTick) {
         return Mth.lerp(partialTick, this.prevRenderY, this.renderY);
      }

      private double z(float partialTick) {
         return Mth.lerp(partialTick, this.prevRenderZ, this.renderZ);
      }

      private double velocityX(float partialTick) {
         return Mth.lerp(partialTick, this.prevRenderVelocityX, this.renderVelocityX);
      }

      private double velocityY(float partialTick) {
         return Mth.lerp(partialTick, this.prevRenderVelocityY, this.renderVelocityY);
      }

      private double velocityZ(float partialTick) {
         return Mth.lerp(partialTick, this.prevRenderVelocityZ, this.renderVelocityZ);
      }

      private float yaw(float partialTick) {
         return Mth.rotLerp(partialTick, this.prevRenderYaw, this.renderYaw);
      }

      private float pitch(float partialTick) {
         return Mth.rotLerp(partialTick, this.prevRenderPitch, this.renderPitch);
      }

      private float roll(float partialTick) {
         return Mth.rotLerp(partialTick, this.prevRenderRoll, this.renderRoll);
      }

      private float thrust(float partialTick) {
         return Mth.lerp(partialTick, this.prevRenderThrust, this.renderThrust);
      }
   }
}
