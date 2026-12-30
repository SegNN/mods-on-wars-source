package com.flpv.inbound.registry;

import com.flpv.inbound.defense.SamBlock;
import com.flpv.inbound.grid.SubstationBlock;
import com.flpv.inbound.grid.block.UnlitBlock;
import com.flpv.inbound.grid.block.UnlitEndRodBlock;
import com.flpv.inbound.grid.block.UnlitLampBlock;
import com.flpv.inbound.grid.block.UnlitLanternBlock;
import com.flpv.inbound.grid.block.UnlitLightBlock;
import com.flpv.inbound.grid.block.UnlitPillarBlock;
import com.flpv.inbound.launcher.FixedLauncherBlock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
   public static final DeferredRegister<Block> REGISTER = DeferredRegister.create(ForgeRegistries.BLOCKS, "flpv");
   public static final RegistryObject<Block> TRINITITE = REGISTER.register(
      "trinitite", () -> new Block(Properties.of().mapColor(MapColor.COLOR_GREEN).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.GLASS))
   );
   public static final RegistryObject<SubstationBlock> SUBSTATION = REGISTER.register(
      "substation",
      () -> new SubstationBlock(Properties.of().mapColor(MapColor.COLOR_GRAY).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion())
   );
   public static final RegistryObject<SamBlock> SAM = REGISTER.register(
      "sam", () -> new SamBlock(Properties.of().mapColor(MapColor.COLOR_GREEN).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL))
   );
   public static final RegistryObject<FixedLauncherBlock> FIXED_LAUNCHER = REGISTER.register(
      "fixed_launcher",
      () -> new FixedLauncherBlock(Properties.of().mapColor(MapColor.COLOR_GREEN).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL))
   );
   private static final List<ModBlocks.UnlitPair> UNLIT_PAIRS = new ArrayList<>();
   public static final List<ModBlocks.UnlitPair> UNLIT = Collections.unmodifiableList(UNLIT_PAIRS);

   private ModBlocks() {
   }

   private static void unlit(String var0, Supplier<Block> var1, BiFunction<Properties, Supplier<Block>, Block> var2) {
      RegistryObject var3 = REGISTER.register(
         "unlit_" + var0, () -> (Block)var2.apply(Properties.copy((BlockBehaviour)var1.get()).lightLevel(var0xx -> 0).dropsLike((Block)var1.get()), var1)
      );
      UNLIT_PAIRS.add(new ModBlocks.UnlitPair(var1, var3));
   }

   static {
      unlit("glowstone", () -> Blocks.GLOWSTONE, UnlitBlock::new);
      unlit("sea_lantern", () -> Blocks.SEA_LANTERN, UnlitBlock::new);
      unlit("shroomlight", () -> Blocks.SHROOMLIGHT, UnlitBlock::new);
      unlit("ochre_froglight", () -> Blocks.OCHRE_FROGLIGHT, UnlitPillarBlock::new);
      unlit("verdant_froglight", () -> Blocks.VERDANT_FROGLIGHT, UnlitPillarBlock::new);
      unlit("pearlescent_froglight", () -> Blocks.PEARLESCENT_FROGLIGHT, UnlitPillarBlock::new);
      unlit("lantern", () -> Blocks.LANTERN, UnlitLanternBlock::new);
      unlit("soul_lantern", () -> Blocks.SOUL_LANTERN, UnlitLanternBlock::new);
      unlit("end_rod", () -> Blocks.END_ROD, UnlitEndRodBlock::new);
      unlit("redstone_lamp", () -> Blocks.REDSTONE_LAMP, UnlitLampBlock::new);
      unlit("light", () -> Blocks.LIGHT, UnlitLightBlock::new);
   }

   public record UnlitPair(Supplier<Block> lit, RegistryObject<? extends Block> unlit) {
   }
}
