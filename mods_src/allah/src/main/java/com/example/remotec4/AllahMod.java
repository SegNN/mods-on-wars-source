package com.example.remotec4;

import com.example.remotec4.api.collision.C4OBBCollisionProviders;
import com.example.remotec4.compat.ImmersiveVehiclesOBBProvider;
import com.example.remotec4.entity.C4ChargeEntity;
import com.example.remotec4.item.C4ChargeItem;
import com.example.remotec4.item.NokiaDetonatorItem;
import com.example.remotec4.item.SuicideVestItem;
import com.example.remotec4.network.ModNetwork;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.GeckoLib;

@Mod("allah")
public class AllahMod {
    public static final String MODID = "allah";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "allah");
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "allah");
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, "allah");
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "allah");
    public static final RegistryObject<SoundEvent> BOOM = SOUNDS.register("boom", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("allah", "boom")));
    public static final RegistryObject<SoundEvent> BOOM_3P = SOUNDS.register("boom_3p", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("allah", "boom_3p")));
    public static final RegistryObject<SoundEvent> BOOM_FAR = SOUNDS.register("boom_far", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("allah", "boom_far")));
    public static final RegistryObject<SoundEvent> BOOM_VERYFAR = SOUNDS.register(
        "boom_veryfar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("allah", "boom_veryfar"))
    );
    public static final RegistryObject<SoundEvent> NOKIA_DING_DING = SOUNDS.register(
        "nokia_ding_ding", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("allah", "nokia_ding_ding"))
    );
    public static final RegistryObject<SimpleParticleType> C4_FLASH = PARTICLES.register("c4_flash", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> C4_SHOCKWAVE = PARTICLES.register("c4_shockwave", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> C4_SMOKE = PARTICLES.register("c4_smoke", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> C4_SPARK = PARTICLES.register("c4_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> C4_CLUSTER = PARTICLES.register("c4_cluster", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> C4_LARGE_SMOKE = PARTICLES.register("c4_large_smoke", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> C4_SAND_DEBRIS = PARTICLES.register("c4_sand_debris", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> C4_SAND_DUST = PARTICLES.register("c4_sand_dust", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> C4_WATER_BUBBLE = PARTICLES.register("c4_water_bubble", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> C4_WATER_SPLASH = PARTICLES.register("c4_water_splash", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> C4_WATER_MIST = PARTICLES.register("c4_water_mist", () -> new SimpleParticleType(false));
    public static final RegistryObject<EntityType<C4ChargeEntity>> C4_CHARGE_ENTITY = ENTITIES.register(
        "c4_charge", () -> Builder.<C4ChargeEntity>of(C4ChargeEntity::new, MobCategory.MISC).sized(0.4F, 0.13333334F).clientTrackingRange(64).updateInterval(1).build("c4_charge")
    );
    public static final RegistryObject<Item> C4_ITEM = ITEMS.register("c4", () -> new C4ChargeItem(new Properties().stacksTo(16)));
    public static final RegistryObject<Item> TAB_ICON = ITEMS.register("tab_icon", () -> new Item(new Properties().stacksTo(1)));
    public static final RegistryObject<Item> NOKIA_DETONATOR = ITEMS.register("nokia", () -> new NokiaDetonatorItem(new Properties().stacksTo(1).durability(128)));
    public static final RegistryObject<Item> ARMOR_SMERTNIKA = ITEMS.register(
        "armor_smertnika", () -> new SuicideVestItem(ArmorMaterials.CHAIN, new Properties())
    );

    public AllahMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        GeckoLib.initialize();
        ModNetwork.register();
        ITEMS.register(bus);
        ModCreativeTabs.register(bus);
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
    }

    static {
        C4OBBCollisionProviders.register(new ImmersiveVehiclesOBBProvider());
    }
}
