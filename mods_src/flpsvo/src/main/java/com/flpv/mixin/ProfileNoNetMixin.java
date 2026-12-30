package com.flpv.mixin;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.GameProfileRepository;
import java.util.Optional;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({GameProfileCache.class})
public abstract class ProfileNoNetMixin {
   @Inject(
      method = {"lookupGameProfile", "m_10993_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$offline(GameProfileRepository var0, String var1, CallbackInfoReturnable<Optional<GameProfile>> var2) {
      MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
      if (var3 != null && !var3.usesAuthentication()) {
         var2.setReturnValue(Optional.of(new GameProfile(UUIDUtil.createOfflinePlayerUUID(var1), var1)));
      }
   }
}
