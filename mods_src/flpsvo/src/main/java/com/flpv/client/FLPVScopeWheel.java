package com.flpv.client;

import com.flpv.FLPVSoundEvents;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.nbt.AttachmentItemDataAccessor;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.network.message.ClientMessagePlayerZoom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.RegistryObject;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVScopeWheel {
   private static int lastStage = -1;
   private static ResourceLocation lastScope;

   private FLPVScopeWheel() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void wheel(MouseScrollingEvent var0) {
      double var1 = var0.getScrollDelta();
      if (var1 != 0.0) {
         Minecraft var3 = Minecraft.getInstance();
         LocalPlayer var4 = var3.player;
         if (var4 != null && var3.screen == null && !var4.isSpectator()) {
            try {
               if (IClientPlayerGunOperator.fromLocalPlayer(var4).isAim() && FLPVLpvoClient.isLpvo(var4)) {
                  if (FLPVLpvoClient.wheel(var4, var1)) {
                     RegistryObject var9 = var1 > 0.0 ? FLPVSoundEvents.SCOPE_ZOOM_IN : FLPVSoundEvents.SCOPE_ZOOM_OUT;
                     var3.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)var9.get(), 1.0F, 0.8F));
                  }

                  var0.setCanceled(true);
                  return;
               }

               int var5 = stages(var4);
               if (var5 < 2 || !IClientPlayerGunOperator.fromLocalPlayer(var4).isAim()) {
                  return;
               }

               int var6 = var1 > 0.0 ? 1 : var5 - 1;

               for (int var7 = 0; var7 < var6; var7++) {
                  NetworkHandler.CHANNEL.sendToServer(new ClientMessagePlayerZoom());
               }

               var0.setCanceled(true);
            } catch (Throwable var8) {
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         LocalPlayer var1 = Minecraft.getInstance().player;
         if (var1 == null) {
            lastStage = -1;
         } else {
            try {
               ItemStack var2 = var1.getMainHandItem();
               IGun var3 = IGun.getIGunOrNull(var2);
               int var4 = var3 == null ? 0 : stages(var1);
               if (var4 < 2 || !IClientPlayerGunOperator.fromLocalPlayer(var1).isAim()) {
                  lastStage = -1;
                  return;
               }

               ResourceLocation var5 = var3.getAttachmentId(var2, AttachmentType.SCOPE);
               int var6 = Math.floorMod(AttachmentItemDataAccessor.getZoomNumberFromTag(var3.getAttachmentTag(var2, AttachmentType.SCOPE)), var4);
               if (lastStage >= 0 && var5.equals(lastScope) && var6 != lastStage) {
                  FLPVLpvoClient.stageChanged(var2, var6);
                  RegistryObject var7 = var6 > lastStage ? FLPVSoundEvents.SCOPE_ZOOM_IN : FLPVSoundEvents.SCOPE_ZOOM_OUT;
                  Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)var7.get(), 1.0F, 0.8F));
               }

               lastStage = var6;
               lastScope = var5;
            } catch (Throwable var8) {
            }
         }
      }
   }

   static int stages(LocalPlayer var0) {
      ItemStack var1 = var0.getMainHandItem();
      IGun var2 = IGun.getIGunOrNull(var1);
      if (var2 == null) {
         return 0;
      } else {
         ResourceLocation var3 = var2.getAttachmentId(var1, AttachmentType.SCOPE);
         return DefaultAssets.isEmptyAttachmentId(var3)
            ? 0
            : TimelessAPI.getClientAttachmentIndex(var3).map(var0x -> var0x.getViews() == null ? 0 : var0x.getViews().length).orElse(0);
      }
   }
}
