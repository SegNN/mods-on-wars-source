package com.flpv.server.perf;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class MenuCopies {
   private static final MethodHandle LAST = getter("f_38841_");
   private static final MethodHandle REMOTE = getter("f_150394_");

   private MenuCopies() {
   }

   private static MethodHandle getter(String var0) {
      try {
         return MethodHandles.lookup().unreflectGetter(ObfuscationReflectionHelper.findField(AbstractContainerMenu.class, var0));
      } catch (Throwable var2) {
         return null;
      }
   }

   public static void join(AbstractContainerMenu var0, int var1, ItemStack var2, ItemStack var3) {
      if (LAST != null && REMOTE != null) {
         try {
            NonNullList var4 = (NonNullList)LAST.invoke((AbstractContainerMenu)var0);
            NonNullList var5 = (NonNullList)REMOTE.invoke((AbstractContainerMenu)var0);
            if (var4.get(var1) == var2 && var5.get(var1) == var3) {
               var5.set(var1, var2);
            }
         } catch (Throwable var6) {
         }
      }
   }
}
