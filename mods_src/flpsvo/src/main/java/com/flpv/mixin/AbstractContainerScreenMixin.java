package com.flpv.mixin;

import com.flpv.client.gui.reforger.ReforgerInventoryScreen;
import java.lang.reflect.Field;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractContainerScreen.class})
public abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> {
   @Shadow(
      aliases = {"m_97774_"},
      remap = false
   )
   protected abstract boolean isHovering(Slot var1, double var2, double var4);

   private AbstractContainerMenu getMenuReflectively() {
      try {
         Field var1;
         try {
            var1 = AbstractContainerScreen.class.getDeclaredField("menu");
         } catch (NoSuchFieldException var3) {
            var1 = AbstractContainerScreen.class.getDeclaredField("f_97732_");
         }

         var1.setAccessible(true);
         return (AbstractContainerMenu)var1.get(this);
      } catch (Throwable var4) {
         var4.printStackTrace();
         return null;
      }
   }

   @Inject(
      method = {"renderSlot", "m_280092_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onRenderSlot(GuiGraphics var1, Slot var2, CallbackInfo var3) {
      String var4 = this.getClass().getName();
      if (((Object)this instanceof InventoryScreen || var4.contains("CuriosScreen")) && var2.index >= 0 && var2.index <= 4) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"findSlot", "m_97744_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onFindSlot(double var1, double var3, CallbackInfoReturnable<Slot> var5) {
      if ((Object)this instanceof ReforgerInventoryScreen var10) {
         var5.setReturnValue(var10.findCustomSlot(var1, var3));
      } else {
         String var6 = this.getClass().getName();
         if ((Object)this instanceof InventoryScreen || var6.contains("CuriosScreen")) {
            AbstractContainerMenu var7 = this.getMenuReflectively();
            if (var7 != null) {
               for (int var8 = 0; var8 < var7.slots.size(); var8++) {
                  Slot var9 = (Slot)var7.slots.get(var8);
                  if ((var9.index < 0 || var9.index > 4 || !((Object)this instanceof InventoryScreen)) && this.isHovering(var9, var1, var3) && var9.isActive()) {
                     var5.setReturnValue(var9);
                     return;
                  }
               }
            }

            var5.setReturnValue(null);
         }
      }
   }
}
