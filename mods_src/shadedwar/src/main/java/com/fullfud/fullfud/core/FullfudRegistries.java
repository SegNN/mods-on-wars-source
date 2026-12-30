package com.fullfud.fullfud.core;

import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.common.entity.ExplosionShrapnelEntity;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.Fp5LauncherEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.entity.RebEmitterEntity;
import com.fullfud.fullfud.common.entity.Rpg26RocketEntity;
import com.fullfud.fullfud.common.entity.Rpg26TubeEntity;
import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedColor;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.common.entity.ShahedLauncherEntity;
import com.fullfud.fullfud.common.entity.drone.DronePreset;
import com.fullfud.fullfud.common.item.CameraDroneBatteryItem;
import com.fullfud.fullfud.common.item.CameraDroneControllerItem;
import com.fullfud.fullfud.common.item.CameraDroneItem;
import com.fullfud.fullfud.common.item.Fp5FlamingoItem;
import com.fullfud.fullfud.common.item.Fp5LauncherItem;
import com.fullfud.fullfud.common.item.FpvBatteryItem;
import com.fullfud.fullfud.common.item.FpvConfiguratorItem;
import com.fullfud.fullfud.common.item.FpvControllerItem;
import com.fullfud.fullfud.common.item.FpvDroneItem;
import com.fullfud.fullfud.common.item.FpvGogglesItem;
import com.fullfud.fullfud.common.item.FpvThermalCameraItem;
import com.fullfud.fullfud.common.item.Geran5Item;
import com.fullfud.fullfud.common.item.MonitorItem;
import com.fullfud.fullfud.common.item.RebBatteryItem;
import com.fullfud.fullfud.common.item.RebEmitterItem;
import com.fullfud.fullfud.common.item.ShahedDroneItem;
import com.fullfud.fullfud.common.item.ShahedLauncherItem;
import com.fullfud.fullfud.common.item.ShahedStrikePlannerItem;
import com.fullfud.fullfud.common.menu.Fp5MonitorMenu;
import com.fullfud.fullfud.common.menu.ShahedMonitorMenu;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FullfudRegistries {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "fullfud");
   public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "fullfud");
   public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "fullfud");
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "fullfud");
   public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "fullfud");
   public static final RegistryObject<Item> MONITOR_ITEM = ITEMS.register("monitor_control", () -> new MonitorItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> SHAHED_STRIKE_PLANNER_ITEM = ITEMS.register(
      "shahed_strike_planner", () -> new ShahedStrikePlannerItem(new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> FPV_CONFIGURATOR_ITEM = ITEMS.register(
      "fpv_configurator", () -> new FpvConfiguratorItem(new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> SHAHED_ITEM = ITEMS.register(
      "shahed_136", () -> new ShahedDroneItem(new Properties().stacksTo(1), ShahedColor.WHITE)
   );
   public static final RegistryObject<Item> SHAHED_ITEM_SLOW = ITEMS.register(
      "shahed_136_slow", () -> new ShahedDroneItem(new Properties().stacksTo(1), ShahedColor.WHITE, 0.5)
   );
   public static final RegistryObject<Item> SHAHED_238_ITEM = ITEMS.register(
      "shahed_238", () -> new ShahedDroneItem(new Properties().stacksTo(1), ShahedColor.WHITE, FullfudRegistries.SHAHED_238_ENTITY)
   );
   public static final RegistryObject<Item> SHAHED_238_BLACK_ITEM = ITEMS.register(
      "shahed_238_black", () -> new ShahedDroneItem(new Properties().stacksTo(1), ShahedColor.BLACK, FullfudRegistries.SHAHED_238_ENTITY)
   );
   public static final RegistryObject<Item> SHAHED_238_ITEM_SLOW = ITEMS.register(
      "shahed_238_slow", () -> new ShahedDroneItem(new Properties().stacksTo(1), ShahedColor.WHITE, 0.5, FullfudRegistries.SHAHED_238_ENTITY)
   );
   public static final RegistryObject<Item> SHAHED_238_BLACK_ITEM_SLOW = ITEMS.register(
      "shahed_238_black_slow", () -> new ShahedDroneItem(new Properties().stacksTo(1), ShahedColor.BLACK, 0.5, FullfudRegistries.SHAHED_238_ENTITY)
   );
   public static final RegistryObject<Item> FPV_DRONE_ITEM = ITEMS.register(
      "fpv_drone", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.STANDARD_STRIKE, 1.0, 1.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_ITEM_X2 = ITEMS.register(
      "fpv_drone_x2", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.STANDARD_STRIKE, 2.0, 2.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_ITEM_X4 = ITEMS.register(
      "fpv_drone_x4", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.STANDARD_STRIKE, 4.0, 4.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_WHOOP_ITEM = ITEMS.register(
      "fpv_drone_whoop", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.TINY_WHOOP, 1.0, 1.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_WHOOP_ITEM_X2 = ITEMS.register(
      "fpv_drone_whoop_x2", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.TINY_WHOOP, 2.0, 2.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_WHOOP_ITEM_X4 = ITEMS.register(
      "fpv_drone_whoop_x4", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.TINY_WHOOP, 4.0, 4.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_STRIKE_ITEM = ITEMS.register(
      "fpv_drone_strike", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.STRIKE_7INCH, 1.0, 1.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_STRIKE_ITEM_X2 = ITEMS.register(
      "fpv_drone_strike_x2", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.STRIKE_7INCH, 2.0, 2.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_STRIKE_ITEM_X4 = ITEMS.register(
      "fpv_drone_strike_x4", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.STRIKE_7INCH, 4.0, 4.0)
   );
   public static final RegistryObject<Item> P1_SUN_ITEM = ITEMS.register(
      "p1_sun", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.P1_SUN, 4.0, 4.0)
   );
   public static final RegistryObject<Item> FPV_DRONE_RPG26_ITEM = ITEMS.register(
      "fpv_drone_rpg26", () -> new FpvDroneItem(new Properties().stacksTo(1), DronePreset.RPG26_10INCH, 2.0, 2.0)
   );
   public static final RegistryObject<Item> FP5_FLAMINGO_ITEM = ITEMS.register("fp5flamingo", () -> new Fp5FlamingoItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> GERAN_5_ITEM = ITEMS.register("geran5", () -> new Geran5Item(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> FPV_CONTROLLER_ITEM = ITEMS.register("fpv_controller", () -> new FpvControllerItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> FPV_GOGGLES_ITEM = ITEMS.register("fpv_goggles", () -> new FpvGogglesItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> FPV_BATTERY_ITEM = ITEMS.register("fpv_battery", () -> new FpvBatteryItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> FPV_THERMAL_CAMERA_ITEM = ITEMS.register(
      "fpv_thermal_camera", () -> new FpvThermalCameraItem(new Properties().stacksTo(16))
   );
   public static final RegistryObject<Item> SHAHED_LAUNCHER_ITEM = ITEMS.register("shahed_launcher", () -> new ShahedLauncherItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> FP5_LAUNCHER_ITEM = ITEMS.register("launcherfp5", () -> new Fp5LauncherItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> REB_EMITTER_ITEM = ITEMS.register("reb_emitter", () -> new RebEmitterItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> REB_BATTERY_ITEM = ITEMS.register("reb_battery", () -> new RebBatteryItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> CAMERA_DRONE_ITEM = ITEMS.register("camera_drone", () -> new CameraDroneItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> CAMERA_DRONE_CONTROLLER_ITEM = ITEMS.register(
      "camera_drone_controller", () -> new CameraDroneControllerItem(new Properties().stacksTo(1))
   );
   public static final RegistryObject<Item> CAMERA_DRONE_BATTERY_ITEM = ITEMS.register(
      "camera_drone_battery", () -> new CameraDroneBatteryItem(new Properties().stacksTo(1))
   );
   public static final RegistryObject<EntityType<ShahedDroneEntity>> SHAHED_ENTITY = ENTITY_TYPES.register(
      "shahed_136",
      () -> Builder.of(ShahedDroneEntity::new, MobCategory.MISC)
         .sized(3.75F, 1.25F)
         .clientTrackingRange(2000)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(true)
         .build(resource("shahed_136").toString())
   );
   public static final RegistryObject<EntityType<Shahed238DroneEntity>> SHAHED_238_ENTITY = ENTITY_TYPES.register(
      "shahed_238",
      () -> Builder.of(Shahed238DroneEntity::new, MobCategory.MISC)
         .sized(3.75F, 1.25F)
         .clientTrackingRange(2000)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(true)
         .build(resource("shahed_238").toString())
   );
   public static final RegistryObject<EntityType<FpvDroneEntity>> FPV_DRONE_ENTITY = ENTITY_TYPES.register(
      "fpv_drone",
      () -> Builder.of(FpvDroneEntity::new, MobCategory.MISC)
         .sized(0.9F, 0.35F)
         .clientTrackingRange(4096)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(true)
         .build(resource("fpv_drone").toString())
   );
   public static final RegistryObject<EntityType<Rpg26RocketEntity>> RPG26_ROCKET_ENTITY = ENTITY_TYPES.register(
      "rpg26_rocket",
      () -> Builder.of(Rpg26RocketEntity::new, MobCategory.MISC)
         .sized(0.25F, 0.25F)
         .clientTrackingRange(256)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(true)
         .build(resource("rpg26_rocket").toString())
   );
   public static final RegistryObject<EntityType<Rpg26TubeEntity>> RPG26_TUBE_ENTITY = ENTITY_TYPES.register(
      "rpg26_tube",
      () -> Builder.of(Rpg26TubeEntity::new, MobCategory.MISC)
         .sized(0.3F, 0.15F)
         .clientTrackingRange(160)
         .updateInterval(2)
         .build(resource("rpg26_tube").toString())
   );
   public static final RegistryObject<EntityType<ExplosionShrapnelEntity>> EXPLOSION_SHRAPNEL_ENTITY = ENTITY_TYPES.register(
      "explosion_shrapnel",
      () -> Builder.<ExplosionShrapnelEntity>of(ExplosionShrapnelEntity::new, MobCategory.MISC)
         .sized(0.1F, 0.1F)
         .clientTrackingRange(160)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(true)
         .build(resource("explosion_shrapnel").toString())
   );
   public static final RegistryObject<EntityType<ShahedLauncherEntity>> SHAHED_LAUNCHER_ENTITY = ENTITY_TYPES.register(
      "shahed_launcher",
      () -> Builder.of(ShahedLauncherEntity::new, MobCategory.MISC)
         .sized(1.25F, 1.25F)
         .clientTrackingRange(64)
         .updateInterval(10)
         .build(resource("shahed_launcher").toString())
   );
   public static final RegistryObject<EntityType<Fp5LauncherEntity>> FP5_LAUNCHER_ENTITY = ENTITY_TYPES.register(
      "launcherfp5",
      () -> Builder.of(Fp5LauncherEntity::new, MobCategory.MISC)
         .sized(2.53125F, 6.1875F)
         .clientTrackingRange(64)
         .updateInterval(10)
         .build(resource("launcherfp5").toString())
   );
   public static final RegistryObject<EntityType<Fp5FlamingoEntity>> FP5_FLAMINGO_ENTITY = ENTITY_TYPES.register(
      "fp5flamingo",
      () -> Builder.of(Fp5FlamingoEntity::new, MobCategory.MISC)
         .sized(4.359375F, 2.7F)
         .clientTrackingRange(2048)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(true)
         .build(resource("fp5flamingo").toString())
   );
   public static final RegistryObject<EntityType<Geran5Entity>> GERAN_5_ENTITY = ENTITY_TYPES.register(
      "geran5",
      () -> Builder.of(Geran5Entity::new, MobCategory.MISC)
         .sized(3.2020001F, 1.2743499F)
         .clientTrackingRange(2048)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(true)
         .build(resource("geran5").toString())
   );
   public static final RegistryObject<EntityType<RebEmitterEntity>> REB_EMITTER_ENTITY = ENTITY_TYPES.register(
      "reb_emitter",
      () -> Builder.of(RebEmitterEntity::new, MobCategory.MISC)
         .sized(1.0F, 1.0F)
         .clientTrackingRange(64)
         .updateInterval(10)
         .build(resource("reb_emitter").toString())
   );
   public static final RegistryObject<EntityType<CameraDroneEntity>> CAMERA_DRONE_ENTITY = ENTITY_TYPES.register(
      "camera_drone",
      () -> Builder.of(CameraDroneEntity::new, MobCategory.MISC)
         .sized(1.1F, 0.32F)
         .clientTrackingRange(4096)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(true)
         .build(resource("camera_drone").toString())
   );
   public static final RegistryObject<SoundEvent> CAMERA_DRONE_MOTOR_LOOP = SOUND_EVENTS.register(
      "camera_drone.motor_loop", () -> SoundEvent.createVariableRangeEvent(resource("camera_drone.motor_loop"))
   );
   public static final RegistryObject<SoundEvent> CAMERA_DRONE_HIT = SOUND_EVENTS.register(
      "camera_drone.hit", () -> SoundEvent.createVariableRangeEvent(resource("camera_drone.hit"))
   );
   public static final RegistryObject<SoundEvent> CAMERA_DRONE_CRASH = SOUND_EVENTS.register(
      "camera_drone.crash", () -> SoundEvent.createVariableRangeEvent(resource("camera_drone.crash"))
   );
   public static final RegistryObject<MenuType<ShahedMonitorMenu>> SHAHED_MONITOR_MENU = MENU_TYPES.register(
      "shahed_monitor", () -> IForgeMenuType.create(ShahedMonitorMenu::new)
   );
   public static final RegistryObject<MenuType<Fp5MonitorMenu>> FP5_MONITOR_MENU = MENU_TYPES.register(
      "fp5_monitor", () -> IForgeMenuType.create(Fp5MonitorMenu::new)
   );
   public static final RegistryObject<SoundEvent> SHAHED_ENGINE_START = SOUND_EVENTS.register(
      "shahed.engine_start", () -> SoundEvent.createVariableRangeEvent(resource("shahed.engine_start"))
   );
   public static final RegistryObject<SoundEvent> SHAHED_ENGINE_LOOP = SOUND_EVENTS.register(
      "shahed.engine_loop", () -> SoundEvent.createVariableRangeEvent(resource("shahed.engine_loop"))
   );
   public static final RegistryObject<SoundEvent> SHAHED_ENGINE_DIVE = SOUND_EVENTS.register(
      "shahed.engine_dive", () -> SoundEvent.createVariableRangeEvent(resource("shahed.engine_dive"))
   );
   public static final RegistryObject<SoundEvent> SHAHED_ENGINE_END = SOUND_EVENTS.register(
      "shahed.engine_end", () -> SoundEvent.createVariableRangeEvent(resource("shahed.engine_end"))
   );
   public static final RegistryObject<SoundEvent> SHAHED_FLYBY = SOUND_EVENTS.register("shahed.flyby", () -> SoundEvent.createVariableRangeEvent(resource("shahed.flyby")));
   public static final RegistryObject<SoundEvent> FPV_ENGINE_START = SOUND_EVENTS.register(
      "fpv.engine_start", () -> SoundEvent.createVariableRangeEvent(resource("fpv.engine_start"))
   );
   public static final RegistryObject<SoundEvent> FPV_ENGINE_LOOP = SOUND_EVENTS.register(
      "fpv.engine_loop", () -> SoundEvent.createVariableRangeEvent(resource("fpv.engine_loop"))
   );
   public static final RegistryObject<SoundEvent> FPV_ENGINE_INTERIOR = SOUND_EVENTS.register(
      "fpv.engine_interior", () -> SoundEvent.createFixedRangeEvent(resource("fpv.engine_interior"), 8.0F)
   );
   public static final RegistryObject<SoundEvent> FPV_BEEPER = SOUND_EVENTS.register("fpv.beeper", () -> SoundEvent.createFixedRangeEvent(resource("fpv.beeper"), 40.0F));
   public static final RegistryObject<SoundEvent> FPV_GOGGLES_ALARM = SOUND_EVENTS.register(
      "fpv.goggles_alarm", () -> SoundEvent.createVariableRangeEvent(resource("fpv.goggles_alarm"))
   );
   public static final RegistryObject<SoundEvent> FPV_ENGINE_STOP = SOUND_EVENTS.register(
      "fpv.engine_stop", () -> SoundEvent.createVariableRangeEvent(resource("fpv.engine_stop"))
   );
   public static final RegistryObject<SoundEvent>[] FPV_ROTOR_BANDS = new RegistryObject[]{
      fpvRotorBand(0), fpvRotorBand(1), fpvRotorBand(2), fpvRotorBand(3), fpvRotorBand(4)
   };
   public static final RegistryObject<SoundEvent>[] P1_SUN_ROTOR_BANDS = new RegistryObject[]{
      p1SunRotorBand(0), p1SunRotorBand(1), p1SunRotorBand(2), p1SunRotorBand(3), p1SunRotorBand(4)
   };
   public static final RegistryObject<SoundEvent> P1_SUN_AIRFLOW = SOUND_EVENTS.register("p1sun.airflow", () -> SoundEvent.createVariableRangeEvent(resource("p1sun.airflow")));
   public static final RegistryObject<SoundEvent> RPG26_LAUNCH = SOUND_EVENTS.register("rpg26.launch", () -> SoundEvent.createVariableRangeEvent(resource("rpg26.launch")));
   public static final RegistryObject<SoundEvent> RPG26_LAUNCH_FAR = SOUND_EVENTS.register(
      "rpg26.launch_far", () -> SoundEvent.createFixedRangeEvent(resource("rpg26.launch_far"), 350.0F)
   );
   public static final RegistryObject<SoundEvent> SHAHED_BOOSTER = SOUND_EVENTS.register(
      "shahed.booster", () -> SoundEvent.createVariableRangeEvent(resource("shahed.booster"))
   );
   public static final RegistryObject<SoundEvent> FP5_LAUNCH_BOOST = SOUND_EVENTS.register(
      "fp5.launch_boost", () -> SoundEvent.createVariableRangeEvent(resource("fp5.launch_boost"))
   );
   public static final RegistryObject<SoundEvent> GERAN_5_LAUNCH_BOOST = SOUND_EVENTS.register(
      "geran5.launch_boost", () -> SoundEvent.createFixedRangeEvent(resource("geran5.launch_boost"), 80.0F)
   );
   public static final RegistryObject<SoundEvent> FP5_BOOSTER_LOOP = SOUND_EVENTS.register(
      "fp5.booster_loop", () -> SoundEvent.createVariableRangeEvent(resource("fp5.booster_loop"))
   );
   public static final RegistryObject<SoundEvent> SHAHED_238_ENGINE_LOOP = SOUND_EVENTS.register(
      "shahed238.engine_loop", () -> SoundEvent.createVariableRangeEvent(resource("shahed238.engine_loop"))
   );
   public static final RegistryObject<SoundEvent> GERAN_5_BOOSTER_LOOP = SOUND_EVENTS.register(
      "geran5.booster_loop", () -> SoundEvent.createVariableRangeEvent(resource("geran5.booster_loop"))
   );
   public static final RegistryObject<SoundEvent> GERAN_5_ENGINE_LOOP = SOUND_EVENTS.register(
      "geran5.engine_loop", () -> SoundEvent.createVariableRangeEvent(resource("geran5.engine_loop"))
   );
   public static final RegistryObject<SoundEvent> GERAN_5_ENGINE_INLET = SOUND_EVENTS.register(
      "geran5.engine_inlet", () -> SoundEvent.createVariableRangeEvent(resource("geran5.engine_inlet"))
   );
   public static final RegistryObject<SoundEvent> FP5_ENGINE_LOOP = SOUND_EVENTS.register(
      "fp5.engine_loop", () -> SoundEvent.createVariableRangeEvent(resource("fp5.engine_loop"))
   );
   public static final RegistryObject<SoundEvent> FP5_ENGINE_DISTANT = SOUND_EVENTS.register(
      "fp5.engine_distant", () -> SoundEvent.createVariableRangeEvent(resource("fp5.engine_distant"))
   );
   public static final RegistryObject<SoundEvent> FP5_FLYBY = SOUND_EVENTS.register("fp5.flyby", () -> SoundEvent.createVariableRangeEvent(resource("fp5.flyby")));
   public static final RegistryObject<SoundEvent> FP5_CRUISE_WHISTLE = SOUND_EVENTS.register(
      "fp5.cruise_whistle", () -> SoundEvent.createVariableRangeEvent(resource("fp5.cruise_whistle"))
   );
   public static final RegistryObject<SoundEvent> FP5_CRUISE_RUMBLE = SOUND_EVENTS.register(
      "fp5.cruise_rumble", () -> SoundEvent.createVariableRangeEvent(resource("fp5.cruise_rumble"))
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_CLOSE = SOUND_EVENTS.register(
      "explosion_close", () -> SoundEvent.createVariableRangeEvent(resource("explosion_close"))
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_MEDIUM = SOUND_EVENTS.register(
      "explosion_medium", () -> SoundEvent.createVariableRangeEvent(resource("explosion_medium"))
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_FAR = SOUND_EVENTS.register("explosion_far", () -> SoundEvent.createVariableRangeEvent(resource("explosion_far")));
   public static final RegistryObject<SoundEvent> EXPLOSION_VERYFAR = SOUND_EVENTS.register(
      "explosion_veryfar", () -> SoundEvent.createVariableRangeEvent(resource("explosion_veryfar"))
   );
   public static final RegistryObject<SoundEvent> CONCUSSION_RING = SOUND_EVENTS.register(
      "concussion_ring", () -> SoundEvent.createVariableRangeEvent(resource("concussion_ring"))
   );
   public static final RegistryObject<SoundEvent> SHRAPNEL_HIT = SOUND_EVENTS.register("shrapnel_hit", () -> SoundEvent.createVariableRangeEvent(resource("shrapnel_hit")));
   public static final RegistryObject<SoundEvent> EXPLOSION_HEAVY = SOUND_EVENTS.register(
      "explosion_heavy", () -> SoundEvent.createVariableRangeEvent(resource("explosion_heavy"))
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_FLAMINGO = SOUND_EVENTS.register(
      "explosion_flamingo", () -> SoundEvent.createVariableRangeEvent(resource("explosion_flamingo"))
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_ROLL = SOUND_EVENTS.register(
      "explosion_roll", () -> SoundEvent.createVariableRangeEvent(resource("explosion_roll"))
   );
   public static final RegistryObject<SoundEvent> DEBRIS_SETTLE_DIRT = SOUND_EVENTS.register(
      "debris_settle_dirt", () -> SoundEvent.createVariableRangeEvent(resource("debris_settle_dirt"))
   );
   public static final RegistryObject<SoundEvent> DEBRIS_SETTLE_STONE = SOUND_EVENTS.register(
      "debris_settle_stone", () -> SoundEvent.createVariableRangeEvent(resource("debris_settle_stone"))
   );
   public static final RegistryObject<SoundEvent> DEBRIS_SETTLE_SAND = SOUND_EVENTS.register(
      "debris_settle_sand", () -> SoundEvent.createVariableRangeEvent(resource("debris_settle_sand"))
   );
   public static final RegistryObject<SoundEvent> DEBRIS_SETTLE_WATER = SOUND_EVENTS.register(
      "debris_settle_water", () -> SoundEvent.createVariableRangeEvent(resource("debris_settle_water"))
   );
   public static final RegistryObject<SoundEvent> DEBRIS_SETTLE_WOOD = SOUND_EVENTS.register(
      "debris_settle_wood", () -> SoundEvent.createVariableRangeEvent(resource("debris_settle_wood"))
   );
   public static final RegistryObject<SoundEvent> FIRE_CRACKLE = SOUND_EVENTS.register("fire_crackle", () -> SoundEvent.createVariableRangeEvent(resource("fire_crackle")));

   private FullfudRegistries() {
   }

   public static void register(IEventBus modEventBus) {
      ITEMS.register(modEventBus);
      ENTITY_TYPES.register(modEventBus);
      MENU_TYPES.register(modEventBus);
      BLOCK_ENTITY_TYPES.register(modEventBus);
      SOUND_EVENTS.register(modEventBus);
   }

   private static ResourceLocation resource(String name) {
      return new ResourceLocation("fullfud", name);
   }

   private static RegistryObject<SoundEvent> fpvRotorBand(int band) {
      String name = "fpv.rotor_" + band;
      return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(resource(name)));
   }

   private static RegistryObject<SoundEvent> p1SunRotorBand(int band) {
      String name = "p1sun.rotor_" + band;
      return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(resource(name)));
   }
}
