package com.flpv.client.face;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.look.ClientLook;
import com.flpv.client.view.FpBody;
import com.flpv.item.MedicalItem;
import com.flpv.medical.FLPVBodyDamageSystem;
import com.flpv.medical.MedScript;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class MedClient {
   private static final Map<Integer, Long> START = new HashMap<>();
   private static final Map<Integer, MedAct> ACTS = new HashMap<>();
   private static long ticks;
   private static long frameAt;
   private static LivingEntity rendering;
   private static boolean off;

   private MedClient() {
   }

   public static void begin(Player var0, MedicalItem var1) {
      if (Smoking.isMine(var0.getId()) && !busy(var0.getId()) && !whole(var0)) {
         if (!FLPVKpzClient.isCuffed(var0.getUUID()) && !FLPVClientData.isKnocked(var0.getUUID())) {
            start(var0.getId(), var1.self(), -1);
         }
      }
   }

   private static boolean whole(Player var0) {
      if (var0.getHealth() < var0.getMaxHealth() - 0.05F) {
         return false;
      } else {
         for (int var1 = 0; var1 < 8; var1++) {
            if (FLPVBodyDamageSystem.getClientPartHealth(var1) < FLPVBodyDamageSystem.getMaxHealth(var1) * 0.99F) {
               return false;
            }
         }

         return true;
      }
   }

   private static void start(int var0, int var1, int var2) {
      if (MedScript.lift(var1)) {
         BodyScenes.register();
      }

      START.put(var0, ticks);
      ACTS.computeIfAbsent(var0, MedAct::new).start(var1, var2);
   }

   static void receive(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      byte var2 = var0.readByte();
      int var3 = var0.readVarInt();
      if (var2 >= 100) {
         int var4 = var2 - 100;
         MedWraps.put(var3, MedScript.self(var4));
         if (MedScript.self(var4)) {
            return;
         }

         START.remove(var1);
         MedAct var5 = ACTS.get(var1);
         if (var5 != null && Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(var1) instanceof Player var6) {
            var5.sound(var6, "medic_bandage_tear", 0.9F);
         }
      } else if (var2 > 0 && var2 <= 5) {
         MedAct var8 = ACTS.get(var1);
         if (!START.containsKey(var1) || var8 == null || var8.kind != var2 || var8.target != var3) {
            start(var1, var2, var3);
         }
      } else {
         START.remove(var1);
      }
   }

   static float seconds(int var0, float var1) {
      Long var2 = START.isEmpty() ? null : START.get(var0);
      return var2 == null ? -1.0F : Math.max(0.0F, ((float)(ticks - var2) + var1) / 20.0F);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void medicineClicked(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem() && var0.getHand() == InteractionHand.MAIN_HAND) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.screen == null && var1.gameMode != null && holds(var1.player)) {
            boolean var2 = busy(var1.player.getId());
            if (var2 || var1.player.isPassenger()) {
               var0.setCanceled(true);
               var0.setSwingHand(false);
               if (!var2) {
                  var1.gameMode.useItem(var1.player, InteractionHand.MAIN_HAND);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void medicineTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !Minecraft.getInstance().isPaused()) {
         if (++ticks % 40L == 0L) {
            MedWraps.sweep();
         }

         if (!START.isEmpty()) {
            Minecraft var1 = Minecraft.getInstance();
            START.entrySet()
               .removeIf(
                  var1x -> {
                     MedAct var2 = ACTS.get(var1x.getKey());
                     long var3 = ticks - var1x.getValue();
                     return var2 != null
                           && !((float)var3 >= MedScript.length(var2.kind) * 20.0F)
                           && var3 <= 400L
                           && var1.level != null
                           && var1.level.getEntity(var1x.getKey()) instanceof Player var5
                           && var5.isAlive()
                        ? var5 == var1.player && MedScript.self(var2.kind) && var3 < MedScript.doneAt(var2.kind) - 2 && !holds(var5)
                        : true;
                  }
               );
         }
      }
   }

   @SubscribeEvent
   public static void medicineLoggedOut(LoggingOut var0) {
      START.clear();
      ACTS.clear();
      MedWraps.clear();
      rendering = null;
   }

   static boolean holds(LivingEntity var0) {
      return var0.getMainHandItem().getItem() instanceof MedicalItem;
   }

   @SubscribeEvent
   public static void medicineFrame(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         long var1 = System.nanoTime();
         float var3 = frameAt == 0L ? 0.0F : Math.min(0.1F, (float)(var1 - frameAt) / 1.0E9F);
         frameAt = var1;
         Minecraft var4 = Minecraft.getInstance();
         if (var4.level != null && var4.player != null && !var4.isPaused()) {
            if (holds(var4.player)) {
               ACTS.computeIfAbsent(var4.player.getId(), MedAct::new);
            }

            if (!ACTS.isEmpty()) {
               for (MedAct var6 : ACTS.values()) {
                  var6.frame(var3, var0.renderTickTime);
               }

               ACTS.values()
                  .removeIf(var1x -> var4.level.getEntity(var1x.id) == null || var1x.over() && (var1x.id != var4.player.getId() || !holds(var4.player)));
            }
         }
      }
   }

   static boolean busy(int var0) {
      if (!START.isEmpty() && START.containsKey(var0)) {
         return true;
      } else {
         MedAct var1 = ACTS.isEmpty() ? null : ACTS.get(var0);
         return var1 != null && var1.busy();
      }
   }

   static boolean near(Player var0) {
      return busy(var0.getId()) || holds(var0) && ACTS.containsKey(var0.getId());
   }

   static float wrapping(int var0) {
      MedAct var1 = ACTS.isEmpty() ? null : ACTS.get(var0);
      return var1 == null ? 0.0F : var1.share();
   }

   static float turns(int var0) {
      MedAct var1 = ACTS.get(var0);
      return MedScript.turns(var1 == null ? 1 : var1.kind);
   }

   static void renderFirstPerson(RenderHandEvent var0, LocalPlayer var1) {
      MedAct var2 = ACTS.isEmpty() ? null : ACTS.get(var1.getId());
      if (var2 != null && (var2.busy() || holds(var1)) && (!var0.isCanceled() || var2.busy() && var1.getMainHandItem().isEmpty() && var1.getVehicle() == null)) {
         if (var2.first(var0, var1)) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void medicineDrawing(Pre var0) {
      rendering = var0.getEntity();
   }

   @SubscribeEvent
   public static void medicineDrawn(Post var0) {
      rendering = null;
   }

   static void third(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3) {
      MedAct var4 = !ACTS.isEmpty() && !off ? ACTS.get(var3.getId()) : null;
      if (var4 != null && (!var4.kneels(var3) || posing(var3)) && (var4.kneels(var3) || leads(var3.getId()))) {
         var4.third(var0, var1, var2, var3, size(var3));
      }
   }

   static boolean leads(int var0) {
      MedAct var1 = !ACTS.isEmpty() && !off ? ACTS.get(var0) : null;
      Minecraft var2 = Minecraft.getInstance();
      return var1 != null && var2.level != null && var2.level.getEntity(var0) instanceof Player var3 && var1.leads(var3) && !BodyScenes.on(var3);
   }

   static double[] lead(Player var0) {
      return leads(var0.getId()) ? ACTS.get(var0.getId()).lead(var0) : null;
   }

   private static double size(Entity var0) {
      return var0 instanceof AbstractClientPlayer var1 ? ClientLook.renderScale(var1) : 1.0;
   }

   public static boolean posing(Entity var0) {
      MedAct var1 = !off && !ACTS.isEmpty() && var0 != null ? ACTS.get(var0.getId()) : null;
      return var1 != null && var0 instanceof Player var2 && var1.kneels(var2) && !FpBody.drawing();
   }

   public static double[] numbers(Entity var0, float var1) {
      if (!posing(var0)) {
         return null;
      } else {
         try {
            return ACTS.get(var0.getId()).numbers((Player)var0, var1, size(var0));
         } catch (RuntimeException var3) {
            off = true;
            FLPV.LOGGER.warn("[Medicine] the pose of a kneeling man is switched off", var3);
            return null;
         }
      }
   }

   public static boolean hidesBody(Player var0) {
      MedAct var1 = ACTS.isEmpty() ? null : ACTS.get(var0.getId());
      return var1 != null && var1.down() > 0.02F && var1.kneels(var0);
   }

   public static Vec3 eye(Entity var0, float var1) {
      MedAct var2 = !ACTS.isEmpty() && Smoking.isMine(var0.getId()) ? ACTS.get(var0.getId()) : null;
      return var2 != null && var0 instanceof Player var3 && !var3.isCrouching() && var2.kneels(var3) && !(var2.down() < 0.002F)
         ? var0.getEyePosition(var1).subtract(0.0, var2.down(), 0.0)
         : null;
   }

   public static void item(PoseStack var0, MultiBufferSource var1, int var2, int var3, boolean var4, boolean var5) {
      MedAct var6 = var5 && rendering instanceof Player && !ACTS.isEmpty() ? ACTS.get(rendering.getId()) : null;
      if (var6 == null || !var6.busy() || !var6.draws((Player)rendering) && rendering.getVehicle() == null) {
         MedAct.inHand(var0, var1, var2, var3, var4, var5);
      }
   }

   public static String testState(int var0) {
      MedAct var1 = ACTS.get(var0);
      return var1 == null ? "none" : var1.state();
   }
}
