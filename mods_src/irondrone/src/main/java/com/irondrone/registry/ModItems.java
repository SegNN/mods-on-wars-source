package com.irondrone.registry;

import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.AvengerEntity;
import com.irondrone.entity.BukEntity;
import com.irondrone.entity.BukM3Entity;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.DerivatsiyaEntity;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.entity.IrisTEntity;
import com.irondrone.entity.IskanderEntity;
import com.irondrone.entity.NeptuneEntity;
import com.irondrone.entity.OsaEntity;
import com.irondrone.entity.PantsirEntity;
import com.irondrone.entity.PantsirSaEntity;
import com.irondrone.entity.PatriotEntity;
import com.irondrone.entity.PatriotRadarEntity;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.RepellentEntity;
import com.irondrone.entity.RolandEntity;
import com.irondrone.entity.S300Entity;
import com.irondrone.entity.ShilkaEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.TechnicalEntity;
import com.irondrone.entity.TorEntity;
import com.irondrone.entity.TorM2dtEntity;
import com.irondrone.entity.TorM2kmEntity;
import com.irondrone.entity.TornadoEntity;
import com.irondrone.entity.Tos2Entity;
import com.irondrone.entity.TunguskaEntity;
import com.irondrone.item.AmmoCrateItem;
import com.irondrone.item.CamoNetItem;
import com.irondrone.item.ContainerItem;
import com.irondrone.item.ControlTabletItem;
import com.irondrone.item.FpvControllerItem;
import com.irondrone.item.FpvGogglesItem;
import com.irondrone.item.GepardItem;
import com.irondrone.item.HimarsPodItem;
import com.irondrone.item.JammerItem;
import com.irondrone.item.JetStoreItem;
import com.irondrone.item.LaunchRampItem;
import com.irondrone.item.ManpadsItem;
import com.irondrone.item.MarkingKitItem;
import com.irondrone.item.MunitionItem;
import com.irondrone.item.OperatorItem;
import com.irondrone.item.ShellItem;
import com.irondrone.item.SirenItem;
import com.irondrone.item.Strela10Item;
import com.irondrone.item.Su24mItem;
import com.irondrone.item.VehicleItem;
import com.irondrone.item.WrenchItem;
import com.irondrone.item.YolkaItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class ModItems {
    public static final Items REGISTRY = DeferredRegister.createItems("irondrone");
    public static final DeferredItem<MunitionItem> GERAN2 = REGISTRY.register(
        "geran2", () -> new MunitionItem(ModEntities.GERAN2::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> GERAN4 = REGISTRY.register(
        "geran4", () -> new MunitionItem(ModEntities.GERAN4::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> GERAN5 = REGISTRY.register(
        "geran5", () -> new MunitionItem(ModEntities.GERAN5::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> FP2 = REGISTRY.register("fp2", () -> new MunitionItem(ModEntities.FP2::get, new Properties().stacksTo(16)));
    public static final DeferredItem<MunitionItem> FP1 = REGISTRY.register("fp1", () -> new MunitionItem(ModEntities.FP1::get, new Properties().stacksTo(16)));
    public static final DeferredItem<MunitionItem> HORNET = REGISTRY.register(
        "hornet", () -> new MunitionItem(ModEntities.HORNET::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> P1_SUN = REGISTRY.register(
        "p1_sun", () -> new MunitionItem(ModEntities.P1_SUN::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<YolkaItem> YOLKA = REGISTRY.register("yolka", () -> new YolkaItem(new Properties().stacksTo(4)));
    public static final DeferredItem<FpvGogglesItem> FPV_GOGGLES = REGISTRY.register("fpv_goggles", () -> new FpvGogglesItem(new Properties().stacksTo(1)));
    public static final DeferredItem<FpvControllerItem> FPV_CONTROLLER = REGISTRY.register(
        "fpv_controller", () -> new FpvControllerItem(new Properties().stacksTo(1))
    );
    public static final DeferredItem<OperatorItem> DRONE_OPERATOR = REGISTRY.register(
        "drone_operator", () -> new OperatorItem(ModEntities.DRONE_OPERATOR::get, "tooltip.irondrone.drone_operator", new Properties().stacksTo(16))
    );
    public static final DeferredItem<OperatorItem> YOLKA_OPERATOR = REGISTRY.register(
        "yolka_operator", () -> new OperatorItem(ModEntities.YOLKA_OPERATOR::get, "tooltip.irondrone.yolka_operator", new Properties().stacksTo(16))
    );
    public static final DeferredItem<OperatorItem> M2_GUNNER = REGISTRY.register(
        "m2_gunner", () -> new OperatorItem(ModEntities.M2_GUNNER::get, "tooltip.irondrone.m2_gunner", new Properties().stacksTo(16))
    );
    public static final DeferredItem<OperatorItem> IGLA_GUNNER = REGISTRY.register(
        "igla_gunner", () -> new OperatorItem(ModEntities.IGLA_GUNNER::get, "tooltip.irondrone.igla_gunner", new Properties().stacksTo(16))
    );
    public static final DeferredItem<OperatorItem> STINGER_GUNNER = REGISTRY.register(
        "stinger_gunner", () -> new OperatorItem(ModEntities.STINGER_GUNNER::get, "tooltip.irondrone.stinger_gunner", new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> LANCET = REGISTRY.register(
        "lancet", () -> new MunitionItem(ModEntities.LANCET::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> ORION = REGISTRY.register(
        "orion", () -> new MunitionItem(ModEntities.ORION::get, new Properties().stacksTo(4))
    );
    public static final DeferredItem<MunitionItem> MQ9 = REGISTRY.register("mq9", () -> new MunitionItem(ModEntities.MQ9::get, new Properties().stacksTo(4)));
    public static final DeferredItem<MunitionItem> BANDEROL = REGISTRY.register(
        "banderol", () -> new MunitionItem(ModEntities.BANDEROL::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> STORM_SHADOW = REGISTRY.register(
        "storm_shadow", () -> new MunitionItem(ModEntities.STORM_SHADOW::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> TAURUS = REGISTRY.register(
        "taurus", () -> new MunitionItem(ModEntities.TAURUS::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> KH101 = REGISTRY.register(
        "kh101", () -> new MunitionItem(ModEntities.KH101::get, new Properties().stacksTo(16))
    );
    public static final DeferredItem<MunitionItem> FP5 = REGISTRY.register("fp5", () -> new MunitionItem(ModEntities.FP5::get, new Properties().stacksTo(16)));
    public static final DeferredItem<Strela10Item> STRELA10 = REGISTRY.register("strela10", () -> new Strela10Item(new Properties().stacksTo(1)));
    public static final DeferredItem<Item> STRELA_MISSILE = REGISTRY.register("strela_missile", () -> new Item(new Properties().stacksTo(8)));
    public static final DeferredItem<VehicleItem<TorEntity>> TOR = REGISTRY.register(
        "tor", () -> new VehicleItem<>(ModEntities.TOR, "tooltip.irondrone.tor", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<Item> TOR_MISSILE = REGISTRY.register("tor_missile", () -> new Item(new Properties().stacksTo(8)));
    public static final DeferredItem<VehicleItem<BukEntity>> BUK = REGISTRY.register(
        "buk", () -> new VehicleItem<>(ModEntities.BUK, "tooltip.irondrone.buk", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<Item> BUK_MISSILE = REGISTRY.register("buk_missile", () -> new Item(new Properties().stacksTo(4)));
    public static final DeferredItem<VehicleItem<BukM3Entity>> BUK_M3 = REGISTRY.register(
        "buk_m3", () -> new VehicleItem<>(ModEntities.BUK_M3, "tooltip.irondrone.buk_m3", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<Item> BUK_M3_MISSILE = REGISTRY.register("buk_m3_missile", () -> new Item(new Properties().stacksTo(4)));
    public static final DeferredItem<VehicleItem<IrisTEntity>> IRIS_T = REGISTRY.register(
        "iris_t", () -> new VehicleItem<>(ModEntities.IRIS_T, "tooltip.irondrone.iris_t", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<Item> IRIS_T_MISSILE = REGISTRY.register("iris_t_missile", () -> new Item(new Properties().stacksTo(4)));
    public static final DeferredItem<VehicleItem<S300Entity>> S300 = REGISTRY.register(
        "s300_5p85", () -> new VehicleItem<>(ModEntities.S300, "tooltip.irondrone.s300_5p85", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<Item> S300_MISSILE = REGISTRY.register("s300_missile", () -> new Item(new Properties().stacksTo(4)));
    public static final DeferredItem<VehicleItem<PatriotEntity>> PATRIOT = REGISTRY.register(
        "patriot", () -> new VehicleItem<>(ModEntities.PATRIOT, "tooltip.irondrone.patriot", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<Item> PATRIOT_MISSILE = REGISTRY.register("patriot_missile", () -> new Item(new Properties().stacksTo(4)));
    public static final DeferredItem<VehicleItem<RolandEntity>> ROLAND = REGISTRY.register(
        "roland", () -> new VehicleItem<>(ModEntities.ROLAND, "tooltip.irondrone.roland", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<VehicleItem<OsaEntity>> OSA = REGISTRY.register(
        "osa", () -> new VehicleItem<>(ModEntities.OSA, "tooltip.irondrone.osa", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<VehicleItem<TorM2kmEntity>> TOR_M2KM = REGISTRY.register(
        "tor_m2km", () -> new VehicleItem<>(ModEntities.TOR_M2KM, "tooltip.irondrone.tor_m2km", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<VehicleItem<TorM2dtEntity>> TOR_M2DT = REGISTRY.register(
        "tor_m2dt", () -> new VehicleItem<>(ModEntities.TOR_M2DT, "tooltip.irondrone.tor_m2dt", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<VehicleItem<PantsirSaEntity>> PANTSIR_SA = REGISTRY.register(
        "pantsir_sa", () -> new VehicleItem<>(ModEntities.PANTSIR_SA, "tooltip.irondrone.pantsir_sa", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<Item> ROLAND_MISSILE = REGISTRY.register("roland_missile", () -> new Item(new Properties().stacksTo(8)));
    public static final DeferredItem<Item> OSA_MISSILE = REGISTRY.register("osa_missile", () -> new Item(new Properties().stacksTo(8)));
    public static final DeferredItem<VehicleItem<AvengerEntity>> AVENGER = REGISTRY.register(
        "avenger", () -> new VehicleItem<>(ModEntities.AVENGER, "tooltip.irondrone.avenger", ModItems::airDefencePlaced, new Properties().stacksTo(1))
    );
    public static final DeferredItem<Item> AVENGER_MISSILE = REGISTRY.register("avenger_missile", () -> new Item(new Properties().stacksTo(8)));
    public static final DeferredItem<Su24mItem> SU24M = REGISTRY.register("su24m", () -> new Su24mItem(new Properties().stacksTo(1)));
    public static final DeferredItem<Su24mItem> SU25 = REGISTRY.register(
        "su25", () -> new Su24mItem(ModEntities.SU25::get, "tooltip.irondrone.su25", new Properties().stacksTo(1))
    );
    public static final DeferredItem<Su24mItem> TU95MS = REGISTRY.register(
        "tu95ms", () -> new Su24mItem(ModEntities.TU95MS::get, "tooltip.irondrone.tu95ms", new Properties().stacksTo(1))
    );
    public static final DeferredItem<JetStoreItem> B8M1 = REGISTRY.register(
        "b8m1", () -> new JetStoreItem("tooltip.irondrone.b8m1", new Properties().durability(20))
    );
    public static final DeferredItem<JetStoreItem> FAB250 = REGISTRY.register(
        "fab250", () -> new JetStoreItem("tooltip.irondrone.fab250", new Properties().stacksTo(8))
    );
    public static final DeferredItem<JetStoreItem> KH25ML = REGISTRY.register(
        "kh25ml", () -> new JetStoreItem("tooltip.irondrone.kh25ml", new Properties().stacksTo(8))
    );
    public static final DeferredItem<Su24mItem> F16 = REGISTRY.register(
        "f16", () -> new Su24mItem(ModEntities.F16::get, "tooltip.irondrone.f16", new Properties().stacksTo(1))
    );
    public static final DeferredItem<JetStoreItem> AIM9 = REGISTRY.register(
        "aim9", () -> new JetStoreItem("tooltip.irondrone.aim9", new Properties().stacksTo(8))
    );
    public static final DeferredItem<JetStoreItem> AIM120 = REGISTRY.register(
        "aim120", () -> new JetStoreItem("tooltip.irondrone.aim120", new Properties().stacksTo(8))
    );
    public static final DeferredItem<JetStoreItem> MK82 = REGISTRY.register(
        "mk82", () -> new JetStoreItem("tooltip.irondrone.mk82", new Properties().stacksTo(8))
    );
    public static final DeferredItem<Su24mItem> MIG29 = REGISTRY.register(
        "mig29", () -> new Su24mItem(ModEntities.MIG29::get, "tooltip.irondrone.mig29", new Properties().stacksTo(1))
    );
    public static final DeferredItem<JetStoreItem> R73 = REGISTRY.register("r73", () -> new JetStoreItem("tooltip.irondrone.r73", new Properties().stacksTo(8)));
    public static final DeferredItem<JetStoreItem> R27 = REGISTRY.register("r27", () -> new JetStoreItem("tooltip.irondrone.r27", new Properties().stacksTo(8)));
    public static final DeferredItem<GepardItem> GEPARD = REGISTRY.register("gepard", () -> new GepardItem(new Properties().stacksTo(1)));
    public static final DeferredItem<VehicleItem<DerivatsiyaEntity>> DERIVATSIYA = REGISTRY.register(
        "derivatsiya",
        () -> new VehicleItem<>(
            ModEntities.DERIVATSIYA, "tooltip.irondrone.derivatsiya", (vehicle, player) -> vehicle.setOwner(player.getUUID()), new Properties().stacksTo(1)
        )
    );
    public static final DeferredItem<VehicleItem<RepellentEntity>> REPELLENT = truck("repellent", ModEntities.REPELLENT);
    public static final DeferredItem<JammerItem> TRENCH_JAMMER = REGISTRY.register(
        "trench_jammer", () -> new JammerItem(ModEntities.TRENCH_JAMMER, "tooltip.irondrone.trench_jammer", new Properties().stacksTo(4))
    );
    public static final DeferredItem<JammerItem> POLE21 = REGISTRY.register(
        "pole21", () -> new JammerItem(ModEntities.POLE21, "tooltip.irondrone.pole21", new Properties().stacksTo(1))
    );
    public static final DeferredItem<SirenItem> SIREN = REGISTRY.register("siren", () -> new SirenItem(new Properties().stacksTo(8)));
    public static final DeferredItem<VehicleItem<ShilkaEntity>> SHILKA = REGISTRY.register(
        "shilka",
        () -> new VehicleItem<>(
            ModEntities.SHILKA, "tooltip.irondrone.shilka", (vehicle, player) -> vehicle.setOwner(player.getUUID()), new Properties().stacksTo(1)
        )
    );
    public static final DeferredItem<VehicleItem<TunguskaEntity>> TUNGUSKA = REGISTRY.register(
        "tunguska",
        () -> new VehicleItem<>(
            ModEntities.TUNGUSKA, "tooltip.irondrone.tunguska", (vehicle, player) -> vehicle.setOwner(player.getUUID()), new Properties().stacksTo(1)
        )
    );
    public static final DeferredItem<VehicleItem<ArmyTruckEntity>> KAMAZ = truck("kamaz43118", ModEntities.KAMAZ);
    public static final DeferredItem<VehicleItem<CommandPostEntity>> KAMAZ_KP = truck("kamaz43118_kp", ModEntities.KAMAZ_KP);
    public static final DeferredItem<LaunchRampItem> LAUNCH_RAMP = REGISTRY.register(
        "launch_ramp", () -> new LaunchRampItem(new Properties().stacksTo(4), ModEntities.LAUNCH_RAMP, "tooltip.irondrone.launch_ramp")
    );
    public static final DeferredItem<LaunchRampItem> LIGHT_RAMP = REGISTRY.register(
        "light_ramp", () -> new LaunchRampItem(new Properties().stacksTo(4), ModEntities.LIGHT_RAMP, "tooltip.irondrone.light_ramp")
    );
    public static final DeferredItem<VehicleItem<ArmyTruckEntity>> MAN = truck("man_hx77", ModEntities.MAN);
    public static final DeferredItem<VehicleItem<CommandPostEntity>> MAN_KP = truck("man_hx77_kp", ModEntities.MAN_KP);
    public static final DeferredItem<VehicleItem<CommandPostEntity>> HEMTT_KP = truck("hemtt_kp", ModEntities.HEMTT_KP);
    public static final DeferredItem<VehicleItem<RadarTruckEntity>> MAN_TRML = truck("man_hx77_trml", ModEntities.MAN_TRML);
    public static final DeferredItem<VehicleItem<RadarTruckEntity>> KAMAZ_KASTA = truck("kamaz43118_kasta", ModEntities.KAMAZ_KASTA);
    public static final DeferredItem<VehicleItem<RadarTruckEntity>> S300_RADAR = truck("s300_30n6", ModEntities.S300_RADAR);
    public static final DeferredItem<VehicleItem<PatriotRadarEntity>> PATRIOT_RADAR = truck("patriot_radar", ModEntities.PATRIOT_RADAR);
    public static final DeferredItem<VehicleItem<ArmyTruckEntity>> HMMWV = truck("hmmwv", ModEntities.HMMWV);
    public static final DeferredItem<VehicleItem<ArmyTruckEntity>> TIGR = truck("tigr", ModEntities.TIGR);
    public static final DeferredItem<VehicleItem<ArmyTruckEntity>> TYPHOON = truck("typhoon", ModEntities.TYPHOON);
    public static final DeferredItem<VehicleItem<TechnicalEntity>> HILUX_M2 = REGISTRY.register(
        "hilux_m2",
        () -> new VehicleItem<>(
            ModEntities.HILUX_M2, "tooltip.irondrone.hilux_m2", (technical, player) -> technical.setOwner(player.getUUID()), new Properties().stacksTo(1)
        )
    );
    public static final DeferredItem<VehicleItem<SkynexEntity>> SKYNEX = REGISTRY.register(
        "skynex",
        () -> new VehicleItem<>(
            ModEntities.SKYNEX, "tooltip.irondrone.skynex", (skynex, player) -> skynex.setOwner(player.getUUID()), new Properties().stacksTo(1)
        )
    );
    public static final DeferredItem<VehicleItem<PantsirEntity>> PANTSIR = REGISTRY.register(
        "pantsir",
        () -> new VehicleItem<>(
            ModEntities.PANTSIR, "tooltip.irondrone.pantsir", (pantsir, player) -> pantsir.setOwner(player.getUUID()), new Properties().stacksTo(1)
        )
    );
    public static final DeferredItem<VehicleItem<HimarsEntity>> HIMARS = truck("himars", ModEntities.HIMARS);
    public static final DeferredItem<HimarsPodItem> HIMARS_POD_HE = REGISTRY.register(
        "himars_pod_he", () -> new HimarsPodItem(HimarsEntity.Ammo.HE, new Properties().stacksTo(4))
    );
    public static final DeferredItem<HimarsPodItem> HIMARS_POD_CLUSTER = REGISTRY.register(
        "himars_pod_cluster", () -> new HimarsPodItem(HimarsEntity.Ammo.CLUSTER, new Properties().stacksTo(4))
    );
    public static final DeferredItem<VehicleItem<HimarsEntity>> HIMARS_ATACMS = truck("himars_atacms", ModEntities.HIMARS_ATACMS);
    public static final DeferredItem<HimarsPodItem> HIMARS_POD_ATACMS = REGISTRY.register(
        "himars_pod_atacms", () -> new HimarsPodItem(HimarsEntity.Ammo.ATACMS, new Properties().stacksTo(4))
    );
    public static final DeferredItem<VehicleItem<TornadoEntity>> TORNADO = truck("tornado", ModEntities.TORNADO);
    public static final DeferredItem<HimarsPodItem> TORNADO_ROCKETS_HE = REGISTRY.register(
        "tornado_rockets_he", () -> new HimarsPodItem(HimarsEntity.Ammo.HE, new Properties().stacksTo(4))
    );
    public static final DeferredItem<HimarsPodItem> TORNADO_ROCKETS_CLUSTER = REGISTRY.register(
        "tornado_rockets_cluster", () -> new HimarsPodItem(HimarsEntity.Ammo.CLUSTER, new Properties().stacksTo(4))
    );
    public static final DeferredItem<VehicleItem<Tos2Entity>> TOS2 = truck("tos2", ModEntities.TOS2);
    public static final DeferredItem<HimarsPodItem> TOS2_ROCKETS = REGISTRY.register(
        "tos2_rockets", () -> new HimarsPodItem(HimarsEntity.Ammo.HE, new Properties().stacksTo(4))
    );
    public static final DeferredItem<VehicleItem<IskanderEntity>> ISKANDER = truck("iskander", ModEntities.ISKANDER);
    public static final DeferredItem<HimarsPodItem> ISKANDER_MISSILES = REGISTRY.register(
        "iskander_missiles", () -> new HimarsPodItem(HimarsEntity.Ammo.ISKANDER, new Properties().stacksTo(2))
    );
    public static final DeferredItem<VehicleItem<NeptuneEntity>> NEPTUNE = truck("neptune", ModEntities.NEPTUNE);
    public static final DeferredItem<HimarsPodItem> NEPTUNE_MISSILES = REGISTRY.register(
        "neptune_missiles", () -> new HimarsPodItem(HimarsEntity.Ammo.NEPTUNE, new Properties().stacksTo(2))
    );
    public static final DeferredItem<VehicleItem<HowitzerEntity>> AKATSIYA = howitzer("akatsiya", ModEntities.AKATSIYA);
    public static final DeferredItem<VehicleItem<HowitzerEntity>> M109 = howitzer("m109", ModEntities.M109);
    public static final DeferredItem<VehicleItem<HowitzerEntity>> PZH2000 = howitzer("pzh2000", ModEntities.PZH2000);
    public static final DeferredItem<ShellItem> SHELL_152 = REGISTRY.register("shell_152", () -> new ShellItem(new Properties().stacksTo(16)));
    public static final DeferredItem<ShellItem> SHELL_155 = REGISTRY.register("shell_155", () -> new ShellItem(new Properties().stacksTo(16)));
    public static final DeferredItem<ContainerItem> CONTAINER_CAMO = REGISTRY.register("container_camo", () -> new ContainerItem(new Properties().stacksTo(1)));
    public static final DeferredItem<ManpadsItem> IGLA = REGISTRY.register(
        "igla", () -> new ManpadsItem(ManpadsItem.Kind.IGLA, ModEntities.IGLA_MISSILE, new Properties().stacksTo(4))
    );
    public static final DeferredItem<ManpadsItem> STINGER = REGISTRY.register(
        "stinger", () -> new ManpadsItem(ManpadsItem.Kind.STINGER, ModEntities.STINGER_MISSILE, new Properties().stacksTo(4))
    );
    public static final DeferredItem<AmmoCrateItem> AMMO_CRATE = REGISTRY.register("ammo_crate", () -> new AmmoCrateItem(new Properties().stacksTo(64)));
    public static final DeferredItem<WrenchItem> WRENCH = REGISTRY.register("wrench", () -> new WrenchItem(new Properties().stacksTo(1)));
    public static final DeferredItem<MarkingKitItem> MARKING_KIT = REGISTRY.register("marking_kit", () -> new MarkingKitItem(new Properties().stacksTo(1)));
    public static final DeferredItem<CamoNetItem> CAMO_NET = REGISTRY.register("camo_net", () -> new CamoNetItem(new Properties().stacksTo(16)));
    public static final DeferredItem<ControlTabletItem> CONTROL_TABLET = REGISTRY.register(
        "control_tablet", () -> new ControlTabletItem(new Properties().stacksTo(1))
    );

    private static <T extends ArmyTruckEntity> DeferredItem<VehicleItem<T>> truck(String name, DeferredHolder<EntityType<?>, EntityType<T>> type) {
        return REGISTRY.register(
            name, () -> new VehicleItem<>(type, "tooltip.irondrone." + name, (truck, player) -> truck.setOwner(player.getUUID()), new Properties().stacksTo(1))
        );
    }

    private static DeferredItem<VehicleItem<HowitzerEntity>> howitzer(String name, DeferredHolder<EntityType<?>, EntityType<HowitzerEntity>> type) {
        return REGISTRY.register(
            name, () -> new VehicleItem<>(type, "tooltip.irondrone." + name, (gun, player) -> gun.setOwner(player.getUUID()), new Properties().stacksTo(1))
        );
    }

    private ModItems() {
    }

    private static void airDefencePlaced(Strela10Entity vehicle, Player player) {
        vehicle.setOwner(player.getUUID());
        vehicle.setMode(Strela10Entity.Mode.OFF);
    }
}
