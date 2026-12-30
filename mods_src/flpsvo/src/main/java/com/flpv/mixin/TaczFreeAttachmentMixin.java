package com.flpv.mixin;

import com.flpv.economy.FLPVAttachmentTree;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.resource.pojo.data.gun.BuiltInAttachment;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.util.VirtualOemAttachment"},
   remap = false
)
public abstract class TaczFreeAttachmentMixin {
   @Inject(
      method = {"isAllowedVirtualOem"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$needsItem(ResourceLocation var0, ResourceLocation var1, AttachmentType var2, CallbackInfoReturnable<Boolean> var3) {
      if ((Boolean)var3.getReturnValue()) {
         if (var2 == AttachmentType.STOCK || FLPVAttachmentTree.att(var1.toString()) != null) {
            BuiltInAttachment var4 = TimelessAPI.getCommonGunIndex(var0)
               .map(var1x -> (BuiltInAttachment)var1x.getGunData().getBuiltInAttachments().get(var2))
               .orElse(null);
            if (var4 == null || !var1.equals(var4.getDefaultAttachment())) {
               var3.setReturnValue(false);
            }
         }
      }
   }
}
