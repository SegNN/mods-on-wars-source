package com.corrinedev.maxstuff;

import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class GunEvents {
   public static final String EXCALIBUR_ID = "maxstuff:excaliber";

   @SubscribeEvent
   public static void excaliburGunHit(AmmoHitBlockEvent event) {
      if (event.getAmmo().getOwner() != null
         && event.getAmmo().getOwner() instanceof Player plr
         && plr.getMainHandItem().getItem() instanceof AbstractGunItem gun
         && gun.getGunId(plr.getMainHandItem()).toString().equals("maxstuff:excaliber")) {
         AreaEffectCloud entity = new AreaEffectCloud(
            event.getLevel(),
            (double)event.getHitResult().getBlockPos().getX(),
            (double)(event.getHitResult().getBlockPos().getY() + 1),
            (double)event.getHitResult().getBlockPos().getZ()
         );
         entity.setParticle(ParticleTypes.DRAGON_BREATH);
         entity.setRadius(4.0F);
         entity.setDuration(200);
         entity.setRadiusPerTick(-((7.0F - entity.getRadius()) / (float)entity.getDuration()));
         entity.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 1));
         event.getLevel().addFreshEntity(entity);
      }
   }
}
