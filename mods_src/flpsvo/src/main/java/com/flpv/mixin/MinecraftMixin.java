package com.flpv.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraftforge.client.loading.ClientModLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({Minecraft.class})
public class MinecraftMixin {
   @Redirect(
      method = {"<init>"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraftforge/client/loading/ClientModLoader;begin(Lnet/minecraft/client/Minecraft;Lnet/minecraft/server/packs/repository/PackRepository;Lnet/minecraft/server/packs/resources/ReloadableResourceManager;)V"
      ),
      remap = false
   )
   private void redirectBegin(Minecraft var1, PackRepository var2, ReloadableResourceManager var3) {
      String[] var4 = new String[]{
         "net.minecraft.client.renderer.RenderStateShard",
         "net.minecraft.client.renderer.RenderStateShard$ShaderStateShard",
         "net.minecraft.client.renderer.RenderStateShard$TextureStateShard",
         "net.minecraft.client.renderer.RenderStateShard$EmptyTextureStateShard",
         "net.minecraft.client.renderer.RenderStateShard$MultiTextureStateShard",
         "net.minecraft.client.renderer.RenderType",
         "net.minecraft.client.renderer.RenderType$CompositeRenderType",
         "net.minecraft.client.renderer.RenderType$TransientRenderType"
      };

      for (String var8 : var4) {
         try {
            Class.forName(var8);
         } catch (Throwable var10) {
         }
      }

      ClientModLoader.begin(var1, var2, var3);
   }
}
