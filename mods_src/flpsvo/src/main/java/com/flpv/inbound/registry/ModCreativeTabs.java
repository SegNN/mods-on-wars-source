package com.flpv.inbound.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
   public static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "flpv");
   public static final RegistryObject<CreativeModeTab> MAIN = REGISTER.register(
      "main",
      () -> CreativeModeTab.builder()
         .title(Component.translatable("itemGroup.inbound"))
         .icon(() -> new ItemStack((ItemLike)ModItems.DESIGNATOR.get()))
         .displayItems((var0, var1) -> var1.accept((ItemLike)ModItems.DESIGNATOR.get()))
         .build()
   );

   private ModCreativeTabs() {
   }
}
