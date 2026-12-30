package com.flpv.client;

import com.flpv.FLPV;
import com.raiiiden.ragdollified.api.DragEnd;
import com.raiiiden.ragdollified.api.DragTarget;
import com.raiiiden.ragdollified.api.RagdollDrag;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollified.client.ClientRagdollManager;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import com.raiiiden.ragdollifiedpr.client.DragDriver;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVDragTakeover {
   private static Field owners;
   private static Method target;
   private static Method end;
   private static boolean broken;
   private static RagdollDrag handle;
   private static int body = -1;
   private static long lastPull;

   private FLPVDragTakeover() {
   }

   public static boolean pulling() {
      long var0 = System.currentTimeMillis();
      if (ClientDownedState.localDraggingEntityId() >= 0) {
         lastPull = var0;
      }

      return var0 - lastPull < 500L;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !broken) {
         Minecraft var1 = Minecraft.getInstance();
         int var2 = var1.player != null && var1.level != null ? ClientDownedState.localDraggingEntityId() : -1;

         try {
            if (var2 < 0 || !owned(var2) || ClientDownedState.isLocalDownedOwner(var2)) {
               release();
               return;
            }

            if (body != var2) {
               release();
            }

            DragEnd var3 = (DragEnd)end.invoke(null, ClientDownedState.localDraggingPart());
            DragTarget var4 = (DragTarget)target.invoke(null, var1.player, var2, var3);
            if (handle == null || !handle.moveTo(var4)) {
               release();
               handle = (RagdollDrag)RagdollifiedApi.beginDrag(var2, var3, var4).orElse(null);
               body = handle == null ? -1 : var2;
            }
         } catch (Throwable var5) {
            broken = true;
            FLPV.LOGGER.warn("[FLPV] a downed body cannot be pulled by the dragger's own client", var5);
         }
      }
   }

   private static void release() {
      if (handle != null) {
         handle.close();
      }

      handle = null;
      body = -1;
   }

   private static boolean owned(int var0) throws ReflectiveOperationException {
      if (owners == null) {
         Method var1 = DragDriver.class.getDeclaredMethod("targetFor", Player.class, int.class, DragEnd.class);
         Method var2 = DragDriver.class.getDeclaredMethod("endFor", int.class);
         var1.setAccessible(true);
         var2.setAccessible(true);
         target = var1;
         end = var2;
         Field var3 = ClientRagdollManager.class.getDeclaredField("streamOwnership");
         var3.setAccessible(true);
         owners = var3;
      }

      return Boolean.TRUE.equals(((Map)owners.get(null)).get(var0));
   }
}
