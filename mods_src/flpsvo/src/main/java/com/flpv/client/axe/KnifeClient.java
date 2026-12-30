package com.flpv.client.axe;

import com.flpv.client.render.LatheRenderer;
import com.flpv.item.FLPVKnifeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class KnifeClient {
   private static final ResourceLocation KNIFE = new ResourceLocation("flpv", "item/knife_3d");
   private static final ResourceLocation MACHETE = new ResourceLocation("flpv", "item/machete_3d");
   private static final float KNIFE_GRIP = 2.5F;
   private static final float MACHETE_GRIP = 3.6F;
   private static final float KNIFE_SIZE = 0.95F;
   private static final float MACHETE_SIZE = 0.85F;
   private static final float LENGTH = 0.4F;
   private static final float[][] LEFT_CUT = new float[][]{
      {0.0F, 0.4F, -0.38F, -0.7F, -0.42F, 0.7F, -0.58F, -0.74F, -0.5F, -0.1F, 0.0F},
      {0.07F, 0.58F, -0.24F, -0.62F, 0.3F, 0.8F, -0.42F, -0.9F, 0.24F, -0.2F, 0.0F},
      {0.16F, 0.06F, -0.34F, -0.8F, -0.62F, 0.4F, -0.66F, -0.74F, -0.3F, 0.5F, 0.0F},
      {0.21F, -0.02F, -0.4F, -0.74F, -0.78F, 0.28F, -0.52F, -0.58F, -0.34F, 0.7F, 0.0F},
      {0.4F, 0.4F, -0.38F, -0.7F, -0.42F, 0.7F, -0.58F, -0.74F, -0.5F, -0.1F, 0.0F}
   };
   private static final float[][] RIGHT_CUT = new float[][]{
      {0.0F, 0.4F, -0.38F, -0.7F, -0.42F, 0.7F, -0.58F, -0.74F, -0.5F, -0.1F, 0.0F},
      {0.08F, 0.12F, -0.32F, -0.66F, -0.78F, 0.52F, -0.32F, 0.1F, 0.1F, -0.98F, 0.0F},
      {0.17F, 0.42F, -0.36F, -0.8F, 0.3F, 0.56F, -0.76F, 0.88F, -0.1F, 0.36F, 0.0F},
      {0.22F, 0.52F, -0.38F, -0.72F, 0.52F, 0.5F, -0.66F, 0.78F, -0.14F, 0.5F, 0.0F},
      {0.4F, 0.4F, -0.38F, -0.7F, -0.42F, 0.7F, -0.58F, -0.74F, -0.5F, -0.1F, 0.0F}
   };
   private static final float[][] THRUST = new float[][]{
      {0.0F, 0.4F, -0.38F, -0.7F, -0.42F, 0.7F, -0.58F, -0.74F, -0.5F, -0.1F, 0.0F},
      {0.08F, 0.44F, -0.36F, -0.5F, -0.4F, 0.44F, -0.8F, -0.6F, -0.76F, -0.1F, 0.0F},
      {0.15F, 0.22F, -0.3F, -0.92F, -0.34F, 0.44F, -0.82F, -0.62F, -0.74F, -0.1F, 0.0F},
      {0.21F, 0.23F, -0.31F, -0.9F, -0.34F, 0.44F, -0.82F, -0.62F, -0.74F, -0.1F, 0.0F},
      {0.4F, 0.4F, -0.38F, -0.7F, -0.42F, 0.7F, -0.58F, -0.74F, -0.5F, -0.1F, 0.0F}
   };
   private static final float[][] CHOP = new float[][]{
      {0.0F, 0.42F, -0.44F, -0.72F, -0.36F, 0.78F, -0.5F, -0.78F, -0.42F, -0.16F, 0.0F},
      {0.09F, 0.46F, -0.16F, -0.62F, 0.16F, 0.94F, 0.28F, -0.4F, 0.3F, -0.86F, 0.0F},
      {0.18F, 0.16F, -0.4F, -0.8F, -0.48F, 0.3F, -0.82F, -0.5F, -0.86F, 0.05F, 0.0F},
      {0.23F, 0.12F, -0.47F, -0.76F, -0.54F, 0.12F, -0.82F, -0.5F, -0.84F, 0.2F, 0.0F},
      {0.4F, 0.42F, -0.44F, -0.72F, -0.36F, 0.78F, -0.5F, -0.78F, -0.42F, -0.16F, 0.0F}
   };
   private static final float[] RUNNING = new float[]{0.36F, -0.52F, -0.62F, -0.7F, 0.56F, -0.44F, -0.62F, -0.76F, 0.02F, 0.0F};
   private static final float[] TAKEN = new float[]{0.5F, -1.05F, -0.4F, -0.1F, 0.3F, -0.95F, -0.5F, -0.8F, -0.2F, 0.0F};
   private static int began = -100;
   private static int turn;
   private static float[][] way = LEFT_CUT;

   private KnifeClient() {
   }

   public static void registerModels(RegisterAdditional var0) {
      var0.register(KNIFE);
      var0.register(MACHETE);
   }

   static boolean holds(LivingEntity var0) {
      return var0 != null && var0.getMainHandItem().getItem() instanceof FLPVKnifeItem;
   }

   private static float time(LocalPlayer var0, float var1) {
      float var2 = (var0.tickCount - began + var1) / 20.0F;
      return !(var2 < 0.0F) && !(var2 >= 0.4F) ? var2 : -1.0F;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var0.phase == Phase.END && var1 != null && holds(var1)) {
         float var2 = time(var1, 0.0F);
         if (var1.swinging && var1.swingTime <= 0 && (!(var2 >= 0.0F) || !(var2 < 0.24F))) {
            began = var1.tickCount;
            turn++;
            way = machete(var1) ? (turn % 3 == 2 ? LEFT_CUT : CHOP) : (turn % 3 == 0 ? THRUST : (turn % 3 == 1 ? LEFT_CUT : RIGHT_CUT));
            var1.level()
               .playLocalSound(
                  var1.getX(),
                  var1.getEyeY(),
                  var1.getZ(),
                  SoundEvents.PLAYER_ATTACK_NODAMAGE,
                  SoundSource.PLAYERS,
                  0.35F,
                  (machete(var1) ? 0.85F : 1.15F) + 0.12F * var1.getRandom().nextFloat(),
                  false
               );
         }
      }
   }

   private static boolean machete(LivingEntity var0) {
      return var0.getMainHandItem().getItem() instanceof FLPVKnifeItem var1 && "machete".equals(var1.variant);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hand(RenderHandEvent var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var1 != null && var0.getHand() == InteractionHand.MAIN_HAND && holds(var1) && !var1.isPassenger() && !var1.isInvisible()) {
         var0.setCanceled(true);
         boolean var2 = machete(var1);
         float var3 = var0.getPartialTick();
         float var4 = var2 ? 3.6F : 2.5F;
         float var5 = var2 ? 0.85F : 0.95F;
         float var6 = time(var1, var3);
         TwoHands.Held var7 = TwoHands.now(var1, var3, var6 >= 0.0F ? way : (var2 ? CHOP : LEFT_CUT), 2, var6, RUNNING, TAKEN);
         PoseStack var8 = var0.getPoseStack();
         MultiBufferSource var9 = var0.getMultiBufferSource();
         int var10 = var0.getPackedLight();
         TwoHands.drawArm(var8, var9, var10, var1, TwoHands.arm(var7.hand(), true), true);
         var8.pushPose();
         var8.translate(var7.hand().x, var7.hand().y, var7.hand().z);
         var8.mulPose(var7.turn());
         var8.scale(var5, var5, var5);
         var8.translate(-0.5F, -var4 / 16.0F, -0.5F);
         LatheRenderer.draw(var2 ? MACHETE : KNIFE, Blocks.IRON_BLOCK.defaultBlockState(), var8, var9.getBuffer(Sheets.cutoutBlockSheet()), var10, OverlayTexture.NO_OVERLAY);
         var8.popPose();
      }
   }

   public static void testBlow(LocalPlayer var0, int var1) {
      began = var0.tickCount;
      way = new float[][][]{LEFT_CUT, RIGHT_CUT, THRUST, CHOP}[var1];
   }
}
