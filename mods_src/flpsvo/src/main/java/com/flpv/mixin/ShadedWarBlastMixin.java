package com.flpv.mixin;

import com.flpv.industry.FLPVDroneBlast;
import com.flpv.industry.FLPVSafeClip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.core.DroneExplosionEffects"},
   remap = false
)
public abstract class ShadedWarBlastMixin {
   @Inject(
      method = {"finishFpvExplosion"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void flpv$fpv(ServerLevel var0, Entity var1, LivingEntity var2, @Coerce Object var3, Vec3 var4, @Coerce Object var5, CallbackInfo var6) {
      FLPVDroneBlast.onDroneBlast(var0, var1, var1 == null ? null : var1.position());
   }

   @Inject(
      method = {"finishShahedExplosion"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void flpv$shahed(ServerLevel var0, Entity var1, LivingEntity var2, Vec3 var3, @Coerce Object var4, CallbackInfo var5) {
      FLPVDroneBlast.onDroneBlast(var0, var1, var1 == null ? null : var1.position());
   }

   @Inject(
      method = {"afterGeran5Explosion"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void flpv$geran(ServerLevel var0, Entity var1, LivingEntity var2, Vec3 var3, Vec3 var4, CallbackInfo var5) {
      FLPVDroneBlast.onDroneBlast(var0, var1, var1 == null ? null : var1.position());
   }

   @Inject(
      method = {"afterFlamingoExplosion(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)V"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void flpv$flamingo(ServerLevel var0, Entity var1, LivingEntity var2, Vec3 var3, Vec3 var4, CallbackInfo var5) {
      FLPVDroneBlast.onDroneBlast(var0, var1, var1 == null ? null : var1.position());
   }

   @Redirect(
      method = {"applyWarbornBlastDamage"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
         remap = false
      ),
      require = 0,
      remap = false
   )
   private static boolean flpv$falloff(Entity var0, DamageSource var1, float var2) {
      if (FLPVDroneBlast.directKill(var0, var1)) {
         return true;
      } else {
         float var3 = FLPVDroneBlast.falloff(var0, var1, var2);
         return var3 > 0.0F && var0.hurt(var1, var3);
      }
   }

   @Redirect(
      method = {"applyWarbornBlastDamage"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/fullfud/fullfud/core/DroneExplosionEffects;hasWarbornLineOfSight(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;)Z",
         remap = false
      ),
      require = 0,
      remap = false
   )
   private static boolean flpv$throughWalls(ServerLevel var0, Entity var1, Vec3 var2, Entity var3, Vec3 var4) {
      return FLPVDroneBlast.lineOrWalls(var0, var1, var2, var3, var4);
   }

   @Inject(
      method = {"breakTerrain"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0,
      remap = false
   )
   private static void flpv$noModBlocks(ServerLevel var0, Entity var1, Vec3 var2, float var3, CallbackInfo var4) {
      if (FLPVDroneBlast.breaksItsBlocks(var1)) {
         var4.cancel();
      }
   }

   @Redirect(
      method = {"hasWarbornLineOfSight"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerLevel;m_45547_(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;",
         remap = false
      ),
      require = 0,
      remap = false
   )
   private static BlockHitResult flpv$losLoadedOnly(ServerLevel var0, ClipContext var1) {
      return FLPVSafeClip.clip(var0, var1);
   }
}
