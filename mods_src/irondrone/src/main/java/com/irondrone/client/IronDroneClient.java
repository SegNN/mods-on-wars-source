package com.irondrone.client;


import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import com.irondrone.IronDrone;
import com.irondrone.LagWatch;
import com.irondrone.client.debug.UiScreenshots;
import com.irondrone.client.light.DynamicLights;
import com.irondrone.client.map.MapTileCache;
import com.irondrone.client.particle.ModParticleProviders;
import com.irondrone.client.particle.ParticleSorting;
import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.BukEntity;
import com.irondrone.entity.BukM3Entity;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.IrisTEntity;
import com.irondrone.entity.OsaEntity;
import com.irondrone.entity.PantsirEntity;
import com.irondrone.entity.PantsirSaEntity;
import com.irondrone.entity.PatriotEntity;
import com.irondrone.entity.RolandEntity;
import com.irondrone.entity.S300Entity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.TechnicalEntity;
import com.irondrone.entity.TorEntity;
import com.irondrone.entity.TorM2dtEntity;
import com.irondrone.entity.TorM2kmEntity;
import com.irondrone.mission.ClientKillLog;
import com.irondrone.mission.ClientTracks;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModMenus;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin.Model;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;

@Mod(
    value = "irondrone",
    dist = {Dist.CLIENT}
)
public class IronDroneClient {
    public IronDroneClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(DroneOperatorModel.LAYER, DroneOperatorModel::create);
            event.registerLayerDefinition(YolkaOperatorModel.LAYER, YolkaOperatorModel::create);
            event.registerLayerDefinition(ManpadsGunnerModel.LAYER, ManpadsGunnerModel::create);
            event.registerLayerDefinition(M2GunnerModel.LAYER, M2GunnerModel::create);
        });
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer player) {
                    player.addLayer(new FpvGearLayer(player, event.getEntityModels()));
                    player.addLayer(new YolkaPlayerLayer(player, event.getEntityModels()));
                }
            }
        });
        modBus.addListener(
            (EntityRenderersEvent.RegisterRenderers event) -> {
                event.registerEntityRenderer((EntityType)ModEntities.GERAN2.get(), ctx -> new MunitionRenderer(ctx, "geran2", true));
                event.registerEntityRenderer((EntityType)ModEntities.BANDEROL.get(), ctx -> new MunitionRenderer(ctx, "banderol", false));
                event.registerEntityRenderer((EntityType)ModEntities.STORM_SHADOW.get(), ctx -> new MunitionRenderer(ctx, "storm_shadow", false));
                event.registerEntityRenderer((EntityType)ModEntities.TAURUS.get(), ctx -> new MunitionRenderer(ctx, "taurus", false));
                event.registerEntityRenderer((EntityType)ModEntities.KH101.get(), ctx -> new MunitionRenderer(ctx, "kh101", false));
                event.registerEntityRenderer((EntityType)ModEntities.FP5.get(), ctx -> new MunitionRenderer(ctx, "fp5", true));
                event.registerEntityRenderer((EntityType)ModEntities.GERAN4.get(), ctx -> new MunitionRenderer(ctx, "geran4", true));
                event.registerEntityRenderer((EntityType)ModEntities.GERAN5.get(), ctx -> new MunitionRenderer(ctx, "geran5", true));
                event.registerEntityRenderer((EntityType)ModEntities.FP2.get(), ctx -> new MunitionRenderer(ctx, "fp2", true));
                event.registerEntityRenderer((EntityType)ModEntities.FP1.get(), ctx -> new MunitionRenderer(ctx, "fp1", true));
                event.registerEntityRenderer((EntityType)ModEntities.HORNET.get(), ctx -> new MunitionRenderer(ctx, "hornet", true));
                event.registerEntityRenderer((EntityType)ModEntities.P1_SUN.get(), ctx -> new MunitionRenderer(ctx, "p1_sun", true));
                event.registerEntityRenderer((EntityType)ModEntities.YOLKA.get(), ctx -> new MunitionRenderer(ctx, "yolka", true));
                event.registerEntityRenderer((EntityType)ModEntities.DRONE_OPERATOR.get(), DroneOperatorRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.YOLKA_OPERATOR.get(), YolkaOperatorRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.IGLA_GUNNER.get(), ManpadsGunnerRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.STINGER_GUNNER.get(), ManpadsGunnerRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.M2_GUNNER.get(), M2GunnerRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.PILOT_BODY.get(), PilotBodyRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.LANCET.get(), ctx -> new MunitionRenderer(ctx, "lancet", true));
                event.registerEntityRenderer((EntityType)ModEntities.ORION.get(), ctx -> new MunitionRenderer(ctx, "orion", false));
                event.registerEntityRenderer((EntityType)ModEntities.MQ9.get(), ctx -> new MunitionRenderer(ctx, "mq9", false));
                event.registerEntityRenderer((EntityType)ModEntities.STRELA10.get(), StrelaRenderers.Vehicle::new);
                event.registerEntityRenderer((EntityType)ModEntities.STRELA_MISSILE.get(), StrelaRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.TOR.get(), context -> new SamRenderer(context, SamRenderer.TOR, "tor", TorEntity.WHEEL_Z));
                event.registerEntityRenderer(
                    (EntityType)ModEntities.ROLAND.get(), context -> new SamRenderer(context, SamRenderer.ROLAND, "flarakpz", RolandEntity.WHEEL_Z)
                );
                event.registerEntityRenderer((EntityType)ModEntities.OSA.get(), context -> new SamRenderer(context, SamRenderer.OSA, "osa", OsaEntity.WHEEL_Z));
                event.registerEntityRenderer(
                    (EntityType)ModEntities.TOR_M2KM.get(), context -> new SamRenderer(context, SamRenderer.TOR_M2KM, "tor_m2km", TorM2kmEntity.WHEEL_Z)
                );
                event.registerEntityRenderer(
                    (EntityType)ModEntities.TOR_M2DT.get(), context -> new SamRenderer(context, SamRenderer.TOR_M2DT, "tor_m2dt", TorM2dtEntity.WHEEL_Z)
                );
                event.registerEntityRenderer(
                    (EntityType)ModEntities.PANTSIR_SA.get(),
                    context -> new SamRenderer(context, SamRenderer.PANTSIR_SA, "pantsir_sa", PantsirSaEntity.WHEEL_Z)
                );
                event.registerEntityRenderer((EntityType)ModEntities.BUK.get(), context -> new SamRenderer(context, SamRenderer.BUK, "buk", BukEntity.WHEEL_Z));
                event.registerEntityRenderer(
                    (EntityType)ModEntities.BUK_M3.get(), context -> new SamRenderer(context, SamRenderer.BUK_M3, "buk_m3", BukM3Entity.WHEEL_Z)
                );
                event.registerEntityRenderer(
                    (EntityType)ModEntities.IRIS_T.get(), context -> new SamRenderer(context, SamRenderer.IRIS_T, "iris_t", IrisTEntity.WHEEL_Z)
                );
                event.registerEntityRenderer((EntityType)ModEntities.IRIS_T_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer(
                    (EntityType)ModEntities.S300.get(), context -> new SamRenderer(context, SamRenderer.S300, "s300_5p85", S300Entity.WHEEL_Z)
                );
                event.registerEntityRenderer((EntityType)ModEntities.S300_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer(
                    (EntityType)ModEntities.PATRIOT.get(), context -> new SamRenderer(context, SamRenderer.PATRIOT, "patriot", PatriotEntity.WHEEL_Z)
                );
                event.registerEntityRenderer((EntityType)ModEntities.PATRIOT_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer(
                    (EntityType)ModEntities.PATRIOT_RADAR.get(),
                    ctx -> new WheeledRenderer<ArmyTruckEntity>(
                        ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "patriot_radar", WheeledRenderer.Rig.numbered(4))
                    )
                );
                event.registerEntityRenderer(
                    (EntityType)ModEntities.S300_RADAR.get(),
                    ctx -> new WheeledRenderer<ArmyTruckEntity>(
                        ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "s300_30n6", WheeledRenderer.Rig.numbered(4))
                    )
                );
                event.registerEntityRenderer((EntityType)ModEntities.BUK_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.BUK_M3_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.TOR_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.ROLAND_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.OSA_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.AVENGER.get(), AvengerRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.AVENGER_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.SU24M.get(), Su24mRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.SU25.get(), Su24mRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.TU95MS.get(), Su24mRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.S8_ROCKET.get(), JetOrdnanceRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.FAB250.get(), JetOrdnanceRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.KH25ML.get(), JetOrdnanceRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.F16.get(), Su24mRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.MK82.get(), JetOrdnanceRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.AIM9_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.AIM120_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.MIG29.get(), Su24mRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.R73_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.R27_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.FLARE.get(), FlareRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.CHAFF.get(), ChaffRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.JET_WING.get(), JetWingRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.GEPARD.get(), GepardRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.SHILKA.get(), ctx -> new GepardRenderer(ctx, GepardRenderer.SHILKA));
                event.registerEntityRenderer(
                    (EntityType)ModEntities.REPELLENT.get(),
                    ctx -> new WheeledRenderer<ArmyTruckEntity>(
                        ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "repellent", WheeledRenderer.Rig.numbered(4))
                    )
                );
                event.registerEntityRenderer((EntityType)ModEntities.LAUNCH_RAMP.get(), LaunchRampRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.LIGHT_RAMP.get(), ctx -> new LaunchRampRenderer(ctx, 0.5F));
                event.registerEntityRenderer((EntityType)ModEntities.TRENCH_JAMMER.get(), JammerRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.POLE21.get(), JammerRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.SIREN.get(), SirenRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.TUNGUSKA.get(), ctx -> new GepardRenderer(ctx, GepardRenderer.TUNGUSKA));
                event.registerEntityRenderer((EntityType)ModEntities.TUNGUSKA_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.DERIVATSIYA.get(), DerivatsiyaRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.IGLA_MISSILE.get(), ManpadsRenderers.Missile::new);
                event.registerEntityRenderer((EntityType)ModEntities.STINGER_MISSILE.get(), ManpadsRenderers.Missile::new);

                for (DeferredHolder<EntityType<?>, ? extends EntityType<? extends ArmyTruckEntity>> truck : List.of(
                    ModEntities.KAMAZ, ModEntities.KAMAZ_KP, ModEntities.KAMAZ_KASTA
                )) {
                    event.registerEntityRenderer(
                        (EntityType)truck.get(),
                        ctx -> new WheeledRenderer<ArmyTruckEntity>(
                            ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "kamaz43118", WheeledRenderer.Rig.KAMAZ)
                        )
                    );
                }

                event.registerEntityRenderer((EntityType)ModEntities.CONTAINER_CAMO.get(), ContainerRenderer::new);
                event.registerEntityRenderer((EntityType)ModEntities.SKYNEX.get(), ctx -> new WheeledRenderer<SkynexEntity>(ctx, new SkynexModel()));
                event.registerEntityRenderer((EntityType)ModEntities.HILUX_M2.get(), ctx -> new WheeledRenderer<TechnicalEntity>(ctx, new TechnicalModel()));
                event.registerEntityRenderer((EntityType)ModEntities.PANTSIR.get(), ctx -> new WheeledRenderer<PantsirEntity>(ctx, new PantsirModel()));
                event.registerEntityRenderer((EntityType)ModEntities.HIMARS.get(), ctx -> new WheeledRenderer<HimarsEntity>(ctx, new HimarsModel("himars", 3)));
                event.registerEntityRenderer(
                    (EntityType)ModEntities.HIMARS_ATACMS.get(), ctx -> new WheeledRenderer<HimarsEntity>(ctx, new HimarsModel("himars", 3))
                );
                event.registerEntityRenderer((EntityType)ModEntities.HIMARS_ROCKET.get(), ctx -> new HimarsModel.Rocket(ctx, "himars_rocket"));
                event.registerEntityRenderer((EntityType)ModEntities.ATACMS.get(), ctx -> new HimarsModel.Rocket(ctx, "atacms"));
                event.registerEntityRenderer(
                    (EntityType)ModEntities.TORNADO.get(), ctx -> new WheeledRenderer<HimarsEntity>(ctx, new HimarsModel("tornado", 4))
                );
                event.registerEntityRenderer((EntityType)ModEntities.TORNADO_ROCKET.get(), ctx -> new HimarsModel.Rocket(ctx, "tornado_rocket"));
                event.registerEntityRenderer((EntityType)ModEntities.TOS2.get(), ctx -> new WheeledRenderer<HimarsEntity>(ctx, new HimarsModel("tos2", 3)));
                event.registerEntityRenderer((EntityType)ModEntities.TOS2_ROCKET.get(), ctx -> new HimarsModel.Rocket(ctx, "himars_rocket"));
                event.registerEntityRenderer((EntityType)ModEntities.ISKANDER.get(), ctx -> HimarsModel.withMissiles(ctx, "iskander", 4));
                event.registerEntityRenderer((EntityType)ModEntities.ISKANDER_MISSILE.get(), ctx -> new HimarsModel.Rocket(ctx, "iskander_missile"));
                event.registerEntityRenderer((EntityType)ModEntities.NEPTUNE.get(), ctx -> HimarsModel.withMissiles(ctx, "neptune", 4));
                event.registerEntityRenderer((EntityType)ModEntities.NEPTUNE_MISSILE.get(), ctx -> new MunitionRenderer(ctx, "neptune_missile", false));
                event.registerEntityRenderer((EntityType)ModEntities.AKATSIYA.get(), ctx -> new HowitzerRenderer(ctx, HowitzerRenderer.AKATSIYA));
                event.registerEntityRenderer((EntityType)ModEntities.M109.get(), ctx -> new HowitzerRenderer(ctx, HowitzerRenderer.M109));
                event.registerEntityRenderer((EntityType)ModEntities.PZH2000.get(), ctx -> new HowitzerRenderer(ctx, HowitzerRenderer.PZH2000));
                event.registerEntityRenderer((EntityType)ModEntities.SHELL_152.get(), ctx -> new HowitzerRenderer.Shell(ctx, "shell_152"));
                event.registerEntityRenderer((EntityType)ModEntities.SHELL_155.get(), ctx -> new HowitzerRenderer.Shell(ctx, "shell_155"));
                event.registerEntityRenderer(
                    (EntityType)ModEntities.HMMWV.get(),
                    ctx -> new WheeledRenderer<ArmyTruckEntity>(ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "hmmwv", WheeledRenderer.Rig.CAR))
                );
                event.registerEntityRenderer(
                    (EntityType)ModEntities.TIGR.get(),
                    ctx -> new WheeledRenderer<ArmyTruckEntity>(ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "tigr", WheeledRenderer.Rig.CAR))
                );
                event.registerEntityRenderer(
                    (EntityType)ModEntities.TYPHOON.get(),
                    ctx -> new WheeledRenderer<ArmyTruckEntity>(ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "typhoon", WheeledRenderer.Rig.KAMAZ))
                );

                for (DeferredHolder<EntityType<?>, ? extends EntityType<? extends ArmyTruckEntity>> truck : List.of(
                    ModEntities.MAN, ModEntities.MAN_KP, ModEntities.MAN_TRML
                )) {
                    event.registerEntityRenderer(
                        (EntityType)truck.get(),
                        ctx -> new WheeledRenderer<ArmyTruckEntity>(
                            ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "man_hx77", WheeledRenderer.Rig.numbered(4))
                        )
                    );
                }

                event.registerEntityRenderer(
                    (EntityType)ModEntities.HEMTT_KP.get(),
                    ctx -> new WheeledRenderer<ArmyTruckEntity>(ctx, new WheeledRenderer.Model<>(e -> e.kind.model, "hemtt", WheeledRenderer.Rig.numbered(4)))
                );
            }
        );
        modBus.addListener(ModParticleProviders::register);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(IronDroneClient::xaeroInDevelopment));
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register((MenuType)ModMenus.STORE.get(), StoreScreen::new));
        StrelaSight.register(modBus);
        BlastFlash.register();
        MuzzleFlames.register();
        ShellFlight.register();
        GepardSight.register(modBus);
        M2Scope.register(modBus);
        FireControlSight.register();
        HowitzerSight.register(modBus);
        ManpadsClient.register(modBus);
        JetClient.register(modBus);
        LaptopClient.register(modBus);
        FpvHold.register(modBus);
        ManpadsHud.register(modBus);
        Notices.register(modBus);
        AirDefenceConsoleScreen.register();
        DynamicLights.register();
        SkyGlow.register();
        AirIntercepts.register();
        GroundFires.register();
        WreckBursts.register();
        Wind.register();
        NetCloth.register();
        DriverView.register(modBus);
        Boarding.register(modBus);
        SeatKeys.register(modBus);
        BukClient.register();
        SkynexPc.register(modBus);
        TechnicalClient.register();
        M2Brass.register();
        RoomAcoustics.register(modBus);
        FarDrones.register();
        FarBallistics.register();
        if (LagWatch.ON) {
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderFrameEvent.Pre event) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null && !mc.isPaused()) {
                    LagWatch.FRAME.begin();
                } else {
                    LagWatch.FRAME.skip();
                    if (mc.isPaused()) {
                        LagWatch.SERVER_TICK.skip();
                    }
                }
            });
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderFrameEvent.Post event) -> LagWatch.FRAME.end());
        }

        DroneWrecks.register();
        SeatedRiders.register();
        ThermalSight.register(modBus);
        BuildingGhost.register(modBus);
        OrionCameraView.register(modBus);
        HornetFpvView.register(modBus);
        FirePanelClient.register(modBus);
        Concussion.register(modBus);
        BakedModels.register(modBus);
        Glows.register(modBus);
        BlastLight.register(modBus);
        Fires.register(modBus);
        Smokes.register(modBus);
        Scorches.register(modBus);
        Pits.register();
        modBus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(new ModelPreload(() -> {
            BakedModels.clear();
            NetCloth.clear();
            LampLayers.clearLit();
            MeshLayer.clear();
            CockpitState.clear();
            DroneWrecks.clear();
            GlowMasks.clear();
            MarkingLayer.clear();
        })));
        TracerRenderer.register();
        LaunchClouds.register();
        GunHaze.register();
        PixelBlasts.register();
        SmokeTrails.register();
        ParticleSorting.register();
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> {
            if (event.getLevel().isClientSide() && event.getChunk() instanceof LevelChunk chunk) {
                MapTileCache.onChunkLoaded(chunk);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> MapTileCache.onClientTick());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> MapTileCache.onFrame());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientSounds.onClientTick());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ModParticleProviders.onClientTick());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> SirenSound.tick());
        NeoForge.EVENT_BUS
            .addListener((RenderHighlightEvent.Entity event) -> SirenOutline.draw(event.getTarget().getEntity(), event.getCamera(), event.getPoseStack(), event.getMultiBufferSource()));
        if (UiScreenshots.enabled()) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> UiScreenshots.onClientTick());
        }

        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            MapTileCache.onLoggingOut();
            ClientTracks.clear();
            ClientKillLog.clear();
            ClientSounds.clear();
            ModelShadows.clear();
            JetClient.clear();
            ClientAirPicture.clear();
            ConsoleLog.clear();
            AirDefenceConsoleScreen.forget();
        });
    }

    private static void xaeroInDevelopment() {
        if (!FMLEnvironment.production && ModList.get().isLoaded("xaeroworldmap")) {
            try {
                Class.forName("xaero.lib.platform.ClientOnlyServices", true, Thread.currentThread().getContextClassLoader());
            } catch (Throwable var1) {
                IronDrone.LOGGER.warn("Xaero's library services not found on the main thread either", var1);
            }
        }
    }
}
