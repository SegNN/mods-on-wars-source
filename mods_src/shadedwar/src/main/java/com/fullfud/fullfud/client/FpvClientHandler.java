package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.input.ControllerCalibration;
import com.fullfud.fullfud.client.input.ControllerCalibrationStore;
import com.fullfud.fullfud.client.particle.DroneParticleManager;
import com.fullfud.fullfud.client.render.FpvDroneRenderer;
import com.fullfud.fullfud.client.render.FpvSelfViewRenderer;
import com.fullfud.fullfud.client.render.Rpg26RocketRenderer;
import com.fullfud.fullfud.client.render.Rpg26TubeRenderer;
import com.fullfud.fullfud.client.screen.FpvConfiguratorScreen;
import com.fullfud.fullfud.common.entity.ExplosionShrapnelEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.drone.FpvDroneConfig;
import com.fullfud.fullfud.common.item.FpvDroneItem;
import com.fullfud.fullfud.common.item.FpvGogglesItem;
import com.fullfud.fullfud.core.DroneEntityIndex;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.DroneExplosionPacket;
import com.fullfud.fullfud.core.network.packet.FpvReleasePacket;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.lazurite.lattice.api.point.ViewPoint;
import dev.lazurite.lattice.impl.ViewPointHelper;
import dev.lazurite.lattice.impl.api.player.InternalLatticeLocalPlayer;
import dev.lazurite.lattice.impl.client.LatticeClient;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent.AtEntity;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Quaternionf;

@OnlyIn(Dist.CLIENT)
public final class FpvClientHandler {
   static final KeyMapping FPV_YAW_LEFT = new KeyMapping("key.fullfud.fpv_yaw_left", Type.KEYSYM, 81, "key.categories.fullfud");
   static final KeyMapping FPV_YAW_RIGHT = new KeyMapping("key.fullfud.fpv_yaw_right", Type.KEYSYM, 69, "key.categories.fullfud");
   static final KeyMapping FPV_ARM = new KeyMapping("key.fullfud.fpv_arm", Type.KEYSYM, 86, "key.categories.fullfud");
   static final KeyMapping FPV_FIRE = new KeyMapping("key.fullfud.fpv_fire", Type.KEYSYM, 82, "key.categories.fullfud");
   static final KeyMapping FPV_CALIBRATE = new KeyMapping(
      "key.fullfud.fpv_calibrate", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.fullfud"
   );
   static UUID activeDrone;
   private static FpvDroneEntity cachedResolvedDrone;
   private static long cachedResolvedDroneGameTime = Long.MIN_VALUE;
   private static UUID cachedResolvedPlayerId;
   private static UUID cachedResolvedPreferredDroneId;
   private static Object cachedResolvedLevel;
   private static boolean resolvedDroneCacheComputed;
   private static boolean releaseSent;
   private static UUID explodedDroneId;
   private static boolean inFpvMode = false;
   private static CameraType previousCameraType;
   private static boolean forcedFirstPerson;
   private static Integer previousFov;
   private static boolean forcedFov;
   private static boolean localPlayerStateCaptured = false;
   static final ControllerCalibration controllerCalibration = new ControllerCalibration();
   private static boolean localPlayerSilent;

   private FpvClientHandler() {
   }

   public static void registerClientEvents(IEventBus modEventBus) {
      modEventBus.addListener(FpvClientHandler::onRegisterRenderers);
      modEventBus.addListener(FpvClientHandler::onRegisterKeyMappings);
   }

   public static void openConfigurator(UUID droneId, FpvDroneConfig config) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null) {
         minecraft.setScreen(new FpvConfiguratorScreen(droneId, config));
      }
   }

   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(
         () -> {
            ControllerCalibrationStore.loadInto(controllerCalibration);
            FullfudRegistries.ITEMS
               .getEntries()
               .forEach(
                  entry -> {
                     if (entry.get() instanceof FpvDroneItem) {
                        ItemProperties.register(
                           (Item)entry.get(),
                           new ResourceLocation("fullfud", "no_battery"),
                           (stack, level, entity, seed) -> FpvDroneItem.hasBattery(stack) ? 0.0F : 1.0F
                        );
                     }
                  }
               );
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onClientTick);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onRenderTick);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onCameraAngles);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onRenderGui);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, FpvClientHandler::onRenderGogglesSnow);
            MinecraftForge.EVENT_BUS.addListener(FpvDroneHover::onRenderGui);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, FpvThermalVision::onRenderLevelStage);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, FpvThermalVision::onComputeFogColor);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, FpvClientHandler::onRenderVideo);
            MinecraftForge.EVENT_BUS.addListener(FpvSelfViewRenderer::onRenderLevelStage);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onRenderOverlay);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onRenderHand);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onPilotTickStart);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onPilotScroll);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onPilotInteraction);
            MinecraftForge.EVENT_BUS.addListener(FpvClientHandler::onPlayLevelSoundAtEntity);
            MinecraftForge.EVENT_BUS.addListener(FpvSoundHandler::onClientTick);
            MinecraftForge.EVENT_BUS.addListener(DroneParticleManager::onClientTick);
            MinecraftForge.EVENT_BUS.addListener(DroneParticleManager::onRenderLevelStage);
            MinecraftForge.EVENT_BUS.addListener(DroneParticleManager::onLoggingOut);
            MinecraftForge.EVENT_BUS.addListener(DroneParticleManager::onLevelUnload);
         }
      );
   }

   public static void onRegisterRenderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)FullfudRegistries.FPV_DRONE_ENTITY.get(), FpvDroneRenderer::new);
      event.registerEntityRenderer((EntityType)FullfudRegistries.RPG26_ROCKET_ENTITY.get(), Rpg26RocketRenderer::new);
      event.registerEntityRenderer((EntityType)FullfudRegistries.RPG26_TUBE_ENTITY.get(), Rpg26TubeRenderer::new);
      event.registerEntityRenderer(
         (EntityType)FullfudRegistries.EXPLOSION_SHRAPNEL_ENTITY.get(), context -> new EntityRenderer<ExplosionShrapnelEntity>(context) {
            public boolean shouldRender(ExplosionShrapnelEntity entity, Frustum frustum, double x, double y, double z) {
               return false;
            }

            public ResourceLocation getTextureLocation(ExplosionShrapnelEntity entity) {
               return InventoryMenu.BLOCK_ATLAS;
            }
         }
      );
   }

   public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
      event.register(FPV_YAW_LEFT);
      event.register(FPV_YAW_RIGHT);
      event.register(FPV_ARM);
      event.register(FPV_FIRE);
      event.register(FPV_CALIBRATE);
   }

   private static void onRenderTick(RenderTickEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null) {
         FpvDroneEntity drone = resolveFeedDrone(minecraft);
         if (event.phase == Phase.START) {
            FpvThermalVision.update(minecraft, isFeedActive(minecraft, drone) ? drone : null);
            if (isFeedActive(minecraft, drone)) {
               FpvCameraView.updateSmoothedCameraState(drone, event.renderTickTime);
            } else {
               FpvCameraView.invalidateSmoothedCameraState();
            }
         } else if (event.phase == Phase.END) {
            boolean shouldFpv = isFeedActive(minecraft, drone);
            if (!shouldFpv) {
               if (inFpvMode) {
                  inFpvMode = false;
                  FpvVideoFeed.destroyFpvChain();
               } else if (FpvVideoFeed.fpvPostChain != null && !FpvGogglesFeed.wearingGoggles(minecraft)) {
                  FpvVideoFeed.destroyFpvChain();
               }

               restoreFov();
            } else {
               inFpvMode = true;
               if (!FpvVideoFeed.shouldUsePostShader()) {
                  FpvVideoFeed.destroyFpvChain();
               }
            }
         }
      } else if (event.phase == Phase.END) {
         if (inFpvMode) {
            inFpvMode = false;
            FpvVideoFeed.destroyFpvChain();
         }

         restoreFov();
      }
   }

   private static void onRenderVideo(Post event) {
      FpvVideoFeed.onRenderVideo(event);
   }

   private static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.player != null && minecraft.level != null) {
            FpvPilotInput.handleCalibration(minecraft);
            FpvPilotInput.selectControllerOnGoggles(minecraft);
            if (!(minecraft.getCameraEntity() instanceof FpvDroneEntity cameraDrone && (cameraDrone.isRemoved() || !cameraDrone.isAlive()))) {
               FpvDroneEntity drone = resolveActiveControlledDrone(minecraft);
               if (drone == null) {
                  FpvDroneEntity watched = resolveFeedDrone(minecraft);
                  if (watched == null) {
                     resetState();
                  } else {
                     if (activeDrone != null) {
                        resetState();
                     }

                     ensureDroneCamera(minecraft, watched);
                     ensureFirstPerson(minecraft);
                     ensureFpvFov(minecraft);
                     FpvPilotInput.requestControlOnArm(minecraft, watched);
                  }
               } else {
                  ensureDroneCamera(minecraft, drone);
                  if (!hasUsableGoggles(minecraft, drone)) {
                     if (!releaseSent) {
                        FullfudNetwork.getChannel().sendToServer(new FpvReleasePacket(drone.getUUID()));
                        releaseSent = true;
                     }
                  } else {
                     releaseSent = false;
                     ensureFirstPerson(minecraft);
                     ensureFpvFov(minecraft);
                     stabilizeLocalPlayer(minecraft.player, drone);
                     if ((Boolean)FullfudClientConfig.CLIENT.fpvSuppressSpectatorHotbarKeys.get()) {
                        FpvPilotInput.suppressSpectatorHotbarKeys(minecraft);
                     }

                     if (activeDrone == null || !activeDrone.equals(drone.getUUID())) {
                        FpvPilotInput.throttleDemand = drone.getThrust();
                        activeDrone = drone.getUUID();
                     }

                     FpvPilotInput.tickControls(minecraft, drone);
                  }
               }
            } else {
               resetState();
            }
         } else {
            explodedDroneId = null;
            FpvPilotInput.wornGogglesDroneId = null;
            resetState();
         }
      }
   }

   private static void ensureFirstPerson(Minecraft minecraft) {
      if (minecraft != null && minecraft.options != null) {
         if (!forcedFirstPerson) {
            previousCameraType = minecraft.options.getCameraType();
            minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            forcedFirstPerson = true;
         }
      }
   }

   private static void restoreCameraType() {
      if (forcedFirstPerson) {
         forcedFirstPerson = false;
         CameraType restore = previousCameraType;
         previousCameraType = null;
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.options != null) {
            if (restore != null) {
               minecraft.options.setCameraType(restore);
            }
         }
      }
   }

   private static void ensureFpvFov(Minecraft minecraft) {
      if (minecraft != null && minecraft.options != null) {
         if (!(Boolean)FullfudClientConfig.CLIENT.fpvCameraForceFov.get()) {
            restoreFov();
         } else if (!forcedFov) {
            previousFov = (Integer)minecraft.options.fov().get();
            minecraft.options.fov().set((Integer)FullfudClientConfig.CLIENT.fpvCameraFov.get());
            forcedFov = true;
         }
      }
   }

   private static void restoreFov() {
      if (forcedFov) {
         forcedFov = false;
         Integer restore = previousFov;
         previousFov = null;
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.options != null) {
            if (restore != null) {
               minecraft.options.fov().set(restore);
            }
         }
      }
   }

   public static void onDroneExplosion(DroneExplosionPacket packet) {
      if (packet.explosionType() == 1 || packet.explosionType() == 0) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null
            && minecraft.player != null
            && minecraft.getCameraEntity() instanceof FpvDroneEntity drone
            && (isDroneControlledByLocalPlayer(minecraft, drone) || drone.getUUID().equals(activeDrone))) {
            if (!(drone.position().distanceToSqr(packet.x(), packet.y(), packet.z()) > 64.0)) {
               explodedDroneId = drone.getUUID();
               resetState();
            }
         }
      }
   }

   public static ControllerCalibration getCalibration() {
      return controllerCalibration;
   }

   private static void resetState() {
      Minecraft minecraft = Minecraft.getInstance();
      boolean shouldRestoreCamera = minecraft != null && (minecraft.getCameraEntity() instanceof FpvDroneEntity || activeDrone != null);
      restoreCameraType();
      restoreFov();
      if (inFpvMode) {
         inFpvMode = false;
         FpvVideoFeed.destroyFpvChain();
      }

      stopActiveDroneAudio();
      FpvSoundHandler.clear();
      if (shouldRestoreCamera) {
         forceCameraToPlayer();
      }

      restoreLocalPlayerState();
      activeDrone = null;
      invalidateResolvedDroneCache();
      FpvPilotInput.throttleDemand = 0.0F;
      FpvPilotInput.throttleDisplayMax = 1.0F;
      FpvPilotInput.escRequested = false;
      releaseSent = false;
      FpvOsdOverlay.distanceToPilot = 0.0;
      FpvCameraView.lastResolvedCameraYaw = 0.0F;
      FpvCameraView.invalidateSmoothedCameraState();
      FpvPilotInput.mouseInitialized = false;
   }

   private static void stopActiveDroneAudio() {
      if (activeDrone != null) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.level != null) {
            for (Entity entity : DroneEntityIndex.fpvs(minecraft.level)) {
               if (entity instanceof FpvDroneEntity drone && activeDrone.equals(drone.getUUID())) {
                  drone.stopClientSound();
                  break;
               }
            }
         }
      }
   }

   private static void forceCameraToPlayer() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.player != null) {
         LatticeClient.resetViewPointToPlayer();
         tryUpdateSoundListener(minecraft);
      }
   }

   private static void tryUpdateSoundListener(Minecraft minecraft) {
      if (minecraft != null) {
         try {
            minecraft.getSoundManager().updateSource(minecraft.gameRenderer.getMainCamera());
         } catch (Throwable var3) {
         }

         try {
            minecraft.getSoundManager().resume();
         } catch (Throwable var2) {
         }
      }
   }

   private static void ensureDroneCamera(Minecraft minecraft, FpvDroneEntity drone) {
      if (minecraft != null && minecraft.player != null && drone != null) {
         if (minecraft.player instanceof InternalLatticeLocalPlayer lattice && lattice.getViewPointEntityId() != drone.getId()) {
            ViewPoint viewPoint = ViewPointHelper.resolveViewPoint(drone);
            if (viewPoint != null) {
               lattice.setViewPointEntityId(drone.getId());
               lattice.setViewPoint(viewPoint);
            }
         }

         if (minecraft.getCameraEntity() != drone) {
            minecraft.setCameraEntity(drone);
            tryUpdateSoundListener(minecraft);
         }
      }
   }

   private static boolean isClassPresent(String className) {
      try {
         Class.forName(className, false, FpvClientHandler.class.getClassLoader());
         return true;
      } catch (Throwable var2) {
         return false;
      }
   }

   static Quaternionf resolveRenderCameraQuaternion(FpvDroneEntity drone, float partialTick) {
      return FpvCameraView.resolveRenderCameraQuaternion(drone, partialTick);
   }

   private static void onCameraAngles(ComputeCameraAngles event) {
      FpvCameraView.onCameraAngles(event);
   }

   private static void onRenderGui(Post event) {
      FpvOsdOverlay.onRenderGui(event);
   }

   private static void onRenderGogglesSnow(Post event) {
      FpvVideoFeed.onRenderGogglesSnow(event);
   }

   private static void onRenderOverlay(Pre event) {
      if ((Boolean)FullfudClientConfig.CLIENT.fpvHideVanillaHud.get()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.player != null) {
            if (FpvGogglesFeed.wearingGoggles(minecraft)) {
               event.setCanceled(true);
            }
         }
      }
   }

   private static void onRenderHand(RenderHandEvent event) {
      if ((Boolean)FullfudClientConfig.CLIENT.fpvHideHand.get()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.player != null) {
            if (isOwnerFpvSessionActive(minecraft)) {
               event.setCanceled(true);
            }
         }
      }
   }

   private static void onPilotTickStart(ClientTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.screen == null && isOwnerFpvSessionActive(minecraft)) {
            for (KeyMapping mapping : minecraft.options.keyHotbarSlots) {
               drain(mapping);
            }

            drain(minecraft.options.keyDrop);
            drain(minecraft.options.keySwapOffhand);
         }
      }
   }

   private static void drain(KeyMapping mapping) {
      if (mapping != null) {
         while (mapping.consumeClick()) {
         }
      }
   }

   private static void onPilotScroll(MouseScrollingEvent event) {
      if (isOwnerFpvSessionActive(Minecraft.getInstance())) {
         event.setCanceled(true);
      }
   }

   private static void onPilotInteraction(InteractionKeyMappingTriggered event) {
      if (isOwnerFpvSessionActive(Minecraft.getInstance())) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   private static void onPlayLevelSoundAtEntity(AtEntity event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.player != null && event != null && event.getEntity() != null) {
         if (isLocalOwnerEntity(minecraft, event.getEntity())) {
            if (isOwnerFpvSessionActive(minecraft)) {
               if (event.getSource() == SoundSource.PLAYERS) {
                  event.setCanceled(true);
               }
            }
         }
      }
   }

   private static boolean isFpvActive(Minecraft minecraft, FpvDroneEntity drone) {
      return minecraft != null && minecraft.player != null && drone != null
         ? isDroneControlledByLocalPlayer(minecraft, drone) && hasUsableGoggles(minecraft, drone)
         : false;
   }

   static boolean isOwnerFpvSessionActive(Minecraft minecraft) {
      if (minecraft != null && minecraft.player != null) {
         if (!(minecraft.getCameraEntity() instanceof FpvDroneEntity cameraDrone)) {
            FpvDroneEntity resolved = resolveActiveControlledDrone(minecraft);
            return resolved != null ? true : activeDrone != null;
         } else {
            return !cameraDrone.isRemoved() && cameraDrone.isAlive() && (isFpvActive(minecraft, cameraDrone) || isFeedActive(minecraft, cameraDrone));
         }
      } else {
         return false;
      }
   }

   private static boolean isLocalOwnerEntity(Minecraft minecraft, Entity entity) {
      return minecraft != null && minecraft.player != null && entity != null && minecraft.player.getUUID().equals(entity.getUUID());
   }

   private static boolean hasUsableGoggles(Minecraft minecraft, FpvDroneEntity drone) {
      LocalPlayer player = minecraft.player;
      if (player == null) {
         return false;
      } else {
         ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
         return !(head.getItem() instanceof FpvGogglesItem) ? false : FpvGogglesItem.getLinked(head).filter(drone.getUUID()::equals).isPresent();
      }
   }

   static FpvDroneEntity resolveFeedDrone(Minecraft minecraft) {
      FpvDroneEntity controlled = resolveActiveControlledDrone(minecraft);
      return controlled != null && FpvGogglesFeed.receives(minecraft, controlled) ? controlled : FpvGogglesFeed.boundDrone(minecraft);
   }

   static boolean isFeedActive(Minecraft minecraft, FpvDroneEntity drone) {
      return minecraft != null && drone != null && !drone.getUUID().equals(explodedDroneId) && FpvGogglesFeed.receives(minecraft, drone);
   }

   static boolean isDroneControlledByLocalPlayer(Minecraft minecraft, FpvDroneEntity drone) {
      if (minecraft != null && minecraft.player != null && drone != null) {
         UUID controller = drone.getControllerId();
         return controller != null && controller.equals(minecraft.player.getUUID())
            ? drone.isRemoteControlActiveSynced() || minecraft.getCameraEntity() == drone || activeDrone != null && activeDrone.equals(drone.getUUID())
            : false;
      } else {
         return false;
      }
   }

   private static void invalidateResolvedDroneCache() {
      cachedResolvedDrone = null;
      cachedResolvedDroneGameTime = Long.MIN_VALUE;
      cachedResolvedPlayerId = null;
      cachedResolvedPreferredDroneId = null;
      cachedResolvedLevel = null;
      resolvedDroneCacheComputed = false;
   }

   private static FpvDroneEntity cacheResolvedDrone(Minecraft minecraft, UUID preferredDroneId, FpvDroneEntity drone) {
      if (minecraft != null && minecraft.level != null && minecraft.player != null) {
         cachedResolvedDrone = drone;
         cachedResolvedDroneGameTime = minecraft.level.getGameTime();
         cachedResolvedPlayerId = minecraft.player.getUUID();
         cachedResolvedPreferredDroneId = preferredDroneId;
         cachedResolvedLevel = minecraft.level;
         resolvedDroneCacheComputed = true;
         return drone;
      } else {
         invalidateResolvedDroneCache();
         return drone;
      }
   }

   private static boolean isResolvedDroneCacheHit(Minecraft minecraft, UUID preferredDroneId) {
      if (resolvedDroneCacheComputed && minecraft != null && minecraft.level != null && minecraft.player != null) {
         if (cachedResolvedLevel != minecraft.level || cachedResolvedDroneGameTime != minecraft.level.getGameTime()) {
            return false;
         } else if (!Objects.equals(cachedResolvedPlayerId, minecraft.player.getUUID())) {
            return false;
         } else if (!Objects.equals(cachedResolvedPreferredDroneId, preferredDroneId)) {
            return false;
         } else {
            return cachedResolvedDrone == null
               ? true
               : !cachedResolvedDrone.isRemoved()
                  && cachedResolvedDrone.isAlive()
                  && !cachedResolvedDrone.getUUID().equals(explodedDroneId)
                  && isDroneControlledByLocalPlayer(minecraft, cachedResolvedDrone);
         }
      } else {
         return false;
      }
   }

   static FpvDroneEntity resolveActiveControlledDrone(Minecraft minecraft) {
      if (minecraft != null && minecraft.player != null && minecraft.level != null) {
         ItemStack head = minecraft.player.getItemBySlot(EquipmentSlot.HEAD);
         UUID preferredDroneId = null;
         if (head.getItem() instanceof FpvGogglesItem) {
            preferredDroneId = FpvGogglesItem.getLinked(head).orElse(null);
         }

         if (preferredDroneId == null) {
            preferredDroneId = activeDrone;
         }

         if (minecraft.getCameraEntity() instanceof FpvDroneEntity cameraDrone
            && !cameraDrone.isRemoved()
            && cameraDrone.isAlive()
            && !cameraDrone.getUUID().equals(explodedDroneId)
            && isDroneControlledByLocalPlayer(minecraft, cameraDrone)) {
            return cacheResolvedDrone(minecraft, preferredDroneId, cameraDrone);
         } else if (isResolvedDroneCacheHit(minecraft, preferredDroneId)) {
            return cachedResolvedDrone;
         } else {
            FpvDroneEntity fallback = null;

            for (Entity entity : DroneEntityIndex.fpvs(minecraft.level)) {
               if (entity instanceof FpvDroneEntity drone
                  && !drone.isRemoved()
                  && drone.isAlive()
                  && !drone.getUUID().equals(explodedDroneId)
                  && isDroneControlledByLocalPlayer(minecraft, drone)) {
                  if (preferredDroneId != null && preferredDroneId.equals(drone.getUUID())) {
                     return cacheResolvedDrone(minecraft, preferredDroneId, drone);
                  }

                  if (fallback == null) {
                     fallback = drone;
                  }
               }
            }

            return cacheResolvedDrone(minecraft, preferredDroneId, fallback);
         }
      } else {
         return null;
      }
   }

   private static void stabilizeLocalPlayer(LocalPlayer player, FpvDroneEntity drone) {
      if (player != null && drone != null) {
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
}
