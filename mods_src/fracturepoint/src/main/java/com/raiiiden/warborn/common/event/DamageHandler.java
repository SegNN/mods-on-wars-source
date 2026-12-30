package com.raiiiden.warborn.common.event;

import com.raiiiden.warborn.common.object.capability.PlateHolderProvider;
import com.raiiiden.warborn.common.object.plate.Plate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@EventBusSubscriber
public class DamageHandler {
   private static final Logger LOGGER = LogManager.getLogger();

   @SubscribeEvent
   public static void onPlayerHurt(LivingHurtEvent event) {
      if (event.getEntity() instanceof Player player) {
         ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
         if (!chest.isEmpty()) {
            if (event.getSource().getEntity() != null) {
               chest.getCapability(PlateHolderProvider.CAP)
                  .ifPresent(
                     cap -> {
                        float originalDamage = event.getAmount();
                        Vec3 sourcePos = event.getSource().getEntity().position();
                        Vec3 playerPos = player.position();
                        Vec3 attackVec = sourcePos.subtract(playerPos).normalize();
                        Vec3 lookVec = player.getLookAngle().normalize();
                        double dot = lookVec.dot(attackVec);
                        boolean isFrontHit = dot > 0.0;
                        Plate plateHit = isFrontHit ? cap.getFrontPlate() : cap.getBackPlate();
                        boolean hasPlate = isFrontHit ? cap.hasFrontPlate() : cap.hasBackPlate();
                        if (hasPlate && plateHit != null) {
                           float damageReduction = plateHit.calculateDamageReduction(originalDamage);
                           float reducedDamage = originalDamage * (1.0F - damageReduction);
                           if (isFrontHit) {
                              cap.damageFrontPlate(originalDamage);
                              LOGGER.info(
                                 "Front plate absorbed {}% of {} damage. Remaining durability: {}/{}",
                                 Math.round(damageReduction * 100.0F),
                                 originalDamage,
                                 plateHit.getCurrentDurability(),
                                 plateHit.getMaxDurability()
                              );
                           } else {
                              cap.damageBackPlate(originalDamage);
                              LOGGER.info(
                                 "Back plate absorbed {}% of {} damage. Remaining durability: {}/{}",
                                 Math.round(damageReduction * 100.0F),
                                 originalDamage,
                                 plateHit.getCurrentDurability(),
                                 plateHit.getMaxDurability()
                              );
                           }

                           event.setAmount(reducedDamage);
                           float speedModifier = plateHit.getSpeedModifier();
                           if (speedModifier != 0.0F) {
                              LOGGER.info("Player speed affected by {}% due to plate material.", speedModifier * 100.0F);
                           }
                        } else {
                           LOGGER.info("No plate in direction of hit or plate broken. Full damage taken.");
                        }
                     }
                  );
            }
         }
      }
   }
}
