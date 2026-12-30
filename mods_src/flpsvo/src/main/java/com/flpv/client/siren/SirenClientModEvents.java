package com.flpv.client.siren;

import com.flpv.block.FLPVBlocks;
import com.flpv.block.entity.FLPVBlockEntities;
import com.flpv.siren.SirenPanelBlock;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.client.event.RegisterColorHandlersEvent.Block;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "flpv",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class SirenClientModEvents {
   private SirenClientModEvents() {
   }

   @SubscribeEvent
   public static void registerRenderers(RegisterRenderers var0) {
      var0.registerBlockEntityRenderer((BlockEntityType)FLPVBlockEntities.SIREN.get(), SirenRenderer::new);
   }

   @SubscribeEvent
   public static void registerAdditionalModels(RegisterAdditional var0) {
      var0.register(SirenRenderer.ROTOR_MODEL);
   }

   @SubscribeEvent
   public static void registerBlockColors(Block var0) {
      var0.register(
         (var0x, var1, var2, var3) -> var3 == 0 ? ((DyeColor)var0x.getValue(SirenPanelBlock.COLOR)).getMapColor().col : 16777215,
         new net.minecraft.world.level.block.Block[]{(net.minecraft.world.level.block.Block)FLPVBlocks.SIREN_PANEL.get()}
      );
   }
}
