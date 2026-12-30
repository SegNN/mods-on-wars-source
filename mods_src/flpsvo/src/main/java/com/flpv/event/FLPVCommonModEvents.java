package com.flpv.event;

import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVEntities;
import com.flpv.ragdoll.entity.FLPVRagdollEntities;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.raid.SquareBotEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "flpv",
   bus = Bus.MOD
)
public final class FLPVCommonModEvents {
   private FLPVCommonModEvents() {
   }

   @SubscribeEvent
   public static void registerAttributes(EntityAttributeCreationEvent var0) {
      var0.put((EntityType)FLPVRagdollEntities.RAGDOLL.get(), RagdollEntity.createAttributes().build());
      var0.put((EntityType)FLPVEntities.DUMMY_ENTITY.get(), FLPVDummyEntity.createAttributes().build());
      var0.put((EntityType)FLPVEntities.CONVOY_BOT.get(), ConvoyBotEntity.createAttributes().build());
      var0.put((EntityType)FLPVEntities.SQUARE_BOT.get(), SquareBotEntity.createRaiderAttributes().build());
   }
}
