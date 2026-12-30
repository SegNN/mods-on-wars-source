package com.flpv.mixin;

import com.flpv.ragdoll.client.RagdollSkinHelper;
import com.flpv.ragdoll.client.RagdollWear;
import java.lang.reflect.Constructor;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollified.client.ClientPlayerSkinCache"},
   remap = false
)
public class RaiiidenClientPlayerSkinCacheMixin {
   private static Constructor<?> skinConstructor = null;
   private static boolean constructorLookupFailed = false;

   private static Object createSkin(ResourceLocation var0, boolean var1) {
      if (constructorLookupFailed) {
         return null;
      } else {
         try {
            if (skinConstructor == null) {
               Class var2 = Class.forName("com.raiiiden.ragdollified.client.ClientPlayerSkinCache$Skin");
               skinConstructor = var2.getDeclaredConstructor(ResourceLocation.class, boolean.class);
               skinConstructor.setAccessible(true);
            }

            return skinConstructor.newInstance(var0, var1);
         } catch (Throwable var3) {
            constructorLookupFailed = true;
            return null;
         }
      }
   }

   @Inject(
      method = {"resolve(Ljava/util/UUID;)Lcom/raiiiden/ragdollified/client/ClientPlayerSkinCache$Skin;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private static void flpv$resolvePlayerSkin(UUID var0, CallbackInfoReturnable<Object> var1) {
      if (var0 != null) {
         ResourceLocation var2 = RagdollWear.skinOf(var0);
         ResourceLocation var3 = var2 != null ? var2 : RagdollSkinHelper.getSkin(var0, null);
         if (var3 != null) {
            boolean var4 = RagdollSkinHelper.isSlim(var0, null);
            Object var5 = createSkin(var3, var4);
            if (var5 != null) {
               var1.setReturnValue(var5);
            }
         }
      }
   }
}
