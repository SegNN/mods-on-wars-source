package ivf.forge;

import ivf.forge.aircraft.Su25Registry;
import ivf.forge.aircraft.ah1z.Ah1zRegistry;
import ivf.forge.aircraft.airfield.AirfieldRegistry;
import ivf.forge.aircraft.f16.F16Registry;
import ivf.forge.aircraft.frame.AircraftWarnings;
import ivf.forge.aircraft.loadout.LoadoutItems;
import ivf.forge.aircraft.mi8.Mi8Registry;
import ivf.forge.aircraft.preflight.PreflightItems;
import ivf.forge.client.ClientSettingsScreen;
import ivf.forge.client.RiderKnockdownClient;
import ivf.forge.client.launcher.LauncherEffects;
import ivf.forge.client.particle.OilFireEffects;
import ivf.forge.fire.OilFires;
import ivf.forge.launcher.LauncherNetwork;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.vehicle.BulletArmour;
import ivf.forge.vehicle.C4Compat;
import ivf.forge.vehicle.FarVehicles;
import ivf.forge.vehicle.FlipBackNetwork;
import ivf.forge.vehicle.HandNetwork;
import ivf.forge.vehicle.InspectionNetwork;
import ivf.forge.vehicle.PaintNetwork;
import ivf.forge.vehicle.RiderKnockdown;
import ivf.forge.vehicle.StandingNetwork;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleFlipJobs;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleParticleTypes;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.WeaponItems;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.forge.vehicle.WelderService;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Spec;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldConfig;
import java.util.List;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("ivf")
public final class IvfForge {
   public IvfForge() {
      ModLoadingContext.get().registerConfig(Type.CLIENT, IvfClientConfig.SPEC);
      ModLoadingContext.get().registerConfig(Type.SERVER, IvfServerConfig.SPEC);
      if (FMLEnvironment.dist.isClient()) {
         ClientSettingsScreen.registerConfigScreen();
      }

      if (FMLEnvironment.dist.isClient()) {
         RiderKnockdownClient.install();
      }

      if (FMLEnvironment.dist.isClient()) {
         LauncherEffects.install();
      }

      if (FMLEnvironment.dist.isClient()) {
         OilFireEffects.install();
      }

      MinecraftForge.EVENT_BUS.addListener(ForgeCollisionScene::levelUnloaded);
      BulletArmour.register();
      VehicleRegistry.register(FMLJavaModLoadingContext.get().getModEventBus());
      VehicleParticleTypes.register(FMLJavaModLoadingContext.get().getModEventBus());
      WeaponItems.register(FMLJavaModLoadingContext.get().getModEventBus());
      LauncherRegistry.register(FMLJavaModLoadingContext.get().getModEventBus());
      VehicleNetwork.register();
      TrackedNetwork.register();
      WeaponNetwork.register();
      VehicleAudioNetwork.register();
      AircraftWarnings.register();
      InspectionNetwork.register();
      WelderService.register();
      FlipBackNetwork.register();
      LoadoutItems.register(FMLJavaModLoadingContext.get().getModEventBus());
      StandingNetwork.register();
      HandNetwork.register();
      PaintNetwork.register();
      RiderKnockdown.register();
      LauncherNetwork.register();
      OilFires.register();
      ClientReports.register();
      FarVehicles.register();
      Su25Registry.register(FMLJavaModLoadingContext.get().getModEventBus());
      Ah1zRegistry.register(FMLJavaModLoadingContext.get().getModEventBus());
      Mi8Registry.register(FMLJavaModLoadingContext.get().getModEventBus());
      F16Registry.register(FMLJavaModLoadingContext.get().getModEventBus());
      AirfieldRegistry.register(FMLJavaModLoadingContext.get().getModEventBus());
      PreflightItems.register(FMLJavaModLoadingContext.get().getModEventBus());
      FMLJavaModLoadingContext.get().getModEventBus().addListener(IvfForge::prepareBuiltInGeometry);
      FMLJavaModLoadingContext.get().getModEventBus().<net.minecraftforge.fml.event.config.ModConfigEvent>addListener(event -> {
         if (event.getConfig().getSpec() == IvfServerConfig.SPEC) {
            VehicleFlipJobs.configure();
         }
      });
   }

   private static void prepareBuiltInGeometry(FMLCommonSetupEvent event) {
      event.enqueueWork(
         () -> {
            C4Compat.registerIfPresent();
            HumveeSpec.definition("builtin/preload");
            Bmp2Spec.solids();
            Bmp2Spec.loop();
            HumveeSpec.definition("builtin/preload-m939", HumveeVariant.M939);
            HumveeSpec.definition("builtin/preload-toyota", HumveeVariant.TOYOTA);

            for (HumveeVariant civil : List.of(
               HumveeVariant.SCOUT,
               HumveeVariant.MERC230,
               HumveeVariant.FORDMUSTANG69,
               HumveeVariant.QUAD,
               HumveeVariant.UAZ469,
               HumveeVariant.UAZ452,
               HumveeVariant.VAZ2107,
               HumveeVariant.PAZ3205,
               HumveeVariant.GAZELLE,
               HumveeVariant.LANDCRUISER,
               HumveeVariant.SUBURBAN
            )) {
               HumveeSpec.definition("builtin/preload-" + civil.id(), civil);
            }

            for (HumveeVariant army : List.of(
               HumveeVariant.BRDM2,
               HumveeVariant.URAL4320,
               HumveeVariant.BTR80UP,
               HumveeVariant.URAL4320_S60,
               HumveeVariant.KAMAZ4350,
               HumveeVariant.SCORPION_AGS,
               HumveeVariant.SCORPION_KORD,
               HumveeVariant.BM21,
               HumveeVariant.HIMARS
            )) {
               HumveeSpec.definition("builtin/preload-" + army.id(), army);
            }

            try (
               PhysicsWorld world = new PhysicsWorld(WorldConfig.vehicle());
               HumveeRig rig = new HumveeRig(world, "builtin/preload", Vec3.ZERO, Quat.IDENTITY);
            ) {
               if (rig.bodies().size() != 16) {
                  throw new IllegalStateException("Incomplete built-in Humvee");
               }
            }
         }
      );
   }
}
