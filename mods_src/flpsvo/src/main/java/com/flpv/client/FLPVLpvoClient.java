package com.flpv.client;

import com.flpv.scope.FLPVLpvo;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVLpvoClient {
   private static ResourceLocation scope;
   private static float current = 1.0F;
   private static float target = 1.0F;
   private static float velocity;
   private static long lastNs;

   private FLPVLpvoClient() {
   }

   static String lpvoScope(ItemStack var0) {
      IGun var1 = IGun.getIGunOrNull(var0);
      if (var1 == null) {
         return null;
      } else {
         ResourceLocation var2 = var1.getAttachmentId(var0, AttachmentType.SCOPE);
         if (var2 != null && !DefaultAssets.isEmptyAttachmentId(var2)) {
            return FLPVLpvo.get(var2.toString()) != null ? var2.toString() : null;
         } else {
            return null;
         }
      }
   }

   private static void sync(String var0, FLPVLpvo.Setting var1) {
      ResourceLocation var2 = new ResourceLocation(var0);
      if (!var2.equals(scope)) {
         scope = var2;
         current = target = var1.min();
         velocity = 0.0F;
         lastNs = 0L;
      }
   }

   public static float zoomFor(ItemStack var0, float var1) {
      try {
         Minecraft var2 = Minecraft.getInstance();
         LocalPlayer var3 = var2.player;
         if (var3 != null && var2.isSameThread() && (var0 == var3.getMainHandItem() || ItemStack.isSameItemSameTags(var0, var3.getMainHandItem()))) {
            String var4 = lpvoScope(var0);
            if (var4 == null) {
               return var1;
            } else {
               sync(var4, FLPVLpvo.get(var4));
               return Mth.clamp(current, FLPVLpvo.get(var4).min(), FLPVLpvo.get(var4).max());
            }
         } else {
            return var1;
         }
      } catch (Throwable var5) {
         return var1;
      }
   }

   public static boolean isLpvo(LocalPlayer var0) {
      return FLPVLpvo.wheelEnabled() && lpvoScope(var0.getMainHandItem()) != null;
   }

   public static boolean wheel(LocalPlayer var0, double var1) {
      ItemStack var3 = var0.getMainHandItem();
      String var4 = lpvoScope(var3);
      if (var4 == null) {
         return false;
      } else {
         FLPVLpvo.Setting var5 = FLPVLpvo.get(var4);
         sync(var4, var5);
         if (var5.max() <= var5.min()) {
            return false;
         } else {
            float var6 = (var5.max() - var5.min()) / var5.clicks();
            float var7 = Mth.clamp(Math.round((target + (var1 > 0.0 ? var6 : -var6)) * 100.0F) / 100.0F, var5.min(), var5.max());
            if (var7 == target) {
               return false;
            } else {
               target = var7;
               var0.displayClientMessage(Component.translatable("message.flpv.scope_zoom", new Object[]{String.format(Locale.US, "%.1f", target)}), true);
               return true;
            }
         }
      }
   }

   static void stageChanged(ItemStack var0, int var1) {
      String var2 = lpvoScope(var0);
      if (var2 != null) {
         FLPVLpvo.Setting var3 = FLPVLpvo.get(var2);
         sync(var2, var3);
         float[] var4 = TimelessAPI.getClientAttachmentIndex(new ResourceLocation(var2)).map(var0x -> var0x.getZoom()).orElse(null);
         if (var4 != null && var4.length > 0) {
            target = Mth.clamp(var4[Math.floorMod(var1, var4.length)], var3.min(), var3.max());
            velocity = 0.0F;
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      if (var0.phase == Phase.START && scope != null) {
         long var1 = System.nanoTime();
         if (lastNs == 0L) {
            lastNs = var1;
         } else {
            float var3 = Mth.clamp((float)((var1 - lastNs) / 1.0E9), 1.0E-4F, 0.05F);
            lastNs = var1;
            if (Math.abs(current - target) < 0.001F && Math.abs(velocity) < 0.005F) {
               current = target;
               velocity = 0.0F;
            } else {
               float var4 = (float)Math.log(Math.max(0.05F, current));
               float var5 = (float)Math.log(Math.max(0.05F, target));
               float var6 = 15.384616F;
               float var7 = var6 * var3;
               float var8 = 1.0F / (1.0F + var7 + 0.48F * var7 * var7 + 0.235F * var7 * var7 * var7);
               float var9 = var4 - var5;
               float var10 = (velocity + var6 * var9) * var3;
               velocity = (velocity - var6 * var10) * var8;
               float var11 = var5 + (var9 + var10) * var8;
               if (var5 - var4 > 0.0F == var11 > var5) {
                  var11 = var5;
                  velocity = 0.0F;
               }

               current = (float)Math.exp(var11);
            }
         }
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      FLPVLpvo.setRemote(null);
      scope = null;
   }
}
