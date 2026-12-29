package com.irondrone.item;

import com.irondrone.entity.ContainerEntity;
import com.irondrone.registry.ModEntities;
import net.minecraft.world.item.Item.Properties;

public class ContainerItem extends BuildingItem<ContainerEntity> {
    public ContainerItem(Properties properties) {
        super(properties, ModEntities.CONTAINER_CAMO, 4.5, "container_camo");
    }
}
