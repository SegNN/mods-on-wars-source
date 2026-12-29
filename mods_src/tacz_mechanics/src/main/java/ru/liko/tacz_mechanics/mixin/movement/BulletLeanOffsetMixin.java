package ru.liko.tacz_mechanics.mixin.movement;

import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.movement.MovementStateManager;
import ru.liko.tacz_mechanics.movement.PlayerState;

@Mixin(
    value = {EntityKineticBullet.class},
    remap = false
)
public abstract class BulletLeanOffsetMixin {
    @Inject(
        method = {"<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;ZLcom/tacz/guns/resource/pojo/data/gun/GunData;Lcom/tacz/guns/resource/pojo/data/gun/BulletData;)V"},
        at = {@At("TAIL")}
    )
    private void applyLeanOffset(
        Level worldIn,
        LivingEntity throwerIn,
        ItemStack gunItem,
        ResourceLocation ammoId,
        ResourceLocation gunId,
        ResourceLocation gunDisplayId,
        boolean isTracerAmmo,
        GunData gunData,
        BulletData bulletData,
        CallbackInfo ci
    ) {
        if (Config.Movement.enabled) {
            if (throwerIn instanceof Player player) {
                PlayerState state = MovementStateManager.get(player.getUUID());
                if (state != null) {
                    float probeOffset = state.getProbeOffset();
                    if (probeOffset != 0.0F) {
                        EntityKineticBullet bullet = (EntityKineticBullet)(Object)this;
                        Vec3 currentPos = bullet.position();
                        float yaw = player.getYRot();
                        float radYaw = yaw * (float) (Math.PI / 180.0);
                        double offsetX = -Mth.cos(radYaw) * probeOffset * 0.6;
                        double offsetZ = -Mth.sin(radYaw) * probeOffset * 0.6;
                        bullet.setPos(currentPos.x + offsetX, currentPos.y, currentPos.z + offsetZ);
                    }
                }
            }
        }
    }
}
