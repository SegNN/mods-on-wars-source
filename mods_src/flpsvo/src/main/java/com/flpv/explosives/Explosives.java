package com.flpv.explosives;

import com.flpv.explosives.client.render.GrenadeRenderer;
import com.flpv.explosives.client.render.LepestokRenderer;
import com.flpv.explosives.client.render.Pmn1Renderer;
import com.flpv.explosives.client.render.ShrapnelRenderer;
import com.flpv.explosives.client.render.Tm62MRenderer;
import com.flpv.explosives.command.DebugCommand;
import com.flpv.explosives.entity.GrenadeEntity;
import com.flpv.explosives.entity.LepestokEntity;
import com.flpv.explosives.entity.Pmn1Entity;
import com.flpv.explosives.entity.ShrapnelEntity;
import com.flpv.explosives.entity.Tm62MEntity;
import com.flpv.explosives.item.GrenadeItem;
import com.flpv.explosives.item.LepestokItem;
import com.flpv.explosives.item.Pmn1Item;
import com.flpv.explosives.item.Tm62MItem;
import com.flpv.explosives.network.ExplosivesChannel;
import com.mojang.logging.LogUtils;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod("explosives")
public class Explosives {
   public static final String MODID = "explosives";
   public static boolean debugMode = false;
   public static final Logger LOGGER = LogUtils.getLogger();
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "explosives");
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "explosives");
   public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "explosives");
   public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "explosives");
   public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, "explosives");
   public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "explosives");
   public static final RegistryObject<EntityType<GrenadeEntity>> GRENADE_ENTITY = ENTITY_TYPES.register(
      "grenade",
      () -> Builder.<GrenadeEntity>of(GrenadeEntity::new, MobCategory.MISC)
         .sized(0.25F, 0.25F)
         .clientTrackingRange(8)
         .updateInterval(1)
         .setShouldReceiveVelocityUpdates(false)
         .build("grenade")
   );
   public static final RegistryObject<EntityType<ShrapnelEntity>> SHRAPNEL_ENTITY = ENTITY_TYPES.register(
      "shrapnel", () -> Builder.<ShrapnelEntity>of(ShrapnelEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(4).updateInterval(1).build("shrapnel")
   );
   public static final RegistryObject<EntityType<Tm62MEntity>> TM_62M_ENTITY = ENTITY_TYPES.register(
      "tm_62m",
      () -> Builder.<Tm62MEntity>of(Tm62MEntity::new, MobCategory.MISC)
         .sized(0.6F, 0.2F)
         .clientTrackingRange(6)
         .updateInterval(2)
         .setShouldReceiveVelocityUpdates(false)
         .build("tm_62m")
   );
   public static final RegistryObject<EntityType<LepestokEntity>> LEPESTOK_ENTITY = ENTITY_TYPES.register(
      "lepestok",
      () -> Builder.<LepestokEntity>of(LepestokEntity::new, MobCategory.MISC)
         .sized(0.3F, 0.1F)
         .clientTrackingRange(4)
         .updateInterval(2)
         .setShouldReceiveVelocityUpdates(false)
         .build("lepestok")
   );
   public static final RegistryObject<EntityType<Pmn1Entity>> PMN_1_ENTITY = ENTITY_TYPES.register(
      "pmn_1",
      () -> Builder.<Pmn1Entity>of(Pmn1Entity::new, MobCategory.MISC)
         .sized(0.4F, 0.2F)
         .clientTrackingRange(5)
         .updateInterval(2)
         .setShouldReceiveVelocityUpdates(false)
         .build("pmn_1")
   );
   public static final RegistryObject<Item> RGD_5 = ITEMS.register(
      "rgd_5", () -> new GrenadeItem(new Properties().stacksTo(1), 74, false, 150, 12.0F, 25.0, 3.0F, 10.0F, 3.5F)
   );
   public static final RegistryObject<Item> RGO = ITEMS.register(
      "rgo", () -> new GrenadeItem(new Properties().stacksTo(1), 74, true, 450, 16.0F, 100.0, 6.0F, 30.0F, 4.5F)
   );
   public static final RegistryObject<Item> RGN = ITEMS.register(
      "rgn", () -> new GrenadeItem(new Properties().stacksTo(1), 74, true, 180, 18.0F, 25.0, 4.0F, 12.0F, 4.2F)
   );
   public static final RegistryObject<Item> M67 = ITEMS.register(
      "m67", () -> new GrenadeItem(new Properties().stacksTo(1), 90, false, 180, 12.0F, 15.0, 5.0F, 15.0F, 8.0F)
   );
   public static final RegistryObject<Item> L109A2 = ITEMS.register(
      "l109a2", () -> new GrenadeItem(new Properties().stacksTo(1), 70, false, 250, 15.0F, 200.0, 10.0F, 50.0F, 3.8F)
   );
   public static final RegistryObject<Item> DM51A3 = ITEMS.register(
      "dm51a3", () -> new GrenadeItem(new Properties().stacksTo(1), 90, false, 200, 16.0F, 2.0, 10.0F, 15.0F, 1.5F)
   );
   public static final RegistryObject<Item> F_1 = ITEMS.register(
      "f_1", () -> new GrenadeItem(new Properties().stacksTo(1), 74, false, 350, 14.0F, 200.0, 30.0F, 60.0F, 3.8F)
   );
   public static final RegistryObject<Item> TM_62M = ITEMS.register("tm_62m", () -> new Tm62MItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> LEPESTOK = ITEMS.register("lepestok", () -> new LepestokItem(new Properties().stacksTo(16)));
   public static final RegistryObject<Item> PMN_1 = ITEMS.register("pmn_1", () -> new Pmn1Item(new Properties().stacksTo(16)));
   public static final RegistryObject<CreativeModeTab> EXPLOSIVES_TAB = CREATIVE_MODE_TABS.register(
      "explosives_tab",
      () -> CreativeModeTab.builder()
         .icon(() -> ((Item)RGD_5.get()).getDefaultInstance())
         .title(Component.translatable("creativetab.explosives_tab"))
         .displayItems((var0, var1) -> {
            var1.accept((ItemLike)RGD_5.get());
            var1.accept((ItemLike)RGO.get());
            var1.accept((ItemLike)RGN.get());
            var1.accept((ItemLike)M67.get());
            var1.accept((ItemLike)L109A2.get());
            var1.accept((ItemLike)DM51A3.get());
            var1.accept((ItemLike)F_1.get());
            var1.accept((ItemLike)TM_62M.get());
            var1.accept((ItemLike)LEPESTOK.get());
            var1.accept((ItemLike)PMN_1.get());
         })
         .build()
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_CLOSE = SOUND_EVENTS.register(
      "explosion_close", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("explosives", "explosion_close"))
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_MEDIUM = SOUND_EVENTS.register(
      "explosion_medium", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("explosives", "explosion_medium"))
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_FAR = SOUND_EVENTS.register(
      "explosion_far", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("explosives", "explosion_far"))
   );
   public static final RegistryObject<SoundEvent> EXPLOSION_VERYFAR = SOUND_EVENTS.register(
      "explosion_veryfar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("explosives", "explosion_veryfar"))
   );
   public static final RegistryObject<SoundEvent> PINPULL = SOUND_EVENTS.register(
      "pinpull", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("explosives", "pinpull"))
   );
   public static final RegistryObject<SoundEvent> THROW_OVERHAND = SOUND_EVENTS.register(
      "throw_overhand", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("explosives", "throw_overhand"))
   );
   public static final RegistryObject<SoundEvent> THROW_POP = SOUND_EVENTS.register(
      "throw_pop", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("explosives", "throw_pop"))
   );
   public static final RegistryObject<SoundEvent> SHRAPNEL_HIT = SOUND_EVENTS.register(
      "shrapnel_hit", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("explosives", "shrapnel_hit"))
   );

   public Explosives(FMLJavaModLoadingContext var1) {
      GeckoLib.initialize();
      IEventBus var2 = var1.getModEventBus();
      var2.addListener(this::commonSetup);
      ITEMS.register(var2);
      CREATIVE_MODE_TABS.register(var2);
      SOUND_EVENTS.register(var2);
      PARTICLE_TYPES.register(var2);
      ENTITY_TYPES.register(var2);
      MinecraftForge.EVENT_BUS.register(this);
   }

   private void commonSetup(FMLCommonSetupEvent var1) {
      var1.enqueueWork(ExplosivesChannel::register);
   }

   @SubscribeEvent
   public void onRegisterCommands(RegisterCommandsEvent var1) {
      DebugCommand.register(var1.getDispatcher());
   }

   @EventBusSubscriber(
      modid = "explosives",
      bus = Bus.MOD,
      value = {Dist.CLIENT}
   )
   public static class ClientModEvents {
      @SubscribeEvent
      public static void onClientSetup(FMLClientSetupEvent var0) {
      }

      @SubscribeEvent
      public static void registerRenderers(RegisterRenderers var0) {
         var0.registerEntityRenderer((EntityType)Explosives.GRENADE_ENTITY.get(), GrenadeRenderer::new);
         var0.registerEntityRenderer((EntityType)Explosives.SHRAPNEL_ENTITY.get(), ShrapnelRenderer::new);
         var0.registerEntityRenderer((EntityType)Explosives.TM_62M_ENTITY.get(), Tm62MRenderer::new);
         var0.registerEntityRenderer((EntityType)Explosives.LEPESTOK_ENTITY.get(), LepestokRenderer::new);
         var0.registerEntityRenderer((EntityType)Explosives.PMN_1_ENTITY.get(), Pmn1Renderer::new);
      }
   }
}
