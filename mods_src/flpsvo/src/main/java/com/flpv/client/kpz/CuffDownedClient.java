package com.flpv.client.kpz;

import com.flpv.client.BandageReviveClient;
import com.flpv.client.axe.TwoHands;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.explosives.MinePlanting;
import com.flpv.explosives.client.MinePlantClient;
import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class CuffDownedClient {
   private static final int TICKS = 50;
   private static final float[][] HANDS = new float[][]{
      {0.0F, 0.34F, 0.02F, 0.42F, -0.34F, -0.02F, 0.42F},
      {0.16F, 0.16F, 0.12F, 0.06F, -0.2F, 0.04F, 0.06F},
      {0.36F, -0.06F, 0.12F, 0.02F, -0.22F, 0.02F, 0.04F},
      {0.44F, -0.1F, 0.03F, 0.02F, -0.22F, 0.02F, 0.04F},
      {0.5F, -0.04F, 0.12F, 0.04F, -0.2F, 0.04F, 0.04F},
      {0.64F, 0.16F, 0.1F, 0.03F, -0.06F, 0.06F, 0.08F},
      {0.76F, 0.1F, 0.12F, 0.02F, 0.0F, 0.04F, 0.05F},
      {0.83F, 0.07F, 0.03F, 0.02F, 0.0F, 0.02F, 0.05F},
      {0.9F, 0.1F, 0.1F, 0.05F, -0.06F, 0.06F, 0.08F},
      {1.0F, 0.36F, 0.06F, 0.44F, -0.36F, 0.02F, 0.44F}
   };
   private static final Map<Integer, CuffDownedClient.Work> WORKS = new HashMap<>();
   private static boolean spent;
   private static float bar;
   private static CuffDownedClient.Work mine;

   private CuffDownedClient() {
   }

   public static boolean cuffsInHand() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 != null && var0.getMainHandItem().is((Item)FLPVItems.HANDCUFFS.get());
   }

   public static boolean posing(Player var0) {
      return !WORKS.isEmpty() && WORKS.containsKey(var0.getId());
   }

   public static boolean busy() {
      return bar > 0.0F;
   }

   private static CuffDownedClient.Work begin(Minecraft var0, Entity var1, int var2) {
      Entity var3 = var0.level.getEntity(var2);
      Vec3 var4 = RagdollifiedApi.getState(var2).map(var0x -> var0x.torsoPosition()).orElse(var3 == null ? var1.position() : var3.position());
      Vec3 var5 = var4.subtract(var1.position());
      float var6 = var5.horizontalDistanceSqr() < 0.01 ? var1.getYRot() : (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
      CuffDownedClient.Work var7 = new CuffDownedClient.Work(var2, var4, var6);
      WORKS.put(var1.getId(), var7);
      return var7;
   }

   static void receive(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = var0.readVarInt();
      boolean var3 = var0.readBoolean();
      Minecraft var4 = Minecraft.getInstance();
      if (var4.level != null && var4.player != null) {
         CuffDownedClient.Work var5 = WORKS.get(var1);
         if (!var3) {
            if (var5 != null) {
               var5.over = true;
            }

            if (var1 == var4.player.getId()) {
               spent = true;
            }
         } else {
            Entity var6 = var4.level.getEntity(var1);
            if (var6 instanceof Player && (var5 == null || var5.over || var5.target != var2)) {
               begin(var4, var6, var2);
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            own(var1, var1.player);
            CuffDownedClient.Work var2 = null;
            Iterator var3 = WORKS.entrySet().iterator();

            while (var3.hasNext()) {
               Entry var4 = (Entry)var3.next();
               CuffDownedClient.Work var5 = (CuffDownedClient.Work)var4.getValue();
               Entity var6 = var1.level.getEntity((Integer)var4.getKey());
               if (++var5.used > 70 || var6 == null || var6.isRemoved()) {
                  var5.over = true;
               }

               var5.weightO = var5.weight;
               var5.weight = Mth.clamp(var5.weight + (var5.over ? -0.16F : 0.16F), 0.0F, 1.0F);
               if (!var5.over && ((Integer)var4.getKey() == var1.player.getId() || var5.target == var1.player.getId())) {
                  var2 = var5;
               }

               if (var5.over && var5.weightO <= 0.0F) {
                  var3.remove();
               }
            }

            if (var2 != null) {
               mine = var2;
            }

            bar = Mth.clamp(bar + (var2 != null ? 0.2F : -0.2F), 0.0F, 1.0F);
            if (bar <= 0.0F) {
               mine = null;
            }
         } else {
            WORKS.clear();
            bar = 0.0F;
            mine = null;
         }
      }
   }

   private static void own(Minecraft var0, LocalPlayer var1) {
      CuffDownedClient.Work var2 = WORKS.get(var1.getId());
      boolean var3 = var2 != null && !var2.over;
      boolean var4 = var0.screen == null && var0.options.keyUse.isDown() && !var1.isShiftKeyDown() && cuffsInHand();
      if (!var0.options.keyUse.isDown()) {
         spent = false;
      }

      if (!var3 || var4 && !spent) {
         if (var3) {
            if (var2.used % 4 == 0) {
               say(var2.target, true);
            }

            if (var2.used <= 14) {
               Vec3 var8 = var2.spot.subtract(var1.getEyePosition());
               var1.setXRot(
                  var1.getXRot() + 0.2F * ((float)(-Math.toDegrees(Math.atan2(var8.y, Math.hypot(var8.x, var8.z)))) - var1.getXRot())
               );
               var1.setYRot(var1.getYRot() + 0.2F * Mth.wrapDegrees(var2.yaw - var1.getYRot()));
            }
         } else {
            if (var2 != null) {
               MinePlanting.kneel(var1, false);
            }

            int var5 = BandageReviveClient.target();
            if (var4 && !spent && var5 >= 0 && !var1.isPassenger() && !FLPVKpzClient.selfCuffed()) {
               if (var0.level.getEntity(var5) instanceof Player var6 && !FLPVKpzClient.isCuffed(var6.getUUID())) {
                  begin(var0, var1, var5);
                  MinePlanting.kneel(var1, true);
                  say(var5, true);
               }
            }
         }
      } else {
         var2.over = true;
         MinePlanting.kneel(var1, false);
         say(var2.target, false);
      }
   }

   private static void say(int var0, boolean var1) {
      AppsClient.send("kpz", 3, var2 -> {
         var2.writeVarInt(var0);
         var2.writeBoolean(var1);
      });
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onUse(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem() && cuffsInHand() && (BandageReviveClient.target() >= 0 || busy())) {
         var0.setSwingHand(false);
         var0.setCanceled(true);
      }
   }

   private static Vector3f hand(float var0, boolean var1) {
      int var2 = 1;

      while (var2 < HANDS.length - 1 && HANDS[var2][0] < var0) {
         var2++;
      }

      float[] var3 = HANDS[var2 - 1];
      float[] var4 = HANDS[var2];
      float var5 = Mth.clamp((var0 - var3[0]) / (var4[0] - var3[0]), 0.0F, 1.0F);
      var5 = var5 * var5 * (3.0F - 2.0F * var5);
      int var6 = var1 ? 1 : 4;
      return new Vector3f(
         Mth.lerp(var5, var3[var6], var4[var6]), Mth.lerp(var5, var3[var6 + 1], var4[var6 + 1]), Mth.lerp(var5, var3[var6 + 2], var4[var6 + 2])
      );
   }

   private static float snap(float var0) {
      float var1 = Math.abs(var0 - 0.45F);
      float var2 = Math.abs(var0 - 0.84F);
      return Math.max(0.0F, 1.0F - Math.min(var1, var2) / 0.04F);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hands(RenderHandEvent var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      CuffDownedClient.Work var2 = var1 != null && !WORKS.isEmpty() ? WORKS.get(var1.getId()) : null;
      if (var2 != null && !var2.over) {
         var0.setCanceled(true);
         if (var0.getHand() == InteractionHand.MAIN_HAND) {
            float var3 = var0.getPartialTick();
            float var4 = var2.share(var3);
            float var5 = var2.shown(var3);
            PoseStack var6 = var0.getPoseStack();
            Vector3f[] var7 = new Vector3f[2];

            for (int var8 = 0; var8 < 2; var8++) {
               boolean var9 = var8 == 0;
               var7[var8] = hand(var4, var9).mul(0.95F, 0.85F, 0.55F).add(0.0F, -0.4F - 0.4F * (1.0F - var5) - 0.02F * snap(var4), -0.86F);
               Matrix4f var10 = TwoHands.arm(new Vector3f(var7[var8]), var9);
               if (var9) {
                  var10.rotateY(-0.5F * snap(var4));
               }

               TwoHands.drawArm(var6, var0.getMultiBufferSource(), var0.getPackedLight(), var1, var10, var9);
            }

            Vector3f var11 = new Vector3f(var7[0])
               .lerp(new Vector3f(var7[0]).add(var7[1]).mul(0.5F), Mth.clamp((var4 - 0.44F) / 0.12F, 0.0F, 1.0F))
               .add(0.0F, 0.035F, -0.07F);
            var6.pushPose();
            var6.translate(var11.x, var11.y, var11.z);
            var6.mulPose(new Quaternionf().rotationXYZ(-0.9F, 0.15F * Mth.sin(var4 * 9.0F), 0.35F - 0.5F * var4));
            var6.scale(0.34F, 0.34F, 0.34F);
            var6.translate(0.0F, -0.36F, 0.0F);
            Minecraft.getInstance()
               .getItemRenderer()
               .renderStatic(
                  ((Item)FLPVItems.HANDCUFFS.get()).getDefaultInstance(),
                  ItemDisplayContext.NONE,
                  var0.getPackedLight(),
                  OverlayTexture.NO_OVERLAY,
                  var6,
                  var0.getMultiBufferSource(),
                  var1.level(),
                  0
               );
            var6.popPose();
         }
      }
   }

   public static void pose(LivingEntity var0, PlayerModel<?> var1) {
      if (!WORKS.isEmpty() && var0 instanceof Player var2) {
         CuffDownedClient.Work var3 = WORKS.get(var2.getId());
         if (var3 != null && !var2.isPassenger()) {
            float var4 = Minecraft.getInstance().getFrameTime();
            float var5 = var3.shown(var4);
            float var6 = var3.share(var4);
            if (!(var5 <= 0.001F)) {
               Vec3 var7 = var3.spot.subtract(var2.getPosition(var4));
               float var8 = var3.yaw * (float) (Math.PI / 180.0);
               float var9 = Mth.sin(var8);
               float var10 = Mth.cos(var8);
               float var11 = Mth.clamp((float)(-var7.x * var10 - var7.z * var9), -0.25F, 0.25F);
               float var12 = Mth.clamp((float)var7.y, 0.05F, 0.9F);
               float var13 = Mth.clamp((float)(-var7.x * var9 + var7.z * var10), 0.5F, 0.95F);
               Vector3f var14 = hand(var6, true);
               Vector3f var15 = hand(var6, false);
               MinePlantClient.over(
                  var2,
                  var1,
                  var4,
                  var5,
                  1.0F,
                  1.1F + 0.05F * snap(var6),
                  new Vector3f(var11 + var14.x, var12 + var14.y + 0.1F, var13 - var14.z),
                  new Vector3f(var11 + var15.x, var12 + var15.y + 0.1F, var13 - var15.z),
                  var3.yaw
               );
            }
         }
      }
   }

   @SubscribeEvent
   public static void gui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      CuffDownedClient.Work var2 = mine;
      if (!(bar <= 0.0F) && var2 != null && var1.player != null && !var1.options.hideGui) {
         float var3 = var2.share(var0.getPartialTick());
         GuiGraphics var4 = var0.getGuiGraphics();
         MinePlantClient.strip(
            var4,
            var2.target == var1.player.getId() ? "На вас надевают наручники" : "Надеваете наручники",
            var3,
            Math.max(0.0F, (1.0F - var3) * 50.0F / 20.0F),
            bar
         );
      }
   }

   private static final class Work {
      final int target;
      final Vec3 spot;
      final float yaw;
      int used;
      float weight;
      float weightO;
      boolean over;

      Work(int var1, Vec3 var2, float var3) {
         this.target = var1;
         this.spot = var2;
         this.yaw = var3;
      }

      float share(float var1) {
         return Mth.clamp((this.used + (this.over ? 0.0F : var1)) / 50.0F, 0.0F, 1.0F);
      }

      float shown(float var1) {
         float var2 = Mth.lerp(var1, this.weightO, this.weight);
         return var2 * var2 * (3.0F - 2.0F * var2);
      }
   }
}
