package com.flpv.inbound.registry;

import com.flpv.inbound.item.DesignatorItem;
import com.flpv.inbound.item.GeigerCounterItem;
import com.flpv.inbound.item.InterceptorItem;
import com.flpv.inbound.item.MunitionItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
   public static final DeferredRegister<Item> REGISTER = DeferredRegister.create(ForgeRegistries.ITEMS, "flpv");
   public static final RegistryObject<DesignatorItem> DESIGNATOR = REGISTER.register(
      "strike_designator", () -> new DesignatorItem(new Properties().rarity(Rarity.EPIC))
   );
   public static final RegistryObject<GeigerCounterItem> GEIGER_COUNTER = REGISTER.register(
      "geiger_counter", () -> new GeigerCounterItem(new Properties().stacksTo(1))
   );
   public static final RegistryObject<BlockItem> TRINITITE = blockItem("trinitite", ModBlocks.TRINITITE);
   public static final RegistryObject<BlockItem> SUBSTATION = blockItem("substation", ModBlocks.SUBSTATION);
   public static final RegistryObject<BlockItem> SAM = blockItem("sam", ModBlocks.SAM);
   public static final RegistryObject<BlockItem> FIXED_LAUNCHER = blockItem("fixed_launcher", ModBlocks.FIXED_LAUNCHER);
   public static final RegistryObject<InterceptorItem> INTERCEPTOR = REGISTER.register("interceptor", () -> new InterceptorItem(new Properties().stacksTo(16)));
   public static final RegistryObject<MunitionItem> SHAHED = munition("shahed", new Properties().stacksTo(16));
   public static final RegistryObject<MunitionItem> LANCET = munition("lancet", new Properties().stacksTo(16));
   public static final RegistryObject<MunitionItem> CRUISE_MISSILE = munition("cruise_missile", new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
   public static final RegistryObject<MunitionItem> GRAD_ROCKETS = munition("grad_rockets", new Properties().stacksTo(16));
   public static final RegistryObject<MunitionItem> BUNKER_BUSTER = munition("bunker_buster", new Properties().stacksTo(16).rarity(Rarity.RARE));
   public static final RegistryObject<MunitionItem> ICBM = munition("icbm", new Properties().stacksTo(1).rarity(Rarity.EPIC));
   public static final RegistryObject<MunitionItem> NUCLEAR_WARHEAD = munition("nuclear_warhead", new Properties().stacksTo(1).rarity(Rarity.EPIC));

   private static RegistryObject<BlockItem> blockItem(String var0, RegistryObject<? extends Block> var1) {
      return REGISTER.register(var0, () -> new BlockItem((Block)var1.get(), new Properties()));
   }

   private static RegistryObject<MunitionItem> munition(String var0, Properties var1) {
      return REGISTER.register(var0, () -> new MunitionItem(var1));
   }

   private ModItems() {
   }
}
