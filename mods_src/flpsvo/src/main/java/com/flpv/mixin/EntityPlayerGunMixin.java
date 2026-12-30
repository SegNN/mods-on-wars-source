package com.flpv.mixin;

import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.EntityPlayerGun;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.items.components.AItemBase;
import minecrafttransportsimulator.items.instances.ItemPartGun;
import minecrafttransportsimulator.jsondefs.JSONPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EntityPlayerGun.class},
   remap = false
)
public abstract class EntityPlayerGunMixin {
   @Unique
   private static final boolean flpv$KEEP = !"false".equals(System.getProperty("flpv.mtsSpectatorGun"));
   @Unique
   private boolean flpv$watched;
   @Shadow
   public PartGun activeGun;

   @Inject(
      method = {"update"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onUpdateHead(CallbackInfo var1) {
      EntityPlayerGun var2 = (EntityPlayerGun)(Object)this;
      if (flpv$KEEP && var2.player != null && var2.player.isValid() && !var2.world.isClient()) {
         if (var2.player.isSpectator()) {
            if (this.activeGun != null) {
               var2.removePart(this.activeGun, true, true);
               this.activeGun = null;
            }

            this.flpv$watched = true;
            var2.ticksExisted++;
            flpv$follow(var2);
            var1.cancel();
            return;
         }

         if (this.flpv$watched) {
            var2.remove();
            var1.cancel();
            return;
         }
      }

      if (var2.player != null && var2.player.isValid() && !var2.player.isSpectator()) {
         AItemBase var3 = var2.player.getHeldItem();
         ItemPartGun var4 = var3 instanceof ItemPartGun && ((JSONPart)((ItemPartGun)var3).definition).gun.handHeld ? (ItemPartGun)var3 : null;
         if (this.activeGun != null && (var4 == null || this.activeGun.definition != var4.definition)) {
            var2.removePart(this.activeGun, true, true);
            this.activeGun = null;
         }

         if (this.activeGun == null
            && var4 == null
            && var2.parts.isEmpty()
            && !var2.world.isClient()
            && var2.ticksExisted > 20L
            && var2.ticksExisted % 100L != 0L) {
            var2.ticksExisted++;
            flpv$follow(var2);
            var1.cancel();
         }
      } else {
         if (this.activeGun != null) {
            var2.removePart(this.activeGun, true, true);
            this.activeGun = null;
         }

         var2.remove();
      }
   }

   @Unique
   private static void flpv$follow(EntityPlayerGun var0) {
      Point3D var1 = var0.player.getPosition();
      if (var0.ticksExisted % 20L == 0L || !var0.position.isDistanceToCloserThan(var1, 12.0)) {
         var0.position.set(var1);
      }
   }
}
