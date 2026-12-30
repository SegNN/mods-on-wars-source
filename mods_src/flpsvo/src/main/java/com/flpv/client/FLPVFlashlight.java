package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.flashlight.FLPVFlashlightNet;
import com.flpv.flashlight.FLPVFlashlightState;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.client.model.BedrockAttachmentModel;
import com.tacz.guns.client.resource.index.ClientAttachmentIndex;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVFlashlight {
   public static final KeyMapping TOGGLE = new KeyMapping("key.flpv.flashlight", KeyConflictContext.IN_GAME, Type.KEYSYM, 75, "key.categories.flpv");
   private static final Pattern EMITTER_BONE = Pattern.compile("^(?:flashlight|flash|weapon_light|light|emitter)(?:_illuminated)?(?:_\\d+)?$", 2);
   private static final double REACH = 5.0;
   private static final double REMOTE_DISTANCE = 48.0;
   private static final int MAX_LIGHTS = 8;
   private static final float RADIUS = 9.0F;
   private static final float INTENSITY = 2.0F;
   private static final Map<ResourceLocation, Boolean> RECOGNIZED = new HashMap<>();
   private static final Map<UUID, Long> HANDLES = new HashMap<>();
   private static MethodHandle create;
   private static MethodHandle update;
   private static MethodHandle remove;
   private static MethodHandle exists;
   private static boolean apiChecked;

   private FLPVFlashlight() {
   }

   private static boolean api() {
      if (!apiChecked) {
         apiChecked = true;

         try {
            Class var0 = Class.forName("com.senko.gunfirelight.source.GunfireLightApi");
            Lookup var1 = MethodHandles.publicLookup();
            create = var1.findStatic(
               var0,
               "create",
               MethodType.methodType(
                  long.class,
                  double.class,
                  double.class,
                  double.class,
                  float.class,
                  float.class,
                  float.class,
                  float.class,
                  float.class,
                  double.class,
                  boolean.class,
                  int.class
               )
            );
            update = var1.findStatic(
               var0,
               "update",
               MethodType.methodType(
                  boolean.class, long.class, double.class, double.class, double.class, float.class, float.class, float.class, float.class, float.class
               )
            );
            remove = var1.findStatic(var0, "remove", MethodType.methodType(boolean.class, long.class));
            exists = var1.findStatic(var0, "exists", MethodType.methodType(boolean.class, long.class));
         } catch (Throwable var2) {
            create = null;
            FLPV.LOGGER.info("FrontPunch: Illuminated Gunfire is not there, the weapon flashlight shows no light");
         }
      }

      return create != null;
   }

   static boolean recognizes(ItemStack var0) {
      IGun var1 = IGun.getIGunOrNull(var0);
      if (var1 == null) {
         return false;
      } else {
         ItemStack var2 = var1.getAttachment(var0, AttachmentType.LASER);
         if (var2.isEmpty()) {
            var2 = var1.getBuiltinAttachment(var0, AttachmentType.LASER);
         }

         IAttachment var3 = IAttachment.getIAttachmentOrNull(var2);
         if (var3 != null && var3.getType(var2) == AttachmentType.LASER) {
            ResourceLocation var4 = var3.getAttachmentId(var2);
            Boolean var5 = RECOGNIZED.get(var4);
            if (var5 != null) {
               return var5;
            } else {
               boolean var6 = var4.getPath().contains("flashlight");
               if (!var6) {
                  ClientAttachmentIndex var7 = (ClientAttachmentIndex)TimelessAPI.getClientAttachmentIndex(var4).orElse(null);
                  BedrockAttachmentModel var8 = var7 == null ? null : var7.getAttachmentModel();
                  if (var8 != null) {
                     for (String var10 : var8.getIndexBones().keySet()) {
                        if (var10 != null && EMITTER_BONE.matcher(var10).matches()) {
                           var6 = true;
                           break;
                        }
                     }
                  }
               }

               RECOGNIZED.put(var4, var6);
               return var6;
            }
         } else {
            return false;
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();

         while (TOGGLE.consumeClick()) {
            if (var1.screen == null && var1.player != null && IGun.getIGunOrNull(var1.player.getMainHandItem()) != null) {
               boolean var2 = !FLPVFlashlightState.isOn(var1.player.getUUID());
               FLPVFlashlightState.accept(var1.player.getUUID(), var2);
               FLPVFlashlightNet.CHANNEL.sendToServer(new FLPVFlashlightNet.SetPacket(var2));
               var1.player.displayClientMessage(Component.translatable(var2 ? "message.flpv.flashlight_on" : "message.flpv.flashlight_off"), true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level == null || var1.player == null || !api()) {
            dropAll();
         } else if (!HANDLES.isEmpty() || FLPVFlashlightState.players().iterator().hasNext()) {
            try {
               float var2 = var1.getFrameTime();
               HashSet var3 = new HashSet();
               int var4 = 0;
               Vec3 var5 = var1.gameRenderer.getMainCamera().getPosition();

               for (UUID var7 : FLPVFlashlightState.players()) {
                  if (var4 >= 8) {
                     break;
                  }

                  Player var8 = var1.level.getPlayerByUUID(var7);
                  if (var8 != null
                     && var8.isAlive()
                     && !var8.isSpectator()
                     && (!var8.isInvisible() || var8 == var1.player)
                     && (var8 == var1.player || !(var8.distanceToSqr(var5) > 2304.0))
                     && recognizes(var8.getMainHandItem())) {
                     Vec3 var9 = var8.getViewVector(var2);
                     Vec3 var10 = var8.getEyePosition(var2);
                     double var11 = 5.0;
                     BlockHitResult var13 = var1.level
                        .clip(new ClipContext(var10, var10.add(var9.scale(5.0)), Block.COLLIDER, Fluid.NONE, var8));
                     if (var13.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                        var11 = Math.max(0.8, var10.distanceTo(var13.getLocation()) - 0.5);
                     }

                     Vec3 var14 = var10.add(var9.scale(var11));
                     put(var7, var14);
                     var3.add(var7);
                     var4++;
                  }
               }

               Iterator var16 = HANDLES.entrySet().iterator();

               while (var16.hasNext()) {
                  Entry var17 = (Entry)var16.next();
                  if (!var3.contains(var17.getKey())) {
                     remove.invoke((long)((Long)var17.getValue()).longValue());
                     var16.remove();
                  }
               }
            } catch (Throwable var15) {
               dropAll();
            }
         }
      }
   }

   private static void put(UUID var0, Vec3 var1) throws Throwable {
      Long var2 = HANDLES.get(var0);
      if (var2 == null
         || !(boolean)exists.invoke((long)var2.longValue())
         || !(boolean)update.invoke(
            (long)var2, (double)var1.x, (double)var1.y, (double)var1.z, (float)9.0F, (float)1.0F, (float)0.96F, (float)0.86F, (float)2.0F
         )) {
         long var3 = (long)create.invoke(
            (double)var1.x,
            (double)var1.y,
            (double)var1.z,
            (float)9.0F,
            (float)1.0F,
            (float)0.96F,
            (float)0.86F,
            (float)2.0F,
            (double)(Double.POSITIVE_INFINITY),
            (boolean)false,
            (int)3
         );
         if (var3 != 0L) {
            HANDLES.put(var0, var3);
         } else {
            HANDLES.remove(var0);
         }
      }
   }

   private static void dropAll() {
      if (!HANDLES.isEmpty()) {
         try {
            for (long var1 : HANDLES.values()) {
               remove.invoke((long)var1);
            }
         } catch (Throwable var3) {
         }

         HANDLES.clear();
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      dropAll();
      FLPVFlashlightState.clear();
   }

   @SubscribeEvent
   public static void unload(Unload var0) {
      if (var0.getLevel().isClientSide()) {
         dropAll();
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class ModEvents {
      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent var0) {
         var0.register(FLPVFlashlight.TOGGLE);
      }
   }
}
