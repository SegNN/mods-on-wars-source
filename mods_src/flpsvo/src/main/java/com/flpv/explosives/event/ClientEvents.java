package com.flpv.explosives.event;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "explosives",
   value = {Dist.CLIENT}
)
public class ClientEvents {
}
