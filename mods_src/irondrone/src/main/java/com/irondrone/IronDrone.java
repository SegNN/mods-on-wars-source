package com.irondrone;


import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import com.irondrone.entity.AirDefenceWatch;
import com.irondrone.entity.AloftSaves;
import com.irondrone.entity.Ballistics;
import com.irondrone.entity.BlastConcussion;
import com.irondrone.entity.BlastPressure;
import com.irondrone.entity.BlastWave;
import com.irondrone.entity.Destruction;
import com.irondrone.entity.DroneOperatorEntity;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.entity.PilotBodyEntity;
import com.irondrone.item.ManpadsItem;
import com.irondrone.mission.BatteryOrders;
import com.irondrone.mission.JamWatch;
import com.irondrone.mission.JetWatch;
import com.irondrone.mission.OrionCamera;
import com.irondrone.mission.RadarWatch;
import com.irondrone.mission.SalvoScheduler;
import com.irondrone.mission.SquadCommands;
import com.irondrone.mission.Squads;
import com.irondrone.mission.Supplies;
import com.irondrone.network.AirDefenceReportPayload;
import com.irondrone.network.AirPicturePayload;
import com.irondrone.network.AirburstPayload;
import com.irondrone.network.BallisticGonePayload;
import com.irondrone.network.BallisticOrderPayload;
import com.irondrone.network.BatteryOrderPayload;
import com.irondrone.network.BlastShardsPayload;
import com.irondrone.network.BuildingTurnPayload;
import com.irondrone.network.BukOrderPayload;
import com.irondrone.network.CameraPayload;
import com.irondrone.network.CameraWatchPayload;
import com.irondrone.network.CarryReleasePayload;
import com.irondrone.network.CollapsePayload;
import com.irondrone.network.CommandPostPayload;
import com.irondrone.network.ConcussionPayload;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.network.DroneCoursePayload;
import com.irondrone.network.F16RadarPayload;
import com.irondrone.network.FallMarkPayload;
import com.irondrone.network.FarDronesPayload;
import com.irondrone.network.FireMissionPayload;
import com.irondrone.network.FragmentsPayload;
import com.irondrone.network.GunLeadPayload;
import com.irondrone.network.HornetControlPayload;
import com.irondrone.network.ImpactPayload;
import com.irondrone.network.JammersPayload;
import com.irondrone.network.JetControlPayload;
import com.irondrone.network.JetFirePayload;
import com.irondrone.network.JetsPayload;
import com.irondrone.network.KillLogPayload;
import com.irondrone.network.KillLogRequestPayload;
import com.irondrone.network.LaunchPayload;
import com.irondrone.network.LauncherAimPayload;
import com.irondrone.network.LoadRailsPayload;
import com.irondrone.network.ManpadsPayload;
import com.irondrone.network.MarkingsPayload;
import com.irondrone.network.MassLaunchPayload;
import com.irondrone.network.OperatorPayload;
import com.irondrone.network.PostCoursePayload;
import com.irondrone.network.PostJetPayload;
import com.irondrone.network.PostLinkPayload;
import com.irondrone.network.PostListPayload;
import com.irondrone.network.PostRemotePayload;
import com.irondrone.network.RadarContactsPayload;
import com.irondrone.network.RadarScopePayload;
import com.irondrone.network.SamContactsPayload;
import com.irondrone.network.SavePlanPayload;
import com.irondrone.network.SetCarryPayload;
import com.irondrone.network.SirenAlertsPayload;
import com.irondrone.network.SitesPayload;
import com.irondrone.network.SquadActionPayload;
import com.irondrone.network.SquadPayload;
import com.irondrone.network.StrelaCommandPayload;
import com.irondrone.network.TrackPayload;
import com.irondrone.registry.ModComponents;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModMenus;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import com.irondrone.registry.ModTabs;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod("irondrone")
public class IronDrone {
    public static final String MODID = "irondrone";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IronDrone(IEventBus modBus, ModContainer container) {
        ModComponents.REGISTRY.register(modBus);
        ModEntities.REGISTRY.register(modBus);
        ModItems.REGISTRY.register(modBus);
        ModMenus.REGISTRY.register(modBus);
        ModParticles.REGISTRY.register(modBus);
        ModSounds.REGISTRY.register(modBus);
        ModTabs.REGISTRY.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put((EntityType)ModEntities.DRONE_OPERATOR.get(), DroneOperatorEntity.createAttributes().build());
            event.put((EntityType)ModEntities.YOLKA_OPERATOR.get(), DroneOperatorEntity.createAttributes().build());
            event.put((EntityType)ModEntities.IGLA_GUNNER.get(), DroneOperatorEntity.createAttributes().build());
            event.put((EntityType)ModEntities.M2_GUNNER.get(), DroneOperatorEntity.createAttributes().build());
            event.put((EntityType)ModEntities.STINGER_GUNNER.get(), DroneOperatorEntity.createAttributes().build());
            event.put((EntityType)ModEntities.PILOT_BODY.get(), PilotBodyEntity.createAttributes().build());
        });
        if (LagWatch.ON) {
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ServerTickEvent.Pre event) -> LagWatch.SERVER_TICK.begin());
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerTickEvent.Post event) -> LagWatch.SERVER_TICK.end());
            NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> LagWatch.SERVER_TICK.skip());
        }

        NeoForge.EVENT_BUS.addListener(MapFiles::onServerStarting);
        NeoForge.EVENT_BUS.addListener(MapFiles::onServerStopping);
        NeoForge.EVENT_BUS.addListener(SalvoScheduler::onServerTick);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
            GroundVehicle.forgetCrushable();
            BlastWave.forget();
        });
        NeoForge.EVENT_BUS.addListener(SquadCommands::register);
        NeoForge.EVENT_BUS.addListener(SquadCommands::onLogin);
        NeoForge.EVENT_BUS.addListener(Ballistics::onServerTick);
        NeoForge.EVENT_BUS.addListener(BlastWave::onServerTick);
        NeoForge.EVENT_BUS.addListener(BlastPressure::onDetonate);
        NeoForge.EVENT_BUS.addListener(BlastConcussion::onDetonate);
        NeoForge.EVENT_BUS.addListener(Destruction::onDetonate);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BlastPressure::onDetonateLast);
        NeoForge.EVENT_BUS.addListener(Destruction::onServerTick);
        NeoForge.EVENT_BUS.addListener(Destruction::onLeave);
        NeoForge.EVENT_BUS.addListener(Ballistics::onProjectileImpact);
        NeoForge.EVENT_BUS.addListener(MunitionChunkLoader::onServerTick);
        NeoForge.EVENT_BUS.addListener(AloftSaves::onServerStarted);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, AloftSaves::onServerStopping);
        NeoForge.EVENT_BUS.addListener(BatteryOrders::onServerTick);
        NeoForge.EVENT_BUS.addListener(AirDefenceWatch::onServerTick);
        NeoForge.EVENT_BUS.addListener(Supplies::onServerTick);
        NeoForge.EVENT_BUS.addListener(Supplies::onJoin);
        NeoForge.EVENT_BUS.addListener(Supplies::onLeave);
        NeoForge.EVENT_BUS.addListener(RadarWatch::onServerTick);
        NeoForge.EVENT_BUS.addListener(RadarWatch::onServerStopping);
        NeoForge.EVENT_BUS.addListener(JamWatch::onServerTick);
        NeoForge.EVENT_BUS.addListener(JamWatch::onServerStopping);
        NeoForge.EVENT_BUS.addListener(JetWatch::onServerTick);
        NeoForge.EVENT_BUS.addListener(JetWatch::onServerStopping);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> FarDronesPayload.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> Squads.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener(SalvoScheduler::onServerStopping);
        NeoForge.EVENT_BUS.addListener(OrionCamera::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(OrionCamera::onStopTracking);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (!event.getEntity().level().isClientSide) {
                ManpadsItem.aimTick(event.getEntity());
            }
        });
        NeoForge.EVENT_BUS.addListener(ManpadsItem::onStartTracking);
        NeoForge.EVENT_BUS.addListener(ManpadsItem::onLogout);
        NeoForge.EVENT_BUS.addListener(OrionCamera::onLogin);
        NeoForge.EVENT_BUS.addListener(OrionCamera::onLogout);
        modBus.addListener((RegisterTicketControllersEvent event) -> event.register(MunitionChunkLoader.TICKETS));
        modBus.addListener(
            (RegisterPayloadHandlersEvent event) -> event.registrar("25")
                .playToServer(LaunchPayload.TYPE, LaunchPayload.STREAM_CODEC, LaunchPayload::handle)
                .playToServer(ManpadsPayload.TYPE, ManpadsPayload.STREAM_CODEC, ManpadsPayload::handle)
                .playToServer(FireMissionPayload.TYPE, FireMissionPayload.STREAM_CODEC, FireMissionPayload::handle)
                .playToServer(BukOrderPayload.TYPE, BukOrderPayload.STREAM_CODEC, BukOrderPayload::handle)
                .playToServer(BatteryOrderPayload.TYPE, BatteryOrderPayload.STREAM_CODEC, BatteryOrderPayload::handle)
                .playToServer(BallisticOrderPayload.TYPE, BallisticOrderPayload.STREAM_CODEC, BallisticOrderPayload::handle)
                .playToServer(HornetControlPayload.TYPE, HornetControlPayload.STREAM_CODEC, HornetControlPayload::handle)
                .playToServer(GunLeadPayload.TYPE, GunLeadPayload.STREAM_CODEC, GunLeadPayload::handle)
                .playToServer(JetControlPayload.TYPE, JetControlPayload.STREAM_CODEC, JetControlPayload::handle)
                .playToServer(JetFirePayload.TYPE, JetFirePayload.STREAM_CODEC, JetFirePayload::handle)
                .playToServer(CameraPayload.TYPE, CameraPayload.STREAM_CODEC, CameraPayload::handle)
                .playToServer(CarryReleasePayload.TYPE, CarryReleasePayload.STREAM_CODEC, CarryReleasePayload::handle)
                .playToServer(PostCoursePayload.TYPE, PostCoursePayload.STREAM_CODEC, PostCoursePayload::handle)
                .playToServer(PostJetPayload.TYPE, PostJetPayload.STREAM_CODEC, PostJetPayload::handle)
                .playToServer(DroneCoursePayload.TYPE, DroneCoursePayload.STREAM_CODEC, DroneCoursePayload::handle)
                .playToServer(LoadRailsPayload.TYPE, LoadRailsPayload.STREAM_CODEC, LoadRailsPayload::handle)
                .playToServer(SetCarryPayload.TYPE, SetCarryPayload.STREAM_CODEC, SetCarryPayload::handle)
                .playToServer(SquadActionPayload.TYPE, SquadActionPayload.STREAM_CODEC, SquadActionPayload::handle)
                .playToServer(SavePlanPayload.TYPE, SavePlanPayload.STREAM_CODEC, SavePlanPayload::handle)
                .playToServer(KillLogRequestPayload.TYPE, KillLogRequestPayload.STREAM_CODEC, KillLogRequestPayload::handle)
                .playToClient(KillLogPayload.TYPE, KillLogPayload.STREAM_CODEC, KillLogPayload::handle)
                .playToServer(MassLaunchPayload.TYPE, MassLaunchPayload.STREAM_CODEC, MassLaunchPayload::handle)
                .playToServer(StrelaCommandPayload.TYPE, StrelaCommandPayload.STREAM_CODEC, StrelaCommandPayload::handle)
                .playToServer(OperatorPayload.TYPE, OperatorPayload.STREAM_CODEC, OperatorPayload::handle)
                .playToServer(BuildingTurnPayload.TYPE, BuildingTurnPayload.STREAM_CODEC, BuildingTurnPayload::handle)
                .playToServer(CommandPostPayload.TYPE, CommandPostPayload.STREAM_CODEC, CommandPostPayload::handle)
                .playToServer(MarkingsPayload.TYPE, MarkingsPayload.STREAM_CODEC, MarkingsPayload::handle)
                .playToClient(AirPicturePayload.TYPE, AirPicturePayload.STREAM_CODEC, AirPicturePayload::handle)
                .playToClient(SitesPayload.TYPE, SitesPayload.STREAM_CODEC, SitesPayload::handle)
                .playToClient(TrackPayload.TYPE, TrackPayload.STREAM_CODEC, TrackPayload::handle)
                .playToClient(FarDronesPayload.TYPE, FarDronesPayload.STREAM_CODEC, FarDronesPayload::handle)
                .playToClient(DistantSoundPayload.TYPE, DistantSoundPayload.STREAM_CODEC, DistantSoundPayload::handle)
                .playToClient(CameraWatchPayload.TYPE, CameraWatchPayload.STREAM_CODEC, CameraWatchPayload::handle)
                .playToClient(ConcussionPayload.TYPE, ConcussionPayload.STREAM_CODEC, ConcussionPayload::handle)
                .playToClient(FallMarkPayload.TYPE, FallMarkPayload.STREAM_CODEC, FallMarkPayload::handle)
                .playToClient(BallisticGonePayload.TYPE, BallisticGonePayload.STREAM_CODEC, BallisticGonePayload::handle)
                .playToClient(FragmentsPayload.TYPE, FragmentsPayload.STREAM_CODEC, FragmentsPayload::handle)
                .playToClient(AirburstPayload.TYPE, AirburstPayload.STREAM_CODEC, AirburstPayload::handle)
                .playToClient(ImpactPayload.TYPE, ImpactPayload.STREAM_CODEC, ImpactPayload::handle)
                .playToClient(CollapsePayload.TYPE, CollapsePayload.STREAM_CODEC, CollapsePayload::handle)
                .playToClient(BlastShardsPayload.TYPE, BlastShardsPayload.STREAM_CODEC, BlastShardsPayload::handle)
                .playToClient(AirDefenceReportPayload.TYPE, AirDefenceReportPayload.STREAM_CODEC, AirDefenceReportPayload::handle)
                .playToClient(RadarContactsPayload.TYPE, RadarContactsPayload.STREAM_CODEC, RadarContactsPayload::handle)
                .playToServer(PostRemotePayload.TYPE, PostRemotePayload.STREAM_CODEC, PostRemotePayload::handle)
                .playToClient(PostListPayload.TYPE, PostListPayload.STREAM_CODEC, PostListPayload::handle)
                .playToClient(PostLinkPayload.TYPE, PostLinkPayload.STREAM_CODEC, PostLinkPayload::handle)
                .playToClient(SirenAlertsPayload.TYPE, SirenAlertsPayload.STREAM_CODEC, SirenAlertsPayload::handle)
                .playToClient(RadarScopePayload.TYPE, RadarScopePayload.STREAM_CODEC, RadarScopePayload::handle)
                .playToClient(SamContactsPayload.TYPE, SamContactsPayload.STREAM_CODEC, SamContactsPayload::handle)
                .playToClient(SquadPayload.TYPE, SquadPayload.STREAM_CODEC, SquadPayload::handle)
                .playToClient(JammersPayload.TYPE, JammersPayload.STREAM_CODEC, JammersPayload::handle)
                .playToClient(JetsPayload.TYPE, JetsPayload.STREAM_CODEC, JetsPayload::handle)
                .playToClient(LauncherAimPayload.TYPE, LauncherAimPayload.STREAM_CODEC, LauncherAimPayload::handle)
                .playToClient(F16RadarPayload.TYPE, F16RadarPayload.STREAM_CODEC, F16RadarPayload::handle)
        );
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("irondrone", path);
    }
}
