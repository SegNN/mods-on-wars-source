package com.flpv.client.axe;

import com.flpv.client.render.LatheRenderer;
import com.flpv.client.shovel.ShovelDigClient;
import com.flpv.item.FLPVAxeItem;
import com.flpv.item.FLPVPickaxeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class AxeClient {
   private static final ResourceLocation MODEL = new ResourceLocation("flpv", "item/lumber_axe_3d");
   private static final ResourceLocation PICK = new ResourceLocation("flpv", "item/pickaxe_3d");
   public static final float LENGTH = 0.62F;
   public static final float BITE = 0.22F;
   private static final float LOW = 1.8F;
   private static final float[][] BLOW = new float[][]{
      {0.0F, 0.13F, -0.56F, -0.82F, 0.42F, 0.74F, -0.3F, -0.55F, -0.05F, -1.0F, 7.6F},
      {0.1F, 0.2F, -0.36F, -0.74F, 0.5F, 0.8F, 0.1F, -0.5F, 0.15F, -1.0F, 9.2F},
      {0.16F, 0.25F, -0.27F, -0.7F, 0.52F, 0.78F, 0.3F, -0.45F, 0.3F, -1.0F, 9.2F},
      {0.22F, 0.06F, -0.5F, -0.74F, -0.04F, 0.52F, -0.82F, -0.62F, -0.62F, -0.3F, 6.2F},
      {0.25F, 0.07F, -0.48F, -0.73F, -0.06F, 0.5F, -0.84F, -0.62F, -0.62F, -0.3F, 6.2F},
      {0.32F, 0.06F, -0.5F, -0.74F, -0.05F, 0.51F, -0.83F, -0.62F, -0.62F, -0.3F, 6.2F},
      {0.41F, 0.08F, -0.5F, -0.68F, 0.1F, 0.58F, -0.76F, -0.6F, -0.45F, -0.55F, 6.6F},
      {0.62F, 0.13F, -0.56F, -0.82F, 0.42F, 0.74F, -0.3F, -0.55F, -0.05F, -1.0F, 7.6F}
   };
   private static final float[] RUNNING = new float[]{0.02F, -0.62F, -0.72F, 0.8F, 0.42F, -0.42F, -0.35F, -0.45F, -0.8F, 7.0F};
   private static final float[] TAKEN = new float[]{0.34F, -1.15F, -0.55F, 0.95F, 0.25F, 0.15F, -0.1F, -0.9F, -0.4F, 7.6F};
   private static final Map<Player, Integer> STARTED = new WeakHashMap<>();
   private static final float[][] ARM = new float[][]{
      {0.0F, -40.0F, -12.0F, 0.0F, 0.0F},
      {0.07F, -120.0F, -8.0F, 8.0F, 1.0F},
      {0.16F, -168.0F, 6.0F, 14.0F, 1.0F},
      {0.22F, -58.0F, -26.0F, 0.0F, 1.0F},
      {0.32F, -56.0F, -26.0F, 0.0F, 1.0F},
      {0.42F, -70.0F, -20.0F, 0.0F, 1.0F},
      {0.62F, -40.0F, -12.0F, 0.0F, 0.0F}
   };
   private static final float LEAN = 40.0F;
   private static final float SHOVEL_LEAN = 55.0F;

   private AxeClient() {
   }

   public static void registerModels(RegisterAdditional var0) {
      var0.register(MODEL);
      var0.register(PICK);
   }

   private static boolean holds(LivingEntity var0) {
      return var0 != null && var0.getMainHandItem().getItem() instanceof FLPVAxeItem;
   }

   private static ResourceLocation model(LivingEntity var0) {
      return holds(var0) ? MODEL : (var0 != null && var0.getMainHandItem().getItem() instanceof FLPVPickaxeItem ? PICK : null);
   }

   private static boolean tool(Player var0) {
      return model(var0) != null || ShovelDigClient.holdsShovel(var0);
   }

   public static float time(Player var0, float var1) {
      Integer var2 = STARTED.get(var0);
      if (var2 != null && tool(var0)) {
         float var3 = (var0.tickCount - var2 + var1) / 20.0F;
         return !(var3 < 0.0F) && !(var3 >= 0.62F) ? var3 : -1.0F;
      } else {
         return -1.0F;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            TwoHands.tick(var1.player, tool(var1.player) || KnifeClient.holds(var1.player));

            for (AbstractClientPlayer var3 : var1.level.players()) {
               if (tool(var3) && !ShovelDigClient.digging(var3)) {
                  float var4 = time(var3, 0.0F);
                  if (var3.swinging && var3.swingTime <= 0 && (var4 < 0.0F || var4 > 0.38F)) {
                     STARTED.put(var3, var3.tickCount);
                     var3.level()
                        .playLocalSound(
                           var3.getX(),
                           var3.getEyeY(),
                           var3.getZ(),
                           SoundEvents.PLAYER_ATTACK_NODAMAGE,
                           SoundSource.PLAYERS,
                           0.5F,
                           0.62F + 0.1F * var3.getRandom().nextFloat(),
                           false
                        );
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void trunk(RightClickBlock var0) {
      if (var0.getLevel().isClientSide
         && var0.getHand() == InteractionHand.MAIN_HAND
         && holds(var0.getEntity())
         && var0.getLevel().getBlockState(var0.getPos()).is(BlockTags.LOGS)) {
         var0.setCancellationResult(InteractionResult.SUCCESS);
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hand(RenderHandEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      LocalPlayer var2 = var1.player;
      ResourceLocation var3 = model(var2);
      if (var3 != null && !var2.isPassenger()) {
         var0.setCanceled(true);
         if (var0.getHand() == InteractionHand.MAIN_HAND) {
            float var4 = var0.getPartialTick();
            TwoHands.Held var5 = TwoHands.now(var2, var4, BLOW, 3, time(var2, var4), RUNNING, TAKEN);
            PoseStack var6 = var0.getPoseStack();
            MultiBufferSource var7 = var0.getMultiBufferSource();
            int var8 = var0.getPackedLight();
            TwoHands.drawArm(var6, var7, var8, var2, TwoHands.arm(TwoHands.upper(var5, 1.8F), true), true);
            TwoHands.drawArm(var6, var7, var8, var2, TwoHands.arm(var5.hand(), false), false);
            var6.pushPose();
            var6.translate(var5.hand().x, var5.hand().y, var5.hand().z);
            var6.mulPose(var5.turn());
            var6.translate(-0.5F, -0.1125F, -0.5F);
            LatheRenderer.draw(var3, Blocks.SPRUCE_PLANKS.defaultBlockState(), var6, var7.getBuffer(Sheets.cutoutBlockSheet()), var8, OverlayTexture.NO_OVERLAY);
            var6.popPose();
         }
      }
   }

   public static float striking(Player var0) {
      float var1 = time(var0, Minecraft.getInstance().getFrameTime());
      if (var1 < 0.0F) {
         return 0.0F;
      } else {
         int var2 = 1;

         while (var2 < ARM.length - 1 && ARM[var2][0] < var1) {
            var2++;
         }

         return Mth.lerp(Mth.clamp((var1 - ARM[var2 - 1][0]) / (ARM[var2][0] - ARM[var2 - 1][0]), 0.0F, 1.0F), ARM[var2 - 1][4], ARM[var2][4]);
      }
   }

   public static void pose(LivingEntity var0, PlayerModel<?> var1) {
      if (var0 instanceof Player var2 && tool(var2) && !var2.isPassenger()) {
         float var3 = time(var2, Minecraft.getInstance().getFrameTime());
         if (!(var3 < 0.0F)) {
            int var4 = 1;

            while (var4 < ARM.length - 1 && ARM[var4][0] < var3) {
               var4++;
            }

            float[] var5 = ARM[var4 - 1];
            float[] var6 = ARM[var4];
            float var7 = Mth.clamp((var3 - var5[0]) / (var6[0] - var5[0]), 0.0F, 1.0F);
            float var8 = Mth.lerp(var7, var5[4], var6[4]);
            float var9 = var1.head.xRot * 0.55F * var8;
            ModelPart var10 = var1.rightArm;
            ModelPart var11 = var1.leftArm;
            var10.xRot = Mth.lerp(var8, var10.xRot, Mth.lerp(var7, var5[1], var6[1]) * (float) (Math.PI / 180.0) + var9);
            var10.yRot = Mth.lerp(var8, var10.yRot, Mth.lerp(var7, var5[2], var6[2]) * (float) (Math.PI / 180.0));
            var10.zRot = Mth.lerp(var8, var10.zRot, Mth.lerp(var7, var5[3], var6[3]) * (float) (Math.PI / 180.0));
            Quaternionf var12 = new Quaternionf().rotationZYX(var10.zRot, var10.yRot, var10.xRot);
            float var13 = (model(var2) != null ? 40.0F : 55.0F) * (float) (Math.PI / 180.0);
            Vector3f var14 = var12.transform(new Vector3f(-1.0F, 10.0F, 0.0F))
               .add(var10.x, var10.y, var10.z)
               .add(var12.transform(new Vector3f(0.0F, Mth.sin(var13), -Mth.cos(var13))).mul(-4.5F))
               .sub(var11.x, var11.y, var11.z)
               .normalize();
            var11.xRot = Mth.lerp(var8, var11.xRot, -((float)Math.acos(Mth.clamp(var14.y, -1.0F, 1.0F))));
            var11.yRot = Mth.lerp(var8, var11.yRot, (float)Mth.atan2(-var14.x, -var14.z));
            var11.zRot = Mth.lerp(var8, var11.zRot, 0.0F);
            var1.rightSleeve.copyFrom(var10);
            var1.leftSleeve.copyFrom(var11);
         }
      }
   }
}
