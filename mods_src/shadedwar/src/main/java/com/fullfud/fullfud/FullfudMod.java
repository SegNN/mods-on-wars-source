package com.fullfud.fullfud;

import com.fullfud.fullfud.client.CameraDroneClient;
import com.fullfud.fullfud.client.ExploredTerrain;
import com.fullfud.fullfud.client.FpvClientHandler;
import com.fullfud.fullfud.client.ShahedClientHandler;
import com.fullfud.fullfud.client.particle.Fp5ClientVfx;
import com.fullfud.fullfud.client.sound.ConcussionEffect;
import com.fullfud.fullfud.client.sound.Fp5SoundHandler;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.core.FullfudCreativeTabs;
import com.fullfud.fullfud.core.FullfudGameRules;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.IvfVehicleCompat;
import com.fullfud.fullfud.core.ModLog;
import com.fullfud.fullfud.core.command.ShadedWarCommands;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.fullfud.fullfud.core.config.FullfudServerConfig;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

@Mod("fullfud")
public class FullfudMod {
   public static final String MOD_ID = "fullfud";

   public FullfudMod() {
      ModLoadingContext.get().registerConfig(Type.CLIENT, FullfudClientConfig.SPEC);
      ModLoadingContext.get().registerConfig(Type.SERVER, FullfudServerConfig.SPEC);
      IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
      GeckoLib.initialize();
      FullfudGameRules.init();
      FullfudRegistries.register(modEventBus);
      FullfudCreativeTabs.register(modEventBus);
      MinecraftForge.EVENT_BUS.addListener(ShadedWarCommands::register);
      modEventBus.addListener(this::onCommonSetup);
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         modEventBus.addListener(this::onClientSetup);
         modEventBus.addListener(VfxRenderPipeline::registerShaders);
         FpvClientHandler.registerClientEvents(modEventBus);
         ShahedClientHandler.registerClientEvents(modEventBus);
         CameraDroneClient.registerClientEvents(modEventBus);
      });
   }

   private void onCommonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(() -> {
         FullfudNetwork.init();
         IvfVehicleCompat.registerWarheads();
         ModLog.startup();
      });
   }

   private void onClientSetup(FMLClientSetupEvent event) {
      FpvClientHandler.onClientSetup(event);
      ShahedClientHandler.onClientSetup(event);
      CameraDroneClient.onClientSetup();
      ExploredTerrain.register();
      Fp5SoundHandler.init(event);
      Fp5ClientVfx.init(event);
      MinecraftForge.EVENT_BUS.addListener(ConcussionEffect::onCameraAngles);
      MinecraftForge.EVENT_BUS.addListener(ConcussionEffect::onComputeFov);
   }
}
