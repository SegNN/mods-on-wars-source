package com.flpv.client.couple;

import com.flpv.FLPV;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.look.ClientLook;
import com.flpv.client.view.FpBody;
import com.flpv.couple.CarryLink;
import com.flpv.couple.CarryPose;
import com.flpv.couple.FLPVCarry;
import com.flpv.couple.RingPose;
import com.flpv.look.LookData;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class CarryClient {
   private static final float JUMP = 0.39F;
   private static final float ASIDE = 20.0F;
   private static final double SNEAK = 2.1333333333333333;
   private static final Map<Integer, CarryClient.Run> RUNS = new HashMap<>();
   private static final Map<Integer, CarryClient.Act> ACTS = new HashMap<>();
   private static boolean off;
   private static long lastFrame;
   private static final SoundEvent CLOTH = SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "cloth4"));

   private CarryClient() {
   }

   private static float since(long var0) {
      return (float)(System.nanoTime() - var0) / 1.0E9F;
   }

   private static Entity entity(int var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.level == null ? null : var1.level.getEntity(var0);
   }

   static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 3:
            int var8 = var1.readVarInt();
            int var9 = var1.readVarInt();
            int var10 = var1.readVarInt();
            Vec3 var11 = new Vec3(var1.readFloat(), var1.readFloat(), var1.readFloat());
            lift(var8, var9, var10, var11, var1.readFloat(), var1.readFloat());
            break;
         case 4:
            down(var1.readVarInt(), var1.readVarInt());
            break;
         case 5:
            int var7 = var1.readVarInt();
            int var3 = var1.readVarInt();
            byte var4 = var1.readByte();
            Vec3 var5 = new Vec3(var1.readDouble(), var1.readDouble(), var1.readDouble());
            Vec3 var6 = new Vec3(var1.readDouble(), var1.readDouble(), var1.readDouble());
            if (var4 == 2) {
               HeartFx.burst(Minecraft.getInstance().level, var5.add(var6).scale(0.5).add(0.0, 1.95, 0.0), 3);
            } else {
               act(var7, var3, var4, var5, var6);
            }
            break;
         case 6:
            CarryClient.Act var2 = ACTS.get(var1.readVarInt());
            if (var2 == null || var2.broken != 0L) {
               return;
            }

            var2.at = var2.seconds();
            var2.broken = System.nanoTime();
      }
   }

   private static void lift(int var0, int var1, int var2, Vec3 var3, float var4, float var5) {
      BodyScenes.register();
      forget(RUNS.get(var0));
      forget(RUNS.get(var1));
      CarryLink.put(var1, var0);
      CarryClient.Run var6 = new CarryClient.Run(var0, var1, var3, var4, Mth.clamp(var5, 0.2F, 1.0F), System.nanoTime() - var2 * 1000000L);
      RUNS.put(var0, var6);
      RUNS.put(var1, var6);
      if (var2 < 600) {
         cloth(entity(var0), 0.34F, 0.94F);
      }
   }

   private static void down(int var0, int var1) {
      CarryLink.remove(var1);
      CarryClient.Run var2 = RUNS.get(var1);
      if (var2 != null && var2.man == var0 && var2.ended == 0L) {
         var2.high = var2.k();
         var2.ended = System.nanoTime();
         cloth(entity(var0), 0.28F, 1.08F);
      }
   }

   private static void act(int var0, int var1, int var2, Vec3 var3, Vec3 var4) {
      BodyScenes.register();
      CarryClient.Act var5 = ACTS.get(var0);
      CarryClient.Act var6 = new CarryClient.Act(var0, var1, var2, var3, var4);
      var6.knelt = var2 == 4 && var5 != null && var5.kind == 3 && var5.broken == 0L;
      forget(var5);
      ACTS.put(var0, var6);
      if (var2 != 3) {
         forget(ACTS.get(var1));
         ACTS.put(var1, var6);
      }
   }

   static int ringScene(Entity var0) {
      CarryClient.Act var1 = !off && !ACTS.isEmpty() ? ACTS.get(var0.getId()) : null;
      return var1 != null && var1.rings() && var1.broken == 0L ? var1.kind : -1;
   }

   static float ringTime(Entity var0) {
      CarryClient.Act var1 = ACTS.get(var0.getId());
      return var1 == null ? 0.0F : var1.seconds();
   }

   static boolean ringFirst(Entity var0) {
      CarryClient.Act var1 = ACTS.get(var0.getId());
      return var1 != null && var1.a == var0.getId();
   }

   static boolean ringOther(Entity var0) {
      CarryClient.Act var1 = ACTS.get(var0.getId());
      Entity var2 = var1 == null ? null : entity(var1.a == var0.getId() ? var1.b : var1.a);
      return var2 != null && CoupleClient.woman(var2.getUUID());
   }

   private static void forget(CarryClient.Run var0) {
      if (var0 != null) {
         RUNS.remove(var0.man, var0);
         RUNS.remove(var0.woman, var0);
         CarryLink.remove(var0.woman);
      }
   }

   private static void forget(CarryClient.Act var0) {
      if (var0 != null) {
         ACTS.remove(var0.a, var0);
         ACTS.remove(var0.b, var0);
      }
   }

   static void clear() {
      RUNS.clear();
      ACTS.clear();
      CarryLink.clear();
   }

   private static CarryClient.Run mine() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      CarryClient.Run var1 = var0 != null && !RUNS.isEmpty() ? RUNS.get(var0.getId()) : null;
      return var1 != null && var1.ended == 0L ? var1 : null;
   }

   public static boolean busy() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 != null && (mine() != null || !ACTS.isEmpty() && ACTS.containsKey(var0.getId()));
   }

   public static boolean carried(Entity var0) {
      CarryClient.Run var1 = !RUNS.isEmpty() && !off && var0 != null ? RUNS.get(var0.getId()) : null;
      return var1 != null && var1.woman == var0.getId();
   }

   public static boolean inMyArms(Entity var0) {
      CarryClient.Run var1 = mine();
      return var1 != null && var0 != null && var1.woman == var0.getId();
   }

   public static Player partner() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      if (var0 != null && mine() != null) {
         if (var0.getVehicle() instanceof Player var3) {
            return var3;
         } else {
            return var0.getFirstPassenger() instanceof Player var1 && inMyArms(var1) ? var1 : null;
         }
      } else {
         return null;
      }
   }

   public static boolean faces(Entity var0) {
      return var0 != null && (!ACTS.isEmpty() && ACTS.containsKey(var0.getId()) || !RUNS.isEmpty() && RUNS.containsKey(var0.getId()) && !carried(var0));
   }

   public static boolean leads(int var0) {
      CarryClient.Run var1 = !RUNS.isEmpty() && !off ? RUNS.get(var0) : null;
      return var1 != null && var1.man == var0;
   }

   public static boolean posing(Entity var0) {
      if (!off && var0 != null && (!RUNS.isEmpty() || !ACTS.isEmpty())) {
         if (ACTS.containsKey(var0.getId())) {
            return true;
         } else {
            CarryClient.Run var1 = RUNS.get(var0.getId());
            return var1 != null && (var1.woman == var0.getId() ? entity(var1.man) != null : FpBody.drawing());
         }
      } else {
         return false;
      }
   }

   public static float tall(AbstractClientPlayer var0) {
      if (!(var0.getVehicle() instanceof Player)) {
         return ClientLook.renderScale(var0);
      } else {
         LookData var1 = ClientLook.lookFor(var0.getUUID());
         return var1 == null ? 1.0F : var1.scale();
      }
   }

   private static double size(Entity var0) {
      return var0 instanceof AbstractClientPlayer var1 ? tall(var1) : 1.0;
   }

   private static double shoulder(Entity var0) {
      return var0 instanceof AbstractClientPlayer var1 && "slim".equals(var1.getModelName()) ? 5.5 : 6.0;
   }

   private static boolean eyes(Entity var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var0 != null && var0 == var1.player && var1.getCameraEntity() == var0 && var1.options.getCameraType().isFirstPerson();
   }

   private static Vec3 place(Entity var0, float var1) {
      return new Vec3(
         Mth.lerp(var1, var0.xOld, var0.getX()),
         Mth.lerp(var1, var0.yOld, var0.getY()),
         Mth.lerp(var1, var0.zOld, var0.getZ())
      );
   }

   private static float yaw(Entity var0, float var1) {
      return var0 instanceof LivingEntity var2 ? Mth.rotLerp(var1, var2.yBodyRotO, var2.yBodyRot) : var0.getYRot();
   }

   private static double[] pixels(Vec3 var0, double var1) {
      double var3 = Math.toRadians(var1);
      double var5 = 0.05859375;
      return new double[]{
         (var0.x * Math.cos(var3) + var0.z * Math.sin(var3)) / var5,
         -var0.y / var5,
         (var0.x * Math.sin(var3) - var0.z * Math.cos(var3)) / var5
      };
   }

   private static Vec3 blocks(double[] var0, double var1) {
      double var3 = Math.toRadians(var1);
      double var5 = 0.05859375;
      return new Vec3(
         (var0[0] * Math.cos(var3) + var0[2] * Math.sin(var3)) * var5, (24.0 - var0[1]) * var5, (var0[0] * Math.sin(var3) - var0[2] * Math.cos(var3)) * var5
      );
   }

   private static double radians(double var0) {
      return Math.toRadians(Mth.wrapDegrees(var0));
   }

   public static double[] numbers(Entity var0, float var1) {
      if (!off && (!RUNS.isEmpty() || !ACTS.isEmpty())) {
         try {
            CarryClient.Act var2 = ACTS.get(var0.getId());
            if (var2 != null) {
               return together(var2, var0, var1);
            } else {
               CarryClient.Run var3 = RUNS.get(var0.getId());
               return var3 == null ? null : (var3.woman == var0.getId() ? carried(var3, var0, var1) : (FpBody.drawing() ? carrier(var3, var0, var1) : null));
            }
         } catch (RuntimeException var4) {
            off = true;
            FLPV.LOGGER.warn("FrontPunch: the poses of a couple are switched off", var4);
            return null;
         }
      } else {
         return null;
      }
   }

   private static CarryPose.Arms arms(CarryClient.Run var0, Entity var1, Entity var2, float var3, double var4) {
      Vec3 var6 = var0.from;
      float var7 = var0.yaw;
      if (var0.ended != 0L && var2 != null) {
         var6 = place(var2, var3).subtract(place(var1, var3));
         var7 = yaw(var2, var3);
      }

      return CarryPose.arms(
         var0.k(),
         pixels(var6, var4),
         radians(var7 - var4),
         System.nanoTime() / 1000000L % 1000000L / 1000.0,
         step(var1, var3),
         pace(var1, var3),
         size(var1),
         size(var2)
      );
   }

   private static double step(Entity var0, float var1) {
      return var0 instanceof LivingEntity var2 ? var2.walkAnimation.position(var1) * 0.6662 : 0.0;
   }

   private static double pace(Entity var0, float var1) {
      return var0 instanceof LivingEntity var2 ? Math.min(1.0F, var2.walkAnimation.speed(var1)) : 0.0;
   }

   private static double[] carried(CarryClient.Run var0, Entity var1, float var2) {
      Entity var3 = entity(var0.man);
      if (var3 == null) {
         return null;
      } else {
         boolean var4 = eyes(var3);
         double var5 = var0.k();
         double var7 = var4 ? var3.getViewYRot(var2) : yaw(var3, var2);
         CarryPose.Arms var9 = arms(var0, var3, var1, var2, var7);
         if (var4) {
            CarryPose.shift(var9.her, CarryPose.VIEW, CarryPose.ease(var5));
         }

         double[] var10 = CarryPose.numbers(var9.her, var7, pixels(place(var1, var2).subtract(place(var3, var2)), var7), shoulder(var1), size(var1));
         looks(var10, var1, var2, 1.0 - CarryPose.ease(var5 / 0.5));
         return var10;
      }
   }

   private static double[] carrier(CarryClient.Run var0, Entity var1, float var2) {
      double var3 = var1.getViewYRot(var2);
      CarryPose.Arms var5 = arms(var0, var1, entity(var0.woman), var2, var3);
      return CarryPose.numbers(
         CarryPose.own(var5, CarryPose.ease(var0.k()), step(var1, var2), pace(var1, var2)), var3, own(var1, FpBody.behind(), var3), shoulder(var1), size(var1)
      );
   }

   private static double[] together(CarryClient.Act var0, Entity var1, float var2) {
      float var3 = var0.seconds();
      if (!(var3 < 0.0F) && !(var3 >= var0.length())) {
         Entity var4 = entity(var0.a);
         Entity var5 = entity(var0.b);
         float var6 = !(var3 < 1.0F) && var4 != null ? yaw(var4, var2) : var0.ya;
         float var7 = !(var3 < 1.0F) && var5 != null ? yaw(var5, var2) : var0.yb;
         CarryPose.Pair var8 = var0.rings()
            ? RingPose.pair(
               var0.kind == 4,
               var3,
               var0.knelt,
               var0.fade(),
               var0.apart,
               radians(var6 - var0.yaw),
               radians(var7 - var0.yaw - 180.0),
               (var0.mid.y - var0.pa.y) / 0.05859375,
               (var0.mid.y - var0.pb.y) / 0.05859375,
               size(var4),
               size(var5)
            )
            : CarryPose.pair(
               var0.kiss,
               var3,
               var0.apart,
               radians(var6 - var0.yaw),
               radians(var7 - var0.yaw - 180.0),
               (var0.mid.y - var0.pa.y) / 0.05859375,
               (var0.mid.y - var0.pb.y) / 0.05859375,
               size(var4),
               size(var5)
            );
         Vec3 var9 = var0.mid;
         boolean var10 = eyes(var4);
         if (var10 || eyes(var5)) {
            CarryPose.eyes(var8, var10, var0.kiss, var0.apart);
            var9 = var9.add(place(var10 ? var4 : var5, var2)).subtract(var10 ? var0.pa : var0.pb);
         }

         Vec3 var11 = place(var1, var2).subtract(var9);
         double[] var12 = CarryPose.numbers(
            var1.getId() == var0.a ? var8.a : var8.b,
            var0.yaw,
            own(var1, FpBody.drawing() ? var11.add(FpBody.behind()) : var11, var0.yaw),
            shoulder(var1),
            size(var1)
         );
         double var13 = var0.knelt && var1.getId() == var0.a ? 1.0 : var3;
         looks(var12, var1, var2, 1.0 - CarryPose.ease(Math.min(var13, (double)(var0.length() - var3)) / 0.3) * (var0.rings() ? var0.fade() : 1.0));
         return var12;
      } else {
         return null;
      }
   }

   private static double[] own(Entity var0, Vec3 var1, double var2) {
      double[] var4 = pixels(var1, var2);
      if (var0.isCrouching()) {
         var4[1] += 2.1333333333333333;
      }

      return var4;
   }

   private static void looks(double[] var0, Entity var1, float var2, double var3) {
      if (!(var3 <= 0.0) && var1 instanceof LivingEntity var5) {
         var0[7] += (Math.toRadians(var5.getViewXRot(var2)) - var0[7]) * var3;
         var0[8] += (Math.toRadians(Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(var2, var5.yHeadRotO, var5.yHeadRot) - var0[0]), -75.0, 75.0)) - var0[8]) * var3;
      }
   }

   public static double[] lead(Player var0, float var1) {
      if (!leads(var0.getId())) {
         return null;
      } else {
         CarryClient.Run var2 = RUNS.get(var0.getId());
         CarryPose.Arms var3 = arms(var2, var0, entity(var2.woman), var1, yaw(var0, var1));
         return new double[]{
            1.0,
            var3.left[0],
            var3.left[1],
            var3.left[2],
            var3.leftOn,
            3.9,
            5.4,
            4.2,
            0.0,
            var3.right[0],
            var3.right[1],
            var3.right[2],
            var3.rightOn,
            -3.9,
            5.4,
            4.2
         };
      }
   }

   public static Vec3 eye(Entity var0, float var1) {
      CarryClient.Act var2 = !ACTS.isEmpty() && !off && var0 != null ? ACTS.get(var0.getId()) : null;
      double var3 = var2 != null && var2.a == var0.getId() ? RingPose.lower(var2.knee()) : 0.0;
      if (var3 > 0.05) {
         return var0.getEyePosition(var1).add(0.0, -var3 * 0.05859375 * size(var0), 0.0);
      } else if (!carried(var0)) {
         return null;
      } else {
         CarryClient.Run var5 = RUNS.get(var0.getId());
         Entity var6 = entity(var5.man);
         float var7 = var5.k();
         if (var6 != null && (var5.ended == 0L || !(var7 <= 0.0F))) {
            double var8 = yaw(var6, var1);
            CarryPose.Arms var10 = arms(var5, var6, var0, var1, var8);
            Vec3 var11 = place(var6, var1)
               .add(blocks(CarryPose.out(var10.her, var10.her.head(0.0, -3.65, -2.5 * CarryPose.ease(var7 / 0.5)), size(var0)), var8));
            Vec3 var12 = var6.getEyePosition(var1);
            Vec3 var13 = var11.subtract(var12);
            double var14 = var13.length();
            if (var14 < 0.001) {
               return var11;
            } else {
               var13 = var13.scale(1.0 / var14);
               BlockHitResult var16 = var0.level().clip(new ClipContext(var12, var11.add(var13.scale(0.15)), Block.VISUAL, Fluid.NONE, var0));
               return var16.getType() == Type.MISS ? var11 : var12.add(var13.scale(Math.max(0.0, var16.getLocation().distanceTo(var12) - 0.15)));
            }
         } else {
            return null;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void input(MovementInputUpdateEvent var0) {
      CarryClient.Run var1 = mine();
      if (var1 != null) {
         Input var2 = var0.getInput();
         if (var2.shiftKeyDown) {
            var2.shiftKeyDown = false;
            if (var1.asked == 0L || since(var1.asked) > 1.0F) {
               var1.asked = System.nanoTime();
               AppsClient.send("couple", 1);
            }
         }

         if (var1.man == var0.getEntity().getId()) {
            float var3 = var1.speed / Math.max(1.0F, Mth.sqrt(var2.leftImpulse * var2.leftImpulse + var2.forwardImpulse * var2.forwardImpulse));
            var2.leftImpulse *= var3;
            var2.forwardImpulse *= var3;
            if (var0.getEntity().isSprinting()) {
               var0.getEntity().setSprinting(false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void jump(LivingJumpEvent var0) {
      if (!RUNS.isEmpty() && var0.getEntity() == Minecraft.getInstance().player && leads(var0.getEntity().getId())) {
         Vec3 var1 = var0.getEntity().getDeltaMovement();
         var0.getEntity().setDeltaMovement(var1.x, Math.min(var1.y, 0.39F), var1.z);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void keys(InteractionKeyMappingTriggered var0) {
      CarryClient.Run var1 = mine();
      if (var1 != null) {
         var0.setCanceled(true);
         var0.setSwingHand(false);
         Minecraft var2 = Minecraft.getInstance();
         if (var0.isUseItem() && var0.getHand() == InteractionHand.MAIN_HAND && var1.man == var2.player.getId() && var2.gameMode != null) {
            Vec3 var3 = var2.player.getEyePosition(1.0F);
            BlockHitResult var4 = var2.level
               .clip(
                  new ClipContext(
                     var3, var3.add(var2.player.getViewVector(1.0F).scale(var2.gameMode.getPickRange())), Block.OUTLINE, Fluid.NONE, var2.player
                  )
               );
            if (var4.getType() == Type.BLOCK && FLPVCarry.opens(var2.level.getBlockState(var4.getBlockPos()))) {
               var2.gameMode.useItemOn(var2.player, InteractionHand.MAIN_HAND, var4);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void wheel(MouseScrollingEvent var0) {
      if (Minecraft.getInstance().screen == null && mine() != null) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void overlay(Pre var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var1 != null && var1.getVehicle() instanceof Player && var0.getOverlay().id().equals(VanillaGuiOverlay.MOUNT_HEALTH.id())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      if (var0.phase == Phase.START && (!RUNS.isEmpty() || !ACTS.isEmpty())) {
         Minecraft var1 = Minecraft.getInstance();
         LocalPlayer var2 = var1.player;
         if (var2 != null && !var1.isPaused()) {
            float var3 = Math.min(0.1F, since(lastFrame));
            lastFrame = System.nanoTime();
            CarryClient.Run var4 = mine();
            Entity var5 = var4 != null && var4.woman == var2.getId() ? entity(var4.man) : null;
            if (var5 != null) {
               float var6 = yaw(var5, var0.renderTickTime);
               float var7 = Float.isNaN(var4.turned) ? 0.0F : Mth.wrapDegrees(var6 - var4.turned);
               var4.turned = var6;
               if (var7 != 0.0F && Math.abs(var7) < 90.0F) {
                  var2.turn(var7 / 0.15, 0.0);
               }
            }

            CarryClient.Act var11 = ACTS.isEmpty() ? null : ACTS.get(var2.getId());
            if (var11 != null && var11.broken == 0L && !var11.over() && eyes(var2)) {
               float var12 = Mth.wrapDegrees((float)var11.yaw + (var11.a == var2.getId() ? 0.0F : 180.0F) - var2.getYRot());
               float var8 = aim(var11, var11.a == var2.getId(), var11.seconds());
               if (!Float.isNaN(var8)) {
                  double var9 = 1.0 - Math.exp(-9.0 * var3);
                  var2.turn(var12 * var9 / 0.15, (var8 - var2.getXRot()) * var9 / 0.15);
               } else if (Math.abs(var12) > 45.0F) {
                  var2.turn((var12 - Math.signum(var12) * 45.0F) / 0.15, 0.0);
               }
            }
         }
      }
   }

   private static float aim(CarryClient.Act var0, boolean var1, float var2) {
      if (!var0.rings()) {
         return var2 < 0.7F ? 4.0F : Float.NaN;
      } else if (var0.kind == 3) {
         return var2 < 0.8F ? 12.0F : Float.NaN;
      } else if (var2 < 0.7F) {
         return var1 ? 24.0F : 44.0F;
      } else if (var2 > 2.3F && var2 < 3.0F) {
         return 42.0F;
      } else {
         return var2 > 4.1 && var2 < 4.699999999999999 ? 4.0F : Float.NaN;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && (!RUNS.isEmpty() || !ACTS.isEmpty())) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            for (CarryClient.Run var3 : new HashSet<>(RUNS.values())) {
               Entity var4 = entity(var3.man);
               Entity var5 = entity(var3.woman);
               var3.apart = var3.ended != 0L || var4 != null && var5 != null && var5.getVehicle() == var4 ? 0 : var3.apart + 1;
               if ((var3.ended == 0L || !(var3.k() <= 0.0F)) && var3.apart <= 60) {
                  if (var3.ended == 0L && var4 instanceof LivingEntity var6) {
                     float var7 = Mth.wrapDegrees(var6.yBodyRot - var6.yHeadRot);
                     if (Math.abs(var7) > 20.0F) {
                        var6.yBodyRot = var6.yHeadRot + Math.signum(var7) * 20.0F;
                     }
                  }
               } else {
                  forget(var3);
               }
            }

            for (CarryClient.Act var9 : new HashSet<>(ACTS.values())) {
               float var10 = var9.seconds();
               if (var9.over()) {
                  forget(var9);
               } else if (var9.kind == 3 && entity(var9.a) == null) {
                  forget(var9);
               } else if (var9.broken == 0L) {
                  if (var9.rings()) {
                     rings(var1, var9, var10);
                  } else {
                     if (cue(var9, 1, var10 >= 0.24F)) {
                        cloth(entity(var9.a), 0.24F, 1.0F);
                     }

                     if (cue(var9, 2, var10 >= (var9.kiss ? 0.5 : 0.75))) {
                        HeartFx.burst(var1.level, var9.mid.add(0.0, var9.kiss ? 1.72 : 1.95, 0.0), var9.kiss ? 3 : 2);
                     }

                     if (cue(var9, 4, var10 >= var9.length() - 0.4F)) {
                        cloth(entity(var9.a), 0.18F, 1.1F);
                     }
                  }
               }
            }
         } else {
            clear();
         }
      }
   }

   private static void rings(Minecraft var0, CarryClient.Act var1, float var2) {
      Vec3 var3 = var1.mid.add(0.0, 1.95, 0.0);
      if (cue(var1, 1, var2 >= 0.12F)) {
         cloth(entity(var1.a), 0.26F, 0.95F);
      }

      if (var1.kind == 3) {
         if (cue(var1, 2, var2 >= 1.0F)) {
            bell(entity(var1.a), 0.16F, 1.5F);
         }
      } else {
         if (cue(var1, 2, var2 >= 1.5)) {
            bell(entity(var1.b), 0.24F, 1.2F);
            HeartFx.burst(var0.level, var3, 2);
         }

         if (cue(var1, 4, var2 >= 1.75)) {
            cloth(entity(var1.a), 0.22F, 1.02F);
         }

         if (cue(var1, 8, var2 >= 3.45)) {
            bell(entity(var1.a), 0.24F, 1.35F);
         }

         if (cue(var1, 16, var2 >= 4.85)) {
            HeartFx.burst(var0.level, var3, 3);
         }

         if (cue(var1, 32, var2 >= var1.length() - 0.4F)) {
            cloth(entity(var1.a), 0.18F, 1.1F);
         }
      }
   }

   private static void bell(Entity var0, float var1, float var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var0 != null && var3.level != null && var3.player != null && !(var3.player.distanceToSqr(var0) > 256.0)) {
         var3.level.playLocalSound(var0.getX(), var0.getY() + 1.1, var0.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, var1, var2, false);
      }
   }

   private static boolean cue(CarryClient.Act var0, int var1, boolean var2) {
      if (var2 && (var0.cues & var1) == 0) {
         var0.cues |= var1;
         return true;
      } else {
         return false;
      }
   }

   private static void cloth(Entity var0, float var1, float var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var0 != null && var3.level != null && var3.player != null && !(var3.player.distanceToSqr(var0) > 576.0)) {
         var3.level
            .playLocalSound(
               var0.getX(),
               var0.getY() + 1.1,
               var0.getZ(),
               CLOTH,
               SoundSource.PLAYERS,
               var1,
               var2 * (0.97F + 0.06F * var3.level.random.nextFloat()),
               false
            );
      }
   }

   @SubscribeEvent
   public static void left(LoggingOut var0) {
      clear();
      CoupleClient.clear();
      off = false;
   }

   public static String testState(Entity var0) {
      if (var0 == null) {
         return "";
      } else {
         CarryClient.Act var1 = ACTS.get(var0.getId());
         CarryClient.Run var2 = RUNS.get(var0.getId());
         String var3 = var1 != null
            ? (var1.kind == 4 ? "wed " : (var1.kind == 3 ? "propose " : (var1.kiss ? "kiss " : "hug "))) + String.format(Locale.ROOT, "%.2f", var1.seconds())
            : (
               var2 != null
                  ? (var2.ended != 0L ? "down " : (var2.man == var0.getId() ? "carries " : "carried ")) + String.format(Locale.ROOT, "%.2f", var2.k())
                  : ""
            );
         return off ? var3 + " off" : var3;
      }
   }

   private static final class Act {
      final int a;
      final int b;
      final int kind;
      final boolean kiss;
      boolean knelt;
      final Vec3 pa;
      final Vec3 pb;
      final Vec3 mid;
      final double yaw;
      final double apart;
      final float ya;
      final float yb;
      final long began = System.nanoTime();
      long broken;
      float at;
      int cues;

      Act(int var1, int var2, int var3, Vec3 var4, Vec3 var5) {
         this.a = var1;
         this.b = var2;
         this.kind = var3;
         this.kiss = var3 == 1;
         this.pa = var4;
         this.pb = var5;
         this.mid = var4.add(var5).scale(0.5);
         Vec3 var6 = var5.subtract(var4);
         Entity var7 = CarryClient.entity(var1);
         this.yaw = var6.horizontalDistanceSqr() > 1.0E-4 ? Math.toDegrees(Math.atan2(-var6.x, var6.z)) : (var7 == null ? 0.0 : var7.getYRot());
         this.apart = Math.max(3.0, var6.horizontalDistance() / 2.0 / 0.05859375);
         this.ya = var7 == null ? (float)this.yaw : CarryClient.yaw(var7, 1.0F);
         Entity var8 = CarryClient.entity(var2);
         this.yb = var8 == null ? (float)this.yaw + 180.0F : CarryClient.yaw(var8, 1.0F);
      }

      float length() {
         return this.rings() ? (this.kind == 4 ? 6.6F : 3600.0F) : (this.kiss ? 1.5F : 2.5F);
      }

      boolean rings() {
         return this.kind == 3 || this.kind == 4;
      }

      float fade() {
         return this.broken == 0L ? 1.0F : Math.max(0.0F, 1.0F - CarryClient.since(this.broken) / 0.45F);
      }

      double knee() {
         return this.rings() ? RingPose.knee(this.kind == 4, this.seconds(), this.knelt) * this.fade() : 0.0;
      }

      float seconds() {
         if (this.broken == 0L) {
            return CarryClient.since(this.began);
         } else if (this.rings()) {
            return this.at;
         } else {
            return this.at < (this.kiss ? 0.5F : 0.66F)
               ? this.at - CarryClient.since(this.broken)
               : Math.max(this.at, this.length() - 0.52F) + CarryClient.since(this.broken);
         }
      }

      boolean over() {
         float var1 = this.seconds();
         return var1 < 0.0F || var1 >= this.length() || this.rings() && this.fade() <= 0.0F;
      }
   }

   private static final class Run {
      final int man;
      final int woman;
      final Vec3 from;
      final float yaw;
      final float speed;
      final long began;
      long ended;
      long asked;
      float high = 1.0F;
      float turned = Float.NaN;
      int apart;

      Run(int var1, int var2, Vec3 var3, float var4, float var5, long var6) {
         this.man = var1;
         this.woman = var2;
         this.from = var3;
         this.yaw = var4;
         this.speed = var5;
         this.began = var6;
      }

      float k() {
         return this.ended != 0L
            ? Math.max(0.0F, this.high - CarryClient.since(this.ended) / 0.5F)
            : Mth.clamp(CarryClient.since(this.began) / 0.7F, 0.0F, 1.0F);
      }
   }
}
