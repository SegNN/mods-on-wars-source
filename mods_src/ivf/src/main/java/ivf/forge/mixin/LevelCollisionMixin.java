package ivf.forge.mixin;

import ivf.forge.ForgeCollisionScene;
import ivf.forge.ForgeVanillaClearance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({Level.class})
public abstract class LevelCollisionMixin implements CollisionGetter {
   public boolean noCollision(Entity entity, AABB bounds) {
      return ForgeVanillaClearance.test((Level)(Object)this, entity, bounds) && !ForgeCollisionScene.hasCollision(this, entity, bounds);
   }
}
