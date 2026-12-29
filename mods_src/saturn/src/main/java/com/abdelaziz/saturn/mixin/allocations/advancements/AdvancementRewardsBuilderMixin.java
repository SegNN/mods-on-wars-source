package com.abdelaziz.saturn.mixin.allocations.advancements;

import com.abdelaziz.saturn.common.util.constants.AdvancementConstants;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementRewards.Builder;
import net.minecraft.commands.CommandFunction.CacheableFunction;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({Builder.class})
public abstract class AdvancementRewardsBuilderMixin {
   @Shadow
   private int experience;
   @Shadow
   @Final
   private List<ResourceLocation> loot;
   @Shadow
   @Final
   private List<ResourceLocation> recipes;
   @Shadow
   @Nullable
   private ResourceLocation function;

   @Overwrite
   public AdvancementRewards build() {
      return new AdvancementRewards(
         this.experience,
         this.loot.toArray(AdvancementConstants.CACHED_RESOURCE_LOCATION),
         this.recipes.toArray(AdvancementConstants.CACHED_RESOURCE_LOCATION),
         this.function == null ? CacheableFunction.NONE : new CacheableFunction(this.function)
      );
   }
}
