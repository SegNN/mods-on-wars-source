package com.flpv.inbound.client;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.aim.Designator;
import com.flpv.inbound.client.cam.ProjectileCamera;
import com.flpv.inbound.client.far.FarRenderer;
import com.flpv.inbound.client.flight.FlightTracks;
import com.flpv.inbound.client.fx.BlastEffects;
import com.flpv.inbound.client.fx.BlastTime;
import com.flpv.inbound.client.fx.CameraShake;
import com.flpv.inbound.client.fx.Concussion;
import com.flpv.inbound.client.fx.Effects;
import com.flpv.inbound.client.fx.Exhaust;
import com.flpv.inbound.client.fx.FireSmoke;
import com.flpv.inbound.client.fx.FireWatch;
import com.flpv.inbound.client.fx.Flash;
import com.flpv.inbound.client.fx.Fragments;
import com.flpv.inbound.client.fx.FrontLitter;
import com.flpv.inbound.client.fx.GridEffects;
import com.flpv.inbound.client.fx.GroundShake;
import com.flpv.inbound.client.fx.layer.FxAtlas;
import com.flpv.inbound.client.fx.layer.FxLayer;
import com.flpv.inbound.client.fx.layer.PallPass;
import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.fx.particle.FxPool;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.client.hud.Alerts;
import com.flpv.inbound.client.hud.ClientFlights;
import com.flpv.inbound.client.hud.RadarScope;
import com.flpv.inbound.client.hud.StrikesHud;
import com.flpv.inbound.client.map.MapPlayers;
import com.flpv.inbound.client.map.MapTarget;
import com.flpv.inbound.client.map.TerrainTiles;
import com.flpv.inbound.client.nuclear.AnimalSilence;
import com.flpv.inbound.client.nuclear.ClientNuclear;
import com.flpv.inbound.client.nuclear.FlashMarksClient;
import com.flpv.inbound.client.nuclear.FlashMarksMesh;
import com.flpv.inbound.client.nuclear.Geiger;
import com.flpv.inbound.client.nuclear.NuclearMusic;
import com.flpv.inbound.client.nuclear.NukeArming;
import com.flpv.inbound.client.nuclear.NukeFlash;
import com.flpv.inbound.client.nuclear.NukeRenderer;
import com.flpv.inbound.client.nuclear.NukeSky;
import com.flpv.inbound.client.render.DebrisRenderer;
import com.flpv.inbound.client.render.FarModels;
import com.flpv.inbound.client.render.FixedLauncherRenderer;
import com.flpv.inbound.client.render.InterceptorRenderer;
import com.flpv.inbound.client.render.LauncherRenderer;
import com.flpv.inbound.client.render.LodDepth;
import com.flpv.inbound.client.render.PdaHands;
import com.flpv.inbound.client.render.SamRenderer;
import com.flpv.inbound.client.render.ScreenProjection;
import com.flpv.inbound.client.render.SpentBoosterRenderer;
import com.flpv.inbound.client.render.StrikeProjectileRenderer;
import com.flpv.inbound.client.render.SurfaceDamageRenderer;
import com.flpv.inbound.client.render.WeaponModels;
import com.flpv.inbound.client.replay.Replay;
import com.flpv.inbound.client.screen.MapScreen;
import com.flpv.inbound.client.screen.MwcRocketPda;
import com.flpv.inbound.client.sound.BlastSounds;
import com.flpv.inbound.client.sound.ClientSounds;
import com.flpv.inbound.client.sound.Envelopes;
import com.flpv.inbound.client.sound.OwnSources;
import com.flpv.inbound.client.sound.SoundFilters;
import com.flpv.inbound.compat.mc120.ClientTickEvent;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.compat.mc120.IPayloadContext;
import com.flpv.inbound.entity.DebrisEntity;
import com.flpv.inbound.entity.InterceptorEntity;
import com.flpv.inbound.entity.SpentBoosterEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.ClientHooks;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.PdaSurveyPackets;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.registry.ModBlockEntities;
import com.flpv.inbound.registry.ModBlocks;
import com.flpv.inbound.registry.ModEntities;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent.Block;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;

public final class InboundClient {
   private static final int UNLIT_TINT = 8158340;
   private static boolean nukeWarmed;

   public InboundClient(IEventBus var1, ModContainer var2) {
      var1.addListener(InboundClient::renderers);
      var1.addListener(WeaponModels::register);
      var1.addListener(WeaponModels::baked);
      var1.addListener(InboundClient::keys);
      var1.addListener(InboundClient::layers);
      var1.addListener(SoundFilters::onEngineLoad);
      var1.addListener(Fx::registerProviders);
      var1.addListener(FxLayer::registerShaders);
      var1.addListener(FarModels::registerShaders);
      var1.addListener(NukeRenderer::registerShaders);
      var1.addListener(InboundClient::reloadListeners);
      var1.addListener(InboundClient::blockColors);
      TerrainTiles.init(var1);
      LodDepth.init();
      var1.<net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent>addListener(var0 -> {
         VoxyIngest.init();
         if (VoxyIngest.available() && ModList.get().isLoaded("lss")) {
            LssVoxyWatch.subscribe();
         }
      });
      MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, InboundClient::preTick);
      MinecraftForge.EVENT_BUS.addListener(InboundClient::tick);
      MinecraftForge.EVENT_BUS.addListener(CameraShake::apply);
      MinecraftForge.EVENT_BUS.addListener(Designator::fov);
      MinecraftForge.EVENT_BUS.addListener(Designator::renderWorld);
      MinecraftForge.EVENT_BUS.addListener(Designator::hideHand);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, PdaHands::render);
      MinecraftForge.EVENT_BUS.addListener(InboundClient::scroll);
      MinecraftForge.EVENT_BUS.addListener(InboundClient::hideCrosshair);
      MinecraftForge.EVENT_BUS.addListener(InboundClient::login);
      MinecraftForge.EVENT_BUS.addListener(InboundClient::logout);
      MinecraftForge.EVENT_BUS.addListener(ClientNuclear::respawned);
      MinecraftForge.EVENT_BUS.addListener(ClientFlights::onJoin);
      MinecraftForge.EVENT_BUS.addListener(ClientFlights::onLeave);
      MinecraftForge.EVENT_BUS.addListener(ClientFlights::onLevelUnload);
      MinecraftForge.EVENT_BUS.addListener(ProjectileCamera::onLevelUnload);
      MinecraftForge.EVENT_BUS.addListener(ScreenProjection::capture);
      MinecraftForge.EVENT_BUS.addListener(NukeRenderer::render);
      MinecraftForge.EVENT_BUS.addListener(FlashMarksMesh::onSection);
      MinecraftForge.EVENT_BUS.addListener(FlashMarksClient::onChunkUnload);
      MinecraftForge.EVENT_BUS.addListener(FlashMarksClient::onLevelUnload);
      MinecraftForge.EVENT_BUS.addListener(FxLayer::render);
      MinecraftForge.EVENT_BUS.addListener(FxLayer::debugText);
      MinecraftForge.EVENT_BUS.addListener(NukeRenderer::renderRain);
      MinecraftForge.EVENT_BUS.addListener(NukeSky::fogColor);
      MinecraftForge.EVENT_BUS.addListener(NukeSky::fog);
      MinecraftForge.EVENT_BUS.addListener(SoundFilters::onSound);
      MinecraftForge.EVENT_BUS.addListener(SoundFilters::onStream);
      MinecraftForge.EVENT_BUS.addListener(OwnSources::frame);
      MinecraftForge.EVENT_BUS.addListener(OwnSources::onSource);
      MinecraftForge.EVENT_BUS.addListener(AnimalSilence::onPlay);
      MinecraftForge.EVENT_BUS.addListener(ProjectileCamera::angles);
      MinecraftForge.EVENT_BUS.addListener(ProjectileCamera::fov);
      MinecraftForge.EVENT_BUS.addListener(ProjectileCamera::movement);
      MinecraftForge.EVENT_BUS.addListener(ProjectileCamera::hideHand);
      MinecraftForge.EVENT_BUS.addListener(ProjectileCamera::click);
      ClientHooks.set(new InboundClient.Hooks());
   }

   private static void renderers(RegisterRenderers var0) {
      var0.registerEntityRenderer((EntityType)ModEntities.DRONE.get(), var0x -> new StrikeProjectileRenderer(var0x, ClientWeaponSpec.DRONE.airframe().model()));
      var0.registerEntityRenderer(
         (EntityType)ModEntities.CRUISE_MISSILE.get(), var0x -> new StrikeProjectileRenderer(var0x, ClientWeaponSpec.MISSILE.airframe().model())
      );
      var0.registerEntityRenderer(
         (EntityType)ModEntities.ROCKET.get(), var0x -> new StrikeProjectileRenderer(var0x, ClientWeaponSpec.ROCKET.airframe().model())
      );
      var0.registerEntityRenderer(
         (EntityType)ModEntities.LOITER.get(), var0x -> new StrikeProjectileRenderer(var0x, ClientWeaponSpec.LOITER.airframe().model())
      );
      var0.registerEntityRenderer(
         (EntityType)ModEntities.BOMBER.get(), var0x -> new StrikeProjectileRenderer(var0x, ClientWeaponSpec.BUNKER.airframe().model())
      );
      var0.registerEntityRenderer(
         (EntityType)ModEntities.BUNKER_BUSTER.get(), var0x -> new StrikeProjectileRenderer(var0x, ClientWeaponSpec.BUNKER.airframe(true).model())
      );
      var0.registerEntityRenderer((EntityType)ModEntities.ICBM.get(), var0x -> new StrikeProjectileRenderer(var0x, ClientWeaponSpec.NUKE.airframe().model()));
      var0.registerEntityRenderer((EntityType)ModEntities.DEBRIS.get(), DebrisRenderer::new);
      var0.registerEntityRenderer((EntityType)ModEntities.SURFACE_DAMAGE.get(), SurfaceDamageRenderer::new);
      var0.registerEntityRenderer((EntityType)ModEntities.LAUNCHER.get(), LauncherRenderer::new);
      var0.registerEntityRenderer((EntityType)ModEntities.SPENT_BOOSTER.get(), SpentBoosterRenderer::new);
      var0.registerEntityRenderer((EntityType)ModEntities.INTERCEPTOR.get(), InterceptorRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.FIXED_LAUNCHER.get(), FixedLauncherRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)ModBlockEntities.SAM.get(), SamRenderer::new);
   }

   private static void blockColors(Block var0) {
      var0.register(
         (var0x, var1, var2, var3) -> 8158340,
         ModBlocks.UNLIT
            .stream()
            .map(var0x -> (net.minecraft.world.level.block.Block)var0x.unlit().get())
            .toArray(net.minecraft.world.level.block.Block[]::new)
      );
   }

   private static void reloadListeners(RegisterClientReloadListenersEvent var0) {
      var0.registerReloadListener(FxAtlas.INSTANCE);
      var0.registerReloadListener(Envelopes.INSTANCE);
      var0.registerReloadListener(Concussion.RELOAD);
   }

   private static void keys(RegisterKeyMappingsEvent var0) {
      var0.register(Keys.FIRE);
      var0.register(Keys.CAMERA);
      var0.register(Keys.SECOND_KEY);
   }

   private static void layers(RegisterGuiOverlaysEvent var0) {
      var0.registerBelow(VanillaGuiOverlay.CROSSHAIR.id(), "concussion", overlay(Concussion::render));
      var0.registerBelow(VanillaGuiOverlay.CROSSHAIR.id(), "flash", overlay(Flash::render));
      var0.registerBelow(VanillaGuiOverlay.CROSSHAIR.id(), "nuke_flash", overlay(NukeFlash::render));
      var0.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "scope", overlay(Designator::renderHud));
      var0.registerAbove(VanillaGuiOverlay.TITLE_TEXT.id(), "alerts", overlay(Alerts::render));
      var0.registerAbove(VanillaGuiOverlay.SCOREBOARD.id(), "strikes", overlay(StrikesHud::render));
      var0.registerBelow(VanillaGuiOverlay.CROSSHAIR.id(), "projectile_camera", overlay(ProjectileCamera::render));
      var0.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "geiger", overlay(Geiger::render));
      var0.registerAbove(VanillaGuiOverlay.SCOREBOARD.id(), "radar_scope", overlay(RadarScope::render));
   }

   private static IGuiOverlay overlay(InboundClient.OverlayRenderer var0) {
      return (var1, var2, var3, var4, var5) -> var0.render(var2, new DeltaTracker(var3));
   }

   private static void entityTick(Entity var0) {
      if (var0.level().isClientSide) {
         if (var0 instanceof StrikeProjectile var1) {
            Exhaust.tick(var1);
         } else if (var0 instanceof DebrisEntity var2) {
            Exhaust.debris(var2);
         } else if (var0 instanceof SpentBoosterEntity var3) {
            Exhaust.spent(var3);
         } else if (var0 instanceof InterceptorEntity var4) {
            Exhaust.interceptor(var4);
         }
      }
   }

   private static void preTick(ClientTickEvent.Pre var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null && !var1.isPaused()) {
         BlastTime.advance();
      }
   }

   private static void tick(ClientTickEvent.Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level == null) {
         FxLayer.warmWhileLoading();
      }

      if (var1.level != null) {
         while (Keys.FIRE.consumeClick()) {
            Designator.fire();
         }

         while (Keys.CAMERA.consumeClick()) {
            ProjectileCamera.cycle();
         }

         while (Keys.SECOND_KEY.consumeClick()) {
            InboundNetwork.sendToServer(new C2S.NuclearKey());
         }

         Replay.tick();
         FlashMarksClient.tick();
         VoxyIngest.tick();
         if (!var1.isPaused()) {
            Designator.tick();
            ClientFlights.tick();
            TerrainTiles.tick();
            ProjectileCamera.tick();
            FlightTracks.tick();
            ClientSounds.tick();
            FarRenderer.tick();
            FxLayer.tick();
            SmokeGrid.tick();
            Vec3 var2 = var1.gameRenderer.getMainCamera().getPosition();
            FireWatch.tick(var1.level, (int)Math.floor(var2.x) >> 4, (int)Math.floor(var2.z) >> 4, var1.options.getEffectiveRenderDistance());
            FireSmoke.tick(var1.level);
            if (!var1.isPaused()) {
               FxPool.INSTANCE.tick(var1.level);
               Fragments.tick();
            }

            Effects.tick();
            CameraShake.tick(CameraShake.standing(var1.player));
            Flash.tick();
            Concussion.tick();
            Alerts.tick();
            RadarScope.tick();
            NukeArming.tick();
            ClientNuclear.tick();
         }
      }
   }

   private static void rewound() {
      ClientSounds.reset();
      FlightTracks.reset();
      FarRenderer.reset();
      SmokeGrid.reset();
      FireSmoke.reset();
      FxPool.INSTANCE.clear();
      Effects.clear();
      CameraShake.reset();
      Flash.reset();
      Concussion.reset();
      Alerts.reset();
      ClientNuclear.rewound();
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null && !var0.isPaused()) {
         var0.level.entitiesForRendering().forEach(InboundClient::entityTick);
      }
   }

   private static void scroll(MouseScrollingEvent var0) {
      if (Designator.isScoping() && var0.getScrollDelta() != 0.0) {
         Designator.scroll(var0.getScrollDelta());
         var0.setCanceled(true);
      }
   }

   private static void hideCrosshair(Pre var0) {
      if (var0.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())
         && (Designator.isScoping() || ProjectileCamera.isActive() && !ProjectileCamera.hasNuclearFeed())) {
         var0.setCanceled(true);
      }
   }

   private static void login(LoggingIn var0) {
      PallPass.prepare();
      VoxyIngest.login();
      if (!nukeWarmed) {
         nukeWarmed = true;
         Util.backgroundExecutor().execute(ClientNuclear::warm);
      }
   }

   private static void logout(LoggingOut var0) {
      resetSession();
   }

   public static void resetSession() {
      BlastTime.reset();
      ClientSounds.reset();
      FlightTracks.logout();
      FarRenderer.reset();
      SmokeGrid.reset();
      FireSmoke.reset();
      FxPool.INSTANCE.clear();
      FxLayer.reset();
      Fragments.reset();
      FrontLitter.reset();
      Effects.clear();
      CameraShake.reset();
      Flash.reset();
      Concussion.reset();
      Alerts.reset();
      ProjectileCamera.reset();
      ClientFlights.reset();
      NukeArming.cancel();
      Designator.reset();
      RadarScope.reset();
      ClientNuclear.reset();
      FlashMarksClient.reset();
      MapTarget.reset();
      MapPlayers.reset();
      MapScreen.reset();
      TerrainTiles.reset();
      Replay.reset();
   }

   private static final class Hooks implements ClientHooks {
      @Override
      public Player player() {
         return Minecraft.getInstance().player;
      }

      private static boolean ownBlasts() {
         return (Boolean)InboundConfig.CLIENT.blastEffects.get();
      }

      @Override
      public void blast(S2C.Blast var1) {
         Replay.event("blast", var1x -> {
            if (var1x) {
               var1.projectile().ifPresent(FlightTracks::impact);
               if (ownBlasts()) {
                  BlastEffects.blast(var1);
               }
            }
         });
      }

      @Override
      public void bunkerImpact(S2C.BunkerImpact var1) {
         Replay.event("bunker", var1x -> {
            if (var1x && ownBlasts()) {
               BlastEffects.bunkerImpact(var1);
            }
         });
      }

      @Override
      public void vent(S2C.Vent var1) {
         Replay.event("vent", var1x -> {
            if (var1x && ownBlasts()) {
               BlastEffects.vent(var1);
            }
         });
      }

      @Override
      public void fuelFire(S2C.FuelFire var1) {
         Replay.event("fuel", var1x -> {
            if (var1x && ownBlasts()) {
               BlastEffects.fuelFire(var1);
            }
         });
      }

      @Override
      public void collapse(S2C.Collapse var1) {
         Replay.event("collapse", var1x -> {
            if (var1x && ownBlasts()) {
               BlastEffects.collapse(var1);
            }
         });
      }

      @Override
      public void quake(S2C.Quake var1) {
         Replay.event(
            "quake",
            var1x -> {
               if (var1x && ownBlasts()) {
                  if (var1.source().isPresent()) {
                     S2C.Quake.Ground var2 = var1.source().get();
                     GroundShake.schedule(
                        var2.pos(), var2.model(), var2.gameTime(), var2.gameTime() ^ Double.doubleToLongBits(var2.pos().x + var2.pos().z)
                     );
                  } else {
                     CameraShake.quake(var1.ticks());
                     if (var1.rumble()) {
                        BlastSounds.quake();
                     }
                  }
               }
            }
         );
      }

      @Override
      public void siren(S2C.Siren var1) {
         Replay.event("siren", var1x -> {
            if (var1x) {
               Alerts.siren(var1);
            }
         });
      }

      @Override
      public void salvoStatus(S2C.SalvoStatus var1) {
         Alerts.salvo(var1);
      }

      @Override
      public void openRemote() {
         if (!Replay.active()) {
            MwcRocketPda.open();
         }
      }

      @Override
      public void pdaTiles(PdaSurveyPackets.Tiles var1) {
         if (Minecraft.getInstance().screen instanceof MwcRocketPda var3) {
            var3.acceptTerrain(var1);
         }
      }

      @Override
      public void cleared(S2C.Cleared var1) {
         LocalPlayer var2 = Minecraft.getInstance().player;
         if (var1.owner().isEmpty()) {
            Alerts.reset();
         } else if (var2 != null && var1.owner().get().equals(var2.getUUID())) {
            Alerts.salvoCancelled();
         }

         if (var1.nuclear()) {
            NuclearMusic.reset();
            ClientSounds.reset();
            FlightTracks.reset();
            ProjectileCamera.reset();
            NukeArming.cancel();
         } else {
            ClientSounds.cancelled(var1.projectiles());
            FlightTracks.cancelled(var1.projectiles());
            ProjectileCamera.cancelled(var1.projectiles());
         }
      }

      @Override
      public void nukeWarning(S2C.NukeWarning var1) {
         Replay.event("warning", var1x -> ClientNuclear.warning(var1, var1x));
      }

      @Override
      public void nukeDetonation(S2C.NukeDetonation var1) {
         Replay.event("nuke", var1x -> ClientNuclear.detonation(var1, var1x));
      }

      @Override
      public void nukeDebris(S2C.NukeDebris var1) {
         Replay.event("nuke_debris", var1x -> {
            if (var1x) {
               ClientNuclear.debris(var1);
            }
         });
      }

      @Override
      public void nukeFlashMarks(S2C.NukeFlashMarks var1) {
         FlashMarksClient.receive(var1);
      }

      @Override
      public void nukeSync(S2C.NukeSync var1) {
         ClientNuclear.sync(var1);
      }

      @Override
      public void radiation(S2C.Radiation var1) {
         ClientNuclear.radiation(var1);
      }

      @Override
      public void retinaScars(S2C.RetinaScars var1) {
         NukeFlash.scars(var1.scars());
      }

      @Override
      public void flights(S2C.Flights var1) {
         ClientFlights.update(var1);
      }

      @Override
      public void farFlights(S2C.FarFlights var1) {
         Replay.event("far", var1x -> {
            if (var1x) {
               FlightTracks.received(var1);
            }
         });
      }

      @Override
      public void mapPlayers(S2C.MapPlayers var1) {
         MapPlayers.received(var1);
      }

      @Override
      public void gridFailure(S2C.GridFailure var1) {
         Replay.event("grid", var1x -> {
            if (var1x) {
               GridEffects.failure(var1);
            }
         });
      }

      @Override
      public void gridDistrict(S2C.GridDistrict var1) {
         Replay.event("district", var1x -> {
            if (var1x) {
               GridEffects.district(var1);
            }
         });
      }

      @Override
      public void substation(BlockPos var1, boolean var2, boolean var3, float var4) {
         GridEffects.substation(var1, var2, var3, var4);
      }

      @Override
      public void intercept(S2C.Intercept var1) {
         Replay.event("intercept", var1x -> {
            if (var1x) {
               var1.target().ifPresent(FlightTracks::impact);
               BlastEffects.intercept(var1);
            }
         });
      }

      @Override
      public void voxyChunk(S2C.VoxyChunk var1) {
         VoxyIngest.accept(var1);
      }

      @Override
      public void lodBatchStart(S2C.LodBatchStart var1, IPayloadContext var2) {
         ClientLodBatches.start(var1, var2);
      }

      @Override
      public void lodBatchFinished(S2C.LodBatchFinished var1, IPayloadContext var2) {
         ClientLodBatches.finish(var1, var2);
      }

      @Override
      public void radarScope(S2C.RadarScope var1) {
         Replay.event("radar", var1x -> {
            if (var1x) {
               RadarScope.received(var1);
            }
         });
      }

      @Override
      public void replayTick(S2C.ReplayTick var1) {
         Replay.marker(var1.place(), var1.seeking(), InboundClient::rewound);
      }
   }

   @FunctionalInterface
   private interface OverlayRenderer {
      void render(GuiGraphics var1, DeltaTracker var2);
   }
}
