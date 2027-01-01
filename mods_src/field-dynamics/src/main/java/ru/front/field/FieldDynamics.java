package ru.front.field;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import ru.front.field.physics.Trauma.Care;

@Mod(FieldDynamics.ID)
public final class FieldDynamics {
    public static final String ID = "fielddynamics";
    public static final Logger LOG = LogUtils.getLogger();
    public static ResourceLocation key(String path){return new ResourceLocation(ID,path);}
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,ID);
    public static final RegistryObject<net.minecraft.world.entity.EntityType<ScrapWheel>> SCRAP=ENTITIES.register("scrap_wheel",()->
        net.minecraft.world.entity.EntityType.Builder.<ScrapWheel>of(ScrapWheel::new,net.minecraft.world.entity.MobCategory.MISC)
            .sized(.72f,.86f).clientTrackingRange(9).updateInterval(2).build(ID+":scrap_wheel"));
    public static final RegistryObject<net.minecraft.world.entity.EntityType<CometRig>> RIG=ENTITIES.register("comet_carrier",()->
        net.minecraft.world.entity.EntityType.Builder.<CometRig>of(CometRig::new,net.minecraft.world.entity.MobCategory.MISC)
            .sized(3.2f,3.2f).clientTrackingRange(12).updateInterval(1).build(ID+":comet_carrier"));
    public static final RegistryObject<net.minecraft.world.entity.EntityType<CometFlight>> FLIGHT=ENTITIES.register("comet_arc",()->
        net.minecraft.world.entity.EntityType.Builder.<CometFlight>of(CometFlight::new,net.minecraft.world.entity.MobCategory.MISC)
            .sized(.9f,.9f).clientTrackingRange(12).updateInterval(1).noSave().build(ID+":comet_arc"));
    public static final RegistryObject<Item> CARRIER=ITEMS.register("comet_carrier",CometRig.Kit::new);
    public static final RegistryObject<Item> COMET=ITEMS.register("comet",()->new Item(new Item.Properties().stacksTo(4)));
    public static final RegistryObject<Item> AURORA=ITEMS.register("aurora",()->new Item(new Item.Properties().stacksTo(4)));
    public static final RegistryObject<Item> BANDAGE=ITEMS.register("field_dressing",()->new MedicalSupply(Care.BANDAGE));
    public static final RegistryObject<Item> SPLINT=ITEMS.register("splint",()->new MedicalSupply(Care.SPLINT));
    public static final RegistryObject<Item> PAIN=ITEMS.register("pain_relief",()->new MedicalSupply(Care.PAINKILLER));
    public static final RegistryObject<Item> TOOLS=ITEMS.register("tool_roll",()->new ToolRoll());

    public static final RegistryObject<Item> CABLE=ITEMS.register("winch",Cable::new);
    public static final RegistryObject<Item> WHEEL=ITEMS.register("replacement_wheel",()->new Item(new Item.Properties().stacksTo(4)));
    public static final RegistryObject<Item> LINK=ITEMS.register("track_section",()->new Item(new Item.Properties().stacksTo(8)));

    public static final ForgeConfigSpec.DoubleValue IMPACT, RECOIL, LIGHT, SHAKE;
    public static final ForgeConfigSpec.BooleanValue ADAPTIVE, TRACKS, REAL_DRIVE, INJURIES;
    public static final ForgeConfigSpec.IntValue CHAINS, TOW_DISTANCE, SMOKE_SECONDS, PARTICLES;
    private static final ForgeConfigSpec SERVER,CLIENT;
    static {
        var b=new ForgeConfigSpec.Builder();
        IMPACT=b.comment("0 выключает только новые повреждения при столкновениях").defineInRange("crashScale",1.0,0.0,3.0);
        TRACKS=b.comment("При первом старте мира включить цепь с физическими звеньями IVF").define("physicalTracks",true);
        ADAPTIVE=b.comment("Приоритет цепи у экипажа, в колонне катки и огибающая лента").define("adaptiveTracks",true);
        CHAINS=b.comment("Верхняя граница одновременно считаемых полных цепей на измерение").defineInRange("maxChainVehicles",2,1,16);
        REAL_DRIVE=b.comment("Первоначальный выбор физической модели без аркадного подъёма").define("realisticDrive",true);
        TOW_DISTANCE=b.comment("Если взрыв внутри мастерской, сколько блоков нужно проехать на буксире").defineInRange("evacuationBlocks",8,2,128);
        INJURIES=b.comment("Травмы, переломы и кровопотеря").define("injuries",true);
        SERVER=b.build();
        var c=new ForgeConfigSpec.Builder();
        RECOIL=c.defineInRange("recoilScale",1.0,.6,1.8);
        LIGHT=c.comment("0 отключает дополнительную световую вспышку").defineInRange("flashScale",.85,0,1.5);
        SHAKE=c.defineInRange("blastShake",.72,0,1.5);
        SMOKE_SECONDS=c.defineInRange("smokeSeconds",24,15,45);
        PARTICLES=c.comment("Общий лимит дополнительных частиц в кадре").defineInRange("effectBudget",480,96,1200);
        CLIENT=c.build();
    }
    public FieldDynamics(){
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);ENTITIES.register(bus);
        bus.addListener(this::tabs);
        bus.addListener(PackCompat::setup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER,SERVER);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT,CLIENT);
        MinecraftForge.EVENT_BUS.register(Medicine.class);
        MinecraftForge.EVENT_BUS.register(Fleet.class);
        MinecraftForge.EVENT_BUS.register(MtsFleet.class);MinecraftForge.EVENT_BUS.register(ToolRoll.Targets.class);
        MinecraftForge.EVENT_BUS.register(FieldCommands.class);
        FieldNetwork.init();
        LOG.info("Field Dynamics 1.0.0, IVF / FLPV / TaCZ");
    }
    private void tabs(BuildCreativeModeTabContentsEvent event) {
        String tab=event.getTabKey().location().toString();
        if(tab.equals("ivf:vehicles")||tab.equals("fullfud:fullfud_tab")||event.getTabKey()==CreativeModeTabs.COMBAT){
            event.accept(CARRIER.get());event.accept(COMET.get());event.accept(AURORA.get());
        }
        if(event.getTabKey()==CreativeModeTabs.TOOLS_AND_UTILITIES){event.accept(TOOLS.get());event.accept(CABLE.get());event.accept(WHEEL.get());event.accept(LINK.get());}
        if(event.getTabKey()==CreativeModeTabs.COMBAT){
            event.accept(BANDAGE.get());event.accept(SPLINT.get());event.accept(PAIN.get());
        }
    }
}
