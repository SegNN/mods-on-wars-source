package com.flpv.entity;

import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.lumber.LumberPieceEntity;
import com.flpv.raid.SquareBotEntity;
import com.flpv.weed.WeedStashEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class FLPVEntities {
   public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "flpv");
   public static final RegistryObject<EntityType<AirstrikeMissileEntity>> AIRSTRIKE_MISSILE = ENTITY_TYPES.register(
      "airstrike_missile",
      () -> Builder.of(AirstrikeMissileEntity::new, MobCategory.MISC)
         .sized(1.2F, 1.2F)
         .clientTrackingRange(512)
         .updateInterval(1)
         .fireImmune()
         .noSummon()
         .build("airstrike_missile")
   );
   public static final RegistryObject<EntityType<FLPVDummyEntity>> DUMMY_ENTITY = ENTITY_TYPES.register(
      "dummy", () -> Builder.of(FLPVDummyEntity::new, MobCategory.CREATURE).sized(0.6F, 1.8F).clientTrackingRange(64).updateInterval(2).build("dummy")
   );
   public static final RegistryObject<EntityType<FLPVTerminalEntity>> TERMINAL = ENTITY_TYPES.register(
      "terminal",
      () -> Builder.of(FLPVTerminalEntity::new, MobCategory.MISC)
         .sized(0.7F, 1.0F)
         .clientTrackingRange(64)
         .updateInterval(40)
         .fireImmune()
         .noSummon()
         .build("terminal")
   );
   public static final RegistryObject<EntityType<FLPVCrateEntity>> CRATE = ENTITY_TYPES.register(
      "crate",
      () -> Builder.of(FLPVCrateEntity::new, MobCategory.MISC).sized(1.1F, 0.8F).clientTrackingRange(64).updateInterval(1).fireImmune().noSummon().build("crate")
   );
   public static final RegistryObject<EntityType<LumberPieceEntity>> LUMBER = ENTITY_TYPES.register(
      "lumber_piece",
      () -> Builder.of(LumberPieceEntity::new, MobCategory.MISC)
         .sized(1.0F, 0.8F)
         .clientTrackingRange(8)
         .updateInterval(1)
         .fireImmune()
         .noSummon()
         .build("lumber_piece")
   );
   public static final RegistryObject<EntityType<FLPVSpeedPointEntity>> SPEED_POINT = ENTITY_TYPES.register(
      "speed_point",
      () -> Builder.of(FLPVSpeedPointEntity::new, MobCategory.MISC)
         .sized(0.8F, 1.6F)
         .clientTrackingRange(32)
         .updateInterval(40)
         .fireImmune()
         .noSummon()
         .build("speed_point")
   );
   public static final RegistryObject<EntityType<ConvoyBotEntity>> CONVOY_BOT = ENTITY_TYPES.register(
      "convoy_bot",
      () -> Builder.of(ConvoyBotEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(12).updateInterval(1).noSummon().build("convoy_bot")
   );
   public static final RegistryObject<EntityType<SquareBotEntity>> SQUARE_BOT = ENTITY_TYPES.register(
      "square_bot",
      () -> Builder.of(SquareBotEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(12).updateInterval(2).noSummon().build("square_bot")
   );
   public static final RegistryObject<EntityType<WeedStashEntity>> WEED_STASH = ENTITY_TYPES.register(
      "weed_stash",
      () -> Builder.<WeedStashEntity>of(WeedStashEntity::new, MobCategory.MISC)
         .sized(0.25F, 0.12F)
         .clientTrackingRange(32)
         .updateInterval(2)
         .fireImmune()
         .noSummon()
         .build("weed_stash")
   );
   public static final RegistryObject<EntityType<PvdBodyEntity>> PVD_BODY = ENTITY_TYPES.register(
      "pvd_body",
      () -> Builder.of(PvdBodyEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(0).fireImmune().noSave().noSummon().build("pvd_body")
   );

   public static void register(IEventBus var0) {
      ENTITY_TYPES.register(var0);
   }
}
