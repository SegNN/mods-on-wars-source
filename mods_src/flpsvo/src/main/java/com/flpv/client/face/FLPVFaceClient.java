package com.flpv.client.face;

import com.flpv.client.guitar.GuitarHands;
import com.flpv.client.hud.FLPVCarryClient;
import com.flpv.face.SmokeKind;
import com.flpv.item.FLPVItems;
import com.flpv.item.VapeItem;
import com.flpv.weed.client.WeedBucketHand;
import com.flpv.weed.client.WeedHands;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVFaceClient {
   private static final Map<Integer, Integer> FLAGS = new ConcurrentHashMap<>();
   private static final Map<Integer, Long> LIT_END = new ConcurrentHashMap<>();
   private static final Map<Integer, SmokeKind> KIND = new ConcurrentHashMap<>();

   private FLPVFaceClient() {
   }

   public static SmokeKind kind(int var0) {
      SmokeKind var1 = KIND.get(var0);
      return var1 != null ? var1 : ((flags(var0) & 4) != 0 ? SmokeKind.JOINT : SmokeKind.CIGARETTE);
   }

   static void burnMore(int var0, int var1) {
      LIT_END.computeIfPresent(var0, (var1x, var2) -> var2 - var1);
   }

   static void burning(IntConsumer var0) {
      for (Entry var2 : FLAGS.entrySet()) {
         if (((Integer)var2.getValue() & 2) != 0) {
            var0.accept((Integer)var2.getKey());
         }
      }
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         int var5 = var1.readVarInt();
         LighterClient.start(var5, var1.readBoolean());
      } else if (var0 == 3) {
         Smoking.receive(var1);
      } else if (var0 == 4) {
         DrinkClient.receive(var1);
      } else if (var0 == 5) {
         MedClient.receive(var1);
      } else if (var0 == 1) {
         int var2 = var1.readVarInt();
         int var3 = var1.readByte() & 255;
         int var4 = var1.isReadable() ? var1.readVarInt() : ((var3 & 2) != 0 ? 2400 : 0);
         KIND.put(var2, SmokeKind.of(var1.isReadable() ? var1.readVarInt() : ((var3 & 4) != 0 ? SmokeKind.JOINT.ordinal() : 0)));
         set(var2, var3, var4);
      }
   }

   private static void set(int var0, int var1, int var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var1 == 0) {
         FLAGS.remove(var0);
         LIT_END.remove(var0);
         KIND.remove(var0);
      } else {
         FLAGS.put(var0, var1);
         if ((var1 & 2) != 0 && var3.level != null) {
            LIT_END.put(var0, var3.level.getGameTime() + var2);
         } else {
            LIT_END.remove(var0);
         }
      }
   }

   public static int flags(int var0) {
      return FLAGS.getOrDefault(var0, 0);
   }

   public static float burn(int var0, float var1) {
      if ((flags(var0) & 2) == 0) {
         return -1.0F;
      } else {
         Long var2 = LIT_END.get(var0);
         Minecraft var3 = Minecraft.getInstance();
         if (var2 != null && var3.level != null) {
            float var4 = (float)var2.longValue() - ((float)var3.level.getGameTime() + var1) - Smoking.extra(var0);
            return Math.max(0.0F, Math.min(1.0F, var4 / kind(var0).burn));
         } else {
            return -1.0F;
         }
      }
   }

   public static void testSet(int var0, int var1, int var2) {
      set(var0, var1, var2);
   }

   public static void testSet(int var0, int var1) {
      set(var0, var1, kind(var0).burn);
   }

   public static void testKind(int var0, SmokeKind var1) {
      KIND.put(var0, var1);
      set(var0, 2 | (var1 == SmokeKind.JOINT ? 4 : 0), var1.burn);
   }

   @SubscribeEvent
   public static void loggedOutFace(LoggingOut var0) {
      FLAGS.clear();
      LIT_END.clear();
      KIND.clear();
   }

   public static boolean showBeforeEyes(Minecraft var0) {
      if (var0.player != null && var0.options.getCameraType().isFirstPerson()) {
         if (var0.player.getVehicle() != null && (Smoking.seat(var0.player) & 2) != 0) {
            return true;
         } else {
            ItemStack var1 = var0.player.getMainHandItem();
            ItemStack var2 = var0.player.getOffhandItem();
            return !var2.isEmpty() ? false : var1.isEmpty() || var1.is((Item)FLPVItems.LIGHTER.get()) || var1.getItem() instanceof VapeItem;
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      receiveCanceled = true
   )
   public static void hand(RenderHandEvent var0) {
      if (var0.getHand() != InteractionHand.MAIN_HAND) {
         if (Minecraft.getInstance().player != null && GuitarHands.near(Minecraft.getInstance().player)) {
            var0.setCanceled(true);
         }
      } else {
         Minecraft var1 = Minecraft.getInstance();
         float var2 = var1.player == null ? 0.0F : Smoking.handDown(var1.player.getId());
         if (var2 > 0.0F) {
            var0.getPoseStack().translate(0.0F, -0.75F * var2, 0.0F);
         }

         if (var1.player != null && !var0.isCanceled()) {
            FLPVCarryClient.renderArms(var0, var1.player);
         }

         if (var1.player != null && !var0.isCanceled()) {
            WeedBucketHand.render(var0, var1.player);
         }

         if (var1.player != null && !var0.isCanceled()) {
            WeedHands.render(var0, var1.player);
         }

         if (var1.player != null && var0.getItemStack().is((Item)FLPVItems.LIGHTER.get()) && !var0.isCanceled()) {
            LighterClient.renderFirstPerson(var0, var1.player);
         }

         if (var1.player != null) {
            MedClient.renderFirstPerson(var0, var1.player);
         }

         if (var1.player == null || !MedClient.busy(var1.player.getId())) {
            if (var1.player == null || var0.isCanceled() || DrinkClient.busy(var1.player.getId()) || !GuitarHands.first(var0, var1.player)) {
               if (var1.player != null
                  && !var0.isCanceled()
                  && var0.getItemStack().getItem() instanceof VapeItem
                  && !DrinkClient.busy(var1.player.getId())) {
                  PoseStack var6 = var0.getPoseStack();
                  var6.pushPose();
                  var6.last().pose().identity();
                  var6.last().normal().identity();
                  SmokeHands.vapeNear(var6, var0.getMultiBufferSource(), var0.getPackedLight(), var1.player, var0.getEquipProgress(), var0.getPartialTick());
                  var6.popPose();
                  var0.setCanceled(true);
               } else {
                  if (var1.player != null) {
                     DrinkClient.renderFirstPerson(var0, var1.player);
                  }

                  if (var1.player != null
                     && !DrinkClient.busy(var1.player.getId())
                     && (
                        showBeforeEyes(var1)
                           || Smoking.handUp(var1.player.getId()) && var1.options.getCameraType().isFirstPerson() && var1.player.getMainHandItem().isEmpty()
                     )) {
                     int var3 = flags(var1.player.getId());
                     if (var3 != 0) {
                        float var4 = burn(var1.player.getId(), var0.getPartialTick());
                        PoseStack var5 = var0.getPoseStack();
                        var5.pushPose();
                        var5.last().pose().identity();
                        var5.last().normal().identity();
                        if (var4 > 0.0F || (var3 & 1) != 0) {
                           SmokeHands.first(var5, var0.getMultiBufferSource(), var0.getPackedLight(), var1.player, var4, var0.getPartialTick());
                        }

                        var5.popPose();
                     }
                  }
               }
            }
         }
      }
   }
}
