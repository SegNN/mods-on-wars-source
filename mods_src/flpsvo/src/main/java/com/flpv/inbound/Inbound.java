package com.flpv.inbound;

import com.flpv.inbound.client.InboundClient;
import com.flpv.inbound.command.InboundCommand;
import com.flpv.inbound.compat.DhChunks;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.compat.FlashbackReplay;
import com.flpv.inbound.compat.Forge120TickBridge;
import com.flpv.inbound.compat.VehicleCombat;
import com.flpv.inbound.compat.VoxyLods;
import com.flpv.inbound.defense.DefenseWorld;
import com.flpv.inbound.grid.Blackouts;
import com.flpv.inbound.grid.ChunkSaves;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.nuclear.MobPanic;
import com.flpv.inbound.nuclear.NuclearStrikes;
import com.flpv.inbound.nuclear.flash.FlashSync;
import com.flpv.inbound.nuclear.model.HobBlast;
import com.flpv.inbound.nuclear.radiation.RadiationTicker;
import com.flpv.inbound.nuclear.world.BlockResponse;
import com.flpv.inbound.nuclear.world.FarLods;
import com.flpv.inbound.nuclear.world.NuclearWorld;
import com.flpv.inbound.nuclear.world.NukeDiag;
import com.flpv.inbound.registry.Forge120AttachmentEvents;
import com.flpv.inbound.registry.ModBlockEntities;
import com.flpv.inbound.registry.ModBlocks;
import com.flpv.inbound.registry.ModCreativeTabs;
import com.flpv.inbound.registry.ModDataMaps;
import com.flpv.inbound.registry.ModEffects;
import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.registry.ModItems;
import com.flpv.inbound.registry.ModParticles;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.strike.ArrivalTickets;
import com.flpv.inbound.strike.FarFlights;
import com.flpv.inbound.strike.FlightStatus;
import com.flpv.inbound.strike.NuclearKeys;
import com.flpv.inbound.strike.PickHints;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.target.Sightings;
import com.flpv.inbound.util.StopDrain;
import com.flpv.inbound.util.TerrainSurvey;
import com.flpv.inbound.warhead.CraterFalls;
import com.flpv.inbound.warhead.FuelFires;
import com.flpv.inbound.warhead.SurfaceDamage;
import com.flpv.inbound.warhead.Warheads;
import com.flpv.inbound.work.StallWatch;
import com.flpv.inbound.work.WorkScheduler;
import com.mojang.logging.LogUtils;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent.NeighborNotifyEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.config.ModConfigEvent.Loading;
import net.minecraftforge.registries.DeferredRegister;
import org.slf4j.Logger;

public final class Inbound {
   public static final String MOD_ID = "flpv";
   public static final String CAMERA_KEY = "key.inbound.camera";
   public static final Logger LOG = LogUtils.getLogger();

   private Inbound() {
   }

   public static void init(IEventBus var0) {
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> new InboundClient(var0, ModLoadingContext.get().getActiveContainer()));

      for (DeferredRegister var2 : List.of(
         ModBlocks.REGISTER,
         ModBlockEntities.REGISTER,
         ModEntities.REGISTER,
         ModItems.REGISTER,
         ModSounds.REGISTER,
         ModParticles.REGISTER,
         ModCreativeTabs.REGISTER,
         ModEffects.REGISTER
      )) {
         var2.register(var0);
      }

      ModLoadingContext.get().registerConfig(Type.SERVER, InboundConfig.SERVER_SPEC, "flpv-inbound-server.toml");
      ModLoadingContext.get().registerConfig(Type.CLIENT, InboundConfig.CLIENT_SPEC, "flpv-inbound-client.toml");
      var0.addListener(Inbound::configLoaded);
      Util.backgroundExecutor().execute(HobBlast::warm);
      InboundNetwork.register();
      MinecraftForge.EVENT_BUS.addListener(ModDataMaps::register);
      MinecraftForge.EVENT_BUS.addListener(InboundCommand::register);
      MinecraftForge.EVENT_BUS.addListener(Forge120AttachmentEvents::stopped);
      MinecraftForge.EVENT_BUS.addListener(Forge120TickBridge::level);
      MinecraftForge.EVENT_BUS.addListener(Forge120TickBridge::server);
      MinecraftForge.EVENT_BUS.addListener(Forge120TickBridge::player);
      MinecraftForge.EVENT_BUS.addListener(Forge120TickBridge::client);
      MinecraftForge.EVENT_BUS.addListener(StrikeWorld::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(SurfaceDamage::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(FuelFires::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(VehicleCombat::tick);
      MinecraftForge.EVENT_BUS.addListener(VehicleCombat::join);
      MinecraftForge.EVENT_BUS.addListener(VehicleCombat::unload);
      MinecraftForge.EVENT_BUS.addListener(FuelFires::onChunkSent);
      MinecraftForge.EVENT_BUS.addListener(SurfaceDamage::onEntityJoin);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, SurfaceDamage::onPlace);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, SurfaceDamage::onBreak);
      MinecraftForge.EVENT_BUS.addListener(Sightings::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(DefenseWorld::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(TerrainSurvey::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(TerrainSurvey::onChunkUnload);
      MinecraftForge.EVENT_BUS.addListener(TerrainSurvey::onChunkLoad);
      MinecraftForge.EVENT_BUS.addListener(StrikeWorld::onServerStopping);
      MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent var0x) -> NuclearWorld.onServerStopping(var0x.getServer()));
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, StopDrain::onServerStopping);
      MinecraftForge.EVENT_BUS.addListener(FlightStatus::onServerTick);
      MinecraftForge.EVENT_BUS.addListener(FarFlights::onServerTick);
      MinecraftForge.EVENT_BUS.addListener(FlashbackReplay::onServerTick);
      MinecraftForge.EVENT_BUS.addListener(DhChunks::onServerStarting);
      MinecraftForge.EVENT_BUS.addListener(DhChunks::onServerStopped);
      MinecraftForge.EVENT_BUS.addListener(DhUpdates::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(VoxyLods::onServerTick);
      MinecraftForge.EVENT_BUS.addListener(VoxyLods::onLogout);
      MinecraftForge.EVENT_BUS.addListener(FarLods::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(PickHints::onPlayerTick);
      MinecraftForge.EVENT_BUS.addListener(ArrivalTickets::onLogin);
      MinecraftForge.EVENT_BUS.addListener(ArrivalTickets::onChangeDimension);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ArrivalTickets::onDeath);
      MinecraftForge.EVENT_BUS.addListener(ArrivalTickets::onClone);
      MinecraftForge.EVENT_BUS.addListener(ArrivalTickets::onRespawn);
      MinecraftForge.EVENT_BUS.addListener(ArrivalTickets::onLogout);
      MinecraftForge.EVENT_BUS.addListener(NuclearKeys::onLogout);
      MinecraftForge.EVENT_BUS.addListener(ArrivalTickets::onPlayerTick);
      MinecraftForge.EVENT_BUS.addListener(ArrivalTickets::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(CraterFalls::onEntityJoin);
      MinecraftForge.EVENT_BUS.addListener(MobPanic::onJoin);
      MinecraftForge.EVENT_BUS.addListener(NuclearStrikes::onChunkLoad);
      MinecraftForge.EVENT_BUS.addListener(NuclearStrikes::onChunkUnload);
      MinecraftForge.EVENT_BUS.addListener(NuclearStrikes::onEntityJoin);
      MinecraftForge.EVENT_BUS.addListener(NuclearStrikes::onChunkSent);
      MinecraftForge.EVENT_BUS.addListener(FlashSync::onChunkSent);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, true, NeighborNotifyEvent.class, FlashSync::onNeighborNotify);
      MinecraftForge.EVENT_BUS.addListener(FlashSync::onLevelTick);
      MinecraftForge.EVENT_BUS.addListener(NuclearStrikes::onLogin);
      MinecraftForge.EVENT_BUS.addListener(NuclearStrikes::onChangeDimension);
      MinecraftForge.EVENT_BUS.addListener(NuclearStrikes::onRespawn);
      MinecraftForge.EVENT_BUS.addListener(RadiationTicker::onHeal);
      MinecraftForge.EVENT_BUS.addListener(BlockResponse::onTagsUpdated);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, WorkScheduler::onServerTickPre);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, WorkScheduler::onLevelTickPre);
      MinecraftForge.EVENT_BUS.addListener(WorkScheduler::onServerTick);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, WorkScheduler::onServerTickEnd);
      MinecraftForge.EVENT_BUS.addListener(StallWatch::onTickPre);
      MinecraftForge.EVENT_BUS.addListener(StallWatch::onTickPost);
      if (NukeDiag.ON) {
         MinecraftForge.EVENT_BUS.addListener(NukeDiag::onTickPre);
         MinecraftForge.EVENT_BUS.addListener(NukeDiag::onTickPost);
      }

      MinecraftForge.EVENT_BUS.addListener(Blackouts::onChunkLoad);
      MinecraftForge.EVENT_BUS.addListener(Blackouts::onChunkUnload);
      MinecraftForge.EVENT_BUS.addListener(Blackouts::onExplosion);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, Warheads::onDetonate);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, VehicleCombat::externalExplosion);
      MinecraftForge.EVENT_BUS.addListener(Blackouts::onBlockPlaced);
      MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ChunkSaves::onSave);
      MinecraftForge.EVENT_BUS.addListener(ChunkSaves::onLoad);
   }

   public static ResourceLocation id(String var0) {
      return new ResourceLocation("flpv", var0);
   }

   private static void configLoaded(Loading var0) {
      if (var0.getConfig().getSpec() == InboundConfig.SERVER_SPEC && (Integer)InboundConfig.SERVER.nukeLimitRevision.get() < 2) {
         if ((Integer)InboundConfig.SERVER.nukeMaxYield.get() == 15) {
            InboundConfig.SERVER.nukeMaxYield.set(25);
         }

         InboundConfig.SERVER.nukeLimitRevision.set(2);
         var0.getConfig().save();
      }
   }
}
