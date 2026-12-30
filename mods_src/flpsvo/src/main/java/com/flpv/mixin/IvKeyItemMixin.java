package com.flpv.mixin;

import com.flpv.keys.FLPVVehicleKeys;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.items.components.IItemEntityInteractable.CallbackType;
import minecrafttransportsimulator.items.instances.ItemItem;
import minecrafttransportsimulator.jsondefs.JSONItem;
import minecrafttransportsimulator.jsondefs.JSONItem.ItemComponentType;
import minecrafttransportsimulator.mcinterface.IWrapperPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {ItemItem.class},
   remap = false
)
public abstract class IvKeyItemMixin {
   @Inject(
      method = {"doEntityInteraction"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$keys(AEntityE_Interactable<?> var1, BoundingBox var2, IWrapperPlayer var3, boolean var4, CallbackInfoReturnable<CallbackType> var5) {
      try {
         ItemItem var6 = (ItemItem)(Object)this;
         if (var6.definition != null
            && ((JSONItem)var6.definition).item != null
            && ((JSONItem)var6.definition).item.type == ItemComponentType.WRENCH
            && var1 != null
            && var1.world != null
            && !var1.world.isClient()
            && var3 instanceof WrapperEntity var7
            && InterfaceInterface.toExternal(var7) instanceof ServerPlayer var8
            && !var8.hasPermissions(2)) {
            var8.displayClientMessage(Component.literal("§c[Техника] Разбирать технику ключом может только администратор."), true);
            var5.setReturnValue(CallbackType.NONE);
            return;
         }

         if (!var4 || var6.definition == null || ((JSONItem)var6.definition).item == null || ((JSONItem)var6.definition).item.type != ItemComponentType.KEY) {
            return;
         }

         if (var1 == null || var1.world == null || var1.world.isClient()) {
            return;
         }

         EntityVehicleF_Physics var12 = var1 instanceof EntityVehicleF_Physics var15 ? var15 : (var1 instanceof APart var13 ? var13.vehicleOn : null);
         if (var12 == null || !(var3 instanceof WrapperEntity var14)) {
            return;
         }

         if (!(InterfaceInterface.toExternal(var14) instanceof ServerPlayer var16)) {
            return;
         }

         if (FLPVVehicleKeys.ivKeyClick(var16, var12, var1 instanceof PartSeat)) {
            var5.setReturnValue(CallbackType.NONE);
         }
      } catch (Throwable var11) {
      }
   }
}
