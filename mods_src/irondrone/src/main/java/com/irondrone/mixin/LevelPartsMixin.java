package com.irondrone.mixin;

import com.irondrone.entity.PartGrid;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({Level.class})
public abstract class LevelPartsMixin {
    @Unique
    private PartGrid irondrone$parts;

    @Unique
    private Collection<PartEntity<?>> irondrone$near(Level level, AABB box) {
        if (this.irondrone$parts == null) {
            this.irondrone$parts = new PartGrid();
        }

        return this.irondrone$parts.near(level, level.getPartEntities(), box);
    }

    @Redirect(
        method = {"getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;"
        ),
        require = 0
    )
    private Collection<PartEntity<?>> irondrone$partsNear(Level level, Entity except, AABB box, Predicate<? super Entity> predicate) {
        return this.irondrone$near(level, box);
    }

    @Redirect(
        method = {"getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;"
        ),
        require = 0
    )
    private Collection<PartEntity<?>> irondrone$typedPartsNear(
        Level level, EntityTypeTest<Entity, ?> test, AABB box, Predicate<?> predicate, List<?> output, int maxResults
    ) {
        return this.irondrone$near(level, box);
    }
}
