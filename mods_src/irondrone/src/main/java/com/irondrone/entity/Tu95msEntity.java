package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Tu95msEntity extends Su24mEntity {
    private static final Su24mEntity.PartBox[] BOXES = new Su24mEntity.PartBox[]{
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 15.094), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 13.656), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 12.219), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 10.781), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 9.344), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 7.906), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 6.469), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 5.031), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 3.594), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 2.156), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, 0.719), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, -0.719), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, -2.156), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, -3.594), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, -5.031), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, -6.469), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, -7.906), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, -9.344), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.344, -10.781), 2.875F, 0.812F, 1.438F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, 14.375), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, 11.5), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, 8.625), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, 5.75), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, 2.875), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, -0.0), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, -2.875), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, -5.75), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.781, -8.625), 2.875F, 2.062F, 2.875F, false, 0),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.469, 14.031), 1.125F, 2.938F, 1.125F),
        new Su24mEntity.PartBox(new Vec3(6.25, 1.438, -0.75), 1.875F, 2.875F, 1.875F),
        new Su24mEntity.PartBox(new Vec3(-6.25, 1.438, -0.75), 1.875F, 2.875F, 1.875F),
        new Su24mEntity.PartBox(new Vec3(-24.375, 3.375, -10.438), 1.25F, 0.5F, 0.875F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-24.375, 3.375, -8.75), 1.25F, 0.5F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-23.938, 3.375, -7.375), 0.375F, 0.5F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-23.5, 3.375, -10.125), 0.5F, 0.25F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-22.5, 3.438, -8.75), 2.5F, 0.625F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-22.5, 3.438, -6.5), 2.5F, 0.625F, 2.0F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-20.0, 3.562, -8.312), 2.5F, 0.625F, 1.625F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-20.0, 3.562, -6.25), 2.5F, 0.625F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-19.562, 3.5, -4.438), 1.625F, 0.5F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-18.188, 3.562, -7.75), 1.125F, 0.375F, 0.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-17.5, 3.625, -6.25), 2.5F, 0.5F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-17.5, 3.625, -3.75), 2.5F, 0.5F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-16.438, 3.688, -2.375), 0.375F, 0.375F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-15.0, 3.812, -5.938), 2.5F, 0.625F, 1.875F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-15.0, 3.812, -3.75), 2.5F, 0.625F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-15.0, 3.812, -1.562), 2.5F, 0.625F, 1.875F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-12.938, 3.812, -5.375), 1.625F, 0.375F, 0.75F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-12.5, 3.875, -3.75), 2.5F, 1.0F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-12.5, 3.875, -1.25), 2.5F, 1.75F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-12.125, 3.812, 1.25), 1.75F, 1.625F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-12.125, 3.75, 3.75), 1.5F, 1.75F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-12.125, 3.812, 6.25), 1.5F, 1.625F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-10.0, 3.938, -3.562), 2.5F, 0.625F, 2.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-10.0, 3.938, -1.25), 2.5F, 0.625F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-10.0, 3.938, 1.25), 2.5F, 0.625F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-9.0, 4.0, 2.688), 0.5F, 0.5F, 0.375F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.312, 5.75, -27.625), 0.375F, 0.25F, 0.25F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-6.875, 5.75, -26.25), 1.25F, 0.25F, 2.5F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-6.625, 5.75, -24.688), 0.75F, 0.25F, 0.625F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-6.562, 3.5, -5.875), 0.625F, 1.0F, 1.75F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.5, 3.5, -3.75), 2.5F, 1.5F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.5, 3.625, -1.25), 2.5F, 1.75F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.5, 3.688, 1.25), 2.5F, 1.875F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.5, 3.812, 3.75), 2.5F, 2.125F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.75, 3.75, 6.25), 1.0F, 2.25F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.688, 3.75, 8.75), 0.875F, 2.25F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.375, 3.875, 10.438), 0.25F, 0.5F, 0.875F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 5.75, -26.062), 2.5F, 0.25F, 2.125F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-5.0, 5.75, -23.75), 2.5F, 0.25F, 2.5F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-4.0, 5.75, -22.312), 0.5F, 0.25F, 0.375F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-5.938, 3.5, -5.875), 0.625F, 1.0F, 1.75F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.812, 3.438, -3.75), 0.875F, 1.375F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 3.625, -1.25), 2.5F, 1.75F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 3.688, 1.25), 2.5F, 1.875F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 3.812, 3.75), 2.5F, 2.125F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 3.75, 6.25), 2.5F, 2.25F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.812, 3.75, 8.75), 0.875F, 2.25F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.125, 3.875, 10.438), 0.25F, 0.5F, 0.875F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.125, 5.75, -25.5), 1.25F, 0.25F, 1.0F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-3.125, 5.75, -23.75), 1.25F, 0.25F, 2.5F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-3.125, 5.75, -21.75), 1.25F, 0.25F, 1.5F, true, 0),
        new Su24mEntity.PartBox(new Vec3(-2.625, 4.25, -0.625), 2.25F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.625, 4.25, 1.25), 2.25F, 0.75F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.625, 4.25, 3.75), 2.25F, 0.75F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.625, 4.25, 6.25), 2.25F, 0.75F, 2.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.938, 4.25, 7.812), 0.875F, 0.75F, 0.625F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.125, 5.75, -25.188), 0.75F, 0.25F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(-1.875, 5.75, -23.75), 1.25F, 0.25F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(-1.875, 5.75, -21.25), 1.25F, 0.25F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(-1.375, 5.75, -19.938), 0.25F, 0.25F, 0.125F),
        new Su24mEntity.PartBox(new Vec3(-1.312, 4.438, -13.25), 0.125F, 1.875F, 1.5F),
        new Su24mEntity.PartBox(new Vec3(-1.375, 4.375, -11.812), 0.25F, 2.25F, 1.375F),
        new Su24mEntity.PartBox(new Vec3(-1.375, 4.0, 16.688), 0.25F, 1.75F, 1.625F),
        new Su24mEntity.PartBox(new Vec3(0.0, 13.25, -27.625), 0.5F, 0.5F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.938, -25.938), 1.25F, 2.125F, 1.875F),
        new Su24mEntity.PartBox(new Vec3(0.0, 9.938, -26.25), 0.5F, 7.125F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 8.625, -23.75), 2.5F, 9.75F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 6.938, -21.25), 2.5F, 8.125F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 5.75, -18.75), 2.5F, 5.0F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.75, -16.25), 2.5F, 3.25F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.438, -13.75), 2.5F, 2.875F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.375, -11.812), 2.5F, 3.0F, 1.375F),
        new Su24mEntity.PartBox(new Vec3(0.0, 6.0, -6.25), 0.75F, 0.25F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 6.0, -4.562), 0.75F, 0.25F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(0.0, 5.938, 6.312), 0.75F, 0.125F, 2.375F),
        new Su24mEntity.PartBox(new Vec3(0.0, 5.938, 8.5), 0.75F, 0.125F, 2.0F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.688, 12.062), 0.25F, 0.375F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.812, 14.5), 2.0F, 0.125F, 1.0F),
        new Su24mEntity.PartBox(new Vec3(0.0, 6.062, 13.75), 0.25F, 0.375F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.062, 16.25), 2.5F, 2.625F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.125, 18.75), 2.5F, 2.5F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 5.125, 20.625), 0.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(2.125, 5.75, -25.188), 0.75F, 0.25F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(1.875, 5.75, -23.75), 1.25F, 0.25F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(1.875, 5.75, -21.25), 1.25F, 0.25F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(1.375, 5.75, -19.938), 0.25F, 0.25F, 0.125F),
        new Su24mEntity.PartBox(new Vec3(1.312, 4.438, -13.25), 0.125F, 1.875F, 1.5F),
        new Su24mEntity.PartBox(new Vec3(1.375, 4.375, -11.812), 0.25F, 2.25F, 1.375F),
        new Su24mEntity.PartBox(new Vec3(1.562, 3.562, 8.938), 0.125F, 0.375F, 2.125F),
        new Su24mEntity.PartBox(new Vec3(1.562, 3.562, 11.25), 0.125F, 0.375F, 2.5F),
        new Su24mEntity.PartBox(new Vec3(1.562, 3.562, 13.688), 0.125F, 0.375F, 2.375F),
        new Su24mEntity.PartBox(new Vec3(1.375, 4.0, 16.688), 0.25F, 1.75F, 1.625F),
        new Su24mEntity.PartBox(new Vec3(3.125, 5.75, -25.5), 1.25F, 0.25F, 1.0F, true, 0),
        new Su24mEntity.PartBox(new Vec3(3.125, 5.75, -23.75), 1.25F, 0.25F, 2.5F, true, 0),
        new Su24mEntity.PartBox(new Vec3(3.125, 5.75, -21.75), 1.25F, 0.25F, 1.5F, true, 0),
        new Su24mEntity.PartBox(new Vec3(2.625, 4.25, -0.625), 2.25F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.625, 4.25, 1.25), 2.25F, 0.75F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.625, 4.25, 3.75), 2.25F, 0.75F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.625, 4.25, 6.25), 2.25F, 0.75F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.938, 4.25, 7.812), 0.875F, 0.75F, 0.625F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 5.75, -26.062), 2.5F, 0.25F, 2.125F, true, 0),
        new Su24mEntity.PartBox(new Vec3(5.0, 5.75, -23.75), 2.5F, 0.25F, 2.5F, true, 0),
        new Su24mEntity.PartBox(new Vec3(4.0, 5.75, -22.312), 0.5F, 0.25F, 0.375F, true, 0),
        new Su24mEntity.PartBox(new Vec3(5.938, 3.5, -5.875), 0.625F, 1.0F, 1.75F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.812, 3.438, -3.75), 0.875F, 1.375F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 3.625, -1.25), 2.5F, 1.75F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 3.688, 1.25), 2.5F, 1.875F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 3.812, 3.75), 2.5F, 2.125F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 3.75, 6.25), 2.5F, 2.25F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.812, 3.75, 8.75), 0.875F, 2.25F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.125, 3.875, 10.438), 0.25F, 0.5F, 0.875F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.312, 5.75, -27.625), 0.375F, 0.25F, 0.25F, true, 0),
        new Su24mEntity.PartBox(new Vec3(6.875, 5.75, -26.25), 1.25F, 0.25F, 2.5F, true, 0),
        new Su24mEntity.PartBox(new Vec3(6.625, 5.75, -24.688), 0.75F, 0.25F, 0.625F, true, 0),
        new Su24mEntity.PartBox(new Vec3(6.562, 3.5, -5.875), 0.625F, 1.0F, 1.75F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.5, 3.5, -3.75), 2.5F, 1.5F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.5, 3.625, -1.25), 2.5F, 1.75F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.5, 3.688, 1.25), 2.5F, 1.875F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.5, 3.812, 3.75), 2.5F, 2.125F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.75, 3.75, 6.25), 1.0F, 2.25F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.688, 3.75, 8.75), 0.875F, 2.25F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.375, 3.875, 10.438), 0.25F, 0.5F, 0.875F, true, 1),
        new Su24mEntity.PartBox(new Vec3(10.0, 3.938, -3.562), 2.5F, 0.625F, 2.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(10.0, 3.938, -1.25), 2.5F, 0.625F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(10.0, 3.938, 1.25), 2.5F, 0.625F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(9.0, 4.0, 2.688), 0.5F, 0.5F, 0.375F, true, 1),
        new Su24mEntity.PartBox(new Vec3(12.938, 3.812, -5.375), 1.625F, 0.375F, 0.75F, true, 1),
        new Su24mEntity.PartBox(new Vec3(12.5, 3.875, -3.75), 2.5F, 1.0F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(12.5, 3.875, -1.25), 2.5F, 1.75F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(12.125, 3.812, 1.25), 1.75F, 1.625F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(12.125, 3.75, 3.75), 1.5F, 1.75F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(12.125, 3.812, 6.25), 1.5F, 1.625F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(15.0, 3.812, -5.938), 2.5F, 0.625F, 1.875F, true, 1),
        new Su24mEntity.PartBox(new Vec3(15.0, 3.812, -3.75), 2.5F, 0.625F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(15.0, 3.812, -1.562), 2.5F, 0.625F, 1.875F, true, 1),
        new Su24mEntity.PartBox(new Vec3(18.188, 3.562, -7.75), 1.125F, 0.375F, 0.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(17.5, 3.625, -6.25), 2.5F, 0.5F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(17.5, 3.625, -3.75), 2.5F, 0.5F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(16.438, 3.688, -2.375), 0.375F, 0.375F, 0.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(20.0, 3.562, -8.312), 2.5F, 0.625F, 1.625F, true, 1),
        new Su24mEntity.PartBox(new Vec3(20.0, 3.562, -6.25), 2.5F, 0.625F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(19.562, 3.5, -4.438), 1.625F, 0.5F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(23.5, 3.375, -10.125), 0.5F, 0.25F, 0.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(22.5, 3.438, -8.75), 2.5F, 0.625F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(22.5, 3.438, -6.5), 2.5F, 0.625F, 2.0F, true, 1),
        new Su24mEntity.PartBox(new Vec3(24.375, 3.375, -10.438), 1.25F, 0.5F, 0.875F, true, 1),
        new Su24mEntity.PartBox(new Vec3(24.375, 3.375, -8.75), 1.25F, 0.5F, 2.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(23.938, 3.375, -7.375), 0.375F, 0.5F, 0.25F, true, 1)
    };
    private static final Vec3[] FEET = new Vec3[]{
        new Vec3(3.092, 3.492, 3.681),
        new Vec3(-3.092, 3.492, 3.681),
        new Vec3(4.091, 3.451, 3.681),
        new Vec3(-4.091, 3.451, 3.681),
        new Vec3(8.655, 3.384, 0.422),
        new Vec3(-8.655, 3.384, 0.422),
        new Vec3(9.654, 3.343, 0.422),
        new Vec3(-9.654, 3.343, 0.422)
    };
    public static final int MISSILES = FEET.length;
    public static final Su24mEntity.Airframe FRAME = new Su24mEntity.Airframe(
        "tu95ms",
        4.375,
        -4.5,
        6.25,
        3.4375,
        new Vec3[]{new Vec3(-0.5, 5.4125, 14.5), new Vec3(0.5, 5.4125, 14.5)},
        new Vec3[]{new Vec3(-0.5, 4.5, 14.5), new Vec3(0.5, 4.5, 14.5)},
        FEET,
        2.25,
        2.25,
        1.0F,
        1.25,
        1.45,
        2.0,
        0.75,
        15.15625,
        45.0F,
        2.5F,
        1.4F,
        1.6F,
        220.0F,
        8.0F,
        false,
        false,
        true,
        new String[]{"elevator_l", "elevator_r"},
        BOXES
    );
    private static final Su24mEntity.Cabin CABIN = new Su24mEntity.Cabin(3.75, 15.8125, 11.125, 1.375, new Vec3(0.0, 3.77, 10.5), new Vec3(0.0, 3.77, 12.875));
    private static final Stores.Spec STORES = new Stores.Spec(MISSILES, List.of(MunitionTypes.KH101));
    private static final float SPIN_IDLE = 14.0F;
    private static final float SPIN_FULL = 34.0F;
    public float prop;
    public float propO;
    private float spin;

    public Tu95msEntity(EntityType<? extends Tu95msEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            float want = !this.isWreck() && this.engineRunning() ? 14.0F + 20.0F * this.throttleShown() : 0.0F;
            this.spin = this.spin + (want - this.spin) * (want > this.spin ? 0.06F : 0.02F);
            this.propO = this.prop;
            this.prop = this.prop + this.spin;
            if (this.prop > 360.0F) {
                this.prop -= 360.0F;
                this.propO -= 360.0F;
            }
        }
    }

    @Override
    public Su24mEntity.Airframe airframe() {
        return FRAME;
    }

    @Override
    public Su24mEntity.Cabin cabin() {
        return CABIN;
    }

    @Override
    protected Item item() {
        return (Item)ModItems.TU95MS.get();
    }

    @Override
    public Stores.Spec stores() {
        return STORES;
    }

    @Override
    public float chaseScale() {
        return 2.2F;
    }

    @Override
    public double launchRange() {
        return 8000.0;
    }

    @Override
    protected int launchGap() {
        return 60;
    }

    @Override
    protected int releaseEvery() {
        return 20;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(32.0, 18.0, 32.0);
    }

    @Override
    protected Vec3 outside(LivingEntity passenger) {
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);

        for (Vec3 spot : new Vec3[]{this.position().add(right.scale(-3.5)).add(fwd.scale(14.0)), this.position().add(right.scale(3.5)).add(fwd.scale(14.0))}) {
            for (int up : new int[]{0, 1, -1, 2}) {
                Vec3 standing = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), BlockPos.containing(spot).above(up), true);
                if (standing != null) {
                    return standing;
                }
            }
        }

        return super.outside(passenger);
    }
}
