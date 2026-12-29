package com.irondrone.mixin;

import com.irondrone.registry.ModTabs;
import java.util.List;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.common.CreativeModeTabRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(
    value = {CreativeModeTabRegistry.class},
    remap = false
)
public abstract class CreativeTabOrderMixin {
    @ModifyArg(
        method = {"recalculateItemCreativeModeTabs"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/common/CreativeModeTabRegistry;setCreativeModeTabOrder(Ljava/util/List;)V"
        ),
        require = 0
    )
    private static List<CreativeModeTab> irondrone$groupTabs(List<CreativeModeTab> order) {
        return ModTabs.grouped(order);
    }
}
