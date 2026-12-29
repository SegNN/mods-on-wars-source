package com.irondrone.registry;

import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.AvengerEntity;
import com.irondrone.entity.BanderolEntity;
import com.irondrone.entity.BukEntity;
import com.irondrone.entity.BukM3Entity;
import com.irondrone.entity.ChaffEntity;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.entity.DerivatsiyaEntity;
import com.irondrone.entity.DroneOperatorEntity;
import com.irondrone.entity.F16Entity;
import com.irondrone.entity.FlareEntity;
import com.irondrone.entity.Fp1Entity;
import com.irondrone.entity.Fp2Entity;
import com.irondrone.entity.Fp5Entity;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.Geran2Entity;
import com.irondrone.entity.Geran4Entity;
import com.irondrone.entity.Geran5Entity;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.entity.HornetEntity;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.entity.IrisTEntity;
import com.irondrone.entity.IskanderEntity;
import com.irondrone.entity.JammerEntity;
import com.irondrone.entity.JetOrdnanceEntity;
import com.irondrone.entity.JetWingEntity;
import com.irondrone.entity.Kh101Entity;
import com.irondrone.entity.LancetEntity;
import com.irondrone.entity.LaunchRampEntity;
import com.irondrone.entity.M2GunnerEntity;
import com.irondrone.entity.ManpadsGunnerEntity;
import com.irondrone.entity.ManpadsMissileEntity;
import com.irondrone.entity.Mig29Entity;
import com.irondrone.entity.Mq9Entity;
import com.irondrone.entity.NeptuneEntity;
import com.irondrone.entity.NeptuneMissileEntity;
import com.irondrone.entity.OrionEntity;
import com.irondrone.entity.OsaEntity;
import com.irondrone.entity.P1SunEntity;
import com.irondrone.entity.PantsirEntity;
import com.irondrone.entity.PantsirSaEntity;
import com.irondrone.entity.PatriotEntity;
import com.irondrone.entity.PatriotRadarEntity;
import com.irondrone.entity.PilotBodyEntity;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.RepellentEntity;
import com.irondrone.entity.RolandEntity;
import com.irondrone.entity.S300Entity;
import com.irondrone.entity.ShellEntity;
import com.irondrone.entity.ShilkaEntity;
import com.irondrone.entity.SirenEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.StormShadowEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Su25Entity;
import com.irondrone.entity.TaurusEntity;
import com.irondrone.entity.TechnicalEntity;
import com.irondrone.entity.TorEntity;
import com.irondrone.entity.TorM2dtEntity;
import com.irondrone.entity.TorM2kmEntity;
import com.irondrone.entity.TornadoEntity;
import com.irondrone.entity.Tos2Entity;
import com.irondrone.entity.Tu95msEntity;
import com.irondrone.entity.TunguskaEntity;
import com.irondrone.entity.YolkaEntity;
import com.irondrone.entity.YolkaOperatorEntity;
import com.irondrone.item.ManpadsItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, "irondrone");
    public static final DeferredHolder<EntityType<?>, EntityType<Geran2Entity>> GERAN2 = REGISTRY.register(
        "geran2",
        () -> Builder.of(Geran2Entity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(32).updateInterval(1).fireImmune().build("geran2")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Geran4Entity>> GERAN4 = REGISTRY.register(
        "geran4",
        () -> Builder.of(Geran4Entity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(32).updateInterval(1).fireImmune().build("geran4")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Geran5Entity>> GERAN5 = REGISTRY.register(
        "geran5",
        () -> Builder.of(Geran5Entity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(32).updateInterval(1).fireImmune().build("geran5")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Fp2Entity>> FP2 = REGISTRY.register(
        "fp2", () -> Builder.of(Fp2Entity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(32).updateInterval(1).fireImmune().build("fp2")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Fp1Entity>> FP1 = REGISTRY.register(
        "fp1", () -> Builder.of(Fp1Entity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(32).updateInterval(1).fireImmune().build("fp1")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HornetEntity>> HORNET = REGISTRY.register(
        "hornet",
        () -> Builder.of(HornetEntity::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(32).updateInterval(1).fireImmune().build("hornet")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<P1SunEntity>> P1_SUN = REGISTRY.register(
        "p1_sun",
        () -> Builder.of(P1SunEntity::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(32).updateInterval(1).fireImmune().build("p1_sun")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<YolkaEntity>> YOLKA = REGISTRY.register(
        "yolka", () -> Builder.of(YolkaEntity::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(32).updateInterval(1).fireImmune().build("yolka")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<DroneOperatorEntity>> DRONE_OPERATOR = REGISTRY.register(
        "drone_operator", () -> Builder.of(DroneOperatorEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10).build("drone_operator")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<YolkaOperatorEntity>> YOLKA_OPERATOR = REGISTRY.register(
        "yolka_operator", () -> Builder.of(YolkaOperatorEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10).build("yolka_operator")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsGunnerEntity>> IGLA_GUNNER = REGISTRY.register(
        "igla_gunner",
        () -> Builder.<ManpadsGunnerEntity>of((type, level) -> new ManpadsGunnerEntity(type, level, ManpadsItem.Kind.IGLA), MobCategory.MISC)
            .sized(0.6F, 1.8F)
            .clientTrackingRange(10)
            .build("igla_gunner")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsGunnerEntity>> STINGER_GUNNER = REGISTRY.register(
        "stinger_gunner",
        () -> Builder.<ManpadsGunnerEntity>of((type, level) -> new ManpadsGunnerEntity(type, level, ManpadsItem.Kind.STINGER), MobCategory.MISC)
            .sized(0.6F, 1.8F)
            .clientTrackingRange(10)
            .build("stinger_gunner")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<M2GunnerEntity>> M2_GUNNER = REGISTRY.register(
        "m2_gunner", () -> Builder.of(M2GunnerEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10).build("m2_gunner")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<PilotBodyEntity>> PILOT_BODY = REGISTRY.register(
        "pilot_body", () -> Builder.of(PilotBodyEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(32).build("pilot_body")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<LancetEntity>> LANCET = REGISTRY.register(
        "lancet",
        () -> Builder.of(LancetEntity::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(32).updateInterval(1).fireImmune().build("lancet")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<OrionEntity>> ORION = REGISTRY.register(
        "orion", () -> Builder.of(OrionEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(32).updateInterval(1).fireImmune().build("orion")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Mq9Entity>> MQ9 = REGISTRY.register(
        "mq9", () -> Builder.of(Mq9Entity::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(32).updateInterval(1).fireImmune().build("mq9")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Strela10Entity>> STRELA10 = REGISTRY.register(
        "strela10", () -> Builder.of(Strela10Entity::new, MobCategory.MISC).sized(1.6F, 2.2F).clientTrackingRange(32).updateInterval(2).build("strela10")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TorEntity>> TOR = REGISTRY.register(
        "tor", () -> Builder.of(TorEntity::new, MobCategory.MISC).sized(1.8F, 2.6F).clientTrackingRange(32).updateInterval(2).build("tor")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<RolandEntity>> ROLAND = REGISTRY.register(
        "roland", () -> Builder.of(RolandEntity::new, MobCategory.MISC).sized(1.8F, 2.6F).clientTrackingRange(32).updateInterval(2).build("roland")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<OsaEntity>> OSA = REGISTRY.register(
        "osa", () -> Builder.of(OsaEntity::new, MobCategory.MISC).sized(2.2F, 3.2F).clientTrackingRange(32).updateInterval(2).build("osa")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TorM2kmEntity>> TOR_M2KM = REGISTRY.register(
        "tor_m2km", () -> Builder.of(TorM2kmEntity::new, MobCategory.MISC).sized(1.8F, 3.0F).clientTrackingRange(32).updateInterval(2).build("tor_m2km")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TorM2dtEntity>> TOR_M2DT = REGISTRY.register(
        "tor_m2dt", () -> Builder.of(TorM2dtEntity::new, MobCategory.MISC).sized(1.8F, 3.0F).clientTrackingRange(32).updateInterval(2).build("tor_m2dt")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<PantsirSaEntity>> PANTSIR_SA = REGISTRY.register(
        "pantsir_sa", () -> Builder.of(PantsirSaEntity::new, MobCategory.MISC).sized(1.8F, 2.8F).clientTrackingRange(32).updateInterval(2).build("pantsir_sa")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<BukEntity>> BUK = REGISTRY.register(
        "buk", () -> Builder.of(BukEntity::new, MobCategory.MISC).sized(1.8F, 2.8F).clientTrackingRange(32).updateInterval(2).build("buk")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<BukM3Entity>> BUK_M3 = REGISTRY.register(
        "buk_m3", () -> Builder.of(BukM3Entity::new, MobCategory.MISC).sized(1.8F, 3.0F).clientTrackingRange(32).updateInterval(2).build("buk_m3")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<IrisTEntity>> IRIS_T = REGISTRY.register(
        "iris_t", () -> Builder.of(IrisTEntity::new, MobCategory.MISC).sized(1.8F, 3.0F).clientTrackingRange(32).updateInterval(2).build("iris_t")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> IRIS_T_MISSILE = manpadsMissile(
        "iris_t_missile", ManpadsMissileEntity.Kind.IRIS_T
    );
    public static final DeferredHolder<EntityType<?>, EntityType<S300Entity>> S300 = REGISTRY.register(
        "s300_5p85", () -> Builder.of(S300Entity::new, MobCategory.MISC).sized(1.8F, 3.0F).clientTrackingRange(32).updateInterval(2).build("s300_5p85")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> S300_MISSILE = manpadsMissile(
        "s300_missile", ManpadsMissileEntity.Kind.S300
    );
    public static final DeferredHolder<EntityType<?>, EntityType<PatriotEntity>> PATRIOT = REGISTRY.register(
        "patriot", () -> Builder.of(PatriotEntity::new, MobCategory.MISC).sized(1.8F, 3.0F).clientTrackingRange(32).updateInterval(2).build("patriot")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> PATRIOT_MISSILE = manpadsMissile(
        "patriot_missile", ManpadsMissileEntity.Kind.PATRIOT
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> BUK_MISSILE = manpadsMissile(
        "buk_missile", ManpadsMissileEntity.Kind.BUK
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> BUK_M3_MISSILE = manpadsMissile(
        "buk_m3_missile", ManpadsMissileEntity.Kind.BUK_M3
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> TOR_MISSILE = manpadsMissile(
        "tor_missile", ManpadsMissileEntity.Kind.TOR
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> ROLAND_MISSILE = manpadsMissile(
        "roland_missile", ManpadsMissileEntity.Kind.ROLAND
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> OSA_MISSILE = manpadsMissile(
        "osa_missile", ManpadsMissileEntity.Kind.OSA
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> TUNGUSKA_MISSILE = manpadsMissile(
        "tunguska_missile", ManpadsMissileEntity.Kind.TUNGUSKA
    );
    public static final DeferredHolder<EntityType<?>, EntityType<AvengerEntity>> AVENGER = REGISTRY.register(
        "avenger", () -> Builder.of(AvengerEntity::new, MobCategory.MISC).sized(1.6F, 2.4F).clientTrackingRange(32).updateInterval(2).build("avenger")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> AVENGER_MISSILE = manpadsMissile(
        "avenger_missile", ManpadsMissileEntity.Kind.AVENGER
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Su24mEntity>> SU24M = REGISTRY.register(
        "su24m", () -> Builder.of(Su24mEntity::new, MobCategory.MISC).sized(3.0F, 3.6F).clientTrackingRange(40).updateInterval(1).fireImmune().build("su24m")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Su25Entity>> SU25 = REGISTRY.register(
        "su25", () -> Builder.of(Su25Entity::new, MobCategory.MISC).sized(2.5F, 2.8F).clientTrackingRange(40).updateInterval(1).fireImmune().build("su25")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Tu95msEntity>> TU95MS = REGISTRY.register(
        "tu95ms",
        () -> Builder.of(Tu95msEntity::new, MobCategory.MISC).sized(3.0F, 4.5F).clientTrackingRange(40).updateInterval(1).fireImmune().build("tu95ms")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<F16Entity>> F16 = REGISTRY.register(
        "f16", () -> Builder.of(F16Entity::new, MobCategory.MISC).sized(2.5F, 2.8F).clientTrackingRange(40).updateInterval(1).fireImmune().build("f16")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> AIM9_MISSILE = manpadsMissile(
        "aim9_missile", ManpadsMissileEntity.Kind.AIM9
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> AIM120_MISSILE = manpadsMissile(
        "aim120_missile", ManpadsMissileEntity.Kind.AIM120
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Mig29Entity>> MIG29 = REGISTRY.register(
        "mig29", () -> Builder.of(Mig29Entity::new, MobCategory.MISC).sized(2.5F, 2.8F).clientTrackingRange(40).updateInterval(1).fireImmune().build("mig29")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> R73_MISSILE = manpadsMissile(
        "r73_missile", ManpadsMissileEntity.Kind.R73
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> R27_MISSILE = manpadsMissile(
        "r27_missile", ManpadsMissileEntity.Kind.R27
    );
    public static final DeferredHolder<EntityType<?>, EntityType<JetOrdnanceEntity>> MK82 = ordnance("mk82", JetOrdnanceEntity.Kind.MK82);
    public static final DeferredHolder<EntityType<?>, EntityType<JetOrdnanceEntity>> S8_ROCKET = ordnance("s8_rocket", JetOrdnanceEntity.Kind.S8);
    public static final DeferredHolder<EntityType<?>, EntityType<JetOrdnanceEntity>> FAB250 = ordnance("fab250", JetOrdnanceEntity.Kind.FAB250);
    public static final DeferredHolder<EntityType<?>, EntityType<JetOrdnanceEntity>> KH25ML = ordnance("kh25ml", JetOrdnanceEntity.Kind.KH25);
    public static final DeferredHolder<EntityType<?>, EntityType<FlareEntity>> FLARE = REGISTRY.register(
        "flare", () -> Builder.<FlareEntity>of(FlareEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(24).updateInterval(2).fireImmune().build("flare")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ChaffEntity>> CHAFF = REGISTRY.register(
        "chaff", () -> Builder.<ChaffEntity>of(ChaffEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(16).updateInterval(4).fireImmune().build("chaff")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<JetWingEntity>> JET_WING = REGISTRY.register(
        "jet_wing",
        () -> Builder.<JetWingEntity>of(JetWingEntity::new, MobCategory.MISC).sized(1.5F, 0.5F).clientTrackingRange(40).updateInterval(4).fireImmune().build("jet_wing")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<StrelaMissileEntity>> STRELA_MISSILE = REGISTRY.register(
        "strela_missile",
        () -> Builder.of(StrelaMissileEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(32)
            .updateInterval(1)
            .fireImmune()
            .build("strela_missile")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<BanderolEntity>> BANDEROL = REGISTRY.register(
        "banderol",
        () -> Builder.of(BanderolEntity::new, MobCategory.MISC).sized(0.45F, 0.45F).clientTrackingRange(32).updateInterval(1).fireImmune().build("banderol")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<StormShadowEntity>> STORM_SHADOW = REGISTRY.register(
        "storm_shadow",
        () -> Builder.of(StormShadowEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.6F)
            .clientTrackingRange(32)
            .updateInterval(1)
            .fireImmune()
            .build("storm_shadow")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TaurusEntity>> TAURUS = REGISTRY.register(
        "taurus",
        () -> Builder.of(TaurusEntity::new, MobCategory.MISC).sized(0.8F, 0.8F).clientTrackingRange(32).updateInterval(1).fireImmune().build("taurus")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Kh101Entity>> KH101 = REGISTRY.register(
        "kh101", () -> Builder.of(Kh101Entity::new, MobCategory.MISC).sized(0.8F, 0.8F).clientTrackingRange(32).updateInterval(1).fireImmune().build("kh101")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Fp5Entity>> FP5 = REGISTRY.register(
        "fp5", () -> Builder.of(Fp5Entity::new, MobCategory.MISC).sized(0.9F, 0.9F).clientTrackingRange(32).updateInterval(1).fireImmune().build("fp5")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<GepardEntity>> GEPARD = REGISTRY.register(
        "gepard", () -> Builder.of(GepardEntity::new, MobCategory.MISC).sized(2.0F, 2.8F).clientTrackingRange(32).updateInterval(2).build("gepard")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<RepellentEntity>> REPELLENT = REGISTRY.register(
        "repellent", () -> Builder.of(RepellentEntity::new, MobCategory.MISC).sized(1.0F, 2.8F).clientTrackingRange(32).updateInterval(2).build("repellent")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<JammerEntity>> TRENCH_JAMMER = jammer("trench_jammer", JammerEntity.Kind.TRENCH, 1.2F, 1.0F);
    public static final DeferredHolder<EntityType<?>, EntityType<JammerEntity>> POLE21 = jammer("pole21", JammerEntity.Kind.POLE21, 1.4F, 9.6F);
    public static final DeferredHolder<EntityType<?>, EntityType<SirenEntity>> SIREN = REGISTRY.register(
        "siren", () -> Builder.of(SirenEntity::new, MobCategory.MISC).sized(0.75F, 0.9F).clientTrackingRange(16).updateInterval(20).build("siren")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ShilkaEntity>> SHILKA = REGISTRY.register(
        "shilka", () -> Builder.of(ShilkaEntity::new, MobCategory.MISC).sized(2.0F, 2.6F).clientTrackingRange(32).updateInterval(2).build("shilka")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TunguskaEntity>> TUNGUSKA = REGISTRY.register(
        "tunguska", () -> Builder.of(TunguskaEntity::new, MobCategory.MISC).sized(2.0F, 2.8F).clientTrackingRange(32).updateInterval(2).build("tunguska")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<DerivatsiyaEntity>> DERIVATSIYA = REGISTRY.register(
        "derivatsiya",
        () -> Builder.of(DerivatsiyaEntity::new, MobCategory.MISC).sized(2.0F, 2.8F).clientTrackingRange(32).updateInterval(2).build("derivatsiya")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> IGLA_MISSILE = manpadsMissile(
        "igla_missile", ManpadsMissileEntity.Kind.IGLA
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> STINGER_MISSILE = manpadsMissile(
        "stinger_missile", ManpadsMissileEntity.Kind.STINGER
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ArmyTruckEntity>> KAMAZ = truck("kamaz43118", ArmyTruckEntity.Kind.KAMAZ);
    public static final DeferredHolder<EntityType<?>, EntityType<CommandPostEntity>> KAMAZ_KP = commandPost("kamaz43118_kp", ArmyTruckEntity.Kind.KAMAZ_KP);
    public static final DeferredHolder<EntityType<?>, EntityType<LaunchRampEntity>> LAUNCH_RAMP = REGISTRY.register(
        "launch_ramp",
        () -> Builder.<LaunchRampEntity>of(LaunchRampEntity::new, MobCategory.MISC).sized(1.6F, 1.8F).clientTrackingRange(32).updateInterval(20).build("launch_ramp")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<LaunchRampEntity>> LIGHT_RAMP = REGISTRY.register(
        "light_ramp",
        () -> Builder.<LaunchRampEntity>of((type, level) -> new LaunchRampEntity(type, level, LaunchRampEntity.LIGHT), MobCategory.MISC)
            .sized(1.0F, 1.2F)
            .clientTrackingRange(32)
            .updateInterval(20)
            .build("light_ramp")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ArmyTruckEntity>> MAN = truck("man_hx77", ArmyTruckEntity.Kind.MAN);
    public static final DeferredHolder<EntityType<?>, EntityType<CommandPostEntity>> MAN_KP = commandPost("man_hx77_kp", ArmyTruckEntity.Kind.MAN_KP);
    public static final DeferredHolder<EntityType<?>, EntityType<CommandPostEntity>> HEMTT_KP = commandPost("hemtt_kp", ArmyTruckEntity.Kind.HEMTT_KP);
    public static final DeferredHolder<EntityType<?>, EntityType<RadarTruckEntity>> MAN_TRML = radarTruck("man_hx77_trml", ArmyTruckEntity.Kind.MAN_TRML);
    public static final DeferredHolder<EntityType<?>, EntityType<RadarTruckEntity>> KAMAZ_KASTA = radarTruck(
        "kamaz43118_kasta", ArmyTruckEntity.Kind.KAMAZ_KASTA
    );
    public static final DeferredHolder<EntityType<?>, EntityType<RadarTruckEntity>> S300_RADAR = radarTruck("s300_30n6", ArmyTruckEntity.Kind.S300_RADAR);
    public static final DeferredHolder<EntityType<?>, EntityType<PatriotRadarEntity>> PATRIOT_RADAR = REGISTRY.register(
        "patriot_radar",
        () -> Builder.of(PatriotRadarEntity::new, MobCategory.MISC).sized(1.0F, 2.8F).clientTrackingRange(32).updateInterval(2).build("patriot_radar")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ArmyTruckEntity>> HMMWV = truck("hmmwv", ArmyTruckEntity.Kind.HMMWV);
    public static final DeferredHolder<EntityType<?>, EntityType<ArmyTruckEntity>> TIGR = truck("tigr", ArmyTruckEntity.Kind.TIGR);
    public static final DeferredHolder<EntityType<?>, EntityType<ArmyTruckEntity>> TYPHOON = truck("typhoon", ArmyTruckEntity.Kind.TYPHOON);
    public static final DeferredHolder<EntityType<?>, EntityType<ContainerEntity>> CONTAINER_CAMO = REGISTRY.register(
        "container_camo",
        () -> Builder.of(ContainerEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(32).updateInterval(40).build("container_camo")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HimarsEntity>> HIMARS = REGISTRY.register(
        "himars", () -> Builder.of(HimarsEntity::new, MobCategory.MISC).sized(1.0F, 3.0F).clientTrackingRange(32).updateInterval(2).build("himars")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HimarsEntity>> HIMARS_ATACMS = REGISTRY.register(
        "himars_atacms",
        () -> Builder.<HimarsEntity>of(HimarsEntity::atacmsCarrier, MobCategory.MISC).sized(1.0F, 3.0F).clientTrackingRange(32).updateInterval(2).build("himars_atacms")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HimarsRocketEntity>> HIMARS_ROCKET = REGISTRY.register(
        "himars_rocket",
        () -> Builder.of(HimarsRocketEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(24).updateInterval(2).build("himars_rocket")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HimarsRocketEntity>> ATACMS = REGISTRY.register(
        "atacms", () -> Builder.of(HimarsRocketEntity::new, MobCategory.MISC).sized(0.7F, 0.7F).clientTrackingRange(32).updateInterval(2).build("atacms")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TornadoEntity>> TORNADO = REGISTRY.register(
        "tornado", () -> Builder.of(TornadoEntity::new, MobCategory.MISC).sized(1.0F, 3.0F).clientTrackingRange(32).updateInterval(2).build("tornado")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HimarsRocketEntity>> TORNADO_ROCKET = REGISTRY.register(
        "tornado_rocket",
        () -> Builder.of(HimarsRocketEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(24).updateInterval(2).build("tornado_rocket")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<Tos2Entity>> TOS2 = REGISTRY.register(
        "tos2", () -> Builder.of(Tos2Entity::new, MobCategory.MISC).sized(1.0F, 3.0F).clientTrackingRange(32).updateInterval(2).build("tos2")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HimarsRocketEntity>> TOS2_ROCKET = REGISTRY.register(
        "tos2_rocket",
        () -> Builder.of(HimarsRocketEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(24).updateInterval(2).build("tos2_rocket")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<IskanderEntity>> ISKANDER = REGISTRY.register(
        "iskander", () -> Builder.of(IskanderEntity::new, MobCategory.MISC).sized(1.0F, 3.0F).clientTrackingRange(32).updateInterval(2).build("iskander")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HimarsRocketEntity>> ISKANDER_MISSILE = REGISTRY.register(
        "iskander_missile",
        () -> Builder.of(HimarsRocketEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).clientTrackingRange(32).updateInterval(2).build("iskander_missile")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<NeptuneEntity>> NEPTUNE = REGISTRY.register(
        "neptune", () -> Builder.of(NeptuneEntity::new, MobCategory.MISC).sized(1.0F, 3.0F).clientTrackingRange(32).updateInterval(2).build("neptune")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<NeptuneMissileEntity>> NEPTUNE_MISSILE = REGISTRY.register(
        "neptune_missile",
        () -> Builder.of(NeptuneMissileEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.6F)
            .clientTrackingRange(32)
            .updateInterval(1)
            .fireImmune()
            .build("neptune_missile")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<HowitzerEntity>> AKATSIYA = howitzer("akatsiya", HowitzerEntity.Gun.AKATSIYA);
    public static final DeferredHolder<EntityType<?>, EntityType<HowitzerEntity>> M109 = howitzer("m109", HowitzerEntity.Gun.M109);
    public static final DeferredHolder<EntityType<?>, EntityType<HowitzerEntity>> PZH2000 = howitzer("pzh2000", HowitzerEntity.Gun.PZH2000);
    public static final DeferredHolder<EntityType<?>, EntityType<ShellEntity>> SHELL_152 = shell("shell_152");
    public static final DeferredHolder<EntityType<?>, EntityType<ShellEntity>> SHELL_155 = shell("shell_155");
    public static final DeferredHolder<EntityType<?>, EntityType<PantsirEntity>> PANTSIR = REGISTRY.register(
        "pantsir", () -> Builder.of(PantsirEntity::new, MobCategory.MISC).sized(1.0F, 2.8F).clientTrackingRange(32).updateInterval(2).build("pantsir")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TechnicalEntity>> HILUX_M2 = REGISTRY.register(
        "hilux_m2", () -> Builder.of(TechnicalEntity::new, MobCategory.MISC).sized(1.0F, 2.4F).clientTrackingRange(32).updateInterval(2).build("hilux_m2")
    );
    public static final DeferredHolder<EntityType<?>, EntityType<SkynexEntity>> SKYNEX = REGISTRY.register(
        "skynex", () -> Builder.of(SkynexEntity::new, MobCategory.MISC).sized(1.0F, 2.8F).clientTrackingRange(32).updateInterval(2).build("skynex")
    );

    private static DeferredHolder<EntityType<?>, EntityType<HowitzerEntity>> howitzer(String name, HowitzerEntity.Gun gun) {
        return REGISTRY.register(
            name,
            () -> Builder.<HowitzerEntity>of((type, level) -> new HowitzerEntity(type, level, gun), MobCategory.MISC)
                .sized(2.0F, 2.8F)
                .clientTrackingRange(32)
                .updateInterval(2)
                .build(name)
        );
    }

    private static DeferredHolder<EntityType<?>, EntityType<JetOrdnanceEntity>> ordnance(String name, JetOrdnanceEntity.Kind kind) {
        return REGISTRY.register(
            name,
            () -> Builder.<JetOrdnanceEntity>of((type, level) -> new JetOrdnanceEntity(type, level, kind), MobCategory.MISC)
                .sized(0.4F, 0.4F)
                .clientTrackingRange(32)
                .updateInterval(10)
                .fireImmune()
                .build(name)
        );
    }

    private static DeferredHolder<EntityType<?>, EntityType<ShellEntity>> shell(String name) {
        return REGISTRY.register(
            name, () -> Builder.of(ShellEntity::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(24).updateInterval(2).fireImmune().build(name)
        );
    }

    private static DeferredHolder<EntityType<?>, EntityType<ManpadsMissileEntity>> manpadsMissile(String name, ManpadsMissileEntity.Kind kind) {
        return REGISTRY.register(
            name,
            () -> Builder.<ManpadsMissileEntity>of((type, level) -> new ManpadsMissileEntity(type, level, kind), MobCategory.MISC)
                .sized(0.25F, 0.25F)
                .clientTrackingRange(32)
                .updateInterval(1)
                .build(name)
        );
    }

    private static DeferredHolder<EntityType<?>, EntityType<ArmyTruckEntity>> truck(String name, ArmyTruckEntity.Kind kind) {
        return REGISTRY.register(
            name,
            () -> Builder.<ArmyTruckEntity>of((type, level) -> new ArmyTruckEntity(type, level, kind), MobCategory.MISC)
                .sized(1.0F, 2.8F)
                .clientTrackingRange(32)
                .updateInterval(2)
                .build(name)
        );
    }

    private static DeferredHolder<EntityType<?>, EntityType<CommandPostEntity>> commandPost(String name, ArmyTruckEntity.Kind kind) {
        return REGISTRY.register(
            name,
            () -> Builder.<CommandPostEntity>of((type, level) -> new CommandPostEntity(type, level, kind), MobCategory.MISC)
                .sized(1.0F, 2.8F)
                .clientTrackingRange(32)
                .updateInterval(2)
                .build(name)
        );
    }

    private static DeferredHolder<EntityType<?>, EntityType<RadarTruckEntity>> radarTruck(String name, ArmyTruckEntity.Kind kind) {
        return REGISTRY.register(
            name,
            () -> Builder.<RadarTruckEntity>of((type, level) -> new RadarTruckEntity(type, level, kind), MobCategory.MISC)
                .sized(1.0F, 2.8F)
                .clientTrackingRange(32)
                .updateInterval(2)
                .build(name)
        );
    }

    private static DeferredHolder<EntityType<?>, EntityType<JammerEntity>> jammer(String name, JammerEntity.Kind kind, float width, float height) {
        return REGISTRY.register(
            name,
            () -> Builder.<JammerEntity>of((type, level) -> new JammerEntity(type, level, kind), MobCategory.MISC)
                .sized(width, height)
                .clientTrackingRange(32)
                .updateInterval(20)
                .build(name)
        );
    }

    private ModEntities() {
    }
}
