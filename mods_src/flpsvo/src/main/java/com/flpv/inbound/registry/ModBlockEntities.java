package com.flpv.inbound.registry;

import com.flpv.inbound.defense.SamBlockEntity;
import com.flpv.inbound.launcher.FixedLauncherBlockEntity;
import com.mojang.datafixers.types.Type;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
   public static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "flpv");
   public static final RegistryObject<BlockEntityType<SamBlockEntity>> SAM = REGISTER.register(
      "sam", () -> Builder.of(SamBlockEntity::new, new Block[]{(Block)ModBlocks.SAM.get()}).build((Type)null)
   );
   public static final RegistryObject<BlockEntityType<FixedLauncherBlockEntity>> FIXED_LAUNCHER = REGISTER.register(
      "fixed_launcher", () -> Builder.of(FixedLauncherBlockEntity::new, new Block[]{(Block)ModBlocks.FIXED_LAUNCHER.get()}).build((Type)null)
   );

   private ModBlockEntities() {
   }
}
