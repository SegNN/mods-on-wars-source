package dev.fieldlens.weapon.mixin;

import com.tacz.guns.client.resource.pojo.display.LaserConfig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(
    targets = {"com.tacz.guns.client.model.functional.BeamRenderer"},
    remap = false
)
public interface TaczLaserConfigAccessor {
    @Invoker("getLaserConfig")
    static LaserConfig bodycam$config(ItemStack item) {
        throw new AssertionError();
    }
}
