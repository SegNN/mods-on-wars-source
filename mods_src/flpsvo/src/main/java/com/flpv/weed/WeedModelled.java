package com.flpv.weed;

import java.util.Set;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoItem;

public interface WeedModelled extends GeoItem {
   String model();

   Set<String> hiddenBones(ItemStack var1);
}
