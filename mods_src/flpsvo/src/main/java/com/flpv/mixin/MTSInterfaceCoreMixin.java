package com.flpv.mixin;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"mcinterface1201.InterfaceCore"},
   remap = false
)
public abstract class MTSInterfaceCoreMixin {
   @Inject(
      method = {"getPackResource"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flpv$fixGetPackResource(String var1, CallbackInfoReturnable<InputStream> var2) {
      if (var1 != null && !var1.isBlank()) {
         String var3 = var1.startsWith("/") ? var1.substring(1) : var1;

         try {
            Minecraft var4 = Minecraft.getInstance();
            if (var4 != null) {
               ResourceManager var5 = var4.getResourceManager();
               if (var5 != null && var3.startsWith("assets/")) {
                  String var6 = var3.substring("assets/".length());
                  int var7 = var6.indexOf(47);
                  if (var7 != -1) {
                     String var8 = var6.substring(0, var7);
                     String var9 = var6.substring(var7 + 1);
                     Optional var10 = var5.getResource(new ResourceLocation(var8, var9));
                     if (var10.isPresent()) {
                        var2.setReturnValue(((Resource)var10.get()).open());
                        return;
                     }
                  }
               }
            }
         } catch (Throwable var16) {
         }

         try {
            if (var3.startsWith("assets/")) {
               String var17 = var3.substring("assets/".length());
               int var22 = var17.indexOf(47);
               if (var22 != -1) {
                  String var24 = var17.substring(0, var22);
                  IModFileInfo var26 = ModList.get().getModFileById(var24);
                  if (var26 != null && var26.getFile() != null) {
                     Path var28 = var26.getFile().findResource(new String[]{var3});
                     if (var28 != null && Files.exists(var28)) {
                        var2.setReturnValue(Files.newInputStream(var28));
                        return;
                     }
                  }
               }
            }
         } catch (Throwable var15) {
         }

         try {
            if (var3.startsWith("assets/")) {
               String var18 = var3.substring("assets/".length());
               int var23 = var18.indexOf(47);
               if (var23 != -1) {
                  String var25 = var18.substring(0, var23);
                  Optional var27 = ModList.get().getModContainerById(var25);
                  if (var27 != null && var27.isPresent() && var27.get() != null && ((ModContainer)var27.get()).getMod() != null) {
                     InputStream var29 = ((ModContainer)var27.get()).getMod().getClass().getResourceAsStream("/" + var3);
                     if (var29 != null) {
                        var2.setReturnValue(var29);
                        return;
                     }
                  }
               }
            }
         } catch (Throwable var14) {
         }

         try {
            InputStream var19 = Thread.currentThread().getContextClassLoader().getResourceAsStream(var3);
            if (var19 != null) {
               var2.setReturnValue(var19);
               return;
            }
         } catch (Throwable var13) {
         }

         try {
            InputStream var20 = MTSInterfaceCoreMixin.class.getClassLoader().getResourceAsStream(var3);
            if (var20 != null) {
               var2.setReturnValue(var20);
               return;
            }
         } catch (Throwable var12) {
         }

         try {
            InputStream var21 = MTSInterfaceCoreMixin.class.getResourceAsStream("/" + var3);
            if (var21 != null) {
               var2.setReturnValue(var21);
               return;
            }
         } catch (Throwable var11) {
         }
      } else {
         var2.setReturnValue(null);
      }
   }
}
