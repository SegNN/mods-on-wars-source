package com.fullfud.fullfud.mixin.client;

import com.fullfud.fullfud.client.sound.SoundListener;
import com.mojang.blaze3d.audio.Listener;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEngineExecutor;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SoundEngine.class})
public abstract class SoundEngineListenerMixin {
   @Shadow
   @Final
   private Listener listener;
   @Shadow
   @Final
   private SoundEngineExecutor executor;
   @Shadow
   private boolean loaded;

   @Inject(
      method = {"updateSource(Lnet/minecraft/client/Camera;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fullfud$listenFromBody(Camera camera, CallbackInfo ci) {
      Minecraft minecraft = Minecraft.getInstance();
      if (this.loaded && SoundListener.atPlayerBody(minecraft)) {
         float partialTick = minecraft.getPartialTick();
         Vec3 position = minecraft.player.getEyePosition(partialTick);
         Vec3 look = minecraft.player.getViewVector(partialTick);
         Vec3 up = minecraft.player.getUpVector(partialTick);
         Vector3f forward = new Vector3f((float)look.x, (float)look.y, (float)look.z);
         Vector3f upward = new Vector3f((float)up.x, (float)up.y, (float)up.z);
         this.executor.execute(() -> {
            this.listener.setListenerPosition(position);
            this.listener.setListenerOrientation(forward, upward);
         });
         ci.cancel();
      }
   }
}
