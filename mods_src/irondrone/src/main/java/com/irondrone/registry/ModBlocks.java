package com.irondrone.registry;

import com.irondrone.block.Prop;
import com.irondrone.block.PropBlock;
import com.irondrone.block.TallPropBlock;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;

public final class ModBlocks {
    public static final Blocks REGISTRY = DeferredRegister.createBlocks("irondrone");
    public static final Map<Prop, DeferredBlock<PropBlock>> PROPS = new EnumMap<>(Prop.class);

    private ModBlocks() {
    }

    static {
        for (Prop prop : Prop.values()) {
            PROPS.put(
                prop,
                REGISTRY.register(
                    prop.id,
                    () -> {
                        Properties p = Properties.of()
                            .mapColor(MapColor.COLOR_GREEN)
                            .strength(1.0F)
                            .sound(prop.sound)
                            .noOcclusion()
                            .isSuffocating((s, l, pos) -> false)
                            .isViewBlocking((s, l, pos) -> false);
                        return (PropBlock)(prop.tall ? new TallPropBlock(prop, p) : new PropBlock(prop, p));
                    }
                )
            );
        }
    }
}
